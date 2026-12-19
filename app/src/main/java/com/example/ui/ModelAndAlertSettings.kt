package com.example.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.ModelResolutionPreset
import com.example.model.UserPreferences
import com.example.service.EmergencyActionManager
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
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
import kotlin.math.roundToInt

@Composable
fun ModelSettingsSection(
    preferences: UserPreferences,
    activeVisionEngineLabel: String,
    isThermalThrottling: Boolean,
    onSetConfidenceThreshold: (Float) -> Unit,
    onSetScanInterval: (Long) -> Unit,
    onSetMaxLabelsToSpeak: (Int) -> Unit,
    onSetModelResolution: (ModelResolutionPreset) -> Unit,
    onResetModelSettings: () -> Unit
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = AmberPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "تنظیمات مدل بینایی (YOLOv8n)",
                        color = TextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                OutlinedButton(
                    onClick = onResetModelSettings,
                    border = BorderStroke(1.dp, WarningOrange),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("btn_reset_model_settings")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = "بازنشانی تنظیمات مدل",
                        tint = WarningOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ریست مدل",
                        color = WarningOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Surface(
                color = if (isThermalThrottling) DangerRedContainer else SafeGreenDark.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isThermalThrottling) WarningOrange else SafeGreen.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isThermalThrottling) {
                        "$activeVisionEngineLabel • محافظت حرارتی فعال (کاهش خودکار مصرف)"
                    } else {
                        "موتور فعال: $activeVisionEngineLabel • کنترل حرارت فعال"
                    },
                    color = if (isThermalThrottling) WarningOrange else SafeGreen,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }

            var confSlider by remember(preferences.confidenceThreshold) {
                mutableFloatStateOf(preferences.confidenceThreshold)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("حداقل اطمینان (Confidence)", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = "${(confSlider * 100f).roundToInt()}٪",
                        color = AmberPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Slider(
                    value = confSlider,
                    onValueChange = { confSlider = it },
                    onValueChangeFinished = {
                        val snapped = ((confSlider * 20f).roundToInt() / 20f).coerceIn(0.30f, 0.90f)
                        confSlider = snapped
                        onSetConfidenceThreshold(snapped)
                    },
                    valueRange = 0.30f..0.90f,
                    colors = SliderDefaults.colors(
                        thumbColor = AmberPrimary,
                        activeTrackColor = AmberPrimary,
                        inactiveTrackColor = SurfaceDark
                    ),
                    modifier = Modifier
                        .semantics {
                            contentDescription = "تنظیم حداقل اطمینان تشخیص، مقدار فعلی ${(confSlider * 100f).roundToInt()} درصد"
                        }
                        .testTag("slider_model_confidence")
                )
            }

            var intervalSlider by remember(preferences.scanIntervalMs) {
                mutableFloatStateOf(preferences.scanIntervalMs.toFloat())
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("فاصله اسکن دوربین", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = "${intervalSlider.roundToInt()} ms",
                        color = RadarCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Slider(
                    value = intervalSlider,
                    onValueChange = { intervalSlider = it },
                    onValueChangeFinished = {
                        val snapped = ((intervalSlider / 100f).roundToInt() * 100L).coerceIn(300L, 3000L)
                        intervalSlider = snapped.toFloat()
                        onSetScanInterval(snapped)
                    },
                    valueRange = 300f..3000f,
                    colors = SliderDefaults.colors(
                        thumbColor = RadarCyan,
                        activeTrackColor = RadarCyan,
                        inactiveTrackColor = SurfaceDark
                    ),
                    modifier = Modifier
                        .semantics {
                            contentDescription = "تنظیم فاصله اسکن دوربین، مقدار فعلی ${intervalSlider.roundToInt()} میلی‌ثانیه"
                        }
                        .testTag("slider_model_interval")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(2, 4, 6, 8).forEach { count ->
                    CompactChip(
                        label = "$count شیء",
                        selected = preferences.maxLabelsToSpeak == count,
                        onClick = { onSetMaxLabelsToSpeak(count) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("max_labels_$count")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ModelResolutionPreset.entries.forEach { preset ->
                    CompactChip(
                        label = preset.shortTitleFa,
                        selected = preferences.modelResolution == preset,
                        onClick = { onSetModelResolution(preset) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("res_preset_${preset.id}")
                    )
                }
            }
        }
    }
}

@Composable
fun AlertsTabContent(
    preferences: UserPreferences,
    firstDetectionTriggered: Boolean,
    lastEmergencyStatus: String?,
    onSetAlarmOnFirstDetection: (Boolean) -> Unit,
    onSetSmsOnFirstDetection: (Boolean) -> Unit,
    onSetCallOnFirstDetection: (Boolean) -> Unit,
    onSetEmergencyPhoneNumber: (String) -> Unit,
    onRearmFirstDetection: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasSmsPerm by remember { mutableStateOf(EmergencyActionManager.hasSmsPermission(context)) }
    var hasCallPerm by remember { mutableStateOf(EmergencyActionManager.hasCallPermission(context)) }
    var hasPhoneStatePerm by remember { mutableStateOf(EmergencyActionManager.hasPhoneStatePermission(context)) }
    var permissionFeedback by remember { mutableStateOf<String?>(null) }
    var showGuideExpanded by remember {
        mutableStateOf(!hasSmsPerm || !hasCallPerm || !hasPhoneStatePerm)
    }

    val refreshPermissions = {
        hasSmsPerm = EmergencyActionManager.hasSmsPermission(context)
        hasCallPerm = EmergencyActionManager.hasCallPermission(context)
        hasPhoneStatePerm = EmergencyActionManager.hasPhoneStatePermission(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        refreshPermissions()
        val smsGranted = results[Manifest.permission.SEND_SMS] ?: hasSmsPerm
        val callGranted = results[Manifest.permission.CALL_PHONE] ?: hasCallPerm
        val stateGranted = results[Manifest.permission.READ_PHONE_STATE] ?: hasPhoneStatePerm
        permissionFeedback = when {
            smsGranted && callGranted && stateGranted -> "همه مجوزهای پیامک، تماس و بررسی وضعیت تماس فعال شدند."
            !smsGranted || !callGranted -> "برخی مجوزها مسدود ماندند؛ در اندروید ۱۳+ از گزینه تنظیمات برنامه (Allow restricted) استفاده کنید."
            else -> "پیامک و تماس فعال است؛ برای تشخیص خودکار قطع تماس، مجوز وضعیت تلفن را نیز تایید کنید."
        }
    }

    val parsedNumbers = remember(preferences.emergencyPhoneNumber) {
        EmergencyActionManager.parsePhoneNumbers(preferences.emergencyPhoneNumber)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        var phoneDraft by remember(preferences.emergencyPhoneNumber) {
            mutableStateOf(preferences.emergencyPhoneNumber)
        }
        OutlinedTextField(
            value = phoneDraft,
            onValueChange = { value ->
                phoneDraft = value
                onSetEmergencyPhoneNumber(value)
            },
            label = { Text("شماره‌های اضطراری (جداشده با کاما)") },
            placeholder = { Text("09121112233, 09354445566") },
            supportingText = {
                Text(
                    text = if (parsedNumbers.isEmpty()) {
                        "می‌توانید چند شماره را با کاما (,) یا (،) وارد کنید"
                    } else {
                        "${parsedNumbers.size} شماره معتبر: پیامک به همه و تماس زنجیره‌ای با اولویت"
                    },
                    color = if (parsedNumbers.isEmpty()) TextSecondary else SafeGreen,
                    fontSize = 11.sp
                )
            },
            singleLine = false,
            maxLines = 2,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AmberPrimary,
                unfocusedBorderColor = SurfaceBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedLabelColor = AmberPrimary,
                unfocusedLabelColor = TextSecondary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_emergency_phone")
        )

        AlertSwitchTile(
            icon = Icons.Default.NotificationsActive,
            title = "آلارم بلند در اولین تشخیص",
            subtitle = "پیش‌فرض خاموش • پخش آژیر هشدار هنگام اولین تشخیص",
            checked = preferences.alarmOnFirstDetection,
            permissionOk = true,
            onCheckedChange = onSetAlarmOnFirstDetection,
            testTag = "switch_alarm_first"
        )

        AlertSwitchTile(
            icon = Icons.Default.Sms,
            title = "پیامک به همه شماره‌ها",
            subtitle = if (hasSmsPerm) "ارسال پیامک هم‌زمان به تمام شماره‌های ثبت‌شده"
            else "پیش‌فرض خاموش • نیازمند مجوز SEND_SMS",
            checked = preferences.smsOnFirstDetection,
            permissionOk = hasSmsPerm,
            onCheckedChange = { wantEnable ->
                onSetSmsOnFirstDetection(wantEnable)
                if (wantEnable && !hasSmsPerm) {
                    permLauncher.launch(arrayOf(Manifest.permission.SEND_SMS))
                }
            },
            testTag = "switch_sms_first"
        )

        AlertSwitchTile(
            icon = Icons.Default.Call,
            title = "تماس زنجیره‌ای خودکار",
            subtitle = if (hasCallPerm) {
                "تماس با نفر اول؛ در صورت قطع کردن یا عدم موفقیت، تماس خودکار با شماره بعدی"
            } else {
                "پیش‌فرض خاموش • نیازمند مجوز CALL_PHONE و وضعیت تماس"
            },
            checked = preferences.callOnFirstDetection,
            permissionOk = hasCallPerm,
            onCheckedChange = { wantEnable ->
                onSetCallOnFirstDetection(wantEnable)
                if (wantEnable && (!hasCallPerm || !hasPhoneStatePerm)) {
                    permLauncher.launch(
                        arrayOf(
                            Manifest.permission.CALL_PHONE,
                            Manifest.permission.READ_PHONE_STATE
                        )
                    )
                }
            },
            testTag = "switch_call_first"
        )

        if (firstDetectionTriggered || lastEmergencyStatus != null) {
            OutlinedButton(
                onClick = onRearmFirstDetection,
                border = BorderStroke(1.dp, SafeGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_rearm_alert_in_settings")
            ) {
                Text(
                    text = "آماده‌باش مجدد هشدار برای تشخیص بعدی",
                    color = SafeGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Collapsible Android 13+ Allow Restricted Settings & Permissions Card
        val allGranted = hasSmsPerm && hasCallPerm && hasPhoneStatePerm
        Surface(
            color = if (allGranted) SafeGreenDark.copy(alpha = 0.45f) else DangerRedContainer.copy(alpha = 0.5f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (allGranted) SafeGreen.copy(alpha = 0.5f) else WarningOrange.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { showGuideExpanded = !showGuideExpanded }
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            stateDescription = if (showGuideExpanded) "راهنما باز" else "راهنما بسته"
                            contentDescription = if (allGranted) {
                                "مجوزها کامل است. برای نمایش یا بستن راهنما ضربه بزنید"
                            } else {
                                "تنظیم مجوزها و راهنمای Allow restricted. برای نمایش یا بستن راهنما ضربه بزنید"
                            }
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = if (allGranted) SafeGreen else WarningOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (allGranted) "مجوزها کامل است (Allow restricted)"
                            else "تنظیم مجوزها و راهنمای Allow restricted",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = if (showGuideExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = TextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PermPill("پیامک", hasSmsPerm, Modifier.weight(1f))
                    PermPill("تماس", hasCallPerm, Modifier.weight(1f))
                    PermPill("تشخیص قطع", hasPhoneStatePerm, Modifier.weight(1f))
                }

                AnimatedVisibility(visible = showGuideExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (permissionFeedback != null) {
                            Text(
                                text = permissionFeedback!!,
                                color = AmberPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "در اندروید ۱۳+ پس از نصب مستقیم:\n" +
                                "۱) دکمه «درخواست مجوز» را بزنید.\n" +
                                "۲) اگر مسدود بود، «تنظیمات برنامه» را باز کرده، از سه‌نقطه بالا (⋮) گزینه Allow restricted settings را بزنید و در Permissions دسترسی SMS و Phone را روشن کنید.",
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 18.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    permLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.SEND_SMS,
                                            Manifest.permission.CALL_PHONE,
                                            Manifest.permission.READ_PHONE_STATE
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberPrimary,
                                    contentColor = Color.Black
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_request_emergency_perms")
                            ) {
                                Text("درخواست مجوز", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = {
                                    EmergencyActionManager.openAppSettingsForRestrictedPermissions(context)
                                },
                                border = BorderStroke(1.dp, RadarCyan),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(48.dp)
                                    .testTag("btn_open_restricted_settings")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = RadarCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "تنظیمات (Allow restricted)",
                                    color = RadarCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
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
private fun CompactChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) AmberPrimary else SurfaceDark,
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
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                color = if (selected) Color.Black else TextPrimary,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AlertSwitchTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    permissionOk: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        color = if (checked) DangerRedContainer.copy(alpha = 0.55f) else SurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            when {
                checked && !permissionOk -> WarningOrange
                checked -> DangerRed
                else -> SurfaceBorder
            }
        ),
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) DangerRed else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        color = if (!permissionOk && checked) WarningOrange else TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = DangerRed
                ),
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
}

@Composable
private fun PermPill(label: String, granted: Boolean, modifier: Modifier = Modifier) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (granted) SafeGreen else DangerRed),
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "وضعیت مجوز $label: ${if (granted) "فعال و مجاز" else "غیرفعال یا مسدود"}"
        }
    ) {
        Text(
            text = if (granted) "$label: ✓" else "$label: ✕",
            color = if (granted) SafeGreen else DangerRed,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}
