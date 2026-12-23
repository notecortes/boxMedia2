package com.example.domain

import com.example.data.model.LibraryEntry
import com.example.data.model.LibrarySort
import com.example.data.model.MediaItem
import com.example.data.model.MediaStats
import com.example.data.model.MediaType
import com.example.data.model.RouletteFilter
import com.example.data.model.WatchStatus
import com.google.firebase.Timestamp
import kotlin.math.roundToInt
import kotlin.random.Random

object MediaAnalyticsEngine {

    fun computeStats(entries: List<LibraryEntry>): MediaStats {
        if (entries.isEmpty()) return MediaStats()

        var completedCount = 0
        var inProgressCount = 0
        var wantCount = 0
        var favoritesCount = 0
        var alertsCount = 0
        var ratingSum = 0.0
        var ratedCount = 0
        var completedMinutes = 0L
        var backlogMinutes = 0L
        var totalRewatches = 0

        val countByType = LinkedHashMap<MediaType, Int>(MediaType.entries.size)
        val completedByType = LinkedHashMap<MediaType, Int>(MediaType.entries.size)
        for (t in MediaType.entries) {
            countByType[t] = 0
            completedByType[t] = 0
        }

        val ratingHistogram = LinkedHashMap<Int, Int>(5)
        for (star in 1..5) ratingHistogram[star] = 0

        val platformCounts = HashMap<String, Int>(32)
        val genreCounts = HashMap<String, Int>(32)
        val recommenderCounts = HashMap<String, Int>(16)

        for (entry in entries) {
            val type = entry.typeEnum
            val status = entry.statusEnum
            countByType[type] = (countByType[type] ?: 0) + 1

            when (status) {
                WatchStatus.COMPLETED -> {
                    completedCount++
                    completedByType[type] = (completedByType[type] ?: 0) + 1
                    val multiplier = 1 + entry.rewatchCount.coerceAtLeast(0)
                    completedMinutes += entry.estimatedMinutes.coerceAtLeast(15).toLong() * multiplier
                }
                WatchStatus.IN_PROGRESS -> {
                    inProgressCount++
                    backlogMinutes += (entry.estimatedMinutes.coerceAtLeast(15) / 2).toLong()
                }
                WatchStatus.WANT -> {
                    wantCount++
                    backlogMinutes += entry.estimatedMinutes.coerceAtLeast(15).toLong()
                }
                WatchStatus.DROPPED -> Unit
            }

            if (entry.favorite) favoritesCount++
            if (entry.releaseAlert) alertsCount++
            totalRewatches += entry.rewatchCount.coerceAtLeast(0)

            if (entry.userRating > 0.0) {
                ratingSum += entry.userRating
                ratedCount++
                val bucket = entry.userRating.roundToInt().coerceIn(1, 5)
                ratingHistogram[bucket] = (ratingHistogram[bucket] ?: 0) + 1
            }

            for (platform in entry.platforms) {
                if (platform.isNotBlank()) {
                    platformCounts[platform] = (platformCounts[platform] ?: 0) + 1
                }
            }
            for (genre in entry.genres) {
                if (genre.isNotBlank()) {
                    genreCounts[genre] = (genreCounts[genre] ?: 0) + 1
                }
            }
            val rec = entry.recommendedBy.trim()
            if (rec.isNotEmpty()) {
                recommenderCounts[rec] = (recommenderCounts[rec] ?: 0) + 1
            }
        }

        val avgRating = if (ratedCount > 0) ratingSum / ratedCount else 0.0

        return MediaStats(
            totalItems = entries.size,
            completedCount = completedCount,
            inProgressCount = inProgressCount,
            wantCount = wantCount,
            favoritesCount = favoritesCount,
            alertsCount = alertsCount,
            averageUserRating = avgRating,
            countByType = countByType,
            completedByType = completedByType,
            ratingHistogram = ratingHistogram,
            topPlatforms = platformCounts.entries
                .sortedByDescending { it.value }
                .take(6)
                .map { it.key to it.value },
            topGenres = genreCounts.entries
                .sortedByDescending { it.value }
                .take(6)
                .map { it.key to it.value },
            topRecommenders = recommenderCounts.entries
                .sortedByDescending { it.value }
                .take(5)
                .map { it.key to it.value },
            completedHours = (completedMinutes / 60L).toInt(),
            backlogHours = (backlogMinutes / 60L).toInt(),
            totalRewatches = totalRewatches
        )
    }

