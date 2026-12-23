package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class LibraryEntry(
    @DocumentId val id: String = "",
    val mediaId: String = "",
    val mediaType: String = MediaType.MOVIE.name,
    val title: String = "",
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
    val releaseDateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: MediaType
        get() = MediaType.fromNameOrDefault(mediaType)

    val statusEnum: WatchStatus
        get() = WatchStatus.fromNameOrDefault(status)

    val priorityEnum: MediaPriority
        get() = MediaPriority.fromNameOrDefault(priority)

    fun toMediaItem(): MediaItem = MediaItem(
        id = mediaId.ifBlank { id },
        mediaType = typeEnum,
        title = title,
        creator = creator,
        overview = overview,
        releaseYear = releaseYear,
        releaseDateLabel = releaseDateLabel,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        trailerUrl = trailerUrl,
        communityRating = communityRating,
        genres = genres,
        availability = platforms.map { PlatformAvailability(name = it, accessType = AccessType.SUBSCRIPTION) },
        progressTotal = progressTotal,
        estimatedMinutes = estimatedMinutes
    )

    fun toCreateMap(): Map<String, Any> = mapOf(
        "mediaId" to sanitizeDocId(mediaId.ifBlank { id }),
        "mediaType" to typeEnum.name,
        "title" to title.trim().ifBlank { "Sin título" }.take(300),
        "creator" to creator.trim().take(200),
        "overview" to overview.trim().take(2000),
        "releaseYear" to releaseYear.trim().take(20),
        "posterUrl" to posterUrl.trim().take(600),
        "backdropUrl" to backdropUrl.trim().take(600),
        "trailerUrl" to trailerUrl.trim().take(600),
        "communityRating" to communityRating.coerceIn(0.0, 10.0),
        "genres" to genres.filter { it.isNotBlank() }.distinct().take(12),
        "platforms" to platforms.filter { it.isNotBlank() }.distinct().take(20),
        "status" to statusEnum.name,
        "favorite" to favorite,
        "releaseAlert" to releaseAlert,
        "userRating" to userRating.coerceIn(0.0, 5.0),
        "priority" to priorityEnum.name,
        "recommendedBy" to recommendedBy.trim().take(120),
        "personalNote" to personalNote.trim().take(1200),
        "moods" to moods.filter { it.isNotBlank() }.distinct().take(10),
        "progressCurrent" to progressCurrent.coerceIn(0, 100000),
        "progressTotal" to progressTotal.coerceIn(0, 100000),
        "seasonCurrent" to seasonCurrent.coerceIn(0, 200),
        "rewatchCount" to rewatchCount.coerceIn(0, 500),
        "estimatedMinutes" to estimatedMinutes.coerceIn(0, 100000),
        "customListIds" to customListIds.filter { it.isNotBlank() }.distinct().take(30),
        "releaseDateLabel" to releaseDateLabel.trim().take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "title" to title.trim().ifBlank { "Sin título" }.take(300),
        "creator" to creator.trim().take(200),
        "overview" to overview.trim().take(2000),
        "releaseYear" to releaseYear.trim().take(20),
        "posterUrl" to posterUrl.trim().take(600),
        "backdropUrl" to backdropUrl.trim().take(600),
        "trailerUrl" to trailerUrl.trim().take(600),
        "communityRating" to communityRating.coerceIn(0.0, 10.0),
        "genres" to genres.filter { it.isNotBlank() }.distinct().take(12),
        "platforms" to platforms.filter { it.isNotBlank() }.distinct().take(20),
        "status" to statusEnum.name,
        "favorite" to favorite,
        "releaseAlert" to releaseAlert,
        "userRating" to userRating.coerceIn(0.0, 5.0),
        "priority" to priorityEnum.name,
        "recommendedBy" to recommendedBy.trim().take(120),
        "personalNote" to personalNote.trim().take(1200),
        "moods" to moods.filter { it.isNotBlank() }.distinct().take(10),
        "progressCurrent" to progressCurrent.coerceIn(0, 100000),
        "progressTotal" to progressTotal.coerceIn(0, 100000),
        "seasonCurrent" to seasonCurrent.coerceIn(0, 200),
        "rewatchCount" to rewatchCount.coerceIn(0, 500),
        "estimatedMinutes" to estimatedMinutes.coerceIn(0, 100000),
        "customListIds" to customListIds.filter { it.isNotBlank() }.distinct().take(30),
        "releaseDateLabel" to releaseDateLabel.trim().take(40),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toBackupDto(): BackupLibraryEntryDto = BackupLibraryEntryDto(
        mediaId = mediaId.ifBlank { id },
        mediaType = typeEnum.name,
        title = title,
        creator = creator,
        overview = overview,
        releaseYear = releaseYear,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        trailerUrl = trailerUrl,
        communityRating = communityRating,
        genres = genres,
        platforms = platforms,
        status = statusEnum.name,
        favorite = favorite,
        releaseAlert = releaseAlert,
        userRating = userRating,
        priority = priorityEnum.name,
        recommendedBy = recommendedBy,
        personalNote = personalNote,
        moods = moods,
        progressCurrent = progressCurrent,
        progressTotal = progressTotal,
        seasonCurrent = seasonCurrent,
        rewatchCount = rewatchCount,
        estimatedMinutes = estimatedMinutes,
        customListIds = customListIds,
        releaseDateLabel = releaseDateLabel
    )

    companion object {
        fun fromMediaItem(item: MediaItem, status: WatchStatus = WatchStatus.WANT): LibraryEntry {
            val safeId = sanitizeDocId(item.id)
            return LibraryEntry(
                id = safeId,
                mediaId = safeId,
                mediaType = item.mediaType.name,
                title = item.title,
                creator = item.creator,
                overview = item.overview,
                releaseYear = item.releaseYear,
                posterUrl = item.posterUrl,
                backdropUrl = item.backdropUrl,
                trailerUrl = item.trailerUrl,
                communityRating = item.communityRating,
                genres = item.genres,
                platforms = item.platformNames,
                status = status.name,
                progressTotal = item.progressTotal,
                estimatedMinutes = item.estimatedMinutes,
                releaseDateLabel = item.releaseDateLabel
            )
        }

        fun fromBackupDto(dto: BackupLibraryEntryDto): LibraryEntry {
            val safeId = sanitizeDocId(dto.mediaId)
            return LibraryEntry(
                id = safeId,
                mediaId = safeId,
                mediaType = MediaType.fromNameOrDefault(dto.mediaType).name,
                title = dto.title,
                creator = dto.creator,
                overview = dto.overview,
                releaseYear = dto.releaseYear,
                posterUrl = dto.posterUrl,
                backdropUrl = dto.backdropUrl,
                trailerUrl = dto.trailerUrl,
                communityRating = dto.communityRating,
                genres = dto.genres,
                platforms = dto.platforms,
                status = WatchStatus.fromNameOrDefault(dto.status).name,
                favorite = dto.favorite,
                releaseAlert = dto.releaseAlert,
                userRating = dto.userRating,
                priority = MediaPriority.fromNameOrDefault(dto.priority).name,
                recommendedBy = dto.recommendedBy,
                personalNote = dto.personalNote,
                moods = dto.moods,
                progressCurrent = dto.progressCurrent,
                progressTotal = dto.progressTotal,
                seasonCurrent = dto.seasonCurrent,
                rewatchCount = dto.rewatchCount,
                estimatedMinutes = dto.estimatedMinutes,
                customListIds = dto.customListIds,
                releaseDateLabel = dto.releaseDateLabel
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CustomMediaList(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val accentHex: String = "#F5A623",
    val iconKey: String = "bookmark",
    val mediaFilter: String = "ALL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().ifBlank { "Mi lista" }.take(80),
        "description" to description.trim().take(400),
        "accentHex" to accentHex.trim().ifBlank { "#F5A623" }.take(12),
        "iconKey" to iconKey.trim().ifBlank { "bookmark" }.take(40),
        "mediaFilter" to normalizeMediaFilter(mediaFilter),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().ifBlank { "Mi lista" }.take(80),
        "description" to description.trim().take(400),
        "accentHex" to accentHex.trim().ifBlank { "#F5A623" }.take(12),
        "iconKey" to iconKey.trim().ifBlank { "bookmark" }.take(40),
        "mediaFilter" to normalizeMediaFilter(mediaFilter),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toBackupDto(): BackupCustomListDto = BackupCustomListDto(
        id = sanitizeDocId(id),
        name = name,
        description = description,
        accentHex = accentHex,
        iconKey = iconKey,
        mediaFilter = normalizeMediaFilter(mediaFilter)
    )
}

@Keep
@IgnoreExtraProperties
data class UserPreferencesDoc(
    @DocumentId val id: String = "profile",
    val subscribedPlatforms: List<String> = listOf("Netflix", "Prime Video", "Spotify", "Steam"),
    val regionCode: String = "ES",
    val themeMode: String = ThemeMode.DARK.name,
    val releaseNotificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val themeModeEnum: ThemeMode
        get() = ThemeMode.fromNameOrDefault(themeMode)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "subscribedPlatforms" to subscribedPlatforms.filter { it.isNotBlank() }.distinct().take(40),
        "regionCode" to regionCode.uppercase().take(5).ifBlank { "ES" },
        "themeMode" to themeModeEnum.name,
        "releaseNotificationsEnabled" to releaseNotificationsEnabled,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "subscribedPlatforms" to subscribedPlatforms.filter { it.isNotBlank() }.distinct().take(40),
        "regionCode" to regionCode.uppercase().take(5).ifBlank { "ES" },
        "themeMode" to themeModeEnum.name,
        "releaseNotificationsEnabled" to releaseNotificationsEnabled,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toBackupDto(): BackupPreferencesDto = BackupPreferencesDto(
        subscribedPlatforms = subscribedPlatforms,
        regionCode = regionCode,
        themeMode = themeModeEnum.name,
        releaseNotificationsEnabled = releaseNotificationsEnabled
    )
}

fun sanitizeDocId(raw: String): String {
    val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").trim('_').take(120)
    return cleaned.ifBlank { "item_${System.currentTimeMillis()}" }
}

private fun normalizeMediaFilter(raw: String): String {
    val allowed = setOf("ALL", "MOVIE", "SERIES", "BOOK", "MUSIC", "GAME")
    val upper = raw.uppercase()
    return if (upper in allowed) upper else "ALL"
}
