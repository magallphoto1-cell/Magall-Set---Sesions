package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.net.toUri
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

class DriveUnauthorizedException(message: String = "Sesión de Google Drive expirada.") : IOException(message)

data class DriveAboutInfo(
    val displayName: String,
    val email: String,
    val photoLink: String?,
    val usageBytes: Long,
    val limitBytes: Long?,
) {
    val usageGb: Double get() = usageBytes / (1024.0 * 1024.0 * 1024.0)
    val limitGb: Double? get() = limitBytes?.takeIf { it > 0L }?.let { it / (1024.0 * 1024.0 * 1024.0) }
    val usageFraction: Float
        get() = if (limitBytes != null && limitBytes > 0L) {
            (usageBytes.toDouble() / limitBytes.toDouble()).toFloat().coerceIn(0f, 1f)
        } else 0f
}

data class DriveFolderResult(
    val folderId: String,
    val webViewLink: String,
)

data class DriveUploadResult(
    val fileId: String,
    val thumbnailUrl: String,
    val webViewLink: String,
)

object GoogleDriveAuthHelper {
    fun buildAuthorizationRequest(): AuthorizationRequest {
        return AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
            .build()
    }
}

/**
 * Lightweight Google Drive API v3 client using the least-privilege `drive.file` scope.
 * Every photo and session folder lives strictly inside the photographer's own Google Drive
 * under `Mi unidad / MagallSet / <Sesión>`.
 */
