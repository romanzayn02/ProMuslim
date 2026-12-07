package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.AppContainer
import com.example.R
import com.example.data.cloud.CloudDailyIbadahLog
import com.example.data.cloud.CloudQuranBookmark
import com.example.data.cloud.CloudUserAppSettings
import com.example.data.cloud.CloudUserProfile
import com.example.data.cloud.ProMuslimCloudRepository
import com.example.data.local.SettingsCloudSerializer
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.ProMuslimRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

sealed interface CloudSyncStatus {
    data object Syncing : CloudSyncStatus
    data class Synced(
        val syncedLogsCount: Int = 0,
        val syncedBookmarksCount: Int = 0,
        val syncedSettings: Boolean = true,
        val lastSyncedEpochMs: Long = System.currentTimeMillis()
    ) : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}

data class CloudAccountUiState(
    val isSignedIn: Boolean = true,
    val isSigningIn: Boolean = false,
    val authError: String? = null,
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val status: CloudSyncStatus = CloudSyncStatus.Syncing,
    val isManualSyncRunning: Boolean = false
)

private data class RemoteCloudBundle(
    val profile: CloudUserProfile?,
    val appSettings: CloudUserAppSettings?,
    val logs: List<CloudDailyIbadahLog>,
    val bookmarks: List<CloudQuranBookmark>
)

