package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PresetMedia

fun presetResId(url: String): Int? = when (url) {
    PresetMedia.HERO_EDITORIAL -> R.drawable.img_hero_editorial
    PresetMedia.SAMPLE_MINIMAL -> R.drawable.img_sample_minimal
    PresetMedia.SAMPLE_FUTURISTIC -> R.drawable.img_sample_futuristic
    PresetMedia.SAMPLE_CLASSIC -> R.drawable.img_sample_classic
    else -> null
}

@Composable
fun PhotoImage(
    url: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val presetId = presetResId(url)
    val inspection = LocalInspectionMode.current
    val previewPainter = if (inspection) {
        painterResource(presetId ?: R.drawable.img_hero_editorial)
    } else {
        null
    }

    val model: Any = presetId ?: url.ifBlank { R.drawable.img_hero_editorial }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = painterResource(R.drawable.img_hero_editorial),
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
