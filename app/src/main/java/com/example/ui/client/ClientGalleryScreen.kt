package com.example.ui.client

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PhotoSession
import com.example.data.PresentationStyle
import com.example.data.SessionPhoto
import com.example.ui.components.EditorialGhostButton
import com.example.ui.components.MagallSetLogo
import com.example.ui.components.PhotoImage
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.LocalStyleTokens
import kotlinx.coroutines.launch

@Composable
fun ClientGalleryScreen(
    session: PhotoSession,
    photos: List<SessionPhoto>,
    studioName: String,
    activeStyle: PresentationStyle,
    onBack: () -> Unit,
    onOpenStylePicker: () -> Unit,
    onToggleTheme: () -> Unit,
    onShareCatalog: () -> Unit,
    onToggleFavorite: (SessionPhoto) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val tokens = LocalStyleTokens.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var activeSet by remember { mutableStateOf("Todas") }
    var lightboxIndex by remember { mutableStateOf<Int?>(null) }

    val availableSets = remember(session.sets, photos) {
        buildList {
            add("Todas")
            addAll(session.sets)
            photos.map { it.setName }.forEach { if (!contains(it)) add(it) }
            add("Favoritas")
        }
    }

    val filteredPhotos = remember(photos, activeSet) {
        when (activeSet) {
            "Todas" -> photos
            "Favoritas" -> photos.filter { it.clientFavorite }
            else -> photos.filter { it.setName == activeSet }
        }
    }

    val favoriteCount = remember(photos) { photos.count { it.clientFavorite } }

    LaunchedEffect(activeSet) {
        lightboxIndex = null
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val heroHeight = (maxHeight * 0.78f).coerceIn(420.dp, 720.dp)

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            // 1. FULL-BLEED PIXIESET COVER HERO
            item(key = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight),
                ) {
                    PhotoImage(
                        url = session.coverImageUrl,
                        contentDescription = session.title,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Subtle editorial vignette
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.35f),
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Black.copy(alpha = 0.62f),
                                    )
                                )
                            )
                    )
                    // Top floating utility bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("client_back_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver al estudio",
                                tint = Color.White,
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = onOpenStylePicker,
                            modifier = Modifier.testTag("client_style_button"),
                        ) {
                            Icon(
                                Icons.Outlined.Palette,
                                contentDescription = "Cambiar estilo de presentación",
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("client_theme_toggle"),
                        ) {
                            Icon(
                                if (tokens.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = "Modo claro/oscuro",
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = onShareCatalog,
                            modifier = Modifier.testTag("client_share_button"),
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = "Compartir catálogo web",
                                tint = Color.White,
                            )
                        }
                    }

                    // Centered Pixieset Cover Typography + Ghost Button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 28.dp),
                    ) {
                        if (activeStyle == PresentationStyle.FUTURISTA) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = CyberCyan.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.65f)),
                            ) {
                                Text(
                                    text = "${session.categoryEnum.displayName.uppercase()} // ${activeStyle.displayName.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberCyan,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        } else {
                            Text(
                                text = session.clientName.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = if (tokens.uppercaseTitles) session.title.uppercase() else session.title,
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = session.sessionDate.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Spacer(Modifier.height(30.dp))
                        EditorialGhostButton(
                            text = "Ver galería",
                            onClick = {
                                scope.launch { listState.animateScrollToItem(1) }
                            },
                            borderColor = if (activeStyle == PresentationStyle.FUTURISTA) CyberCyan else Color.White.copy(alpha = 0.9f),
                            contentColor = Color.White,
                            testTag = "client_open_gallery_button",
                        )
                    }

                    // Bottom studio mark (classic Pixieset signature)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 26.dp),
                    ) {
                        MagallSetLogo(
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = studioName.ifBlank { "MagallSet" }.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }
                }
            }

            // 2. STICKY GALLERY TOOLBAR (Pixieset top bar)
            stickyHeader(key = "toolbar") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        MagallSetLogo(
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (tokens.uppercaseTitles) session.title.uppercase() else session.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${studioName.ifBlank { "MagallSet" }} · ${photos.size} fotos · ${activeStyle.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        // Favorites jump button
                        IconButton(
                            onClick = {
                                activeSet = if (activeSet == "Favoritas") "Todas" else "Favoritas"
                            },
                            modifier = Modifier.testTag("client_fav_filter_button"),
                        ) {
                            Icon(
                                imageVector = if (activeSet == "Favoritas" || favoriteCount > 0) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favoritas ($favoriteCount)",
                                tint = if (activeSet == "Favoritas") Color(0xFFF472B6) else MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        IconButton(
                            onClick = onOpenStylePicker,
                            modifier = Modifier.testTag("toolbar_style_button"),
                        ) {
                            Icon(
                                Icons.Outlined.Palette,
                                contentDescription = "Estilo",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        IconButton(
                            onClick = onShareCatalog,
                            modifier = Modifier.testTag("toolbar_share_button"),
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = "Compartir",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            // 3. HORIZONTAL UNDERLINE SET TABS (Pixieset sets)
            item(key = "sets") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                    ) {
                        availableSets.forEach { set ->
                            val selected = set == activeSet
                            val label = if (set == "Favoritas") "Favoritas ($favoriteCount)" else set
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable { activeSet = set }
                                    .padding(top = 14.dp),
                            ) {
                                Text(
                                    text = label.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .height(2.dp)
                                        .width(if (selected) 42.dp else 0.dp)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (!session.description.isNullOrBlank()) {
                        Text(
                            text = session.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        )
                    } else {
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }

            // 4. ADAPTIVE PHOTO PRESENTATION BY STYLE
            if (filteredPhotos.isEmpty()) {
                item(key = "empty") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                    ) {
                        Text(
                            text = if (activeSet == "Favoritas")
                                "Aún no hay fotografías marcadas como favoritas."
                            else
                                "No hay fotografías en este set todavía.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                when (activeStyle) {
                    PresentationStyle.MINIMALISTA,
                    PresentationStyle.FUTURISTA -> {
                        val rows = filteredPhotos.chunked(2)
                        items(rows.size, key = { "pair_$it" }) { rowIndex ->
                            val rowItems = rows[rowIndex]
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(tokens.gridGutter),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = if (activeStyle == PresentationStyle.FUTURISTA) 12.dp else 4.dp,
                                        vertical = tokens.gridGutter / 2,
                                    ),
                            ) {
                                rowItems.forEachIndexed { colIndex, photo ->
                                    val globalIndex = rowIndex * 2 + colIndex
                                    ClientPhotoTile(
                                        photo = photo,
                                        index = globalIndex,
                                        aspect = if (activeStyle == PresentationStyle.FUTURISTA) 4f / 3f else photo.aspectEnum.ratio.coerceIn(0.85f, 1.4f),
                                        onClick = { lightboxIndex = globalIndex },
                                        onToggleFav = { onToggleFavorite(photo) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    PresentationStyle.EDITORIAL -> {
                        // Asymmetric editorial spread: 1 full-bleed feature, then 2 side-by-side
                        var i = 0
                        val blocks = mutableListOf<List<Pair<Int, SessionPhoto>>>()
                        while (i < filteredPhotos.size) {
                            if (i % 3 == 0) {
                                blocks.add(listOf(i to filteredPhotos[i]))
                                i += 1
                            } else {
                                val pair = mutableListOf(i to filteredPhotos[i])
                                if (i + 1 < filteredPhotos.size) {
                                    pair.add((i + 1) to filteredPhotos[i + 1])
                                    i += 2
                                } else {
                                    i += 1
                                }
                                blocks.add(pair)
                            }
                        }
                        items(blocks.size, key = { "ed_$it" }) { idx ->
                            val block = blocks[idx]
                            if (block.size == 1) {
                                val (gIdx, photo) = block.first()
                                ClientPhotoTile(
                                    photo = photo,
                                    index = gIdx,
                                    aspect = 16f / 10f,
                                    onClick = { lightboxIndex = gIdx },
                                    onToggleFav = { onToggleFavorite(photo) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                ) {
                                    block.forEach { (gIdx, photo) ->
                                        ClientPhotoTile(
                                            photo = photo,
                                            index = gIdx,
                                            aspect = 4f / 5f,
                                            onClick = { lightboxIndex = gIdx },
                                            onToggleFav = { onToggleFavorite(photo) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (block.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    PresentationStyle.GALERIA -> {
                        // Museum wall framing with generous mat padding and plaque captions
                        items(filteredPhotos.size, key = { "gal_${filteredPhotos[it].id}" }) { index ->
                            val photo = filteredPhotos[index]
                            ClientPhotoTile(
                                photo = photo,
                                index = index,
                                aspect = 4f / 3f,
                                onClick = { lightboxIndex = index },
                                onToggleFav = { onToggleFavorite(photo) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 14.dp),
                            )
                        }
                    }

                    PresentationStyle.CINEMATOGRAFICO -> {
                        // Full-width widescreen letterboxed film frames
                        items(filteredPhotos.size, key = { "cin_${filteredPhotos[it].id}" }) { index ->
                            val photo = filteredPhotos[index]
                            ClientPhotoTile(
                                photo = photo,
                                index = index,
                                aspect = 16f / 9f,
                                onClick = { lightboxIndex = index },
                                onToggleFav = { onToggleFavorite(photo) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }

            // 5. PIXIESET CLIENT FOOTER
            item(key = "footer") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp, bottom = 28.dp, start = 24.dp, end = 24.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(28.dp))
                    MagallSetLogo(
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = studioName.ifBlank { "MagallSet" }.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${session.title} · Estilo ${activeStyle.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(20.dp))
                    EditorialGhostButton(
                        text = "Compartir catálogo web",
                        onClick = onShareCatalog,
                        borderColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.primary,
                        testTag = "footer_share_catalog_button",
                    )
                }
            }
        }
    }

    val openIndex = lightboxIndex
    if (openIndex != null && openIndex in filteredPhotos.indices) {
        PhotoLightboxDialog(
            photos = filteredPhotos,
            initialIndex = openIndex,
            onDismiss = { lightboxIndex = null },
            onToggleFavorite = onToggleFavorite,
        )
    }
}

@Composable
private fun ClientPhotoTile(
    photo: SessionPhoto,
    index: Int,
    aspect: Float,
    onClick: () -> Unit,
    onToggleFav: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalStyleTokens.current
    val shape = RoundedCornerShape(tokens.imageCorner)

    val containerModifier = if (tokens.showBorderGlow) {
        modifier
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(CyberCyan.copy(alpha = 0.6f), CyberViolet.copy(alpha = 0.5f))),
                shape = shape,
            )
            .background(MaterialTheme.colorScheme.surface)
    } else if (tokens.matPadding > 0.dp) {
        modifier
            .background(MaterialTheme.colorScheme.surface)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    } else {
        modifier
    }

    Column(
        modifier = containerModifier
            .clickable(onClick = onClick)
            .padding(tokens.matPadding),
    ) {
        // Cinematic top letterbox bar
        if (tokens.useLetterbox) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(Color.Black),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .clip(shape),
        ) {
            PhotoImage(
                url = photo.imageUrl,
                contentDescription = photo.title,
                modifier = Modifier.fillMaxSize(),
            )
            // Futuristic index HUD chip
            if (tokens.style == PresentationStyle.FUTURISTA) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(0.5.dp, CyberCyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = "IMG_${"%02d".format(index + 1)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            // Favorite heart button (48dp touch target)
            IconButton(
                onClick = onToggleFav,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .testTag("client_fav_${photo.id}"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f)),
                ) {
                    Icon(
                        imageVector = if (photo.clientFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (photo.clientFavorite) "Quitar de favoritas" else "Marcar como favorita",
                        tint = if (photo.clientFavorite) Color(0xFFF472B6) else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        if (tokens.useLetterbox) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(Color.Black),
            )
        }
        if (tokens.showPlaqueCaption) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
            ) {
                val prefix = if (tokens.useLetterbox) "FRAME ${"%02d".format(index + 1)} · " else ""
                Text(
                    text = "$prefix${photo.title}".let { if (tokens.uppercaseTitles) it.uppercase() else it },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = photo.cameraMeta ?: photo.setName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
