package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.RecommendationAiService
import com.example.data.firebase.UserDataRepository
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOutFromGoogle
import com.example.data.local.BackupSerializer
import com.example.data.local.LocalPreferencesStore
import com.example.data.local.ReleaseNotificationManager
import com.example.data.model.ThemeMode
import com.example.data.remote.CatalogRepository
import com.example.data.telegram.TelegramAuthUiState
import com.example.data.telegram.TelegramSearchState
import com.example.data.telegram.TelegramService
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateCustomListDialog
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MediaDetailScreen
import com.example.ui.screens.ReleasesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BoxMediaTheme
import com.example.ui.viewmodel.BoxMediaViewModel
import com.example.ui.viewmodel.DataState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        ReleaseNotificationManager.ensureChannel(this)

        setContent {
            BoxMediaRoot()
        }
    }
}

private enum class MainTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    EXPLORE(R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    LIBRARY(R.string.nav_library, Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks, "nav_library"),
    RELEASES(R.string.nav_releases, Icons.Filled.NewReleases, Icons.Outlined.NewReleases, "nav_releases"),
    INSIGHTS(R.string.nav_insights, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_insights"),
    SETTINGS(R.string.nav_profile, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
}

@Composable
fun BoxMediaRoot() {
    val context = LocalContext.current
    val localPrefs = remember(context) { LocalPreferencesStore(context.applicationContext) }
    val localThemeMode by localPrefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    BoxMediaTheme(themeMode = localThemeMode) {
        val user = currentUser
        if (user == null) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        } else {
            key(user.uid) {
                AuthenticatedBoxMediaApp(
                    currentUserId = user.uid,
                    userEmail = user.email,
                    userDisplayName = user.displayName,
                    localPrefs = localPrefs
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedBoxMediaApp(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?,
    localPrefs: LocalPreferencesStore
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val telegramService = remember(context) { TelegramService(context.applicationContext) }
    val telegramAuthState by telegramService.authState.collectAsStateWithLifecycle()
    val savedTelegramApiId by localPrefs.telegramApiIdFlow.collectAsStateWithLifecycle(initialValue = "")
    val savedTelegramApiHash by localPrefs.telegramApiHashFlow.collectAsStateWithLifecycle(initialValue = "")
    var telegramSearchState by remember { mutableStateOf<TelegramSearchState>(TelegramSearchState.Idle) }
    var telegramFeedbackMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(savedTelegramApiId, savedTelegramApiHash) {
        val parsedId = savedTelegramApiId.toIntOrNull()
        if (parsedId != null && parsedId > 0 && savedTelegramApiHash.isNotBlank() &&
            telegramAuthState is TelegramAuthUiState.Disconnected
        ) {
            telegramService.start(parsedId, savedTelegramApiHash)
        }
    }

    val viewModel: BoxMediaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BoxMediaViewModel(
                    userDataRepository = UserDataRepository(db),
                    catalogRepository = CatalogRepository(),
                    aiService = RecommendationAiService(),
                    localPreferencesStore = localPrefs,
                    backupSerializer = BackupSerializer(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val customListsState by viewModel.customListsState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferencesState.collectAsStateWithLifecycle()
    val stats by viewModel.statsState.collectAsStateWithLifecycle()
    val exploreState by viewModel.exploreState.collectAsStateWithLifecycle()
    val releasesState by viewModel.releasesState.collectAsStateWithLifecycle()
    val selectedMedia by viewModel.selectedMedia.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val roulettePick by viewModel.roulettePick.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(selectedMedia?.id) {
        telegramSearchState = TelegramSearchState.Idle
    }

    var currentTab by remember { mutableStateOf(MainTab.EXPLORE) }
    var showQuickListDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val savedEntries = (libraryState as? DataState.Success)?.data ?: emptyList()
    val customLists = (customListsState as? DataState.Success)?.data ?: emptyList()

    if (selectedMedia != null) {
        val activeMedia = selectedMedia!!
        val existingEntry = savedEntries.firstOrNull { it.mediaId == activeMedia.id || it.id == activeMedia.id }
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                MediaDetailScreen(
                    mediaItem = activeMedia,
                    savedEntry = existingEntry,
                    customLists = customLists,
                    subscribedPlatforms = preferences.subscribedPlatforms,
                    onBack = viewModel::closeMediaDetail,
                    onOpenUrl = { url -> openExternalUrl(context, url, viewModel::showMessage) },
                    onSaveEntry = { entry, isExisting ->
                        viewModel.saveLibraryEntry(entry, isExisting) {
                            viewModel.showMessage("Guardado en boxMedia")
                        }
                    },
                    onDeleteEntry = viewModel::removeFromLibrary,
                    onQuickCreateList = { showQuickListDialog = true },
                    isTelegramReady = telegramAuthState is TelegramAuthUiState.Ready,
                    telegramSearchState = telegramSearchState,
                    onSearchTelegramChannels = { query ->
                        telegramSearchState = TelegramSearchState.Loading
                        scope.launch {
                            telegramService.searchInChannels(query)
                                .onSuccess { results ->
                                    telegramSearchState = TelegramSearchState.Success(results, query)
                                }
                                .onFailure { err ->
                                    telegramSearchState = TelegramSearchState.Error(
                                        err.localizedMessage ?: "No se pudo buscar en tus canales de Telegram."
                                    )
                                }
                        }
                    }
                )
            }
        }
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentTab) {
                            MainTab.EXPLORE -> ExploreScreen(
                                exploreState = exploreState,
                                savedEntries = savedEntries,
                                subscribedPlatforms = preferences.subscribedPlatforms,
                                isTmdbConfigured = viewModel.isTmdbConfigured,
                                onQueryChange = viewModel::onSearchQueryChanged,
                                onTypeSelected = viewModel::onSelectExploreType,
                                onToggleMyPlatforms = viewModel::onToggleOnlyMyPlatforms,
                                onOpenItem = viewModel::openMediaDetail,
                                onWatchTrailer = { item ->
                                    openExternalUrl(context, item.trailerUrl, viewModel::showMessage)
                                },
                                onRefresh = viewModel::refreshExplore
                            )

                            MainTab.LIBRARY -> LibraryScreen(
                                libraryState = libraryState,
                                customListsState = customListsState,
                                subscribedPlatforms = preferences.subscribedPlatforms,
                                roulettePick = roulettePick,
                                onOpenItem = viewModel::openMediaDetail,
                                onCreateList = { name, desc, hex, filter ->
                                    viewModel.saveCustomList(name, desc, hex, filter)
                                },
                                onDeleteList = viewModel::deleteCustomList,
                                onSpinRoulette = viewModel::spinRoulette,
                                onClearRoulette = viewModel::clearRoulettePick
                            )

                            MainTab.RELEASES -> ReleasesScreen(
                                releasesState = releasesState,
                                savedEntries = savedEntries,
                                notificationsEnabled = preferences.releaseNotificationsEnabled,
                                onOpenItem = viewModel::openMediaDetail,
                                onToggleReleaseAlert = viewModel::quickToggleReleaseAlert,
                                onRefresh = viewModel::refreshReleases,
                                onNotifyFeedback = viewModel::showMessage
                            )

                            MainTab.INSIGHTS -> InsightsScreen(
                                stats = stats,
                                aiState = aiState,
                                onGenerateRecommendations = viewModel::generateAiRecommendations,
                                onSearchRecommendation = { title, type ->
                                    viewModel.onSelectExploreType(type)
                                    viewModel.onSearchQueryChanged(title)
                                    currentTab = MainTab.EXPLORE
                                }
                            )

                            MainTab.SETTINGS -> SettingsScreen(
                                userEmail = userEmail,
                                userDisplayName = userDisplayName,
                                preferences = preferences,
                                isTmdbConfigured = viewModel.isTmdbConfigured,
                                onThemeModeChange = viewModel::updateThemeMode,
                                onRegionChange = viewModel::updateRegionCode,
                                onTogglePlatform = viewModel::toggleSubscribedPlatform,
                                onToggleReleaseNotifications = viewModel::setReleaseNotificationsEnabled,
                                onExportJsonUri = { uri -> viewModel.exportBackupToUri(context, uri) },
                                onImportJsonUri = { uri -> viewModel.importBackupFromUri(context, uri) },
                                onSignOut = {
                                    signOutFromGoogle(credentialManager, scope)
                                },
                                telegramAuthState = telegramAuthState,
                                savedTelegramApiId = savedTelegramApiId,
                                savedTelegramApiHash = savedTelegramApiHash,
                                onTelegramConnect = { apiIdStr, apiHash ->
                                    telegramFeedbackMessage = null
                                    val parsedId = apiIdStr.trim().toIntOrNull()
                                    if (parsedId == null || parsedId <= 0 || apiHash.isBlank()) {
                                        telegramFeedbackMessage = "Introduce un API ID numérico y un API Hash válidos."
                                    } else {
                                        scope.launch {
                                            localPrefs.setTelegramCredentials(apiIdStr, apiHash)
                                        }
                                        telegramService.start(parsedId, apiHash)
                                    }
                                },
                                onTelegramSubmitPhone = { phone ->
                                    telegramFeedbackMessage = null
                                    scope.launch {
                                        telegramService.submitPhoneNumber(phone)
                                            .onFailure { telegramFeedbackMessage = it.localizedMessage }
                                    }
                                },
                                onTelegramSubmitCode = { code ->
                                    telegramFeedbackMessage = null
                                    scope.launch {
                                        telegramService.submitCode(code)
                                            .onFailure { telegramFeedbackMessage = it.localizedMessage }
                                    }
                                },
                                onTelegramSubmitPassword = { password ->
                                    telegramFeedbackMessage = null
                                    scope.launch {
                                        telegramService.submitPassword(password)
                                            .onFailure { telegramFeedbackMessage = it.localizedMessage }
                                    }
                                },
                                onTelegramLogout = {
                                    telegramFeedbackMessage = null
                                    scope.launch {
                                        telegramService.logOut()
                                            .onFailure { telegramFeedbackMessage = it.localizedMessage }
                                        localPrefs.clearTelegramCredentials()
                                    }
                                },
                                telegramFeedbackMessage = telegramFeedbackMessage
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuickListDialog) {
        CreateCustomListDialog(
            onDismiss = { showQuickListDialog = false },
            onConfirm = { name, desc, hex, filter ->
                viewModel.saveCustomList(name, desc, hex, filter)
                showQuickListDialog = false
            }
        )
    }
}

private fun openExternalUrl(
    context: Context,
    rawUrl: String,
    onError: (String) -> Unit
) {
    val cleanUrl = rawUrl.trim()
    if (cleanUrl.isEmpty()) {
        onError("No hay enlace disponible para este título.")
        return
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        onError("No se encontró una app compatible para abrir el enlace.")
    }
}
