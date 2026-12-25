package com.example

import android.app.Application
import com.example.data.alarm.PrayerAlertPlaybackService
import com.example.data.alarm.PrayerAlertScheduler
import com.example.data.audio.QuranAudioDownloadManager
import com.example.data.audio.QuranAudioPlaybackService
import com.example.data.audio.QuranAudioPlayer
import com.example.data.local.ProMuslimDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.NetworkModule
import com.example.data.repository.ProMuslimRepository
import com.example.data.sensor.CompassSensorController
import com.example.data.sensor.LocationProviderHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class AppContainer(val application: Application) {
    private val database = ProMuslimDatabase.getInstance(application)
    val preferencesRepository = UserPreferencesRepository(application)
    val repository = ProMuslimRepository(
        dao = database.dao(),
        quranApi = NetworkModule.quranApi,
        geocodingApi = NetworkModule.geocodingApi,
        appContext = application.applicationContext
    )
    val compassController = CompassSensorController(application)
    val locationHelper = LocationProviderHelper(application)
    val quranAudioPlayer = QuranAudioPlayer(application)
    val quranAudioDownloadManager = QuranAudioDownloadManager(application)
    val alertScheduler = PrayerAlertScheduler(application)
}

class ProMuslimApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        PrayerAlertPlaybackService.ensureChannel(this)
        QuranAudioPlaybackService.ensureChannel(this)
        appScope.launch {
            container.repository.ensureSeeded()
            container.quranAudioDownloadManager.refreshLocalInventory()
            container.alertScheduler.scheduleAllFromStoredPreferences()
        }
        appScope.launch {
            container.preferencesRepository.settingsFlow
                .map { it.quranCrossfadeMs }
                .distinctUntilChanged()
                .collect { crossfadeMs ->
                    container.quranAudioPlayer.setCrossfadeDurationMs(crossfadeMs)
                }
        }
    }
}
