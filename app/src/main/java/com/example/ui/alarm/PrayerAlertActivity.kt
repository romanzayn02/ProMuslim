package com.example.ui.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.ProMuslimApplication
import com.example.R
import com.example.data.alarm.ActivePrayerAlertPayload
import com.example.data.alarm.PrayerAlertPlaybackService
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettingsSnapshot
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.PrayerAlertTarget
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.ProMuslimTheme
import com.example.ui.theme.SanctuaryDeepEmerald
import com.example.ui.theme.SanctuaryLuminousGold
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Gentle Full-Screen Prayer Notification Card shown ONLY when the screen is off / locked
 * via FullScreenIntent. Not a clock snooze alarm: plays once, lets Volume buttons mute immediately,
 * and auto-closes cleanly after single-shot playback finishes so the screen sleeps naturally.
 */
class PrayerAlertActivity : ComponentActivity() {

    private var fallbackTargetState by mutableStateOf(PrayerAlertTarget.FAJR)
    private var fallbackNotificationIdState by mutableIntStateOf(-1)
    private var fallbackWindowState by mutableStateOf("")
    private var fallbackOffsetMinsState by mutableIntStateOf(0)
    private var fallbackIsTestState by mutableStateOf(false)
    private var isPreviewIntentState by mutableStateOf(false)
    private var awaitingKeyguardDismiss by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        configureLockScreenWakeFlags()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyIncomingIntent(intent)

        val appContainer = (application as ProMuslimApplication).container

        setContent {
            val settings by appContainer.preferencesRepository.settingsFlow
                .collectAsStateWithLifecycle(
                    initialValue = UserPreferencesRepository.cachedSnapshot ?: UserSettingsSnapshot()
                )
            val activePayload by PrayerAlertPlaybackService.activeAlert.collectAsStateWithLifecycle()
            var sawActivePayload by remember { mutableStateOf(false) }

            // Auto-close gently once the service clears the active alert payload (after single-shot playback)
            LaunchedEffect(activePayload, awaitingKeyguardDismiss) {
                if (awaitingKeyguardDismiss) return@LaunchedEffect
                if (activePayload != null) {
                    sawActivePayload = true
                } else {
                    val waitMs = if (sawActivePayload) 800L else 5_500L
                    delay(waitMs)
                    if (!awaitingKeyguardDismiss && PrayerAlertPlaybackService.activeAlert.value == null) {
                        finish()
                    }
                }
            }

            ProMuslimTheme(
                darkTheme = true,
                designStyle = settings.designStyle,
                colorPalette = settings.colorPalette,
                liquidGlassConfig = settings.liquidGlassConfig,
                appLanguage = settings.appLanguage,
                useBanglaDigits = settings.useBanglaDigits
            ) {
                PrayerWakeScreenContent(
                        payload = activePayload,
                        fallbackTarget = fallbackTargetState,
                        fallbackWindow = fallbackWindowState,
                        fallbackOffsetMins = fallbackOffsetMinsState,
                        fallbackIsTestAlert = fallbackIsTestState,
                        isPreviewMode = isPreviewIntentState || (activePayload?.isFullScreenPreview == true),
                        use24Hour = settings.use24HourFormat,
                        onDismissMute = {
                            val resolvedNotifId = activePayload?.notificationId
                                ?: fallbackNotificationIdState.takeIf { it > 0 }
                            PrayerAlertPlaybackService.stopActiveAlert(
                                context = this@PrayerAlertActivity,
                                dismissNotification = true,
                                notificationId = resolvedNotifId
                            )
                            finish()
                        },
                        onOpenApp = {
                            val resolvedNotifId = activePayload?.notificationId
                                ?: fallbackNotificationIdState.takeIf { it > 0 }
                            PrayerAlertPlaybackService.stopActiveAlert(
                                context = this@PrayerAlertActivity,
                                dismissNotification = true,
                                notificationId = resolvedNotifId
                            )
                            if (!isPreviewIntentState) {
                                openMainDashboardAndFinish()
                            } else {
                                finish()
                            }
                        }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIncomingIntent(intent)
    }

    private fun applyIncomingIntent(intent: Intent?) {
        fallbackTargetState = PrayerAlertTarget.fromId(
            intent?.getStringExtra(PrayerAlertPlaybackService.EXTRA_TARGET_ID)
        )
        fallbackNotificationIdState = intent?.getIntExtra(
            PrayerAlertPlaybackService.EXTRA_NOTIFICATION_ID,
            -1
        ) ?: -1
        fallbackWindowState = intent?.getStringExtra(PrayerAlertPlaybackService.EXTRA_WAQT_WINDOW).orEmpty()
        fallbackOffsetMinsState = intent?.getIntExtra(PrayerAlertPlaybackService.EXTRA_OFFSET_MINS, 0) ?: 0
        fallbackIsTestState = intent?.getBooleanExtra(PrayerAlertPlaybackService.EXTRA_IS_TEST_ALERT, false) ?: false
        isPreviewIntentState = intent?.getBooleanExtra(
            PrayerAlertPlaybackService.EXTRA_FORCE_OPEN_FULLSCREEN,
            false
        ) ?: false
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_MUTE
        ) {
            // Pressing hardware volume immediately mutes the alert without forcing unlock
            PrayerAlertPlaybackService.stopActiveAlert(this, dismissNotification = false)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun configureLockScreenWakeFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun openMainDashboardAndFinish() {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (km?.isKeyguardLocked == true) {
                awaitingKeyguardDismiss = true
                km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        awaitingKeyguardDismiss = false
                        startActivity(launchIntent)
                        finish()
                    }

                    override fun onDismissCancelled() {
                        awaitingKeyguardDismiss = false
                        finish()
                    }

                    override fun onDismissError() {
                        awaitingKeyguardDismiss = false
                        finish()
                    }
                })
                return
            }
        }
        startActivity(launchIntent)
        finish()
    }
}

