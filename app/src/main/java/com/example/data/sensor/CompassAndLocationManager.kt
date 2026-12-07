package com.example.data.sensor

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.data.local.BangladeshDistrictsCatalog
import com.example.domain.model.CityLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.abs

data class CompassReading(
    val azimuthDegreesTrueNorth: Float,
    val isHardwareSensorAvailable: Boolean,
    val accuracyLevel: Int
)

class CompassSensorController(context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun observeHeading(latitude: Double, longitude: Double): Flow<CompassReading> = callbackFlow {
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val hasSensor = rotationSensor != null || (accelSensor != null && magnetSensor != null)
        if (!hasSensor) {
            trySend(
                CompassReading(
                    azimuthDegreesTrueNorth = 0f,
                    isHardwareSensorAvailable = false,
                    accuracyLevel = SensorManager.SENSOR_STATUS_NO_CONTACT
                )
            )
            awaitClose { }
            return@callbackFlow
        }

        val declination = GeomagneticField(
            latitude.toFloat(),
            longitude.toFloat(),
            0f,
            System.currentTimeMillis()
        ).declination

        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasMagnetic = false
        var smoothedAzimuth: Float? = null
        var lastEmittedAzimuth: Float? = null

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                var rawAzimuthDeg: Float? = null

                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    if (event.values.size < 3) return
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientationAngles)
                    rawAzimuthDeg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                } else {
                    if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                        if (event.values.size < 3) return
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                        if (event.values.size < 3) return
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasMagnetic = true
                    }
                    if (hasGravity && hasMagnetic &&
                        SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                    ) {
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        rawAzimuthDeg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                    }
                }

                if (rawAzimuthDeg != null && rawAzimuthDeg.isFinite()) {
                    val safeDeclination = declination.takeIf { it.isFinite() } ?: 0f
                    val trueHeading = ((rawAzimuthDeg + safeDeclination) % 360f + 360f) % 360f
                    val previous = smoothedAzimuth?.takeIf { it.isFinite() }
                    val filtered = if (previous == null) {
                        trueHeading
                    } else {
                        var delta = trueHeading - previous
                        if (delta > 180f) delta -= 360f
                        if (delta < -180f) delta += 360f
                        ((previous + 0.18f * delta) % 360f + 360f) % 360f
                    }
                    if (!filtered.isFinite()) return
                    smoothedAzimuth = filtered

                    val emitted = lastEmittedAzimuth
                    var emittedDelta = if (emitted == null) 360f else filtered - emitted
                    if (emittedDelta > 180f) emittedDelta -= 360f
                    if (emittedDelta < -180f) emittedDelta += 360f

                    if (emitted == null || abs(emittedDelta) >= 0.35f) {
                        lastEmittedAzimuth = filtered
                        trySend(
                            CompassReading(
                                azimuthDegreesTrueNorth = filtered,
                                isHardwareSensorAvailable = true,
                                accuracyLevel = event.accuracy
                            )
                        )
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magnetSensor, SensorManager.SENSOR_DELAY_UI)
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}

