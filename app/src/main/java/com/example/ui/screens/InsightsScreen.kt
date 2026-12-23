package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AiRecommendation
import com.example.data.model.CatalogConstants
import com.example.data.model.MediaStats
import com.example.data.model.MediaType
import com.example.ui.components.mediaTypeColor
import com.example.ui.components.mediaTypeIcon
import com.example.ui.viewmodel.AiUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    stats: MediaStats,
    aiState: AiUiState,
    onGenerateRecommendations: (MediaType?, String?) -> Unit,
    onSearchRecommendation: (String, MediaType) -> Unit,
    modifier: Modifier = Modifier
) {
    var focusType by remember { mutableStateOf<MediaType?>(null) }
    var selectedMood by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("insights_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Estadísticas e IA",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = "Tu actividad cultural real y recomendaciones cruzadas a medida.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Key Editorial KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiTile(
                        label = "Guardados",
                        value = stats.totalItems.toString(),
                        subtitle = "${stats.favoritesCount} favoritos",
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiTile(
                        label = "Completados",
                        value = stats.completedCount.toString(),
                        subtitle = "${stats.completedHours}h disfrutadas",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiTile(
                        label = "Nota media",
                        value = if (stats.averageUserRating > 0) String.format(Locale.US, "%.1f★", stats.averageUserRating) else "—",
                        subtitle = "${stats.totalRewatches} re-visionados",
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiTile(
                        label = "Backlog estimado",
                        value = "${stats.backlogHours}h",
                        subtitle = "${stats.wantCount} pendientes",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Media Distribution Canvas Chart
        item {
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
                        text = "Distribución por formato",
                        style = MaterialTheme.typography.titleMedium
                    )
                    val maxCount = (stats.countByType.values.maxOrNull() ?: 1).coerceAtLeast(1)
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    MediaType.entries.forEach { type ->
                        val count = stats.countByType[type] ?: 0
                        val barColor = mediaTypeColor(type)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = mediaTypeIcon(type),
                                contentDescription = null,
                                tint = barColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = type.pluralEs,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.width(82.dp)
                            )
                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(12.dp)
                            ) {
                                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                                drawRoundRect(
                                    color = trackColor,
                                    size = size,
                                    cornerRadius = radius
                                )
                                val fraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                                if (fraction > 0f) {
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width * fraction, size.height),
                                        cornerRadius = radius
                                    )
                                }
                            }
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.width(28.dp)
                            )
                        }
                    }

                    if (stats.topPlatforms.isNotEmpty() || stats.topRecommenders.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        if (stats.topPlatforms.isNotEmpty()) {
                            Text(
                                text = "Top plataformas: ${stats.topPlatforms.take(4).joinToString(" · ") { "${it.first} (${it.second})" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        if (stats.topRecommenders.isNotEmpty()) {
                            Text(
                                text = "Mejores recomendadores: ${stats.topRecommenders.take(3).joinToString(" · ") { "${it.first} (${it.second})" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Personalized AI Recommendations Section (Firebase AI Logic)
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Curador IA según tus gustos",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Text(
                        text = "Analiza tus favoritos, valoraciones y notas para descubrir películas, series, libros, álbumes y videojuegos afines.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = focusType == null,
                            onClick = { focusType = null },
                            label = { Text("Cruce total") }
                        )
                        MediaType.entries.forEach { t ->
                            FilterChip(
                                selected = focusType == t,
                                onClick = { focusType = if (focusType == t) null else t },
                                label = { Text(t.pluralEs) }
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CatalogConstants.DEFAULT_MOODS.take(5).forEach { mood ->
                            FilterChip(
                                selected = selectedMood == mood,
                                onClick = { selectedMood = if (selectedMood == mood) null else mood },
                                label = { Text(mood) }
                            )
                        }
                    }

                    Button(
                        onClick = { onGenerateRecommendations(focusType, selectedMood) },
                        enabled = aiState !is AiUiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_ai_recommendations_button")
                    ) {
                        if (aiState is AiUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Analizando tus gustos…")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.ai_generate_button))
                        }
                    }

                    if (aiState is AiUiState.Error) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (aiState is AiUiState.Success) {
            items(aiState.items) { rec ->
                AiRecommendationCard(
                    rec = rec,
                    onSearchClick = { onSearchRecommendation(rec.title, rec.mediaType) }
                )
            }
        }
    }
}

@Composable
private fun StatKpiTile(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AiRecommendationCard(
    rec: AiRecommendation,
    onSearchClick: () -> Unit
) {
    val accent = mediaTypeColor(rec.mediaType)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_rec_card_${rec.title}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = mediaTypeIcon(rec.mediaType),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${rec.mediaType.labelEs} · ${rec.year}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${rec.matchScore}% afinidad",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = rec.title,
                style = MaterialTheme.typography.titleLarge
            )
            if (rec.creator.isNotBlank()) {
                Text(
                    text = rec.creator,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = rec.whyItFits,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = listOfNotNull(
                        rec.suggestedPlatform.takeIf { it.isNotBlank() },
                        rec.moodTag.takeIf { it.isNotBlank() }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onSearchClick,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Buscar")
                }
            }
        }
    }
}
