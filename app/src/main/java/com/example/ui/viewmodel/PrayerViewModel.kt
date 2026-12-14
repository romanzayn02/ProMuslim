package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.alarm.PrayerAlertPlaybackService
import com.example.data.alarm.PrayerAlertScheduler
import com.example.data.alarm.PrayerSoundSynthesizer
import com.example.data.alarm.PrayerTonePreviewPlayer
import com.example.data.local.AdhkarAndNamesCatalog
import com.example.data.local.BangladeshDistrictsCatalog
import com.example.data.local.DailyReflectionQuote
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettingsSnapshot
import com.example.data.repository.BaseTimingsRecord
import com.example.data.repository.ProMuslimRepository
import com.example.data.sensor.LocationProviderHelper
import com.example.domain.calculator.SolarPrayerCalculator
import com.example.domain.model.AmalDefinition
import com.example.domain.model.AmalStreakCalculator
import com.example.domain.model.AmalStreakSummary
import com.example.domain.model.AppLanguage
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.domain.model.DailyAmalItem
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.HighLatitudeRule
import com.example.domain.model.HomeFeedSection
import com.example.domain.model.HomeLayoutPreset
import com.example.domain.model.HomeUiCustomization
import com.example.domain.model.NotificationSuspendPreset
import com.example.domain.model.PrayerAlertSoundOption
import com.example.domain.model.PrayerAlertTarget
import com.example.domain.model.PrayerAlertsSettings
import com.example.domain.model.PrayerName
import com.example.domain.model.RamadanDayScheduleItem
import com.example.domain.model.AppColorPalette
import com.example.domain.model.DesignStyle
import com.example.domain.model.WidgetBackgroundStyle
import com.example.domain.model.ThemePreference
import com.example.ui.theme.PrayerAtmosphere
import com.example.widget.PrayerWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface ScheduleLoadState {
    data object Loading : ScheduleLoadState
    data class Ready(val schedule: DailyPrayerSchedule) : ScheduleLoadState
}

data class PrayerAlertUiCallbacks(
    val onToggleSuspendNotifications: () -> Unit = {},
    val onSuspendNotificationsWithPreset: (NotificationSuspendPreset) -> Unit = {},
    val onResumeNotifications: () -> Unit = {},
    val onSetAllFiveFardAlerts: (Boolean) -> Unit = {},
    val onSetAllFourMakruhAlerts: (Boolean) -> Unit = {},
    val onSetAutoEnableSahriInRamadan: (Boolean) -> Unit = {},
    val onSetTargetEnabled: (PrayerAlertTarget, Boolean) -> Unit = { _, _ -> },
    val onSetTargetOffset: (PrayerAlertTarget, Int) -> Unit = { _, _ -> },
    val onSelectSoundOption: (PrayerAlertSoundOption) -> Unit = {},
    val onImportCustomAudioUri: (Uri) -> Unit = {},
    val onSetWakeScreenWhenOff: (Boolean) -> Unit = {},
    val onSetRespectSilentMode: (Boolean) -> Unit = {},
    val onSetVibrateOnAlert: (Boolean) -> Unit = {},
    val onSetUseAlarmAudioStream: (Boolean) -> Unit = {},
    val onPreviewSound: () -> Unit = {},
    val onStopPreview: () -> Unit = {},
    val onTriggerTestAlert: () -> Unit = {},
    val onPreviewFullScreenAlert: () -> Unit = {},
    val onScheduleTenSecondLockTest: () -> Unit = {},
    val onRefreshSchedule: () -> Unit = {}
)

data class AmalTrackerUiCallbacks(
    val onTogglePrayerForDate: (String, PrayerName, Boolean) -> Unit = { _, _, _ -> },
    val onToggleAmalForDate: (String, String, Boolean) -> Unit = { _, _, _ -> },
    val onToggleExcuseDayForDate: (String, Boolean) -> Unit = { _, _ -> },
    val onSetPeriodModeActive: (Boolean) -> Unit = {},
    val onUpdateStreakMinimumGoal: (Int, Int) -> Unit = { _, _ -> },
    val onUpsertAmal: (AmalDefinition) -> Unit = {},
    val onDeleteAmal: (String) -> Unit = {},
    val onResetAmals: () -> Unit = {}
)

data class HomeCustomizerUiCallbacks(
    val onUpdateHomeUi: ((HomeUiCustomization) -> HomeUiCustomization) -> Unit = {},
    val onApplyPreset: (HomeLayoutPreset) -> Unit = {},
    val onMoveSection: (HomeFeedSection, Int) -> Unit = { _, _ -> },
    val onReorderSections: (List<HomeFeedSection>) -> Unit = {},
    val onResetDefaults: () -> Unit = {},
    val onSetShowNaflOnHome: (Boolean) -> Unit = {},
    val onSetShowTrackerOnHome: (Boolean) -> Unit = {},
    val onSetShowForbiddenOnHome: (Boolean) -> Unit = {},
    val onSetDesignStyle: (DesignStyle) -> Unit = {}
)

