package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CatalogConstants
import com.example.data.model.CustomMediaList
import com.example.data.model.LibraryEntry
import com.example.data.model.LibrarySort
import com.example.data.model.MediaItem
import com.example.data.model.MediaPriority
import com.example.data.model.MediaType
import com.example.data.model.RouletteFilter
import com.example.data.model.WatchStatus
import com.example.domain.MediaAnalyticsEngine
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.MediaPosterImage
import com.example.ui.components.MediaTypeFilterRow
import com.example.ui.components.mediaTypeColor
import com.example.ui.components.mediaTypeIcon
import com.example.ui.theme.MovieGold
import com.example.ui.viewmodel.DataState
import java.util.Locale

private enum class LibraryTab(val label: String) {
    WANT("Pendientes"),
    IN_PROGRESS("En curso"),
    FAVORITES("Favoritos"),
    COMPLETED("Completados"),
    LISTS("Mis Listas")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    libraryState: DataState<List<LibraryEntry>>,
    customListsState: DataState<List<CustomMediaList>>,
    subscribedPlatforms: List<String>,
    roulettePick: LibraryEntry?,
    onOpenItem: (MediaItem) -> Unit,
    onCreateList: (String, String, String, String) -> Unit,
    onDeleteList: (String) -> Unit,
    onSpinRoulette: (RouletteFilter) -> Unit,
    onClearRoulette: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(LibraryTab.WANT) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<MediaType?>(null) }
    var selectedSort by remember { mutableStateOf(LibrarySort.PRIORITY) }
    var onlyMyPlatforms by remember { mutableStateOf(false) }
    var activeListId by remember { mutableStateOf<String?>(null) }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var showRouletteSheet by remember { mutableStateOf(false) }

    val allEntries = (libraryState as? DataState.Success)?.data ?: emptyList()
    val customLists = (customListsState as? DataState.Success)?.data ?: emptyList()

    val displayedEntries = remember(
        allEntries, selectedTab, searchQuery, selectedType, selectedSort, onlyMyPlatforms, subscribedPlatforms, activeListId
    ) {
        MediaAnalyticsEngine.filterAndSortLibrary(
            entries = allEntries,
            query = searchQuery,
            mediaType = selectedType,
            status = when (selectedTab) {
                LibraryTab.WANT -> WatchStatus.WANT
                LibraryTab.IN_PROGRESS -> WatchStatus.IN_PROGRESS
                LibraryTab.COMPLETED -> WatchStatus.COMPLETED
                else -> null
            },
            favoritesOnly = selectedTab == LibraryTab.FAVORITES,
            customListId = if (selectedTab == LibraryTab.LISTS) activeListId else null,
            onlyMyPlatforms = onlyMyPlatforms,
            subscribedPlatforms = subscribedPlatforms.toSet(),
            sort = selectedSort
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Mi Biblioteca",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${allEntries.size} títulos · ${customLists.size} listas sincronizadas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showRouletteSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("open_roulette_button")
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("¿Qué hoy?")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibraryTab.entries) { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = {
                                selectedTab = tab
                                if (tab != LibraryTab.LISTS) activeListId = null
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar por título, nota o quién lo recomendó…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = onlyMyPlatforms,
                        onClick = { onlyMyPlatforms = !onlyMyPlatforms },
                        leadingIcon = { Icon(Icons.Filled.Subscriptions, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Mis plataformas") }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LibrarySort.entries) { sortOption ->
                            FilterChip(
                                selected = selectedSort == sortOption,
                                onClick = { selectedSort = sortOption },
                                label = { Text(sortOption.labelEs) }
                            )
                        }
                    }
                }
            }
        }

        item {
            MediaTypeFilterRow(
                selectedType = selectedType,
                onSelect = { selectedType = it }
            )
            Spacer(Modifier.height(12.dp))
        }

        if (selectedTab == LibraryTab.LISTS) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tus colecciones",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedButton(
                            onClick = { showCreateListDialog = true },
                            modifier = Modifier.testTag("create_custom_list_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Crear lista")
                        }
                    }

                    if (customLists.isEmpty()) {
                        EmptyVaultState(
                            title = "Crea tu primera lista personalizada",
                            subtitle = "Organiza sagas, planes de fin de semana o recomendaciones de tus amigos."
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(customLists, key = { it.id }) { list ->
                                val count = allEntries.count { list.id in it.customListIds }
                                val isSelected = activeListId == list.id
                                val dotColor = parseHexColorOrDefault(list.accentHex, MovieGold)
                                Surface(
                                    onClick = { activeListId = if (isSelected) null else list.id },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp,
                                    modifier = Modifier
                                        .width(196.dp)
                                        .testTag("custom_list_card_${list.id}")
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                            IconButton(
                                                onClick = {
                                                    if (activeListId == list.id) activeListId = null
                                                    onDeleteList(list.id)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = "Eliminar lista",
                                                    modifier = Modifier.size(18.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = list.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (list.description.isNotBlank()) {
                                            Text(
                                                text = list.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "$count elementos",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        when (libraryState) {
            is DataState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is DataState.Error -> {
                item {
                    EmptyVaultState(
                        title = "Error de sincronización",
                        subtitle = libraryState.message
                    )
                }
            }
            is DataState.Success -> {
                if (displayedEntries.isEmpty() && (selectedTab != LibraryTab.LISTS || activeListId != null)) {
                    item {
                        EmptyVaultState(
                            title = "Aún no hay elementos aquí",
                            subtitle = "Explora películas, series, libros, música o videojuegos y guárdalos con notas de quién te los recomendó."
                        )
                    }
                } else {
                    items(displayedEntries, key = { it.id }) { entry ->
                        LibraryEntryCard(
                            entry = entry,
                            onClick = { onOpenItem(entry.toMediaItem()) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }

    if (showCreateListDialog) {
        CreateCustomListDialog(
            onDismiss = { showCreateListDialog = false },
            onConfirm = { name, desc, hex, filter ->
                onCreateList(name, desc, hex, filter)
                showCreateListDialog = false
            }
        )
    }

    if (showRouletteSheet) {
        var rouletteType by remember { mutableStateOf<MediaType?>(null) }
        var rouletteMood by remember { mutableStateOf<String?>(null) }
        var rouletteOnlyMyPlatforms by remember { mutableStateOf(false) }
        var rouletteHighPrio by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = {
                showRouletteSheet = false
                onClearRoulette()
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.roulette_button),
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Elige filtros rápidos y deja que boxMedia elija por prioridad entre tus pendientes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = rouletteType == null,
                        onClick = { rouletteType = null },
                        label = { Text("Cualquier formato") }
                    )
                    MediaType.entries.forEach { t ->
                        FilterChip(
                            selected = rouletteType == t,
                            onClick = { rouletteType = if (rouletteType == t) null else t },
                            label = { Text(t.pluralEs) }
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = rouletteOnlyMyPlatforms,
                        onClick = { rouletteOnlyMyPlatforms = !rouletteOnlyMyPlatforms },
                        label = { Text("Solo mis plataformas") }
                    )
                    FilterChip(
                        selected = rouletteHighPrio,
                        onClick = { rouletteHighPrio = !rouletteHighPrio },
                        label = { Text("Solo prioridad alta") }
                    )
                    CatalogConstants.DEFAULT_MOODS.take(4).forEach { m ->
                        FilterChip(
                            selected = rouletteMood == m,
                            onClick = { rouletteMood = if (rouletteMood == m) null else m },
                            label = { Text(m) }
                        )
                    }
                }

                Button(
                    onClick = {
                        onSpinRoulette(
                            RouletteFilter(
                                mediaType = rouletteType,
                                mood = rouletteMood,
                                onlyMyPlatforms = rouletteOnlyMyPlatforms,
                                highPriorityOnly = rouletteHighPrio
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("spin_roulette_action_button")
                ) {
                    Icon(Icons.Filled.Casino, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Girar ruleta inteligente")
                }

                if (roulettePick != null) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showRouletteSheet = false
                                onOpenItem(roulettePick.toMediaItem())
                                onClearRoulette()
                            }
                            .testTag("roulette_result_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MediaPosterImage(
                                posterUrl = roulettePick.posterUrl,
                                title = roulettePick.title,
                                mediaType = roulettePick.typeEnum,
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ELECCIÓN PARA HOY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = roulettePick.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (roulettePick.recommendedBy.isNotBlank()) {
                                    Text(
                                        text = "Recomendado por ${roulettePick.recommendedBy}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                if (roulettePick.personalNote.isNotBlank()) {
                                    Text(
                                        text = "\"${roulettePick.personalNote}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun LibraryEntryCard(
    entry: LibraryEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = mediaTypeColor(entry.typeEnum)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("library_card_${entry.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            MediaPosterImage(
                posterUrl = entry.posterUrl,
                title = entry.title,
                mediaType = entry.typeEnum,
                modifier = Modifier
                    .width(74.dp)
                    .height(106.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = mediaTypeIcon(entry.typeEnum),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${entry.typeEnum.labelEs} · ${entry.statusEnum.labelEs}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (entry.priorityEnum == MediaPriority.HIGH) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "ALTA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (entry.favorite) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (entry.recommendedBy.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Rec. por ${entry.recommendedBy}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (entry.personalNote.isNotBlank()) {
                    Text(
                        text = entry.personalNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (entry.userRating > 0.0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = MovieGold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", entry.userRating),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    if (entry.platforms.isNotEmpty()) {
                        Text(
                            text = entry.platforms.take(2).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCustomListDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, accentHex: String, mediaFilter: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(CatalogConstants.LIST_ACCENTS.first()) }
    var mediaFilter by remember { mutableStateOf("ALL") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva lista personalizada") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Nombre de la lista") },
                    placeholder = { Text("Ej: Noche de ciencia ficción") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_list_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 400) description = it },
                    label = { Text("Descripción (opcional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Color de acento", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CatalogConstants.LIST_ACCENTS.forEach { hex ->
                        val color = parseHexColorOrDefault(hex, MovieGold)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { selectedHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedHex == hex) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black)
                                )
                            }
                        }
                    }
                }
                Text("Enfoque principal", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL" to "Mixto") .plus(MediaType.entries.map { it.name to it.pluralEs })
                        .forEach { (key, label) ->
                            FilterChip(
                                selected = mediaFilter == key,
                                onClick = { mediaFilter = key },
                                label = { Text(label) }
                            )
                        }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, description, selectedHex, mediaFilter) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_list_button")
            ) {
                Text("Crear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

private fun parseHexColorOrDefault(hex: String, fallback: Color): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    fallback
}