@Composable
private fun PrayerWakeScreenContent(
    payload: ActivePrayerAlertPayload?,
    fallbackTarget: PrayerAlertTarget,
    fallbackWindow: String,
    fallbackOffsetMins: Int,
    fallbackIsTestAlert: Boolean,
    isPreviewMode: Boolean,
    use24Hour: Boolean,
    onDismissMute: () -> Unit,
    onOpenApp: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    val currentClock by produceState(initialValue = "", use24Hour, useBnDigits) {
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        val sdf = SimpleDateFormat(pattern, Locale.US)
        while (true) {
            value = AppStrings.digits(sdf.format(Date()), useBnDigits)
            delay(1_000L)
        }
    }

    val target = payload?.target ?: fallbackTarget
    val waqtTitle = if (lang == AppLanguage.BANGLA) target.titleBn else target.titleEn
    val subtitle = when {
        payload != null -> if (lang == AppLanguage.BANGLA) payload.subtitleBn else payload.subtitleEn
        else -> {
            val (subBn, subEn) = PrayerAlertPlaybackService.buildSubtitlePair(
                target = fallbackTarget,
                offsetMins = fallbackOffsetMins,
                isTestAlert = fallbackIsTestAlert
            )
            if (lang == AppLanguage.BANGLA) subBn else subEn
        }
    }
    val windowText = payload?.waqtWindowFormatted?.ifBlank {
        AppStrings.digits(fallbackWindow, useBnDigits)
    } ?: AppStrings.digits(fallbackWindow, useBnDigits)

    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("prayer_wake_alert_screen"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_mosque_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.28f
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SanctuaryDeepEmerald.copy(alpha = 0.90f),
                            colorScheme.surfaceContainerLow.copy(alpha = 0.95f),
                            colorScheme.background.copy(alpha = 0.98f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = SanctuaryLuminousGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SanctuaryLuminousGold.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = SanctuaryLuminousGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isPreviewMode) {
                            AppStrings.tr(
                                lang,
                                "প্রো মুসলিম • ফুল-স্ক্রিন এলার্ট প্রিভিউ",
                                "Pro Muslim • Full-Screen Alert Preview"
                            )
                        } else {
                            AppStrings.tr(
                                lang,
                                "প্রো মুসলিম • নামাজের ওয়াক্ত এলার্ট",
                                "Pro Muslim • Salah Waqt Alert"
                            )
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = SanctuaryLuminousGold
                    )
                }
            }

            if (currentClock.isNotBlank()) {
                Text(
                    text = currentClock,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    ),
                    color = Color.White
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White.copy(alpha = 0.08f)
                ),
                border = BorderStroke(1.2.dp, SanctuaryLuminousGold.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SanctuaryLuminousGold.copy(alpha = 0.18f),
                        border = BorderStroke(0.8.dp, SanctuaryLuminousGold.copy(alpha = 0.45f))
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = target.arabicTitle,
                                fontFamily = AmiriFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = SanctuaryLuminousGold,
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Text(
                        text = waqtTitle,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = AppStrings.digits(subtitle, useBnDigits),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center
                    )

                    if (windowText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SanctuaryLuminousGold.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = AppStrings.tr(
                                    lang,
                                    "ওয়াক্তের সময়সীমা: $windowText",
                                    "Waqt Window: $windowText"
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = SanctuaryLuminousGold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = AppStrings.tr(
                    lang,
                    "হাইয়্যা আলাস সালাহ • হাইয়্যা আলাল ফালাহ",
                    "Come to Prayer • Come to Success"
                ),
                style = MaterialTheme.typography.labelLarge,
                color = SanctuaryLuminousGold.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onDismissMute,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("wake_alert_mute_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SanctuaryLuminousGold,
                        contentColor = SanctuaryDeepEmerald
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = AppStrings.tr(lang, "ঠিক আছে • বন্ধ করুন", "Dismiss Alert"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (!isPreviewMode) {
                    OutlinedButton(
                        onClick = onOpenApp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("wake_alert_open_app_button"),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = AppStrings.tr(lang, "প্রো মুসলিম খুলুন", "Open Pro Muslim"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}
