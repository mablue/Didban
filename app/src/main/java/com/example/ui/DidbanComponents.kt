package com.example.ui

import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.ObjectCategory
import com.example.model.RecognizedItem
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.SafeGreenDark
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceVariantDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningOrange

@Composable
fun PersianTtsMissingBanner(
    onInstallPersianVoice: () -> Unit,
    onRefreshTts: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DangerRedContainer),
        border = BorderStroke(1.5.dp, DangerRed),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = AmberPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "صدای فارسی سیستم یافت نشد (پخش با فینگلیسی روی انگلیسی)",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onInstallPersianVoice,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberPrimary,
                        contentColor = Color.Black
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("btn_install_tts")
                ) {
                    Text("نصب صدا", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
                IconButton(
                    onClick = onRefreshTts,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_refresh_tts")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "بررسی مجدد صدای فارسی",
                        tint = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun EmergencyStatusBanner(
    isAlarmPlaying: Boolean,
    isCallSequenceActive: Boolean,
    statusText: String,
    onStopAlarm: () -> Unit,
    onStopCallSequence: () -> Unit,
    onRearm: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DangerRedContainer),
        border = BorderStroke(1.5.dp, if (isAlarmPlaying || isCallSequenceActive) DangerRed else WarningOrange),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                liveRegion = LiveRegionMode.Assertive
            }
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
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = if (isAlarmPlaying) DangerRed else AmberPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = statusText,
                    color = TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isAlarmPlaying) {
                    Button(
                        onClick = onStopAlarm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DangerRed,
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_stop_alarm")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("قطع آلارم", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                if (isCallSequenceActive) {
                    Button(
                        onClick = onStopCallSequence,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarningOrange,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_stop_call_seq")
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("توقف تماس", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                OutlinedButton(
                    onClick = onRearm,
                    border = BorderStroke(1.dp, SafeGreen),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_rearm_alert")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = SafeGreen, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("آماده‌باش مجدد", color = SafeGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CameraViewportCard(
    hasCameraPermission: Boolean,
    batterySaverHidePreview: Boolean,
    isPaused: Boolean,
    resolutionLabel: String,
    onPreviewReady: (PreviewView) -> Unit,
    onRequestPermission: () -> Unit,
    onTapRepeat: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sonar_pulse")
    val radarPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_wave"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(SurfaceElevated, SurfaceDark)
                )
            )
            .border(
                width = 1.dp,
                color = if (isPaused) SurfaceBorder else RadarCyan.copy(alpha = 0.45f),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(enabled = hasCameraPermission, onClick = onTapRepeat)
            .semantics {
                contentDescription = if (hasCameraPermission) {
                    "نمای دوربین. برای خواندن دوباره اشیاء روبرو ضربه بزنید"
                } else {
                    "نیاز به دسترسی دوربین"
                }
            }
            .testTag("viewport_tap_repeat"),
        contentAlignment = Alignment.Center
    ) {
        if (!hasCameraPermission) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = AmberPrimary,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = stringResource(R.string.camera_permission_required),
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberPrimary,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("btn_grant_camera")
                ) {
                    Text(stringResource(R.string.grant_permission), fontWeight = FontWeight.ExtraBold)
                }
            }
        } else if (batterySaverHidePreview) {
            // Animated sonar wave Canvas when preview is hidden
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.minDimension * 0.46f
                if (!isPaused) {
                    drawCircle(
                        color = SafeGreen.copy(alpha = (1f - radarPhase) * 0.35f),
                        radius = maxRadius * (0.25f + 0.75f * radarPhase),
                        center = center,
                        style = Stroke(width = 3f)
                    )
                }
                drawCircle(
                    color = SafeGreen.copy(alpha = 0.18f),
                    radius = maxRadius * 0.55f,
                    center = center,
                    style = Stroke(width = 1.5f)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BatterySaver,
                    contentDescription = null,
                    tint = SafeGreen,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = if (isPaused) "حالت ذخیره باتری (اسکن متوقف)"
                    else "حالت ذخیره باتری فعال — اسکن زنده با مصرف کم",
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.tap_to_repeat),
                    color = AmberPrimary,
                    fontSize = 12.sp
                )
            }
        } else {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).also { pv ->
                        onPreviewReady(pv)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            // Sleek scanner corner reticle overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 16.dp.toPx()
                val arm = 22.dp.toPx()
                val stroke = 2.8.dp.toPx()
                val reticleColor = if (isPaused) TextMuted else AmberPrimary
                // Top-left
                drawLine(reticleColor, Offset(inset, inset), Offset(inset + arm, inset), stroke, StrokeCap.Round)
                drawLine(reticleColor, Offset(inset, inset), Offset(inset, inset + arm), stroke, StrokeCap.Round)
                // Top-right
                drawLine(reticleColor, Offset(size.width - inset, inset), Offset(size.width - inset - arm, inset), stroke, StrokeCap.Round)
                drawLine(reticleColor, Offset(size.width - inset, inset), Offset(size.width - inset, inset + arm), stroke, StrokeCap.Round)
                // Bottom-left
                drawLine(reticleColor, Offset(inset, size.height - inset), Offset(inset + arm, size.height - inset), stroke, StrokeCap.Round)
                drawLine(reticleColor, Offset(inset, size.height - inset), Offset(inset, size.height - inset - arm), stroke, StrokeCap.Round)
                // Bottom-right
                drawLine(reticleColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - arm, size.height - inset), stroke, StrokeCap.Round)
                drawLine(reticleColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - arm), stroke, StrokeCap.Round)
            }

            Surface(
                color = SurfaceDark.copy(alpha = 0.82f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, SurfaceBorder),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp)
            ) {
                Text(
                    text = "$resolutionLabel  •  ${stringResource(R.string.tap_to_repeat)}",
                    color = AmberSoft,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun SpokenPhraseCard(
    spokenText: String,
    speechEnabled: Boolean,
    hasEnabledCategories: Boolean,
    onTapRepeat: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (speechEnabled) AmberPrimary.copy(alpha = 0.85f) else SurfaceBorder
        ),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    colors = if (speechEnabled) {
                        listOf(SurfaceElevated, AmberContainer.copy(alpha = 0.55f))
                    } else {
                        listOf(SurfaceElevated, SurfaceDark)
                    }
                )
            )
            .clickable(onClick = onTapRepeat)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (spokenText.isNotBlank()) {
                    liveRegion = LiveRegionMode.Polite
                }
                stateDescription = if (speechEnabled) "گویش فعال" else "بی‌صدا"
                contentDescription = if (spokenText.isNotBlank()) {
                    "موارد شناسایی‌شده: $spokenText. وضعیت صدا: ${if (speechEnabled) "فعال" else "غیرفعال"}. برای خواندن دوباره ضربه بزنید"
                } else {
                    "وضعیت صدا: ${if (speechEnabled) "فعال" else "غیرفعال"}"
                }
            }
            .testTag("spoken_phrase_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = if (speechEnabled) AmberPrimary else SurfaceVariantDark,
                shape = CircleShape,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (speechEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = null,
                        tint = if (speechEnabled) Color.Black else DangerRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        !hasEnabledCategories -> "هیچ دسته‌ای انتخاب نشده است"
                        spokenText.isNotBlank() -> spokenText
                        else -> "دوربین را به سمت محیط بگیرید..."
                    },
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 28.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!speechEnabled) {
                    Text(
                        text = "حالت بی‌صدا (گویش غیرفعال)",
                        color = DangerRed,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickCategoryRow(
    enabledCategories: Set<ObjectCategory>,
    onToggleCategory: (ObjectCategory) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "فیلتر سریع دسته‌بندی اشیاء، ${enabledCategories.size} از ${ObjectCategory.entries.size} دسته فعال"
            }
    ) {
        ObjectCategory.entries.forEach { category ->
            val enabled = category in enabledCategories
            Surface(
                color = if (enabled) SafeGreenDark else SurfaceDark,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (enabled) SafeGreen else SurfaceBorder
                ),
                modifier = Modifier
                    .height(48.dp)
                    .clickable { onToggleCategory(category) }
                    .semantics(mergeDescendants = true) {
                        role = Role.Switch
                        stateDescription = if (enabled) "فعال" else "غیرفعال"
                        contentDescription = "دسته ${category.titleFa}، وضعیت: ${if (enabled) "فعال" else "غیرفعال"}. برای تغییر ضربه بزنید"
                    }
                    .testTag("chip_cat_${category.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    if (enabled) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = SafeGreen,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = category.shortTitleFa,
                        color = if (enabled) TextPrimary else TextMuted,
                        fontSize = 12.sp,
                        fontWeight = if (enabled) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun DetectedItemRow(
    rank: Int,
    item: RecognizedItem
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (rank == 1) 1.5.dp else 1.dp,
            color = if (rank == 1) AmberPrimary.copy(alpha = 0.85f) else SurfaceBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "$rank. ${item.labelFa}، دسته ${item.category.titleFa}، اطمینان ${(item.confidence * 100).toInt()} درصد"
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = if (rank == 1) AmberPrimary else SurfaceVariantDark,
                    shape = CircleShape,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = rank.toString(),
                            color = if (rank == 1) Color.Black else TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.labelFa,
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = item.category.titleFa,
                        color = TextSecondary,
                        fontSize = 11.5.sp
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    // Slim visual confidence meter bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(SurfaceDark)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(item.confidence.coerceIn(0.05f, 1f))
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (rank == 1) AmberPrimary else RadarCyan)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (rank == 1) AmberPrimary.copy(alpha = 0.5f) else SurfaceBorder)
            ) {
                Text(
                    text = "${(item.confidence * 100).toInt()}٪",
                    color = if (rank == 1) AmberPrimary else RadarCyan,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyDetectionCard(
    isPaused: Boolean,
    hasEnabledCategories: Boolean
) {
    Surface(
        color = SurfaceElevated.copy(alpha = 0.7f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = when {
                    isPaused -> stringResource(R.string.scanning_paused)
                    !hasEnabledCategories -> "لطفاً حداقل یک دسته‌بندی را فعال کنید."
                    else -> stringResource(R.string.no_object_detected)
                },
                color = TextSecondary,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun BatteryRestrictionBanner(
    onOpenBatterySettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AmberContainer.copy(alpha = 0.88f)),
        border = BorderStroke(1.5.dp, WarningOrange),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                liveRegion = LiveRegionMode.Polite
            }
            .testTag("banner_battery_restriction")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BatteryAlert,
                        contentDescription = null,
                        tint = WarningOrange,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "هشدار محدودیت باتری فعال است",
                        color = TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_dismiss_battery_banner")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "بستن موقت هشدار محدودیت باتری",
                        tint = TextSecondary
                    )
                }
            }
            Text(
                text = "برای اینکه سیستم اندروید هنگام استندبای یا نگهبانی دوربین را قطع نکند، در تنظیمات باتری گزینه «بدون محدودیت / Unrestricted» را فعال کنید.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Button(
                onClick = onOpenBatterySettings,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WarningOrange,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = "باز کردن تنظیمات برای غیرفعال کردن محدودیت باتری دیدبان"
                    }
                    .testTag("btn_fix_battery_restriction")
            ) {
                Text(
                    text = "غیرفعال‌سازی محدودیت باتری",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun StandbyBlackDimOverlay(
    isPaused: Boolean,
    isAlarmPlaying: Boolean,
    lastSpokenText: String,
    onWakeUp: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClick = onWakeUp)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                liveRegion = LiveRegionMode.Polite
                stateDescription = "حالت استندبای تاریک و کم‌نور فعال"
                contentDescription = if (isPaused) {
                    "حالت استندبای فعال و پایش متوقف است. برای روشن کردن صفحه ضربه بزنید"
                } else {
                    "حالت استندبای تاریک فعال است و دیدبان همچنان محیط را پایش می‌کند. برای روشن کردن صفحه ضربه بزنید"
                }
            }
            .testTag("standby_black_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.NightlightRound,
                contentDescription = null,
                tint = Color(0xFF475569),
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = if (isPaused) "استندبای دیدبان (متوقف)" else "استندبای دیدبان (پایش زنده فعال)",
                color = Color(0xFF64748B),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            if (isAlarmPlaying) {
                Text(
                    text = "هشدار فعال — برای کنترل ضربه بزنید",
                    color = AmberPrimary.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            } else if (lastSpokenText.isNotBlank() && !isPaused) {
                Text(
                    text = lastSpokenText,
                    color = Color(0xFF334155),
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.TouchApp,
                    contentDescription = null,
                    tint = Color(0xFF475569),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "برای روشن شدن صفحه لمس کنید",
                    color = Color(0xFF475569),
                    fontSize = 12.sp
                )
            }
        }
    }
}

