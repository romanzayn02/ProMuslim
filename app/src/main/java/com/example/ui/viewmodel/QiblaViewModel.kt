package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.BangladeshDistrictsCatalog
import com.example.data.local.UserPreferencesRepository
import com.example.data.sensor.CompassSensorController
import com.example.domain.calculator.SolarPrayerCalculator
import com.example.domain.model.CityLocation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.math.abs
import kotlin.math.roundToInt

data class QiblaUiState(
    val location: CityLocation = BangladeshDistrictsCatalog.defaultLocation,
    val qiblaBearingDegrees: Float = 277.6f,
    val currentHeadingDegrees: Float = 0f,
    val relativeQiblaPointerDegrees: Float = 0f,
    val shortestTurnDegrees: Int = 0,
    val isAlignedWithQibla: Boolean = false,
    val distanceToKaabaKm: Int = 0,
    val hasHardwareCompass: Boolean = true,
    val manualHeadingDegrees: Float = 0f
)

@OptIn(ExperimentalCoroutinesApi::class)
class QiblaViewModel(
    prefs: UserPreferencesRepository,
    compassController: CompassSensorController
) : ViewModel() {

    private val _manualHeadingDegrees = MutableStateFlow(0f)

    private val locationFlow = prefs.settingsFlow
        .map { it.location }
        .distinctUntilChanged()

    private val compassFlow = locationFlow.flatMapLatest { loc ->
        compassController.observeHeading(loc.latitude, loc.longitude)
    }

    val uiState: StateFlow<QiblaUiState> = combine(
        locationFlow,
        compassFlow,
        _manualHeadingDegrees
    ) { loc, reading, manualHeading ->
        val qiblaBearing = SolarPrayerCalculator.calculateQiblaBearing(loc.latitude, loc.longitude)
            .takeIf { it.isFinite() } ?: 0f
        val distanceKm = SolarPrayerCalculator.calculateDistanceToKaabaKm(loc.latitude, loc.longitude)

        val rawHeading = if (reading.isHardwareSensorAvailable) {
            reading.azimuthDegreesTrueNorth
        } else {
            manualHeading
        }
        val activeHeading = rawHeading.takeIf { it.isFinite() } ?: 0f

        val relativeAngle = ((qiblaBearing - activeHeading) % 360f + 360f) % 360f
        val signedTurn = (((qiblaBearing - activeHeading + 540f) % 360f) + 360f) % 360f - 180f

        val isAligned = signedTurn.isFinite() && abs(signedTurn) <= 5f

        QiblaUiState(
            location = loc,
            qiblaBearingDegrees = qiblaBearing,
            currentHeadingDegrees = activeHeading,
            relativeQiblaPointerDegrees = relativeAngle,
            shortestTurnDegrees = if (signedTurn.isFinite()) signedTurn.roundToInt() else 0,
            isAlignedWithQibla = isAligned,
            distanceToKaabaKm = distanceKm,
            hasHardwareCompass = reading.isHardwareSensorAvailable,
            manualHeadingDegrees = manualHeading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = QiblaUiState()
    )

    fun setManualHeading(degrees: Float) {
        _manualHeadingDegrees.value = ((degrees % 360f) + 360f) % 360f
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return QiblaViewModel(
                        prefs = container.preferencesRepository,
                        compassController = container.compassController
                    ) as T
                }
            }
    }
}
