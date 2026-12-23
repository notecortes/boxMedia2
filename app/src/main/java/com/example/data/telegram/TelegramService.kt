package com.example.data.telegram

import android.content.Context
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "TelegramService"

class TelegramService(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val chatTitleCache = ConcurrentHashMap<Long, String>()

    @Volatile
    private var client: Client? = null

    @Volatile
    private var configuredApiId: Int = 0

    @Volatile
    private var configuredApiHash: String = ""

    private val _authState = MutableStateFlow<TelegramAuthUiState>(TelegramAuthUiState.Disconnected)
    val authState: StateFlow<TelegramAuthUiState> = _authState.asStateFlow()

    val isReady: Boolean
        get() = _authState.value is TelegramAuthUiState.Ready

    @Synchronized
    fun start(apiId: Int, apiHash: String) {
        val cleanHash = apiHash.trim()
        if (apiId <= 0 || cleanHash.isEmpty()) {
            _authState.value = TelegramAuthUiState.Error(
                "Introduce un API ID numérico y un API Hash válidos de my.telegram.org."
            )
            return
        }
        configuredApiId = apiId
        configuredApiHash = cleanHash

        if (client != null) {
            if (_authState.value is TelegramAuthUiState.Error || _authState.value is TelegramAuthUiState.Disconnected) {
                scope.launch {
                    try {
                        val state = send(TdApi.GetAuthorizationState())
                        handleAuthorizationState(state)
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to query authorization state", e)
                        _authState.value = TelegramAuthUiState.Error(
                            e.localizedMessage ?: "No se pudo consultar el estado de Telegram."
                        )
                    }
                }
            }
            return
        }

        _authState.value = TelegramAuthUiState.Connecting
        try {
            Client.setLogMessageHandler(0) { _, _ -> }
            client = Client.create(
                { obj -> handleUpdate(obj) },
                { err -> Log.e(TAG, "TDLib update exception", err) },
                { err -> Log.e(TAG, "TDLib default exception", err) }
            )
            scope.launch {
                try {
                    val state = send(TdApi.GetAuthorizationState())
                    handleAuthorizationState(state)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to init TDLib auth state", e)
                    _authState.value = TelegramAuthUiState.Error(
                        e.localizedMessage ?: "Error al inicializar TDLib."
                    )
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Unable to initialize native TDLib client", t)
            _authState.value = TelegramAuthUiState.Error(
                "No se pudo cargar TDLib en este dispositivo: ${t.localizedMessage ?: t.javaClass.simpleName}"
            )
        }
    }

    private fun handleUpdate(obj: TdApi.Object) {
        if (obj is TdApi.UpdateAuthorizationState) {
            handleAuthorizationState(obj.authorizationState)
        }
    }

    private fun handleAuthorizationState(state: TdApi.AuthorizationState) {
        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> {
                scope.launch {
                    try {
                        val dbDir = File(context.filesDir, "tdlib/db").apply { mkdirs() }
                        val filesDir = File(context.filesDir, "tdlib/files").apply { mkdirs() }
                        val params = TdApi.SetTdlibParameters().apply {
                            useTestDc = false
                            databaseDirectory = dbDir.absolutePath
                            filesDirectory = filesDir.absolutePath
                            databaseEncryptionKey = ByteArray(0)
                            useFileDatabase = true
                            useChatInfoDatabase = true
                            useMessageDatabase = true
                            useSecretChats = false
                            apiId = configuredApiId
                            apiHash = configuredApiHash
                            systemLanguageCode = Locale.getDefault().language.ifBlank { "es" }
                            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
                            systemVersion = "Android ${Build.VERSION.RELEASE}"
                            applicationVersion = "1.0"
                        }
                        send(params)
                    } catch (e: Exception) {
                        Log.e(TAG, "SetTdlibParameters failed", e)
                        _authState.value = TelegramAuthUiState.Error(
                            e.localizedMessage ?: "Error configurando parámetros de Telegram."
                        )
                    }
                }
            }

            is TdApi.AuthorizationStateWaitPhoneNumber -> {
                _authState.value = TelegramAuthUiState.WaitPhoneNumber
            }

            is TdApi.AuthorizationStateWaitCode -> {
                val hint = when (val type = state.codeInfo?.type) {
                    is TdApi.AuthenticationCodeTypeTelegramMessage -> "Código enviado a tu app de Telegram"
                    is TdApi.AuthenticationCodeTypeSms -> "Código enviado por SMS"
                    else -> "Introduce el código recibido"
                }
                _authState.value = TelegramAuthUiState.WaitCode(hint)
            }

            is TdApi.AuthorizationStateWaitPassword -> {
                _authState.value = TelegramAuthUiState.WaitPassword(state.passwordHint.orEmpty())
            }

            is TdApi.AuthorizationStateReady -> {
                scope.launch {
                    try {
                        val me = send(TdApi.GetMe())
                        val fullName = listOfNotNull(me.firstName, me.lastName)
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                            .ifBlank { "Cuenta de Telegram" }
                        val username = me.usernames?.activeUsernames?.firstOrNull().orEmpty()
                        _authState.value = TelegramAuthUiState.Ready(
                            displayName = fullName,
                            username = username,
                            phoneNumber = me.phoneNumber.orEmpty()
                        )
                    } catch (e: Exception) {
                        Log.w(TAG, "GetMe failed while ready", e)
                        _authState.value = TelegramAuthUiState.Ready(
                            displayName = "Cuenta de Telegram"
                        )
                    }
                }
            }

            is TdApi.AuthorizationStateClosed -> {
                client = null
                chatTitleCache.clear()
                _authState.value = TelegramAuthUiState.Disconnected
            }

            else -> {
                // Other transient states (logging out, closing, etc.)
            }
        }
    }

    suspend fun submitPhoneNumber(phone: String): Result<Unit> = runCatching {
        val cleaned = phone.trim()
        require(cleaned.isNotEmpty()) { "Introduce tu número con prefijo internacional (ej. +34600123456)." }
        send(TdApi.SetAuthenticationPhoneNumber(cleaned, TdApi.PhoneNumberAuthenticationSettings()))
        Unit
    }

    suspend fun submitCode(code: String): Result<Unit> = runCatching {
        val cleaned = code.trim()
        require(cleaned.isNotEmpty()) { "Introduce el código de verificación de Telegram." }
        send(TdApi.CheckAuthenticationCode(cleaned))
        Unit
    }

    suspend fun submitPassword(password: String): Result<Unit> = runCatching {
        require(password.isNotEmpty()) { "Introduce tu contraseña de verificación en dos pasos." }
        send(TdApi.CheckAuthenticationPassword(password))
        Unit
    }

    suspend fun logOut(): Result<Unit> = runCatching {
        if (client != null) {
            send(TdApi.LogOut())
        }
        chatTitleCache.clear()
        _authState.value = TelegramAuthUiState.Disconnected
        Unit
    }

    suspend fun searchInChannels(query: String, limit: Int = 25): Result<List<TelegramSearchResult>> {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            return Result.success(emptyList())
        }
        if (!isReady || client == null) {
            return Result.failure(IllegalStateException("Conecta tu cuenta de Telegram en Ajustes para buscar en tus canales."))
        }
        return try {
            val found = send(
                TdApi.SearchMessages(
                    null,
                    cleanQuery,
                    "",
                    limit.coerceIn(1, 50),
                    null,
                    TdApi.SearchMessagesChatTypeFilterChannel(),
                    0,
                    0
                )
            )
            val messages = found.messages ?: emptyArray()
            val results = messages.map { msg ->
                val title = resolveChatTitle(msg.chatId)
                val (mediaLabel, fileName, bodyText) = extractMessageSummary(msg.content)
                val link = try {
                    send(TdApi.GetMessageLink(msg.chatId, msg.id, 0, 0, "", false, false)).link.orEmpty()
                } catch (_: Exception) {
                    ""
                }
                TelegramSearchResult(
                    chatId = msg.chatId,
                    messageId = msg.id,
                    chatTitle = title,
                    text = bodyText,
                    mediaTypeLabel = mediaLabel,
                    fileName = fileName,
                    dateEpochSec = msg.date,
                    deepLink = link
                )
            }
            Result.success(results)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Channel search failed for query=$cleanQuery", e)
            Result.failure(e)
        }
    }

    private suspend fun resolveChatTitle(chatId: Long): String {
        chatTitleCache[chatId]?.let { return it }
        return try {
            val chat = send(TdApi.GetChat(chatId))
            val title = chat.title?.takeIf { it.isNotBlank() } ?: "Canal"
            chatTitleCache[chatId] = title
            title
        } catch (_: Exception) {
            "Canal"
        }
    }

    private fun extractMessageSummary(content: TdApi.MessageContent?): Triple<String, String, String> =
        when (content) {
            is TdApi.MessageVideo -> Triple(
                "Video",
                content.video?.fileName.orEmpty(),
                content.caption?.text.orEmpty()
            )
            is TdApi.MessageDocument -> Triple(
                "Documento",
                content.document?.fileName.orEmpty(),
                content.caption?.text.orEmpty()
            )
            is TdApi.MessageAudio -> Triple(
                "Audio",
                listOfNotNull(content.audio?.performer, content.audio?.title)
                    .filter { it.isNotBlank() }
                    .joinToString(" – ")
                    .ifBlank { content.audio?.fileName.orEmpty() },
                content.caption?.text.orEmpty()
            )
            is TdApi.MessagePhoto -> Triple(
                "Foto",
                "",
                content.caption?.text.orEmpty()
            )
            is TdApi.MessageText -> Triple(
                "Texto",
                "",
                content.text?.text.orEmpty()
            )
            else -> Triple("Mensaje", "", "")
        }

    private suspend fun <T : TdApi.Object> send(function: TdApi.Function<T>): T {
        val activeClient = client ?: throw IllegalStateException("TDLib no está inicializado.")
        return suspendCancellableCoroutine { cont ->
            activeClient.send(
                function,
                { result ->
                    if (!cont.isActive) return@send
                    if (result is TdApi.Error) {
                        cont.resumeWithException(IllegalStateException(result.message ?: "Error TDLib (${result.code})"))
                    } else {
                        @Suppress("UNCHECKED_CAST")
                        cont.resume(result as T)
                    }
                },
                { err ->
                    if (cont.isActive) {
                        cont.resumeWithException(err)
                    }
                }
            )
        }
    }
}
