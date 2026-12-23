package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ReleaseNotificationManager
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaItem
import com.example.data.model.ReleaseEvent
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.MediaPosterImage
import com.example.ui.components.mediaTypeColor
import com.example.ui.theme.MovieGold
import com.example.ui.viewmodel.ReleasesUiState

@Composable
fun ReleasesScreen(
    releasesState: ReleasesUiState,
    savedEntries: List<LibraryEntry>,
    notificationsEnabled: Boolean,
    onOpenItem: (MediaItem) -> Unit,
    onToggleReleaseAlert: (MediaItem) -> Unit,
    onRefresh: () -> Unit,
    onNotifyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val trackedAlerts = remember(savedEntries) { savedEntries.filter { it.releaseAlert } }
    val alertedIds = remember(trackedAlerts) { trackedAlerts.map { it.mediaId }.toSet() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val firstTitle = trackedAlerts.firstOrNull()?.title
                ?: releasesState.events.firstOrNull()?.mediaItem?.title
                ?: "Nuevos estrenos"
            ReleaseNotificationManager.postReleaseNotification(
                context = context,
                title = "boxMedia · Alerta de estreno",
                body = "Seguimiento activo para $firstTitle y ${trackedAlerts.size.coerceAtLeast(1)} títulos en tu radar."
            )
            onNotifyFeedback("Notificaciones de estrenos activadas.")
        } else {
            onNotifyFeedback("Permiso de notificaciones denegado. Puedes activarlo en Ajustes del sistema.")
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Estrenos y Alertas",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "Calendario en directo de cine, series en streaming y lanzamientos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("releases_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Actualizar estrenos",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${trackedAlerts.size} alertas activas",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (notificationsEnabled) {
                                "Recibirás avisos locales cuando lleguen los estrenos que sigues."
                            } else {
                                "Activa las notificaciones para no perderte ningún estreno."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ReleaseNotificationManager.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val nextTitle = trackedAlerts.firstOrNull()?.title
                                    ?: releasesState.events.firstOrNull()?.mediaItem?.title
                                    ?: "Nuevos estrenos"
                                val sent = ReleaseNotificationManager.postReleaseNotification(
                                    context = context,
                                    title = "boxMedia · Radar de estrenos",
                                    body = "Novedades disponibles: $nextTitle ya está en tu calendario."
                                )
                                onNotifyFeedback(
                                    if (sent) "Notificación de estreno enviada."
                                    else "Habilita las notificaciones en Android para recibir avisos."
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("test_release_notification_button")
                    ) {
                        Text("Probar")
                    }
                }
            }
        }

        if (trackedAlerts.isNotEmpty()) {
            item {
                Text(
                    text = "Tu radar personal",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(trackedAlerts, key = { "alert_${it.id}" }) { entry ->
                val item = entry.toMediaItem()
                ReleaseRowCard(
                    event = ReleaseEvent(
                        mediaItem = item,
                        releaseDateLabel = entry.releaseDateLabel.ifBlank { entry.releaseYear.ifBlank { "Seguimiento activo" } },
                        platformBadge = entry.platforms.firstOrNull() ?: entry.typeEnum.labelEs,
                        isUpcoming = true
                    ),
                    isAlerted = true,
                    onClick = { onOpenItem(item) },
                    onToggleAlert = { onToggleReleaseAlert(item) }
                )
            }
        }

        item {
            Text(
                text = "Novedades y próximos estrenos",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (releasesState.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (releasesState.events.isEmpty()) {
            item {
                EmptyVaultState(
                    title = "Sin estrenos cargados",
                    subtitle = releasesState.errorMessage ?: "Pulsa actualizar para consultar los últimos lanzamientos."
                )
            }
        } else {
            items(releasesState.events, key = { it.mediaItem.id }) { event ->
                ReleaseRowCard(
                    event = event,
                    isAlerted = event.mediaItem.id in alertedIds,
                    onClick = { onOpenItem(event.mediaItem) },
                    onToggleAlert = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !ReleaseNotificationManager.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onToggleReleaseAlert(event.mediaItem)
                    }
                )
            }
        }
    }
}

@Composable
private fun ReleaseRowCard(
    event: ReleaseEvent,
    isAlerted: Boolean,
    onClick: () -> Unit,
    onToggleAlert: () -> Unit
) {
    val accent = mediaTypeColor(event.mediaItem.mediaType)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("release_card_${event.mediaItem.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaPosterImage(
                posterUrl = event.mediaItem.posterUrl,
                title = event.mediaItem.title,
                mediaType = event.mediaItem.mediaType,
                modifier = Modifier
                    .width(62.dp)
                    .height(88.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = event.mediaItem.mediaType.labelEs,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = event.releaseDateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = event.mediaItem.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = event.platformBadge,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            IconButton(
                onClick = onToggleAlert,
                modifier = Modifier.testTag("release_bell_${event.mediaItem.id}")
            ) {
                Icon(
                    imageVector = if (isAlerted) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
                    contentDescription = stringResource(R.string.cd_release_alert),
                    tint = if (isAlerted) MovieGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
