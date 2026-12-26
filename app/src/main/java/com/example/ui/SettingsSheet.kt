package com.example.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CustomObjectSummary
import com.example.model.ModelResolutionPreset
import com.example.model.ObjectCategory
import com.example.model.StandbyTimeoutPreset
import com.example.model.TorchMode
import com.example.model.TtsEnginePreference
import com.example.model.UserPreferences
import com.example.service.CapturedStorageStats
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.SafeGreenDark
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningOrange
import java.util.Locale

private enum class SettingsTab(val id: String, val labelFa: String, val icon: ImageVector) {
    SPEECH("speech", "صدا", Icons.AutoMirrored.Filled.VolumeUp),
    MODEL("model", "اشیاء", Icons.Default.Tune),
    ALERTS("alerts", "هشدار", Icons.Default.NotificationsActive),
    POWER("power", "دوربین", Icons.Default.BatterySaver)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    preferences: UserPreferences,
    firstDetectionTriggered: Boolean,
    lastEmergencyStatus: String?,
    capturedStorageStats: CapturedStorageStats,
    isIgnoringBatteryOptimizations: Boolean,
    activeVisionEngineLabel: String,
    isThermalThrottling: Boolean,
    customObjects: List<CustomObjectSummary>,
    onOpenHomeAddCustom: () -> Unit,
    onManageCustomObjectFromSettings: (CustomObjectSummary) -> Unit,
    onDismiss: () -> Unit,
    onSetSpeechEnabled: (Boolean) -> Unit,
    onSetSpeechSpeed: (Float, Boolean) -> Unit,
    onToggleCategory: (ObjectCategory) -> Unit,
    onEnableAllCategories: () -> Unit,
    onToggleIndividualLabel: (ObjectCategory, String) -> Unit,
    onSetCategoryIndividualLabels: (ObjectCategory, Boolean) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetStandbyTimeout: (StandbyTimeoutPreset) -> Unit,
    onEnterStandbyNow: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onSetCapturePhotoOnDetection: (Boolean) -> Unit,
    onClearCapturedPhotos: () -> Unit,
    onSetScanInterval: (Long) -> Unit,
    onSetConfidenceThreshold: (Float) -> Unit,
    onSetMaxLabelsToSpeak: (Int) -> Unit,
    onSetModelResolution: (ModelResolutionPreset) -> Unit,
    onResetModelSettings: () -> Unit,
    onSetAlarmOnFirstDetection: (Boolean) -> Unit,
    onSetSmsOnFirstDetection: (Boolean) -> Unit,
    onSetCallOnFirstDetection: (Boolean) -> Unit,
    onSetEmergencyPhoneNumber: (String) -> Unit,
    onRearmFirstDetection: () -> Unit,
    onToggleAutoMaxVolume: (Boolean) -> Unit,
    onToggleEnglishFallback: (Boolean) -> Unit,
    onSetTorchMode: (TorchMode) -> Unit,
    onSetTtsEngine: (TtsEnginePreference) -> Unit,
    onOpenSystemTtsSettings: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableStateOf(SettingsTab.SPEECH) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تنظیمات دیدبان",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = AmberPrimary
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_close_settings_top")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن تنظیمات",
                            tint = TextSecondary
                        )
                    }
                }

                // Categorized 4-Tab Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SettingsTab.entries.forEach { tab ->
                        val active = selectedTab == tab
                        Surface(
                            color = if (active) AmberPrimary else SurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = if (active) null else BorderStroke(1.dp, SurfaceBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .clickable { selectedTab = tab }
                                .semantics(mergeDescendants = true) {
                                    role = Role.Tab
                                    selected = active
                                    stateDescription = if (active) "انتخاب‌شده" else "غیرفعال"
                                    contentDescription = "بخش ${tab.labelFa}"
                                }
                                .testTag("settings_tab_${tab.id}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (active) Color.Black else RadarCyan,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = tab.labelFa,
                                    color = if (active) Color.Black else TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Tab Body (fits neatly per category without endless scroll)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    AnimatedContent(targetState = selectedTab, label = "settings_tab") { tab ->
                        when (tab) {
                            SettingsTab.SPEECH -> SpeechTabContent(
                                preferences = preferences,
                                onSetSpeechEnabled = onSetSpeechEnabled,
                                onSetSpeechSpeed = onSetSpeechSpeed,
                                onToggleAutoMaxVolume = onToggleAutoMaxVolume,
                                onToggleEnglishFallback = onToggleEnglishFallback,
                                onSetTtsEngine = onSetTtsEngine,
                                onOpenSystemTtsSettings = onOpenSystemTtsSettings
                            )

                            SettingsTab.MODEL -> CategoriesAndModelTabContent(
                                preferences = preferences,
                                activeVisionEngineLabel = activeVisionEngineLabel,
                                isThermalThrottling = isThermalThrottling,
                                customObjects = customObjects,
                                onOpenHomeAddCustom = onOpenHomeAddCustom,
                                onManageCustomObjectFromSettings = onManageCustomObjectFromSettings,
                                onToggleCategory = onToggleCategory,
                                onEnableAllCategories = onEnableAllCategories,
                                onToggleIndividualLabel = onToggleIndividualLabel,
                                onSetCategoryIndividualLabels = onSetCategoryIndividualLabels,
                                onSetConfidenceThreshold = onSetConfidenceThreshold,
                                onSetScanInterval = onSetScanInterval,
                                onSetMaxLabelsToSpeak = onSetMaxLabelsToSpeak,
                                onSetModelResolution = onSetModelResolution,
                                onResetModelSettings = onResetModelSettings
                            )

                            SettingsTab.ALERTS -> AlertsTabContent(
                                preferences = preferences,
                                firstDetectionTriggered = firstDetectionTriggered,
                                lastEmergencyStatus = lastEmergencyStatus,
                                onSetAlarmOnFirstDetection = onSetAlarmOnFirstDetection,
                                onSetSmsOnFirstDetection = onSetSmsOnFirstDetection,
                                onSetCallOnFirstDetection = onSetCallOnFirstDetection,
                                onSetEmergencyPhoneNumber = onSetEmergencyPhoneNumber,
                                onRearmFirstDetection = onRearmFirstDetection
                            )

                            SettingsTab.POWER -> PowerAndTorchTabContent(
                                preferences = preferences,
                                capturedStorageStats = capturedStorageStats,
                                isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations,
                                onToggleBatterySaver = onToggleBatterySaver,
                                onSetKeepScreenOn = onSetKeepScreenOn,
                                onSetStandbyTimeout = onSetStandbyTimeout,
                                onEnterStandbyNow = onEnterStandbyNow,
                                onOpenBatterySettings = onOpenBatterySettings,
                                onSetCapturePhotoOnDetection = onSetCapturePhotoOnDetection,
                                onClearCapturedPhotos = onClearCapturedPhotos,
                                onSetTorchMode = onSetTorchMode
                            )
                        }
                    }
                }

                // Sticky Confirm Button
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberPrimary,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("btn_close_settings")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ذخیره و بازگشت",
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeechTabContent(
    preferences: UserPreferences,
    onSetSpeechEnabled: (Boolean) -> Unit,
    onSetSpeechSpeed: (Float, Boolean) -> Unit,
    onToggleAutoMaxVolume: (Boolean) -> Unit,
    onToggleEnglishFallback: (Boolean) -> Unit,
    onSetTtsEngine: (TtsEnginePreference) -> Unit,
    onOpenSystemTtsSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ToggleRowCard(
            title = if (preferences.speechEnabled) "گویش صوتی فعال است" else "گویش صوتی غیرفعال (حالت بی‌صدا)",
            subtitle = "برای نمایش صرفاً متنی اشیاء یا استفاده بی‌صدا از هشدارها خاموش کنید",
            checked = preferences.speechEnabled,
            onCheckedChange = onSetSpeechEnabled,
            icon = if (preferences.speechEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
            testTag = "switch_speech_enabled"
        )

        Surface(
            color = SurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, SurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                var sliderSpeed by remember(preferences.speechSpeed) {
                    mutableFloatStateOf(preferences.speechSpeed)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("سرعت خواندن", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = String.format(Locale.US, "%.1fx", sliderSpeed),
                        color = AmberPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Slider(
                    value = sliderSpeed,
                    onValueChange = { sliderSpeed = it },
                    onValueChangeFinished = { onSetSpeechSpeed(sliderSpeed, preferences.speechEnabled) },
                    valueRange = 0.7f..2.2f,
                    colors = SliderDefaults.colors(
                        thumbColor = AmberPrimary,
                        activeTrackColor = AmberPrimary,
                        inactiveTrackColor = SurfaceDark
                    ),
                    modifier = Modifier
                        .semantics {
                            contentDescription = "تنظیم سرعت خواندن، مقدار فعلی ${String.format(Locale.US, "%.1f", sliderSpeed)} برابر"
                        }
                        .testTag("slider_speech_speed")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PresetPill("معمولی ۱.۰", preferences.speechSpeed in 0.85f..1.15f, { onSetSpeechSpeed(1.0f, preferences.speechEnabled) }, Modifier.weight(1f).testTag("speed_normal"))
                    PresetPill("سریع ۱.۴", preferences.speechSpeed in 1.16f..1.6f, { onSetSpeechSpeed(1.4f, preferences.speechEnabled) }, Modifier.weight(1f).testTag("speed_fast"))
                    PresetPill("خیلی سریع ۱.۸", preferences.speechSpeed > 1.6f, { onSetSpeechSpeed(1.8f, preferences.speechEnabled) }, Modifier.weight(1f).testTag("speed_very_fast"))
                }
            }
        }

        Surface(
            color = SurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, SurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "موتور صوتی",
                    color = TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "وقتی تاک‌بک روشن است، به‌طور پیش‌فرض فقط با صدای خود تاک‌بک می‌خواند تا دو صدا قاطی نشوند.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TtsEnginePreference.entries.forEach { engine ->
                        PresetPill(
                            label = engine.shortTitleFa,
                            selected = preferences.ttsEnginePreference == engine,
                            onClick = { onSetTtsEngine(engine) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tts_engine_${engine.id}")
                        )
                    }
                }
            }
        }

        ToggleRowCard(
            title = "تضمین بلندی صدا در محیط بیرون",
            subtitle = "افزایش خودکار صدای رسانه در صورت کم بودن",
            checked = preferences.autoMaxVolume,
            onCheckedChange = onToggleAutoMaxVolume,
            testTag = "switch_auto_max_volume"
        )

        ToggleRowCard(
            title = "گویش فینگلیسی روی انگلیسی در نبود فارسی",
            subtitle = "اگر موتور صوتی فارسی نداشته باشد، کلمات فارسی را فینگلیسی روی صدای انگلیسی می‌خواند",
            checked = preferences.allowEnglishFallback,
            onCheckedChange = onToggleEnglishFallback,
            testTag = "switch_english_fallback"
        )

        OutlinedButton(
            onClick = onOpenSystemTtsSettings,
            border = BorderStroke(1.dp, RadarCyan),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("btn_system_tts_settings")
        ) {
            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("تنظیمات موتور گفتار سیستم", color = RadarCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CategoriesAndModelTabContent(
    preferences: UserPreferences,
    activeVisionEngineLabel: String,
    isThermalThrottling: Boolean,
    customObjects: List<CustomObjectSummary>,
    onOpenHomeAddCustom: () -> Unit,
    onManageCustomObjectFromSettings: (CustomObjectSummary) -> Unit,
    onToggleCategory: (ObjectCategory) -> Unit,
    onEnableAllCategories: () -> Unit,
    onToggleIndividualLabel: (ObjectCategory, String) -> Unit,
    onSetCategoryIndividualLabels: (ObjectCategory, Boolean) -> Unit,
    onSetConfidenceThreshold: (Float) -> Unit,
    onSetScanInterval: (Long) -> Unit,
    onSetMaxLabelsToSpeak: (Int) -> Unit,
    onSetModelResolution: (ModelResolutionPreset) -> Unit,
    onResetModelSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeCustomObjectsShortcutCard(
            customObjects = customObjects,
            onOpenHomeAddCustom = onOpenHomeAddCustom,
            onManageCustomObject = onManageCustomObjectFromSettings
        )

        CategoriesPickerSection(
            preferences = preferences,
            onToggleCategory = onToggleCategory,
            onEnableAllCategories = onEnableAllCategories,
            onToggleIndividualLabel = onToggleIndividualLabel,
            onSetCategoryIndividualLabels = onSetCategoryIndividualLabels
        )

        ModelSettingsSection(
            preferences = preferences,
            activeVisionEngineLabel = activeVisionEngineLabel,
            isThermalThrottling = isThermalThrottling,
            onSetConfidenceThreshold = onSetConfidenceThreshold,
            onSetScanInterval = onSetScanInterval,
            onSetMaxLabelsToSpeak = onSetMaxLabelsToSpeak,
            onSetModelResolution = onSetModelResolution,
            onResetModelSettings = onResetModelSettings
        )
    }
}

@Composable
private fun PowerAndTorchTabContent(
    preferences: UserPreferences,
    capturedStorageStats: CapturedStorageStats,
    isIgnoringBatteryOptimizations: Boolean,
    onToggleBatterySaver: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetStandbyTimeout: (StandbyTimeoutPreset) -> Unit,
    onEnterStandbyNow: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onSetCapturePhotoOnDetection: (Boolean) -> Unit,
    onClearCapturedPhotos: () -> Unit,
    onSetTorchMode: (TorchMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Battery Restriction Card
        Surface(
            color = if (isIgnoringBatteryOptimizations) SafeGreenDark.copy(alpha = 0.4f) else SurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (isIgnoringBatteryOptimizations) SafeGreen else WarningOrange
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_battery_restriction_status")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isIgnoringBatteryOptimizations) Icons.Default.Check else Icons.Default.BatteryAlert,
                        contentDescription = null,
                        tint = if (isIgnoringBatteryOptimizations) SafeGreen else WarningOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isIgnoringBatteryOptimizations) {
                            "محدودیت باتری غیرفعال است (بهینه)"
                        } else {
                            "هشدار: محدودیت باتری فعال است"
                        },
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = if (isIgnoringBatteryOptimizations) {
                        "سیستم اجازه توقف ناگهانی دیدبان در حالت استندبای و نگهبانی را نخواهد داد."
                    } else {
                        "برای عملکرد بدون وقفه در استندبای و نگهبانی، گزینه باتری برنامه را روی «بدون محدودیت / Unrestricted» بگذارید."
                    },
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
                OutlinedButton(
                    onClick = onOpenBatterySettings,
                    border = BorderStroke(1.dp, if (isIgnoringBatteryOptimizations) SafeGreen else WarningOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = if (isIgnoringBatteryOptimizations) {
                                "بازبینی تنظیمات محدودیت باتری دیدبان"
                            } else {
                                "غیرفعال کردن محدودیت باتری دیدبان در تنظیمات سیستم"
                            }
                        }
                        .testTag("btn_battery_restriction_settings")
                ) {
                    Text(
                        text = if (isIgnoringBatteryOptimizations) "مشاهده تنظیمات باتری" else "تنظیم بدون محدودیت باتری",
                        color = if (isIgnoringBatteryOptimizations) SafeGreen else WarningOrange,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        ToggleRowCard(
            title = "روشن نگه داشتن صفحه (جلوگیری از قفل)",
            subtitle = "صفحه گوشی خاموش و قفل نمی‌شود تا دوربین و هشدارها پیوسته کار کنند",
            checked = preferences.keepScreenOn,
            onCheckedChange = onSetKeepScreenOn,
            icon = Icons.Default.ScreenLockPortrait,
            testTag = "switch_keep_screen_on"
        )

        if (preferences.keepScreenOn) {
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.NightlightRound,
                            contentDescription = null,
                            tint = RadarCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "حالت استندبای سیاه و کم‌نور",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = "پس از این زمان بدون لمس، صفحه سیاه و کم‌نور می‌شود و با یک لمس دوباره روشن می‌گردد:",
                        color = TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StandbyTimeoutPreset.entries.forEach { preset ->
                            PresetPill(
                                label = preset.shortTitleFa,
                                selected = preferences.standbyTimeout == preset,
                                onClick = { onSetStandbyTimeout(preset) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("standby_preset_${preset.id}")
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onEnterStandbyNow,
                        border = BorderStroke(1.dp, RadarCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "ورود فوری به حالت استندبای سیاه و کم‌نور"
                            }
                            .testTag("btn_enter_standby_now")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NightlightRound,
                            contentDescription = null,
                            tint = RadarCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ورود فوری به استندبای",
                            color = RadarCyan,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        ToggleRowCard(
            title = "ذخیره خودکار عکس هنگام تشخیص",
            subtitle = "پیش‌فرض خاموش • در گالری (Pictures/Didban) ذخیره می‌شود و در صورت کمبود حافظه، قدیمی‌ترین عکس‌ها خودکار پاک می‌شوند",
            checked = preferences.capturePhotoOnDetection,
            onCheckedChange = onSetCapturePhotoOnDetection,
            icon = Icons.Default.CameraAlt,
            testTag = "switch_capture_on_detection"
        )

        Surface(
            color = SurfaceElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val mb = capturedStorageStats.totalBytes / (1024f * 1024f)
                Text(
                    text = String.format(
                        Locale.US,
                        "ذخیره‌شده: %d عکس (%.1f MB)",
                        capturedStorageStats.count,
                        mb
                    ),
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                if (capturedStorageStats.count > 0) {
                    OutlinedButton(
                        onClick = onClearCapturedPhotos,
                        border = BorderStroke(1.dp, DangerRed),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("btn_clear_captured_photos")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = DangerRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("پاک کردن", color = DangerRed, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        ToggleRowCard(
            title = "حالت ذخیره باتری (مخفی کردن دوربین)",
            subtitle = "تصویر زنده روی صفحه رندر نمی‌شود تا گرما و مصرف باتری به حداقل برسد",
            checked = preferences.batterySaverHidePreview,
            onCheckedChange = onToggleBatterySaver,
            icon = Icons.Default.BatterySaver,
            testTag = "switch_battery_saver"
        )

        Surface(
            color = SurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SurfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FlashOn, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حالت چراغ‌قوه (فلش)", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }

                TorchMode.entries.forEach { mode ->
                    val selected = preferences.torchMode == mode
                    val modeIcon = when (mode) {
                        TorchMode.OFF -> Icons.Default.FlashlightOff
                        TorchMode.AUTO_DARK -> Icons.Default.FlashAuto
                        TorchMode.ON -> Icons.Default.FlashOn
                    }
                    Surface(
                        color = if (selected) AmberPrimary.copy(alpha = 0.16f) else SurfaceDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) AmberPrimary else SurfaceBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable { onSetTorchMode(mode) }
                            .semantics(mergeDescendants = true) {
                                role = Role.RadioButton
                                this.selected = selected
                                stateDescription = if (selected) "انتخاب‌شده" else "غیرفعال"
                                contentDescription = "حالت چراغ قوه: ${mode.titleFa}"
                            }
                            .testTag("torch_mode_${mode.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = modeIcon,
                                    contentDescription = null,
                                    tint = if (selected) AmberPrimary else TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = mode.titleFa,
                                    color = TextPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) AmberPrimary else SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = if (selected) null else BorderStroke(1.dp, SurfaceBorder),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.RadioButton
                this.selected = selected
                stateDescription = if (selected) "انتخاب‌شده" else "انتخاب‌نشده"
                contentDescription = "$label، وضعیت: ${if (selected) "انتخاب‌شده" else "انتخاب‌نشده"}"
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                color = if (selected) Color.Black else TextPrimary,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ToggleRowCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    icon: ImageVector? = null
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (checked) AmberPrimary.copy(alpha = 0.45f) else SurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                stateDescription = if (checked) "فعال" else "غیرفعال"
                contentDescription = "$title. $subtitle"
            }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (checked) AmberPrimary else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column {
                    Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(subtitle, color = TextSecondary, fontSize = 11.5.sp, lineHeight = 16.sp)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = AmberPrimary
                ),
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeCustomObjectsShortcutCard(
    customObjects: List<CustomObjectSummary>,
    onOpenHomeAddCustom: () -> Unit,
    onManageCustomObject: (CustomObjectSummary) -> Unit
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_custom_objects_shortcut")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = AmberPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "اشیاء شخصی (${customObjects.size})",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Text(
                text = "افزودن خودکار چندزاویه، تغییر نام، دقت و حذف مستقیم از صفحه اول انجام می‌شود.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )

            if (customObjects.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    customObjects.forEach { entry ->
                        val thumb = remember(entry.thumbnailPath) {
                            entry.thumbnailPath?.let { path ->
                                try {
                                    BitmapFactory.decodeFile(path)?.asImageBitmap()
                                } catch (_: Exception) {
                                    null
                                }
                            }
                        }
                        Surface(
                            color = SurfaceDark,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (entry.enabled) SafeGreen.copy(alpha = 0.7f) else SurfaceBorder
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onManageCustomObject(entry) }
                                .semantics(mergeDescendants = true) {
                                    role = Role.Button
                                    contentDescription = "مدیریت ${entry.labelFa}"
                                }
                                .testTag("shortcut_custom_${entry.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, SurfaceBorder, RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (entry.enabled) SafeGreen else TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = entry.labelFa,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onOpenHomeAddCustom,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPrimary,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_settings_add_custom")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "افزودن شیء جدید",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeCustomObjectsShortcutCard(
    customObjects: List<CustomObjectSummary>,
    onOpenHomeAddCustom: () -> Unit,
    onManageCustomObject: (CustomObjectSummary) -> Unit
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_custom_objects_shortcut")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = AmberPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "اشیاء شخصی (${customObjects.size})",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Text(
                text = "افزودن خودکار چندزاویه، تغییر نام، دقت و حذف مستقیم از صفحه اول انجام می‌شود.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )

            if (customObjects.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    customObjects.forEach { entry ->
                        val thumb = remember(entry.thumbnailPath) {
                            entry.thumbnailPath?.let { path ->
                                try {
                                    BitmapFactory.decodeFile(path)?.asImageBitmap()
                                } catch (_: Exception) {
                                    null
                                }
                            }
                        }
                        Surface(
                            color = SurfaceDark,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (entry.enabled) SafeGreen.copy(alpha = 0.7f) else SurfaceBorder
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onManageCustomObject(entry) }
                                .semantics(mergeDescendants = true) {
                                    role = Role.Button
                                    contentDescription = "مدیریت ${entry.labelFa}"
                                }
                                .testTag("shortcut_custom_${entry.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, SurfaceBorder, RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (entry.enabled) SafeGreen else TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = entry.labelFa,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onOpenHomeAddCustom,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPrimary,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_settings_add_custom")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "افزودن شیء جدید",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

