package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.filled.Timer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.ui.components.BackupTransferSection
import com.example.ui.components.CustomThemePickerDialog
import com.example.ui.components.EditUserNameDialog
import com.example.ui.components.ForgeElevatedCard
import com.example.ui.components.ForgeErrorBoundary
import com.example.ui.components.ForgeFilterChip
import com.example.ui.components.ForgeIconButton
import com.example.ui.components.ForgePredictiveBackContainer
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.components.ForgeSecondaryButton
import com.example.ui.components.ForgeSlider
import com.example.ui.components.ForgeSwitch
import com.example.ui.components.ForgeTappableCard
import com.example.ui.theme.AppGradientTheme
import com.example.ui.theme.CardContrastLevel
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.ForgeThemeCustomization
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LogoFontPreset
import com.example.ui.theme.StudyTextScale
import com.example.ui.theme.deriveForgePalette
import com.example.ui.theme.forgeStaggeredEntrance
import com.example.ui.util.CorrectSoundPreset
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class SettingsSubScreen {
    MAIN,
    UPLOAD_INSTRUCTIONS,
    STATION_PROMPT,
    ERROR_LOG
}

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSubScreen by rememberSaveable { mutableStateOf(SettingsSubScreen.MAIN) }
    var showEditNameDialog by rememberSaveable { mutableStateOf(false) }
    var showCustomThemeDialog by rememberSaveable { mutableStateOf(false) }
    var pendingExportAllCsv by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val chimeVolume by viewModel.chimeVolume.collectAsState()
    val correctSoundPreset by viewModel.correctSoundPreset.collectAsState()
    val currentGradientTheme by viewModel.gradientTheme.collectAsState()
    val oledBlackMode by viewModel.oledBlackMode.collectAsState()
    val cardContrastLevel by viewModel.cardContrastLevel.collectAsState()
    val studyTextScale by viewModel.studyTextScale.collectAsState()
    val useCustomTheme by viewModel.useCustomTheme.collectAsState()
    val customPrimaryHex by viewModel.customPrimaryHex.collectAsState()
    val customSecondaryHex by viewModel.customSecondaryHex.collectAsState()
    val rolloverHour by viewModel.rolloverHour.collectAsState()
    val dailyNewLimit by viewModel.dailyNewLimit.collectAsState()
    val dailyReviewLimit by viewModel.dailyReviewLimit.collectAsState()
    val leechThreshold by viewModel.leechThreshold.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val remindersEnabled by viewModel.remindersEnabled.collectAsState()
    val slotMorningEnabled by viewModel.slotMorningEnabled.collectAsState()
    val slotAfternoonEnabled by viewModel.slotAfternoonEnabled.collectAsState()
    val slotEveningEnabled by viewModel.slotEveningEnabled.collectAsState()
    val defaultRoundSize by viewModel.defaultRoundSize.collectAsState()
    val defaultDueOnly by viewModel.defaultDueOnly.collectAsState()
    val defaultDirectMode by viewModel.defaultDirectMode.collectAsState()
    val allCardsWithOptions by viewModel.allCardsWithOptions.collectAsState()
    val logoFontPreset by viewModel.logoFontPreset.collectAsState()
    val stationPassThreshold by viewModel.stationPassThreshold.collectAsState()
    val stationBorderlineThreshold by viewModel.stationBorderlineThreshold.collectAsState()
    val stationDifficultyOverride by viewModel.stationDifficultyOverride.collectAsState()

    val exportAllCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val csv = pendingExportAllCsv
        pendingExportAllCsv = null
        if (uri != null && csv != null) {
            coroutineScope.launch {
                val ok = viewModel.writeCsvToUri(uri, csv)
                Toast.makeText(
                    context,
                    if (ok) "Exported QuizForge library CSV" else "Could not write CSV file",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing
    val reducedMotion = LocalReducedMotion.current

    var speakerPulseTrigger by remember { mutableIntStateOf(0) }
    val speakerScale = remember { Animatable(1f) }
    val speakerHaloAlpha = remember { Animatable(0f) }

    LaunchedEffect(speakerPulseTrigger) {
        if (speakerPulseTrigger > 0 && !reducedMotion) {
            speakerScale.snapTo(1f)
            speakerHaloAlpha.snapTo(0.8f)
            speakerScale.animateTo(1.26f, animationSpec = tween(140))
            speakerScale.animateTo(1f, animationSpec = ForgeMotion.bouncySpring())
            speakerHaloAlpha.animateTo(0f, animationSpec = tween(260))
        }
    }

    var isOfflineExpanded by rememberSaveable { mutableStateOf(true) }
    var isFsrsExpanded by rememberSaveable { mutableStateOf(false) }
    var isAboutExpanded by rememberSaveable { mutableStateOf(false) }

    ForgeErrorBoundary(
        errorMessage = null,
        onBack = onBack,
        screenTag = "settings"
    ) {
    AnimatedContent(
        targetState = activeSubScreen,
        modifier = modifier.fillMaxSize(),
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(ForgeMotion.reducedMotionTween()) togetherWith
                    fadeOut(ForgeMotion.reducedMotionTween())
            } else if (targetState != SettingsSubScreen.MAIN) {
                val enter = slideInHorizontally(
                    animationSpec = tween(ForgeMotion.DurationMedium, easing = ForgeMotion.EasingStandard)
                ) { it / 3 } + fadeIn(tween(ForgeMotion.DurationMedium))
                val exit = slideOutHorizontally(
                    animationSpec = tween(ForgeMotion.DurationMedium, easing = ForgeMotion.EasingStandard)
                ) { -it / 6 } + fadeOut(tween(ForgeMotion.DurationFast))
                (enter togetherWith exit).apply { targetContentZIndex = 1f }
            } else {
                val enter = slideInHorizontally(
                    animationSpec = tween(ForgeMotion.DurationMedium, easing = ForgeMotion.EasingStandard)
                ) { -it / 6 } + fadeIn(tween(ForgeMotion.DurationMedium))
                val exit = slideOutHorizontally(
                    animationSpec = tween(ForgeMotion.DurationMedium, easing = ForgeMotion.EasingStandard)
                ) { it / 3 } + fadeOut(tween(ForgeMotion.DurationFast))
                (enter togetherWith exit).apply { targetContentZIndex = -1f }
            }
        },
        label = "SettingsSubScreenTransition"
    ) { subScreen ->
        when (subScreen) {
            SettingsSubScreen.UPLOAD_INSTRUCTIONS -> {
                ForgePredictiveBackContainer(
                    enabled = true,
                    onBack = { activeSubScreen = SettingsSubScreen.MAIN }
                ) {
                    UploadInstructionsScreen(onBack = { activeSubScreen = SettingsSubScreen.MAIN })
                }
            }
            SettingsSubScreen.STATION_PROMPT -> {
                ForgePredictiveBackContainer(
                    enabled = true,
                    onBack = { activeSubScreen = SettingsSubScreen.MAIN }
                ) {
                    StationPromptScreen(onBack = { activeSubScreen = SettingsSubScreen.MAIN })
                }
            }
            SettingsSubScreen.ERROR_LOG -> {
                ForgePredictiveBackContainer(
                    enabled = true,
                    onBack = { activeSubScreen = SettingsSubScreen.MAIN }
                ) {
                    ErrorLogScreen(onBack = { activeSubScreen = SettingsSubScreen.MAIN })
                }
            }
            SettingsSubScreen.MAIN -> {
            ForgeScreenBackground(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .displayCutoutPadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .padding(horizontal = spacing.lg, vertical = spacing.md)
                    ) {
                        // Top Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ForgeIconButton(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                onClick = onBack,
                                containerColor = palette.surfaceRaised,
                                contentColor = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.width(spacing.sm))
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(spacing.lg))

                        // 0. PROFILE
                        SettingsGroupHeader(
                            title = "Profile",
                            icon = Icons.Default.Person,
                            badgeBackground = palette.primaryContainer,
                            badgeTint = palette.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        ForgeTappableCard(
                            onClick = { showEditNameDialog = true },
                            elevationLevel = ForgeElevationLevel.LEVEL_1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .forgeStaggeredEntrance(index = 0),
                            testTag = "edit_name_setting_item"
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = spacing.md, vertical = 14.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = palette.onPrimaryContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(spacing.sm))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Display Name",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = userName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("settings_display_name_value")
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(spacing.xs))
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Display Name",
                                    tint = palette.textTertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.lg))

                        // 1. APPEARANCE
                        SettingsGroupHeader(
                            title = "Appearance",
                            icon = Icons.Default.Tune,
                            badgeBackground = palette.primaryContainer,
                            badgeTint = palette.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        ForgeElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .forgeStaggeredEntrance(index = 0),
                            elevationLevel = ForgeElevationLevel.LEVEL_1
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.md, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isDarkMode) palette.primaryContainer else palette.xpGoldContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AnimatedContent(
                                                targetState = isDarkMode,
                                                transitionSpec = {
                                                    if (reducedMotion) {
                                                        fadeIn(ForgeMotion.reducedMotionTween()) togetherWith
                                                            fadeOut(ForgeMotion.reducedMotionTween())
                                                    } else {
                                                        (scaleIn(ForgeMotion.bouncySpring(), initialScale = 0.65f) + fadeIn()) togetherWith
                                                            (scaleOut(targetScale = 0.65f) + fadeOut())
                                                    }
                                                },
                                                label = "DarkLightIconSwap"
                                            ) { dark ->
                                                Icon(
                                                    imageVector = if (dark) Icons.Default.DarkMode else Icons.Default.LightMode,
                                                    contentDescription = null,
                                                    tint = if (dark) palette.onPrimaryContainer else palette.xpGold,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(spacing.sm))
                                        Column {
                                            Text(
                                                text = "Dark Theme",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = when {
                                                    isDarkMode && oledBlackMode -> "Pure OLED black palette"
                                                    isDarkMode -> "Slate-plum dark palette"
                                                    else -> "Tinted daylight palette"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }
                                    ForgeSwitch(
                                        checked = isDarkMode,
                                        onCheckedChange = { viewModel.toggleDarkMode(it) },
                                        modifier = Modifier.testTag("dark_mode_switch")
                                    )
                                }

                                HorizontalDivider(color = palette.outlineSubtle)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (isDarkMode) 1f else 0.55f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "OLED Pure Black",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = if (isDarkMode) "True #000000 canvas for dark mode" else "Enable Dark Theme to use pure black",
                                            style = ForgeTheme.extendedTypography.caption,
                                            color = palette.textSecondary
                                        )
                                    }
                                    ForgeSwitch(
                                        checked = oledBlackMode,
                                        enabled = isDarkMode,
                                        onCheckedChange = { viewModel.setOledBlackMode(it) },
                                        modifier = Modifier.testTag("oled_black_switch")
                                    )
                                }

                                HorizontalDivider(color = palette.outlineSubtle)

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Card Surface Contrast",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CardContrastLevel.entries.forEach { level ->
                                            ForgeFilterChip(
                                                text = level.label,
                                                selected = cardContrastLevel == level,
                                                onClick = { viewModel.setCardContrastLevel(level) },
                                                modifier = Modifier.weight(1f),
                                                testTag = "card_contrast_${level.id}"
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = palette.outlineSubtle)

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Study Reading Size",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StudyTextScale.entries.forEach { scale ->
                                            ForgeFilterChip(
                                                text = scale.label,
                                                selected = studyTextScale == scale,
                                                onClick = { viewModel.setStudyTextScale(scale) },
                                                modifier = Modifier.weight(1f),
                                                testTag = "study_text_scale_${scale.id}"
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.surfaceTinted,
                                        border = BorderStroke(1.dp, palette.outlineSubtle),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("study_text_scale_preview")
                                    ) {
                                        Text(
                                            text = "Sample stem: Which first-line therapy lowers preload in acute pulmonary edema?",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = (14.5f * studyTextScale.multiplier).sp,
                                                lineHeight = (20.5f * studyTextScale.multiplier).sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = palette.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }

                                HorizontalDivider(color = palette.outlineSubtle)

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "QUIZFORGE Logo Font",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.surfaceTinted,
                                        border = BorderStroke(1.dp, palette.outlineSubtle),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_logo_font_preview")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "QUIZFORGE",
                                                maxLines = 1,
                                                softWrap = false,
                                                style = TextStyle(
                                                    fontFamily = logoFontPreset.fontFamily,
                                                    fontSize = 20.sp,
                                                    letterSpacing = logoFontPreset.letterSpacingEm.em,
                                                    brush = palette.textGradientBrush
                                                )
                                            )
                                            Text(
                                                text = logoFontPreset.styleTag,
                                                style = ForgeTheme.extendedTypography.caption,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        LogoFontPreset.entries.forEach { preset ->
                                            ForgeFilterChip(
                                                text = preset.label,
                                                selected = logoFontPreset == preset,
                                                onClick = { viewModel.setLogoFontPreset(preset) },
                                                testTag = "logo_font_${preset.id}"
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.lg))

                        // 2. GRADIENT
                        SettingsGroupHeader(
                            title = "Gradient & Custom Theme",
                            icon = Icons.Default.Palette,
                            badgeBackground = palette.streakFlameContainer,
                            badgeTint = palette.streakFlame
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val useTwoColumns = maxWidth >= 560.dp
                            val themes = AppGradientTheme.entries
                            if (useTwoColumns) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    themes.chunked(2).forEachIndexed { rowIdx, rowThemes ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            rowThemes.forEachIndexed { colIdx, option ->
                                                GradientThemeCard(
                                                    themeOption = option,
                                                    isDarkMode = isDarkMode,
                                                    isSelected = !useCustomTheme && currentGradientTheme == option,
                                                    onClick = {
                                                        viewModel.setCustomTheme(false)
                                                        viewModel.setGradientTheme(option)
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .forgeStaggeredEntrance(index = rowIdx * 2 + colIdx + 1)
                                                )
                                            }
                                            if (rowThemes.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    themes.forEachIndexed { idx, option ->
                                        GradientThemeCard(
                                            themeOption = option,
                                            isDarkMode = isDarkMode,
                                            isSelected = !useCustomTheme && currentGradientTheme == option,
                                            onClick = {
                                                viewModel.setCustomTheme(false)
                                                viewModel.setGradientTheme(option)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .forgeStaggeredEntrance(index = idx + 1)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        CustomThemeLauncherCard(
                            useCustomTheme = useCustomTheme,
                            primaryHex = customPrimaryHex,
                            secondaryHex = customSecondaryHex,
                            baseTheme = currentGradientTheme,
                            isDarkMode = isDarkMode,
                            onClick = { showCustomThemeDialog = true }
                        )

                        Spacer(modifier = Modifier.height(spacing.lg))

                        // 3. SOUND
                        SettingsGroupHeader(
                            title = "Sound",
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            badgeBackground = palette.correctContainer,
                            badgeTint = palette.correct
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        ForgeElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .forgeStaggeredEntrance(index = 5),
                            elevationLevel = ForgeElevationLevel.LEVEL_1
                        ) {
                            Column(modifier = Modifier.padding(spacing.md)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(42.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (speakerHaloAlpha.value > 0.01f) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .border(
                                                            width = 2.dp,
                                                            color = palette.correct.copy(alpha = speakerHaloAlpha.value),
                                                            shape = RoundedCornerShape(12.dp)
                                                        )
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .graphicsLayer {
                                                        scaleX = speakerScale.value
                                                        scaleY = speakerScale.value
                                                    }
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(palette.correctContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = null,
                                                    tint = palette.correct,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(spacing.sm))
                                        Column {
                                            Text(
                                                text = "Chime Volume",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.textPrimary
                                            )
                                            val percent = (chimeVolume * 100f).roundToInt()
                                            Text(
                                                text = if (percent == 0) "Muted" else "$percent% • Scales with device volume keys",
                                                style = ForgeTheme.extendedTypography.caption,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(spacing.xs))

                                    ForgeSecondaryButton(
                                        text = "Test",
                                        icon = Icons.Default.PlayArrow,
                                        onClick = {
                                            speakerPulseTrigger++
                                            viewModel.playTestChime()
                                        },
                                        testTag = "test_chime_button"
                                    )
                                }

                                Spacer(modifier = Modifier.height(spacing.sm))

                                ForgeSlider(
                                    value = chimeVolume,
                                    onValueChange = { viewModel.setChimeVolume(it) },
                                    valueRange = 0f..1f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("chime_volume_slider")
                                )

                                Spacer(modifier = Modifier.height(spacing.md))
                                HorizontalDivider(color = palette.outlineSubtle)
                                Spacer(modifier = Modifier.height(spacing.sm))

                                Text(
                                    text = "Correct Answer Sound",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = correctSoundPreset.description,
                                    style = ForgeTheme.extendedTypography.caption,
                                    color = palette.textSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CorrectSoundPreset.entries.chunked(2).forEach { rowPresets ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowPresets.forEach { preset ->
                                                ForgeFilterChip(
                                                    text = preset.label,
                                                    selected = correctSoundPreset == preset,
                                                    onClick = {
                                                        speakerPulseTrigger++
                                                        viewModel.setCorrectSoundPreset(preset)
                                                        viewModel.playTestChime()
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    testTag = "correct_sound_${preset.id}"
                                                )
                                            }
                                            if (rowPresets.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.lg))

                        // 4. STUDY & REMINDERS
                        SettingsGroupHeader(
                            title = "Study & Reminders",
                            icon = Icons.Default.NotificationsActive,
                            badgeBackground = palette.primaryContainer,
                            badgeTint = palette.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        ForgeElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .forgeStaggeredEntrance(index = 6),
                            elevationLevel = ForgeElevationLevel.LEVEL_1
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.md),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Daily Study Reminders",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = if (remindersEnabled) "Active slots notify you when cards are due" else "All reminder notifications paused",
                                            style = ForgeTheme.extendedTypography.caption,
                                            color = palette.textSecondary
                                        )
                                    }
                                    ForgeSwitch(
                                        checked = remindersEnabled,
                                        onCheckedChange = { viewModel.setRemindersEnabled(it) },
                                        modifier = Modifier.testTag("reminders_master_switch")
                                    )
                                }

                                HorizontalDivider(color = palette.outlineSubtle)

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (remindersEnabled) 1f else 0.5f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReminderSlotRow(
                                        title = "Morning",
                                        time = "10:00 AM",
                                        checked = slotMorningEnabled,
                                        enabled = remindersEnabled,
                                        onCheckedChange = { viewModel.setSlotMorningEnabled(it) },
                                        testTag = "reminder_slot_morning"
                                    )
                                    ReminderSlotRow(
                                        title = "Afternoon",
                                        time = "2:30 PM",
                                        checked = slotAfternoonEnabled,
                                        enabled = remindersEnabled,
                                        onCheckedChange = { viewModel.setSlotAfternoonEnabled(it) },
                                        testTag = "reminder_slot_afternoon"
                                    )
                                    ReminderSlotRow(
                                        title = "Evening",
                                        time = "7:30 PM",
                                        checked = slotEveningEnabled,
                                        enabled = remindersEnabled,
                                        onCheckedChange = { viewModel.setSlotEveningEnabled(it) },
                                        testTag = "reminder_slot_evening"
                                    )
                                }

                                HorizontalDivider(color = palette.outlineSubtle)

                                Text(
                                    text = "Default Round Size",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(5 to "5", 10 to "10", 20 to "20", 0 to "All").forEach { (sizeValue, label) ->
                                        val tagSuffix = if (sizeValue == 0) "all" else sizeValue.toString()
                                        ForgeFilterChip(
                                            text = label,
                                            selected = defaultRoundSize == sizeValue,
                                            onClick = { viewModel.setDefaultRoundSize(sizeValue) },
                                            testTag = "default_round_size_$tagSuffix"
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Due Cards Only by Default",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Focus quick-start sessions strictly on due questions",
                                            style = ForgeTheme.extendedTypography.caption,
                                            color = palette.textSecondary
                                        )
                                    }
                                    ForgeSwitch(
                                        checked = defaultDueOnly,
                                        onCheckedChange = { viewModel.setDefaultDueOnly(it) },
                                        modifier = Modifier.testTag("default_due_only_switch")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Direct Answer Mode",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Skip Reveal Answers step and tap choices right away",
                                            style = ForgeTheme.extendedTypography.caption,
                                            color = palette.textSecondary
                                        )
                                    }
                                    ForgeSwitch(
                                        checked = defaultDirectMode,
                                        onCheckedChange = { viewModel.setDefaultDirectMode(it) },
                                        modifier = Modifier.testTag("default_direct_mode_switch")
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.lg))

                        // 4B. ANKI SCHEDULING
                        SettingsGroupHeader(
                            title = "Anki Scheduling",
                            icon = Icons.Default.Schedule,
                            badgeBackground = palette.correctContainer,
                            badgeTint = palette.correct
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        AnkiSchedulingCard(
                            rolloverHour = rolloverHour,
                            dailyNewLimit = dailyNewLimit,
                            dailyReviewLimit = dailyReviewLimit,
                            leechThreshold = leechThreshold,
                            onRolloverChange = { viewModel.setRolloverHour(it) },
                            onDailyNewLimitChange = { viewModel.setDailyNewLimit(it) },
                            onDailyReviewLimitChange = { viewModel.setDailyReviewLimit(it) },
                            onLeechThresholdChange = { viewModel.setLeechThreshold(it) }
                        )

                        Spacer(modifier = Modifier.height(spacing.lg))

                        // 4B-2. STATION MODE MARKING
                        SettingsGroupHeader(
                            title = "Station Mode Marking",
                            icon = Icons.Default.Timer,
                            badgeBackground = palette.primaryContainer,
                            badgeTint = palette.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        StationMarkingCard(
                            passThreshold = stationPassThreshold,
                            borderlineThreshold = stationBorderlineThreshold,
                            difficultyOverride = stationDifficultyOverride,
                            onThresholdsChange = { p, b -> viewModel.setStationThresholds(p, b) },
                            onOverrideChange = { viewModel.setStationDifficultyOverride(it) }
                        )

                        Spacer(modifier = Modifier.height(spacing.lg))

                        // 4C. PROGRESS & LIBRARY TRANSFER
                        SettingsGroupHeader(
                            title = "Progress & Library Transfer",
                            icon = Icons.Default.Backup,
                            badgeBackground = palette.primaryContainer,
                            badgeTint = palette.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        BackupTransferSection(viewModel = viewModel)

                        Spacer(modifier = Modifier.height(spacing.lg))

                        // 5. CONTENT
                        SettingsGroupHeader(
                            title = "Content",
                            icon = Icons.Default.UploadFile,
                            badgeBackground = palette.xpGoldContainer,
                            badgeTint = palette.xpGold
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        ForgeTappableCard(
                            onClick = { activeSubScreen = SettingsSubScreen.UPLOAD_INSTRUCTIONS },
                            elevationLevel = ForgeElevationLevel.LEVEL_1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .forgeStaggeredEntrance(index = 7),
                            testTag = "upload_instructions_setting_item"
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(spacing.md)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.xpGoldContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = palette.xpGold,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(spacing.sm))
                                    Column {
                                        Text(
                                            text = "Upload Instructions",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "CSV format structure & copiable AI prompt",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                    contentDescription = "Open Upload Instructions",
                                    tint = palette.textTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.xs))

                        ForgeTappableCard(
                            onClick = { activeSubScreen = SettingsSubScreen.STATION_PROMPT },
                            elevationLevel = ForgeElevationLevel.LEVEL_1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .forgeStaggeredEntrance(index = 8),
                            testTag = "station_prompt_setting_item"
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(spacing.md)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = palette.onPrimaryContainer,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(spacing.sm))
                                    Column {
                                        Text(
                                            text = "Station Prompt",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "AI prompt for generating station CSVs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                    contentDescription = "Open Station Prompt",
                                    tint = palette.textTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.xs))

                        ForgeTappableCard(
                            onClick = {
                                if (allCardsWithOptions.isNotEmpty()) {
                                    coroutineScope.launch {
                                        pendingExportAllCsv = viewModel.buildAllDecksCsvContent()
                                        exportAllCsvLauncher.launch("QuizForge_All_Decks.csv")
                                    }
                                } else {
                                    Toast.makeText(context, "No cards to export yet", Toast.LENGTH_SHORT).show()
                                }
                            },
                            elevationLevel = ForgeElevationLevel.LEVEL_1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .forgeStaggeredEntrance(index = 8),
                            testTag = "export_all_csv_setting_item"
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(spacing.md)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FileDownload,
                                            contentDescription = null,
                                            tint = palette.accentText,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(spacing.sm))
                                    Column {
                                        Text(
                                            text = "Export All Decks (CSV)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${allCardsWithOptions.size} ${if (allCardsWithOptions.size == 1) "question" else "questions"} in library",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                    contentDescription = "Export All Decks",
                                    tint = palette.textTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.lg))

                        // 5. ABOUT
                        SettingsGroupHeader(
                            title = "About",
                            icon = Icons.Default.Info,
                            badgeBackground = palette.primaryContainer,
                            badgeTint = palette.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        ForgeElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .forgeStaggeredEntrance(index = 7),
                            elevationLevel = ForgeElevationLevel.LEVEL_1
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                ExpandableAboutRow(
                                    title = "100% Offline-First",
                                    body = "QuizForge persists all decks, cards, folders, FSRS memory parameters, user progression, and study records locally in an encrypted Room database without external telemetry.",
                                    icon = Icons.Default.OfflinePin,
                                    badgeBg = palette.correctContainer,
                                    badgeTint = palette.correct,
                                    expanded = isOfflineExpanded,
                                    onToggle = { isOfflineExpanded = !isOfflineExpanded },
                                    testTag = "about_row_offline"
                                )
                                HorizontalDivider(color = palette.outlineSubtle)
                                ExpandableAboutRow(
                                    title = "Per-Option FSRS Spaced Repetition",
                                    body = "Free Spaced Repetition Scheduler (FSRS) is applied independently to every answer option within a medical question. True Positives and True Negatives earn 'Good', while False Positives and False Negatives trigger 'Again' for rigorous board prep.",
                                    icon = Icons.Default.Psychology,
                                    badgeBg = palette.primaryContainer,
                                    badgeTint = palette.onPrimaryContainer,
                                    expanded = isFsrsExpanded,
                                    onToggle = { isFsrsExpanded = !isFsrsExpanded },
                                    testTag = "about_row_fsrs"
                                )
                                HorizontalDivider(color = palette.outlineSubtle)
                                ExpandableAboutRow(
                                    title = "About QuizForge",
                                    body = "QuizForge v1.3.0 • Medical Board Study & Active Recall Engine.",
                                    icon = Icons.Default.Info,
                                    badgeBg = palette.xpGoldContainer,
                                    badgeTint = palette.xpGold,
                                    expanded = isAboutExpanded,
                                    onToggle = { isAboutExpanded = !isAboutExpanded },
                                    testTag = "about_row_version"
                                )
                                HorizontalDivider(color = palette.outlineSubtle)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { activeSubScreen = SettingsSubScreen.ERROR_LOG }
                                        .padding(horizontal = ForgeTheme.spacing.md, vertical = 14.dp)
                                        .testTag("error_log_setting_item"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.wrongContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Description,
                                                contentDescription = null,
                                                tint = palette.wrong,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Error Log",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = "View & copy offline diagnostic entries",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                        contentDescription = "Open Error Log",
                                        tint = palette.textTertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.xl))
                    }
                }
            }
            }
        }
    }

    if (showEditNameDialog) {
        EditUserNameDialog(
            currentName = userName,
            onDismiss = { showEditNameDialog = false },
            onSave = { newName ->
                viewModel.setUserName(newName)
                showEditNameDialog = false
            }
        )
    }

    if (showCustomThemeDialog) {
        CustomThemePickerDialog(
            initialPrimaryHex = customPrimaryHex,
            initialSecondaryHex = customSecondaryHex,
            baseTheme = currentGradientTheme,
            isDarkMode = isDarkMode,
            oledBlackMode = oledBlackMode,
            cardContrastLevel = cardContrastLevel,
            onDismiss = { showCustomThemeDialog = false },
            onApply = { primaryHex, secondaryHex ->
                viewModel.setCustomTheme(true, primaryHex, secondaryHex)
                showCustomThemeDialog = false
            },
            onResetToPreset = {
                viewModel.setCustomTheme(false)
                showCustomThemeDialog = false
            }
        )
    }
    }
}

@Composable
private fun SettingsGroupHeader(
    title: String,
    icon: ImageVector,
    badgeBackground: Color,
    badgeTint: Color
) {
    val palette = ForgeTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = badgeTint,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = palette.textPrimary
        )
    }
}

@Composable
private fun GradientThemeCard(
    themeOption: AppGradientTheme,
    isDarkMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    val optionPalette = remember(themeOption, isDarkMode) {
        themeOption.derivePalette(isDark = isDarkMode)
    }
    val reducedMotion = LocalReducedMotion.current

    ForgeTappableCard(
        onClick = onClick,
        selected = isSelected,
        elevationLevel = if (isSelected) ForgeElevationLevel.LEVEL_2 else ForgeElevationLevel.LEVEL_1,
        modifier = modifier,
        testTag = "gradient_theme_${themeOption.id}"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top header: title + hex description + animated selected ring/check
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = themeOption.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = themeOption.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                AnimatedVisibility(
                    visible = isSelected,
                    enter = if (reducedMotion) fadeIn() else scaleIn(ForgeMotion.bouncySpring()) + fadeIn(),
                    exit = if (reducedMotion) fadeOut() else scaleOut() + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(optionPalette.accessibleLinearBrush)
                            .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = optionPalette.onGradient,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Mini Live Preview Strip (button + progress bar + chip in this theme's derived palette)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(optionPalette.background)
                    .border(1.dp, optionPalette.outline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Mini gradient button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(optionPalette.accessibleHorizontalBrush)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Study",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = optionPalette.onGradient
                        )
                    }

                    // Mini progress bar
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(optionPalette.surfaceTinted)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(themeOption.startColor, themeOption.midColor, themeOption.endColor)
                                    )
                                )
                        )
                    }

                    // Mini themed chip
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = optionPalette.primaryContainer,
                        border = BorderStroke(0.75.dp, optionPalette.outline)
                    ) {
                        Text(
                            text = "92%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = optionPalette.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableAboutRow(
    title: String,
    body: String,
    icon: ImageVector,
    badgeBg: Color,
    badgeTint: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
        label = "AboutChevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = ForgeTheme.spacing.md, vertical = 14.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
            }
            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = palette.textSecondary,
                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = if (reducedMotion) {
                fadeIn(ForgeMotion.reducedMotionTween())
            } else {
                expandVertically(ForgeMotion.snappySpring()) + fadeIn()
            },
            exit = if (reducedMotion) {
                fadeOut(ForgeMotion.reducedMotionTween())
            } else {
                shrinkVertically(ForgeMotion.snappySpring()) + fadeOut()
            }
        ) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.padding(start = 46.dp, top = 8.dp, bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun ReminderSlotRow(
    title: String,
    time: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = ForgeTheme.palette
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
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                text = "• $time",
                style = ForgeTheme.extendedTypography.caption,
                color = palette.textSecondary
            )
        }
        ForgeSwitch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun CustomThemeLauncherCard(
    useCustomTheme: Boolean,
    primaryHex: String,
    secondaryHex: String,
    baseTheme: AppGradientTheme,
    isDarkMode: Boolean,
    onClick: () -> Unit
) {
    val palette = ForgeTheme.palette
    val previewPalette = remember(useCustomTheme, primaryHex, secondaryHex, baseTheme, isDarkMode) {
        deriveForgePalette(
            theme = baseTheme,
            isDark = isDarkMode,
            customization = ForgeThemeCustomization(
                useCustomTheme = true,
                customStartHex = primaryHex,
                customEndHex = secondaryHex
            )
        )
    }
    ForgeTappableCard(
        onClick = onClick,
        selected = useCustomTheme,
        elevationLevel = if (useCustomTheme) ForgeElevationLevel.LEVEL_2 else ForgeElevationLevel.LEVEL_1,
        modifier = Modifier.fillMaxWidth(),
        testTag = "custom_theme_card"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(previewPalette.accessibleLinearBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ColorLens,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Custom Gradient Color Picker",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (useCustomTheme) "Active: $primaryHex → $secondaryHex" else "Create your own primary & secondary hex gradient",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (useCustomTheme) palette.accentText else palette.textSecondary
                    )
                }
            }
            if (useCustomTheme) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(previewPalette.accessibleLinearBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Custom Active",
                        tint = previewPalette.onGradient,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = "Open Custom Color Picker",
                    tint = palette.textTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AnkiSchedulingCard(
    rolloverHour: Int,
    dailyNewLimit: Int,
    dailyReviewLimit: Int,
    leechThreshold: Int,
    onRolloverChange: (Int) -> Unit,
    onDailyNewLimitChange: (Int) -> Unit,
    onDailyReviewLimitChange: (Int) -> Unit,
    onLeechThresholdChange: (Int) -> Unit
) {
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing

    fun formatHourLabel(hour24: Int): String = when {
        hour24 == 0 -> "12:00 AM"
        hour24 < 12 -> "$hour24:00 AM"
        hour24 == 12 -> "12:00 PM"
        else -> "${hour24 - 12}:00 PM"
    }

    ForgeElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        elevationLevel = ForgeElevationLevel.LEVEL_1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Rollover hour stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily Rollover Hour",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "New Anki study day starts at ${formatHourLabel(rolloverHour)}",
                        style = ForgeTheme.extendedTypography.caption,
                        color = palette.textSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ForgeIconButton(
                        icon = Icons.Default.Remove,
                        contentDescription = "Earlier Rollover Hour",
                        onClick = { onRolloverChange((rolloverHour + 23) % 24) },
                        size = 48.dp,
                        iconSize = 18.dp,
                        testTag = "anki_rollover_minus"
                    )
                    Text(
                        text = formatHourLabel(rolloverHour),
                        style = ForgeTheme.extendedTypography.numericSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.accentText,
                        modifier = Modifier.testTag("anki_rollover_value")
                    )
                    ForgeIconButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Later Rollover Hour",
                        onClick = { onRolloverChange((rolloverHour + 1) % 24) },
                        size = 48.dp,
                        iconSize = 18.dp,
                        testTag = "anki_rollover_plus"
                    )
                }
            }

            HorizontalDivider(color = palette.outlineSubtle)

            Text(
                text = "Daily New Cards Limit",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(10 to "10", 20 to "20", 30 to "30", 50 to "50", 9999 to "Unlimited").forEach { (limitVal, label) ->
                    ForgeFilterChip(
                        text = label,
                        selected = dailyNewLimit == limitVal,
                        onClick = { onDailyNewLimitChange(limitVal) },
                        testTag = "anki_new_limit_$limitVal"
                    )
                }
            }

            Text(
                text = "Daily Review Cards Limit",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(50 to "50", 100 to "100", 150 to "150", 300 to "300", 9999 to "Unlimited").forEach { (limitVal, label) ->
                    ForgeFilterChip(
                        text = label,
                        selected = dailyReviewLimit == limitVal,
                        onClick = { onDailyReviewLimitChange(limitVal) },
                        testTag = "anki_review_limit_$limitVal"
                    )
                }
            }

            Text(
                text = "Leech Flag Threshold (Lapses)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(4, 6, 8, 12).forEach { threshold ->
                    ForgeFilterChip(
                        text = "$threshold lapses",
                        selected = leechThreshold == threshold,
                        onClick = { onLeechThresholdChange(threshold) },
                        testTag = "anki_leech_limit_$threshold"
                    )
                }
            }
        }
    }
}

