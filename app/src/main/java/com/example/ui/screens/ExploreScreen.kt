package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.domain.MediaAnalyticsEngine
import com.example.ui.components.EditorialPosterCard
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.MediaPosterImage
import com.example.ui.components.MediaTypeFilterRow
import com.example.ui.components.mediaTypeColor
import com.example.ui.components.mediaTypeIcon
import com.example.ui.theme.MovieGold
import com.example.ui.viewmodel.ExploreUiState
import java.util.Locale

@Composable
fun ExploreScreen(
    exploreState: ExploreUiState,
    savedEntries: List<LibraryEntry>,
    subscribedPlatforms: List<String>,
    isTmdbConfigured: Boolean,
    onQueryChange: (String) -> Unit,
    onTypeSelected: (MediaType?) -> Unit,
    onToggleMyPlatforms: (Boolean) -> Unit,
    onOpenItem: (MediaItem) -> Unit,
    onWatchTrailer: (MediaItem) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val savedById = remember(savedEntries) { savedEntries.associateBy { it.mediaId } }
    val filteredItems = remember(exploreState.items, exploreState.onlyMyPlatforms, subscribedPlatforms) {
        MediaAnalyticsEngine.filterCatalogByPlatforms(
            items = exploreState.items,
            onlyMyPlatforms = exploreState.onlyMyPlatforms,
            subscribedPlatforms = subscribedPlatforms.toSet()
        )
    }

    val groupedByType = remember(filteredItems, exploreState.query, exploreState.selectedType) {
        if (exploreState.query.isBlank() && exploreState.selectedType == null) {
            MediaType.entries.mapNotNull { type ->
                val list = filteredItems.filter { it.mediaType == type }
                if (list.isNotEmpty()) type to list else null
            }
        } else {
            emptyList()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("explore_list"),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "boxMedia",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isTmdbConfigured) {
                                "Catálogo global activo · TMDB + APIs abiertas"
                            } else {
                                "Catálogo en vivo · Cine, Series, Libros, Música y Juegos"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("explore_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Actualizar catálogo",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = exploreState.query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (exploreState.query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input")
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FilterChip(
                        selected = exploreState.onlyMyPlatforms,
                        onClick = { onToggleMyPlatforms(!exploreState.onlyMyPlatforms) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Subscriptions,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(R.string.only_my_platforms)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.tertiary
                        ),
                        modifier = Modifier.testTag("toggle_my_platforms_chip")
                    )

                    Text(
                        text = "${filteredItems.size} títulos",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            MediaTypeFilterRow(
                selectedType = exploreState.selectedType,
                onSelect = onTypeSelected
            )
            Spacer(Modifier.height(14.dp))
        }

        if (exploreState.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Consultando plataformas y catálogos…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (filteredItems.isEmpty()) {
            item {
                EmptyVaultState(
                    title = if (exploreState.onlyMyPlatforms) {
                        "Sin coincidencias en tus plataformas"
                    } else {
                        "No encontramos resultados"
                    },
                    subtitle = exploreState.errorMessage
                        ?: "Prueba a buscar otro título o desactivar el filtro de tus plataformas."
                )
            }
        } else {
            val featured = filteredItems.firstOrNull()
            if (featured != null && exploreState.query.isBlank()) {
                item {
                    FeaturedEditorialBanner(
                        item = featured,
                        onOpenItem = { onOpenItem(featured) },
                        onWatchTrailer = { onWatchTrailer(featured) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }

            if (groupedByType.isNotEmpty()) {
                groupedByType.forEach { (type, list) ->
                    item(key = "section_${type.name}") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = mediaTypeIcon(type),
                                        contentDescription = null,
                                        tint = mediaTypeColor(type),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Destacados en ${type.pluralEs}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                Text(
                                    text = "Ver todo",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onTypeSelected(type) }
                                        .padding(horizontal = 8.dp, vertical = 12.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(list, key = { it.id }) { media ->
                                    val saved = savedById[media.id]
                                    EditorialPosterCard(
                                        item = media,
                                        isSaved = saved != null,
                                        isFavorite = saved?.favorite == true,
                                        onClick = { onOpenItem(media) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(22.dp))
                        }
                    }
                }
            } else {
                items(filteredItems, key = { it.id }) { media ->
                    val saved = savedById[media.id]
                    SearchResultRow(
                        item = media,
                        isSaved = saved != null,
                        isFavorite = saved?.favorite == true,
                        onClick = { onOpenItem(media) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedEditorialBanner(
    item: MediaItem,
    onOpenItem: () -> Unit,
    onWatchTrailer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = mediaTypeColor(item.mediaType)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(248.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onOpenItem)
            .testTag("featured_hero_banner")
    ) {
        MediaPosterImage(
            posterUrl = item.backdropUrl.ifBlank { item.posterUrl },
            title = item.title,
            mediaType = item.mediaType,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.15f),
                        0.45f to Color.Black.copy(alpha = 0.55f),
                        1f to Color.Black.copy(alpha = 0.92f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent
                ) {
                    Text(
                        text = item.mediaType.labelEs.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (item.communityRating > 0.0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = MovieGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", item.communityRating),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
                item.platformNames.firstOrNull()?.let { platform ->
                    Text(
                        text = "• $platform",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item.overview.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.overview,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenItem,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("hero_open_detail_button")
                ) {
                    Text("Dónde ver y ficha")
                }
                OutlinedButton(
                    onClick = onWatchTrailer,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier.testTag("hero_trailer_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tráiler")
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    item: MediaItem,
    isSaved: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = mediaTypeColor(item.mediaType)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_row_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaPosterImage(
                posterUrl = item.posterUrl,
                title = item.title,
                mediaType = item.mediaType,
                modifier = Modifier
                    .width(68.dp)
                    .height(96.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = mediaTypeIcon(item.mediaType),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = listOfNotNull(
                            item.mediaType.labelEs,
                            item.releaseYear.takeIf { it.isNotBlank() }
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                    if (isFavorite) {
                        Text(
                            text = "★ Favorito",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    } else if (isSaved) {
                        Text(
                            text = "• En biblioteca",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.creator.isNotBlank()) {
                    Text(
                        text = item.creator,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (item.platformNames.isNotEmpty()) {
                    Text(
                        text = "Disponible: ${item.platformNames.take(3).joinToString(" · ")}",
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
