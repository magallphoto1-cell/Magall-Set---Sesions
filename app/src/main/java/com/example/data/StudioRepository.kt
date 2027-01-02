package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class StudioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para sincronizar tu estudio.")
    }

    private fun todayLabel(): String =
        java.text.SimpleDateFormat("d MMM yyyy", Locale("es", "ES")).format(java.util.Date())

    private fun safeShareCode(raw: String): String {
        val cleaned = raw.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(28)
        return if (cleaned.length >= 4) cleaned else "galeria-${(1000..9999).random()}"
    }

    private fun normalizeWebUrl(raw: String?): String? {
        val trimmed = raw?.trim()?.take(400).orEmpty()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("https://", ignoreCase = true) || trimmed.startsWith("http://", ignoreCase = true)) {
            return trimmed
        }
        // Reject dangerous schemes like javascript: or data:
        if (trimmed.contains("://") || trimmed.startsWith("javascript:", ignoreCase = true) || trimmed.startsWith("data:", ignoreCase = true)) {
            return null
        }
        return "https://$trimmed"
    }

    private fun normalizeImageUrl(raw: String): String {
        val trimmed = raw.trim().take(600)
        if (trimmed.startsWith("preset:") ||
            trimmed.startsWith("content://") ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return trimmed
        }
        return PresetMedia.HERO_EDITORIAL
    }

    fun observeProfile(userId: String): Flow<PhotographerProfile?> = flow {
        val path = "users/$userId/profile/info"
        emitAll(
            db.collection("users").document(userId)
                .collection("profile").document("info")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        PhotographerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSessions(userId: String): Flow<List<PhotoSession>> = flow {
        val path = "users/$userId/sessions"
        emitAll(
            db.collection("users").document(userId)
                .collection("sessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PhotoSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePhotos(userId: String, sessionId: String): Flow<List<SessionPhoto>> = flow {
        val path = "users/$userId/sessions/$sessionId/photos"
        emitAll(
            db.collection("users").document(userId)
                .collection("sessions").document(sessionId)
                .collection("photos")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SessionPhoto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareBy<SessionPhoto> { it.sortOrder }
                            .thenBy { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfile(
        studioName: String,
        tagline: String?,
        contactEmail: String?,
        instagramHandle: String?,
        websiteUrl: String?,
        defaultStyle: PresentationStyle,
        themePreference: ThemePreference,
        isExistingHint: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/profile/info"
        var writingUpdate = isExistingHint
        return try {
            val uid = requireUserId()
            val cleanName = studioName.trim().take(60)
            require(cleanName.isNotEmpty()) { "El nombre del estudio es obligatorio." }
            val docRef = db.collection("users").document(uid).collection("profile").document("info")
            docPath = docRef.path

            // Verify actual existence to prevent cold-start create/update race
            writingUpdate = if (isExistingHint) true else docRef.get().await().exists()

            val cleanTagline = tagline?.trim()?.take(120)?.ifEmpty { null }
            val cleanEmail = contactEmail?.trim()?.take(120)?.ifEmpty { null }
            val cleanIg = instagramHandle?.trim()?.take(60)?.ifEmpty { null }
            val cleanWeb = normalizeWebUrl(websiteUrl)?.take(250)

            if (writingUpdate) {
                // Explicitly delete cleared optional fields so stale values never persist
                val updates = mapOf<String, Any>(
                    "studioName" to cleanName,
                    "tagline" to (cleanTagline ?: FieldValue.delete()),
                    "contactEmail" to (cleanEmail ?: FieldValue.delete()),
                    "instagramHandle" to (cleanIg ?: FieldValue.delete()),
                    "websiteUrl" to (cleanWeb ?: FieldValue.delete()),
                    "defaultPresentationStyle" to defaultStyle.name,
                    "themePreference" to themePreference.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "studioName" to cleanName,
                    "tagline" to cleanTagline,
                    "contactEmail" to cleanEmail,
                    "instagramHandle" to cleanIg,
                    "websiteUrl" to cleanWeb,
                    "defaultPresentationStyle" to defaultStyle.name,
                    "themePreference" to themePreference.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (writingUpdate) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateThemeAndStyleQuick(
        hasProfile: Boolean,
        fallbackStudioName: String,
        theme: ThemePreference? = null,
        style: PresentationStyle? = null,
        currentProfile: PhotographerProfile? = null,
    ): Result<Unit> {
        return saveProfile(
            studioName = currentProfile?.studioName?.ifBlank { fallbackStudioName } ?: fallbackStudioName,
            tagline = currentProfile?.tagline,
            contactEmail = currentProfile?.contactEmail ?: auth.currentUser?.email,
            instagramHandle = currentProfile?.instagramHandle,
            websiteUrl = currentProfile?.websiteUrl,
            defaultStyle = style ?: currentProfile?.styleEnum ?: PresentationStyle.MINIMALISTA,
            themePreference = theme ?: currentProfile?.themeEnum ?: ThemePreference.SYSTEM,
            isExistingHint = hasProfile,
        )
    }

    suspend fun createSession(
        title: String,
        clientName: String,
        category: SessionCategory,
        style: PresentationStyle,
        sessionDate: String,
        description: String?,
        coverImageUrl: String,
        externalCatalogUrl: String?,
        sets: List<String>,
        shareCodeInput: String,
        published: Boolean = true,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/sessions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            val cleanClient = clientName.trim().take(60)
            require(cleanTitle.isNotEmpty()) { "El título de la sesión es obligatorio." }
            require(cleanClient.isNotEmpty()) { "El nombre del cliente es obligatorio." }

            val cleanSets = sets.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(8)
                .ifEmpty { listOf("Destacados", "Retratos", "Detalles") }
            val cleanDate = sessionDate.trim().take(32).ifEmpty { todayLabel() }
            val cleanShare = safeShareCode(shareCodeInput.ifBlank { cleanTitle })
            val cleanCover = normalizeImageUrl(coverImageUrl)
            val cleanDesc = description?.trim()?.take(300)?.ifEmpty { null }
            val cleanUrl = normalizeWebUrl(externalCatalogUrl)

            val docRef = db.collection("users").document(uid).collection("sessions").document()
            docPath = docRef.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "title" to cleanTitle,
                "clientName" to cleanClient,
                "category" to category.name,
                "presentationStyle" to style.name,
                "shareCode" to cleanShare,
                "sessionDate" to cleanDate,
                "description" to cleanDesc,
                "coverImageUrl" to cleanCover,
                "externalCatalogUrl" to cleanUrl,
                "sets" to cleanSets,
                "photoCount" to 0L,
                "favoriteCount" to 0L,
                "published" to published,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSession(
        sessionId: String,
        title: String,
        clientName: String,
        category: SessionCategory,
        style: PresentationStyle,
        sessionDate: String,
        description: String?,
        coverImageUrl: String,
        externalCatalogUrl: String?,
        sets: List<String>,
        shareCodeInput: String,
        published: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank()) { "ID de sesión inválido." }
            val cleanTitle = title.trim().take(80)
            val cleanClient = clientName.trim().take(60)
            require(cleanTitle.isNotEmpty()) { "El título de la sesión es obligatorio." }
            require(cleanClient.isNotEmpty()) { "El nombre del cliente es obligatorio." }

            val cleanSets = sets.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(8)
                .ifEmpty { listOf("Destacados") }
            val cleanDesc = description?.trim()?.take(300)?.ifEmpty { null }
            val cleanUrl = normalizeWebUrl(externalCatalogUrl)

            val docRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = docRef.path
            val updates = mapOf<String, Any>(
                "title" to cleanTitle,
                "clientName" to cleanClient,
                "category" to category.name,
                "presentationStyle" to style.name,
                "shareCode" to safeShareCode(shareCodeInput.ifBlank { cleanTitle }),
                "sessionDate" to sessionDate.trim().take(32).ifEmpty { todayLabel() },
                "description" to (cleanDesc ?: FieldValue.delete()),
                "coverImageUrl" to normalizeImageUrl(coverImageUrl),
                "externalCatalogUrl" to (cleanUrl ?: FieldValue.delete()),
                "sets" to cleanSets,
                "published" to published,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSessionStyle(sessionId: String, style: PresentationStyle): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "presentationStyle" to style.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSessionDriveLinks(
        sessionId: String,
        externalCatalogUrl: String,
        newCoverImageUrl: String? = null,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val cleanUrl = normalizeWebUrl(externalCatalogUrl) ?: return Result.success(Unit)
            val docRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "externalCatalogUrl" to cleanUrl,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!newCoverImageUrl.isNullOrBlank()) {
                updates["coverImageUrl"] = normalizeImageUrl(newCoverImageUrl)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val sessionRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = sessionRef.path
            val photosSnap = sessionRef.collection("photos").get().await()
            // Firestore WriteBatch allows up to 500 operations; chunk safely at 450
            photosSnap.documents.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            sessionRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPhoto(
        sessionId: String,
        title: String,
        setName: String,
        imageUrl: String,
        aspect: PhotoAspect,
        caption: String?,
        cameraMeta: String?,
        sortOrder: Long,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/sessions/$sessionId/photos"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80).ifEmpty { "IMG_${sortOrder + 1}" }
            val cleanUrl = normalizeImageUrl(imageUrl)
            val sessionRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            val photoRef = sessionRef.collection("photos").document()
            docPath = photoRef.path
            val currentCount = sessionRef.get().await().getLong("photoCount") ?: 0L
            require(currentCount < 500L) { "Esta sesión ya alcanzó el máximo de 500 fotos." }
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "sessionId" to sessionId,
                "title" to cleanTitle,
                "setName" to setName.trim().take(40).ifEmpty { "Destacados" },
                "caption" to caption?.trim()?.take(200)?.ifEmpty { null },
                "imageUrl" to cleanUrl,
                "aspectRatio" to aspect.wireValue,
                "cameraMeta" to cameraMeta?.trim()?.take(100)?.ifEmpty { null },
                "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                "clientFavorite" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            val batch = db.batch()
            batch.set(photoRef, payload)
            batch.update(
                sessionRef,
                mapOf(
                    "photoCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePhotoFavorite(
        sessionId: String,
        photoId: String,
        requestedFavorite: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/sessions/$sessionId/photos/$photoId"
        return try {
            val uid = requireUserId()
            val sessionRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            val photoRef = sessionRef.collection("photos").document(photoId)
            docPath = photoRef.path
            db.runTransaction { tx ->
                val photoSnap = tx.get(photoRef)
                val sessionSnap = tx.get(sessionRef)
                if (!photoSnap.exists() || !sessionSnap.exists()) return@runTransaction null
                val currentFav = photoSnap.getBoolean("clientFavorite") ?: false
                if (currentFav == requestedFavorite) return@runTransaction null
                val currentFavCount = sessionSnap.getLong("favoriteCount") ?: 0L
                val nextFavCount = (currentFavCount + if (requestedFavorite) 1L else -1L).coerceIn(0L, 500L)
                tx.update(
                    photoRef,
                    mapOf(
                        "clientFavorite" to requestedFavorite,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.update(
                    sessionRef,
                    mapOf(
                        "favoriteCount" to nextFavCount,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePhoto(
        sessionId: String,
        photoId: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/sessions/$sessionId/photos/$photoId"
        return try {
            val uid = requireUserId()
            val sessionRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            val photoRef = sessionRef.collection("photos").document(photoId)
            docPath = photoRef.path
            db.runTransaction { tx ->
                val photoSnap = tx.get(photoRef)
                val sessionSnap = tx.get(sessionRef)
                if (!photoSnap.exists() || !sessionSnap.exists()) return@runTransaction null
                val wasFav = photoSnap.getBoolean("clientFavorite") ?: false
                val curPhotoCount = sessionSnap.getLong("photoCount") ?: 0L
                val curFavCount = sessionSnap.getLong("favoriteCount") ?: 0L
                tx.delete(photoRef)
                tx.update(
                    sessionRef,
                    mapOf(
                        "photoCount" to (curPhotoCount - 1L).coerceIn(0L, 500L),
                        "favoriteCount" to (if (wasFav) curFavCount - 1L else curFavCount).coerceIn(0L, 500L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createSampleCollection(): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/sessions"
        return try {
            val uid = requireUserId()
            val result = createSession(
                title = "Villa Travertino",
                clientName = "Sofía & Mateo",
                category = SessionCategory.BODAS,
                style = PresentationStyle.MINIMALISTA,
                sessionDate = todayLabel(),
                description = "Colección editorial bañada en luz dorada. Explora cada set y marca tus favoritas.",
                coverImageUrl = PresetMedia.HERO_EDITORIAL,
                externalCatalogUrl = null,
                sets = listOf("Destacados", "Arquitectura", "Detalles", "Noche"),
                shareCodeInput = "villa-travertino",
                published = true,
            )
            val sessionId = result.getOrElse { return Result.failure(it) }
            val sessionRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = sessionRef.path
            val samplePhotos = listOf(
                Triple("Arcos Dorados", "Destacados", PresetMedia.HERO_EDITORIAL) to Triple(PhotoAspect.WIDE, "35mm · f/2.0 · 1/1600s · ISO 100", true),
                Triple("Cerámica y Lino", "Detalles", PresetMedia.SAMPLE_MINIMAL) to Triple(PhotoAspect.LANDSCAPE, "50mm · f/1.4 · 1/640s · ISO 200", true),
                Triple("Atrio de Luz", "Arquitectura", PresetMedia.SAMPLE_FUTURISTIC) to Triple(PhotoAspect.LANDSCAPE, "24mm · f/4.0 · 1/250s · ISO 400", false),
                Triple("Brindis al Anochecer", "Noche", PresetMedia.SAMPLE_CLASSIC) to Triple(PhotoAspect.LANDSCAPE, "85mm · f/1.8 · 1/160s · ISO 800", true),
                Triple("Patio en Calma", "Arquitectura", PresetMedia.HERO_EDITORIAL) to Triple(PhotoAspect.LANDSCAPE, "28mm · f/2.8 · 1/2000s · ISO 100", false),
                Triple("Estudio Matinal", "Detalles", PresetMedia.SAMPLE_MINIMAL) to Triple(PhotoAspect.PORTRAIT, "50mm · f/1.8 · 1/400s · ISO 160", false),
            )
            val batch = db.batch()
            var favCount = 0L
            samplePhotos.forEachIndexed { index, (meta, extra) ->
                val (title, setName, img) = meta
                val (aspect, camera, fav) = extra
                if (fav) favCount++
                val photoRef = sessionRef.collection("photos").document()
                val payload = mapOf(
                    "userId" to uid,
                    "sessionId" to sessionId,
                    "title" to title,
                    "setName" to setName,
                    "caption" to "Colección curada · $setName",
                    "imageUrl" to img,
                    "aspectRatio" to aspect.wireValue,
                    "cameraMeta" to camera,
                    "sortOrder" to index.toLong(),
                    "clientFavorite" to fav,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(photoRef, payload)
            }
            batch.update(
                sessionRef,
                mapOf(
                    "photoCount" to samplePhotos.size.toLong(),
                    "favoriteCount" to favCount,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(sessionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
