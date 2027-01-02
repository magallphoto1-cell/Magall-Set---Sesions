package com.example.ui.studio

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.core.net.toUri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PhotoAspect
import com.example.data.PhotoSession
import com.example.data.PresetMedia
import com.example.data.SessionPhoto
import com.example.data.UiState
import com.example.ui.components.EditorialGhostButton
import com.example.ui.components.PhotoImage
import com.example.ui.components.StyleBadge
import com.example.ui.theme.LocalStyleTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailScreen(
    session: PhotoSession,
    photosState: UiState<List<SessionPhoto>>,
    uploadProgress: String?,
    driveConnected: Boolean,
    onBack: () -> Unit,
    onEditSession: () -> Unit,
    onDeleteSession: () -> Unit,
    onOpenClientView: () -> Unit,
    onShareCatalog: (List<SessionPhoto>) -> Unit,
    onAddPickedPhotos: (uris: List<String>, setName: String, currentSize: Int) -> Unit,
    onAddUrlPhoto: (title: String, setName: String, url: String, aspect: PhotoAspect, camera: String?, currentSize: Int) -> Unit,
    onToggleFavorite: (SessionPhoto, List<SessionPhoto>) -> Unit,
    onDeletePhoto: (SessionPhoto, List<SessionPhoto>) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val tokens = LocalStyleTokens.current
    var showAddUrlDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var targetSet by remember(session.sets) { mutableStateOf(session.sets.firstOrNull() ?: "Destacados") }

    val photosList = (photosState as? UiState.Success)?.data ?: emptyList()

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                } catch (_: Exception) {
                }
            }
            onAddPickedPhotos(uris.map { it.toString() }, targetSet, photosList.size)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            },
            title = {
                Column {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${session.clientName} · ${photosList.size} fotos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            actions = {
                IconButton(onClick = onEditSession, modifier = Modifier.testTag("detail_edit_button")) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Editar sesión")
                }
                IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("detail_delete_button")) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar sesión")
                }
            },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Action ribbon
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                StyleBadge(style = session.styleEnum)
                val catalogOrDriveUrl = session.externalCatalogUrl
                    ?.trim()
                    ?.takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
                if (catalogOrDriveUrl != null) {
                    val isFolder = catalogOrDriveUrl.contains("drive.google.com/drive/folders/", ignoreCase = true)
                    IconButton(
                        onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, catalogOrDriveUrl.toUri()))
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier.testTag("detail_open_drive_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = if (isFolder) "Abrir carpeta en Google Drive" else "Abrir vista de cliente",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else if (driveConnected) {
                    Icon(
                        Icons.Outlined.CloudDone,
                        contentDescription = "Google Drive conectado",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                EditorialGhostButton(
                    text = "Vista cliente",
                    onClick = onOpenClientView,
                    borderColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.primary,
                    testTag = "detail_open_client_view",
                )
            }
            if (!uploadProgress.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(tokens.buttonCorner.coerceAtLeast(4.dp)),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = uploadProgress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = {
                        multiPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(tokens.buttonCorner),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pick_photos_button"),
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Galería", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showAddUrlDialog = true },
                    shape = RoundedCornerShape(tokens.buttonCorner),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("add_url_photo_button"),
                ) {
                    Icon(Icons.Outlined.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("URL / Muestra", maxLines = 1)
                }
                Button(
                    onClick = { onShareCatalog(photosList) },
                    shape = RoundedCornerShape(tokens.buttonCorner),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("detail_share_button"),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Compartir", maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Set destino:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                session.sets.forEach { setName ->
                    FilterChip(
                        selected = targetSet == setName,
                        onClick = { targetSet = setName },
                        label = { Text(setName) },
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when (photosState) {
            UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(photosState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                if (photosList.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Outlined.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Añade tus primeras fotografías",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Usa \"Galería\" para subir tus fotos directo a tu carpeta de Google Drive o \"URL / Muestra\" para pegar enlaces web.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(photosList, key = { _, p -> p.id }) { _, photo ->
                            Surface(
                                shape = RoundedCornerShape(tokens.imageCorner),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
                                    PhotoImage(
                                        url = photo.imageUrl,
                                        contentDescription = photo.title,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    // Top-left set badge
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.58f),
                                        shape = RoundedCornerShape(2.dp),
                                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                                    ) {
                                        Text(
                                            text = photo.setName.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    // Favorite toggle (48dp target)
                                    IconButton(
                                        onClick = { onToggleFavorite(photo, photosList) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .testTag("photo_fav_${photo.id}"),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.48f)),
                                        ) {
                                            Icon(
                                                imageVector = if (photo.clientFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                                contentDescription = "Favorita",
                                                tint = if (photo.clientFavorite) Color(0xFFF472B6) else Color.White,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    // Delete button (48dp target)
                                    IconButton(
                                        onClick = { onDeletePhoto(photo, photosList) },
                                        modifier = Modifier.align(Alignment.BottomEnd),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.5f)),
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Eliminar foto",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddUrlDialog) {
        AddUrlPhotoDialog(
            sets = session.sets,
            initialSet = targetSet,
            onDismiss = { showAddUrlDialog = false },
            onAdd = { title, setName, url, aspect, camera ->
                onAddUrlPhoto(title, setName, url, aspect, camera, photosList.size)
                showAddUrlDialog = false
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar colección?") },
            text = { Text("Se borrará \"${session.title}\" de MagallSet y su carpeta se enviará a la papelera de tu Google Drive.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteSession()
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun AddUrlPhotoDialog(
    sets: List<String>,
    initialSet: String,
    onDismiss: () -> Unit,
    onAdd: (title: String, setName: String, url: String, aspect: PhotoAspect, camera: String?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf(PresetMedia.SAMPLE_MINIMAL) }
    var customUrl by remember { mutableStateOf("") }
    var camera by remember { mutableStateOf("50mm · f/1.4 · 1/800s · ISO 100") }
    var setName by remember { mutableStateOf(initialSet) }
    var aspect by remember { mutableStateOf(PhotoAspect.LANDSCAPE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir fotografía") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "Elige una muestra o pega una URL HTTPS (visible en el catálogo web sin descargar la app).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    PresetMedia.allPresets.forEach { (key, label) ->
                        val active = url == key
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(
                                if (active) 2.dp else 1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .size(width = 64.dp, height = 46.dp)
                                .clickable {
                                    url = key
                                    customUrl = ""
                                },
                        ) {
                            PhotoImage(url = key, contentDescription = label)
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Título o código") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = customUrl,
                    onValueChange = {
                        customUrl = it.take(600)
                        if (it.isNotBlank()) {
                            url = it.trim().take(600)
                        } else if (!url.startsWith("preset:")) {
                            url = PresetMedia.SAMPLE_MINIMAL
                        }
                    },
                    label = { Text("URL HTTPS de la imagen") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = camera,
                    onValueChange = { camera = it.take(100) },
                    label = { Text("Datos EXIF (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    sets.forEach { s ->
                        FilterChip(
                            selected = setName == s,
                            onClick = { setName = s },
                            label = { Text(s) },
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    PhotoAspect.entries.forEach { ratio ->
                        FilterChip(
                            selected = aspect == ratio,
                            onClick = { aspect = ratio },
                            label = { Text(ratio.wireValue) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(
                        title.ifBlank { "Fotografía" },
                        setName,
                        url.ifBlank { PresetMedia.HERO_EDITORIAL },
                        aspect,
                        camera.ifBlank { null },
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Añadir") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancelar")
            }
        },
    )
}
