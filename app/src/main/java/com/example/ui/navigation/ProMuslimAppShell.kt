package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppLanguage
import com.example.domain.model.DesignStyle
import com.example.domain.model.NavBarHideMode
import com.example.ui.components.DailyAmalTrackerContent
import com.example.ui.components.GoogleUserAvatar
import com.example.ui.components.QuranBackgroundMiniPlayer
import com.example.ui.screens.AdhkarTasbihScreen
import com.example.ui.screens.LiquidGlassStudioScreen
import com.example.ui.screens.PrayerDashboardScreen
import com.example.ui.screens.QiblaCompassScreen
import com.example.ui.screens.QuranDirectoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SurahReaderScreen
import com.example.ui.theme.AtmosphereBackdrop
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDesignStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalLiquidGlassContentBackdrop
import com.example.ui.theme.PrayerAtmosphere
import com.example.ui.theme.ProMuslimMotion
import com.example.ui.theme.captureLiquidGlassBackdrop
import com.example.ui.theme.liquidGlassBackdrop
import com.example.ui.theme.rememberLiquidGlassBackdropState
import com.example.ui.theme.softGlassFloatingShadow
import com.example.ui.viewmodel.AdhkarViewModel
import com.example.ui.viewmodel.CloudAccountUiState
import com.example.ui.viewmodel.PrayerViewModel
import com.example.ui.viewmodel.QiblaViewModel
import com.example.ui.viewmodel.QuranViewModel
import com.example.ui.viewmodel.SurahReaderState
import kotlinx.coroutines.launch

