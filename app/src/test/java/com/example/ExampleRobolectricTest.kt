package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AccessType
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaItem
import com.example.data.model.MediaStats
import com.example.data.model.MediaType
import com.example.data.model.PlatformAvailability
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferencesDoc
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.MediaDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BoxMediaTheme
import com.example.ui.viewmodel.AiUiState
import com.example.ui.viewmodel.ExploreUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name string matches boxMedia`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("boxMedia", context.getString(R.string.app_name))
    }

    @Test
    fun `explore screen renders hero, filters, and invokes search and detail callbacks`() {
        var capturedQuery = ""
        var openedItem: MediaItem? = null
        val sampleMovie = MediaItem(
            id = "movie_dune",
            mediaType = MediaType.MOVIE,
            title = "Dune: Parte Dos",
            creator = "Denis Villeneuve",
            releaseYear = "2024",
            communityRating = 8.7,
            availability = listOf(PlatformAvailability("Max", AccessType.SUBSCRIPTION))
        )

        composeTestRule.setContent {
            BoxMediaTheme(themeMode = ThemeMode.DARK) {
                ExploreScreen(
                    exploreState = ExploreUiState(isLoading = false, items = listOf(sampleMovie)),
                    savedEntries = emptyList(),
                    subscribedPlatforms = listOf("Max"),
                    isTmdbConfigured = false,
                    onQueryChange = { capturedQuery = it },
                    onTypeSelected = {},
                    onToggleMyPlatforms = {},
                    onOpenItem = { openedItem = it },
                    onWatchTrailer = {},
                    onRefresh = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("explore_search_input").performTextInput("Interstellar")
        composeTestRule.waitForIdle()
        assertEquals("Interstellar", capturedQuery)

        composeTestRule.onNodeWithTag("explore_list")
            .performScrollToNode(hasTestTag("featured_hero_banner"))
        composeTestRule.onNodeWithTag("hero_open_detail_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("movie_dune", openedItem?.id)
    }

    @Test
    fun `detail screen captures recommender and personal note and saves entry`() {
        var savedEntry: LibraryEntry? = null
        val sampleBook = MediaItem(
            id = "ol_book_1",
            mediaType = MediaType.BOOK,
            title = "El Problema de los Tres Cuerpos",
            creator = "Cixin Liu",
            releaseYear = "2008",
            trailerUrl = "https://www.youtube.com/results?search_query=three+body",
            availability = listOf(PlatformAvailability("Open Library", AccessType.FREE))
        )

        composeTestRule.setContent {
            BoxMediaTheme(themeMode = ThemeMode.DARK) {
                MediaDetailScreen(
                    mediaItem = sampleBook,
                    savedEntry = null,
                    customLists = emptyList(),
                    subscribedPlatforms = listOf("Open Library"),
                    onBack = {},
                    onOpenUrl = {},
                    onSaveEntry = { entry, _ -> savedEntry = entry },
                    onDeleteEntry = {},
                    onQuickCreateList = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("recommended_by_input")
            .performScrollTo()
            .performTextInput("Marta")
        composeTestRule.onNodeWithTag("personal_note_input")
            .performScrollTo()
            .performTextInput("Me encantó su premisa de ciencia ficción dura.")
        composeTestRule.onNodeWithTag("detail_save_all_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("Marta", savedEntry?.recommendedBy)
        assertTrue(savedEntry?.personalNote?.contains("ciencia ficción") == true)
    }

    @Test
    fun `insights and settings screens render stats and switch theme cleanly`() {
        var switchedTheme: ThemeMode? = null
        composeTestRule.setContent {
            BoxMediaTheme(themeMode = ThemeMode.LIGHT) {
                SettingsScreen(
                    userEmail = "test@boxmedia.app",
                    userDisplayName = "Tester",
                    preferences = UserPreferencesDoc(themeMode = ThemeMode.LIGHT.name),
                    isTmdbConfigured = false,
                    onThemeModeChange = { switchedTheme = it },
                    onRegionChange = {},
                    onTogglePlatform = {},
                    onToggleReleaseNotifications = {},
                    onExportJsonUri = {},
                    onImportJsonUri = {},
                    onSignOut = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_mode_dark").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.DARK, switchedTheme)
    }

    @Test
    fun `insights screen displays KPIs and triggers AI recommendations`() {
        var aiTriggered = false
        composeTestRule.setContent {
            BoxMediaTheme(themeMode = ThemeMode.DARK) {
                InsightsScreen(
                    stats = MediaStats(totalItems = 42, completedCount = 19, favoritesCount = 8, backlogHours = 36),
                    aiState = AiUiState.Idle,
                    onGenerateRecommendations = { _, _ -> aiTriggered = true },
                    onSearchRecommendation = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("42").assertIsDisplayed()
        composeTestRule.onNodeWithTag("insights_list")
            .performScrollToNode(hasTestTag("generate_ai_recommendations_button"))
        composeTestRule.onNodeWithTag("generate_ai_recommendations_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertTrue(aiTriggered)
    }
}
