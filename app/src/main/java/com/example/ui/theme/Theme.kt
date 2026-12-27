package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.PresentationStyle
import com.example.data.ThemePreference

@Immutable
data class StyleTokens(
    val style: PresentationStyle,
    val imageCorner: Dp,
    val cardCorner: Dp,
    val buttonCorner: Dp,
    val gridGutter: Dp,
    val matPadding: Dp,
    val showBorderGlow: Boolean,
    val useLetterbox: Boolean,
    val showPlaqueCaption: Boolean,
    val uppercaseTitles: Boolean,
    val isDark: Boolean,
)

val LocalStyleTokens = staticCompositionLocalOf {
    StyleTokens(
        style = PresentationStyle.MINIMALISTA,
        imageCorner = 0.dp,
        cardCorner = 2.dp,
        buttonCorner = 0.dp,
        gridGutter = 4.dp,
        matPadding = 0.dp,
        showBorderGlow = false,
        useLetterbox = false,
        showPlaqueCaption = false,
        uppercaseTitles = true,
        isDark = false,
    )
}

fun tokensFor(style: PresentationStyle, dark: Boolean): StyleTokens = when (style) {
    PresentationStyle.MINIMALISTA -> StyleTokens(
        style = style,
        imageCorner = 0.dp,
        cardCorner = 2.dp,
        buttonCorner = 0.dp,
        gridGutter = 4.dp,
        matPadding = 0.dp,
        showBorderGlow = false,
        useLetterbox = false,
        showPlaqueCaption = false,
        uppercaseTitles = true,
        isDark = dark,
    )
    PresentationStyle.FUTURISTA -> StyleTokens(
        style = style,
        imageCorner = 12.dp,
        cardCorner = 16.dp,
        buttonCorner = 24.dp,
        gridGutter = 10.dp,
        matPadding = 0.dp,
        showBorderGlow = true,
        useLetterbox = false,
        showPlaqueCaption = false,
        uppercaseTitles = true,
        isDark = dark,
    )
    PresentationStyle.EDITORIAL -> StyleTokens(
        style = style,
        imageCorner = 2.dp,
        cardCorner = 4.dp,
        buttonCorner = 2.dp,
        gridGutter = 12.dp,
        matPadding = 0.dp,
        showBorderGlow = false,
        useLetterbox = false,
        showPlaqueCaption = true,
        uppercaseTitles = false,
        isDark = dark,
    )
    PresentationStyle.GALERIA -> StyleTokens(
        style = style,
        imageCorner = 0.dp,
        cardCorner = 0.dp,
        buttonCorner = 0.dp,
        gridGutter = 16.dp,
        matPadding = 12.dp,
        showBorderGlow = false,
        useLetterbox = false,
        showPlaqueCaption = true,
        uppercaseTitles = true,
        isDark = dark,
    )
    PresentationStyle.CINEMATOGRAFICO -> StyleTokens(
        style = style,
        imageCorner = 0.dp,
        cardCorner = 0.dp,
        buttonCorner = 0.dp,
        gridGutter = 14.dp,
        matPadding = 0.dp,
        showBorderGlow = false,
        useLetterbox = true,
        showPlaqueCaption = true,
        uppercaseTitles = true,
        isDark = dark,
    )
}

@Composable
fun MagallSetTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    presentationStyle: PresentationStyle = PresentationStyle.MINIMALISTA,
    content: @Composable () -> Unit,
) {
    val isDark = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = when (presentationStyle) {
        PresentationStyle.MINIMALISTA -> if (isDark) MinimalDarkColors else MinimalLightColors
        PresentationStyle.FUTURISTA -> if (isDark) FuturisticDarkColors else FuturisticLightColors
        PresentationStyle.EDITORIAL -> if (isDark) EditorialDarkColors else EditorialLightColors
        PresentationStyle.GALERIA -> if (isDark) GalleryDarkColors else GalleryLightColors
        PresentationStyle.CINEMATOGRAFICO -> if (isDark) CinemaDarkColors else CinemaLightColors
    }

    val tokens = tokensFor(presentationStyle, isDark)
    val shapes = Shapes(
        small = RoundedCornerShape(tokens.buttonCorner),
        medium = RoundedCornerShape(tokens.cardCorner),
        large = RoundedCornerShape(if (presentationStyle == PresentationStyle.FUTURISTA) 20.dp else 4.dp),
    )

    CompositionLocalProvider(LocalStyleTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyForStyle(presentationStyle),
            shapes = shapes,
            content = content,
        )
    }
}
