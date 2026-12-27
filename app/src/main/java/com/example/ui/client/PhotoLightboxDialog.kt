package com.example.ui.client

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.SessionPhoto
import com.example.ui.components.PhotoImage

@Composable
fun PhotoLightboxDialog(
    photos: List<SessionPhoto>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    onToggleFavorite: (SessionPhoto) -> Unit,
) {
    if (photos.isEmpty()) return

    val safeInitial = initialIndex.coerceIn(0, photos.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { photos.size })
    val currentPhoto = photos.getOrNull(pagerState.currentPage)
    var currentPageZoomed by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        currentPageZoomed = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !currentPageZoomed,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val photo = photos[page]
                var scale by remember(photo.id) { mutableFloatStateOf(1f) }
                var offset by remember(photo.id) { mutableStateOf(Offset.Zero) }
                var containerSize by remember { mutableStateOf(IntSize.Zero) }

                LaunchedEffect(page, pagerState.currentPage) {
                    if (page != pagerState.currentPage) {
                        scale = 1f
                        offset = Offset.Zero
                    }
                }

                fun clampOffset(targetOffset: Offset, targetScale: Float): Offset {
                    if (targetScale <= 1f) return Offset.Zero
                    val maxX = (containerSize.width * (targetScale - 1f)) / 2f
                    val maxY = (containerSize.height * (targetScale - 1f)) / 2f
                    return Offset(
                        x = targetOffset.x.coerceIn(-maxX, maxX),
                        y = targetOffset.y.coerceIn(-maxY, maxY),
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { containerSize = it }
                        .pointerInput(photo.id) {
                            detectTapGestures(
                                onDoubleTap = {
                                    val nextScale = if (scale > 1.05f) 1f else 2.2f
                                    scale = nextScale
                                    offset = Offset.Zero
                                    if (page == pagerState.currentPage) {
                                        currentPageZoomed = nextScale > 1.05f
                                    }
                                },
                            )
                        }
                        .pointerInput(photo.id) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pointerCount = event.changes.count { it.pressed }
                                    if (pointerCount >= 2 || scale > 1.01f) {
                                        val zoom = event.calculateZoom()
                                        val pan = event.calculatePan()
                                        val nextScale = (scale * zoom).coerceIn(1f, 3.5f)
                                        val nextOffset = clampOffset(offset + pan, nextScale)
                                        scale = nextScale
                                        offset = nextOffset
                                        if (page == pagerState.currentPage) {
                                            currentPageZoomed = nextScale > 1.01f
                                        }
                                        if (pointerCount >= 2 || nextScale > 1.01f) {
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                ) {
                    PhotoImage(
                        url = photo.imageUrl,
                        contentDescription = photo.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y,
                            ),
                    )
                }
            }

            // Top controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "${"%02d".format(pagerState.currentPage + 1)} / ${"%02d".format(photos.size)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(start = 8.dp),
                )
                Row {
                    if (currentPhoto != null) {
                        IconButton(onClick = { onToggleFavorite(currentPhoto) }) {
                            Icon(
                                imageVector = if (currentPhoto.clientFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favorita",
                                tint = if (currentPhoto.clientFavorite) Color(0xFFF472B6) else Color.White,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar visor",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }

            // Bottom EXIF & title caption
            if (currentPhoto != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                ) {
                    Text(
                        text = currentPhoto.title.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    if (!currentPhoto.cameraMeta.isNullOrBlank()) {
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = currentPhoto.cameraMeta,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
