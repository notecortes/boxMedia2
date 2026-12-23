package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.data.model.BackupSnapshot
import com.example.data.model.CustomMediaList
import com.example.data.model.LibraryEntry
import com.example.data.model.UserPreferencesDoc
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackupSerializer {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(BackupSnapshot::class.java).indent("  ")

    fun createSnapshot(
        library: List<LibraryEntry>,
        customLists: List<CustomMediaList>,
        preferences: UserPreferencesDoc,
        nowEpochMs: Long = System.currentTimeMillis()
    ): BackupSnapshot = BackupSnapshot(
        schemaVersion = 1,
        appName = "boxMedia",
        exportedAtEpochMs = nowEpochMs,
        libraryItems = library.map { it.toBackupDto() },
        customLists = customLists.map { it.toBackupDto() },
        preferences = preferences.toBackupDto()
    )

    fun toJson(snapshot: BackupSnapshot): String = adapter.toJson(snapshot)

    fun fromJson(json: String): Result<BackupSnapshot> = runCatching {
        require(json.isNotBlank()) { "El archivo de copia de seguridad está vacío." }
        val parsed = adapter.fromJson(json)
            ?: error("No se pudo interpretar el formato JSON de boxMedia.")
        require(parsed.schemaVersion in 1..2) {
            "Versión de copia de seguridad no compatible (v${parsed.schemaVersion})."
        }
        parsed
    }

    suspend fun writeSnapshotToUri(
        context: Context,
        uri: Uri,
        snapshot: BackupSnapshot
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = toJson(snapshot)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("No se pudo abrir el archivo de destino para escribir el backup.")
        }
    }

    suspend fun readSnapshotFromUri(
        context: Context,
        uri: Uri
    ): Result<BackupSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val json = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("No se pudo leer el archivo seleccionado.")
            fromJson(json).getOrThrow()
        }
    }
}
