package com.example.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.StandbyTimeoutPreset
import com.example.model.TorchMode
import com.example.model.TtsStatus
import com.example.service.BatteryOptimizationHelper
import com.example.service.CameraObjectAnalyzer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianGradientBottom
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.SafeGreenDark
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceVariantDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningOrange
import com.example.viewmodel.DidbanViewModel
import java.util.Locale
import kotlinx.coroutines.delay

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun DidbanScreen(
    viewModel: DidbanViewModel,
    hasCameraPermission: Boolean,
    onRequestPermission: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val preferences by viewModel.preferences.collectAsState()
    val detectedItems by viewModel.detectedItems.collectAsState()
    val lastSpokenText by viewModel.lastSpokenText.collectAsState()
    val isPaused by viewModel.isPaused.collectAsState()
    val isTorchOn by viewModel.isTorchOn.collectAsState()
    val ttsStatus by viewModel.ttsStatus.collectAsState()
    val isAlarmPlaying by viewModel.isAlarmPlaying.collectAsState()
    val isCallSequenceActive by viewModel.isCallSequenceActive.collectAsState()
    val firstDetectionTriggered by viewModel.firstDetectionTriggered.collectAsState()
    val lastEmergencyStatus by viewModel.lastEmergencyStatus.collectAsState()
    val capturedStorageStats by viewModel.capturedStorageStats.collectAsState()
    val isIgnoringBatteryOptimizations by viewModel.isIgnoringBatteryOptimizations.collectAsState()
    val activeVisionEngineLabel by viewModel.activeVisionEngineLabel.collectAsState()
    val isThermalThrottling by viewModel.isThermalThrottling.collectAsState()

    var showSettingsSheet by remember { mutableStateOf(false) }
    var batteryBannerDismissed by remember { mutableStateOf(false) }
    var isInStandby by remember { mutableStateOf(false) }
    var lastInteractionTick by remember { mutableIntStateOf(0) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    val cameraAnalyzer = remember(context) { CameraObjectAnalyzer(context.applicationContext) }
    val activityWindow = remember(context) { context.findActivity()?.window }

    LaunchedEffect(preferences.keepScreenOn, activityWindow) {
        val window = activityWindow ?: return@LaunchedEffect
        if (preferences.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(isInStandby, activityWindow) {
        val window = activityWindow ?: return@LaunchedEffect
        val params = window.attributes
        params.screenBrightness = if (isInStandby) {
            0.01f
        } else {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        window.attributes = params
    }

    LaunchedEffect(
        lastInteractionTick,
        preferences.keepScreenOn,
        preferences.standbyTimeout,
        showSettingsSheet,
        hasCameraPermission,
        isInStandby
    ) {
        if (!preferences.keepScreenOn ||
            preferences.standbyTimeout == StandbyTimeoutPreset.OFF ||
            showSettingsSheet ||
            !hasCameraPermission
        ) {
            isInStandby = false
            return@LaunchedEffect
        }
        if (!isInStandby) {
            delay(preferences.standbyTimeout.seconds * 1000L)
            isInStandby = true
        }
    }

    LaunchedEffect(isPaused, preferences.scanIntervalMs, preferences.torchMode) {
        cameraAnalyzer.isPaused = isPaused
        cameraAnalyzer.scanIntervalMs = preferences.scanIntervalMs
        cameraAnalyzer.setTorchMode(preferences.torchMode)
    }

    val hidePreviewSurface = preferences.batterySaverHidePreview || isInStandby
    LaunchedEffect(
        hasCameraPermission,
        hidePreviewSurface,
        preferences.modelResolution,
        previewViewRef,
        lifecycleOwner
    ) {
        if (!hasCameraPermission) return@LaunchedEffect
        if (hidePreviewSurface) {
            previewViewRef = null
            cameraAnalyzer.bindCamera(
                lifecycleOwner = lifecycleOwner,
                previewView = null,
                modelResolution = preferences.modelResolution,
                onLabelsDetected = { labels, snapshotProvider ->
                    viewModel.onRawLabelsDetected(labels, snapshotProvider)
                },
                onTorchStateChanged = { on -> viewModel.setTorchState(on) },
                onTelemetryChanged = { engine, thermal ->
                    viewModel.updateVisionTelemetry(engine, thermal)
                }
            )
        } else if (previewViewRef != null) {
            cameraAnalyzer.bindCamera(
                lifecycleOwner = lifecycleOwner,
                previewView = previewViewRef,
                modelResolution = preferences.modelResolution,
                onLabelsDetected = { labels, snapshotProvider ->
                    viewModel.onRawLabelsDetected(labels, snapshotProvider)
                },
                onTorchStateChanged = { on -> viewModel.setTorchState(on) },
                onTelemetryChanged = { engine, thermal ->
                    viewModel.updateVisionTelemetry(engine, thermal)
                }
            )
        }
    }

    DisposableEffect(lifecycleOwner, activityWindow) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTtsEngine()
                viewModel.refreshBatteryOptimizationStatus()
                lastInteractionTick++
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                activityWindow?.let { win ->
                    val lp = win.attributes
                    lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    win.attributes = lp
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activityWindow?.let { win ->
                win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val lp = win.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                win.attributes = lp
            }
        }
    }

    DisposableEffect(cameraAnalyzer) {
        onDispose {
            cameraAnalyzer.unbind()
            cameraAnalyzer.shutdown()
        }
    }

    val openTtsSettings = {
        try {
            context.startActivity(viewModel.createTtsSettingsIntent())
        } catch (_: ActivityNotFoundException) {
        }
    }

    val installPersianVoice = {
        try {
            context.startActivity(viewModel.createInstallTtsDataIntent())
        } catch (_: ActivityNotFoundException) {
            openTtsSettings()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (showSettingsSheet) {
            SettingsSheet(
                preferences = preferences,
                firstDetectionTriggered = firstDetectionTriggered,
                lastEmergencyStatus = lastEmergencyStatus,
                capturedStorageStats = capturedStorageStats,
                isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations,
                activeVisionEngineLabel = activeVisionEngineLabel,
                isThermalThrottling = isThermalThrottling,
                onDismiss = {
                    showSettingsSheet = false
                    lastInteractionTick++
                },
                onSetSpeechEnabled = { enabled -> viewModel.setSpeechEnabled(enabled) },
                onSetSpeechSpeed = { speed, test -> viewModel.setSpeechSpeed(speed, test) },
                onToggleCategory = { category -> viewModel.toggleCategory(category) },
                onEnableAllCategories = { viewModel.enableAllCategories() },
                onToggleIndividualLabel = { category, labelFa ->
                    viewModel.toggleIndividualLabel(category, labelFa)
                },
                onSetCategoryIndividualLabels = { category, enableAll ->
                    viewModel.setCategoryIndividualLabels(category, enableAll)
                },
                onToggleBatterySaver = { enabled -> viewModel.toggleBatterySaver(enabled) },
                onSetKeepScreenOn = { enabled -> viewModel.setKeepScreenOn(enabled) },
                onSetStandbyTimeout = { timeout -> viewModel.setStandbyTimeout(timeout) },
                onEnterStandbyNow = {
                    showSettingsSheet = false
                    if (!preferences.keepScreenOn) {
                        viewModel.setKeepScreenOn(true)
                    }
                    isInStandby = true
                },
                onOpenBatterySettings = {
                    BatteryOptimizationHelper.openBatteryRestrictionSettings(context)
                },
                onSetCapturePhotoOnDetection = { enabled -> viewModel.setCapturePhotoOnDetection(enabled) },
                onClearCapturedPhotos = { viewModel.clearCapturedPhotos() },
                onSetScanInterval = { interval -> viewModel.setScanIntervalMs(interval) },
                onSetConfidenceThreshold = { threshold -> viewModel.setConfidenceThreshold(threshold) },
                onSetMaxLabelsToSpeak = { count -> viewModel.setMaxLabelsToSpeak(count) },
                onSetModelResolution = { resolution -> viewModel.setModelResolution(resolution) },
                onResetModelSettings = { viewModel.resetModelSettings() },
                onSetAlarmOnFirstDetection = { enabled -> viewModel.setAlarmOnFirstDetection(enabled) },
                onSetSmsOnFirstDetection = { enabled -> viewModel.setSmsOnFirstDetection(enabled) },
                onSetCallOnFirstDetection = { enabled -> viewModel.setCallOnFirstDetection(enabled) },
                onSetEmergencyPhoneNumber = { number -> viewModel.setEmergencyPhoneNumber(number) },
                onRearmFirstDetection = { viewModel.rearmFirstDetectionTrigger() },
                onToggleAutoMaxVolume = { enabled -> viewModel.toggleAutoMaxVolume(enabled) },
                onToggleEnglishFallback = { enabled -> viewModel.toggleEnglishFallback(enabled) },
                onSetTorchMode = { mode -> viewModel.setTorchMode(mode) },
                onSetTtsEngine = { engine -> viewModel.setTtsEnginePreference(engine) },
                onOpenSystemTtsSettings = openTtsSettings
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ObsidianBackground, ObsidianGradientBottom)
                    )
                )
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        lastInteractionTick++
                    }
                }
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    DidbanTopBar(
                        isPaused = isPaused,
                        speechEnabled = preferences.speechEnabled,
                        torchMode = preferences.torchMode,
                        isTorchOn = isTorchOn,
                        onToggleSpeech = { viewModel.setSpeechEnabled(!preferences.speechEnabled) },
                        onCycleTorchMode = { viewModel.cycleTorchMode() },
                        onOpenSettings = { showSettingsSheet = true }
                    )
                },
                bottomBar = {
                    DidbanBottomControls(
                        isPaused = isPaused,
                        speechSpeed = preferences.speechSpeed,
                        speechEnabled = preferences.speechEnabled,
                        onTogglePause = { viewModel.togglePause() },
                        onOpenSettings = { showSettingsSheet = true }
                    )
                }
            ) { paddingValues ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (ttsStatus == TtsStatus.PERSIAN_MISSING_DATA || ttsStatus == TtsStatus.ERROR) {
                        PersianTtsMissingBanner(
                            onInstallPersianVoice = installPersianVoice,
                            onRefreshTts = { viewModel.refreshTtsEngine() }
                        )
                    }

                    if (!isIgnoringBatteryOptimizations && !batteryBannerDismissed) {
                        BatteryRestrictionBanner(
                            onOpenBatterySettings = {
                                BatteryOptimizationHelper.openBatteryRestrictionSettings(context)
                            },
                            onDismiss = { batteryBannerDismissed = true }
                        )
                    }

                    if (isAlarmPlaying || isCallSequenceActive || firstDetectionTriggered || lastEmergencyStatus != null) {
                        EmergencyStatusBanner(
                            isAlarmPlaying = isAlarmPlaying,
                            isCallSequenceActive = isCallSequenceActive,
                            statusText = lastEmergencyStatus ?: "هشدار اولین تشخیص اجرا شد",
                            onStopAlarm = { viewModel.stopAlarm() },
                            onStopCallSequence = { viewModel.stopCallSequence() },
                            onRearm = { viewModel.rearmFirstDetectionTrigger() }
                        )
                    }

                    CameraViewportCard(
                        hasCameraPermission = hasCameraPermission,
                        batterySaverHidePreview = preferences.batterySaverHidePreview,
                        isPaused = isPaused,
                        resolutionLabel = preferences.modelResolution.shortTitleFa,
                        onPreviewReady = { previewViewRef = it },
                        onRequestPermission = onRequestPermission,
                        onTapRepeat = { viewModel.speakCurrentImmediately() }
                    )

                    SpokenPhraseCard(
                        spokenText = lastSpokenText,
                        speechEnabled = preferences.speechEnabled,
                        hasEnabledCategories = preferences.enabledCategories.isNotEmpty(),
                        onTapRepeat = { viewModel.speakCurrentImmediately() }
                    )

                    QuickCategoryRow(
                        enabledCategories = preferences.enabledCategories,
                        onToggleCategory = { viewModel.toggleCategory(it) }
                    )

                    Text(
                        text = "اشیاء تشخیص داده‌شده (از واضح‌ترین به ضعیف‌تر):",
                        color = TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (detectedItems.isEmpty()) {
                        EmptyDetectionCard(
                            isPaused = isPaused,
                            hasEnabledCategories = preferences.enabledCategories.isNotEmpty()
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(
                                items = detectedItems,
                                key = { _, item -> item.labelFa }
                            ) { index, item ->
                                DetectedItemRow(rank = index + 1, item = item)
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isInStandby,
                enter = fadeIn(animationSpec = tween(400)),
                exit = fadeOut(animationSpec = tween(180))
            ) {
                BackHandler(enabled = isInStandby) {
                    isInStandby = false
                    lastInteractionTick++
                }
                StandbyBlackDimOverlay(
                    isPaused = isPaused,
                    isAlarmPlaying = isAlarmPlaying,
                    lastSpokenText = lastSpokenText,
                    onWakeUp = {
                        isInStandby = false
                        lastInteractionTick++
                    }
                )
            }
        }
    }
}

@Composable
private fun DidbanTopBar(
    isPaused: Boolean,
    speechEnabled: Boolean,
    torchMode: TorchMode,
    isTorchOn: Boolean,
    onToggleSpeech: () -> Unit,
    onCycleTorchMode: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "live_dot")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    Surface(
        color = SurfaceDark.copy(alpha = 0.94f),
        border = BorderStroke(0.5.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black
                )
                Surface(
                    color = if (isPaused) WarningOrange.copy(alpha = 0.16f) else SafeGreenDark,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, if (isPaused) WarningOrange else SafeGreen)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .alpha(if (isPaused) 1f else dotAlpha)
                                .background(if (isPaused) WarningOrange else SafeGreen, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isPaused) "متوقف" else "زنده",
                            color = if (isPaused) WarningOrange else SafeGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1-Tap Mute / Unmute Speech toggle
                Surface(
                    color = if (speechEnabled) SurfaceElevated else DangerRedContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (speechEnabled) SafeGreen.copy(alpha = 0.6f) else DangerRed),
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onToggleSpeech)
                        .semantics(mergeDescendants = true) {
                            role = Role.Switch
                            stateDescription = if (speechEnabled) "فعال" else "غیرفعال"
                            contentDescription = "گویش صوتی دیدبان، وضعیت: ${if (speechEnabled) "فعال" else "غیرفعال"}. برای تغییر ضربه بزنید"
                        }
                        .testTag("btn_toggle_speech_mute")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (speechEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = null,
                            tint = if (speechEnabled) SafeGreen else DangerRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // 3-Mode Flashlight Pill
                Surface(
                    color = if (isTorchOn || torchMode != TorchMode.OFF) {
                        AmberPrimary.copy(alpha = 0.16f)
                    } else {
                        SurfaceElevated
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            isTorchOn || torchMode == TorchMode.ON -> AmberPrimary
                            torchMode == TorchMode.AUTO_DARK -> RadarCyan
                            else -> SurfaceBorder
                        }
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable(onClick = onCycleTorchMode)
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            stateDescription = torchMode.titleFa
                            contentDescription = "چراغ قوه: ${torchMode.titleFa}. برای تغییر حالت ضربه بزنید"
                        }
                        .testTag("btn_toggle_torch")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = when (torchMode) {
                                TorchMode.OFF -> Icons.Default.FlashlightOff
                                TorchMode.AUTO_DARK -> Icons.Default.FlashAuto
                                TorchMode.ON -> Icons.Default.FlashOn
                            },
                            contentDescription = null,
                            tint = when {
                                isTorchOn || torchMode == TorchMode.ON -> AmberPrimary
                                torchMode == TorchMode.AUTO_DARK -> RadarCyan
                                else -> TextSecondary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = torchMode.shortTitleFa,
                            color = when {
                                isTorchOn || torchMode == TorchMode.ON -> AmberPrimary
                                torchMode == TorchMode.AUTO_DARK -> RadarCyan
                                else -> TextSecondary
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_open_settings")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "تنظیمات طبقه‌بندی‌شده",
                        tint = AmberPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun DidbanBottomControls(
    isPaused: Boolean,
    speechSpeed: Float,
    speechEnabled: Boolean,
    onTogglePause: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        color = SurfaceDark.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onTogglePause,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPaused) SafeGreen else AmberPrimary,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1.4f)
                    .height(58.dp)
                    .semantics {
                        role = Role.Button
                        stateDescription = if (isPaused) "متوقف" else "در حال پایش"
                        contentDescription = if (isPaused) "ادامه پایش دوربین" else "توقف موقت پایش دوربین"
                    }
                    .testTag("btn_pause_resume")
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isPaused) "ادامه پایش" else "توقف موقت",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Black
                )
            }

            OutlinedButton(
                onClick = onOpenSettings,
                border = BorderStroke(1.5.dp, RadarCyan.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = "تنظیمات، سرعت گویش ${String.format(Locale.US, "%.1f", speechSpeed)} برابر، گویش ${if (speechEnabled) "فعال" else "غیرفعال"}"
                    }
                    .testTag("btn_quick_settings")
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = RadarCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (speechEnabled) String.format(Locale.US, "تنظیمات %.1fx", speechSpeed)
                    else "تنظیمات (بی‌صدا)",
                    color = RadarCyan,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
