package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.BackupSnapshot
import com.example.data.model.CustomMediaList
import com.example.data.model.LibraryEntry
import com.example.data.model.UserPreferencesDoc
import com.example.data.model.sanitizeDocId
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class UserDataRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para sincronizar datos.")
        check(uid == expectedUserId) { "La sesión activa cambió; operación cancelada." }
        return uid
    }

    fun observeLibraryItems(userId: String): Flow<List<LibraryEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/libraryItems"
        emitAll(
            db.collection("users").document(uid).collection("libraryItems")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LibraryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomLists(userId: String): Flow<List<CustomMediaList>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/customLists"
        emitAll(
            db.collection("users").document(uid).collection("customLists")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomMediaList::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePreferences(userId: String): Flow<UserPreferencesDoc> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/preferences/profile"
        emitAll(
            db.collection("users").document(uid).collection("preferences").document("profile")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserPreferencesDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: UserPreferencesDoc()
                    } else {
                        UserPreferencesDoc()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertLibraryEntry(
        userId: String,
        entry: LibraryEntry,
        isExisting: Boolean
    ): Result<Unit> {
        val docId = sanitizeDocId(entry.mediaId.ifBlank { entry.id })
        val path = "users/$userId/libraryItems/$docId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("libraryItems").document(docId)
            if (isExisting) {
                docRef.update(entry.toUpdateMap()).await()
            } else {
                val snapshot = docRef.get().await()
                if (snapshot.exists()) {
                    docRef.update(entry.toUpdateMap()).await()
                } else {
                    docRef.set(entry.copy(mediaId = docId).toCreateMap()).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isExisting) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLibraryEntry(userId: String, itemId: String): Result<Unit> {
        val docId = sanitizeDocId(itemId)
        val path = "users/$userId/libraryItems/$docId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid)
                .collection("libraryItems").document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createOrUpdateCustomList(
        userId: String,
        list: CustomMediaList
    ): Result<String> {
        val isNew = list.id.isBlank()
        val docId = if (isNew) {
            "list_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        } else {
            sanitizeDocId(list.id)
        }
        val path = "users/$userId/customLists/$docId"
        return try {
            val uid = requireUserId(userId)
            require(list.name.trim().isNotEmpty()) { "El nombre de la lista no puede estar vacío." }
            val docRef = db.collection("users").document(uid)
                .collection("customLists").document(docId)
            if (isNew) {
                docRef.set(list.toCreateMap()).await()
            } else {
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(list.toUpdateMap()).await()
                } else {
                    docRef.set(list.toCreateMap()).await()
                }
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomList(userId: String, listId: String): Result<Unit> {
        val docId = sanitizeDocId(listId)
        val path = "users/$userId/customLists/$docId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid)
                .collection("customLists").document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(userId: String, prefs: UserPreferencesDoc): Result<Unit> {
        val path = "users/$userId/preferences/profile"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("preferences").document("profile")
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(prefs.toUpdateMap()).await()
            } else {
                docRef.set(prefs.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreFromBackup(userId: String, snapshot: BackupSnapshot): Result<Int> {
        val path = "users/$userId/backup_restore"
        return try {
            val uid = requireUserId(userId)
            var restoredCount = 0

            val prefs = UserPreferencesDoc(
                subscribedPlatforms = snapshot.preferences.subscribedPlatforms,
                regionCode = snapshot.preferences.regionCode,
                themeMode = snapshot.preferences.themeMode,
                releaseNotificationsEnabled = snapshot.preferences.releaseNotificationsEnabled
            )
            savePreferences(uid, prefs).getOrThrow()

            for (listDto in snapshot.customLists) {
                val listDocId = sanitizeDocId(listDto.id.ifBlank { "list_${listDto.name.hashCode()}" })
                val list = CustomMediaList(
                    id = listDocId,
                    name = listDto.name,
                    description = listDto.description,
                    accentHex = listDto.accentHex,
                    iconKey = listDto.iconKey,
                    mediaFilter = listDto.mediaFilter
                )
                createOrUpdateCustomList(uid, list).getOrThrow()
                restoredCount++
            }

            for (itemDto in snapshot.libraryItems) {
                val entry = LibraryEntry.fromBackupDto(itemDto)
                upsertLibraryEntry(uid, entry, isExisting = false).getOrThrow()
                restoredCount++
            }

            Result.success(restoredCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
