package com.example.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.model.ObjectCategory
import com.example.model.StandbyTimeoutPreset
import com.example.model.TorchMode
import com.example.model.TtsStatus
import com.example.service.BatteryOptimizationHelper
import com.example.service.CameraObjectAnalyzer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianGradientBottom
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.SafeGreenDark
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DidbanViewModel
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
    val isTorchOn by viewModel.isTorchOn.collectAsState()
    val useFrontCamera by viewModel.useFrontCamera.collectAsState()
    val ttsStatus by viewModel.ttsStatus.collectAsState()
    val isUsingTalkBack by viewModel.isUsingTalkBack.collectAsState()
    val isAlarmPlaying by viewModel.isAlarmPlaying.collectAsState()
    val isCallSequenceActive by viewModel.isCallSequenceActive.collectAsState()
    val firstDetectionTriggered by viewModel.firstDetectionTriggered.collectAsState()
    val lastEmergencyStatus by viewModel.lastEmergencyStatus.collectAsState()
    val capturedStorageStats by viewModel.capturedStorageStats.collectAsState()
    val isIgnoringBatteryOptimizations by viewModel.isIgnoringBatteryOptimizations.collectAsState()
    val activeVisionEngineLabel by viewModel.activeVisionEngineLabel.collectAsState()
    val isThermalThrottling by viewModel.isThermalThrottling.collectAsState()
    val cameraError by viewModel.cameraError.collectAsState()
    val customObjects by viewModel.customObjects.collectAsState()
    val customTrainingStatus by viewModel.customTrainingStatus.collectAsState()
    val isTrainingCustomObject by viewModel.isTrainingCustomObject.collectAsState()
    val calibrationObjectId by viewModel.calibrationObjectId.collectAsState()
    val lastCalibrationResult by viewModel.lastCalibrationResult.collectAsState()
    val isCalibrationBusy by viewModel.isCalibrationBusy.collectAsState()
    val hasCapturedTestFrame by viewModel.hasCapturedTestFrame.collectAsState()

    val customThumbByLabel = remember(customObjects) {
        customObjects.associate { it.labelFa to it.thumbnailPath }
    }

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var isInStandby by remember { mutableStateOf(false) }
    var lastInteractionTick by remember { mutableIntStateOf(0) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    val cameraAnalyzer = remember(context, viewModel) {
        CameraObjectAnalyzer(context.applicationContext, viewModel.customObjectDatabase)
    }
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
        showAddCustomDialog,
        calibrationObjectId,
        hasCameraPermission,
        isInStandby
    ) {
        if (!preferences.keepScreenOn ||
            preferences.standbyTimeout == StandbyTimeoutPreset.OFF ||
            showSettingsSheet ||
            showAddCustomDialog ||
            calibrationObjectId != null ||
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

    LaunchedEffect(preferences.scanIntervalMs, preferences.torchMode) {
        cameraAnalyzer.isPaused = false
        cameraAnalyzer.scanIntervalMs = preferences.scanIntervalMs
        cameraAnalyzer.setTorchMode(preferences.torchMode)
    }

    val hidePreviewSurface = preferences.batterySaverHidePreview || isInStandby
    LaunchedEffect(
        hasCameraPermission,
        hidePreviewSurface,
        preferences.modelResolution,
        useFrontCamera,
        previewViewRef,
        lifecycleOwner
    ) {
        if (!hasCameraPermission) return@LaunchedEffect
        if (hidePreviewSurface) {
            previewViewRef = null
            viewModel.updateCameraError(null)
            cameraAnalyzer.bindCamera(
                lifecycleOwner = lifecycleOwner,
                previewView = null,
                modelResolution = preferences.modelResolution,
                useFrontCamera = useFrontCamera,
                onLabelsDetected = { labels, snapshotProvider ->
                    viewModel.onRawLabelsDetected(labels, snapshotProvider)
                },
                onTorchStateChanged = { on -> viewModel.setTorchState(on) },
                onTelemetryChanged = { engine, thermal ->
                    viewModel.updateVisionTelemetry(engine, thermal)
                },
                onError = { msg -> viewModel.updateCameraError(msg) }
            )
        } else if (previewViewRef != null) {
            viewModel.updateCameraError(null)
            cameraAnalyzer.bindCamera(
                lifecycleOwner = lifecycleOwner,
                previewView = previewViewRef,
                modelResolution = preferences.modelResolution,
                useFrontCamera = useFrontCamera,
                onLabelsDetected = { labels, snapshotProvider ->
                    viewModel.onRawLabelsDetected(labels, snapshotProvider)
                },
                onTorchStateChanged = { on -> viewModel.setTorchState(on) },
                onTelemetryChanged = { engine, thermal ->
                    viewModel.updateVisionTelemetry(engine, thermal)
                },
                onError = { msg -> viewModel.updateCameraError(msg) }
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
                customObjects = customObjects,
                customTrainingStatus = customTrainingStatus,
                isTrainingCustomObject = isTrainingCustomObject,
                hasCameraPermission = hasCameraPermission,
                onCaptureCustomFromCamera = { labelFa, targetId ->
                    cameraAnalyzer.requestNextFrameForTraining { bmp ->
                        if (bmp != null) {
                            viewModel.trainCustomObjectFromBitmap(labelFa, bmp, targetId)
                        } else {
                            viewModel.notifyCaptureFailed()
                        }
                    }
                },
                onTrainCustomFromBitmap = { labelFa, bmp, targetId ->
                    viewModel.trainCustomObjectFromBitmap(labelFa, bmp, targetId)
                },
                onToggleCustomObject = { id, enabled ->
                    viewModel.setCustomObjectEnabled(id, enabled)
                },
                onRenameCustomObject = { id, newName ->
                    viewModel.renameCustomObject(id, newName)
                },
                onSetCustomObjectThreshold = { id, threshold ->
                    viewModel.setCustomObjectThreshold(id, threshold)
                },
                onDeleteCustomObjectPhoto = { objId, photoId ->
                    viewModel.deleteCustomObjectPhoto(objId, photoId)
                },
                onResetCustomObjectCalibration = { id ->
                    viewModel.resetCustomObjectCalibration(id)
                },
                onOpenCalibrationTest = { id ->
                    viewModel.openCalibrationFor(id)
                },
                onDeleteCustomObject = { id ->
                    viewModel.deleteCustomObject(id)
                },
                onDismiss = {
                    showSettingsSheet = false
                    viewModel.clearCustomTrainingStatus()
                    lastInteractionTick++
                },
                onSetSpeechEnabled = { enabled -> viewModel.setSpeechEnabled(enabled) },
                onSetSpeechSpeed = { speed, test -> viewModel.setSpeechSpeed(speed, test) },
                onToggleCategory = { category -> viewModel.toggleCategory(category, announce = true) },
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

        if (showAddCustomDialog) {
            AddCustomObjectDialog(
                isTraining = isTrainingCustomObject,
                hasCameraPermission = hasCameraPermission,
                onCaptureFromCamera = { labelFa ->
                    cameraAnalyzer.requestNextFrameForTraining { bmp ->
                        if (bmp != null) {
                            viewModel.trainCustomObjectFromBitmap(labelFa, bmp, null)
                        } else {
                            viewModel.notifyCaptureFailed()
                        }
                    }
                },
                onTrainFromBitmap = { labelFa, bmp ->
                    viewModel.trainCustomObjectFromBitmap(labelFa, bmp, null)
                },
                onDismiss = {
                    showAddCustomDialog = false
                    lastInteractionTick++
                }
            )
        }

        val calibratingEntry = remember(calibrationObjectId, customObjects) {
            calibrationObjectId?.let { id -> customObjects.firstOrNull { it.id == id } }
        }
        if (calibratingEntry != null) {
            CustomObjectTestDialog(
                entry = calibratingEntry,
                result = lastCalibrationResult?.takeIf { it.objectId == calibratingEntry.id },
                isBusy = isCalibrationBusy,
                hasCameraPermission = hasCameraPermission,
                hasCapturedTestFrame = hasCapturedTestFrame,
                onRunLiveTest = {
                    cameraAnalyzer.requestNextFrameForTraining { bmp ->
                        if (bmp != null) {
                            val boxes = cameraAnalyzer.detectCandidateBoxes(bmp)
                            viewModel.evaluateCustomObjectFrame(calibratingEntry.id, bmp, boxes)
                        } else {
                            viewModel.notifyCaptureFailed()
                        }
                    }
                },
                onCaptureNegativeFrame = {
                    cameraAnalyzer.requestNextFrameForTraining { bmp ->
                        if (bmp != null) {
                            val boxes = cameraAnalyzer.detectCandidateBoxes(bmp)
                            viewModel.captureAndRejectFalsePositiveFrame(calibratingEntry.id, bmp, boxes)
                        } else {
                            viewModel.notifyCaptureFailed()
                        }
                    }
                },
                onSubmitFeedback = { feedback ->
                    viewModel.submitCalibrationFeedback(calibratingEntry.id, feedback)
                },
                onSetThreshold = { thr ->
                    viewModel.setCustomObjectThreshold(calibratingEntry.id, thr)
                },
                onAddLastFrameAsPhoto = {
                    viewModel.trainFromLastTestFrame(calibratingEntry.id, calibratingEntry.labelFa)
                },
                onDismiss = {
                    viewModel.dismissCalibration()
                    lastInteractionTick++
                }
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
                        useFrontCamera = useFrontCamera,
                        torchMode = preferences.torchMode,
                        isTorchOn = isTorchOn,
                        onCycleTorchMode = { viewModel.cycleTorchMode() },
                        onOpenSettings = { showSettingsSheet = true }
                    )
                },
                bottomBar = {
                    SwitchCameraBottomBar(
                        useFrontCamera = useFrontCamera,
                        onToggleCamera = { viewModel.toggleCameraLens() }
                    )
                }
            ) { paddingValues ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!isUsingTalkBack && (ttsStatus == TtsStatus.PERSIAN_MISSING_DATA || ttsStatus == TtsStatus.ERROR)) {
                        item(key = "tts_banner") {
                            PersianTtsMissingBanner(
                                onInstallPersianVoice = installPersianVoice,
                                onRefreshTts = { viewModel.refreshTtsEngine() }
                            )
                        }
                    }

                    if (isAlarmPlaying || isCallSequenceActive || firstDetectionTriggered || lastEmergencyStatus != null) {
                        item(key = "emergency_banner") {
                            EmergencyStatusBanner(
                                isAlarmPlaying = isAlarmPlaying,
                                isCallSequenceActive = isCallSequenceActive,
                                statusText = lastEmergencyStatus ?: "هشدار فعال شد",
                                onStopAlarm = { viewModel.stopAlarm() },
                                onStopCallSequence = { viewModel.stopCallSequence() },
                                onRearm = { viewModel.rearmFirstDetectionTrigger() }
                            )
                        }
                    }

                    if (cameraError != null) {
                        item(key = "camera_error") {
                            CameraErrorBanner(
                                message = cameraError!!,
                                onDismiss = { viewModel.updateCameraError(null) }
                            )
                        }
                    }

                    item(key = "camera_card") {
                        CameraViewportCard(
                            hasCameraPermission = hasCameraPermission,
                            batterySaverHidePreview = preferences.batterySaverHidePreview,
                            onPreviewReady = { previewViewRef = it },
                            onRequestPermission = onRequestPermission
                        )
                    }

                    item(key = "spoken_card") {
                        SpokenPhraseCard(
                            spokenText = lastSpokenText,
                            speechEnabled = preferences.speechEnabled,
                            hasEnabledCategories = preferences.enabledCategories.isNotEmpty(),
                            isUsingTalkBack = isUsingTalkBack
                        )
                    }

                    if (detectedItems.isEmpty()) {
                        item(key = "empty_detection") {
                            EmptyDetectionCard(
                                isPaused = false,
                                hasEnabledCategories = preferences.enabledCategories.isNotEmpty()
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = detectedItems.take(4),
                            key = { _, item -> item.labelFa }
                        ) { index, item ->
                            val thumbPath = if (item.category == ObjectCategory.CUSTOM) {
                                customThumbByLabel[item.labelFa]
                            } else {
                                null
                            }
                            DetectedItemRow(
                                rank = index + 1,
                                item = item,
                                customThumbnailPath = thumbPath,
                                onTapSpeak = { viewModel.speakSingleLabel(item.labelFa) }
                            )
                        }
                    }

                    item(key = "category_grid_header") {
                        Text(
                            text = "چه چیزهایی را بگویم؟",
                            color = TextSecondary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    item(key = "category_grid") {
                        SimpleCategoryGrid(
                            enabledCategories = preferences.enabledCategories,
                            onToggleCategory = { viewModel.toggleCategory(it, announce = true) },
                            customObjects = customObjects,
                            onToggleCustomObject = { id, enabled ->
                                viewModel.setCustomObjectEnabled(id, enabled, announce = true)
                            },
                            onAddCustomObjectClick = {
                                showAddCustomDialog = true
                            }
                        )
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
                    isPaused = false,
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
    useFrontCamera: Boolean,
    torchMode: TorchMode,
    isTorchOn: Boolean,
    onCycleTorchMode: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    Surface(
        color = SurfaceDark.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, SurfaceBorder),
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black
                )
                Surface(
                    color = SafeGreenDark,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, SafeGreen)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(SafeGreen, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (useFrontCamera) "سلفی" else "اصلی",
                            color = SafeGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Always-visible Flashlight button (defaults to Auto in dark)
                Surface(
                    color = if (isTorchOn || torchMode != TorchMode.OFF) {
                        AmberPrimary.copy(alpha = 0.2f)
                    } else {
                        SurfaceElevated
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.5.dp,
                        when {
                            isTorchOn || torchMode == TorchMode.ON -> AmberPrimary
                            torchMode == TorchMode.AUTO_DARK -> RadarCyan
                            else -> SurfaceBorder
                        }
                    ),
                    modifier = Modifier
                        .height(52.dp)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCycleTorchMode()
                        }
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            stateDescription = torchMode.titleFa
                            contentDescription = if (useFrontCamera) {
                                "دکمه چراغ قوه. حالت فعلی: ${torchMode.titleFa}. برای تغییر حالت ضربه بزنید. فلاش روی دوربین اصلی فعال می‌شود"
                            } else {
                                "دکمه چراغ قوه. حالت فعلی: ${torchMode.titleFa}. برای تغییر به روشن، خاموش یا خودکار ضربه بزنید"
                            }
                        }
                        .testTag("btn_toggle_torch")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = when (torchMode) {
                                TorchMode.OFF -> Icons.Rounded.FlashlightOff
                                TorchMode.AUTO_DARK -> Icons.Rounded.FlashAuto
                                TorchMode.ON -> Icons.Rounded.FlashOn
                            },
                            contentDescription = null,
                            tint = when {
                                isTorchOn || torchMode == TorchMode.ON -> AmberPrimary
                                torchMode == TorchMode.AUTO_DARK -> RadarCyan
                                else -> TextSecondary
                            },
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = torchMode.shortTitleFa,
                            color = when {
                                isTorchOn || torchMode == TorchMode.ON -> AmberPrimary
                                torchMode == TorchMode.AUTO_DARK -> RadarCyan
                                else -> TextSecondary
                            },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, AmberPrimary.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .height(52.dp)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenSettings()
                        }
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = "باز کردن تنظیمات و یاد دادن شیء جدید"
                        }
                        .testTag("btn_open_settings")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = AmberPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "تنظیم",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchCameraBottomBar(
    useFrontCamera: Boolean,
    onToggleCamera: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    Surface(
        color = SurfaceDark.copy(alpha = 0.98f),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        border = BorderStroke(1.5.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleCamera()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (useFrontCamera) RadarCyan else AmberPrimary,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = if (useFrontCamera) {
                            "دوربین سلفی روشن است. برای رفتن به دوربین اصلی ضربه بزنید"
                        } else {
                            "دوربین اصلی روشن است. برای رفتن به دوربین سلفی ضربه بزنید"
                        }
                    }
                    .testTag("btn_switch_camera")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cameraswitch,
                    contentDescription = null,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (useFrontCamera) "دوربین اصلی" else "دوربین سلفی",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