@Composable
private fun StationMarkingCard(
    passThreshold: Int,
    borderlineThreshold: Int,
    difficultyOverride: Boolean,
    onThresholdsChange: (Int, Int) -> Unit,
    onOverrideChange: (Boolean) -> Unit
) {
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing

    ForgeElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("station_marking_settings_card"),
        elevationLevel = ForgeElevationLevel.LEVEL_1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pass Threshold",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Confirmed score >= $passThreshold% earns Pass (unless critical miss)",
                        style = ForgeTheme.extendedTypography.caption,
                        color = palette.textSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ForgeIconButton(
                        icon = Icons.Default.Remove,
                        contentDescription = "Decrease Pass Threshold",
                        onClick = { onThresholdsChange((passThreshold - 5).coerceAtLeast(55), borderlineThreshold) },
                        size = 48.dp,
                        iconSize = 18.dp,
                        testTag = "station_pass_minus"
                    )
                    Text(
                        text = "$passThreshold%",
                        style = ForgeTheme.extendedTypography.numericSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.correct,
                        modifier = Modifier.testTag("station_pass_threshold_value")
                    )
                    ForgeIconButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Increase Pass Threshold",
                        onClick = { onThresholdsChange((passThreshold + 5).coerceAtMost(95), borderlineThreshold) },
                        size = 48.dp,
                        iconSize = 18.dp,
                        testTag = "station_pass_plus"
                    )
                }
            }

            HorizontalDivider(color = palette.outlineSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Borderline Threshold",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "$borderlineThreshold%–${passThreshold - 1}% earns Borderline; below fails",
                        style = ForgeTheme.extendedTypography.caption,
                        color = palette.textSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ForgeIconButton(
                        icon = Icons.Default.Remove,
                        contentDescription = "Decrease Borderline Threshold",
                        onClick = { onThresholdsChange(passThreshold, (borderlineThreshold - 5).coerceAtLeast(30)) },
                        size = 48.dp,
                        iconSize = 18.dp,
                        testTag = "station_borderline_minus"
                    )
                    Text(
                        text = "$borderlineThreshold%",
                        style = ForgeTheme.extendedTypography.numericSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.warning,
                        modifier = Modifier.testTag("station_borderline_threshold_value")
                    )
                    ForgeIconButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Increase Borderline Threshold",
                        onClick = { onThresholdsChange(passThreshold, (borderlineThreshold + 5).coerceAtMost(passThreshold - 5)) },
                        size = 48.dp,
                        iconSize = 18.dp,
                        testTag = "station_borderline_plus"
                    )
                }
            }

            HorizontalDivider(color = palette.outlineSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Unlock All Station Levels",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Manual override to practise Levels 2–4 & Pressure mode immediately",
                        style = ForgeTheme.extendedTypography.caption,
                        color = palette.textSecondary
                    )
                }
                ForgeSwitch(
                    checked = difficultyOverride,
                    onCheckedChange = onOverrideChange,
                    modifier = Modifier.testTag("station_difficulty_override_switch")
                )
            }
        }
    }
}