class GoogleDriveService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val htmlMediaType = "text/html; charset=utf-8".toMediaType()
    private val jpegMediaType = "image/jpeg".toMediaType()

    private fun escapeDriveQuery(value: String): String =
        value.replace("\\", "\\\\").replace("'", "\\'")

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun executeJson(request: Request): JSONObject {
        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (response.code == 401) {
                throw DriveUnauthorizedException()
            }
            if (!response.isSuccessful) {
                val apiMsg = try {
                    JSONObject(bodyStr).optJSONObject("error")?.optString("message")
                } catch (_: Exception) {
                    null
                }
                throw IOException(apiMsg?.takeIf { it.isNotBlank() } ?: "Error de Google Drive (${response.code}).")
            }
            return if (bodyStr.isBlank()) JSONObject() else JSONObject(bodyStr)
        }
    }

    suspend fun getAboutInfo(accessToken: String): Result<DriveAboutInfo> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/about?fields=user(displayName,emailAddress,photoLink),storageQuota(limit,usage)")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            val json = executeJson(request)
            val user = json.optJSONObject("user")
            val quota = json.optJSONObject("storageQuota")
            val info = DriveAboutInfo(
                displayName = user?.optString("displayName").orEmpty(),
                email = user?.optString("emailAddress").orEmpty(),
                photoLink = user?.optString("photoLink")?.takeIf { it.isNotBlank() },
                usageBytes = quota?.optString("usage")?.toLongOrNull() ?: 0L,
                limitBytes = quota?.optString("limit")?.toLongOrNull(),
            )
            Result.success(info)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOrCreateRootFolder(accessToken: String): String = withContext(Dispatchers.IO) {
        val q = "name = 'MagallSet' and mimeType = 'application/vnd.google-apps.folder' and trashed = false"
        val findReq = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?q=${urlEncode(q)}&fields=files(id,name)&pageSize=1")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        val existing = executeJson(findReq).optJSONArray("files")
        if (existing != null && existing.length() > 0) {
            val id = existing.getJSONObject(0).optString("id")
            if (id.isNotBlank()) return@withContext id
        }

        val metadata = JSONObject().apply {
            put("name", "MagallSet")
            put("mimeType", "application/vnd.google-apps.folder")
        }
        val createReq = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?fields=id")
            .header("Authorization", "Bearer $accessToken")
            .post(metadata.toString().toRequestBody(jsonMediaType))
            .build()
        executeJson(createReq).getString("id")
    }

    suspend fun getOrCreateSessionFolder(
        accessToken: String,
        sessionId: String,
        sessionTitle: String,
    ): DriveFolderResult = withContext(Dispatchers.IO) {
        val safeId = escapeDriveQuery(sessionId.take(100))
        val safeTitle = sessionTitle.trim().replace(Regex("[/\\\\]"), "-").take(80).ifEmpty { "Sesion" }

        val q = "mimeType = 'application/vnd.google-apps.folder' and trashed = false and appProperties has { key='magallsetSessionId' and value='$safeId' }"
        val findReq = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?q=${urlEncode(q)}&fields=files(id,name,webViewLink)&pageSize=1")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        val existing = executeJson(findReq).optJSONArray("files")
        val folder = if (existing != null && existing.length() > 0) {
            val obj = existing.getJSONObject(0)
            val id = obj.getString("id")
            val link = obj.optString("webViewLink").ifBlank { "https://drive.google.com/drive/folders/$id" }
            DriveFolderResult(folderId = id, webViewLink = link)
        } else {
            val rootId = getOrCreateRootFolder(accessToken)
            val metadata = JSONObject().apply {
                put("name", safeTitle)
                put("mimeType", "application/vnd.google-apps.folder")
                put("parents", org.json.JSONArray().put(rootId))
                put("appProperties", JSONObject().put("magallsetSessionId", sessionId))
            }
            val createReq = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files?fields=id,webViewLink")
                .header("Authorization", "Bearer $accessToken")
                .post(metadata.toString().toRequestBody(jsonMediaType))
                .build()
            val created = executeJson(createReq)
            val id = created.getString("id")
            val link = created.optString("webViewLink").ifBlank { "https://drive.google.com/drive/folders/$id" }
            DriveFolderResult(folderId = id, webViewLink = link)
        }

        ensureAnyoneReaderPermission(accessToken, folder.folderId)
        folder
    }

    private fun ensureAnyoneReaderPermission(accessToken: String, fileId: String) {
        val permPayload = JSONObject().apply {
            put("type", "anyone")
            put("role", "reader")
            put("allowFileDiscovery", false)
        }
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/${urlEncode(fileId)}/permissions?fields=id")
            .header("Authorization", "Bearer $accessToken")
            .post(permPayload.toString().toRequestBody(jsonMediaType))
            .build()
        try {
            client.newCall(req).execute().use { /* 200 or 400 if already exists */ }
        } catch (_: Exception) {
        }
    }

    suspend fun uploadImageFromUri(
        context: Context,
        accessToken: String,
        folderId: String,
        uriString: String,
        fileName: String,
        sessionId: String,
    ): DriveUploadResult = withContext(Dispatchers.IO) {
        val jpegBytes = readAndOptimizeJpeg(context, uriString)
            ?: throw IOException("No se pudo leer la imagen seleccionada.")
        val safeName = fileName.trim().replace(Regex("[^a-zA-Z0-9._\\- ]"), "_").take(80).ifEmpty { "foto" }
        val finalName = if (safeName.endsWith(".jpg", ignoreCase = true) || safeName.endsWith(".jpeg", ignoreCase = true)) safeName else "$safeName.jpg"

        val metadata = JSONObject().apply {
            put("name", finalName)
            put("parents", org.json.JSONArray().put(folderId))
            put("appProperties", JSONObject().put("magallsetSessionId", sessionId))
        }

        val multipartBody = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(metadata.toString().toRequestBody(jsonMediaType))
            .addPart(jpegBytes.toRequestBody(jpegMediaType))
            .build()

        val req = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,webViewLink")
            .header("Authorization", "Bearer $accessToken")
            .post(multipartBody)
            .build()

        val json = executeJson(req)
        val fileId = json.getString("id")
        // Ensure public view-by-link permission on file as well for immediate direct browser loading
        ensureAnyoneReaderPermission(accessToken, fileId)
        DriveUploadResult(
            fileId = fileId,
            thumbnailUrl = "https://drive.google.com/thumbnail?id=$fileId&sz=w1600",
            webViewLink = json.optString("webViewLink").ifBlank { "https://drive.google.com/file/d/$fileId/view" },
        )
    }

    suspend fun uploadHtmlCatalog(
        accessToken: String,
        folderId: String,
        fileName: String,
        htmlContent: String,
        sessionId: String,
    ): DriveUploadResult = withContext(Dispatchers.IO) {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").ifBlank { "catalogo.html" }
        val finalName = if (safeName.endsWith(".html", ignoreCase = true)) safeName else "$safeName.html"
        val q = "name = '${escapeDriveQuery(finalName)}' and '${escapeDriveQuery(folderId)}' in parents and trashed = false"
        val findReq = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?q=${urlEncode(q)}&fields=files(id)&pageSize=1")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        val existing = executeJson(findReq).optJSONArray("files")
        val existingId = if (existing != null && existing.length() > 0) existing.getJSONObject(0).optString("id") else ""

        val htmlBytes = htmlContent.toByteArray(Charsets.UTF_8)
        val fileId = if (existingId.isNotBlank()) {
            val patchReq = Request.Builder()
                .url("https://www.googleapis.com/upload/drive/v3/files/${urlEncode(existingId)}?uploadType=media&fields=id,webViewLink")
                .header("Authorization", "Bearer $accessToken")
                .patch(htmlBytes.toRequestBody(htmlMediaType))
                .build()
            executeJson(patchReq).getString("id")
        } else {
            val metadata = JSONObject().apply {
                put("name", finalName)
                put("parents", org.json.JSONArray().put(folderId))
                put("appProperties", JSONObject().put("magallsetSessionId", sessionId))
            }
            val body = MultipartBody.Builder()
                .setType("multipart/related".toMediaType())
                .addPart(metadata.toString().toRequestBody(jsonMediaType))
                .addPart(htmlBytes.toRequestBody(htmlMediaType))
                .build()
            val createReq = Request.Builder()
                .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,webViewLink")
                .header("Authorization", "Bearer $accessToken")
                .post(body)
                .build()
            executeJson(createReq).getString("id")
        }
        ensureAnyoneReaderPermission(accessToken, fileId)
        DriveUploadResult(
            fileId = fileId,
            thumbnailUrl = "https://drive.google.com/file/d/$fileId/view",
            webViewLink = "https://drive.google.com/file/d/$fileId/view",
        )
    }

    suspend fun deleteFile(accessToken: String, fileId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files/${urlEncode(fileId)}")
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            client.newCall(req).execute().use { response ->
                if (response.code == 401) throw DriveUnauthorizedException()
                // 404 is fine (already removed from Drive)
                if (!response.isSuccessful && response.code != 404) {
                    throw IOException("No se pudo eliminar en Drive (${response.code}).")
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun trashSessionFolder(accessToken: String, sessionId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val safeId = escapeDriveQuery(sessionId.take(100))
            val q = "mimeType = 'application/vnd.google-apps.folder' and trashed = false and appProperties has { key='magallsetSessionId' and value='$safeId' }"
            val findReq = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files?q=${urlEncode(q)}&fields=files(id)&pageSize=5")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            val files = executeJson(findReq).optJSONArray("files")
            if (files != null) {
                for (i in 0 until files.length()) {
                    val folderId = files.getJSONObject(i).optString("id")
                    if (folderId.isNotBlank()) {
                        val trashReq = Request.Builder()
                            .url("https://www.googleapis.com/drive/v3/files/${urlEncode(folderId)}")
                            .header("Authorization", "Bearer $accessToken")
                            .patch(JSONObject().put("trashed", true).toString().toRequestBody(jsonMediaType))
                            .build()
                        client.newCall(trashReq).execute().use { /* ignore individual failure */ }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun readAndOptimizeJpeg(context: Context, uriString: String): ByteArray? {
        return try {
            val uri = uriString.toUri()
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val maxDim = 2400
            if (bounds.outWidth <= maxDim && bounds.outHeight <= maxDim && rawBytes.size <= 2_500_000) {
                val mime = context.contentResolver.getType(uri)
                if (mime == "image/jpeg" || mime == "image/jpg") {
                    return rawBytes
                }
            }
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts) ?: return null
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            bitmap.recycle()
            out.toByteArray()
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private val driveThumbRegex = Regex("""[?&]id=([a-zA-Z0-9_\-]+)""")
        private val driveFilePathRegex = Regex("""/file/d/([a-zA-Z0-9_\-]+)""")

        fun extractDriveFileId(url: String): String? {
            if (!url.contains("drive.google.com", ignoreCase = true) &&
                !url.contains("googleusercontent.com", ignoreCase = true)
            ) return null
            return driveThumbRegex.find(url)?.groupValues?.getOrNull(1)
                ?: driveFilePathRegex.find(url)?.groupValues?.getOrNull(1)
        }
    }
}
