package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.SplashThemeCache
import com.example.data.local.entities.DeckEntity
import com.example.domain.study.StudySessionEngine
import com.example.notification.DailyNotificationScheduler
import com.example.ui.components.ForgeFloatingBottomNav
import com.example.ui.components.ForgeNavigationRail
import com.example.ui.components.ForgePredictiveBackContainer
import com.example.ui.components.QuizForgeLaunchOverlay
import com.example.ui.screens.DeckDetailScreen
import com.example.ui.screens.DecksScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RandomModeScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StationSessionScreen
import com.example.ui.screens.StationsHubScreen
import com.example.ui.screens.StudySessionScreen
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.ForgeThemeCustomization
import com.example.ui.theme.ForgeWidthClass
import com.example.ui.theme.LocalBottomBarClearance
import com.example.ui.theme.LocalForgeWidthClass
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.QuizForgeTheme
import com.example.ui.util.AppIconManager
import com.example.ui.util.SoundEffects
import com.example.ui.viewmodels.AppTab
import com.example.ui.viewmodels.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        SoundEffects.init(this)
        enableEdgeToEdge()
        val initialSplashTheme = SplashThemeCache.read(applicationContext)
        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            val gradientTheme by viewModel.gradientTheme.collectAsState()
            val oledBlackMode by viewModel.oledBlackMode.collectAsState()
            val cardContrastLevel by viewModel.cardContrastLevel.collectAsState()
            val useCustomTheme by viewModel.useCustomTheme.collectAsState()
            val customPrimaryHex by viewModel.customPrimaryHex.collectAsState()
            val customSecondaryHex by viewModel.customSecondaryHex.collectAsState()
            val studyTextScale by viewModel.studyTextScale.collectAsState()
            val logoFontPreset by viewModel.logoFontPreset.collectAsState()

            // Dynamically adjust status bar and navigation bar contrast to match theme
            DisposableEffect(isDarkMode) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkMode) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDarkMode) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
                onDispose {}
            }

            // Request Notification Permission on Android 13+ (API 33+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                    onResult = { isGranted ->
                        if (isGranted) {
                            DailyNotificationScheduler.scheduleDailyReminders(this@MainActivity)
                        }
                    }
                )
                LaunchedEffect(Unit) {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!hasPermission) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            var showLaunchOverlay by rememberSaveable { mutableStateOf(true) }

            QuizForgeTheme(
                darkTheme = isDarkMode,
                gradientTheme = gradientTheme,
                customization = ForgeThemeCustomization(
                    oledBlackMode = oledBlackMode,
                    cardContrastLevel = cardContrastLevel,
                    useCustomTheme = useCustomTheme,
                    customStartHex = customPrimaryHex,
                    customEndHex = customSecondaryHex
                ),
                studyTextScale = studyTextScale
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    QuizForgeAppShell(viewModel = viewModel)
                    QuizForgeLaunchOverlay(
                        visible = showLaunchOverlay,
                        logoFontPreset = logoFontPreset,
                        cachedSplashTheme = initialSplashTheme,
                        onFinished = { showLaunchOverlay = false }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkAutoResumeOnForeground()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            viewModel.flushActiveSessionSnapshot()
            AppIconManager.syncLauncherIcon(
                context = application,
                theme = AppIconManager.effectiveThemeForIcon(viewModel.appSettings)
            )
        }
    }
}

sealed interface AppNavDestination {
    val saveableKey: String

    data class Study(val engine: StudySessionEngine) : AppNavDestination {
        override val saveableKey: String = "study_${System.identityHashCode(engine)}"
    }

    data class StationSession(val caseId: String) : AppNavDestination {
        override val saveableKey: String = "station_session_$caseId"
    }

    data object Settings : AppNavDestination {
        override val saveableKey: String = "settings"
    }

    data class DeckDetail(val deck: DeckEntity) : AppNavDestination {
        override val saveableKey: String = "deck_${deck.id}"
    }

    data class Tab(val tab: AppTab) : AppNavDestination {
        override val saveableKey: String = "tab_${tab.name}"
    }
}

