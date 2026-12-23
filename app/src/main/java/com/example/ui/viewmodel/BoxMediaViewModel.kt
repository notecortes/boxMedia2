package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.RecommendationAiService
import com.example.data.firebase.UserDataRepository
import com.example.data.local.BackupSerializer
import com.example.data.local.LocalPreferencesStore
import com.example.data.model.AiRecommendation
import com.example.data.model.CustomMediaList
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaItem
import com.example.data.model.MediaStats
import com.example.data.model.MediaType
import com.example.data.model.ReleaseEvent
import com.example.data.model.RouletteFilter
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferencesDoc
import com.example.data.model.WatchStatus
import com.example.data.model.sanitizeDocId
import com.example.data.remote.CatalogRepository
import com.example.domain.MediaAnalyticsEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "BoxMediaViewModel"

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Success(val items: List<AiRecommendation>) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class ExploreUiState(
    val query: String = "",
    val selectedType: MediaType? = null,
    val onlyMyPlatforms: Boolean = false,
    val isLoading: Boolean = true,
    val items: List<MediaItem> = emptyList(),
    val errorMessage: String? = null
)

data class ReleasesUiState(
    val isLoading: Boolean = true,
    val events: List<ReleaseEvent> = emptyList(),
    val errorMessage: String? = null
)

