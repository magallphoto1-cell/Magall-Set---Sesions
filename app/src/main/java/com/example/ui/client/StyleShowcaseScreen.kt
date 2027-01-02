package com.example.ui.client

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PresentationStyle
import com.example.data.PresetMedia
import com.example.data.ThemePreference
import com.example.ui.components.MagallSetLogo
import com.example.ui.components.PhotoImage
import com.example.ui.components.ThemeSegmentedControl
import com.example.ui.components.parseHexColor

@Composable
fun StyleShowcaseScreen(
    currentStyle: PresentationStyle,
    currentTheme: ThemePreference,
    onSelectStyle: (PresentationStyle) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.TopCenter),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MagallSetLogo(
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "ESTILOS DE PRESENTACIÓN",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Personaliza tu catálogo editorial y el tema claro/oscuro",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                ThemeSegmentedControl(
                    selected = currentTheme,
                    onSelect = onSelectTheme,
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            items(PresentationStyle.entries, key = { it.name }) { style ->
                val selected = style == currentStyle
                val previewImg = when (style) {
                    PresentationStyle.MINIMALISTA -> PresetMedia.SAMPLE_MINIMAL
                    PresentationStyle.FUTURISTA -> PresetMedia.SAMPLE_FUTURISTIC
                    PresentationStyle.EDITORIAL -> PresetMedia.HERO_EDITORIAL
                    PresentationStyle.GALERIA -> PresetMedia.SAMPLE_MINIMAL
                    PresentationStyle.CINEMATOGRAFICO -> PresetMedia.SAMPLE_CLASSIC
                }
                val corner = if (style == PresentationStyle.FUTURISTA) 16.dp else 2.dp
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("showcase_style_${style.name.lowercase()}")
                        .clickable { onSelectStyle(style) },
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 8.5f)
                                .then(
                                    if (style == PresentationStyle.GALERIA) Modifier.padding(14.dp)
                                    else Modifier
                                )
                                .clip(RoundedCornerShape(if (style == PresentationStyle.FUTURISTA) 12.dp else 0.dp))
                                .then(
                                    if (style == PresentationStyle.CINEMATOGRAFICO)
                                        Modifier.border(8.dp, Color.Black)
                                    else Modifier
                                ),
                        ) {
                            PhotoImage(
                                url = previewImg,
                                contentDescription = style.displayName,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Black.copy(0.15f), Color.Black.copy(0.62f))
                                        )
                                    )
                            )
                            Text(
                                text = style.displayName.uppercase(),
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                                modifier = Modifier.align(Alignment.Center),
                            )
                            if (selected) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp)
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                ) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Activo",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(style.previewAccentHex)),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = style.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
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