data class PrayerDashboardUiState(
    val settings: UserSettingsSnapshot = UserSettingsSnapshot(),
    val scheduleState: ScheduleLoadState = ScheduleLoadState.Loading,
    val countdownFormatted: String = "--:--:--",
    val ramadanCountdownFormatted: String = "--:--:--",
    val todayDateIso: String = "",
    val selectedDateIso: String? = null,
    val isSelectedDateExcused: Boolean = false,
    val ramadanHijriYear: Int = 1447,
    val ramadanSchedule: List<RamadanDayScheduleItem> = emptyList(),
    val completedCount: Int = 0,
    val amalSummary: AmalStreakSummary = AmalStreakSummary(),
    val reflection: DailyReflectionQuote = AdhkarAndNamesCatalog.dailyReflections.first(),
    val isDetectingGps: Boolean = false,
    val locationMessage: String? = null,
    val shouldPromptEnableLocation: Boolean = false,
    val isDeviceLocationOff: Boolean = false,
    val citySearchQuery: String = "",
    val citySearchResults: List<CityLocation> = BangladeshDistrictsCatalog.allBundledLocations,
    val isSearchingCities: Boolean = false,
    val nextScheduledAlertSummary: String? = null,
    val alertStatusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PrayerViewModel(
    private val appContext: Context,
    private val repository: ProMuslimRepository,
    private val prefs: UserPreferencesRepository,
    private val locationHelper: LocationProviderHelper,
    private val alertScheduler: PrayerAlertScheduler
) : ViewModel() {

    private val _baseRecord = MutableStateFlow<BaseTimingsRecord?>(null)
    private val _selectedDateIso = MutableStateFlow<String?>(null)
    private val _ramadanPack = MutableStateFlow<Pair<Int, List<RamadanDayScheduleItem>>>(1447 to emptyList())
    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _scheduleRefreshMillis = MutableStateFlow(System.currentTimeMillis())
    private val _isDetectingGps = MutableStateFlow(false)
    private val _locationMessage = MutableStateFlow<String?>(null)
    private val _shouldPromptEnableLocation = MutableStateFlow(false)
    private val _isDeviceLocationOff = MutableStateFlow(
        !com.example.data.permissions.AppPermissionsHelper.isDeviceLocationEnabled(appContext)
    )
    private val _citySearchQuery = MutableStateFlow("")
    private val _citySearchResults = MutableStateFlow(BangladeshDistrictsCatalog.allBundledLocations)
    private val _isSearchingCities = MutableStateFlow(false)
    private val _nextAlertSummary = MutableStateFlow<String?>(null)
    private val _alertStatusMessage = MutableStateFlow<String?>(null)
    private val _alarmBoundaryTick = MutableStateFlow(0)
    @Volatile
    private var nextAlertTriggerMillis: Long? = null
    @Volatile
    private var activeCountdownTargetMillis: Long = Long.MAX_VALUE

    /**
     * Settings-only StateFlow (NEVER ticks on the 1-second clock) so MainActivity, ProMuslimTheme,
     * and ProMuslimAppShell stay completely idle during countdown ticks for locked 120fps paging.
     */
    val settingsState: StateFlow<UserSettingsSnapshot> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferencesRepository.cachedSnapshot ?: UserSettingsSnapshot()
    )

    val permissionsConfirmedState: StateFlow<Boolean?> = prefs.settingsFlow
        .map<UserSettingsSnapshot, Boolean?> { it.permissionsConfirmed }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferencesRepository.cachedSnapshot?.permissionsConfirmed
        )

    val onboardingCompletedState: StateFlow<Boolean?> = prefs.settingsFlow
        .map<UserSettingsSnapshot, Boolean?> { it.onboardingCompleted }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferencesRepository.cachedSnapshot?.onboardingCompleted
        )

    /**
     * 1-second clock exposed exclusively to tiny leaf countdown text composables on Home.
     */
    val nowMillisFlow: StateFlow<Long> = _nowMillis.asStateFlow()

    private var searchJob: Job? = null

    val alertCallbacks = PrayerAlertUiCallbacks(
        onToggleSuspendNotifications = ::toggleSuspendNotifications,
        onSuspendNotificationsWithPreset = ::suspendNotificationsWithPreset,
        onResumeNotifications = ::resumeNotifications,
        onSetAllFiveFardAlerts = ::setAllFiveFardAlerts,
        onSetAllFourMakruhAlerts = ::setAllFourMakruhAlerts,
        onSetAutoEnableSahriInRamadan = ::setAutoEnableSahriInRamadan,
        onSetTargetEnabled = ::setTargetAlertEnabled,
        onSetTargetOffset = ::setTargetAlertOffset,
        onSelectSoundOption = ::selectAlertSoundOption,
        onImportCustomAudioUri = ::importCustomAlertAudioUri,
        onSetWakeScreenWhenOff = ::setWakeScreenWhenOff,
        onSetRespectSilentMode = ::setRespectSilentMode,
        onSetVibrateOnAlert = ::setVibrateOnAlert,
        onSetUseAlarmAudioStream = ::setUseAlarmAudioStream,
        onPreviewSound = ::previewCurrentAlertSound,
        onStopPreview = ::stopAlertPreview,
        onTriggerTestAlert = ::triggerTestWaqtAlert,
        onPreviewFullScreenAlert = ::previewFullScreenWaqtAlert,
        onScheduleTenSecondLockTest = ::scheduleTenSecondLockScreenTest,
        onRefreshSchedule = ::refreshAlertScheduleNow
    )

    val amalTrackerCallbacks = AmalTrackerUiCallbacks(
        onTogglePrayerForDate = ::togglePrayerCompletedForDate,
        onToggleAmalForDate = ::toggleAmalCompletedForDateById,
        onToggleExcuseDayForDate = ::setExcuseDayForDate,
        onSetPeriodModeActive = ::setPeriodModeActive,
        onUpdateStreakMinimumGoal = ::setStreakMinimumGoal,
        onUpsertAmal = ::upsertAmalDefinition,
        onDeleteAmal = ::deleteAmalDefinition,
        onResetAmals = ::resetAmalsCatalog
    )

    val homeCustomizerCallbacks = HomeCustomizerUiCallbacks(
        onUpdateHomeUi = ::updateHomeUiCustomization,
        onApplyPreset = ::applyHomeLayoutPreset,
        onMoveSection = ::moveHomeFeedSection,
        onReorderSections = ::reorderHomeFeedSections,
        onResetDefaults = ::resetHomeUiCustomization,
        onSetShowNaflOnHome = ::setShowNaflOnHome,
        onSetShowTrackerOnHome = ::setShowTrackerOnHome,
        onSetShowForbiddenOnHome = ::setShowForbiddenOnHome,
        onSetDesignStyle = ::setDesignStyle
    )

    private val cityTodayIsoFlow = combine(
        _nowMillis,
        prefs.settingsFlow.map { it.location }.distinctUntilChanged()
    ) { now, loc ->
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = loc.resolveTimeZone()
        }.format(Date(now))
    }.distinctUntilChanged()

    private val activeDateIsoFlow = combine(
        cityTodayIsoFlow,
        _selectedDateIso
    ) { todayIso, selectedIso ->
        selectedIso ?: todayIso
    }.distinctUntilChanged()

    // Single source of truth for all Salat, Amal, and Excuse records across Home & Amal Tracker
    private val allPrayersByDateFlow: StateFlow<Map<String, Set<String>>> =
        repository.observeAllCompletedPrayersByDate().stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyMap()
        )

    private val allAmalsByDateFlow: StateFlow<Map<String, Set<String>>> =
        repository.observeAllCompletedAmalsByDate().stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyMap()
        )

    private val allExcuseDaysFlow: StateFlow<Map<String, Pair<Boolean, Boolean>>> =
        repository.observeAllExcuseDays()
            .map { list -> list.associate { it.dateIso to (it.isExcused to it.isRamadanDay) } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyMap()
            )

    private val trackerBundleFlow: StateFlow<TrackerSyncBundle> = combine(
        cityTodayIsoFlow,
        activeDateIsoFlow,
        prefs.settingsFlow.map {
            TrackerSettingsKey(
                timeZone = it.location.resolveTimeZone(),
                minFard = it.minFardForStreak,
                minAmals = it.minAmalsForStreak,
                amalsCatalog = it.amalsCatalog
            )
        }.distinctUntilChanged(),
        allPrayersByDateFlow,
        combine(allAmalsByDateFlow, allExcuseDaysFlow) { amals, excuses -> amals to excuses }
    ) { todayIso, activeIso, trackerSettings, prayersByDate, (amalsByDate, excuseMap) ->
        val excuseByDate = excuseMap.mapValues { it.value.first }
        val ramadanDates = excuseMap.filterValues { it.first && it.second }.keys
        val summary = AmalStreakCalculator.computeSummary(
            todayIso = todayIso,
            timeZone = trackerSettings.timeZone,
            prayersByDate = prayersByDate,
            amalsByDate = amalsByDate,
            excuseDaysByDate = excuseByDate,
            ramadanExcusedDates = ramadanDates,
            minFardForStreak = trackerSettings.minFard,
            minAmalsForStreak = trackerSettings.minAmals,
            amalsCatalog = trackerSettings.amalsCatalog
        )
        TrackerSyncBundle(
            todayIso = todayIso,
            activeDateIso = activeIso,
            prayersByDate = prayersByDate,
            isActiveDateExcused = excuseByDate[activeIso] == true,
            amalSummary = summary
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TrackerSyncBundle()
    )

    val uiState: StateFlow<PrayerDashboardUiState> = combine(
        prefs.settingsFlow,
        _baseRecord,
        _scheduleRefreshMillis,
        trackerBundleFlow,
        combine(
            _isDetectingGps,
            _locationMessage,
            combine(_shouldPromptEnableLocation, _isDeviceLocationOff) { prompt, locOff -> prompt to locOff },
            _citySearchQuery,
            combine(
                _citySearchResults,
                _isSearchingCities,
                _selectedDateIso,
                _ramadanPack,
                combine(_nextAlertSummary, _alertStatusMessage) { nextSum, statusMsg -> nextSum to statusMsg }
            ) { res, searching, selIso, ramPack, (nextSum, statusMsg) ->
                res to CalendarExtraState(
                    isSearching = searching,
                    selectedDateIso = selIso,
                    ramadanYear = ramPack.first,
                    ramadanItems = ramPack.second,
                    nextAlertSummary = nextSum,
                    alertStatusMessage = statusMsg
                )
            }
        ) { gps, msg, (promptLoc, locOff), q, (res, calExtra) ->
            SearchAndGpsOverlay(gps, msg, promptLoc, locOff, q, res, calExtra)
        }
    ) { settings, record, now, tracker, overlay ->
        val cityTz = settings.location.resolveTimeZone()
        val dayOfYear = Calendar.getInstance(cityTz).apply {
            timeInMillis = now
        }.get(Calendar.DAY_OF_YEAR)
        val reflection = AdhkarAndNamesCatalog.dailyReflections[
            dayOfYear % AdhkarAndNamesCatalog.dailyReflections.size
        ]

        if (record == null) {
            PrayerDashboardUiState(
                settings = settings,
                scheduleState = ScheduleLoadState.Loading,
                todayDateIso = tracker.todayIso,
                selectedDateIso = overlay.extra.selectedDateIso,
                isSelectedDateExcused = tracker.isActiveDateExcused,
                ramadanHijriYear = overlay.extra.ramadanYear,
                ramadanSchedule = overlay.extra.ramadanItems,
                amalSummary = tracker.amalSummary,
                reflection = reflection,
                isDetectingGps = overlay.isDetectingGps,
                locationMessage = overlay.locationMessage,
                shouldPromptEnableLocation = overlay.shouldPromptEnableLocation,
                isDeviceLocationOff = overlay.isDeviceLocationOff,
                citySearchQuery = overlay.query,
                citySearchResults = overlay.results,
                isSearchingCities = overlay.extra.isSearching,
                nextScheduledAlertSummary = overlay.extra.nextAlertSummary,
                alertStatusMessage = overlay.extra.alertStatusMessage
            )
        } else {
            val completedForRecordDate = tracker.prayersByDate[record.dateIso].orEmpty()
            val liveSchedule = repository.computeLiveScheduleFromRecord(
                record = record,
                settings = settings,
                completedIds = completedForRecordDate,
                nowMillis = now
            )
            activeCountdownTargetMillis = if (liveSchedule.isViewingToday) {
                liveSchedule.countdownTargetMillis
            } else {
                Long.MAX_VALUE
            }
            val countdownStr = formatHmsCountdown(liveSchedule.countdownTargetMillis, now)
            val ramadanCountdownStr = liveSchedule.ramadanTargetEpochMillis?.let { target ->
                formatHmsCountdown(target, now)
            } ?: "--:--:--"
            val completedCount = liveSchedule.obligatoryWaqts.count { it.isCompleted }

            PrayerDashboardUiState(
                settings = settings,
                scheduleState = ScheduleLoadState.Ready(liveSchedule),
                countdownFormatted = countdownStr,
                ramadanCountdownFormatted = ramadanCountdownStr,
                todayDateIso = tracker.todayIso,
                selectedDateIso = overlay.extra.selectedDateIso,
                isSelectedDateExcused = tracker.isActiveDateExcused,
                ramadanHijriYear = overlay.extra.ramadanYear,
                ramadanSchedule = overlay.extra.ramadanItems,
                completedCount = completedCount,
                amalSummary = tracker.amalSummary,
                reflection = reflection,
                isDetectingGps = overlay.isDetectingGps,
                locationMessage = overlay.locationMessage,
                shouldPromptEnableLocation = overlay.shouldPromptEnableLocation,
                isDeviceLocationOff = overlay.isDeviceLocationOff,
                citySearchQuery = overlay.query,
                citySearchResults = overlay.results,
                isSearchingCities = overlay.extra.isSearching,
                nextScheduledAlertSummary = overlay.extra.nextAlertSummary,
                alertStatusMessage = overlay.extra.alertStatusMessage
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PrayerDashboardUiState()
    )

    val activeAtmosphereState: StateFlow<PrayerAtmosphere> = uiState
        .map { state ->
            val schedule = (state.scheduleState as? ScheduleLoadState.Ready)?.schedule
            val activePrayer = when {
                schedule == null -> PrayerName.ISHA
                schedule.activeRunningWaqt != null -> schedule.activeRunningWaqt.prayer
                schedule.activeForbiddenSlot?.id == "SUNRISE_FORBIDDEN" -> PrayerName.SUNRISE
                schedule.activeForbiddenSlot?.id == "ZAWAL" -> PrayerName.DHUHR
                schedule.heroStatusTitleEn.contains("Duha", ignoreCase = true) -> PrayerName.SUNRISE
                else -> PrayerName.ISHA
            }
            PrayerAtmosphere.fromActivePrayer(activePrayer)
        }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PrayerAtmosphere.ISHA_NIGHT
        )

    init {
        viewModelScope.launch {
            var lastScheduleRefresh = System.currentTimeMillis()
            var suspensionClearJob: Job? = null
            while (isActive) {
                val now = System.currentTimeMillis()
                _nowMillis.value = now
                // Recompute full schedule only every 15s OR immediately when crossing a waqt boundary!
                if (now - lastScheduleRefresh >= 15_000L || now >= activeCountdownTargetMillis) {
                    lastScheduleRefresh = now
                    _scheduleRefreshMillis.value = now
                }
                val nextTrigger = nextAlertTriggerMillis
                if (nextTrigger != null && now >= nextTrigger + 2_000L) {
                    nextAlertTriggerMillis = null
                    _alarmBoundaryTick.value += 1
                }
                val currentAlerts = settingsState.value.prayerAlerts
                if (currentAlerts.notificationsSuspended &&
                    currentAlerts.suspendedUntilEpochMs > 0L &&
                    now >= currentAlerts.suspendedUntilEpochMs &&
                    suspensionClearJob?.isActive != true
                ) {
                    suspensionClearJob = viewModelScope.launch {
                        if (prefs.clearExpiredSuspensionIfNeeded(now)) {
                            PrayerWidgetProvider.refreshAllWidgets(appContext)
                        }
                    }
                }
                delay(1000L)
            }
        }

        // Load primary daily timings record whenever location, method, or selected date changes
        viewModelScope.launch {
            combine(
                prefs.settingsFlow.map { s ->
                    CoreFetchKey(
                        lat = s.location.latitude,
                        lon = s.location.longitude,
                        alt = s.location.altitudeMeters,
                        tzId = s.location.timeZoneId,
                        method = s.calculationMethod,
                        madhab = s.asrMadhab,
                        highLat = s.highLatitudeRule,
                        customFajr = s.customFajrAngle,
                        customIsha = s.customIshaAngle,
                        hijriOffset = s.hijriDayOffset
                    ) to s
                }.distinctUntilChanged { old, new -> old.first == new.first },
                cityTodayIsoFlow,
                _selectedDateIso
            ) { (_, snapshot), _, selectedIso -> snapshot to selectedIso }
                .collect { (snapshot, selectedIso) ->
                    val loaded = repository.loadBaseTimingsRecord(
                        settings = snapshot,
                        selectedDateIso = selectedIso,
                        nowMillis = System.currentTimeMillis()
                    )
                    _baseRecord.value = loaded
                }
        }

        // Precompute full 30-day Ramadan timetable for current/upcoming Ramadan at exact coordinates
        viewModelScope.launch {
            combine(
                prefs.settingsFlow.map { s ->
                    RamadanComputeKey(
                        lat = s.location.latitude,
                        lon = s.location.longitude,
                        alt = s.location.altitudeMeters,
                        tzId = s.location.timeZoneId,
                        method = s.calculationMethod,
                        madhab = s.asrMadhab,
                        highLat = s.highLatitudeRule,
                        customFajr = s.customFajrAngle,
                        customIsha = s.customIshaAngle,
                        offsets = s.waqtOffsets,
                        sahriWarn = s.sahriWarningMinutes,
                        hijriOffset = s.hijriDayOffset,
                        use24h = s.use24HourFormat
                    ) to s
                }.distinctUntilChanged { a, b -> a.first == b.first },
                cityTodayIsoFlow
            ) { (_, s), todayIso -> s to todayIso }
                .collect { (s, todayIso) ->
                    val pack = withContext(Dispatchers.Default) {
                        val refCal = Calendar.getInstance(s.location.resolveTimeZone())
                        SolarPrayerCalculator.generateUpcomingOrCurrentRamadanSchedule(
                            referenceCal = refCal,
                            todayIso = todayIso,
                            location = s.location,
                            method = s.calculationMethod,
                            madhab = s.asrMadhab,
                            highLatRule = s.highLatitudeRule,
                            customFajrAngle = s.customFajrAngle,
                            customIshaAngle = s.customIshaAngle,
                            offsets = s.waqtOffsets,
                            sahriWarningMinutes = s.sahriWarningMinutes,
                            hijriDayOffset = s.hijriDayOffset,
                            use24HourFormat = s.use24HourFormat
                        )
                    }
                    _ramadanPack.value = pack
                }
        }

        // Automatically sync exact Prayer Notification Alerts ONLY when relevant settings change
        // or the local calendar day rolls over. Never overwrite AlarmManager on a 2-second UI tick,
        // because Doze/HyperOS may delay inexact/exact alarms by a few seconds and overwriting the
        // PendingIntent mid-flight would cancel today's alarm before it fires!
        viewModelScope.launch {
            combine(
                prefs.settingsFlow
                    .map { s ->
                        AlarmSyncKey(
                            lat = s.location.latitude,
                            lon = s.location.longitude,
                            alt = s.location.altitudeMeters,
                            tzId = s.location.timeZoneId,
                            method = s.calculationMethod,
                            madhab = s.asrMadhab,
                            highLat = s.highLatitudeRule,
                            customFajr = s.customFajrAngle,
                            customIsha = s.customIshaAngle,
                            offsets = s.waqtOffsets,
                            sahriWarn = s.sahriWarningMinutes,
                            hijriOffset = s.hijriDayOffset,
                            forbiddenBuffer = s.forbiddenBufferMinutes,
                            onlyProper = s.onlyProperSalahTimes,
                            use24h = s.use24HourFormat,
                            useBnDigits = s.useBanglaDigits,
                            lang = s.appLanguage,
                            alerts = s.prayerAlerts
                        ) to s
                    }
                    .distinctUntilChanged { a, b -> a.first == b.first },
                cityTodayIsoFlow
            ) { (_, s), _ -> s }
                .collect { s ->
                    syncAndPublishNextAlertSummary(s)
                }
        }

        // Refresh ONLY the displayed "Next Alert" label once an alert boundary passes (without touching AlarmManager)
        viewModelScope.launch {
            _alarmBoundaryTick.collect { tick ->
                if (tick > 0) {
                    refreshNextAlertSummaryDisplayOnly(settingsState.value)
                }
            }
        }

        // Auto-mark each new calendar day as Excused while Women's Period / Excuse mode is active
        viewModelScope.launch {
            combine(
                prefs.settingsFlow.map { it.isPeriodModeActive to it.hijriDayOffset }.distinctUntilChanged(),
                cityTodayIsoFlow
            ) { (isPeriodActive, hijriOffset), todayIso ->
                Triple(isPeriodActive, hijriOffset, todayIso)
            }.collect { (isPeriodActive, hijriOffset, todayIso) ->
                if (isPeriodActive && todayIso.isNotBlank()) {
                    val isRamadan = isDateIsoInRamadan(todayIso, hijriOffset)
                    repository.setExcuseDay(todayIso, true, isRamadan)
                }
            }
        }
    }

    private suspend fun syncAndPublishNextAlertSummary(s: UserSettingsSnapshot) {
        val scheduledList = alertScheduler.scheduleAllFromSettings(s)
        publishNextAlertSummary(s, scheduledList.firstOrNull())
        PrayerWidgetProvider.refreshAllWidgets(appContext, preloadedSettings = s)
    }

    private suspend fun refreshNextAlertSummaryDisplayOnly(s: UserSettingsSnapshot) {
        val upcoming = withContext(Dispatchers.Default) {
            PrayerAlertScheduler.computeNextAlertInstances(
                settings = s,
                nowMillis = System.currentTimeMillis()
            )
        }
        publishNextAlertSummary(s, upcoming.firstOrNull())
    }

    private fun publishNextAlertSummary(
        s: UserSettingsSnapshot,
        firstUpcoming: com.example.data.alarm.ScheduledWaqtAlertInstance?
    ) {
        val now = System.currentTimeMillis()
        val alerts = s.prayerAlerts
        if (alerts.isEffectivelySuspended(now)) {
            nextAlertTriggerMillis = null
            _nextAlertSummary.value = if (alerts.isTimedSuspendActive(now)) {
                val resumeText = PrayerAlertScheduler.formatResumeClockTime(
                    epochMs = alerts.suspendedUntilEpochMs,
                    settings = s,
                    nowMillis = now
                )
                if (s.appLanguage == AppLanguage.BANGLA) {
                    "এলার্ট স্থগিত • চালু হবে $resumeText"
                } else {
                    "Alerts suspended • Resumes $resumeText"
                }
            } else {
                if (s.appLanguage == AppLanguage.BANGLA) {
                    "সব এলার্ট স্থগিত আছে (ম্যানুয়াল)"
                } else {
                    "All alerts suspended until resumed"
                }
            }
            return
        }
        nextAlertTriggerMillis = firstUpcoming?.triggerAtMillis
        _nextAlertSummary.value = if (firstUpcoming != null) {
            val pattern = if (s.use24HourFormat) "HH:mm" else "h:mm a"
            val timeText = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = s.location.resolveTimeZone()
            }.format(Date(firstUpcoming.triggerAtMillis))
            if (s.appLanguage == AppLanguage.BANGLA) {
                "পরবর্তী এলার্ট: ${firstUpcoming.target.titleBn} • $timeText"
            } else {
                "Next Alert: ${firstUpcoming.target.titleEn} • $timeText"
            }
        } else {
            null
        }
    }

    fun refreshAlertScheduleNow() {
        viewModelScope.launch {
            syncAndPublishNextAlertSummary(settingsState.value)
        }
    }

    private fun formatHmsCountdown(targetMillis: Long, nowMillis: Long): String {
        val diffSeconds = ((targetMillis - nowMillis).coerceAtLeast(0L)) / 1000L
        val h = diffSeconds / 3600L
        val m = (diffSeconds % 3600L) / 60L
        val s = diffSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun selectCalendarDate(dateIso: String?) {
        val today = uiState.value.todayDateIso
        _selectedDateIso.value = if (dateIso.isNullOrBlank() || dateIso == today) null else dateIso
    }

    fun resetToToday() {
        _selectedDateIso.value = null
    }

    fun togglePrayerCompleted(prayer: PrayerName, currentlyCompleted: Boolean) {
        val cityTz = settingsState.value.location.resolveTimeZone()
        val fallbackTodayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = cityTz
        }.format(Date(_nowMillis.value))
        val canonicalDateIso = _selectedDateIso.value?.takeIf { it.isNotBlank() }
            ?: trackerBundleFlow.value.activeDateIso.takeIf { it.isNotBlank() }
            ?: _baseRecord.value?.dateIso
            ?: fallbackTodayIso
        viewModelScope.launch {
            repository.togglePrayerCompletion(canonicalDateIso, prayer, currentlyCompleted)
        }
    }

    fun togglePrayerCompletedForDate(dateIso: String, prayer: PrayerName, currentlyCompleted: Boolean) {
        if (dateIso.isBlank()) return
        viewModelScope.launch {
            repository.togglePrayerCompletion(dateIso, prayer, currentlyCompleted)
        }
    }

    fun toggleAmalCompletedForDate(dateIso: String, item: DailyAmalItem, currentlyCompleted: Boolean) {
        toggleAmalCompletedForDateById(dateIso, item.id, currentlyCompleted)
    }

    fun toggleAmalCompletedForDateById(dateIso: String, amalId: String, currentlyCompleted: Boolean) {
        if (dateIso.isBlank() || amalId.isBlank()) return
        viewModelScope.launch {
            repository.toggleAmalCompletion(dateIso, amalId, currentlyCompleted)
        }
    }

    fun upsertAmalDefinition(item: AmalDefinition) {
        viewModelScope.launch {
            prefs.upsertAmalDefinition(item)
        }
    }

    fun deleteAmalDefinition(amalId: String) {
        viewModelScope.launch {
            prefs.deleteAmalDefinition(amalId)
        }
    }

    fun resetAmalsCatalog() {
        viewModelScope.launch {
            prefs.resetAmalsCatalog()
        }
    }

    fun setStreakMinimumGoal(minFard: Int, minAmals: Int) {
        viewModelScope.launch {
            prefs.setStreakMinimumGoal(minFard, minAmals)
        }
    }

    fun setEnableTabSlideTransition(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setEnableTabSlideTransition(enabled)
        }
    }

    fun setExcuseDayForDate(dateIso: String, isExcused: Boolean) {
        viewModelScope.launch {
            val hijriOffset = settingsState.value.hijriDayOffset
            val isRamadan = isDateIsoInRamadan(dateIso, hijriOffset)
            repository.setExcuseDay(dateIso, isExcused, isRamadan)
            // If user explicitly unmarks today while active mode is ON, turn off ongoing mode so it stays unmarked
            if (!isExcused && dateIso == uiState.value.todayDateIso && settingsState.value.isPeriodModeActive) {
                prefs.setPeriodModeActive(false)
            }
        }
    }

    fun setPeriodModeActive(active: Boolean) {
        viewModelScope.launch {
            prefs.setPeriodModeActive(active)
            val cityTz = settingsState.value.location.resolveTimeZone()
            val todayIso = uiState.value.todayDateIso.ifBlank {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = cityTz }.format(Date())
            }
            if (active) {
                val isRamadan = isDateIsoInRamadan(todayIso, settingsState.value.hijriDayOffset)
                repository.setExcuseDay(todayIso, true, isRamadan)
            }
        }
    }

    private fun isDateIsoInRamadan(dateIso: String, hijriOffset: Int): Boolean {
        val tz = settingsState.value.location.resolveTimeZone()
        val cal = Calendar.getInstance(tz).apply {
            val parsed = runCatching {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }.parse(dateIso)
            }.getOrNull()
            if (parsed != null) time = parsed
        }
        return SolarPrayerCalculator.calculateHijriComponents(cal, hijriOffset).isRamadan
    }

    fun toggleLanguage() {
        val current = settingsState.value.appLanguage
        val next = if (current == AppLanguage.BANGLA) AppLanguage.ENGLISH else AppLanguage.BANGLA
        setLanguage(next)
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(language) }
    }

    fun setUseBanglaDigits(enabled: Boolean) {
        viewModelScope.launch { prefs.setUseBanglaDigits(enabled) }
    }

    fun selectLocation(city: CityLocation) {
        viewModelScope.launch {
            prefs.updateLocation(city)
            _locationMessage.value = null
        }
    }

    fun selectCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch { prefs.updateCalculationMethod(method) }
    }

    fun selectAsrMadhab(madhab: AsrMadhab) {
        viewModelScope.launch { prefs.updateAsrMadhab(madhab) }
    }

    fun selectHighLatitudeRule(rule: HighLatitudeRule) {
        viewModelScope.launch { prefs.updateHighLatitudeRule(rule) }
    }

    fun updateCustomAngles(fajrAngle: Double, ishaAngle: Double) {
        viewModelScope.launch { prefs.updateCustomAngles(fajrAngle, ishaAngle) }
    }

    fun updateHijriOffset(days: Int) {
        viewModelScope.launch { prefs.updateHijriOffset(days) }
    }

    fun updateSahriWarningMinutes(minutes: Int) {
        viewModelScope.launch { prefs.updateSahriWarningMinutes(minutes) }
    }

    fun updateForbiddenBufferMinutes(minutes: Int) {
        viewModelScope.launch { prefs.updateForbiddenBufferMinutes(minutes) }
    }

    fun updatePrayerMinuteOffset(prayer: PrayerName, minutes: Int) {
        viewModelScope.launch { prefs.updatePrayerMinuteOffset(prayer, minutes) }
    }

    fun resetAllMinuteOffsets() {
        viewModelScope.launch { prefs.resetAllMinuteOffsets() }
    }

    fun applyBangladeshPreset() {
        viewModelScope.launch { prefs.applyBangladeshStandardPreset() }
    }

    fun setUse24HourFormat(use24h: Boolean) {
        viewModelScope.launch { prefs.setUse24HourFormat(use24h) }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch { prefs.setThemePreference(pref) }
    }

    fun setDesignStyle(style: DesignStyle) {
        viewModelScope.launch { prefs.setDesignStyle(style) }
    }

    fun setWidgetBackgroundStyle(style: WidgetBackgroundStyle) {
        viewModelScope.launch {
            prefs.setWidgetBackgroundStyle(style)
            PrayerWidgetProvider.refreshAllWidgets(
                appContext,
                preloadedSettings = settingsState.value.copy(widgetBackgroundStyle = style)
            )
        }
    }

    fun setColorPalette(palette: AppColorPalette) {
        viewModelScope.launch { prefs.setColorPalette(palette) }
    }

    fun setLiquidGlassFrost(frost: Float) {
        viewModelScope.launch { prefs.setLiquidGlassFrost(frost) }
    }

    fun setLiquidGlassOptics(optics: Float) {
        viewModelScope.launch { prefs.setLiquidGlassOptics(optics) }
    }

    fun setLiquidGlassSpecularEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setLiquidGlassSpecularEnabled(enabled) }
    }

    fun setQuranCrossfadeMs(crossfadeMs: Int) {
        viewModelScope.launch { prefs.setQuranCrossfadeMs(crossfadeMs) }
    }

    fun cycleVisualMode(currentlyDark: Boolean) {
        val currentStyle = settingsState.value.designStyle
        viewModelScope.launch { prefs.cycleVisualMode(currentStyle, currentlyDark) }
    }

    fun toggleDarkTheme(currentlyDark: Boolean) {
        viewModelScope.launch { prefs.toggleDarkTheme(currentlyDark) }
    }

    fun setOnlyProperSalahTimes(enabled: Boolean) {
        viewModelScope.launch { prefs.setOnlyProperSalahTimes(enabled) }
    }

    fun setShowForbiddenOnHome(show: Boolean) {
        viewModelScope.launch { prefs.setShowForbiddenOnHome(show) }
    }

    fun setShowNaflOnHome(show: Boolean) {
        viewModelScope.launch { prefs.setShowNaflOnHome(show) }
    }

    fun setShowTrackerOnHome(show: Boolean) {
        viewModelScope.launch { prefs.setShowTrackerOnHome(show) }
    }

    fun setArabicFontSize(sizeSp: Float) {
        viewModelScope.launch { prefs.setArabicFontSize(sizeSp) }
    }

    fun updateHomeUiCustomization(transform: (HomeUiCustomization) -> HomeUiCustomization) {
        viewModelScope.launch {
            prefs.updateHomeUiCustomization(transform)
        }
    }

    fun applyHomeLayoutPreset(preset: HomeLayoutPreset) {
        viewModelScope.launch {
            prefs.applyHomeLayoutPreset(preset)
        }
    }

    fun moveHomeFeedSection(section: HomeFeedSection, direction: Int) {
        viewModelScope.launch {
            prefs.moveHomeFeedSection(section, direction)
        }
    }

    fun reorderHomeFeedSections(order: List<HomeFeedSection>) {
        viewModelScope.launch {
            prefs.setHomeFeedSectionOrder(order)
        }
    }

    fun resetHomeUiCustomization() {
        viewModelScope.launch {
            prefs.applyHomeLayoutPreset(HomeLayoutPreset.STANDARD)
        }
    }

    fun confirmAppPermissions() {
        viewModelScope.launch {
            prefs.setPermissionsConfirmed(true)
            refreshAlertScheduleNow()
            if (!settingsState.value.location.isGpsDetected) {
                detectGpsLocationInternal(isAutoStartup = true)
            }
        }
    }

    fun completeFirstTimeSetup() {
        viewModelScope.launch {
            stopAlertPreview()
            prefs.setOnboardingCompleted(true)
            refreshAlertScheduleNow()
            PrayerWidgetProvider.refreshAllWidgets(
                context = appContext,
                preloadedSettings = settingsState.value.copy(onboardingCompleted = true)
            )
        }
    }

    fun reopenFirstTimeSetup() {
        viewModelScope.launch {
            prefs.setOnboardingCompleted(false)
        }
    }

    fun dismissEnableLocationPrompt() {
        _shouldPromptEnableLocation.value = false
    }

    fun refreshDeviceLocationStatus(autoRetryGpsIfReEnabled: Boolean = false) {
        val locationEnabled = com.example.data.permissions.AppPermissionsHelper.isDeviceLocationEnabled(appContext)
        val wasOffOrPrompted = _isDeviceLocationOff.value || _shouldPromptEnableLocation.value
        _isDeviceLocationOff.value = !locationEnabled
        if (locationEnabled && wasOffOrPrompted && autoRetryGpsIfReEnabled) {
            _shouldPromptEnableLocation.value = false
            if (com.example.data.permissions.AppPermissionsHelper.hasLocationPermission(appContext)) {
                detectGpsLocationInternal(isAutoStartup = true)
            }
        }
    }

    fun detectGpsLocation() {
        detectGpsLocationInternal(isAutoStartup = false)
    }

    private fun detectGpsLocationInternal(isAutoStartup: Boolean) {
        viewModelScope.launch {
            _isDetectingGps.value = true
            _locationMessage.value = null
            val lang = settingsState.value.appLanguage
            val locationServicesEnabled =
                com.example.data.permissions.AppPermissionsHelper.isDeviceLocationEnabled(appContext)
            _isDeviceLocationOff.value = !locationServicesEnabled

            if (!locationServicesEnabled) {
                _shouldPromptEnableLocation.value = true
                _locationMessage.value = if (lang == AppLanguage.BANGLA) {
                    "ফোনের লোকেশন (GPS) বন্ধ আছে। সঠিক লাইভ নামাজের সময়ের জন্য লোকেশন চালু করুন।"
                } else {
                    "Device Location (GPS) is turned off. Turn on Location for accurate live prayer times."
                }
                _isDetectingGps.value = false
                return@launch
            }

            locationHelper.detectCoarseCityLocation()
                .onSuccess { detected ->
                    prefs.updateLocation(detected, stampAsUserEdit = !isAutoStartup)
                    _shouldPromptEnableLocation.value = false
                    _isDeviceLocationOff.value = false
                    val accNote = if (detected.accuracyMeters > 0f) {
                        " (±${detected.accuracyMeters.toInt()}m)"
                    } else {
                        ""
                    }
                    _locationMessage.value = if (lang == AppLanguage.BANGLA) {
                        "নির্ভুল জিপিএস লোকেশন সেট হয়েছে: ${detected.displayLabel(lang)}$accNote"
                    } else {
                        "Precise GPS set: ${detected.displayLabel(lang)}$accNote"
                    }
                }
                .onFailure {
                    _shouldPromptEnableLocation.value = true
                    _locationMessage.value = if (lang == AppLanguage.BANGLA) {
                        "লাইভ লোকেশন পাওয়া যায়নি। ফোনের লোকেশন (GPS) চালু আছে কিনা যাচাই করুন অথবা নিচ থেকে জেলা বাছাই করুন।"
                    } else {
                        "Live GPS signal unavailable. Please ensure Device Location is turned on or select your city manually."
                    }
                }
            _isDetectingGps.value = false
        }
    }

    fun onLocationPermissionDenied() {
        val lang = settingsState.value.appLanguage
        _locationMessage.value = if (lang == AppLanguage.BANGLA) {
            "লোকেশন অনুমতি দেওয়া হয়নি। নিচের তালিকা থেকে আপনার জেলা বা এলাকা খুঁজুন।"
        } else {
            "Location permission denied. Search your sub-district or city manually."
        }
    }

    fun onCitySearchQueryChange(query: String) {
        _citySearchQuery.value = query
        searchJob?.cancel()
        if (query.trim().isEmpty()) {
            _citySearchResults.value = BangladeshDistrictsCatalog.allBundledLocations
            _isSearchingCities.value = false
            return
        }
        searchJob = viewModelScope.launch {
            _isSearchingCities.value = true
            delay(200L)
            _citySearchResults.value = repository.searchCitiesOnline(query)
            _isSearchingCities.value = false
        }
    }

    fun setAllFiveFardAlerts(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setAllFiveFardAlertsEnabled(enabled)
            _alertStatusMessage.value = null
        }
    }

    fun setAllFourMakruhAlerts(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setAllFourMakruhAlertsEnabled(enabled)
            _alertStatusMessage.value = null
        }
    }

    fun setAutoEnableSahriInRamadan(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setAutoEnableSahriInRamadan(enabled)
            _alertStatusMessage.value = null
        }
    }

    fun setTargetAlertEnabled(target: PrayerAlertTarget, enabled: Boolean) {
        viewModelScope.launch {
            prefs.setTargetAlertEnabled(target, enabled)
            _alertStatusMessage.value = null
        }
    }

    fun setTargetAlertOffset(target: PrayerAlertTarget, offsetMinutes: Int) {
        viewModelScope.launch {
            prefs.setTargetAlertOffset(target, offsetMinutes)
        }
    }

    fun selectAlertSoundOption(option: PrayerAlertSoundOption) {
        viewModelScope.launch {
            PrayerTonePreviewPlayer.stop()
            prefs.updateAlertSoundOption(option)
        }
    }

    fun importCustomAlertAudioUri(uri: Uri) {
        viewModelScope.launch {
            val lang = settingsState.value.appLanguage
            PrayerSoundSynthesizer.importCustomAlertAudio(appContext, uri)
                .onSuccess { (path, displayName) ->
                    prefs.updateCustomAlertAudio(path, displayName)
                    _alertStatusMessage.value = if (lang == AppLanguage.BANGLA) {
                        "কাস্টম অডিও যুক্ত হয়েছে: $displayName"
                    } else {
                        "Custom alert sound imported: $displayName"
                    }
                }
                .onFailure {
                    _alertStatusMessage.value = if (lang == AppLanguage.BANGLA) {
                        "অডিও ফাইলটি পড়া যায়নি। অনুগ্রহ করে একটি বৈধ MP3/WAV/OGG ফাইল নির্বাচন করুন।"
                    } else {
                        "Could not read selected audio file. Please pick a valid MP3/WAV/OGG file."
                    }
                }
        }
    }

    fun setWakeScreenWhenOff(enabled: Boolean) {
        viewModelScope.launch { prefs.setWakeScreenWhenOff(enabled) }
    }

    fun setRespectSilentMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setRespectSilentMode(enabled) }
    }

    fun setVibrateOnAlert(enabled: Boolean) {
        viewModelScope.launch { prefs.setVibrateOnAlert(enabled) }
    }

    fun setUseAlarmAudioStream(enabled: Boolean) {
        viewModelScope.launch { prefs.setUseAlarmAudioStream(enabled) }
    }

    fun toggleSuspendNotifications() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val current = settingsState.value
            val currentlySuspended = current.prayerAlerts.isEffectivelySuspended(now)
            if (currentlySuspended) {
                resumeNotifications()
            } else {
                PrayerAlertPlaybackService.stopActiveAlert(appContext, dismissNotification = true)
                prefs.setNotificationsSuspended(suspended = true, untilEpochMs = 0L)
                _alertStatusMessage.value = if (current.appLanguage == AppLanguage.BANGLA) {
                    "সব নামাজের নোটিফিকেশন স্থগিত করা হয়েছে।"
                } else {
                    "All prayer notifications suspended."
                }
            }
        }
    }

    fun suspendNotificationsWithPreset(preset: NotificationSuspendPreset) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val current = settingsState.value
            val targetMs = withContext(Dispatchers.Default) {
                PrayerAlertScheduler.computePresetResumeEpochMillis(preset, current, now)
            }
            PrayerAlertPlaybackService.stopActiveAlert(appContext, dismissNotification = true)
            prefs.setNotificationsSuspended(suspended = true, untilEpochMs = targetMs)
            _alertStatusMessage.value = if (targetMs > 0L) {
                val resumeLabel = PrayerAlertScheduler.formatResumeClockTime(targetMs, current, now)
                if (current.appLanguage == AppLanguage.BANGLA) {
                    "$resumeLabel পর্যন্ত নোটিফিকেশন স্থগিত করা হয়েছে।"
                } else {
                    "Notifications suspended until $resumeLabel."
                }
            } else {
                if (current.appLanguage == AppLanguage.BANGLA) {
                    "আপনি পুনরায় চালু না করা পর্যন্ত সব নোটিফিকেশন স্থগিত।"
                } else {
                    "Notifications suspended until you resume manually."
                }
            }
        }
    }

    fun resumeNotifications() {
        viewModelScope.launch {
            val current = settingsState.value
            prefs.setNotificationsSuspended(suspended = false, untilEpochMs = 0L)
            _alertStatusMessage.value = if (current.appLanguage == AppLanguage.BANGLA) {
                "সব নোটিফিকেশন পুনরায় চালু করা হয়েছে।"
            } else {
                "Prayer notifications resumed."
            }
        }
    }

    private fun resolveSampleTargetAndWindow(): Pair<PrayerAlertTarget, String> {
        val currentState = uiState.value
        val ready = (currentState.scheduleState as? ScheduleLoadState.Ready)?.schedule
        val activeOrNextCard = ready?.activeRunningWaqt
            ?: ready?.obligatoryWaqts?.firstOrNull { it.isNextUpcoming }
            ?: ready?.obligatoryWaqts?.firstOrNull()

        val target = when (activeOrNextCard?.prayer) {
            PrayerName.FAJR -> PrayerAlertTarget.FAJR
            PrayerName.DHUHR -> PrayerAlertTarget.DHUHR
            PrayerName.ASR -> PrayerAlertTarget.ASR
            PrayerName.MAGHRIB -> PrayerAlertTarget.MAGHRIB
            PrayerName.ISHA -> PrayerAlertTarget.ISHA
            else -> PrayerAlertTarget.FAJR
        }
        val window = activeOrNextCard?.let { "${it.startFormatted} – ${it.endFormatted}" }.orEmpty()
        return target to window
    }

    fun previewCurrentAlertSound() {
        val alerts = settingsState.value.prayerAlerts
        val (sampleTarget, _) = resolveSampleTargetAndWindow()
        PrayerAlertPlaybackService.stopActiveAlert(appContext, dismissNotification = true)
        PrayerTonePreviewPlayer.preview(
            context = appContext,
            option = alerts.soundOption,
            customAudioPath = alerts.customAudioPath,
            sampleTarget = sampleTarget,
            sampleOffsetMins = alerts.offsetMinutes(sampleTarget),
            useAlarmAudioStream = alerts.useAlarmAudioStream
        )
    }

    fun stopAlertPreview() {
        // Only stop in-sheet tone/voice previews; never kill an active Test Banner or live waqt alert
        // when the user dismisses PrayerAlarmsBottomSheet.
        PrayerTonePreviewPlayer.stop()
    }

    fun triggerTestWaqtAlert() {
        val (testTarget, window) = resolveSampleTargetAndWindow()
        val configuredOffset = settingsState.value.prayerAlerts.offsetMinutes(testTarget)
        PrayerTonePreviewPlayer.stop()
        PrayerAlertPlaybackService.triggerWaqtAlert(
            context = appContext,
            target = testTarget,
            waqtWindow = window,
            offsetMins = configuredOffset,
            isTestAlert = true,
            forceOpenFullScreenPreview = false
        )
    }

    fun previewFullScreenWaqtAlert() {
        val (testTarget, window) = resolveSampleTargetAndWindow()
        val configuredOffset = settingsState.value.prayerAlerts.offsetMinutes(testTarget)
        PrayerTonePreviewPlayer.stop()
        PrayerAlertPlaybackService.triggerWaqtAlert(
            context = appContext,
            target = testTarget,
            waqtWindow = window,
            offsetMins = configuredOffset,
            isTestAlert = true,
            forceOpenFullScreenPreview = true
        )
    }

    fun scheduleTenSecondLockScreenTest() {
        val settings = settingsState.value
        val (testTarget, window) = resolveSampleTargetAndWindow()
        val configuredOffset = settings.prayerAlerts.offsetMinutes(testTarget)
        PrayerTonePreviewPlayer.stop()
        alertScheduler.scheduleDelayedLockScreenTestAlert(
            delaySeconds = 10,
            target = testTarget,
            waqtWindow = window,
            offsetMins = configuredOffset,
            settings = settings
        )
        _alertStatusMessage.value = if (settings.appLanguage == AppLanguage.BANGLA) {
            "১০ সেকেন্ডের লক-স্ক্রিন এলার্ট সেট হয়েছে — এখনই স্ক্রিন লক করে অপেক্ষা করুন!"
        } else {
            "10-second lock-screen alarm scheduled — lock your phone now and wait 10s!"
        }
    }

    private data class CoreFetchKey(
        val lat: Double,
        val lon: Double,
        val alt: Double,
        val tzId: String,
        val method: CalculationMethod,
        val madhab: AsrMadhab,
        val highLat: HighLatitudeRule,
        val customFajr: Double,
        val customIsha: Double,
        val hijriOffset: Int
    )

    private data class RamadanComputeKey(
        val lat: Double,
        val lon: Double,
        val alt: Double,
        val tzId: String,
        val method: CalculationMethod,
        val madhab: AsrMadhab,
        val highLat: HighLatitudeRule,
        val customFajr: Double,
        val customIsha: Double,
        val offsets: com.example.domain.model.WaqtMinuteOffsets,
        val sahriWarn: Int,
        val hijriOffset: Int,
        val use24h: Boolean
    )

    private data class AlarmSyncKey(
        val lat: Double,
        val lon: Double,
        val alt: Double,
        val tzId: String,
        val method: CalculationMethod,
        val madhab: AsrMadhab,
        val highLat: HighLatitudeRule,
        val customFajr: Double,
        val customIsha: Double,
        val offsets: com.example.domain.model.WaqtMinuteOffsets,
        val sahriWarn: Int,
        val hijriOffset: Int,
        val forbiddenBuffer: Int,
        val onlyProper: Boolean,
        val use24h: Boolean,
        val useBnDigits: Boolean,
        val lang: AppLanguage,
        val alerts: PrayerAlertsSettings
    )

    private data class TrackerSettingsKey(
        val timeZone: java.util.TimeZone,
        val minFard: Int,
        val minAmals: Int,
        val amalsCatalog: List<AmalDefinition>
    )

    private data class TrackerSyncBundle(
        val todayIso: String = "",
        val activeDateIso: String = "",
        val prayersByDate: Map<String, Set<String>> = emptyMap(),
        val isActiveDateExcused: Boolean = false,
        val amalSummary: AmalStreakSummary = AmalStreakSummary()
    )

    private data class CalendarExtraState(
        val isSearching: Boolean,
        val selectedDateIso: String?,
        val ramadanYear: Int,
        val ramadanItems: List<RamadanDayScheduleItem>,
        val nextAlertSummary: String?,
        val alertStatusMessage: String?
    )

    private data class SearchAndGpsOverlay(
        val isDetectingGps: Boolean,
        val locationMessage: String?,
        val shouldPromptEnableLocation: Boolean,
        val isDeviceLocationOff: Boolean,
        val query: String,
        val results: List<CityLocation>,
        val extra: CalendarExtraState
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PrayerViewModel(
                        appContext = container.application.applicationContext,
                        repository = container.repository,
                        prefs = container.preferencesRepository,
                        locationHelper = container.locationHelper,
                        alertScheduler = container.alertScheduler
                    ) as T
                }
            }
    }
}
