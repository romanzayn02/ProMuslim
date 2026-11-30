package com.example.data.cloud

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val tasbihLifetimeTotal: Long = 0L,
    val appLanguage: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudUserAppSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val settingsJson: String = "",
    val clientUpdatedAtMs: Long = 0L,
    val schemaVersion: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudDailyIbadahLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val completedPrayers: List<String> = emptyList(),
    val completedAmals: List<String> = emptyList(),
    val excused: Boolean = false,
    val ramadanDay: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudQuranBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val surahNumber: Long = 1L,
    val ayahNumber: Long = 1L,
    val surahEnglishName: String = "",
    val surahArabicName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class ProMuslimCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    /**
     * Existence-aware upsert with bidirectional fallback:
     * - Checks existence first so new documents call `set(createPayload)` (evaluating `allow create`),
     *   avoiding Firestore returning `PERMISSION_DENIED` when `update()` runs on a non-existent doc
     *   whose `allow update` rules inspect `resource.data`.
     * - Existing documents call `update(updatePayload)` (preserving immutable `createdAt`/`userId`).
     * - Bidirectional fallback handles concurrent create/delete races or stale offline caches.
     */
    private suspend fun updateOrCreate(
        docRef: DocumentReference,
        updatePayload: Map<String, Any>,
        createPayload: Map<String, Any>
    ) {
        val exists = try {
            docRef.get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }

        if (exists) {
            try {
                docRef.update(updatePayload).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND ||
                    e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                ) {
                    docRef.set(createPayload).await()
                } else {
                    throw e
                }
            }
        } else {
            try {
                docRef.set(createPayload).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                    e.code == FirebaseFirestoreException.Code.ALREADY_EXISTS
                ) {
                    docRef.update(updatePayload).await()
                } else {
                    throw e
                }
            }
        }
    }

    fun observeUserProfile(userId: String): Flow<CloudUserProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            CloudUserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAppSettings(userId: String): Flow<CloudUserAppSettings?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/settings/$APP_SETTINGS_DOC_ID"
        emitAll(
            db.collection("users").document(userId)
                .collection("settings").document(APP_SETTINGS_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            CloudUserAppSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDailyLogs(userId: String): Flow<List<CloudDailyIbadahLog>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/dailyLogs"
        emitAll(
            db.collection("users").document(userId).collection("dailyLogs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudDailyIbadahLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBookmarks(userId: String): Flow<List<CloudQuranBookmark>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/bookmarks"
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudQuranBookmark::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        displayName: String,
        photoUrl: String?,
        tasbihLifetimeTotal: Long,
        appLanguageCode: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifBlank { "Pro Muslim User" }.take(80)
            val safePhoto = photoUrl?.trim()?.takeIf { it.isNotEmpty() && it.length <= 500 }
            val safeLang = if (appLanguageCode == "bn") "bn" else "en"
            val safeTasbih = tasbihLifetimeTotal.coerceIn(0L, 100_000_000L)

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val updatePayload = buildMap<String, Any> {
                put("displayName", safeName)
                if (safePhoto != null) put("photoUrl", safePhoto)
                put("tasbihLifetimeTotal", safeTasbih)
                put("appLanguage", safeLang)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val createPayload = buildMap<String, Any> {
                put("userId", uid)
                put("displayName", safeName)
                if (safePhoto != null) put("photoUrl", safePhoto)
                put("tasbihLifetimeTotal", safeTasbih)
                put("appLanguage", safeLang)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            updateOrCreate(docRef, updatePayload, createPayload)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertAppSettings(
        settingsJson: String,
        clientUpdatedAtMs: Long,
        schemaVersion: Int = 1
    ): Result<Unit> {
        var docPath = "users/unauthenticated/settings/$APP_SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            require(settingsJson.length in 2..MAX_SETTINGS_JSON_LENGTH) {
                "Settings payload size out of bounds: ${settingsJson.length}"
            }
            val safeClientMs = clientUpdatedAtMs.coerceAtLeast(0L)
            val safeSchema = schemaVersion.coerceIn(1, 100).toLong()

            val docRef = db.collection("users").document(uid)
                .collection("settings").document(APP_SETTINGS_DOC_ID)
            docPath = docRef.path

            val updatePayload = mapOf<String, Any>(
                "settingsJson" to settingsJson,
                "clientUpdatedAtMs" to safeClientMs,
                "schemaVersion" to safeSchema,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val createPayload = mapOf<String, Any>(
                "userId" to uid,
                "settingsJson" to settingsJson,
                "clientUpdatedAtMs" to safeClientMs,
                "schemaVersion" to safeSchema,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updateOrCreate(docRef, updatePayload, createPayload)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncDailyLog(
        dateIso: String,
        completedPrayers: Set<String>,
        completedAmals: Set<String>,
        excused: Boolean,
        ramadanDay: Boolean
    ): Result<Unit> {
        var docPath = "users/unauthenticated/dailyLogs/$dateIso"
        return try {
            val uid = requireUserId()
            require(DATE_ISO_REGEX.matches(dateIso)) { "Invalid ISO date: $dateIso" }
            val safePrayers = completedPrayers
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.length <= 32 }
                .sorted()
                .take(10)
            val safeAmals = completedAmals
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.length <= 64 }
                .sorted()
                .take(30)

            val docRef = db.collection("users").document(uid).collection("dailyLogs").document(dateIso)
            docPath = docRef.path
            val updatePayload = mapOf<String, Any>(
                "completedPrayers" to safePrayers,
                "completedAmals" to safeAmals,
                "excused" to excused,
                "ramadanDay" to ramadanDay,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val createPayload = mapOf<String, Any>(
                "userId" to uid,
                "dateIso" to dateIso,
                "completedPrayers" to safePrayers,
                "completedAmals" to safeAmals,
                "excused" to excused,
                "ramadanDay" to ramadanDay,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updateOrCreate(docRef, updatePayload, createPayload)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertBookmark(
        surahNumber: Int,
        ayahNumber: Int,
        surahEnglishName: String,
        surahArabicName: String
    ): Result<Unit> {
        val bookmarkId = "${surahNumber}_${ayahNumber}"
        var docPath = "users/unauthenticated/bookmarks/$bookmarkId"
        return try {
            val uid = requireUserId()
            require(surahNumber in 1..114) { "Invalid surahNumber: $surahNumber" }
            require(ayahNumber in 1..286) { "Invalid ayahNumber: $ayahNumber" }
            val safeEn = surahEnglishName.trim().ifBlank { "Surah $surahNumber" }.take(80)
            val safeAr = surahArabicName.trim().ifBlank { "سورة $surahNumber" }.take(80)

            val docRef = db.collection("users").document(uid).collection("bookmarks").document(bookmarkId)
            docPath = docRef.path
            val updatePayload = mapOf<String, Any>(
                "surahEnglishName" to safeEn,
                "surahArabicName" to safeAr,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val createPayload = mapOf<String, Any>(
                "userId" to uid,
                "surahNumber" to surahNumber.toLong(),
                "ayahNumber" to ayahNumber.toLong(),
                "surahEnglishName" to safeEn,
                "surahArabicName" to safeAr,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updateOrCreate(docRef, updatePayload, createPayload)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeBookmark(surahNumber: Int, ayahNumber: Int): Result<Unit> {
        val bookmarkId = "${surahNumber}_${ayahNumber}"
        var docPath = "users/unauthenticated/bookmarks/$bookmarkId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(bookmarkId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val APP_SETTINGS_DOC_ID = "app_settings"
        const val MAX_SETTINGS_JSON_LENGTH = 64_000
        private val DATE_ISO_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    }
}
