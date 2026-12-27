package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// --- Shared Neutral Tokens ---
val InkBlack = Color(0xFF121214)
val PureWhite = Color(0xFFFFFFFF)
val SoftAlabaster = Color(0xFFFAF9F6)
val LinenMist = Color(0xFFF2EFE9)
val StoneLine = Color(0xFFE2DDD3)
val SlateMuted = Color(0xFF6B6A66)
val ObsidianBase = Color(0xFF0E0E11)
val CharcoalSurface = Color(0xFF17171B)
val CharcoalCard = Color(0xFF1F1F25)
val DarkLine = Color(0xFF2D2D36)
val ChampagneGold = Color(0xFFD8B477)
val DeepBronze = Color(0xFF8C6A36)

// --- Futuristic Tokens ---
val CyberVoid = Color(0xFF070A12)
val CyberSurface = Color(0xFF0E1422)
val CyberCard = Color(0xFF141D30)
val CyberCyan = Color(0xFF38BDF8)
val CyberViolet = Color(0xFF818CF8)
val CyberIce = Color(0xFFF3F7FD)
val CyberIceSurface = Color(0xFFE8F0FA)

// --- Editorial Tokens ---
val PaperCream = Color(0xFFFBF7F0)
val WarmSand = Color(0xFFF0E8DA)
val EspressoDark = Color(0xFF1A1412)
val EspressoSurface = Color(0xFF241C18)
val TerracottaAccent = Color(0xFFB56A45)

// --- Cinema Tokens ---
val CinemaBlack = Color(0xFF09090B)
val CinemaSlate = Color(0xFF131317)
val CinemaAmber = Color(0xFFE8A84C)
val CinemaLightBg = Color(0xFFF5F3EF)

// --- Gallery Tokens ---
val GalleryWallLight = Color(0xFFF7F7F5)
val GalleryMatLight = Color(0xFFFFFFFF)
val GalleryWallDark = Color(0xFF141416)
val GalleryMatDark = Color(0xFF1E1E22)
val GalleryAccent = Color(0xFF2B2B2E)

val MinimalLightColors: ColorScheme = lightColorScheme(
    primary = InkBlack,
    onPrimary = PureWhite,
    primaryContainer = LinenMist,
    onPrimaryContainer = InkBlack,
    secondary = DeepBronze,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFF4EBDC),
    onSecondaryContainer = InkBlack,
    tertiary = SlateMuted,
    onTertiary = PureWhite,
    background = SoftAlabaster,
    onBackground = InkBlack,
    surface = SoftAlabaster,
    onSurface = InkBlack,
    surfaceVariant = LinenMist,
    onSurfaceVariant = SlateMuted,
    outline = StoneLine,
    outlineVariant = Color(0xFFEAE6DE),
    error = Color(0xFFBA1A1A),
    onError = PureWhite,
)

val MinimalDarkColors: ColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = InkBlack,
    primaryContainer = Color(0xFF2B241A),
    onPrimaryContainer = ChampagneGold,
    secondary = Color(0xFFE5E2DC),
    onSecondary = ObsidianBase,
    secondaryContainer = CharcoalCard,
    onSecondaryContainer = Color(0xFFF2EFE9),
    tertiary = Color(0xFF9C9A94),
    onTertiary = ObsidianBase,
    background = ObsidianBase,
    onBackground = Color(0xFFF5F3EE),
    surface = CharcoalSurface,
    onSurface = Color(0xFFF5F3EE),
    surfaceVariant = CharcoalCard,
    onSurfaceVariant = Color(0xFFA8A59E),
    outline = DarkLine,
    outlineVariant = Color(0xFF23232A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

val FuturisticLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF4F46E5),
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    background = CyberIce,
    onBackground = Color(0xFF0B1220),
    surface = PureWhite,
    onSurface = Color(0xFF0B1220),
    surfaceVariant = CyberIceSurface,
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
)

val FuturisticDarkColors: ColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = Color(0xFF04131E),
    primaryContainer = Color(0xFF0F2940),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = CyberViolet,
    onSecondary = Color(0xFF0B0A1F),
    secondaryContainer = Color(0xFF1E2248),
    onSecondaryContainer = Color(0xFFC7D2FE),
    background = CyberVoid,
    onBackground = Color(0xFFF1F5F9),
    surface = CyberSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = CyberCard,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF25344F),
    outlineVariant = Color(0xFF1A253B),
)