    fun filterAndSortLibrary(
        entries: List<LibraryEntry>,
        query: String = "",
        mediaType: MediaType? = null,
        status: WatchStatus? = null,
        favoritesOnly: Boolean = false,
        customListId: String? = null,
        onlyMyPlatforms: Boolean = false,
        subscribedPlatforms: Set<String> = emptySet(),
        sort: LibrarySort = LibrarySort.RECENT
    ): List<LibraryEntry> {
        val normalizedQuery = query.trim().lowercase()
        val normalizedSubscribed = if (onlyMyPlatforms) {
            subscribedPlatforms.map { it.lowercase() }.toHashSet()
        } else {
            emptySet()
        }

        val filtered = ArrayList<LibraryEntry>(entries.size)
        for (entry in entries) {
            if (mediaType != null && entry.typeEnum != mediaType) continue
            if (status != null && entry.statusEnum != status) continue
            if (favoritesOnly && !entry.favorite) continue
            if (customListId != null && customListId !in entry.customListIds) continue
            if (onlyMyPlatforms && normalizedSubscribed.isNotEmpty()) {
                val matchesPlatform = entry.platforms.any { it.lowercase() in normalizedSubscribed }
                if (!matchesPlatform) continue
            }
            if (normalizedQuery.isNotEmpty()) {
                val matchesText = entry.title.contains(normalizedQuery, ignoreCase = true) ||
                    entry.creator.contains(normalizedQuery, ignoreCase = true) ||
                    entry.recommendedBy.contains(normalizedQuery, ignoreCase = true) ||
                    entry.personalNote.contains(normalizedQuery, ignoreCase = true) ||
                    entry.genres.any { it.contains(normalizedQuery, ignoreCase = true) }
                if (!matchesText) continue
            }
            filtered.add(entry)
        }

        when (sort) {
            LibrarySort.RECENT -> filtered.sortByDescending { (it.updatedAt ?: it.createdAt ?: Timestamp(0, 0)).seconds }
            LibrarySort.PRIORITY -> filtered.sortWith(
                compareByDescending<LibraryEntry> { it.priorityEnum.weight }
                    .thenByDescending { it.favorite }
                    .thenBy { it.title.lowercase() }
            )
            LibrarySort.RATING -> filtered.sortWith(
                compareByDescending<LibraryEntry> { it.userRating }
                    .thenByDescending { it.communityRating }
            )
            LibrarySort.TITLE -> filtered.sortBy { it.title.lowercase() }
        }
        return filtered
    }

    fun filterCatalogByPlatforms(
        items: List<MediaItem>,
        onlyMyPlatforms: Boolean,
        subscribedPlatforms: Set<String>
    ): List<MediaItem> {
        if (!onlyMyPlatforms || subscribedPlatforms.isEmpty()) return items
        val normalized = subscribedPlatforms.map { it.lowercase() }.toHashSet()
        return items.filter { item ->
            item.availability.any { avail ->
                val p = avail.name.lowercase()
                p in normalized || normalized.any { sub -> p.contains(sub) || sub.contains(p) }
            }
        }
    }

    fun pickForTonight(
        entries: List<LibraryEntry>,
        filter: RouletteFilter,
        subscribedPlatforms: Set<String>,
        random: Random = Random.Default
    ): LibraryEntry? {
        val normalizedSub = subscribedPlatforms.map { it.lowercase() }.toHashSet()
        val candidates = entries.filter { entry ->
            val eligibleStatus = entry.statusEnum == WatchStatus.WANT || entry.statusEnum == WatchStatus.IN_PROGRESS
            val typeOk = filter.mediaType == null || entry.typeEnum == filter.mediaType
            val moodOk = filter.mood.isNullOrBlank() || entry.moods.any { it.equals(filter.mood, ignoreCase = true) }
            val maxMinOk = filter.maxMinutes == null || entry.estimatedMinutes <= filter.maxMinutes
            val priorityOk = !filter.highPriorityOnly || entry.priorityEnum.weight >= 4
            val platformOk = !filter.onlyMyPlatforms || normalizedSub.isEmpty() ||
                entry.platforms.any { it.lowercase() in normalizedSub }
            eligibleStatus && typeOk && moodOk && maxMinOk && priorityOk && platformOk
        }
        if (candidates.isEmpty()) return null

        val totalWeight = candidates.sumOf { it.priorityEnum.weight + if (it.favorite) 2 else 0 }
        var target = random.nextInt(totalWeight)
        for (candidate in candidates) {
            val w = candidate.priorityEnum.weight + if (candidate.favorite) 2 else 0
            if (target < w) return candidate
            target -= w
        }
        return candidates.last()
    }
}