class BoxMediaViewModel(
    private val userDataRepository: UserDataRepository,
    private val catalogRepository: CatalogRepository,
    private val aiService: RecommendationAiService,
    private val localPreferencesStore: LocalPreferencesStore,
    private val backupSerializer: BackupSerializer,
    private val currentUserId: String
) : ViewModel() {

    val isTmdbConfigured: Boolean
        get() = catalogRepository.isTmdbConfigured

    val libraryState: StateFlow<DataState<List<LibraryEntry>>> =
        userDataRepository.observeLibraryItems(currentUserId)
            .map<List<LibraryEntry>, DataState<List<LibraryEntry>>> { DataState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing library", rootError)
                emit(DataState.Error(rootError.localizedMessage ?: "Error al sincronizar tu biblioteca."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataState.Loading
            )

    val customListsState: StateFlow<DataState<List<CustomMediaList>>> =
        userDataRepository.observeCustomLists(currentUserId)
            .map<List<CustomMediaList>, DataState<List<CustomMediaList>>> { DataState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing custom lists", rootError)
                emit(DataState.Error(rootError.localizedMessage ?: "Error al cargar tus listas."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataState.Loading
            )

    val preferencesState: StateFlow<UserPreferencesDoc> =
        userDataRepository.observePreferences(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing preferences", firestoreError ?: error)
                emit(UserPreferencesDoc())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UserPreferencesDoc()
            )

    val statsState: StateFlow<MediaStats> = libraryState
        .map { state ->
            when (state) {
                is DataState.Success -> MediaAnalyticsEngine.computeStats(state.data)
                else -> MediaStats()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = MediaStats()
        )

    private val _exploreState = MutableStateFlow(ExploreUiState())
    val exploreState: StateFlow<ExploreUiState> = _exploreState.asStateFlow()

    private val _releasesState = MutableStateFlow(ReleasesUiState())
    val releasesState: StateFlow<ReleasesUiState> = _releasesState.asStateFlow()

    private val _selectedMedia = MutableStateFlow<MediaItem?>(null)
    val selectedMedia: StateFlow<MediaItem?> = _selectedMedia.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _roulettePick = MutableStateFlow<LibraryEntry?>(null)
    val roulettePick: StateFlow<LibraryEntry?> = _roulettePick.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var searchJob: Job? = null

    init {
        refreshExplore()
        refreshReleases()
        viewModelScope.launch {
            preferencesState.collect { prefs ->
                localPreferencesStore.setThemeMode(prefs.themeModeEnum)
                localPreferencesStore.setRegionCode(prefs.regionCode)
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun onSearchQueryChanged(query: String) {
        _exploreState.value = _exploreState.value.copy(query = query)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350L)
            executeCatalogFetch()
        }
    }

    fun onSelectExploreType(type: MediaType?) {
        _exploreState.value = _exploreState.value.copy(selectedType = type)
        searchJob?.cancel()
        searchJob = viewModelScope.launch { executeCatalogFetch() }
    }

    fun onToggleOnlyMyPlatforms(enabled: Boolean) {
        _exploreState.value = _exploreState.value.copy(onlyMyPlatforms = enabled)
        viewModelScope.launch {
            localPreferencesStore.setOnlyMyPlatforms(enabled)
        }
    }

    fun refreshExplore() {
        searchJob?.cancel()
        searchJob = viewModelScope.launch { executeCatalogFetch() }
    }

    private suspend fun executeCatalogFetch() {
        val current = _exploreState.value
        val region = preferencesState.value.regionCode
        _exploreState.value = current.copy(isLoading = true, errorMessage = null)
        try {
            val items = if (current.query.isBlank()) {
                catalogRepository.loadTrendingCatalog(current.selectedType, region)
            } else {
                catalogRepository.searchCatalog(current.query, current.selectedType, region)
            }
            _exploreState.value = _exploreState.value.copy(
                isLoading = false,
                items = items,
                errorMessage = if (items.isEmpty()) "No se encontraron resultados para esta búsqueda." else null
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Catalog fetch failed", e)
            _exploreState.value = _exploreState.value.copy(
                isLoading = false,
                errorMessage = e.localizedMessage ?: "Error al conectar con los catálogos."
            )
        }
    }

    fun refreshReleases() {
        viewModelScope.launch {
            _releasesState.value = _releasesState.value.copy(isLoading = true, errorMessage = null)
            try {
                val events = catalogRepository.loadReleasesFeed(preferencesState.value.regionCode)
                _releasesState.value = ReleasesUiState(
                    isLoading = false,
                    events = events,
                    errorMessage = if (events.isEmpty()) "No hay estrenos disponibles en este momento." else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Releases load failed", e)
                _releasesState.value = ReleasesUiState(
                    isLoading = false,
                    events = emptyList(),
                    errorMessage = e.localizedMessage ?: "No se pudieron cargar los estrenos."
                )
            }
        }
    }

    fun openMediaDetail(item: MediaItem) {
        _selectedMedia.value = item
        viewModelScope.launch {
            val enriched = catalogRepository.enrichItemDetails(item, preferencesState.value.regionCode)
            if (_selectedMedia.value?.id == item.id) {
                _selectedMedia.value = enriched
            }
        }
    }

    fun closeMediaDetail() {
        _selectedMedia.value = null
    }

    fun findSavedEntry(mediaId: String): LibraryEntry? {
        val safeId = sanitizeDocId(mediaId)
        val items = (libraryState.value as? DataState.Success)?.data ?: return null
        return items.firstOrNull { it.id == safeId || it.mediaId == safeId }
    }

    fun quickToggleFavorite(item: MediaItem) {
        val existing = findSavedEntry(item.id)
        val updated = existing?.copy(favorite = !existing.favorite)
            ?: LibraryEntry.fromMediaItem(item, WatchStatus.WANT).copy(favorite = true)
        saveLibraryEntry(updated, isExisting = existing != null) {
            showMessage(if (updated.favorite) "Añadido a Favoritos" else "Quitado de Favoritos")
        }
    }

    fun quickToggleReleaseAlert(item: MediaItem) {
        val existing = findSavedEntry(item.id)
        val updated = existing?.copy(releaseAlert = !existing.releaseAlert)
            ?: LibraryEntry.fromMediaItem(item, WatchStatus.WANT).copy(releaseAlert = true)
        saveLibraryEntry(updated, isExisting = existing != null) {
            showMessage(if (updated.releaseAlert) "Alerta de estreno activada" else "Alerta desactivada")
        }
    }

    fun saveLibraryEntry(
        entry: LibraryEntry,
        isExisting: Boolean,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = userDataRepository.upsertLibraryEntry(currentUserId, entry, isExisting)
            result.onSuccess {
                onSaved()
            }.onFailure { error ->
                showMessage(error.localizedMessage ?: "No se pudo guardar en la nube.")
            }
        }
    }

    fun removeFromLibrary(itemId: String) {
        viewModelScope.launch {
            val result = userDataRepository.deleteLibraryEntry(currentUserId, itemId)
            result.onSuccess {
                showMessage("Eliminado de tu biblioteca")
            }.onFailure { error ->
                showMessage(error.localizedMessage ?: "No se pudo eliminar.")
            }
        }
    }

    fun saveCustomList(name: String, description: String, accentHex: String, mediaFilter: String, existingId: String = "") {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            showMessage("Escribe un nombre para la lista.")
            return
        }
        viewModelScope.launch {
            val list = CustomMediaList(
                id = existingId,
                name = trimmed.take(80),
                description = description.trim().take(400),
                accentHex = accentHex,
                iconKey = "bookmark",
                mediaFilter = mediaFilter
            )
            userDataRepository.createOrUpdateCustomList(currentUserId, list)
                .onSuccess { showMessage("Lista \"$trimmed\" guardada") }
                .onFailure { showMessage(it.localizedMessage ?: "No se pudo guardar la lista.") }
        }
    }

    fun deleteCustomList(listId: String) {
        viewModelScope.launch {
            userDataRepository.deleteCustomList(currentUserId, listId)
                .onSuccess { showMessage("Lista eliminada") }
                .onFailure { showMessage(it.localizedMessage ?: "No se pudo eliminar la lista.") }
        }
    }

    fun spinRoulette(filter: RouletteFilter) {
        val entries = (libraryState.value as? DataState.Success)?.data ?: emptyList()
        val picked = MediaAnalyticsEngine.pickForTonight(
            entries = entries,
            filter = filter,
            subscribedPlatforms = preferencesState.value.subscribedPlatforms.toSet()
        )
        _roulettePick.value = picked
        if (picked == null) {
            showMessage("No hay títulos pendientes que coincidan con esos filtros.")
        }
    }

    fun clearRoulettePick() {
        _roulettePick.value = null
    }

    fun generateAiRecommendations(focusType: MediaType?, desiredMood: String?) {
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                val entries = (libraryState.value as? DataState.Success)?.data ?: emptyList()
                val recs = aiService.generateRecommendations(
                    library = entries,
                    subscribedPlatforms = preferencesState.value.subscribedPlatforms,
                    focusType = focusType,
                    desiredMood = desiredMood
                )
                if (recs.isEmpty()) {
                    _aiState.value = AiUiState.Error("No se recibieron recomendaciones. Intenta de nuevo.")
                } else {
                    _aiState.value = AiUiState.Success(recs)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI recommendation timeout", e)
                _aiState.value = AiUiState.Error("La solicitud de IA agotó el tiempo de espera. Reintenta en unos segundos.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI recommendation failed", e)
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "Error al generar recomendaciones IA.")
            }
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            localPreferencesStore.setThemeMode(mode)
            val updated = preferencesState.value.copy(themeMode = mode.name)
            userDataRepository.savePreferences(currentUserId, updated)
        }
    }

    fun updateRegionCode(regionCode: String) {
        viewModelScope.launch {
            localPreferencesStore.setRegionCode(regionCode)
            val updated = preferencesState.value.copy(regionCode = regionCode)
            userDataRepository.savePreferences(currentUserId, updated)
                .onSuccess {
                    showMessage("Región actualizada a $regionCode")
                    refreshExplore()
                    refreshReleases()
                }
        }
    }

    fun toggleSubscribedPlatform(platform: String) {
        viewModelScope.launch {
            val current = preferencesState.value.subscribedPlatforms.toMutableList()
            if (platform in current) current.remove(platform) else current.add(platform)
            val updated = preferencesState.value.copy(subscribedPlatforms = current.take(40))
            userDataRepository.savePreferences(currentUserId, updated)
        }
    }

    fun setReleaseNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val updated = preferencesState.value.copy(releaseNotificationsEnabled = enabled)
            userDataRepository.savePreferences(currentUserId, updated)
        }
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val library = (libraryState.value as? DataState.Success)?.data ?: emptyList()
            val lists = (customListsState.value as? DataState.Success)?.data ?: emptyList()
            val snapshot = backupSerializer.createSnapshot(
                library = library,
                customLists = lists,
                preferences = preferencesState.value
            )
            backupSerializer.writeSnapshotToUri(context, uri, snapshot)
                .onSuccess {
                    showMessage("Backup exportado: ${library.size} títulos y ${lists.size} listas.")
                }
                .onFailure { error ->
                    showMessage(error.localizedMessage ?: "Error al exportar el archivo JSON.")
                }
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val readResult = backupSerializer.readSnapshotFromUri(context, uri)
            readResult.onSuccess { snapshot ->
                userDataRepository.restoreFromBackup(currentUserId, snapshot)
                    .onSuccess { restored ->
                        showMessage("Backup restaurado con éxito ($restored registros sincronizados).")
                    }
                    .onFailure { error ->
                        showMessage(error.localizedMessage ?: "Error al sincronizar el backup en la nube.")
                    }
            }.onFailure { error ->
                showMessage(error.localizedMessage ?: "El archivo JSON no es válido.")
            }
        }
    }
}