val EditorialLightColors: ColorScheme = lightColorScheme(
    primary = EspressoDark,
    onPrimary = PaperCream,
    primaryContainer = WarmSand,
    onPrimaryContainer = EspressoDark,
    secondary = TerracottaAccent,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFF3E2D8),
    onSecondaryContainer = Color(0xFF4A2511),
    background = PaperCream,
    onBackground = EspressoDark,
    surface = PaperCream,
    onSurface = EspressoDark,
    surfaceVariant = WarmSand,
    onSurfaceVariant = Color(0xFF6B5D54),
    outline = Color(0xFFDCD2C2),
    outlineVariant = Color(0xFFEAE2D6),
)

val EditorialDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFE4B98E),
    onPrimary = EspressoDark,
    primaryContainer = Color(0xFF3A2820),
    onPrimaryContainer = Color(0xFFF3DCC5),
    secondary = TerracottaAccent,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFF3E261B),
    onSecondaryContainer = Color(0xFFF2C9B5),
    background = EspressoDark,
    onBackground = Color(0xFFF5EDE3),
    surface = EspressoSurface,
    onSurface = Color(0xFFF5EDE3),
    surfaceVariant = Color(0xFF2F2520),
    onSurfaceVariant = Color(0xFFB5A59A),
    outline = Color(0xFF453730),
    outlineVariant = Color(0xFF322722),
)

val GalleryLightColors: ColorScheme = lightColorScheme(
    primary = GalleryAccent,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFEBEBE7),
    onPrimaryContainer = InkBlack,
    secondary = Color(0xFF5E5E5A),
    onSecondary = PureWhite,
    background = GalleryWallLight,
    onBackground = InkBlack,
    surface = GalleryMatLight,
    onSurface = InkBlack,
    surfaceVariant = Color(0xFFEDEDEA),
    onSurfaceVariant = Color(0xFF63635E),
    outline = Color(0xFFD9D9D3),
    outlineVariant = Color(0xFFE8E8E3),
)

val GalleryDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFEAEAE6),
    onPrimary = InkBlack,
    primaryContainer = Color(0xFF2A2A2F),
    onPrimaryContainer = Color(0xFFF5F5F2),
    secondary = Color(0xFFA0A09A),
    onSecondary = InkBlack,
    background = GalleryWallDark,
    onBackground = Color(0xFFF2F2EE),
    surface = GalleryMatDark,
    onSurface = Color(0xFFF2F2EE),
    surfaceVariant = Color(0xFF28282D),
    onSurfaceVariant = Color(0xFF9F9FA6),
    outline = Color(0xFF35353C),
    outlineVariant = Color(0xFF26262C),
)

val CinemaLightColors: ColorScheme = lightColorScheme(
    primary = InkBlack,
    onPrimary = CinemaLightBg,
    primaryContainer = Color(0xFFE7E2D8),
    onPrimaryContainer = InkBlack,
    secondary = Color(0xFFB8741E),
    onSecondary = PureWhite,
    background = CinemaLightBg,
    onBackground = InkBlack,
    surface = Color(0xFFFBF9F5),
    onSurface = InkBlack,
    surfaceVariant = Color(0xFFECE7DD),
    onSurfaceVariant = Color(0xFF625D54),
    outline = Color(0xFFD6D0C4),
    outlineVariant = Color(0xFFE6E1D7),
)

val CinemaDarkColors: ColorScheme = darkColorScheme(
    primary = CinemaAmber,
    onPrimary = CinemaBlack,
    primaryContainer = Color(0xFF2E2212),
    onPrimaryContainer = CinemaAmber,
    secondary = Color(0xFFE2E0DB),
    onSecondary = CinemaBlack,
    background = CinemaBlack,
    onBackground = Color(0xFFF4F1EC),
    surface = CinemaSlate,
    onSurface = Color(0xFFF4F1EC),
    surfaceVariant = Color(0xFF1E1E24),
    onSurfaceVariant = Color(0xFF9B9891),
    outline = Color(0xFF303039),
    outlineVariant = Color(0xFF222229),
)
