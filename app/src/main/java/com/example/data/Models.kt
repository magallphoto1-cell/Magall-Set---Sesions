package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PresentationStyle(
    val displayName: String,
    val subtitle: String,
    val previewAccentHex: String,
) {
    MINIMALISTA(
        displayName = "Minimalista",
        subtitle = "Estilo Pixieset clásico · Alabastro, serif fina y líneas puras",
        previewAccentHex = "#121214",
    ),
    FUTURISTA(
        displayName = "Futurista",
        subtitle = "Cristal y neón cian/violeta · Tipografía técnica y HUD",
        previewAccentHex = "#38BDF8",
    ),
    EDITORIAL(
        displayName = "Editorial",
        subtitle = "Revista de autor · Pliegos asimétricos y tonos cálidos",
        previewAccentHex = "#B56A45",
    ),
    GALERIA(
        displayName = "Galería",
        subtitle = "Museo contemporáneo · Paspartú blanco y placa curatorial",
        previewAccentHex = "#5E5E5A",
    ),
    CINEMATOGRAFICO(
        displayName = "Cinematográfico",
        subtitle = "Formato panóramico · Marcos de película e índice de fotograma",
        previewAccentHex = "#E8A84C",
    );

    companion object {
        fun fromRaw(raw: String?): PresentationStyle =
            entries.firstOrNull { it.name == raw } ?: MINIMALISTA
    }
}

enum class ThemePreference(val displayName: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Oscuro");

    companion object {
        fun fromRaw(raw: String?): ThemePreference =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class SessionCategory(val displayName: String) {
    BODAS("Bodas"),
    RETRATOS("Retratos"),
    MODA("Moda"),
    ARQUITECTURA("Arquitectura"),
    PRODUCTO("Producto"),
    EVENTOS("Eventos");

    companion object {
        fun fromRaw(raw: String?): SessionCategory =
            entries.firstOrNull { it.name == raw } ?: RETRATOS
    }
}

enum class PhotoAspect(val wireValue: String, val ratio: Float) {
    LANDSCAPE("4:3", 4f / 3f),
    PORTRAIT("3:4", 3f / 4f),
    WIDE("16:9", 16f / 9f),
    SQUARE("1:1", 1f);

    companion object {
        fun fromRaw(raw: String?): PhotoAspect =
            entries.firstOrNull { it.wireValue == raw } ?: LANDSCAPE
    }
}

@Keep
@IgnoreExtraProperties
data class PhotographerProfile(
    @DocumentId val id: String = "info",
    val userId: String = "",
    val studioName: String = "MagallSet",
    val tagline: String? = "Fotografía Editorial & Colecciones Digitales",
    val contactEmail: String? = null,
    val instagramHandle: String? = null,
    val websiteUrl: String? = null,
    val defaultPresentationStyle: String = PresentationStyle.MINIMALISTA.name,
    val themePreference: String = ThemePreference.SYSTEM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val styleEnum: PresentationStyle get() = PresentationStyle.fromRaw(defaultPresentationStyle)
    val themeEnum: ThemePreference get() = ThemePreference.fromRaw(themePreference)
}

@Keep
@IgnoreExtraProperties
data class PhotoSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val clientName: String = "",
    val category: String = SessionCategory.RETRATOS.name,
    val presentationStyle: String = PresentationStyle.MINIMALISTA.name,
    val shareCode: String = "",
    val sessionDate: String = "",
    val description: String? = null,
    val coverImageUrl: String = PresetMedia.HERO_EDITORIAL,
    val externalCatalogUrl: String? = null,
    val sets: List<String> = listOf("Destacados", "Retratos", "Detalles"),
    val photoCount: Long = 0L,
    val favoriteCount: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: SessionCategory get() = SessionCategory.fromRaw(category)
    val styleEnum: PresentationStyle get() = PresentationStyle.fromRaw(presentationStyle)
}

@Keep
@IgnoreExtraProperties
data class SessionPhoto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val title: String = "",
    val setName: String = "Destacados",
    val caption: String? = null,
    val imageUrl: String = PresetMedia.HERO_EDITORIAL,
    val aspectRatio: String = PhotoAspect.LANDSCAPE.wireValue,
    val cameraMeta: String? = null,
    val sortOrder: Long = 0L,
    val clientFavorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val aspectEnum: PhotoAspect get() = PhotoAspect.fromRaw(aspectRatio)
    val isWebShareable: Boolean
        get() = imageUrl.startsWith("https://") || imageUrl.startsWith("http://")
}

object PresetMedia {
    const val HERO_EDITORIAL = "preset:hero_editorial"
    const val SAMPLE_MINIMAL = "preset:minimal"
    const val SAMPLE_FUTURISTIC = "preset:futuristic"
    const val SAMPLE_CLASSIC = "preset:classic"

    val allPresets = listOf(
        HERO_EDITORIAL to "Patio Travertino (Editorial)",
        SAMPLE_MINIMAL to "Cerámica y Lino (Minimalista)",
        SAMPLE_FUTURISTIC to "Atrio Cian (Futurista)",
        SAMPLE_CLASSIC to "Terraza Nocturna (Clásico)",
    )
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
