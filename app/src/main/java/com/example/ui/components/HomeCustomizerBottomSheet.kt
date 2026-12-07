package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserSettingsSnapshot
import com.example.domain.localization.AppStrings
import com.example.domain.model.HeroCardDensity
import com.example.domain.model.HomeFeedSection
import com.example.domain.model.HomeLayoutPreset
import com.example.domain.model.HomeUiCustomization
import com.example.domain.model.NavBarHideMode
import com.example.ui.theme.AdaptiveDesignSurface
import com.example.ui.theme.AdaptiveSearchField
import com.example.ui.theme.AdaptiveSegmentedControl
import com.example.ui.theme.AdaptiveSheetCloseButton
import com.example.ui.theme.AdaptiveSlider
import com.example.ui.theme.AdaptiveSwitch
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.SectionAccentHeader
import com.example.ui.theme.SurfaceTone
import com.example.ui.theme.adaptiveSheetContainerColor
import com.example.ui.viewmodel.HomeCustomizerUiCallbacks
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeCustomizerBottomSheet(
    settings: UserSettingsSnapshot,
    callbacks: HomeCustomizerUiCallbacks,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by rememberSaveable { mutableStateOf("") }

    fun matchesQuery(vararg terms: String): Boolean {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) return true
        return terms.any { it.lowercase().contains(q) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = adaptiveSheetContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_customizer_sheet"),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Search + Presets
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DashboardCustomize,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = AppStrings.tr(lang, "হোম UI কাস্টমাইজার", "Home UI Customizer"),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = AppStrings.tr(
                                        lang,
                                        "প্রতিটি এলিমেন্ট লুকান, টেনে সাজান ও সাইজ পরিবর্তন করুন",
                                        "Toggle, drag-reorder & resize every Home element"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = callbacks.onResetDefaults,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("reset_home_ui_button")
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppStrings.tr(lang, "রিসেট", "Reset"))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        AdaptiveSheetCloseButton(onClick = onDismiss)
                    }

                    AdaptiveSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = AppStrings.tr(lang, "কাস্টমাইজেশন অপশন খুঁজুন...", "Search layout patches & toggles..."),
                        testTagName = "home_customizer_search"
                    )

                    if (searchQuery.isBlank()) {
                        HomeLayoutPresetsRow(
                            callbacks = callbacks,
                            currentHomeUi = settings.homeUi
                        )
                    }
                }
            }

            // 1. Feed Sections Visibility & Hold-to-Drag Custom Order (includes Qibla under Prayers)
            val showReorderSection = matchesQuery("section order reorder drag ramadan prayer qibla compass amal streak period nafl quran reflection সেকশন ক্রমবিন্যাস রমজান নামাজ কিবলা কম্পাস আমল স্ট্রিক পিরিয়ড নফল কুরআন বাণী") ||
                HomeFeedSection.entries.any { matchesQuery(it.titleBn, it.titleEn, it.subtitleBn, it.subtitleEn) }
            if (showReorderSection) {
                item {
                    CustomizerGroupCard(
                        title = AppStrings.tr(lang, "হোম সেকশন ও ক্রমবিন্যাস", "Feed Sections & Custom Order"),
                        icon = Icons.Outlined.ViewStream
                    ) {
                        ReorderableHomeFeedSectionsList(
                            settings = settings,
                            callbacks = callbacks,
                            testTagPrefix = "sheet_section"
                        )
                    }
                }
            }

            // 2. Top Bar & Navigation Bar Patches
            val showTopNavCard = matchesQuery("top bar header date location language theme alerts navigation floating dock hide collapse scroll টপ বার তারিখ লোকেশন ভাষা থিম এলার্ট নেভিগেশন ফ্লোটিং ডক")
            if (showTopNavCard) {
                item {
                    CustomizerGroupCard(
                        title = AppStrings.tr(lang, "টপ বার ও নেভিগেশন", "Top Bar & Navigation"),
                        icon = Icons.Outlined.Tune
                    ) {
                        HomeTopBarAndNavControls(
                            settings = settings,
                            callbacks = callbacks,
                            includeNavigationControls = true
                        )
                    }
                }
            }

            // 3. Hero Card Modular Controls
            val showHeroCustomizer = matchesQuery("hero card countdown timer progress mosque background method badge makruh sahri iftar sunrise sunset density font scale হিরো কার্ড কাউন্টডাউন প্রোগ্রেস মসজিদ ছবি ব্যাজ মাকরূহ সাহরি ইফতার সূর্যোদয় সূর্যাস্ত ফন্ট সাইজ")
            if (showHeroCustomizer) {
                item {
                    CustomizerGroupCard(
                        title = AppStrings.tr(lang, "হিরো লাইভ ওয়াক্ত কার্ড", "Hero Live Waqt Card"),
                        icon = Icons.Outlined.ViewAgenda
                    ) {
                        HomeHeroCardControls(
                            settings = settings,
                            callbacks = callbacks
                        )
                    }
                }
            }

            // 4. Prayer Cards & Geometry
            val showCardStyle = matchesQuery("prayer cards heading dot arabic highlight checkmark makruh corner radius spacing gap ওয়াক্ত কার্ড শিরোনাম আরবি হাইলাইট টিক মাকরূহ কর্নার ফাঁক")
            if (showCardStyle) {
                item {
                    CustomizerGroupCard(
                        title = AppStrings.tr(lang, "নামাজের কার্ড ও আকার", "Prayer Cards & Layout Geometry"),
                        icon = Icons.Outlined.Style
                    ) {
                        HomePrayerCardsAndGeometryControls(
                            settings = settings,
                            callbacks = callbacks
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeLayoutPresetsRow(
    callbacks: HomeCustomizerUiCallbacks,
    modifier: Modifier = Modifier,
    currentHomeUi: HomeUiCustomization? = null
) {
    val lang = LocalAppLanguage.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HomeLayoutPreset.entries.forEach { preset ->
            val presetTarget = HomeUiCustomization.forPreset(preset)
            val isSelected = currentHomeUi != null &&
                currentHomeUi.copy(
                    sectionOrder = presetTarget.sectionOrder,
                    useFloatingNavBar = presetTarget.useFloatingNavBar,
                    navBarHideMode = presetTarget.navBarHideMode
                ) == presetTarget
            FilterChip(
                selected = isSelected,
                onClick = { callbacks.onApplyPreset(preset) },
                label = { Text(preset.label(lang), fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("home_preset_${preset.id.lowercase()}")
            )
        }
    }
}

@Composable
fun HomeTopBarAndNavControls(
    settings: UserSettingsSnapshot,
    callbacks: HomeCustomizerUiCallbacks,
    includeNavigationControls: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val homeUi = settings.homeUi

    CustomizerSwitch("টপ ডেট চিপ দেখান", "Show Date & Calendar Pill", homeUi.showDateChip, "custom_date_chip") { v ->
        callbacks.onUpdateHomeUi { it.copy(showDateChip = v) }
    }
    CustomizerSwitch("লোকেশন চিপ দেখান", "Show Location Pill", homeUi.showLocationChip, "custom_location_chip") { v ->
        callbacks.onUpdateHomeUi { it.copy(showLocationChip = v) }
    }
    CustomizerSwitch("দ্রুত ভাষা পরিবর্তন বাটন", "Show Quick Language Button", homeUi.showLanguageButton, "custom_lang_btn") { v ->
        callbacks.onUpdateHomeUi { it.copy(showLanguageButton = v) }
    }
    CustomizerSwitch("থিম পরিবর্তন আইকন", "Show Theme Toggle Icon", homeUi.showThemeButton, "custom_theme_btn") { v ->
        callbacks.onUpdateHomeUi { it.copy(showThemeButton = v) }
    }
    CustomizerSwitch("এলার্ট বেল আইকন", "Show Top-Right Alerts Icon", homeUi.showAlertsButton, "custom_alerts_btn") { v ->
        callbacks.onUpdateHomeUi { it.copy(showAlertsButton = v) }
    }

    if (includeNavigationControls) {
        HorizontalDivider()
        CustomizerSwitch(
            "ফ্লোটিং ক্যাপসুল নেভিগেশন বার",
            "Floating Capsule Navigation Bar",
            homeUi.useFloatingNavBar,
            "custom_floating_nav"
        ) { v ->
            callbacks.onUpdateHomeUi { it.copy(useFloatingNavBar = v) }
        }

        Text(
            text = AppStrings.tr(lang, "নেভিগেশন বার লুকানোর ধরন", "Navigation Bar Hiding"),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val hideModes = NavBarHideMode.entries
        AdaptiveSegmentedControl(
            items = hideModes.map { it.label(lang) },
            selectedIndex = hideModes.indexOf(homeUi.navBarHideMode).coerceAtLeast(0),
            onSelect = { idx ->
                callbacks.onUpdateHomeUi { it.copy(navBarHideMode = hideModes[idx]) }
            },
            testTagPrefix = "custom_nav_hide_mode"
        )
        Text(
            text = when (homeUi.navBarHideMode) {
                NavBarHideMode.AUTO_COLLAPSE -> AppStrings.tr(
                    lang,
                    "নিচে স্ক্রল করলে নেভ বার ছোট বৃত্তাকার বাটনে সংকুচিত হবে।",
                    "Collapses into a compact corner pill when scrolling down."
                )
                NavBarHideMode.AUTO_HIDE -> AppStrings.tr(
                    lang,
                    "নিচে স্ক্রল করলে নেভ বার পুরোপুরি লুকিয়ে যাবে এবং উপরে স্ক্রল করলে ফিরে আসবে।",
                    "Completely hides while scrolling down and reappears on scroll up."
                )
                NavBarHideMode.ALWAYS_VISIBLE -> AppStrings.tr(
                    lang,
                    "স্ক্রল করলেও নেভ বার সবসময় নিচে স্থির থাকবে।",
                    "Keeps the navigation bar permanently pinned at the bottom."
                )
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun HomeHeroCardControls(
    settings: UserSettingsSnapshot,
    callbacks: HomeCustomizerUiCallbacks
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val homeUi = settings.homeUi

    CustomizerSwitch("হিরো কার্ড দেখান", "Show Hero Waqt Card", homeUi.showHeroCard, "custom_show_hero") { v ->
        callbacks.onUpdateHomeUi { it.copy(showHeroCard = v) }
    }
    if (homeUi.showHeroCard) {
        Text(
            text = AppStrings.tr(lang, "হিরো কার্ড সাইজ (Density)", "Hero Card Density"),
            style = MaterialTheme.typography.labelLarge
        )
        val densities = HeroCardDensity.entries
        AdaptiveSegmentedControl(
            items = densities.map { it.label(lang) },
            selectedIndex = densities.indexOf(homeUi.heroDensity).coerceAtLeast(0),
            onSelect = { idx ->
                callbacks.onUpdateHomeUi { it.copy(heroDensity = densities[idx]) }
            },
            testTagPrefix = "hero_density"
        )

        val scalePct = (homeUi.heroFontScale * 100f).roundToInt()
        Text(
            text = AppStrings.digits(
                AppStrings.tr(lang, "হিরো ফন্ট স্কেল: $scalePct%", "Hero Font Scale: $scalePct%"),
                useBnDigits
            ),
            style = MaterialTheme.typography.labelLarge
        )
        AdaptiveSlider(
            value = homeUi.heroFontScale,
            onValueChange = { s ->
                val snapped = ((s * 100f).roundToInt() / 100f).coerceIn(0.85f, 1.25f)
                if (kotlin.math.abs(snapped - homeUi.heroFontScale) >= 0.005f) {
                    callbacks.onUpdateHomeUi { it.copy(heroFontScale = snapped) }
                }
            },
            valueRange = 0.85f..1.25f,
            modifier = Modifier.testTag("slider_hero_font_scale")
        )

        CustomizerSwitch("নিষিদ্ধ সময়ের সতর্কতা দেখান", "Show Forbidden Time Banner on Hero", settings.showForbiddenOnHome, "custom_show_forbidden") { v ->
            callbacks.onSetShowForbiddenOnHome(v)
        }

        CustomizerSwitch("মসজিদের ব্যাকগ্রাউন্ড ছবি", "Show Mosque Backdrop Artwork", homeUi.showHeroBackgroundArt, "custom_hero_bg") { v ->
            callbacks.onUpdateHomeUi { it.copy(showHeroBackgroundArt = v) }
        }
        CustomizerSwitch("হানাফি / রমজান ব্যাজ", "Show Method / Ramadan Badge", homeUi.showHeroMethodBadge, "custom_hero_method") { v ->
            callbacks.onUpdateHomeUi { it.copy(showHeroMethodBadge = v) }
        }
        CustomizerSwitch("লাইভ কাউন্টডাউন ঘড়ি", "Show Live Countdown Clock", homeUi.showHeroCountdown, "custom_hero_countdown") { v ->
            callbacks.onUpdateHomeUi { it.copy(showHeroCountdown = v) }
        }
        CustomizerSwitch("ওয়াক্ত প্রোগ্রেস বার", "Show Waqt Progress Bar", homeUi.showHeroProgressBar, "custom_hero_progress") { v ->
            callbacks.onUpdateHomeUi { it.copy(showHeroProgressBar = v) }
        }
        CustomizerSwitch("আসর/ইশা মাকরূহ বার্তা", "Show Asr/Isha Makruh Strip", homeUi.showHeroMakruhStrip, "custom_hero_makruh") { v ->
            callbacks.onUpdateHomeUi { it.copy(showHeroMakruhStrip = v) }
        }
        CustomizerSwitch("নিচের ৪-সময়ের স্ট্রিপ (সাহরী/ইফতার/সূর্যোদয়/সূর্যাস্ত)", "Show Bottom Quick Times Strip", homeUi.showHeroQuickTimesRow, "custom_hero_quick_row") { v ->
            callbacks.onUpdateHomeUi { it.copy(showHeroQuickTimesRow = v) }
        }
        if (homeUi.showHeroQuickTimesRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = homeUi.showPillSahri,
                    onClick = { callbacks.onUpdateHomeUi { it.copy(showPillSahri = !it.showPillSahri) } },
                    label = { Text(AppStrings.tr(lang, "সাহরী", "Sahri End")) }
                )
                FilterChip(
                    selected = homeUi.showPillIftar,
                    onClick = { callbacks.onUpdateHomeUi { it.copy(showPillIftar = !it.showPillIftar) } },
                    label = { Text(AppStrings.tr(lang, "ইফতার", "Iftar")) }
                )
                FilterChip(
                    selected = homeUi.showPillSunrise,
                    onClick = { callbacks.onUpdateHomeUi { it.copy(showPillSunrise = !it.showPillSunrise) } },
                    label = { Text(AppStrings.tr(lang, "সূর্যোদয়", "Sunrise")) }
                )
                FilterChip(
                    selected = homeUi.showPillSunset,
                    onClick = { callbacks.onUpdateHomeUi { it.copy(showPillSunset = !it.showPillSunset) } },
                    label = { Text(AppStrings.tr(lang, "সূর্যাস্ত", "Sunset")) }
                )
            }
        }
    }
}

@Composable
fun HomePrayerCardsAndGeometryControls(
    settings: UserSettingsSnapshot,
    callbacks: HomeCustomizerUiCallbacks
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val homeUi = settings.homeUi

    CustomizerSwitch("“নামাজের সময়সূচি” শিরোনাম দেখান", "Show \"Prayer Times\" Line", homeUi.showPrayerTimesHeading, "custom_prayer_heading") { v ->
        callbacks.onUpdateHomeUi { it.copy(showPrayerTimesHeading = v) }
    }
    CustomizerSwitch("চলমান ওয়াক্তের ডট চিহ্ন", "Show Active Waqt Indicator Dot", homeUi.showActiveWaqtDot, "custom_active_dot") { v ->
        callbacks.onUpdateHomeUi { it.copy(showActiveWaqtDot = v) }
    }
    CustomizerSwitch("কার্ডে আরবি নাম দেখান (الفجر)", "Show Arabic Title on Prayer Cards", homeUi.showPrayerArabicTitle, "custom_prayer_arabic") { v ->
        callbacks.onUpdateHomeUi { it.copy(showPrayerArabicTitle = v) }
    }
    CustomizerSwitch("পরবর্তী ওয়াক্ত হাইলাইট", "Highlight Upcoming Prayer Card", homeUi.showNextWaqtHighlight, "custom_next_highlight") { v ->
        callbacks.onUpdateHomeUi { it.copy(showNextWaqtHighlight = v) }
    }
    CustomizerSwitch("নামাজ সম্পন্ন টিক চিহ্ন", "Show Completion Checkmarks", settings.showTrackerOnHome, "custom_tracker_checks") { v ->
        callbacks.onSetShowTrackerOnHome(v)
    }
    CustomizerSwitch("আসর/ইশা কার্ডে মাকরূহ লাইন", "Show Makruh Line on Asr/Isha Cards", homeUi.showCardMakruhLine, "custom_card_makruh") { v ->
        callbacks.onUpdateHomeUi { it.copy(showCardMakruhLine = v) }
    }

    HorizontalDivider()

    Text(
        text = AppStrings.digits(
            AppStrings.tr(lang, "কার্ড কর্নার রাউন্ডনেস: ${homeUi.cardCornerRadiusDp} dp", "Card Corner Radius: ${homeUi.cardCornerRadiusDp} dp"),
            useBnDigits
        ),
        style = MaterialTheme.typography.labelLarge
    )
    AdaptiveSlider(
        value = homeUi.cardCornerRadiusDp.toFloat(),
        onValueChange = { r ->
            val snapped = r.roundToInt().coerceIn(8, 28)
            if (snapped != homeUi.cardCornerRadiusDp) {
                callbacks.onUpdateHomeUi { it.copy(cardCornerRadiusDp = snapped) }
            }
        },
        valueRange = 8f..28f,
        modifier = Modifier.testTag("slider_card_radius")
    )

    Text(
        text = AppStrings.digits(
            AppStrings.tr(lang, "নামাজের কার্ডের ব্যবধান: ${homeUi.prayerCardSpacingDp} dp", "Prayer Cards Gap: ${homeUi.prayerCardSpacingDp} dp"),
            useBnDigits
        ),
        style = MaterialTheme.typography.labelLarge
    )
    AdaptiveSlider(
        value = homeUi.prayerCardSpacingDp.toFloat(),
        onValueChange = { g ->
            val snapped = g.roundToInt().coerceIn(4, 14)
            if (snapped != homeUi.prayerCardSpacingDp) {
                callbacks.onUpdateHomeUi { it.copy(prayerCardSpacingDp = snapped) }
            }
        },
        valueRange = 4f..14f,
        modifier = Modifier.testTag("slider_prayer_gap")
    )

    Text(
        text = AppStrings.digits(
            AppStrings.tr(lang, "সেকশনগুলোর ব্যবধান: ${homeUi.sectionSpacingDp} dp", "Feed Section Spacing: ${homeUi.sectionSpacingDp} dp"),
            useBnDigits
        ),
        style = MaterialTheme.typography.labelLarge
    )
    AdaptiveSlider(
        value = homeUi.sectionSpacingDp.toFloat(),
        onValueChange = { g ->
            val snapped = g.roundToInt().coerceIn(4, 18)
            if (snapped != homeUi.sectionSpacingDp) {
                callbacks.onUpdateHomeUi { it.copy(sectionSpacingDp = snapped) }
            }
        },
        valueRange = 4f..18f,
        modifier = Modifier.testTag("slider_section_gap")
    )
}

@Composable
private fun CustomizerGroupCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionAccentHeader(title = title)
        AdaptiveDesignSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tone = SurfaceTone.BASE
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun CustomizerSwitch(
    titleBn: String,
    titleEn: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val lang = LocalAppLanguage.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = AppStrings.tr(lang, titleBn, titleEn),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        )
        AdaptiveSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
