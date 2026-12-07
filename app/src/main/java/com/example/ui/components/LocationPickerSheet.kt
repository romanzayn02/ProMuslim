package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.permissions.AppPermissionsHelper
import com.example.domain.localization.AppStrings
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.ui.theme.AdaptiveLoadingIndicator
import com.example.ui.theme.AdaptiveSheetCloseButton
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.adaptiveSheetContainerColor
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerBottomSheet(
    currentLocation: CityLocation,
    currentMethod: CalculationMethod = CalculationMethod.KARACHI,
    searchQuery: String,
    searchResults: List<CityLocation>,
    isDetectingGps: Boolean,
    isSearchingCities: Boolean,
    locationMessage: String?,
    isDeviceLocationOff: Boolean = false,
    onSearchQueryChange: (String) -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onSelectMethod: ((CalculationMethod) -> Unit)? = null,
    onDetectGps: () -> Unit,
    onPermissionDenied: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onDetectGps()
        } else {
            onPermissionDenied()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = adaptiveSheetContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppStrings.tr(
                        lang,
                        "নির্ভুল অবস্থান ও সময়সূচি কনফিগারেশন",
                        "Precise Location & Solar Coordinates"
                    ),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                AdaptiveSheetCloseButton(onClick = onDismiss)
            }

            // Super-Accurate Location Telemetry Card
            PreciseLocationTelemetryCard(
                location = currentLocation,
                currentMethod = currentMethod,
                onSelectMethod = onSelectMethod
            )

            FilledTonalButton(
                onClick = {
                    if (com.example.data.permissions.AppPermissionsHelper.hasLocationPermission(context)) {
                        onDetectGps()
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                enabled = !isDetectingGps,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("detect_gps_location_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isDetectingGps) {
                    AdaptiveLoadingIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = AppStrings.tr(
                        lang,
                        "হাই-অ্যাকুরেসি জিপিএস দিয়ে বর্তমান অবস্থান নিন",
                        "Detect High-Accuracy GPS Location"
                    ),
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (isDeviceLocationOff) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("location_services_off_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "ফোনের লোকেশন (GPS) বন্ধ আছে। লাইভ GPS নিতে লোকেশন চালু করুন।",
                                    "Device Location (GPS) is turned off. Turn it on to detect live prayer coordinates."
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Button(
                            onClick = { AppPermissionsHelper.openLocationSourceSettings(context) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sheet_turn_on_location_button")
                        ) {
                            Text(
                                text = AppStrings.tr(lang, "লোকেশন (GPS) চালু করুন", "Turn On Device Location"),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (!locationMessage.isNullOrBlank()) {
                Text(
                    text = AppStrings.digits(locationMessage, useBnDigits),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("city_search_input"),
                placeholder = {
                    Text(
                        text = AppStrings.tr(
                            lang,
                            "উপজেলা, জেলা বা শহর খুঁজুন...",
                            "Search upazila, district or city..."
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = AppStrings.tr(lang, "মুছুন", "Clear")
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            if (isSearchingCities) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdaptiveLoadingIndicator(modifier = Modifier.size(16.dp))
                    Text(
                        text = AppStrings.tr(lang, "অনুসন্ধান করা হচ্ছে...", "Searching sub-districts & cities..."),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 290.dp)
                    .testTag("city_results_list"),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = searchResults,
                    key = { "${it.subAreaName}_${it.cityName}_${it.latitude}_${it.longitude}" }
                ) { city ->
                    val isSelected = abs(city.latitude - currentLocation.latitude) < 0.005 &&
                        abs(city.longitude - currentLocation.longitude) < 0.005
                    val coords = AppStrings.digits(city.formattedPreciseCoords(), useBnDigits)

                    Card(
                        onClick = {
                            onSelectCity(city)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("city_option_${city.cityName.lowercase(Locale.US)}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                        ),
                        border = if (isSelected) {
                            BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Place,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = city.displayLabel(lang),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = coords,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreciseLocationTelemetryCard(
    location: CityLocation,
    currentMethod: CalculationMethod,
    onSelectMethod: ((CalculationMethod) -> Unit)?
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val tz = location.resolveTimeZone()
    val utcHours = tz.getOffset(System.currentTimeMillis()) / 3_600_000.0
    val utcSign = if (utcHours >= 0) "+" else ""
    val utcText = String.format(Locale.US, "UTC%s%.1f", utcSign, utcHours).removeSuffix(".0")

    val dhakaDelta = location.solarMinutesRelativeToDhaka()
    val solarDeltaText = when {
        abs(dhakaDelta) < 0.25 -> AppStrings.tr(lang, "ঢাকার মধ্যরেখার সমান", "Aligned with Dhaka meridian")
        dhakaDelta > 0 -> AppStrings.tr(
            lang,
            String.format(Locale.US, "ঢাকা থেকে %.1f মিনিট আগে সূর্যোদয়/অস্ত", dhakaDelta),
            String.format(Locale.US, "%.1f min earlier solar time than Dhaka", dhakaDelta)
        )
        else -> AppStrings.tr(
            lang,
            String.format(Locale.US, "ঢাকা থেকে %.1f মিনিট পরে সূর্যোদয়/অস্ত", abs(dhakaDelta)),
            String.format(Locale.US, "%.1f min later solar time than Dhaka", abs(dhakaDelta))
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("precise_location_telemetry_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GpsFixed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = location.displayLabel(lang),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (location.isGpsDetected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    val sourceLabel = if (location.isGpsDetected) {
                        val acc = if (location.accuracyMeters > 0f) " ±${location.accuracyMeters.toInt()}m" else ""
                        AppStrings.digits(
                            AppStrings.tr(lang, "লাইভ GPS$acc", "Live GPS$acc"),
                            useBnDigits
                        )
                    } else {
                        AppStrings.tr(lang, "নির্বাচিত স্থান", "Selected Place")
                    }
                    Text(
                        text = sourceLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (location.isGpsDetected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = AppStrings.digits(
                    "${location.formattedPreciseCoords()} • ${tz.id} ($utcText)" +
                        if (location.altitudeMeters > 0.5) {
                            " • ${location.altitudeMeters.toInt()}m"
                        } else {
                            ""
                        },
                    useBnDigits
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = AppStrings.digits(solarDeltaText, useBnDigits),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (onSelectMethod != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = currentMethod == CalculationMethod.KARACHI,
                        onClick = { onSelectMethod(CalculationMethod.KARACHI) },
                        label = {
                            Text(
                                text = AppStrings.tr(lang, "নির্ভুল সূর্যমান (১৮°)", "Exact Solar (18°)"),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    FilterChip(
                        selected = currentMethod == CalculationMethod.ISLAMIC_FOUNDATION_BD,
                        onClick = { onSelectMethod(CalculationMethod.ISLAMIC_FOUNDATION_BD) },
                        label = {
                            Text(
                                text = AppStrings.tr(lang, "ই.ফা. সতর্কতামূলক (+৩মি.)", "IFB Buffer (+3m)"),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TurnOnDeviceLocationDialog(
    isDeviceLocationOff: Boolean,
    onOpenLocationSettings: () -> Unit,
    onRetryGps: () -> Unit,
    onChooseManually: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("turn_on_location_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Outlined.LocationOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = AppStrings.tr(
                    lang,
                    if (isDeviceLocationOff) "লোকেশন (GPS) চালু করুন" else "লাইভ লোকেশন পাওয়া যায়নি",
                    if (isDeviceLocationOff) "Turn On Device Location" else "Live Location Unavailable"
                ),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = AppStrings.tr(
                        lang,
                        if (isDeviceLocationOff) {
                            "আপনার ফোনের লোকেশন সার্ভিস (GPS) বন্ধ আছে। আপনার এলাকার সঠিক নামাজের সময় ও কিবলার দিক নির্ণয় করতে অনুগ্রহ করে ফোনের লোকেশন চালু করুন।"
                        } else {
                            "লাইভ জিপিএস ডাটা পাওয়া যায়নি। ফোনের লোকেশন (GPS / হাই-অ্যাকুরেসি) চালু আছে কিনা যাচাই করুন অথবা আপনার শহর ম্যানুয়ালি নির্বাচন করুন।"
                        },
                        if (isDeviceLocationOff) {
                            "Your phone's Location Service (GPS) is turned off. Turn on Device Location so Pro Muslim can detect accurate live prayer times and Qibla direction."
                        } else {
                            "Live GPS data couldn't be retrieved right now. Please make sure Device Location (GPS) is turned on, or choose your city manually."
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onRetryGps,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("retry_gps_location_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = AppStrings.tr(lang, "আবার জিপিএস চেষ্টা করুন", "Retry Live GPS"),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenLocationSettings,
                modifier = Modifier.testTag("open_location_settings_button")
            ) {
                Text(
                    text = AppStrings.tr(lang, "লোকেশন চালু করুন", "Turn On Location"),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onChooseManually,
                modifier = Modifier.testTag("dismiss_location_prompt_button")
            ) {
                Text(AppStrings.tr(lang, "ম্যানুয়ালি বাছাই", "Choose Manually"))
            }
        }
    )
}
