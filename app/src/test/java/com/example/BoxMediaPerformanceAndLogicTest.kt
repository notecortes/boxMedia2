package com.example

import com.example.data.local.BackupSerializer
import com.example.data.model.CustomMediaList
import com.example.data.model.LibraryEntry
import com.example.data.model.LibrarySort
import com.example.data.model.MediaPriority
import com.example.data.model.MediaType
import com.example.data.model.RouletteFilter
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferencesDoc
import com.example.data.model.WatchStatus
import com.example.data.model.sanitizeDocId
import com.example.domain.MediaAnalyticsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random
import kotlin.system.measureTimeMillis

class BoxMediaPerformanceAndLogicTest {

    private fun generateSyntheticLibrary(count: Int): List<LibraryEntry> {
        val types = MediaType.entries
        val statuses = WatchStatus.entries
        val priorities = MediaPriority.entries
        val platforms = listOf("Netflix", "Prime Video", "Disney+", "Spotify", "Steam", "Kindle", "Filmin")
        val moods = listOf("Intenso", "Relajado", "Mind-bending", "Nocturno", "Obra maestra")
        val recommenders = listOf("Carlos", "Laura", "Podcast Cine", "Elena", "")

        return List(count) { idx ->
            val type = types[idx % types.size]
            val status = statuses[idx % statuses.size]
            val priority = priorities[idx % priorities.size]
            LibraryEntry(
                id = "item_$idx",
                mediaId = "item_$idx",
                mediaType = type.name,
                title = "Obra Cultural #$idx",
                creator = "Autor ${idx % 40}",
                overview = "Sinopsis detallada para la obra número $idx.",
                releaseYear = "${1980 + (idx % 46)}",
                communityRating = 5.0 + (idx % 50) / 10.0,
                genres = listOf("Sci-Fi", "Drama"),
                platforms = listOf(platforms[idx % platforms.size], platforms[(idx + 2) % platforms.size]),
                status = status.name,
                favorite = idx % 7 == 0,
                releaseAlert = idx % 11 == 0,
                userRating = if (idx % 2 == 0) ((idx % 5) + 1).toDouble() else 0.0,
                priority = priority.name,
                recommendedBy = recommenders[idx % recommenders.size],
                personalNote = if (idx % 3 == 0) "Recomendación imprescindible por fotografía y guion #$idx" else "",
                moods = listOf(moods[idx % moods.size]),
                progressCurrent = idx % 10,
                progressTotal = 12,
                seasonCurrent = 1,
                rewatchCount = idx % 3,
                estimatedMinutes = type.defaultMinutes,
                customListIds = if (idx % 5 == 0) listOf("list_1") else emptyList()
            )
        }
    }

    @Test
    fun `performance benchmark computeStats on 5000 items runs well below 250ms`() {
        val items = generateSyntheticLibrary(5_000)
        // Warmup pass for JIT
        MediaAnalyticsEngine.computeStats(items.take(200))

        var stats = MediaAnalyticsEngine.computeStats(emptyList())
        val elapsedMs = measureTimeMillis {
            stats = MediaAnalyticsEngine.computeStats(items)
        }

        assertEquals(5_000, stats.totalItems)
        assertEquals(1_000, stats.countByType[MediaType.MOVIE])
        assertEquals(1_000, stats.countByType[MediaType.GAME])
        assertTrue("Expected stats computation < 250ms, took ${elapsedMs}ms", elapsedMs < 250L)
        assertTrue(stats.topPlatforms.isNotEmpty())
        assertTrue(stats.topRecommenders.isNotEmpty())
        assertTrue(stats.completedHours > 0)
        assertTrue(stats.backlogHours > 0)
    }

    @Test
    fun `performance benchmark filterAndSortLibrary on 5000 items across sort modes`() {
        val items = generateSyntheticLibrary(5_000)
        MediaAnalyticsEngine.filterAndSortLibrary(items.take(200), query = "fotografía")

        var result = emptyList<LibraryEntry>()
        val elapsedMs = measureTimeMillis {
            result = MediaAnalyticsEngine.filterAndSortLibrary(
                entries = items,
                query = "fotografía",
                mediaType = MediaType.MOVIE,
                onlyMyPlatforms = true,
                subscribedPlatforms = setOf("Netflix", "Steam"),
                sort = LibrarySort.PRIORITY
            )
        }

        assertTrue(result.isNotEmpty())
        assertTrue(result.all { it.typeEnum == MediaType.MOVIE })
        assertTrue("Expected filter+sort < 250ms, took ${elapsedMs}ms", elapsedMs < 250L)
    }