@OptIn(ExperimentalCoroutinesApi::class)
class CloudSyncViewModel(
    private val cloudRepository: ProMuslimCloudRepository,
    private val localRepository: ProMuslimRepository,
    private val prefs: UserPreferencesRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String,
    private val userPhotoUrl: String?
) : ViewModel() {

    private val _isManualSyncRunning = MutableStateFlow(false)
    private val _manualError = MutableStateFlow<String?>(null)
    private val _retryTrigger = MutableStateFlow(0)
    private val isApplyingRemote = AtomicBoolean(false)
    private val suppressAutoPushUntilMs = AtomicLong(0L)
    private val hasReceivedInitialRemote = AtomicBoolean(false)
    private val latestRemoteSettingsUpdatedAtMs = AtomicLong(0L)
    private val pushMutex = Mutex()
    private val hasPendingLocalLogChange = AtomicBoolean(false)
    private var lastAppliedRemoteLogsMap: Map<String, CloudDailyIbadahLog> = emptyMap()
    private var lastKnownLocalBookmarkKeys: Set<Pair<Int, Int>>? = null
    private var lastKnownRemoteBookmarkKeys: Set<Pair<Int, Int>>? = null
    private var lastSyncedLogDates: Set<String> = emptySet()
    private var lastPushedSettingsJson: String? = null
    private var autoObserveJob: Job? = null
    private var pushJob: Job? = null

    private val remoteStateFlow: StateFlow<CloudSyncStatus> = _retryTrigger
        .flatMapLatest {
            combine(
                cloudRepository.observeUserProfile(currentUserId),
                cloudRepository.observeAppSettings(currentUserId),
                cloudRepository.observeDailyLogs(currentUserId),
                cloudRepository.observeBookmarks(currentUserId)
            ) { profile, appSettings, logs, bookmarks ->
                RemoteCloudBundle(profile, appSettings, logs, bookmarks)
            }
                .map<RemoteCloudBundle, CloudSyncStatus> { bundle ->
                    val firstReceive = hasReceivedInitialRemote.compareAndSet(false, true)
                    val isFirstConnectForAccountOnDevice = firstReceive &&
                        prefs.getLastCloudSyncedUid() != currentUserId
                    applyRemoteStateToLocal(
                        bundle = bundle,
                        isInitialSync = firstReceive,
                        forceApplyRemoteSettings = isFirstConnectForAccountOnDevice
                    )
                    if (firstReceive) {
                        prefs.setLastCloudSyncedUid(currentUserId)
                        // After merging any newer cloud settings/data on first connect, push local state
                        pushLocalSnapshotToCloud(showSpinner = false)
                    }
                    CloudSyncStatus.Synced(
                        syncedLogsCount = bundle.logs.size,
                        syncedBookmarksCount = bundle.bookmarks.size,
                        syncedSettings = bundle.appSettings != null || lastPushedSettingsJson != null,
                        lastSyncedEpochMs = System.currentTimeMillis()
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing cloud sync streams", rootError)
                    emit(CloudSyncStatus.Error(friendlyErrorMessage(rootError)))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudSyncStatus.Syncing
        )

    val uiState: StateFlow<CloudAccountUiState> = combine(
        remoteStateFlow,
        _isManualSyncRunning,
        _manualError
    ) { streamStatus, manualRunning, manualErr ->
        val effectiveStatus = if (!manualErr.isNullOrBlank()) {
            CloudSyncStatus.Error(manualErr)
        } else {
            streamStatus
        }
        CloudAccountUiState(
            isSignedIn = true,
            userId = currentUserId,
            displayName = userDisplayName.ifBlank { "Pro Muslim User" },
            email = userEmail,
            photoUrl = userPhotoUrl,
            status = effectiveStatus,
            isManualSyncRunning = manualRunning
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CloudAccountUiState(
            isSignedIn = true,
            userId = currentUserId,
            displayName = userDisplayName.ifBlank { "Pro Muslim User" },
            email = userEmail,
            photoUrl = userPhotoUrl
        )
    )

    init {
        observeAndAutoPushLocalChanges()
    }

    fun syncNow() {
        _manualError.value = null
        if (remoteStateFlow.value is CloudSyncStatus.Error) {
            _retryTrigger.value += 1
        }
        pushLocalSnapshotToCloud(showSpinner = true, forcePushSettings = true)
    }

    @OptIn(FlowPreview::class)
    private fun observeAndAutoPushLocalChanges() {
        val job = viewModelScope.launch {
            launch {
                combine(
                    localRepository.observeAllCompletedPrayersByDate(),
                    localRepository.observeAllCompletedAmalsByDate(),
                    localRepository.observeAllExcuseDays()
                ) { prayers, amals, excuses ->
                    Triple(prayers, amals, excuses)
                }
                    .distinctUntilChanged()
                    .drop(1)
                    .collect {
                        if (!isApplyingRemote.get() && System.currentTimeMillis() >= suppressAutoPushUntilMs.get()) {
                            hasPendingLocalLogChange.set(true)
                        }
                    }
            }
            combine(
                localRepository.observeAllCompletedPrayersByDate(),
                localRepository.observeAllCompletedAmalsByDate(),
                localRepository.observeAllExcuseDays(),
                localRepository.observeBookmarkedAyahs(),
                prefs.settingsFlow
                    .map { it.copy(permissionsConfirmed = false) }
                    .distinctUntilChanged()
            ) { prayers, amals, excuses, bookmarks, settingsSnapshot ->
                listOf(
                    prayers.hashCode(),
                    amals.hashCode(),
                    excuses.hashCode(),
                    bookmarks.hashCode(),
                    settingsSnapshot.hashCode()
                )
            }
                .distinctUntilChanged()
                .drop(1)
                .filter { !isApplyingRemote.get() && System.currentTimeMillis() >= suppressAutoPushUntilMs.get() }
                .debounce(1500L)
                .collect {
                    if (!isApplyingRemote.get() && System.currentTimeMillis() >= suppressAutoPushUntilMs.get()) {
                        pushLocalSnapshotToCloud(showSpinner = false)
                    }
                }
        }
        autoObserveJob?.cancel()
        autoObserveJob = job
    }

    fun prepareForSignOut() {
        autoObserveJob?.cancel()
        autoObserveJob = null
        pushJob?.cancel()
        pushJob = null
    }

    private fun pushLocalSnapshotToCloud(
        showSpinner: Boolean = true,
        forcePushSettings: Boolean = false
    ) {
        val job = viewModelScope.launch {
            pushMutex.withLock {
                if (showSpinner) _isManualSyncRunning.value = true
                _manualError.value = null
                var firstError: Throwable? = null
                try {
                    val settings = prefs.settingsFlow.first()
                    cloudRepository.upsertUserProfile(
                        displayName = userDisplayName,
                        photoUrl = userPhotoUrl,
                        tasbihLifetimeTotal = settings.tasbihLifetimeTotal.toLong(),
                        appLanguageCode = settings.appLanguage.code
                    ).onFailure { err ->
                        Log.w(TAG, "Cloud sync failed at step=profile", err)
                        if (firstError == null) firstError = err
                    }

                    // Push full serialized app settings when newer than cloud or forced by manual sync
                    val serializedSettings = SettingsCloudSerializer.serialize(settings)
                    val remoteUpdatedAt = latestRemoteSettingsUpdatedAtMs.get()
                    val localUpdatedAt = if (settings.settingsUpdatedAtMs > 0L) {
                        settings.settingsUpdatedAtMs
                    } else if (remoteUpdatedAt == 0L || forcePushSettings) {
                        prefs.stampLocalSettingsUpdatedNow()
                    } else {
                        0L
                    }
                    val shouldPushSettings = forcePushSettings ||
                        (localUpdatedAt > remoteUpdatedAt) ||
                        (remoteUpdatedAt == 0L && serializedSettings != lastPushedSettingsJson) ||
                        (localUpdatedAt >= remoteUpdatedAt && serializedSettings != lastPushedSettingsJson)

                    if (shouldPushSettings && localUpdatedAt > 0L) {
                        cloudRepository.upsertAppSettings(
                            settingsJson = serializedSettings,
                            clientUpdatedAtMs = localUpdatedAt,
                            schemaVersion = SettingsCloudSerializer.SCHEMA_VERSION
                        ).onSuccess {
                            lastPushedSettingsJson = serializedSettings
                            latestRemoteSettingsUpdatedAtMs.set(maxOf(remoteUpdatedAt, localUpdatedAt))
                        }.onFailure { err ->
                            Log.w(TAG, "Cloud sync failed at step=settings (len=${serializedSettings.length})", err)
                            if (firstError == null) firstError = err
                        }
                    }

                    // Push local prayer, amal, and excuse records to user's dailyLogs subcollection (up to 365 days)
                    val prayersByDate = localRepository.observeAllCompletedPrayersByDate().first()
                    val amalsByDate = localRepository.observeAllCompletedAmalsByDate().first()
                    val excusesByDate = localRepository.observeAllExcuseDays().first().associateBy { it.dateIso }
                    val allDates = (prayersByDate.keys + amalsByDate.keys + excusesByDate.keys + lastSyncedLogDates)
                        .filter { DATE_ISO_REGEX.matches(it) }
                        .sorted()
                        .takeLast(365)
                    lastSyncedLogDates = allDates.toSet()
                    var logPushError = false
                    for (dateIso in allDates) {
                        val excuse = excusesByDate[dateIso]
                        cloudRepository.syncDailyLog(
                            dateIso = dateIso,
                            completedPrayers = prayersByDate[dateIso].orEmpty(),
                            completedAmals = amalsByDate[dateIso].orEmpty(),
                            excused = excuse?.isExcused == true,
                            ramadanDay = excuse?.isRamadanDay == true
                        ).onFailure { err ->
                            logPushError = true
                            Log.w(TAG, "Cloud sync failed at step=dailyLog($dateIso)", err)
                            if (firstError == null) firstError = err
                        }
                    }
                    if (!logPushError) {
                        hasPendingLocalLogChange.set(false)
                    }

                    // Push local Qur'an bookmarks & delete any bookmarks explicitly removed locally
                    val localBookmarks = localRepository.observeBookmarkedAyahs().first()
                        .filter { it.surahNumber in 1..114 && it.ayahNumberInSurah in 1..286 }
                    val currentKeys = localBookmarks.map { it.surahNumber to it.ayahNumberInSurah }.toSet()
                    val previousKeys = lastKnownLocalBookmarkKeys
                    if (previousKeys != null) {
                        val removedKeys = previousKeys - currentKeys
                        for ((surahNum, ayahNum) in removedKeys) {
                            cloudRepository.removeBookmark(surahNum, ayahNum).onFailure { err ->
                                Log.w(TAG, "Cloud sync failed at step=removeBookmark(${surahNum}_$ayahNum)", err)
                                if (firstError == null) firstError = err
                            }
                        }
                    }
                    for (ayah in localBookmarks) {
                        cloudRepository.upsertBookmark(
                            surahNumber = ayah.surahNumber,
                            ayahNumber = ayah.ayahNumberInSurah,
                            surahEnglishName = ayah.surahEnglishName,
                            surahArabicName = ayah.surahArabicName
                        ).onFailure { err ->
                            Log.w(TAG, "Cloud sync failed at step=bookmark(${ayah.surahNumber}_${ayah.ayahNumberInSurah})", err)
                            if (firstError == null) firstError = err
                        }
                    }
                    lastKnownLocalBookmarkKeys = currentKeys

                    if (firstError != null) {
                        _manualError.value = friendlyErrorMessage(firstError!!)
                    } else {
                        _manualError.value = null
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Cloud sync push failed", e)
                    _manualError.value = friendlyErrorMessage(e)
                } finally {
                    if (showSpinner) _isManualSyncRunning.value = false
                }
            }
        }
        pushJob = job
    }

    private suspend fun applyRemoteStateToLocal(
        bundle: RemoteCloudBundle,
        isInitialSync: Boolean,
        forceApplyRemoteSettings: Boolean = false
    ) {
        isApplyingRemote.set(true)
        try {
            val remoteSettings = bundle.appSettings
            if (remoteSettings != null && remoteSettings.settingsJson.isNotBlank()) {
                latestRemoteSettingsUpdatedAtMs.set(
                    maxOf(latestRemoteSettingsUpdatedAtMs.get(), remoteSettings.clientUpdatedAtMs)
                )
                val applied = prefs.applyCloudSettingsJson(
                    settingsJson = remoteSettings.settingsJson,
                    cloudUpdatedAtMs = remoteSettings.clientUpdatedAtMs,
                    forceApply = forceApplyRemoteSettings
                )
                if (applied) {
                    lastPushedSettingsJson = remoteSettings.settingsJson
                }
            }

            val profile = bundle.profile
            if (profile != null && profile.tasbihLifetimeTotal > 0L) {
                prefs.mergeTasbihLifetimeTotal(profile.tasbihLifetimeTotal.toInt())
            }

            val skipDailyLogsDueToLocalPending = !isInitialSync && hasPendingLocalLogChange.get()
            val remoteLogDates = mutableSetOf<String>()
            val newRemoteLogsMap = mutableMapOf<String, CloudDailyIbadahLog>()
            for (log in bundle.logs) {
                if (log.dateIso.length == 10) {
                    remoteLogDates.add(log.dateIso)
                    newRemoteLogsMap[log.dateIso] = log
                    val unchangedFromLastRemote = lastAppliedRemoteLogsMap[log.dateIso] == log
                    if (!skipDailyLogsDueToLocalPending && (isInitialSync || !unchangedFromLastRemote)) {
                        localRepository.mergeRemoteDailyLog(
                            dateIso = log.dateIso,
                            completedPrayerIds = log.completedPrayers.toSet(),
                            completedAmalIds = log.completedAmals.toSet(),
                            isExcused = log.excused,
                            isRamadanDay = log.ramadanDay,
                            isInitialUnion = isInitialSync
                        )
                    }
                }
            }
            if (!skipDailyLogsDueToLocalPending) {
                lastAppliedRemoteLogsMap = newRemoteLogsMap
            }
            if (remoteLogDates.isNotEmpty()) {
                lastSyncedLogDates = lastSyncedLogDates + remoteLogDates
            }

            val remoteKeys = mutableSetOf<Pair<Int, Int>>()
            val uncachedSurahsToFetch = mutableSetOf<Int>()
            for (bm in bundle.bookmarks) {
                val surah = bm.surahNumber.toInt()
                val ayah = bm.ayahNumber.toInt()
                if (surah in 1..114 && ayah in 1..286) {
                    val updatedLocally = localRepository.applyRemoteBookmark(surah, ayah)
                    if (!updatedLocally) {
                        uncachedSurahsToFetch.add(surah)
                    }
                    remoteKeys.add(surah to ayah)
                }
            }
            for (surahToFetch in uncachedSurahsToFetch) {
                localRepository.fetchAndCacheSurahIfNeeded(surahToFetch, forceRefresh = false)
            }
            val previousRemoteKeys = lastKnownRemoteBookmarkKeys
            if (!isInitialSync && previousRemoteKeys != null) {
                val remotelyRemoved = previousRemoteKeys - remoteKeys
                for ((surah, ayah) in remotelyRemoved) {
                    localRepository.removeRemoteBookmark(surah, ayah)
                }
            }
            lastKnownRemoteBookmarkKeys = remoteKeys
            val currentLocal = localRepository.observeBookmarkedAyahs().first()
                .map { it.surahNumber to it.ayahNumberInSurah }
                .toSet()
            lastKnownLocalBookmarkKeys = currentLocal
        } finally {
            suppressAutoPushUntilMs.set(System.currentTimeMillis() + 600L)
            isApplyingRemote.set(false)
        }
    }

    private fun friendlyErrorMessage(error: Throwable): String {
        val ffe = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (ffe?.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Offline — changes saved locally and will sync when online."
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Cloud sync permission check failed. Please sign out and sign in again."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Session expired. Please sign in with Google again."
            else -> error.localizedMessage ?: "Cloud sync temporarily unavailable."
        }
    }

    companion object {
        private const val TAG = "CloudSyncVM"
        private val DATE_ISO_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

        fun factory(
            container: AppContainer,
            currentUserId: String,
            displayName: String,
            email: String,
            photoUrl: String?
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = container.application
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val cloudRepo = ProMuslimCloudRepository(db)
                return CloudSyncViewModel(
                    cloudRepository = cloudRepo,
                    localRepository = container.repository,
                    prefs = container.preferencesRepository,
                    currentUserId = currentUserId,
                    userDisplayName = displayName,
                    userEmail = email,
                    userPhotoUrl = photoUrl
                ) as T
            }
        }
    }
}