@Composable
fun QuizForgeAppShell(viewModel: MainViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val activeStudyEngine by viewModel.activeStudyEngine.collectAsState()
    val activeStationSession by viewModel.activeStationSession.collectAsState()
    val isShowingSettings by viewModel.isShowingSettings.collectAsState()
    val selectedDeck by viewModel.selectedDeck.collectAsState()
    val selectedFolder by viewModel.selectedFolder.collectAsState()

    val reducedMotion = LocalReducedMotion.current
    val palette = ForgeTheme.palette
    val scrollToTopTriggers = remember { mutableStateMapOf<AppTab, Int>() }
    val saveableStateHolder = rememberSaveableStateHolder()

    val canGoBack = activeStudyEngine != null ||
            activeStationSession != null ||
            isShowingSettings ||
            selectedDeck != null ||
            selectedFolder != null ||
            currentTab != AppTab.HOME

    // Exact priority stack (Study / Station Session / Settings -> Deck Detail -> Folder -> Tab Root -> Home)
    val handleBack = {
        when {
            activeStudyEngine != null -> viewModel.requestExitStudySession()
            activeStationSession != null -> viewModel.requestExitStationSession()
            isShowingSettings -> viewModel.closeSettings()
            selectedDeck != null -> viewModel.closeDeckDetail()
            selectedFolder != null -> viewModel.closeFolderDetail()
            currentTab != AppTab.HOME -> viewModel.selectTab(AppTab.HOME)
        }
    }

    // Snapshot active destination cleanly for AnimatedContent transitions
    // Note: Folder navigation now lives inside the Library tab (DecksScreen) so bottom nav stays visible
    val activeNavDestination: AppNavDestination = remember(
        activeStudyEngine,
        activeStationSession,
        isShowingSettings,
        selectedDeck,
        currentTab
    ) {
        when {
            activeStudyEngine != null -> AppNavDestination.Study(activeStudyEngine!!)
            activeStationSession != null -> AppNavDestination.StationSession(activeStationSession!!.stationWithConcepts.station.caseId)
            isShowingSettings -> AppNavDestination.Settings
            selectedDeck != null -> AppNavDestination.DeckDetail(selectedDeck!!)
            else -> AppNavDestination.Tab(currentTab)
        }
    }

    val showNav = activeStudyEngine == null &&
            activeStationSession == null &&
            !isShowingSettings &&
            selectedDeck == null

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        val widthClass = ForgeWidthClass.fromWidth(maxWidth)
        val isCompact = widthClass == ForgeWidthClass.COMPACT
        val bottomClearance = if (isCompact && showNav) 98.dp else 20.dp

        CompositionLocalProvider(
            LocalForgeWidthClass provides widthClass,
            LocalBottomBarClearance provides bottomClearance
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (!isCompact) {
                    AnimatedVisibility(
                        visible = showNav,
                        enter = if (reducedMotion) {
                            fadeIn(ForgeMotion.reducedMotionTween())
                        } else {
                            slideInHorizontally(
                                animationSpec = tween(
                                    ForgeMotion.DurationMedium,
                                    easing = ForgeMotion.EasingStandard
                                )
                            ) { -it } + fadeIn(tween(ForgeMotion.DurationMedium))
                        },
                        exit = if (reducedMotion) {
                            fadeOut(ForgeMotion.reducedMotionTween())
                        } else {
                            slideOutHorizontally(
                                animationSpec = tween(
                                    ForgeMotion.DurationFast,
                                    easing = ForgeMotion.EasingStandard
                                )
                            ) { -it } + fadeOut(tween(ForgeMotion.DurationFast))
                        }
                    ) {
                        ForgeNavigationRail(
                            selectedTab = currentTab,
                            onSelectTab = { viewModel.selectTab(it) },
                            onTabReselected = { tab ->
                                scrollToTopTriggers[tab] = (scrollToTopTriggers[tab] ?: 0) + 1
                            }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    ForgePredictiveBackContainer(
                        enabled = canGoBack,
                        onBack = handleBack,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        AnimatedContent(
                            targetState = activeNavDestination,
                            contentKey = { it.saveableKey },
                            transitionSpec = {
                                if (reducedMotion) {
                                    fadeIn(ForgeMotion.reducedMotionTween()) togetherWith
                                        fadeOut(ForgeMotion.reducedMotionTween())
                                } else when {
                                    // Launch Study or Station Session: scale up + fade over dimmed underlying view
                                    ((targetState is AppNavDestination.Study && initialState !is AppNavDestination.Study) ||
                                        (targetState is AppNavDestination.StationSession && initialState !is AppNavDestination.StationSession)) -> {
                                        val enter = scaleIn(
                                            initialScale = 0.90f,
                                            animationSpec = ForgeMotion.snappySpring()
                                        ) + fadeIn(
                                            tween(
                                                ForgeMotion.DurationMedium,
                                                easing = ForgeMotion.EasingDecelerate
                                            )
                                        )
                                        val exit = scaleOut(
                                            targetScale = 0.95f,
                                            animationSpec = tween(
                                                ForgeMotion.DurationMedium,
                                                easing = ForgeMotion.EasingStandard
                                            )
                                        ) + fadeOut(tween(ForgeMotion.DurationMedium))
                                        (enter togetherWith exit).apply { targetContentZIndex = 2f }
                                    }

                                    // Exit Study or Station Session: reverse scale down + fade
                                    ((initialState is AppNavDestination.Study && targetState !is AppNavDestination.Study) ||
                                        (initialState is AppNavDestination.StationSession && targetState !is AppNavDestination.StationSession)) -> {
                                        val enter = scaleIn(
                                            initialScale = 0.95f,
                                            animationSpec = tween(
                                                ForgeMotion.DurationMedium,
                                                easing = ForgeMotion.EasingStandard
                                            )
                                        ) + fadeIn(tween(ForgeMotion.DurationMedium))
                                        val exit = scaleOut(
                                            targetScale = 0.90f,
                                            animationSpec = tween(
                                                ForgeMotion.DurationMedium,
                                                easing = ForgeMotion.EasingAccelerate
                                            )
                                        ) + fadeOut(tween(ForgeMotion.DurationFast))
                                        (enter togetherWith exit).apply { targetContentZIndex = -1f }
                                    }

                                    // Tab -> Tab: direction-aware subtle horizontal slide + crossfade
                                    initialState is AppNavDestination.Tab && targetState is AppNavDestination.Tab -> {
                                        val forward =
                                            (targetState as AppNavDestination.Tab).tab.ordinal >
                                                (initialState as AppNavDestination.Tab).tab.ordinal
                                        val dir = if (forward) 1 else -1
                                        val enter = slideInHorizontally(
                                            animationSpec = tween(
                                                ForgeMotion.DurationMedium,
                                                easing = ForgeMotion.EasingStandard
                                            )
                                        ) { (it * 0.08f * dir).toInt() } + fadeIn(
                                            tween(ForgeMotion.DurationMedium, easing = ForgeMotion.EasingStandard)
                                        )
                                        val exit = slideOutHorizontally(
                                            animationSpec = tween(
                                                ForgeMotion.DurationFast,
                                                easing = ForgeMotion.EasingStandard
                                            )
                                        ) { (-it * 0.06f * dir).toInt() } + fadeOut(
                                            tween(ForgeMotion.DurationFast, easing = ForgeMotion.EasingStandard)
                                        )
                                        enter togetherWith exit
                                    }

                                    // Returning from Detail / Settings back to a Tab (pop with underlying parallax)
                                    targetState is AppNavDestination.Tab && initialState !is AppNavDestination.Tab -> {
                                        val enter = slideInHorizontally(
                                            animationSpec = tween(
                                                ForgeMotion.DurationMedium,
                                                easing = ForgeMotion.EasingStandard
                                            )
                                        ) { -it / 7 } + fadeIn(tween(ForgeMotion.DurationMedium))
                                        val exit = slideOutHorizontally(
                                            animationSpec = tween(
                                                ForgeMotion.DurationMedium,
                                                easing = ForgeMotion.EasingStandard
                                            )
                                        ) { it / 3 } + fadeOut(tween(ForgeMotion.DurationFast))
                                        (enter togetherWith exit).apply { targetContentZIndex = -1f }
                                    }

                                    // Entering Detail / Settings (push with underlying parallax)
                                    else -> {
                                        val enter = slideInHorizontally(
                                            animationSpec = tween(
                                                ForgeMotion.DurationMedium,
                                                easing = ForgeMotion.EasingStandard
                                            )
                                        ) { it / 3 } + fadeIn(tween(ForgeMotion.DurationMedium))
                                        val exit = slideOutHorizontally(
                                            animationSpec = tween(
                                                ForgeMotion.DurationMedium,
                                                easing = ForgeMotion.EasingStandard
                                            )
                                        ) { -it / 7 } + fadeOut(tween(ForgeMotion.DurationFast))
                                        (enter togetherWith exit).apply { targetContentZIndex = 1f }
                                    }
                                }
                            },
                            label = "ScreenTransition"
                        ) { destination ->
                            saveableStateHolder.SaveableStateProvider(key = destination.saveableKey) {
                                when (destination) {
                                    is AppNavDestination.Study -> {
                                        StudySessionScreen(
                                            engine = destination.engine,
                                            viewModel = viewModel
                                        )
                                    }
                                    is AppNavDestination.StationSession -> {
                                        StationSessionScreen(viewModel = viewModel)
                                    }
                                    is AppNavDestination.Settings -> {
                                        SettingsScreen(
                                            viewModel = viewModel,
                                            onBack = { viewModel.closeSettings() }
                                        )
                                    }
                                    is AppNavDestination.DeckDetail -> {
                                        DeckDetailScreen(
                                            deck = destination.deck,
                                            viewModel = viewModel,
                                            onBack = { viewModel.closeDeckDetail() }
                                        )
                                    }
                                    is AppNavDestination.Tab -> {
                                        when (destination.tab) {
                                            AppTab.HOME -> HomeScreen(
                                                viewModel = viewModel,
                                                scrollToTopTrigger = scrollToTopTriggers[AppTab.HOME] ?: 0
                                            )
                                            AppTab.DECKS -> DecksScreen(
                                                viewModel = viewModel,
                                                scrollToTopTrigger = scrollToTopTriggers[AppTab.DECKS] ?: 0
                                            )
                                            AppTab.STATIONS -> StationsHubScreen(
                                                viewModel = viewModel,
                                                scrollToTopTrigger = scrollToTopTriggers[AppTab.STATIONS] ?: 0,
                                                showBackButton = false,
                                                onBack = { viewModel.selectTab(AppTab.HOME) }
                                            )
                                            AppTab.RANDOM -> RandomModeScreen(
                                                viewModel = viewModel,
                                                scrollToTopTrigger = scrollToTopTriggers[AppTab.RANDOM] ?: 0
                                            )
                                            AppTab.SEARCH -> SearchScreen(
                                                viewModel = viewModel,
                                                onOpenDeck = { viewModel.openDeckDetail(it) },
                                                onOpenFolder = { viewModel.openFolderDetail(it) },
                                                scrollToTopTrigger = scrollToTopTriggers[AppTab.SEARCH] ?: 0
                                            )
                                            AppTab.PROFILE -> ProfileScreen(
                                                viewModel = viewModel,
                                                scrollToTopTrigger = scrollToTopTriggers[AppTab.PROFILE] ?: 0
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isCompact) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showNav,
                            modifier = Modifier.align(Alignment.BottomCenter),
                            enter = if (reducedMotion) {
                                fadeIn(ForgeMotion.reducedMotionTween())
                            } else {
                                slideInVertically(
                                    animationSpec = ForgeMotion.snappySpring()
                                ) { it + 64 } + fadeIn(tween(ForgeMotion.DurationMedium))
                            },
                            exit = if (reducedMotion) {
                                fadeOut(ForgeMotion.reducedMotionTween())
                            } else {
                                slideOutVertically(
                                    animationSpec = tween(
                                        ForgeMotion.DurationFast,
                                        easing = ForgeMotion.EasingAccelerate
                                    )
                                ) { it + 64 } + fadeOut(tween(ForgeMotion.DurationFast))
                            }
                        ) {
                            ForgeFloatingBottomNav(
                                selectedTab = currentTab,
                                onSelectTab = { viewModel.selectTab(it) },
                                onTabReselected = { tab ->
                                    scrollToTopTriggers[tab] = (scrollToTopTriggers[tab] ?: 0) + 1
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