enum class TopLevelDestination(
    val routeId: String,
    val labelBn: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    PRAYER("prayer_dashboard", "নামাজ", "Prayer", Icons.Filled.Schedule, Icons.Outlined.Schedule),
    QURAN("quran_directory", "কুরআন", "Qur'an", Icons.Filled.AutoStories, Icons.Outlined.AutoStories),
    AMAL("amal_tracker", "আমল", "Amal", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    ADHKAR("adhkar_tasbih", "দোয়া", "Adhkar", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    SETTINGS("settings_screen", "সেটিংস", "Settings", Icons.Filled.Tune, Icons.Outlined.Tune);

    fun label(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA) labelBn else labelEn
}

@Composable
fun ProMuslimAppShell(
    prayerViewModel: PrayerViewModel,
    quranViewModel: QuranViewModel,
    qiblaViewModel: QiblaViewModel,
    adhkarViewModel: AdhkarViewModel,
    isDarkTheme: Boolean,
    cloudAccountState: CloudAccountUiState? = null,
    onSignInWithGoogle: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onOpenSetupWizard: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val designStyle = LocalDesignStyle.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    // ZERO 1-second recomposition at root shell! Only observe settings + quran overlay/audio state here.
    val settings by prayerViewModel.settingsState.collectAsStateWithLifecycle()
    val quranState by quranViewModel.uiState.collectAsStateWithLifecycle()

    val destinations = TopLevelDestination.entries
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { destinations.size })
    val currentTab = destinations[pagerState.currentPage.coerceIn(0, destinations.lastIndex)]

    var isLiquidGlassStudioOpen by rememberSaveable { mutableStateOf(false) }
    var isQiblaOpen by rememberSaveable { mutableStateOf(false) }
    var isDockCollapsed by rememberSaveable { mutableStateOf(false) }

    val isSurahReaderOpen = quranState.readerState !is SurahReaderState.Idle
    val isAnySubScreenOpen = isSurahReaderOpen || isLiquidGlassStudioOpen || isQiblaOpen
    val showBackgroundMiniPlayer = quranState.audioState.hasActiveSession && !isAnySubScreenOpen
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val navBarHideMode = settings.homeUi.navBarHideMode
    val navBarHideModeState by rememberUpdatedState(navBarHideMode)
    val signedInAccount = cloudAccountState?.takeIf { it.isSignedIn }
    val accountPhotoUrl = signedInAccount?.photoUrl
    val accountDisplayName = signedInAccount?.displayName.orEmpty()

    // Reset dock collapse smoothly whenever tab, sub-screen, or hide mode changes
    LaunchedEffect(pagerState.currentPage, isAnySubScreenOpen, navBarHideMode) {
        isDockCollapsed = false
    }

    // Shared NestedScrollConnection driving LastWave auto-collapse / auto-hide bottom dock
    val collapseThresholdPx = with(density) { 26.dp.toPx() }
    val expandThresholdPx = with(density) { 18.dp.toPx() }
    val dockNestedScrollConnection = remember(collapseThresholdPx, expandThresholdPx) {
        var accumulatedDy = 0f
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (navBarHideModeState == NavBarHideMode.ALWAYS_VISIBLE) {
                    accumulatedDy = 0f
                    if (isDockCollapsed) isDockCollapsed = false
                    return Offset.Zero
                }
                val dy = available.y
                if (dy < -1f) {
                    // Scrolling down -> hide/collapse dock
                    accumulatedDy = if (accumulatedDy > 0f) dy else accumulatedDy + dy
                    if (accumulatedDy <= -collapseThresholdPx && !isDockCollapsed) {
                        isDockCollapsed = true
                        accumulatedDy = 0f
                    }
                } else if (dy > 1f) {
                    // Scrolling up -> expand full nav bar
                    accumulatedDy = if (accumulatedDy < 0f) dy else accumulatedDy + dy
                    if (accumulatedDy >= expandThresholdPx && isDockCollapsed) {
                        isDockCollapsed = false
                        accumulatedDy = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }

    fun navigateToTab(dest: TopLevelDestination, animate: Boolean = true) {
        val targetIndex = dest.ordinal
        if (targetIndex == pagerState.currentPage) {
            isDockCollapsed = false
            return
        }
        coroutineScope.launch {
            if (animate && settings.enableTabSlideTransition) {
                pagerState.animateScrollToPage(
                    page = targetIndex,
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = 460f
                    )
                )
            } else {
                pagerState.scrollToPage(targetIndex)
            }
        }
    }

    BackHandler(enabled = currentTab != TopLevelDestination.PRAYER && !isAnySubScreenOpen) {
        navigateToTab(TopLevelDestination.PRAYER)
    }

    val isLiquidGlass = designStyle == DesignStyle.LIQUID_GLASS
    val contentBackdropState = rememberLiquidGlassBackdropState()
    val activeAtmosphere by prayerViewModel.activeAtmosphereState.collectAsStateWithLifecycle()

    AtmosphereBackdrop(atmosphere = activeAtmosphere) {
        CompositionLocalProvider(
            LocalLiquidGlassContentBackdrop provides contentBackdropState
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 640.dp

                if (useNavigationRail) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        val railBg = if (isLiquidGlass) {
                            Color.Transparent
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                        val railGlassModifier = if (isLiquidGlass) {
                            val railTint = if (isDarkTheme) {
                                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.62f)
                            } else {
                                Color.White.copy(alpha = 0.68f)
                            }
                            Modifier.liquidGlassBackdrop(
                                shape = RectangleShape,
                                tintColor = railTint,
                                isDark = isDarkTheme,
                                useLiveContentBackdrop = false,
                                blurRadius = 22.dp,
                                refractionStrength = 8.dp,
                                chromaticDispersion = 1.5.dp
                            )
                        } else {
                            Modifier
                        }

                        NavigationRail(
                            containerColor = railBg,
                            modifier = railGlassModifier
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentTab == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest) },
                                    icon = {
                                        NavDestinationIcon(
                                            dest = dest,
                                            selected = selected,
                                            lang = lang,
                                            tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            accountPhotoUrl = accountPhotoUrl,
                                            accountDisplayName = accountDisplayName,
                                            iconSize = 24.dp
                                        )
                                    },
                                    label = { Text(dest.label(lang)) },
                                    modifier = Modifier.testTag("nav_item_${dest.routeId}")
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 1,
                                userScrollEnabled = settings.enableTabSlideTransition && !isAnySubScreenOpen,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .captureLiquidGlassBackdrop(
                                        state = contentBackdropState,
                                        enabled = isLiquidGlass && showBackgroundMiniPlayer,
                                        captureFrozen = pagerState.isScrollInProgress
                                    )
                            ) { pageIndex ->
                                // Prevent any descendant inside HorizontalPager from sampling contentBackdropState (avoids cyclic RenderNode graph)
                                CompositionLocalProvider(LocalLiquidGlassContentBackdrop provides null) {
                                    TabPageSlot(
                                        destination = destinations[pageIndex],
                                        isDarkTheme = isDarkTheme,
                                        prayerViewModel = prayerViewModel,
                                        quranViewModel = quranViewModel,
                                        qiblaViewModel = qiblaViewModel,
                                        adhkarViewModel = adhkarViewModel,
                                        onNavigateToQuranSurah = { surahNum, ayahNum ->
                                            quranViewModel.openSurah(surahNum, ayahNum)
                                            navigateToTab(TopLevelDestination.QURAN, animate = false)
                                        },
                                        onNavigateToAmalTab = {
                                            navigateToTab(TopLevelDestination.AMAL)
                                        },
                                        onOpenQiblaCompass = { isQiblaOpen = true },
                                        onOpenLiquidGlassStudio = { isLiquidGlassStudioOpen = true },
                                        cloudAccountState = cloudAccountState,
                                        onSignInWithGoogle = onSignInWithGoogle,
                                        onSyncNow = onSyncNow,
                                        onSignOut = onSignOut,
                                        onOpenSetupWizard = onOpenSetupWizard
                                    )
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = showBackgroundMiniPlayer && !isImeVisible,
                                enter = slideInVertically(ProMuslimMotion.intOffsetExpressive) { it } + fadeIn(),
                                exit = slideOutVertically(ProMuslimMotion.intOffsetExpressive) { it } + fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                QuranBackgroundMiniPlayer(
                                    audioState = quranState.audioState,
                                    onOpenActiveSurah = { surahNum, ayahNum ->
                                        quranViewModel.openSurah(surahNum, ayahNum)
                                    },
                                    onTogglePauseResume = quranViewModel::togglePauseResumeAudio,
                                    onSkipPrevious = quranViewModel::skipPreviousAyah,
                                    onSkipNext = quranViewModel::skipNextAyah,
                                    onStop = quranViewModel::stopAudio
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        // Cached 120fps HorizontalPager with shared NestedScrollConnection for LastWave dock collapse
                        val effectiveCollapsed = navBarHideMode != NavBarHideMode.ALWAYS_VISIBLE && isDockCollapsed
                        val hasLiveGlassChromeVisible = showBackgroundMiniPlayer ||
                            !(navBarHideMode == NavBarHideMode.AUTO_HIDE && effectiveCollapsed)

                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
                            userScrollEnabled = settings.enableTabSlideTransition && !isAnySubScreenOpen,
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(dockNestedScrollConnection)
                                .captureLiquidGlassBackdrop(
                                    state = contentBackdropState,
                                    enabled = isLiquidGlass && !isAnySubScreenOpen && hasLiveGlassChromeVisible,
                                    captureFrozen = pagerState.isScrollInProgress
                                )
                        ) { pageIndex ->
                            // Prevent any descendant inside HorizontalPager from sampling contentBackdropState (avoids cyclic RenderNode graph)
                            CompositionLocalProvider(LocalLiquidGlassContentBackdrop provides null) {
                                TabPageSlot(
                                    destination = destinations[pageIndex],
                                    isDarkTheme = isDarkTheme,
                                    prayerViewModel = prayerViewModel,
                                    quranViewModel = quranViewModel,
                                    qiblaViewModel = qiblaViewModel,
                                    adhkarViewModel = adhkarViewModel,
                                    onNavigateToQuranSurah = { surahNum, ayahNum ->
                                        quranViewModel.openSurah(surahNum, ayahNum)
                                        navigateToTab(TopLevelDestination.QURAN, animate = false)
                                    },
                                    onNavigateToAmalTab = {
                                        navigateToTab(TopLevelDestination.AMAL)
                                    },
                                    onOpenQiblaCompass = { isQiblaOpen = true },
                                    onOpenLiquidGlassStudio = { isLiquidGlassStudioOpen = true },
                                    cloudAccountState = cloudAccountState,
                                    onSignInWithGoogle = onSignInWithGoogle,
                                    onSyncNow = onSyncNow,
                                    onSignOut = onSignOut,
                                    onOpenSetupWizard = onOpenSetupWizard
                                )
                            }
                        }

                        // Configurable Bottom Dock (Auto-Collapse / Auto-Hide on Scroll / Always Visible)
                        AnimatedVisibility(
                            visible = !isAnySubScreenOpen && !isImeVisible,
                            enter = slideInVertically(ProMuslimMotion.intOffsetExpressive) { it } + fadeIn(tween(180)),
                            exit = slideOutVertically(ProMuslimMotion.intOffsetExpressive) { it } + fadeOut(tween(140)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                        ) {
                            if (navBarHideMode != NavBarHideMode.AUTO_HIDE) {
                                LastWaveMorphingBottomDock(
                                    currentTab = currentTab,
                                    lang = lang,
                                    designStyle = designStyle,
                                    useFloatingNavBar = settings.homeUi.useFloatingNavBar,
                                    isCollapsed = effectiveCollapsed,
                                    showMiniPlayer = showBackgroundMiniPlayer,
                                    audioState = quranState.audioState,
                                    accountPhotoUrl = accountPhotoUrl,
                                    accountDisplayName = accountDisplayName,
                                    onSelectTab = { navigateToTab(it) },
                                    onExpandDock = { isDockCollapsed = false },
                                    onOpenActiveSurah = { surahNum, ayahNum ->
                                        quranViewModel.openSurah(surahNum, ayahNum)
                                    },
                                    onTogglePauseResume = quranViewModel::togglePauseResumeAudio,
                                    onSkipPrevious = quranViewModel::skipPreviousAyah,
                                    onSkipNext = quranViewModel::skipNextAyah,
                                    onStopAudio = quranViewModel::stopAudio
                                )
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AnimatedVisibility(
                                        visible = showBackgroundMiniPlayer,
                                        enter = slideInVertically { it } + fadeIn(),
                                        exit = slideOutVertically { it } + fadeOut(),
                                        modifier = Modifier
                                            .then(
                                                if (effectiveCollapsed) Modifier.navigationBarsPadding().padding(bottom = 10.dp)
                                                else Modifier
                                            )
                                            .padding(horizontal = 16.dp)
                                    ) {
                                        QuranBackgroundMiniPlayer(
                                            audioState = quranState.audioState,
                                            onOpenActiveSurah = { surahNum, ayahNum ->
                                                quranViewModel.openSurah(surahNum, ayahNum)
                                            },
                                            onTogglePauseResume = quranViewModel::togglePauseResumeAudio,
                                            onSkipPrevious = quranViewModel::skipPreviousAyah,
                                            onSkipNext = quranViewModel::skipNextAyah,
                                            onStop = quranViewModel::stopAudio
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = !effectiveCollapsed,
                                        enter = slideInVertically(ProMuslimMotion.intOffsetExpressive) { it } + fadeIn(tween(180)),
                                        exit = slideOutVertically(ProMuslimMotion.intOffsetExpressive) { it } + fadeOut(tween(140))
                                    ) {
                                        if (settings.homeUi.useFloatingNavBar) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .navigationBarsPadding()
                                                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (designStyle == DesignStyle.LIQUID_GLASS) {
                                                    LiquidGlassFloatingTabBar(
                                                        currentTab = currentTab,
                                                        lang = lang,
                                                        accountPhotoUrl = accountPhotoUrl,
                                                        accountDisplayName = accountDisplayName,
                                                        onSelectTab = { navigateToTab(it) }
                                                    )
                                                } else {
                                                    M3ExpressiveFloatingDock(
                                                        currentTab = currentTab,
                                                        lang = lang,
                                                        accountPhotoUrl = accountPhotoUrl,
                                                        accountDisplayName = accountDisplayName,
                                                        onSelectTab = { navigateToTab(it) }
                                                    )
                                                }
                                            }
                                        } else {
                                            DockedCompactNavigationBar(
                                                currentTab = currentTab,
                                                lang = lang,
                                                accountPhotoUrl = accountPhotoUrl,
                                                accountDisplayName = accountDisplayName,
                                                onSelectTab = { navigateToTab(it) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Overlay Sub-Screen 1: Immersive Surah Reader
                AnimatedVisibility(
                    visible = isSurahReaderOpen,
                    enter = slideInHorizontally(ProMuslimMotion.intOffsetExpressive) { (it * 0.25f).toInt() } + fadeIn(tween(200)),
                    exit = slideOutHorizontally(ProMuslimMotion.intOffsetExpressive) { (it * 0.25f).toInt() } + fadeOut(tween(160)),
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        SurahReaderScreen(
                            readerState = quranState.readerState,
                            audioState = quranState.audioState,
                            arabicFontSizeSp = quranState.arabicFontSizeSp,
                            onBack = quranViewModel::closeSurahReader,
                            onRetry = quranViewModel::retryLoadCurrentSurah,
                            onAdjustFontSize = quranViewModel::adjustArabicFontSize,
                            onToggleBookmark = quranViewModel::toggleBookmark,
                            onPlaySingleAyah = quranViewModel::playSingleAyah,
                            onPlayEntireSurah = { ayahs -> quranViewModel.playEntireSurah(ayahs, 0) },
                            onTogglePauseResumeAudio = quranViewModel::togglePauseResumeAudio,
                            onSkipPreviousAyah = quranViewModel::skipPreviousAyah,
                            onSkipNextAyah = quranViewModel::skipNextAyah,
                            onStopAudio = quranViewModel::stopAudio,
                            audioDownloadState = quranState.audioDownloadState,
                            onDownloadSurahAudio = quranViewModel::downloadSingleSurah,
                            onDeleteSurahAudio = quranViewModel::deleteSurahAudio,
                            onCancelAudioDownload = quranViewModel::cancelAudioDownloads
                        )
                    }
                }

                // Overlay Sub-Screen 2: Dedicated mpvRx-style Liquid Glass Studio
                AnimatedVisibility(
                    visible = isLiquidGlassStudioOpen,
                    enter = slideInHorizontally(ProMuslimMotion.intOffsetExpressive) { (it * 0.30f).toInt() } + fadeIn(tween(200)),
                    exit = slideOutHorizontally(ProMuslimMotion.intOffsetExpressive) { (it * 0.30f).toInt() } + fadeOut(tween(160)),
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    LiquidGlassStudioScreen(
                        designStyle = settings.designStyle,
                        glassConfig = settings.liquidGlassConfig,
                        onSetDesignStyle = prayerViewModel::setDesignStyle,
                        onSetFrost = prayerViewModel::setLiquidGlassFrost,
                        onSetOptics = prayerViewModel::setLiquidGlassOptics,
                        onSetSpecularEnabled = prayerViewModel::setLiquidGlassSpecularEnabled,
                        onBack = { isLiquidGlassStudioOpen = false }
                    )
                }

                // Overlay Sub-Screen 3: Qibla Compass (accessible 1-tap from Home & Settings)
                AnimatedVisibility(
                    visible = isQiblaOpen,
                    enter = slideInHorizontally(ProMuslimMotion.intOffsetExpressive) { (it * 0.28f).toInt() } + fadeIn(tween(200)),
                    exit = slideOutHorizontally(ProMuslimMotion.intOffsetExpressive) { (it * 0.28f).toInt() } + fadeOut(tween(160)),
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    val qiblaState by qiblaViewModel.uiState.collectAsStateWithLifecycle()
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        QiblaCompassScreen(
                            state = qiblaState,
                            onManualHeadingChange = qiblaViewModel::setManualHeading,
                            onBack = { isQiblaOpen = false }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Exact LastWave 3-State Morphing Bottom Dock:
 * - State 1 (Expanded, audio playing): Floating mini-player cleanly stacked above full pill nav bar.
 * - State 2 (Collapsed on scroll, audio playing): Single circular active-tab button on bottom-left
 *   sitting side-by-side with the floating mini-player in one sleek horizontal row.
 * - State 3 (Collapsed on scroll, no audio): Only the single circular active-tab button in bottom-left.
 */
@Composable
private fun LastWaveMorphingBottomDock(
    currentTab: TopLevelDestination,
    lang: AppLanguage,
    designStyle: DesignStyle,
    useFloatingNavBar: Boolean,
    isCollapsed: Boolean,
    showMiniPlayer: Boolean,
    audioState: com.example.data.audio.AudioPlaybackState,
    accountPhotoUrl: String?,
    accountDisplayName: String,
    onSelectTab: (TopLevelDestination) -> Unit,
    onExpandDock: () -> Unit,
    onOpenActiveSurah: (Int, Int) -> Unit,
    onTogglePauseResume: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onStopAudio: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    AnimatedContent(
        targetState = isCollapsed,
        transitionSpec = {
            (fadeIn(tween(210)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = ProMuslimMotion.spatialExpressive()
            )) togetherWith (fadeOut(tween(140)) + scaleOut(
                targetScale = 0.95f,
                animationSpec = tween(140)
            ))
        },
        modifier = Modifier.fillMaxWidth(),
        label = "lastWaveBottomDockMorph"
    ) { collapsed ->
        if (collapsed) {
            // Collapsed LastWave Row: [Corner Active-Tab Circle] + [Side-by-Side Mini-Player if active]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                    .widthIn(max = 480.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CollapsedActiveTabCircleButton(
                    currentTab = currentTab,
                    lang = lang,
                    designStyle = designStyle,
                    accountPhotoUrl = accountPhotoUrl,
                    accountDisplayName = accountDisplayName,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onExpandDock()
                    }
                )

                if (showMiniPlayer) {
                    QuranBackgroundMiniPlayer(
                        audioState = audioState,
                        compactMode = true,
                        onOpenActiveSurah = onOpenActiveSurah,
                        onTogglePauseResume = onTogglePauseResume,
                        onSkipPrevious = onSkipPrevious,
                        onSkipNext = onSkipNext,
                        onStop = onStopAudio,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else if (useFloatingNavBar) {
            // Expanded LastWave Stack: Mini-Player stacked cleanly above full floating pill nav bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = showMiniPlayer,
                    enter = slideInVertically(ProMuslimMotion.intOffsetExpressive) { it / 2 } + fadeIn(),
                    exit = slideOutVertically(ProMuslimMotion.intOffsetExpressive) { it / 2 } + fadeOut()
                ) {
                    QuranBackgroundMiniPlayer(
                        audioState = audioState,
                        compactMode = false,
                        onOpenActiveSurah = onOpenActiveSurah,
                        onTogglePauseResume = onTogglePauseResume,
                        onSkipPrevious = onSkipPrevious,
                        onSkipNext = onSkipNext,
                        onStop = onStopAudio
                    )
                }

                if (designStyle == DesignStyle.LIQUID_GLASS) {
                    LiquidGlassFloatingTabBar(
                        currentTab = currentTab,
                        lang = lang,
                        accountPhotoUrl = accountPhotoUrl,
                        accountDisplayName = accountDisplayName,
                        onSelectTab = onSelectTab
                    )
                } else {
                    M3ExpressiveFloatingDock(
                        currentTab = currentTab,
                        lang = lang,
                        accountPhotoUrl = accountPhotoUrl,
                        accountDisplayName = accountDisplayName,
                        onSelectTab = onSelectTab
                    )
                }
            }
        } else {
            // Expanded Docked Bar Stack: Mini-Player padded, full-width docked bar anchored at bottom edge
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = showMiniPlayer,
                    enter = slideInVertically(ProMuslimMotion.intOffsetExpressive) { it / 2 } + fadeIn(),
                    exit = slideOutVertically(ProMuslimMotion.intOffsetExpressive) { it / 2 } + fadeOut(),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    QuranBackgroundMiniPlayer(
                        audioState = audioState,
                        compactMode = false,
                        onOpenActiveSurah = onOpenActiveSurah,
                        onTogglePauseResume = onTogglePauseResume,
                        onSkipPrevious = onSkipPrevious,
                        onSkipNext = onSkipNext,
                        onStop = onStopAudio
                    )
                }

                DockedCompactNavigationBar(
                    currentTab = currentTab,
                    lang = lang,
                    accountPhotoUrl = accountPhotoUrl,
                    accountDisplayName = accountDisplayName,
                    onSelectTab = onSelectTab
                )
            }
        }
    }
}

@Composable
private fun CollapsedActiveTabCircleButton(
    currentTab: TopLevelDestination,
    lang: AppLanguage,
    designStyle: DesignStyle,
    accountPhotoUrl: String?,
    accountDisplayName: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val isLiquidGlass = designStyle == DesignStyle.LIQUID_GLASS

    val baseMod = Modifier
        .size(58.dp)
        .testTag("collapsed_nav_expand_circle")

    if (isLiquidGlass) {
        val glassTint = if (isDark) {
            cs.surfaceContainer.copy(alpha = 0.60f)
        } else {
            Color.White.copy(alpha = 0.58f)
        }
        Box(
            modifier = baseMod
                .softGlassFloatingShadow(
                    shape = CircleShape,
                    isDark = isDark,
                    blurRadius = 16.dp,
                    yOffset = 4.dp,
                    alpha = if (isDark) 0.36f else 0.14f
                )
                .liquidGlassBackdrop(
                    shape = CircleShape,
                    tintColor = glassTint,
                    isDark = isDark,
                    useLiveContentBackdrop = true,
                    blurRadius = 24.dp,
                    refractionStrength = 18.dp,
                    chromaticDispersion = 3.0.dp,
                    bezelWidth = 20.dp,
                    lensZoom = 1.06f,
                    accentRimColor = cs.primary
                )
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            NavDestinationIcon(
                dest = currentTab,
                selected = true,
                lang = lang,
                tint = if (isDark) Color.White else cs.primary,
                accountPhotoUrl = accountPhotoUrl,
                accountDisplayName = accountDisplayName,
                iconSize = 26.dp
            )
        }
    } else {
        Surface(
            onClick = onClick,
            modifier = baseMod
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = cs.primary.copy(alpha = 0.18f),
                    spotColor = cs.primary.copy(alpha = 0.22f)
                ),
            shape = CircleShape,
            color = cs.primaryContainer,
            contentColor = cs.onPrimaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                NavDestinationIcon(
                    dest = currentTab,
                    selected = true,
                    lang = lang,
                    tint = cs.onPrimaryContainer,
                    accountPhotoUrl = accountPhotoUrl,
                    accountDisplayName = accountDisplayName,
                    iconSize = 26.dp
                )
            }
        }
    }
}

/**
 * Isolated Page Slot inside HorizontalPager so each tab collects ONLY its own ViewModel state!
 * Changes on Home never recompose Qur'an, Qibla, Adhkar, or Settings.
 */
@Composable
private fun TabPageSlot(
    destination: TopLevelDestination,
    isDarkTheme: Boolean,
    prayerViewModel: PrayerViewModel,
    quranViewModel: QuranViewModel,
    qiblaViewModel: QiblaViewModel,
    adhkarViewModel: AdhkarViewModel,
    onNavigateToQuranSurah: (Int, Int) -> Unit,
    onNavigateToAmalTab: () -> Unit,
    onOpenQiblaCompass: () -> Unit,
    onOpenLiquidGlassStudio: () -> Unit,
    cloudAccountState: CloudAccountUiState? = null,
    onSignInWithGoogle: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onOpenSetupWizard: () -> Unit = {}
) {
    when (destination) {
        TopLevelDestination.PRAYER -> {
            val prayerState by prayerViewModel.uiState.collectAsStateWithLifecycle()
            PrayerDashboardScreen(
                state = prayerState,
                nowMillisFlow = prayerViewModel.nowMillisFlow,
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = { prayerViewModel.toggleDarkTheme(isDarkTheme) },
                onToggleLanguage = prayerViewModel::toggleLanguage,
                onTogglePrayerCompleted = prayerViewModel::togglePrayerCompleted,
                onSelectCity = prayerViewModel::selectLocation,
                onSelectCalculationMethod = prayerViewModel::selectCalculationMethod,
                onSelectCalendarDate = prayerViewModel::selectCalendarDate,
                onUpdateHijriOffset = prayerViewModel::updateHijriOffset,
                onDetectGpsLocation = prayerViewModel::detectGpsLocation,
                onLocationPermissionDenied = prayerViewModel::onLocationPermissionDenied,
                onCitySearchQueryChange = prayerViewModel::onCitySearchQueryChange,
                onContinueReadingQuran = onNavigateToQuranSurah,
                onOpenAmalTrackerTab = onNavigateToAmalTab,
                onOpenQiblaCompass = onOpenQiblaCompass,
                onDismissLocationPrompt = prayerViewModel::dismissEnableLocationPrompt,
                alertCallbacks = prayerViewModel.alertCallbacks,
                amalTrackerCallbacks = prayerViewModel.amalTrackerCallbacks,
                homeCustomizerCallbacks = prayerViewModel.homeCustomizerCallbacks
            )
        }

        TopLevelDestination.QURAN -> {
            val quranState by quranViewModel.uiState.collectAsStateWithLifecycle()
            QuranDirectoryScreen(
                state = quranState,
                onSearchQueryChange = quranViewModel::onSearchQueryChange,
                onSelectTab = quranViewModel::selectDirectoryTab,
                onOpenSurah = quranViewModel::openSurah,
                onToggleBookmark = quranViewModel::toggleBookmark,
                onDownloadSurahs = quranViewModel::downloadSurahs,
                onDownloadSingleSurah = quranViewModel::downloadSingleSurah,
                onCancelAudioDownloads = quranViewModel::cancelAudioDownloads,
                onDeleteSurahAudio = quranViewModel::deleteSurahAudio,
                onDeleteAllSurahAudio = quranViewModel::deleteAllSurahAudio,
                onClearAudioDownloadError = quranViewModel::clearAudioDownloadError
            )
        }

        TopLevelDestination.AMAL -> {
            val prayerState by prayerViewModel.uiState.collectAsStateWithLifecycle()
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                DailyAmalTrackerContent(
                    summary = prayerState.amalSummary,
                    isPeriodModeActive = prayerState.settings.isPeriodModeActive,
                    callbacks = prayerViewModel.amalTrackerCallbacks,
                    showHeader = true,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                )
            }
        }

        TopLevelDestination.ADHKAR -> {
            val adhkarState by adhkarViewModel.uiState.collectAsStateWithLifecycle()
            AdhkarTasbihScreen(
                state = adhkarState,
                onSelectSection = adhkarViewModel::selectSection,
                onTapTasbih = adhkarViewModel::tapTasbih,
                onResetTasbih = adhkarViewModel::resetTasbih,
                onSelectPreset = adhkarViewModel::selectPreset,
                onSelectTarget = adhkarViewModel::selectTasbihTarget,
                onSelectHapticStyle = adhkarViewModel::selectTasbihHapticStyle,
                onSelectTapSound = adhkarViewModel::selectTasbihTapSound,
                onSelectDuaCategory = adhkarViewModel::selectDuaCategory,
                onToggleFavoritesOnly = adhkarViewModel::toggleShowFavoritesOnly,
                onDuaSearchChange = adhkarViewModel::onDuaSearchChange,
                onToggleFavoriteDua = adhkarViewModel::toggleFavoriteDua,
                onIncrementDuaCounter = adhkarViewModel::incrementDuaCounter,
                onNamesSearchChange = adhkarViewModel::onNamesSearchChange
            )
        }

        TopLevelDestination.SETTINGS -> {
            val prayerState by prayerViewModel.uiState.collectAsStateWithLifecycle()
            SettingsScreen(
                state = prayerState,
                onSetLanguage = prayerViewModel::setLanguage,
                onSetUseBanglaDigits = prayerViewModel::setUseBanglaDigits,
                onSelectCity = prayerViewModel::selectLocation,
                onDetectGpsLocation = prayerViewModel::detectGpsLocation,
                onLocationPermissionDenied = prayerViewModel::onLocationPermissionDenied,
                onCitySearchQueryChange = prayerViewModel::onCitySearchQueryChange,
                onApplyBangladeshPreset = prayerViewModel::applyBangladeshPreset,
                onSelectCalculationMethod = prayerViewModel::selectCalculationMethod,
                onSelectAsrMadhab = prayerViewModel::selectAsrMadhab,
                onSelectHighLatitudeRule = prayerViewModel::selectHighLatitudeRule,
                onUpdateCustomAngles = prayerViewModel::updateCustomAngles,
                onUpdateHijriOffset = prayerViewModel::updateHijriOffset,
                onUpdateSahriWarningMinutes = prayerViewModel::updateSahriWarningMinutes,
                onUpdateForbiddenBufferMinutes = prayerViewModel::updateForbiddenBufferMinutes,
                onUpdatePrayerMinuteOffset = prayerViewModel::updatePrayerMinuteOffset,
                onResetAllMinuteOffsets = prayerViewModel::resetAllMinuteOffsets,
                onSetThemePreference = prayerViewModel::setThemePreference,
                onSetDesignStyle = prayerViewModel::setDesignStyle,
                onSetWidgetBackgroundStyle = prayerViewModel::setWidgetBackgroundStyle,
                onSetColorPalette = prayerViewModel::setColorPalette,
                onOpenLiquidGlassStudio = onOpenLiquidGlassStudio,
                onOpenQiblaCompass = onOpenQiblaCompass,
                onDismissLocationPrompt = prayerViewModel::dismissEnableLocationPrompt,
                onSetQuranCrossfadeMs = prayerViewModel::setQuranCrossfadeMs,
                onSetEnableTabSlideTransition = prayerViewModel::setEnableTabSlideTransition,
                onSetUse24HourFormat = prayerViewModel::setUse24HourFormat,
                onSetOnlyProperSalahTimes = prayerViewModel::setOnlyProperSalahTimes,
                onSetShowNaflOnHome = prayerViewModel::setShowNaflOnHome,
                onSetShowTrackerOnHome = prayerViewModel::setShowTrackerOnHome,
                onSetArabicFontSize = prayerViewModel::setArabicFontSize,
                alertCallbacks = prayerViewModel.alertCallbacks,
                amalTrackerCallbacks = prayerViewModel.amalTrackerCallbacks,
                homeCustomizerCallbacks = prayerViewModel.homeCustomizerCallbacks,
                cloudAccountState = cloudAccountState,
                onSignInWithGoogle = onSignInWithGoogle,
                onSyncNow = onSyncNow,
                onSignOut = onSignOut,
                onOpenSetupWizard = onOpenSetupWizard
            )
        }
    }
}

/**
 * Material 3 Expressive Floating Pill Dock (LastWave-inspired):
 * Sculpted tonal container with bouncy spring active accent capsule (icon + label)
 * and icon-only inactive destinations plus smooth horizontal drag-to-scrub.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun M3ExpressiveFloatingDock(
    currentTab: TopLevelDestination,
    lang: AppLanguage,
    accountPhotoUrl: String?,
    accountDisplayName: String,
    onSelectTab: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val isDark = LocalIsDarkTheme.current
    val haptics = LocalHapticFeedback.current
    val destinations = TopLevelDestination.entries
    val currentTabState by rememberUpdatedState(currentTab)
    val onSelectTabState by rememberUpdatedState(onSelectTab)

    Surface(
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .tabBarHorizontalScrub(
                tabCount = destinations.size,
                onScrubStart = { _, _, idx ->
                    val target = destinations[idx]
                    if (target != currentTabState) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTabState(target)
                    }
                },
                onScrubMove = { _, _, idx, changedTab ->
                    if (changedTab) {
                        val target = destinations[idx]
                        if (target != currentTabState) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTabState(target)
                        }
                    }
                },
                onScrubEnd = {}
            )
            .testTag("floating_expressive_nav_bar"),
        shape = RoundedCornerShape(36.dp),
        color = if (isDark) cs.surfaceContainerHighest else cs.surfaceContainerLowest,
        shadowElevation = if (isDark) 8.dp else 10.dp,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val selected = currentTab == dest
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val pillColor by animateColorAsState(
                    targetValue = if (selected) cs.primaryContainer else Color.Transparent,
                    animationSpec = motionScheme.fastEffectsSpec(),
                    label = "m3eNavPillBg_${dest.routeId}"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    animationSpec = motionScheme.fastEffectsSpec(),
                    label = "m3eNavPillContent_${dest.routeId}"
                )
                val iconScale by animateFloatAsState(
                    targetValue = when {
                        isPressed -> 0.92f
                        selected -> 1.07f
                        else -> 1f
                    },
                    animationSpec = motionScheme.fastSpatialSpec(),
                    label = "m3eNavIconScale_${dest.routeId}"
                )
                val itemCorner by animateDpAsState(
                    targetValue = if (isPressed) 14.dp else 28.dp,
                    animationSpec = motionScheme.fastSpatialSpec(),
                    label = "m3eNavCorner_${dest.routeId}"
                )

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(itemCorner))
                        .background(pillColor)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true),
                            role = Role.Tab,
                            onClick = {
                                if (!selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(dest)
                                }
                            }
                        )
                        .padding(
                            horizontal = if (selected) 14.dp else 11.dp,
                            vertical = 10.dp
                        )
                        .testTag("nav_item_${dest.routeId}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NavDestinationIcon(
                            dest = dest,
                            selected = selected,
                            lang = lang,
                            tint = contentColor,
                            accountPhotoUrl = accountPhotoUrl,
                            accountDisplayName = accountDisplayName,
                            iconSize = 21.dp,
                            modifier = Modifier.scale(iconScale)
                        )
                        AnimatedVisibility(
                            visible = selected,
                            enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()) +
                                expandHorizontally(animationSpec = motionScheme.defaultSpatialSpec()),
                            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                                shrinkHorizontally(animationSpec = motionScheme.fastSpatialSpec())
                        ) {
                            Text(
                                text = dest.label(lang),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Apple Liquid Glass (iOS 26) Floating Capsule Tab Bar:
 * Translucent palette-harmonized crystal pill with real GPU live-content blur, AGSL curved-bezel
 * refraction, Fresnel rim catchlight, and draggable optical magnifying lens pill.
 */
@Composable
private fun LiquidGlassFloatingTabBar(
    currentTab: TopLevelDestination,
    lang: AppLanguage,
    accountPhotoUrl: String?,
    accountDisplayName: String,
    onSelectTab: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val glassConfig = LocalLiquidGlassConfig.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val destinations = TopLevelDestination.entries
    val selectedIndex = destinations.indexOf(currentTab).coerceAtLeast(0)
    val currentTabState by rememberUpdatedState(currentTab)
    val onSelectTabState by rememberUpdatedState(onSelectTab)

    var isDragging by remember { mutableStateOf(false) }
    var dragLensOffsetPx by remember { mutableFloatStateOf(0f) }
    val trackPosHolder = remember { object { var originInRoot = Offset.Zero; var heightPx = 0f } }

    val capsuleShape = RoundedCornerShape(38.dp)
    val capsuleTint = if (isDark) {
        cs.surfaceContainerLow.copy(alpha = 0.56f)
    } else {
        Color.White.copy(alpha = 0.54f)
    }

    Box(
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .height(64.dp)
            .softGlassFloatingShadow(
                shape = capsuleShape,
                isDark = isDark,
                blurRadius = 18.dp,
                yOffset = 5.dp,
                alpha = if (isDark) 0.36f else 0.13f
            )
            .liquidGlassBackdrop(
                shape = capsuleShape,
                tintColor = capsuleTint,
                isDark = isDark,
                useLiveContentBackdrop = true,
                blurRadius = 26.dp,
                refractionStrength = 18.dp,
                chromaticDispersion = 3.2.dp,
                bezelWidth = 24.dp,
                lensZoom = 1.04f
            )
            .testTag("floating_expressive_nav_bar")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
                .onPlaced { coords ->
                    if (coords.isAttached) {
                        trackPosHolder.originInRoot = coords.positionInRoot()
                        trackPosHolder.heightPx = coords.size.height.toFloat()
                    }
                }
        ) {
            val trackWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val slotWidth = maxWidth / destinations.size
            val slotWidthPx = trackWidthPx / destinations.size
            val maxLensPx = (trackWidthPx - slotWidthPx).coerceAtLeast(0f)

            val springLensOffsetPx by animateFloatAsState(
                targetValue = slotWidthPx * selectedIndex,
                animationSpec = ProMuslimMotion.spatialExpressive(),
                label = "liquidGlassTabLensOffsetPx"
            )
            val dragProgress by animateFloatAsState(
                targetValue = if (isDragging) 1f else 0f,
                animationSpec = ProMuslimMotion.effectsSmooth(),
                label = "liquidGlassDragProgress"
            )
            val dragLensScale = 1f + (0.06f * dragProgress)
            val activeLensOffsetPx = if (isDragging) {
                dragLensOffsetPx.coerceIn(0f, maxLensPx)
            } else {
                springLensOffsetPx
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .tabBarHorizontalScrub(
                        tabCount = destinations.size,
                        onScrubStart = { xPx, widthPx, idx ->
                            val liveSlotPx = widthPx / destinations.size
                            val liveMaxPx = (widthPx - liveSlotPx).coerceAtLeast(0f)
                            isDragging = true
                            dragLensOffsetPx = (xPx - liveSlotPx / 2f).coerceIn(0f, liveMaxPx)
                            val target = destinations[idx]
                            if (target != currentTabState) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTabState(target)
                            }
                        },
                        onScrubMove = { xPx, widthPx, idx, changedTab ->
                            val liveSlotPx = widthPx / destinations.size
                            val liveMaxPx = (widthPx - liveSlotPx).coerceAtLeast(0f)
                            dragLensOffsetPx = (xPx - liveSlotPx / 2f).coerceIn(0f, liveMaxPx)
                            if (changedTab) {
                                val target = destinations[idx]
                                if (target != currentTabState) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTabState(target)
                                }
                            }
                        },
                        onScrubEnd = {
                            isDragging = false
                        }
                    )
            ) {
                val lensShape = RoundedCornerShape(32.dp)
                val lensTint = if (isDark) {
                    cs.primary.copy(alpha = 0.22f + (0.06f * dragProgress))
                } else {
                    Color.White.copy(alpha = 0.62f + (0.12f * dragProgress))
                }
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = activeLensOffsetPx
                            scaleX = dragLensScale
                            scaleY = dragLensScale
                        }
                        .width(slotWidth)
                        .fillMaxHeight()
                        .liquidGlassBackdrop(
                            shape = lensShape,
                            tintColor = lensTint,
                            isDark = isDark,
                            useLiveContentBackdrop = true,
                            blurRadius = 12.dp,
                            refractionStrength = (18f + 6f * dragProgress).dp,
                            chromaticDispersion = (3.0f + 1.2f * dragProgress).dp,
                            bezelWidth = 20.dp,
                            lensZoom = 1.07f + (0.06f * dragProgress),
                            accentRimColor = if (glassConfig.specularEnabled) {
                                if (isDark) Color.White else cs.primary
                            } else {
                                null
                            },
                            overridePositionInRootProvider = {
                                val scaledHalfExtraX = slotWidthPx * (dragLensScale - 1f) * 0.5f
                                val scaledHalfExtraY = trackPosHolder.heightPx * (dragLensScale - 1f) * 0.5f
                                Offset(
                                    x = trackPosHolder.originInRoot.x + activeLensOffsetPx - scaledHalfExtraX,
                                    y = trackPosHolder.originInRoot.y - scaledHalfExtraY
                                )
                            }
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    destinations.forEach { dest ->
                        val selected = currentTab == dest
                        val tint by animateColorAsState(
                            targetValue = when {
                                selected && isDark -> Color.White
                                selected -> cs.primary
                                isDark -> cs.onSurfaceVariant
                                else -> cs.onSurfaceVariant
                            },
                            animationSpec = ProMuslimMotion.effectsSmooth(),
                            label = "glassTabTint_${dest.routeId}"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.07f else 0.96f,
                            animationSpec = ProMuslimMotion.spatialFast(),
                            label = "glassTabScale_${dest.routeId}"
                        )

                        val interactionSource = remember { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(32.dp))
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(bounded = true),
                                    role = Role.Tab,
                                    onClick = {
                                        if (!selected) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectTab(dest)
                                        }
                                    }
                                )
                                .testTag("nav_item_${dest.routeId}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                NavDestinationIcon(
                                    dest = dest,
                                    selected = selected,
                                    lang = lang,
                                    tint = tint,
                                    accountPhotoUrl = accountPhotoUrl,
                                    accountDisplayName = accountDisplayName,
                                    iconSize = 21.dp,
                                    modifier = Modifier.scale(iconScale)
                                )
                                Text(
                                    text = dest.label(lang),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = tint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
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
private fun DockedCompactNavigationBar(
    currentTab: TopLevelDestination,
    lang: AppLanguage,
    accountPhotoUrl: String?,
    accountDisplayName: String,
    onSelectTab: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalDesignStyle.current
    val isDark = LocalIsDarkTheme.current
    val haptics = LocalHapticFeedback.current
    val destinations = TopLevelDestination.entries
    val currentTabState by rememberUpdatedState(currentTab)
    val onSelectTabState by rememberUpdatedState(onSelectTab)

    val isLiquidGlass = style == DesignStyle.LIQUID_GLASS
    val containerBg = if (isLiquidGlass) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val glassMod = if (isLiquidGlass) {
        val barTint = if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.56f)
        } else {
            Color.White.copy(alpha = 0.64f)
        }
        Modifier.liquidGlassBackdrop(
            shape = RectangleShape,
            tintColor = barTint,
            isDark = isDark,
            useLiveContentBackdrop = true,
            blurRadius = 24.dp,
            refractionStrength = 10.dp,
            chromaticDispersion = 2.0.dp,
            bezelWidth = 14.dp,
            lensZoom = 1.02f
        )
    } else {
        Modifier
    }

    NavigationBar(
        modifier = modifier
            .then(glassMod)
            .tabBarHorizontalScrub(
                tabCount = destinations.size,
                onScrubStart = { _, _, idx ->
                    val target = destinations[idx]
                    if (target != currentTabState) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTabState(target)
                    }
                },
                onScrubMove = { _, _, idx, changedTab ->
                    if (changedTab) {
                        val target = destinations[idx]
                        if (target != currentTabState) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTabState(target)
                        }
                    }
                },
                onScrubEnd = {}
            )
            .testTag("docked_nav_bar"),
        containerColor = containerBg,
        tonalElevation = 0.dp
    ) {
        destinations.forEach { dest ->
            val selected = currentTab == dest
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(dest) },
                icon = {
                    NavDestinationIcon(
                        dest = dest,
                        selected = selected,
                        lang = lang,
                        tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        accountPhotoUrl = accountPhotoUrl,
                        accountDisplayName = accountDisplayName,
                        iconSize = 23.dp
                    )
                },
                label = {
                    Text(
                        text = dest.label(lang),
                        maxLines = 1,
                        softWrap = false
                    )
                },
                modifier = Modifier.testTag("nav_item_${dest.routeId}")
            )
        }
    }
}

@Composable
private fun NavDestinationIcon(
    dest: TopLevelDestination,
    selected: Boolean,
    lang: AppLanguage,
    tint: Color,
    accountPhotoUrl: String?,
    accountDisplayName: String,
    iconSize: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    if (dest == TopLevelDestination.SETTINGS && !accountPhotoUrl.isNullOrBlank()) {
        GoogleUserAvatar(
            photoUrl = accountPhotoUrl,
            displayName = accountDisplayName,
            size = iconSize + 2.dp,
            contentDescription = dest.label(lang),
            borderColor = if (selected) MaterialTheme.colorScheme.primary else tint.copy(alpha = 0.45f),
            borderWidth = if (selected) 1.6.dp else 1.dp,
            fallbackIcon = if (selected) dest.selectedIcon else dest.unselectedIcon,
            contentColor = tint,
            modifier = modifier.testTag("settings_tab_google_avatar")
        )
    } else {
        Icon(
            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = dest.label(lang),
            tint = tint,
            modifier = modifier.size(iconSize)
        )
    }
}

private fun Modifier.tabBarHorizontalScrub(
    tabCount: Int,
    onScrubStart: (xPx: Float, widthPx: Float, tabIndex: Int) -> Unit,
    onScrubMove: (xPx: Float, widthPx: Float, tabIndex: Int, changedTab: Boolean) -> Unit,
    onScrubEnd: () -> Unit
): Modifier = pointerInput(tabCount) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val slopChange = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
            change.consume()
        }
        if (slopChange != null) {
            val widthPx = size.width.toFloat().coerceAtLeast(1f)
            val startX = slopChange.position.x.coerceIn(0f, widthPx)
            var lastIdx = ((startX / widthPx) * tabCount).toInt().coerceIn(0, tabCount - 1)
            onScrubStart(startX, widthPx, lastIdx)

            try {
                horizontalDrag(slopChange.id) { dragChange ->
                    dragChange.consume()
                    val curWidth = size.width.toFloat().coerceAtLeast(1f)
                    val curX = dragChange.position.x.coerceIn(0f, curWidth)
                    val idx = ((curX / curWidth) * tabCount).toInt().coerceIn(0, tabCount - 1)
                    val changed = idx != lastIdx
                    lastIdx = idx
                    onScrubMove(curX, curWidth, idx, changed)
                }
            } finally {
                onScrubEnd()
            }
        }
    }
}
