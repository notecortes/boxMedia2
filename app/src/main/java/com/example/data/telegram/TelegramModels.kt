package com.example.data.telegram

sealed interface TelegramAuthUiState {
    data object Disconnected : TelegramAuthUiState
    data object Connecting : TelegramAuthUiState
    data object WaitPhoneNumber : TelegramAuthUiState
    data class WaitCode(val codeDestinationHint: String = "") : TelegramAuthUiState
    data class WaitPassword(val passwordHint: String = "") : TelegramAuthUiState
    data class Ready(
        val displayName: String,
        val username: String = "",
        val phoneNumber: String = ""
    ) : TelegramAuthUiState
    data class Error(val message: String, val previousStep: String = "") : TelegramAuthUiState
}

data class TelegramSearchResult(
    val chatId: Long,
    val messageId: Long,
    val chatTitle: String,
    val text: String,
    val mediaTypeLabel: String,
    val fileName: String = "",
    val dateEpochSec: Int = 0,
    val deepLink: String = ""
)

sealed interface TelegramSearchState {
    data object Idle : TelegramSearchState
    data object Loading : TelegramSearchState
    data class Success(val results: List<TelegramSearchResult>, val query: String) : TelegramSearchState
    data class Error(val message: String) : TelegramSearchState
}
