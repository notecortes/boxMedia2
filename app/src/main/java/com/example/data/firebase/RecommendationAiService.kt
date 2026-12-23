package com.example.data.firebase

import android.util.Log
import com.example.data.model.AiRecommendation
import com.example.data.model.LibraryEntry
import com.example.data.model.MediaType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "RecommendationAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class RecommendationAiService {

    private val recommendationSchema = Schema.obj(
        properties = mapOf(
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Exact title of the recommended work"),
                        "mediaType" to Schema.enumeration(
                            values = listOf("MOVIE", "SERIES", "BOOK", "MUSIC", "GAME"),
                            description = "Category of the recommended work"
                        ),
                        "creator" to Schema.string(description = "Director, author, artist, or studio"),
                        "year" to Schema.string(description = "Release year"),
                        "matchScore" to Schema.integer(description = "Affinity percentage from 75 to 99"),
                        "whyItFits" to Schema.string(description = "Personalized explanation in Spanish referencing the user's tastes or mood"),
                        "suggestedPlatform" to Schema.string(description = "Likely platform or store such as Netflix, Prime Video, Spotify, Steam, or Kindle"),
                        "moodTag" to Schema.string(description = "Short mood label in Spanish")
                    )
                ),
                description = "List of 6 curated cross-media recommendations"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "Eres el curador cultural experto de boxMedia, una app multimedia de películas, series, libros, música y videojuegos. " +
                "Responde siempre en español con recomendaciones reales, variadas y precisas basadas en los gustos y notas del usuario. " +
                "No inventes obras ficticias y prioriza sus plataformas suscritas cuando tenga sentido."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recommendationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    suspend fun generateRecommendations(
        library: List<LibraryEntry>,
        subscribedPlatforms: List<String>,
        focusType: MediaType?,
        desiredMood: String?
    ): List<AiRecommendation> {
        val prompt = buildPrompt(library, subscribedPlatforms, focusType, desiredMood)
        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            error("El motor de recomendaciones devolvió una respuesta vacía.")
        }

        return parseRecommendationsJson(rawJson)
    }

    private fun buildPrompt(
        library: List<LibraryEntry>,
        subscribedPlatforms: List<String>,
        focusType: MediaType?,
        desiredMood: String?
    ): String {
        val topLoved = library
            .sortedByDescending { (if (it.favorite) 10.0 else 0.0) + it.userRating }
            .take(12)

        val profileSummary = if (topLoved.isEmpty()) {
            "El usuario está estrenando su biblioteca. Ofrece joyas aclamadas y variadas entre cine, series, libros, música y videojuegos."
        } else {
            topLoved.joinToString("\n") { entry ->
                val noteSnippet = entry.personalNote.take(80).takeIf { it.isNotBlank() }?.let { " | Nota: \"$it\"" }.orEmpty()
                val recBy = entry.recommendedBy.takeIf { it.isNotBlank() }?.let { " | Rec. por: $it" }.orEmpty()
                "- [${entry.typeEnum.labelEs}] ${entry.title} (${entry.releaseYear}) · Nota usuario: ${entry.userRating}/5 · Géneros: ${entry.genres.joinToString(", ")}$recBy$noteSnippet"
            }
        }

        val focusInstruction = focusType?.let {
            "Enfoca al menos 4 de las 6 recomendaciones en formato ${it.pluralEs} y añade 2 conexiones cruzadas de otros formatos."
        } ?: "Incluye una mezcla equilibrada de películas, series, libros, música y videojuegos."

        val moodInstruction = desiredMood?.takeIf { it.isNotBlank() }?.let {
            "Estado de ánimo buscado hoy: $it."
        }.orEmpty()

        val platformInstruction = if (subscribedPlatforms.isNotEmpty()) {
            "Plataformas que paga el usuario: ${subscribedPlatforms.joinToString(", ")}."
        } else ""

        return """
            Genera exactamente 6 recomendaciones culturales personalizadas y reales.
            No repitas ninguno de los títulos que el usuario ya tiene guardados.
            $focusInstruction
            $moodInstruction
            $platformInstruction

            Historial y gustos del usuario:
            $profileSummary
        """.trimIndent()
    }

    private fun parseRecommendationsJson(jsonString: String): List<AiRecommendation> {
        val root = JSONObject(jsonString)
        val array = root.getJSONArray("recommendations")
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    AiRecommendation(
                        title = obj.optString("title").ifBlank { continue },
                        mediaType = MediaType.fromNameOrDefault(obj.optString("mediaType")),
                        creator = obj.optString("creator"),
                        year = obj.optString("year"),
                        matchScore = obj.optInt("matchScore", 90).coerceIn(60, 99),
                        whyItFits = obj.optString("whyItFits"),
                        suggestedPlatform = obj.optString("suggestedPlatform"),
                        moodTag = obj.optString("moodTag")
                    )
                )
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