    @Test
    fun `performance benchmark JSON backup round-trip on 1000 entries preserves notes and custom lists`() {
        val serializer = BackupSerializer()
        val entries = generateSyntheticLibrary(1_000)
        val lists = List(25) { i ->
            CustomMediaList(
                id = "list_$i",
                name = "Colección Especial #$i",
                description = "Películas, libros y videojuegos favoritos #$i",
                accentHex = "#F5A623",
                mediaFilter = "ALL"
            )
        }
        val prefs = UserPreferencesDoc(
            subscribedPlatforms = listOf("Netflix", "Filmin", "Steam", "Spotify"),
            regionCode = "ES",
            themeMode = ThemeMode.DARK.name,
            releaseNotificationsEnabled = true
        )

        var json = ""
        var parsedSize = 0
        val elapsedMs = measureTimeMillis {
            val snapshot = serializer.createSnapshot(entries, lists, prefs, nowEpochMs = 1_750_000_000_000L)
            json = serializer.toJson(snapshot)
            val restored = serializer.fromJson(json).getOrThrow()
            parsedSize = restored.libraryItems.size
            assertEquals(25, restored.customLists.size)
            assertEquals("ES", restored.preferences.regionCode)
            assertEquals(entries[0].personalNote, restored.libraryItems[0].personalNote)
            assertEquals(entries[0].recommendedBy, restored.libraryItems[0].recommendedBy)
        }

        assertEquals(1_000, parsedSize)
        assertTrue(json.contains("boxMedia"))
        assertTrue("Expected 1000-item JSON round-trip < 1000ms, took ${elapsedMs}ms", elapsedMs < 1_000L)
    }

    @Test
    fun `backup deserializer rejects blank or invalid JSON gracefully`() {
        val serializer = BackupSerializer()
        assertTrue(serializer.fromJson("").isFailure)
        assertTrue(serializer.fromJson("{not valid json").isFailure)
        assertTrue(serializer.fromJson("""{"schemaVersion":99,"libraryItems":[]}""").isFailure)
    }

    @Test
    fun `smart roulette respects filters and prioritizes pending items`() {
        val entries = listOf(
            LibraryEntry(
                id = "m1",
                mediaId = "m1",
                mediaType = MediaType.MOVIE.name,
                title = "Blade Runner 2049",
                status = WatchStatus.WANT.name,
                priority = MediaPriority.HIGH.name,
                moods = listOf("Nocturno"),
                platforms = listOf("Netflix"),
                estimatedMinutes = 164
            ),
            LibraryEntry(
                id = "g1",
                mediaId = "g1",
                mediaType = MediaType.GAME.name,
                title = "Hades",
                status = WatchStatus.COMPLETED.name,
                priority = MediaPriority.HIGH.name,
                moods = listOf("Nocturno"),
                platforms = listOf("Steam"),
                estimatedMinutes = 900
            )
        )

        val picked = MediaAnalyticsEngine.pickForTonight(
            entries = entries,
            filter = RouletteFilter(mediaType = MediaType.MOVIE, mood = "Nocturno", onlyMyPlatforms = true),
            subscribedPlatforms = setOf("Netflix"),
            random = Random(42)
        )
        assertNotNull(picked)
        assertEquals("m1", picked?.id)

        val noMatch = MediaAnalyticsEngine.pickForTonight(
            entries = entries,
            filter = RouletteFilter(mediaType = MediaType.BOOK),
            subscribedPlatforms = emptySet(),
            random = Random(42)
        )
        assertNull(noMatch)
    }

    @Test
    fun `firestore map serialization preserves rules parity and omits DocumentId field`() {
        val entry = LibraryEntry(
            id = "raw/id with spaces!",
            mediaId = "raw/id with spaces!",
            mediaType = MediaType.SERIES.name,
            title = "A".repeat(400),
            userRating = 9.0,
            communityRating = 12.0,
            genres = List(20) { "Genre$it" },
            platforms = List(30) { "Platform$it" }
        )
        val createMap = entry.toCreateMap()
        val updateMap = entry.toUpdateMap()

        assertFalse("Must never write @DocumentId 'id' inside document body", createMap.containsKey("id"))
        assertFalse("Update map must not overwrite createdAt", updateMap.containsKey("createdAt"))
        assertEquals(300, (createMap["title"] as String).length)
        assertEquals(5.0, createMap["userRating"])
        assertEquals(10.0, createMap["communityRating"])
        assertEquals(12, (createMap["genres"] as List<*>).size)
        assertEquals(20, (createMap["platforms"] as List<*>).size)
        assertTrue(sanitizeDocId("raw/id with spaces!").matches(Regex("^[a-zA-Z0-9_\\-]+$")))
    }
}