class LocationProviderHelper(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    private data class ReversePlaceInfo(
        val subAreaEn: String = "",
        val cityEn: String = "",
        val countryEn: String = "",
        val subAreaBn: String = "",
        val cityBn: String = "",
        val countryBn: String = "",
        val timeZoneId: String = ""
    )

    @SuppressLint("MissingPermission")
    suspend fun detectCoarseCityLocation(): Result<CityLocation> = withContext(Dispatchers.IO) {
        runCatching {
            val location = fetchFusedOrSystemLocation()
                ?: error("Unable to determine device location. Please select a city manually.")

            val lat = location.latitude
            val lon = location.longitude
            val altitudeM = if (location.hasAltitude()) location.altitude.coerceAtLeast(0.0) else 0.0
            val accuracyM = if (location.hasAccuracy()) location.accuracy else 0f

            val nearestDistrict = BangladeshDistrictsCatalog.findNearestBundledCity(
                lat = lat,
                lon = lon,
                maxDistanceKm = 55.0
            )

            val geoInfo = resolveFinePlaceDetails(lat, lon)

            val finalCityEn = geoInfo.cityEn.ifBlank {
                nearestDistrict?.cityName ?: String.format(Locale.US, "%.4f°, %.4f°", lat, lon)
            }
            val finalCountryEn = geoInfo.countryEn.ifBlank {
                nearestDistrict?.countryName ?: "Current Location"
            }
            val finalCityBn = geoInfo.cityBn.ifBlank {
                if (nearestDistrict != null &&
                    (finalCityEn.equals(nearestDistrict.cityName, ignoreCase = true) || geoInfo.cityEn.isBlank())
                ) {
                    nearestDistrict.cityNameBn
                } else {
                    ""
                }
            }
            val finalCountryBn = geoInfo.countryBn.ifBlank {
                nearestDistrict?.countryNameBn.orEmpty()
            }
            val finalTz = geoInfo.timeZoneId
                .ifBlank { nearestDistrict?.timeZoneId.orEmpty() }
                .ifBlank {
                    if (lat in 20.5..26.7 && lon in 88.0..92.7) "Asia/Dhaka" else TimeZone.getDefault().id
                }

            CityLocation(
                cityName = finalCityEn,
                countryName = finalCountryEn,
                latitude = lat,
                longitude = lon,
                isGpsDetected = true,
                cityNameBn = finalCityBn,
                countryNameBn = finalCountryBn,
                timeZoneId = finalTz,
                subAreaName = geoInfo.subAreaEn,
                subAreaNameBn = geoInfo.subAreaBn,
                altitudeMeters = altitudeM,
                accuracyMeters = accuracyM
            )
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedOrSystemLocation(): Location? {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val priority = if (hasFine) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val fused = suspendCancellableCoroutine<Location?> { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            fusedClient.getCurrentLocation(priority, cts.token)
                .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }
        if (fused != null) return fused

        val lastFused = suspendCancellableCoroutine<Location?> { cont ->
            fusedClient.lastLocation
                .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }
        if (lastFused != null) return lastFused

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        return runCatching {
            val gpsLoc = if (hasFine) lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) else null
            val netLoc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            when {
                gpsLoc != null && netLoc != null -> if (gpsLoc.accuracy <= netLoc.accuracy) gpsLoc else netLoc
                gpsLoc != null -> gpsLoc
                else -> netLoc
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun resolveFinePlaceDetails(lat: Double, lon: Double): ReversePlaceInfo {
        var subEn = ""
        var cityEn = ""
        var countryEn = ""
        var subBn = ""
        var cityBn = ""
        var countryBn = ""
        var tzId = ""

        // 1. Android Geocoder (English + Bangla)
        runCatching {
            val geocoderEn = Geocoder(context, Locale.ENGLISH)
            val enAddr = geocoderEn.getFromLocation(lat, lon, 1)?.firstOrNull()
            if (enAddr != null) {
                val candSub = CityLocation.sanitizePlacePart(enAddr.subLocality.orEmpty())
                    .ifBlank { CityLocation.sanitizePlacePart(enAddr.featureName.orEmpty()) }
                val localityEn = CityLocation.sanitizePlacePart(enAddr.locality.orEmpty())
                val subAdminEn = CityLocation.sanitizePlacePart(enAddr.subAdminArea.orEmpty())
                val adminEn = CityLocation.sanitizePlacePart(enAddr.adminArea.orEmpty())
                cityEn = localityEn.ifBlank { subAdminEn }.ifBlank { adminEn }
                if (candSub.isNotBlank() && !candSub.equals(cityEn, ignoreCase = true)) {
                    subEn = candSub
                } else if (localityEn.isNotBlank() &&
                    subAdminEn.isNotBlank() &&
                    !localityEn.equals(subAdminEn, ignoreCase = true)
                ) {
                    subEn = localityEn
                    cityEn = subAdminEn
                }
                countryEn = enAddr.countryName.orEmpty().trim()
            }
        }

        runCatching {
            val geocoderBn = Geocoder(context, Locale.forLanguageTag("bn-BD"))
            val bnAddr = geocoderBn.getFromLocation(lat, lon, 1)?.firstOrNull()
            if (bnAddr != null) {
                val candSubBn = CityLocation.sanitizePlacePart(bnAddr.subLocality.orEmpty())
                val localityBn = CityLocation.sanitizePlacePart(bnAddr.locality.orEmpty())
                val subAdminBn = CityLocation.sanitizePlacePart(bnAddr.subAdminArea.orEmpty())
                val adminBn = CityLocation.sanitizePlacePart(bnAddr.adminArea.orEmpty())
                cityBn = localityBn.ifBlank { subAdminBn }.ifBlank { adminBn }
                if (candSubBn.isNotBlank() && candSubBn != cityBn) {
                    subBn = candSubBn
                } else if (localityBn.isNotBlank() &&
                    subAdminBn.isNotBlank() &&
                    localityBn != subAdminBn
                ) {
                    subBn = localityBn
                    cityBn = subAdminBn
                }
                countryBn = bnAddr.countryName.orEmpty().trim()
            }
        }

        // 2. Zero-key BigDataCloud Reverse Geocode Client enrichment if sub-locality/Bangla or timezone is missing
        if (cityEn.isBlank() || subEn.isBlank() || cityBn.isBlank()) {
            runCatching {
                val urlEn = "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=$lat&longitude=$lon&localityLanguage=en"
                httpClient.newCall(Request.Builder().url(urlEn).build()).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        val locality = CityLocation.sanitizePlacePart(json.optString("locality"))
                        val city = CityLocation.sanitizePlacePart(json.optString("city"))
                        val principalSub = CityLocation.sanitizePlacePart(json.optString("principalSubdivision"))
                        val country = json.optString("countryName").trim()
                        if (cityEn.isBlank()) {
                            cityEn = city.ifBlank { principalSub }
                        }
                        if (subEn.isBlank() && locality.isNotBlank() && !locality.equals(cityEn, ignoreCase = true)) {
                            subEn = locality
                        }
                        if (countryEn.isBlank()) countryEn = country
                        val informative = json.optJSONObject("localityInfo")?.optJSONArray("informative")
                        if (informative != null) {
                            for (i in 0 until informative.length()) {
                                val item = informative.optJSONObject(i) ?: continue
                                if (item.optString("description").contains("time zone", ignoreCase = true)) {
                                    val candidateTz = item.optString("name")
                                    if (candidateTz.contains("/")) tzId = candidateTz
                                }
                            }
                        }
                    }
                }

                val urlBn = "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=$lat&longitude=$lon&localityLanguage=bn"
                httpClient.newCall(Request.Builder().url(urlBn).build()).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        val localityBn = CityLocation.sanitizePlacePart(json.optString("locality"))
                        val cBn = CityLocation.sanitizePlacePart(json.optString("city"))
                        val principalBn = CityLocation.sanitizePlacePart(json.optString("principalSubdivision"))
                        val cntBn = json.optString("countryName").trim()
                        if (cityBn.isBlank()) cityBn = cBn.ifBlank { principalBn }
                        if (subBn.isBlank() && localityBn.isNotBlank() && localityBn != cityBn) {
                            subBn = localityBn
                        }
                        if (countryBn.isBlank()) countryBn = cntBn
                    }
                }
            }
        }

        return ReversePlaceInfo(
            subAreaEn = subEn,
            cityEn = cityEn,
            countryEn = countryEn,
            subAreaBn = subBn,
            cityBn = cityBn,
            countryBn = countryBn,
            timeZoneId = tzId
        )
    }
}
