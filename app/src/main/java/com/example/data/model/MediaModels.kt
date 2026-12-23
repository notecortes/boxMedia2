package com.example.data.model

import com.squareup.moshi.JsonClass

enum class MediaType(
    val labelEs: String,
    val pluralEs: String,
    val progressUnitEs: String,
    val defaultMinutes: Int
) {
    MOVIE("Película", "Películas", "min", 120),
    SERIES("Serie", "Series", "ep.", 480),
    BOOK("Libro", "Libros", "págs.", 360),
    MUSIC("Música", "Música", "pistas", 48),
    GAME("Videojuego", "Videojuegos", "horas", 900);

    companion object {
        fun fromNameOrDefault(raw: String?, default: MediaType = MOVIE): MediaType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
    }
}

enum class WatchStatus(val labelEs: String) {
    WANT("Pendiente"),
    IN_PROGRESS("En curso"),
    COMPLETED("Completado"),
    DROPPED("Abandonado");

    companion object {
        fun fromNameOrDefault(raw: String?, default: WatchStatus = WANT): WatchStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
    }
}

enum class MediaPriority(val labelEs: String, val weight: Int) {
    LOW("Baja", 1),
    MEDIUM("Media", 2),
    HIGH("Alta", 4);

    companion object {
        fun fromNameOrDefault(raw: String?, default: MediaPriority = MEDIUM): MediaPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
    }
}

enum class ThemeMode(val labelEs: String) {
    DARK("Oscuro"),
    LIGHT("Claro"),
    SYSTEM("Sistema");

    companion object {
        fun fromNameOrDefault(raw: String?, default: ThemeMode = DARK): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
    }
}

enum class AccessType(val labelEs: String) {
    SUBSCRIPTION("Suscripción"),
    RENT("Alquiler"),
    BUY("Compra"),
    FREE("Gratis / Abierto")
}

data class PlatformAvailability(
    val name: String,
    val accessType: AccessType,
    val priceLabel: String? = null,
    val deepLinkUrl: String? = null,
    val logoUrl: String? = null
)

data class MediaItem(
    val id: String,
    val mediaType: MediaType,
    val title: String,
    val creator: String = "",
    val overview: String = "",
    val releaseYear: String = "",
    val releaseDateLabel: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val trailerUrl: String = "",
    val communityRating: Double = 0.0,
    val genres: List<String> = emptyList(),
    val availability: List<PlatformAvailability> = emptyList(),
    val progressTotal: Int = 0,
    val estimatedMinutes: Int = mediaType.defaultMinutes,
    val sourceLabel: String = ""
) {
    val platformNames: List<String>
        get() = availability.map { it.name }.distinct()
}

data class ReleaseEvent(
    val mediaItem: MediaItem,
    val releaseDateLabel: String,
    val platformBadge: String,
    val isUpcoming: Boolean
)

data class AiRecommendation(
    val title: String,
    val mediaType: MediaType,
    val creator: String,
    val year: String,
    val matchScore: Int,
    val whyItFits: String,
    val suggestedPlatform: String,
    val moodTag: String
)

data class MediaStats(
    val totalItems: Int = 0,
    val completedCount: Int = 0,
    val inProgressCount: Int = 0,
    val wantCount: Int = 0,
    val favoritesCount: Int = 0,
    val alertsCount: Int = 0,
    val averageUserRating: Double = 0.0,
    val countByType: Map<MediaType, Int> = emptyMap(),
    val completedByType: Map<MediaType, Int> = emptyMap(),
    val ratingHistogram: Map<Int, Int> = emptyMap(),
    val topPlatforms: List<Pair<String, Int>> = emptyList(),
    val topGenres: List<Pair<String, Int>> = emptyList(),
    val topRecommenders: List<Pair<String, Int>> = emptyList(),
    val completedHours: Int = 0,
    val backlogHours: Int = 0,
    val totalRewatches: Int = 0
)

data class RouletteFilter(
    val mediaType: MediaType? = null,
    val mood: String? = null,
    val maxMinutes: Int? = null,
    val onlyMyPlatforms: Boolean = false,
    val highPriorityOnly: Boolean = false
)

enum class LibrarySort(val labelEs: String) {
    RECENT("Recientes"),
    PRIORITY("Prioridad"),
    RATING("Mi nota"),
    TITLE("Título A-Z")
}

object CatalogConstants {
    val DEFAULT_PLATFORMS: List<String> = listOf(
        "Netflix",
        "Prime Video",
        "Disney+",
        "Max",
        "Apple TV+",
        "Filmin",
        "Movistar+",
        "SkyShowtime",
        "Spotify",
        "Apple Music",
        "YouTube Music",
        "Kindle",
        "Open Library",
        "Audible",
        "Steam",
        "Epic Games",
        "Xbox Game Pass",
        "PlayStation Plus",
        "Nintendo eShop",
        "GOG"
    )

    val DEFAULT_MOODS: List<String> = listOf(
        "Intenso",
        "Relajado",
        "Mind-bending",
        "Nostálgico",
        "Para desconectar",
        "Obra maestra",
        "Fin de semana",
        "Con amigos",
        "Nocturno",
        "Inspirador"
    )

    val SUPPORTED_REGIONS: List<Pair<String, String>> = listOf(
        "ES" to "España",
        "MX" to "México",
        "AR" to "Argentina",
        "CO" to "Colombia",
        "CL" to "Chile",
        "US" to "Estados Unidos"
    )

    val LIST_ACCENTS: List<String> = listOf(
        "#F5A623",
        "#E06D53",
        "#4CC38A",
        "#5B8DEF",
        "#C77DFF",
        "#F4607E"
    )
}

@JsonClass(generateAdapter = true)
data class BackupLibraryEntryDto(
    val mediaId: String,
    val mediaType: String,
    val title: String,
    val creator: String = "",
    val overview: String = "",
    val releaseYear: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val trailerUrl: String = "",
    val communityRating: Double = 0.0,
    val genres: List<String> = emptyList(),
    val platforms: List<String> = emptyList(),
    val status: String = WatchStatus.WANT.name,
    val favorite: Boolean = false,
    val releaseAlert: Boolean = false,
    val userRating: Double = 0.0,
    val priority: String = MediaPriority.MEDIUM.name,
    val recommendedBy: String = "",
    val personalNote: String = "",
    val moods: List<String> = emptyList(),
    val progressCurrent: Int = 0,
    val progressTotal: Int = 0,
    val seasonCurrent: Int = 1,
    val rewatchCount: Int = 0,
    val estimatedMinutes: Int = 120,
    val customListIds: List<String> = emptyList(),
    val releaseDateLabel: String = ""
)

@JsonClass(generateAdapter = true)
data class BackupCustomListDto(
    val id: String,
    val name: String,
    val description: String = "",
    val accentHex: String = "#F5A623",
    val iconKey: String = "bookmark",
    val mediaFilter: String = "ALL"
)

@JsonClass(generateAdapter = true)
data class BackupPreferencesDto(
    val subscribedPlatforms: List<String> = emptyList(),
    val regionCode: String = "ES",
    val themeMode: String = ThemeMode.DARK.name,
    val releaseNotificationsEnabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class BackupSnapshot(
    val schemaVersion: Int = 1,
    val appName: String = "boxMedia",
    val exportedAtEpochMs: Long = 0L,
    val libraryItems: List<BackupLibraryEntryDto> = emptyList(),
    val customLists: List<BackupCustomListDto> = emptyList(),
    val preferences: BackupPreferencesDto = BackupPreferencesDto()
)
