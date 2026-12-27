package com.example.ui.studio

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DriveAboutInfo
import com.example.data.PhotoSession
import com.example.data.PhotographerProfile
import com.example.data.SessionCategory
import com.example.data.ThemePreference
import com.example.data.UiState
import java.util.Locale
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.EditorialGhostButton
import com.example.ui.components.MagallSetLogo
import com.example.ui.components.PhotoImage
import com.example.ui.components.StyleBadge
import com.example.ui.theme.LocalStyleTokens

@Composable
fun StudioHomeScreen(
    sessionsState: UiState<List<PhotoSession>>,
    profile: PhotographerProfile?,
    themePreference: ThemePreference,
    driveConnected: Boolean,
    driveAbout: DriveAboutInfo?,
    isBusy: Boolean,
    onConnectDrive: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenStylePicker: () -> Unit,
    onCreateSession: () -> Unit,
    onLoadSample: () -> Unit,
    onOpenSession: (PhotoSession) -> Unit,
    onPreviewClient: (PhotoSession) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalStyleTokens.current
    var activeCategory by remember { mutableStateOf<SessionCategory?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .align(Alignment.TopCenter),
        ) {
            // Minimal Pixieset Studio Manager Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                MagallSetLogo(
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(30.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = (profile?.studioName?.ifBlank { "MagallSet" } ?: "MagallSet").uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "ESTUDIO & COLECCIONES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onOpenStylePicker,
                    modifier = Modifier.testTag("studio_style_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = "Estilos de presentación",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("studio_theme_toggle"),
                ) {
                    Icon(
                        imageVector = if (tokens.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = "Cambiar modo claro u oscuro",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (sessionsState) {
                UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                is UiState.Error -> {
                    EditorialEmptyState(
                        title = "No se pudo conectar",
                        description = sessionsState.message,
                        primaryLabel = "Crear colección",
                        onPrimary = onCreateSession,
                        icon = {
                            Icon(
                                Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(44.dp),
                            )
                        },
                    )
                }
                is UiState.Success -> {
                    val allSessions = sessionsState.data
                    if (allSessions.isEmpty()) {
                        EditorialEmptyState(
                            title = "Tu estudio está listo",
                            description = "Crea tu primera sesión fotográfica o carga una colección de muestra para explorar la galería de clientes estilo Pixieset.",
                            primaryLabel = "Cargar colección de muestra",
                            onPrimary = onLoadSample,
                            secondaryLabel = "Crear nueva sesión",
                            onSecondary = onCreateSession,
                            icon = {
                                MagallSetLogo(
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(52.dp),
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        val filtered = remember(allSessions, activeCategory) {
                            if (activeCategory == null) allSessions
                            else allSessions.filter { it.categoryEnum == activeCategory }
                        }
                        val totalPhotos = remember(allSessions) { allSessions.sumOf { it.photoCount } }
                        val totalFavs = remember(allSessions) { allSessions.sumOf { it.favoriteCount } }

                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 96.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            // Compact Google Drive space indicator
                            item {
                                Surface(
                                    shape = RoundedCornerShape(tokens.cardCorner),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (driveConnected) MaterialTheme.colorScheme.outlineVariant
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 20.dp, top = 14.dp)
                                        .clickable(onClick = onConnectDrive)
                                        .testTag("home_drive_banner"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (driveConnected) Icons.Outlined.CloudDone else Icons.Outlined.CloudUpload,
                                            contentDescription = null,
                                            tint = if (driveConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        val driveText = if (driveConnected) {
                                            val quota = driveAbout?.let {
                                                val used = String.format(Locale.US, "%.2f", it.usageGb)
                                                val limit = it.limitGb?.let { lim -> " / ${String.format(Locale.US, "%.0f GB", lim)}" } ?: " GB"
                                                " · $used$limit"
                                            }.orEmpty()
                                            "Google Drive activo$quota"
                                        } else {
                                            "Conecta tu Google Drive para guardar tus fotos"
                                        }
                                        Text(
                                            text = driveText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (!driveConnected) {
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "CONECTAR",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }

                            // Summary strip
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    StudioMetricTile("COLECCIONES", allSessions.size.toString(), Modifier.weight(1f))
                                    StudioMetricTile("FOTOS", totalPhotos.toString(), Modifier.weight(1f))
                                    StudioMetricTile("FAVORITAS", totalFavs.toString(), Modifier.weight(1f))
                                }
                            }

                            // Underline category filter row (Pixieset aesthetic)
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                                ) {
                                    FilterUnderlineTab(
                                        label = "Todas",
                                        active = activeCategory == null,
                                        onClick = { activeCategory = null },
                                        testTag = "filter_all",
                                    )
                                    SessionCategory.entries.forEach { cat ->
                                        FilterUnderlineTab(
                                            label = cat.displayName,
                                            active = activeCategory == cat,
                                            onClick = { activeCategory = cat },
                                            testTag = "filter_${cat.name.lowercase()}",
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(Modifier.height(16.dp))
                            }

                            items(filtered, key = { it.id }) { session ->
                                SessionCollectionCard(
                                    session = session,
                                    onOpenManage = { onOpenSession(session) },
                                    onPreviewClient = { onPreviewClient(session) },
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                )
                            }

                            if (filtered.isEmpty()) {
                                item {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(40.dp),
                                    ) {
                                        Text(
                                            text = "No hay colecciones en esta categoría.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isBusy) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f)),
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        FloatingActionButton(
            onClick = onCreateSession,
            shape = RoundedCornerShape(tokens.buttonCorner.coerceAtLeast(4.dp)),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_session_fab"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Nueva sesión")
        }
    }
}

@Composable
private fun StudioMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    val tokens = LocalStyleTokens.current
    Surface(
        shape = RoundedCornerShape(tokens.cardCorner),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FilterUnderlineTab(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(top = 12.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .height(2.dp)
                .width(if (active) 36.dp else 0.dp)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

@Composable
private fun SessionCollectionCard(
    session: PhotoSession,
    onOpenManage: () -> Unit,
    onPreviewClient: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalStyleTokens.current
    val shape = RoundedCornerShape(tokens.cardCorner)

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("session_card_${session.id}")
            .clickable(onClick = onOpenManage),
    ) {
        Column {
            // Cover image with Pixieset-style centered overlay title
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = tokens.cardCorner, topEnd = tokens.cardCorner)),
            ) {
                PhotoImage(
                    url = session.coverImageUrl,
                    contentDescription = session.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Black.copy(alpha = 0.58f),
                                )
                            )
                        )
                )
                // Top-left status badge
                Surface(
                    shape = RoundedCornerShape(2.dp),
                    color = if (session.published) Color.Black.copy(alpha = 0.55f) else Color(0xFF7C2D12).copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (session.published) "LISTA PARA CLIENTE" else "BORRADOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 20.dp),
                ) {
                    Text(
                        text = if (tokens.uppercaseTitles) session.title.uppercase() else session.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${session.clientName} · ${session.sessionDate}".uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            }

            // Footer metadata + Pixieset preview CTA
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StyleBadge(style = session.styleEnum)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${session.photoCount} fotos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${session.favoriteCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                EditorialGhostButton(
                    text = "Vista cliente",
                    onClick = onPreviewClient,
                    borderColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.primary,
                    testTag = "preview_client_${session.id}",
                )
            }
        }
    }
}
