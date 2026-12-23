package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CatalogConstants
import com.example.data.model.CustomMediaList
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaItem
import com.example.data.model.MediaPriority
import com.example.data.model.MediaType
import com.example.data.model.WatchStatus
import com.example.data.telegram.TelegramSearchState
import com.example.ui.components.MediaPosterImage
import com.example.ui.components.PlatformBadgeChip
import com.example.ui.components.StarRatingSelector
import com.example.ui.components.mediaTypeColor
import com.example.ui.components.mediaTypeIcon
import com.example.ui.theme.MovieGold
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaDetailScreen(
    mediaItem: MediaItem,
    savedEntry: LibraryEntry?,
    customLists: List<CustomMediaList>,
    subscribedPlatforms: List<String>,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSaveEntry: (LibraryEntry, Boolean) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onQuickCreateList: () -> Unit,
    isTelegramReady: Boolean = false,
    telegramSearchState: TelegramSearchState = TelegramSearchState.Idle,
    onSearchTelegramChannels: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var status by remember(mediaItem.id) { mutableStateOf(savedEntry?.statusEnum ?: WatchStatus.WANT) }
    var favorite by remember(mediaItem.id) { mutableStateOf(savedEntry?.favorite ?: false) }
    var releaseAlert by remember(mediaItem.id) { mutableStateOf(savedEntry?.releaseAlert ?: false) }
    var userRating by remember(mediaItem.id) { mutableDoubleStateOf(savedEntry?.userRating ?: 0.0) }
    var priority by remember(mediaItem.id) { mutableStateOf(savedEntry?.priorityEnum ?: MediaPriority.MEDIUM) }
    var recommendedBy by remember(mediaItem.id) { mutableStateOf(savedEntry?.recommendedBy ?: "") }
    var personalNote by remember(mediaItem.id) { mutableStateOf(savedEntry?.personalNote ?: "") }
    var selectedMoods by remember(mediaItem.id) { mutableStateOf(savedEntry?.moods?.toSet() ?: emptySet()) }
    var selectedListIds by remember(mediaItem.id) { mutableStateOf(savedEntry?.customListIds?.toSet() ?: emptySet()) }
    var progressCurrent by remember(mediaItem.id) { mutableIntStateOf(savedEntry?.progressCurrent ?: 0) }
    var progressTotal by remember(mediaItem.id) {
        mutableIntStateOf(savedEntry?.progressTotal?.takeIf { it > 0 } ?: mediaItem.progressTotal)
    }
    var seasonCurrent by remember(mediaItem.id) { mutableIntStateOf(savedEntry?.seasonCurrent ?: 1) }
    var rewatchCount by remember(mediaItem.id) { mutableIntStateOf(savedEntry?.rewatchCount ?: 0) }

    LaunchedEffect(savedEntry?.updatedAt) {
        if (savedEntry != null) {
            status = savedEntry.statusEnum
            favorite = savedEntry.favorite
            releaseAlert = savedEntry.releaseAlert
            userRating = savedEntry.userRating
            priority = savedEntry.priorityEnum
            recommendedBy = savedEntry.recommendedBy
            personalNote = savedEntry.personalNote
            selectedMoods = savedEntry.moods.toSet()
            selectedListIds = savedEntry.customListIds.toSet()
            progressCurrent = savedEntry.progressCurrent
            if (savedEntry.progressTotal > 0) progressTotal = savedEntry.progressTotal
            seasonCurrent = savedEntry.seasonCurrent
            rewatchCount = savedEntry.rewatchCount
        }
    }

    val normalizedSubscribed = remember(subscribedPlatforms) { subscribedPlatforms.map { it.lowercase() }.toSet() }
    val accent = mediaTypeColor(mediaItem.mediaType)

    fun buildCurrentEntry(): LibraryEntry {
        val base = savedEntry ?: LibraryEntry.fromMediaItem(mediaItem, status)
        val mergedPlatforms = (mediaItem.platformNames + base.platforms).distinct()
        return base.copy(
            title = mediaItem.title,
            creator = mediaItem.creator.ifBlank { base.creator },
            overview = mediaItem.overview.ifBlank { base.overview },
            posterUrl = mediaItem.posterUrl.ifBlank { base.posterUrl },
            backdropUrl = mediaItem.backdropUrl.ifBlank { base.backdropUrl },
            trailerUrl = mediaItem.trailerUrl.ifBlank { base.trailerUrl },
            platforms = mergedPlatforms,
            status = status.name,
            favorite = favorite,
            releaseAlert = releaseAlert,
            userRating = userRating,
            priority = priority.name,
            recommendedBy = recommendedBy,
            personalNote = personalNote,
            moods = selectedMoods.toList(),
            customListIds = selectedListIds.toList(),
            progressCurrent = progressCurrent,
            progressTotal = progressTotal,
            seasonCurrent = seasonCurrent,
            rewatchCount = rewatchCount
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        // Large Full-Bleed Cover Hero
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(370.dp)
        ) {
            MediaPosterImage(
                posterUrl = mediaItem.posterUrl.ifBlank { mediaItem.backdropUrl },
                title = mediaItem.title,
                mediaType = mediaItem.mediaType,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.55f),
                            0.35f to Color.Black.copy(alpha = 0.12f),
                            0.72f to MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                            1f to MaterialTheme.colorScheme.background
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f)
                    ) {
                        IconButton(
                            onClick = {
                                releaseAlert = !releaseAlert
                                onSaveEntry(buildCurrentEntry().copy(releaseAlert = releaseAlert), savedEntry != null)
                            },
                            modifier = Modifier.testTag("detail_alert_button")
                        ) {
                            Icon(
                                imageVector = if (releaseAlert) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
                                contentDescription = stringResource(R.string.cd_release_alert),
                                tint = if (releaseAlert) MovieGold else Color.White
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f)
                    ) {
                        IconButton(
                            onClick = {
                                favorite = !favorite
                                onSaveEntry(buildCurrentEntry().copy(favorite = favorite), savedEntry != null)
                            },
                            modifier = Modifier.testTag("detail_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = stringResource(R.string.cd_favorite),
                                tint = if (favorite) MaterialTheme.colorScheme.secondary else Color.White
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = mediaTypeIcon(mediaItem.mediaType),
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = mediaItem.mediaType.labelEs.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Black
                            )
                        }
                    }
                    if (mediaItem.releaseYear.isNotBlank()) {
                        Text(
                            text = mediaItem.releaseYear,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (mediaItem.communityRating > 0.0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = MovieGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", mediaItem.communityRating),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = mediaItem.title,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (mediaItem.creator.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = mediaItem.creator,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Primary Actions: Watch Trailer + Quick Save
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (mediaItem.trailerUrl.isNotBlank()) {
                    Button(
                        onClick = { onOpenUrl(mediaItem.trailerUrl) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("detail_trailer_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.watch_trailer))
                    }
                }
                OutlinedButton(
                    onClick = { onSaveEntry(buildCurrentEntry(), savedEntry != null) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("detail_quick_save_button")
                ) {
                    Icon(
                        imageVector = if (savedEntry != null) Icons.Filled.BookmarkAdded else Icons.Filled.Save,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (savedEntry != null) "Guardar" else "Añadir")
                }
            }

            // Synopsis & Genres
            if (mediaItem.overview.isNotBlank()) {
                Text(
                    text = mediaItem.overview,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (mediaItem.genres.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    mediaItem.genres.forEach { genre ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = genre,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Where to Watch / Buy / Listen / Read / Play Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.where_to_watch),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    if (mediaItem.availability.isEmpty()) {
                        Text(
                            text = "Añade tu clave opcional de TMDB en Secrets para ver disponibilidad regional en tiempo real de plataformas de streaming.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            mediaItem.availability.forEach { avail ->
                                val isMine = avail.name.lowercase() in normalizedSubscribed
                                PlatformBadgeChip(
                                    availability = avail,
                                    isSubscribedByUser = isMine,
                                    onClick = {
                                        avail.deepLinkUrl?.takeIf { it.isNotBlank() }?.let(onOpenUrl)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Search in User's Telegram Channels (TDLib)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_telegram_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Mis canales de Telegram",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (!isTelegramReady) {
                        Text(
                            text = "Conecta tu cuenta de Telegram en Ajustes para buscar esta obra en tus canales públicos y privados.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        OutlinedButton(
                            onClick = { onSearchTelegramChannels(mediaItem.title) },
                            enabled = telegramSearchState !is TelegramSearchState.Loading,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_telegram_search_button")
                        ) {
                            if (telegramSearchState is TelegramSearchState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Buscando en tus canales…")
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Buscar \"${mediaItem.title}\" en Telegram")
                            }
                        }

                        when (telegramSearchState) {
                            is TelegramSearchState.Idle,
                            is TelegramSearchState.Loading -> Unit

                            is TelegramSearchState.Error -> {
                                Text(
                                    text = telegramSearchState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            is TelegramSearchState.Success -> {
                                if (telegramSearchState.results.isEmpty()) {
                                    Text(
                                        text = "No se encontraron mensajes para \"${telegramSearchState.query}\" en tus canales.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        telegramSearchState.results.forEach { result ->
                                            Surface(
                                                onClick = {
                                                    if (result.deepLink.isNotBlank()) {
                                                        onOpenUrl(result.deepLink)
                                                    }
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = result.chatTitle,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = MaterialTheme.colorScheme.primaryContainer
                                                        ) {
                                                            Text(
                                                                text = result.mediaTypeLabel,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    if (result.fileName.isNotBlank()) {
                                                        Text(
                                                            text = result.fileName,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            maxLines = 2
                                                        )
                                                    }
                                                    if (result.text.isNotBlank()) {
                                                        Text(
                                                            text = result.text.trim().take(180),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 3
                                                        )
                                                    }
                                                    if (result.deepLink.isNotBlank()) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = "Abrir en Telegram",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Status, Priority, Rating & Format-Aware Progress Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Estado y seguimiento",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WatchStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.labelEs) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("status_chip_${st.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Prioridad:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MediaPriority.entries.forEach { prio ->
                            FilterChip(
                                selected = priority == prio,
                                onClick = { priority = prio },
                                label = { Text(prio.labelEs) },
                                modifier = Modifier.testTag("priority_chip_${prio.name.lowercase()}")
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "Tu valoración",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StarRatingSelector(
                            rating = userRating,
                            onRatingChange = { userRating = it }
                        )
                    }

                    // Format-specific Progress Tracker
                    val progressLabel = when (mediaItem.mediaType) {
                        MediaType.SERIES -> "Temp. $seasonCurrent · Episodio $progressCurrent / ${progressTotal.coerceAtLeast(1)}"
                        MediaType.BOOK -> "Páginas leídas: $progressCurrent / ${progressTotal.coerceAtLeast(1)}"
                        MediaType.GAME -> "Horas jugadas: $progressCurrent h"
                        MediaType.MUSIC -> "Pistas escuchadas: $progressCurrent / ${progressTotal.coerceAtLeast(1)}"
                        MediaType.MOVIE -> "Re-visionados: $rewatchCount"
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = progressLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (mediaItem.mediaType != MediaType.MOVIE && progressTotal > 0) {
                            LinearProgressIndicator(
                                progress = { (progressCurrent.toFloat() / progressTotal.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = accent,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (mediaItem.mediaType == MediaType.SERIES) {
                                OutlinedButton(
                                    onClick = { seasonCurrent = (seasonCurrent + 1).coerceAtMost(50) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text("+1 Temp.")
                                }
                            }
                            if (mediaItem.mediaType == MediaType.MOVIE) {
                                OutlinedButton(
                                    onClick = { rewatchCount = (rewatchCount + 1).coerceAtMost(500) },
                                    modifier = Modifier.testTag("rewatch_increment_button")
                                ) {
                                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Registrar re-visionado")
                                }
                            } else {
                                val step = if (mediaItem.mediaType == MediaType.BOOK) 10 else 1
                                IconButton(
                                    onClick = { progressCurrent = (progressCurrent - step).coerceAtLeast(0) },
                                    modifier = Modifier.testTag("progress_minus_button")
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Disminuir progreso")
                                }
                                Text(
                                    text = "$progressCurrent ${mediaItem.mediaType.progressUnitEs}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                IconButton(
                                    onClick = { progressCurrent = (progressCurrent + step).coerceAtMost(100000) },
                                    modifier = Modifier.testTag("progress_plus_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Aumentar progreso")
                                }
                            }
                        }
                    }
                }
            }

            // Recommendation Context & Personal Notes Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.recommendation_note_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = recommendedBy,
                        onValueChange = { if (it.length <= 120) recommendedBy = it },
                        label = { Text(stringResource(R.string.recommended_by_label)) },
                        placeholder = { Text("Ej: Laura, podcast Todopoderosos, Reddit…") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recommended_by_input")
                    )

                    OutlinedTextField(
                        value = personalNote,
                        onValueChange = { if (it.length <= 1200) personalNote = it },
                        label = { Text(stringResource(R.string.personal_note_label)) },
                        placeholder = { Text("Anota por qué te llamó la atención, frases o recuerdos…") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("personal_note_input")
                    )

                    Text(
                        text = "Etiquetas de ambiente (Mood)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CatalogConstants.DEFAULT_MOODS.forEach { mood ->
                            val isSelected = mood in selectedMoods
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedMoods = if (isSelected) selectedMoods - mood else (selectedMoods + mood).take(10).toSet()
                                },
                                label = { Text(mood) }
                            )
                        }
                    }
                }
            }

            // Custom Lists Assignment Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mis listas personalizadas",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(onClick = onQuickCreateList) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nueva lista")
                        }
                    }
                    if (customLists.isEmpty()) {
                        Text(
                            text = "Aún no tienes listas personalizadas. Crea una para agrupar títulos por temática, saga o fin de semana.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            customLists.forEach { list ->
                                val included = list.id in selectedListIds
                                FilterChip(
                                    selected = included,
                                    onClick = {
                                        selectedListIds = if (included) selectedListIds - list.id else selectedListIds + list.id
                                    },
                                    label = { Text(list.name) }
                                )
                            }
                        }
                    }
                }
            }

            // Save & Delete Footer
            Button(
                onClick = { onSaveEntry(buildCurrentEntry(), savedEntry != null) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("detail_save_all_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (savedEntry != null) "Guardar cambios en la nube" else "Guardar en mi biblioteca")
            }

            if (savedEntry != null) {
                TextButton(
                    onClick = {
                        onDeleteEntry(savedEntry.id)
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_delete_button")
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Eliminar de mi biblioteca")
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
