package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ReleaseNotificationManager
import com.example.data.model.CatalogConstants
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferencesDoc
import com.example.data.telegram.TelegramAuthUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    userEmail: String?,
    userDisplayName: String?,
    preferences: UserPreferencesDoc,
    isTmdbConfigured: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onRegionChange: (String) -> Unit,
    onTogglePlatform: (String) -> Unit,
    onToggleReleaseNotifications: (Boolean) -> Unit,
    onExportJsonUri: (Uri) -> Unit,
    onImportJsonUri: (Uri) -> Unit,
    onSignOut: () -> Unit,
    telegramAuthState: TelegramAuthUiState = TelegramAuthUiState.Disconnected,
    savedTelegramApiId: String = "",
    savedTelegramApiHash: String = "",
    onTelegramConnect: (String, String) -> Unit = { _, _ -> },
    onTelegramSubmitPhone: (String) -> Unit = {},
    onTelegramSubmitCode: (String) -> Unit = {},
    onTelegramSubmitPassword: (String) -> Unit = {},
    onTelegramLogout: () -> Unit = {},
    telegramFeedbackMessage: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var apiIdInput by remember(savedTelegramApiId) { mutableStateOf(savedTelegramApiId) }
    var apiHashInput by remember(savedTelegramApiHash) { mutableStateOf(savedTelegramApiHash) }
    var phoneInput by remember { mutableStateOf("") }
    var codeInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportJsonUri(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportJsonUri(uri)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleReleaseNotifications(granted)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Ajustes y Backup",
                style = MaterialTheme.typography.headlineLarge
            )
        }

        // Account & Cloud Sync Card
        item {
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Cuenta Google conectada",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = userEmail ?: "Sincronización en la nube activa",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Text(
                        text = "Tus favoritos, listas personalizadas, notas de recomendación y progreso se respaldan automáticamente en Firebase Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                exportLauncher.launch("boxMedia_backup_$stamp.json")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_json_backup_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exportar JSON")
                        }
                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_json_backup_button")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restaurar")
                        }
                    }

                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cerrar sesión")
                    }
                }
            }
        }

        // Theme Mode Card
        item {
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
                    Text(
                        text = "Apariencia",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeModeEnum == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.labelEs) },
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // My Subscribed Platforms
        item {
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
                    Text(
                        text = "Mis plataformas suscritas",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Selecciona tus servicios de streaming, música, lectura y videojuegos para filtrar con el modo \"Solo mis plataformas\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CatalogConstants.DEFAULT_PLATFORMS.forEach { platform ->
                            val selected = platform in preferences.subscribedPlatforms
                            FilterChip(
                                selected = selected,
                                onClick = { onTogglePlatform(platform) },
                                label = { Text(platform) },
                                modifier = Modifier.testTag("sub_platform_$platform")
                            )
                        }
                    }
                }
            }
        }

        // Streaming Region & Notifications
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
                        text = "Región y alertas",
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CatalogConstants.SUPPORTED_REGIONS.forEach { (code, name) ->
                            FilterChip(
                                selected = preferences.regionCode.equals(code, ignoreCase = true),
                                onClick = { onRegionChange(code) },
                                label = { Text("$name ($code)") }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Notificaciones de estrenos",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Avisos locales cuando los títulos en tu radar se estrenan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.releaseNotificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ReleaseNotificationManager.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleReleaseNotifications(enabled)
                                }
                            },
                            modifier = Modifier.testTag("release_notifications_switch")
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isTmdbConfigured) {
                            "Estado TMDB: Conectado (proveedores regionales JustWatch y tráilers oficiales activos)."
                        } else {
                            "Estado TMDB: Opcional sin configurar. Usando APIs abiertas (TVMaze, iTunes, Open Library, CheapShark y FreeToGame). Puedes añadir TMDB_API_KEY en el panel Secrets de AI Studio para ampliar proveedores de streaming."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Telegram (TDLib) Integration Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("telegram_settings_card")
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
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Telegram (TDLib)",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Text(
                        text = "Conecta tu cuenta de Telegram para buscar títulos directamente en tus canales públicos y privados desde la ficha de cada obra.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    when (telegramAuthState) {
                        is TelegramAuthUiState.Disconnected,
                        is TelegramAuthUiState.Error -> {
                            if (telegramAuthState is TelegramAuthUiState.Error) {
                                Text(
                                    text = telegramAuthState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Text(
                                text = "Obtén tu API ID y API Hash gratis en my.telegram.org (se guardan solo en tu móvil).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = apiIdInput,
                                onValueChange = { apiIdInput = it.filter(Char::isDigit) },
                                label = { Text("API ID") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("telegram_api_id_input")
                            )
                            OutlinedTextField(
                                value = apiHashInput,
                                onValueChange = { apiHashInput = it },
                                label = { Text("API Hash") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("telegram_api_hash_input")
                            )
                            Button(
                                onClick = { onTelegramConnect(apiIdInput, apiHashInput) },
                                enabled = apiIdInput.isNotBlank() && apiHashInput.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("telegram_connect_button")
                            ) {
                                Text("Conectar Telegram")
                            }
                        }

                        is TelegramAuthUiState.Connecting -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Inicializando cliente de Telegram…",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        is TelegramAuthUiState.WaitPhoneNumber -> {
                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { phoneInput = it },
                                label = { Text("Teléfono con prefijo (ej. +34600123456)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("telegram_phone_input")
                            )
                            Button(
                                onClick = { onTelegramSubmitPhone(phoneInput) },
                                enabled = phoneInput.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Enviar código")
                            }
                        }

                        is TelegramAuthUiState.WaitCode -> {
                            if (telegramAuthState.codeDestinationHint.isNotBlank()) {
                                Text(
                                    text = telegramAuthState.codeDestinationHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = { codeInput = it },
                                label = { Text("Código de verificación") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("telegram_code_input")
                            )
                            Button(
                                onClick = { onTelegramSubmitCode(codeInput) },
                                enabled = codeInput.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Verificar código")
                            }
                        }

                        is TelegramAuthUiState.WaitPassword -> {
                            if (telegramAuthState.passwordHint.isNotBlank()) {
                                Text(
                                    text = "Pista: ${telegramAuthState.passwordHint}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it },
                                label = { Text("Contraseña 2FA de Telegram") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("telegram_password_input")
                            )
                            Button(
                                onClick = { onTelegramSubmitPassword(passwordInput) },
                                enabled = passwordInput.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Desbloquear")
                            }
                        }

                        is TelegramAuthUiState.Ready -> {
                            val handle = telegramAuthState.username.takeIf { it.isNotBlank() }?.let { " (@$it)" }.orEmpty()
                            Text(
                                text = "Conectado como ${telegramAuthState.displayName}$handle",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "Búsqueda en tus canales públicos y privados activa desde el detalle de cada película, serie, libro, álbum o juego.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = onTelegramLogout,
                                modifier = Modifier.testTag("telegram_logout_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Desconectar Telegram")
                            }
                        }
                    }

                    if (!telegramFeedbackMessage.isNullOrBlank()) {
                        Text(
                            text = telegramFeedbackMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
