package com.example.ui.client

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Html
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.net.toUri
import com.example.data.PhotoSession
import com.example.data.PresentationStyle
import com.example.data.SessionPhoto
import com.example.data.WebCatalogExporter
import com.example.ui.components.MagallSetLogo

fun shareClientCatalogLink(
    context: Context,
    session: PhotoSession,
    catalogUrl: String?,
    studioName: String,
    activeStyle: PresentationStyle,
    photoCount: Int,
) {
    val cleanUrl = catalogUrl
        ?.trim()
        ?.takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
    val message = buildString {
        append("Hola ${session.clientName},\n\n")
        append("Tu galería \"${session.title}\" de $studioName está lista (estilo ${activeStyle.displayName}, $photoCount fotos).\n")
        if (cleanUrl != null) {
            append("\nAbre aquí la vista de cliente de tu catálogo (sin descargar ninguna app):\n$cleanUrl")
        } else {
            append("\nCódigo de colección: ${session.shareCode}")
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Tu galería: ${session.title}")
        putExtra(Intent.EXTRA_TEXT, message)
    }
    context.startActivity(Intent.createChooser(intent, "Enviar link de vista de cliente"))
}

@Composable
fun ShareCatalogDialog(
    session: PhotoSession,
    photos: List<SessionPhoto>,
    studioName: String,
    activeStyle: PresentationStyle,
    isDark: Boolean,
    driveConnected: Boolean,
    onPublishToDrive: () -> Unit,
    onFeedback: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val webUrl = session.externalCatalogUrl
        ?.trim()
        ?.takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
    val isDriveFolderUrl = webUrl?.contains("drive.google.com/drive/folders/", ignoreCase = true) == true
    val hasDirectCatalogLink = webUrl != null && !isDriveFolderUrl

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MagallSetLogo(
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "ENTREGAR CATÁLOGO",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Genera y envía un link directo a la vista de cliente estilo ${activeStyle.displayName} para que ${session.clientName} vea sus fotos sin descargar la app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (webUrl != null) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (hasDirectCatalogLink) "Link directo a la vista de cliente" else "Enlace de carpeta en Google Drive",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = webUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        onPublishToDrive()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("publish_to_drive_button"),
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (driveConnected) "SUBIR Y ENVIAR LINK AL CLIENTE"
                        else "CONECTAR, SUBIR Y ENVIAR LINK"
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        WebCatalogExporter.exportAndShareHtml(
                            context = context,
                            session = session,
                            photos = photos,
                            studioName = studioName,
                            style = activeStyle,
                            isDark = isDark,
                        ).onSuccess {
                            onFeedback("Catálogo web HTML listo para enviar.")
                        }.onFailure {
                            onFeedback(it.message ?: "No se pudo exportar el catálogo.")
                        }
                        onDismiss()
                    },
                    shape = RoundedCornerShape(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("export_html_catalog_button"),
                ) {
                    Icon(Icons.Outlined.Html, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("EXPORTAR ARCHIVO WEB (.HTML)")
                }

                if (webUrl != null) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, webUrl.toUri())
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                onFeedback("No se pudo abrir el enlace.")
                            }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (hasDirectCatalogLink) "ABRIR VISTA DE CLIENTE" else "ABRIR CARPETA EN DRIVE")
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        val textToCopy = webUrl
                            ?: "Catálogo \"${session.title}\" de $studioName · Código: ${session.shareCode} (súbelo a tu Google Drive o exporta el archivo HTML desde MagallSet)."
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("MagallSet", textToCopy))
                        onFeedback(
                            when {
                                hasDirectCatalogLink -> "Link directo del catálogo copiado."
                                webUrl != null -> "Enlace copiado al portapapeles."
                                else -> "Resumen copiado al portapapeles."
                            }
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("copy_catalog_link_button"),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            hasDirectCatalogLink -> "COPIAR LINK DIRECTO DEL CATÁLOGO"
                            webUrl != null -> "COPIAR ENLACE DE CARPETA"
                            else -> "COPIAR CÓDIGO / RESUMEN"
                        }
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        shareClientCatalogLink(
                            context = context,
                            session = session,
                            catalogUrl = webUrl,
                            studioName = studioName,
                            activeStyle = activeStyle,
                            photoCount = photos.size,
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ENVIAR MENSAJE AL CLIENTE")
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}
