package com.example.ui.studio

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PhotoSession
import com.example.data.PresentationStyle
import com.example.data.PresetMedia
import com.example.data.SessionCategory
import com.example.ui.components.PhotoImage

@Composable
fun SessionEditorDialog(
    existing: PhotoSession?,
    defaultStyle: PresentationStyle,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        clientName: String,
        category: SessionCategory,
        style: PresentationStyle,
        sessionDate: String,
        description: String?,
        coverUrl: String,
        externalCatalogUrl: String?,
        sets: List<String>,
        shareCode: String,
        published: Boolean,
    ) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var clientName by remember { mutableStateOf(existing?.clientName ?: "") }
    var sessionDate by remember { mutableStateOf(existing?.sessionDate ?: java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale("es", "ES")).format(java.util.Date())) }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var coverUrl by remember { mutableStateOf(existing?.coverImageUrl ?: PresetMedia.HERO_EDITORIAL) }
    var customCoverUrl by remember {
        mutableStateOf(
            existing?.coverImageUrl?.takeIf {
                it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
            } ?: ""
        )
    }
    var externalCatalogUrl by remember { mutableStateOf(existing?.externalCatalogUrl ?: "") }
    var setsInput by remember {
        mutableStateOf(
            existing?.sets?.joinToString(", ") ?: "Destacados, Retratos, Detalles"
        )
    }
    var shareCode by remember { mutableStateOf(existing?.shareCode ?: "") }
    var category by remember { mutableStateOf(existing?.categoryEnum ?: SessionCategory.BODAS) }
    var style by remember { mutableStateOf(existing?.styleEnum ?: defaultStyle) }
    var published by remember { mutableStateOf(existing?.published ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: Exception) {
            }
            coverUrl = uri.toString()
            customCoverUrl = ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Text(
                    text = if (existing == null) "NUEVA COLECCIÓN" else "EDITAR COLECCIÓN",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (existing == null) "Crea una galería para cliente" else existing.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80); errorMsg = null },
                    label = { Text("Título de la sesión *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("session_title_input"),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it.take(60); errorMsg = null },
                    label = { Text("Nombre del cliente *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("session_client_input"),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = sessionDate,
                    onValueChange = { sessionDate = it.take(32) },
                    label = { Text("Fecha visible en portada") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(300) },
                    label = { Text("Mensaje editorial para el cliente") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))

                Text(
                    text = "CATEGORÍA",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    SessionCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayName) },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "ESTILO DE PRESENTACIÓN",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    PresentationStyle.entries.forEach { s ->
                        FilterChip(
                            selected = style == s,
                            onClick = { style = s },
                            label = { Text(s.displayName) },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "PORTADA",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    PresetMedia.allPresets.forEach { (key, label) ->
                        val active = coverUrl == key
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(
                                if (active) 2.dp else 1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .size(width = 86.dp, height = 60.dp)
                                .clickable {
                                    coverUrl = key
                                    customCoverUrl = ""
                                },
                        ) {
                            PhotoImage(
                                url = key,
                                contentDescription = label,
                                modifier = Modifier.clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Elegir portada")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customCoverUrl,
                    onValueChange = {
                        customCoverUrl = it.take(600)
                        if (it.isNotBlank()) {
                            coverUrl = it.trim().take(600)
                        } else if (coverUrl.startsWith("http://", ignoreCase = true) || coverUrl.startsWith("https://", ignoreCase = true)) {
                            coverUrl = PresetMedia.HERO_EDITORIAL
                        }
                    },
                    label = { Text("O pega una URL HTTPS de portada") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = setsInput,
                    onValueChange = { setsInput = it },
                    label = { Text("Sets / Pestañas (separadas por coma)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = shareCode,
                    onValueChange = { shareCode = it.take(32) },
                    label = { Text("Código corto (ej. boda-sofia-2026)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = externalCatalogUrl,
                    onValueChange = { externalCatalogUrl = it.take(400) },
                    label = { Text("Enlace web alojado (opcional)") },
                    placeholder = { Text("https://tuestudio.com/galeria") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Lista para entregar a cliente",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Switch(
                        checked = published,
                        onCheckedChange = { published = it },
                    )
                }

                if (errorMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Spacer(Modifier.height(20.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Cancelar")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.isBlank() || clientName.isBlank()) {
                                errorMsg = "Ingresa al menos título y nombre del cliente."
                                return@Button
                            }
                            val setsList = setsInput.split(",")
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .ifEmpty { listOf("Destacados") }
                            onSave(
                                title,
                                clientName,
                                category,
                                style,
                                sessionDate,
                                description,
                                coverUrl,
                                externalCatalogUrl,
                                setsList,
                                shareCode,
                                published,
                            )
                        },
                        shape = RoundedCornerShape(2.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("save_session_button"),
                    ) {
                        Text(if (existing == null) "CREAR SESIÓN" else "GUARDAR")
                    }
                }
            }
        }
    }
}
