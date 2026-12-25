package com.example.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CalibrationFeedback
import com.example.model.CalibrationProbeResult
import com.example.model.CustomObjectSummary
import com.example.service.CustomObjectDatabase
import com.example.service.MobileNetV3Embedder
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
import kotlin.math.roundToInt

@Composable
fun CustomObjectTestDialog(
    entry: CustomObjectSummary,
    result: CalibrationProbeResult?,
    isBusy: Boolean,
    hasCameraPermission: Boolean,
    hasCapturedTestFrame: Boolean,
    onRunLiveTest: () -> Unit,
    onCaptureNegativeFrame: () -> Unit,
    onSubmitFeedback: (CalibrationFeedback) -> Unit,
    onSetThreshold: (Float) -> Unit,
    onAddLastFrameAsPhoto: () -> Unit,
    onDismiss: () -> Unit
) {
    val thumbBitmap = remember(entry.thumbnailPath) {
        entry.thumbnailPath?.let { path ->
            try {
                BitmapFactory.decodeFile(path)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }
    val thresholdPct = (entry.matchThreshold * 100f).roundToInt()
    val isNeural = entry.engineType == MobileNetV3Embedder.ENGINE_ID
    val (easyPreset, balancedPreset, strictPreset) = remember(entry.engineType) {
        CustomObjectDatabase.presetsFor(entry.engineType)
    }
    val easyPct = (easyPreset * 100f).roundToInt()
    val balancedPct = (balancedPreset * 100f).roundToInt()
    val strictPct = (strictPreset * 100f).roundToInt()
    val easyMid = (easyPreset + balancedPreset) / 2f
    val strictMid = (balancedPreset + strictPreset) / 2f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, RadarCyan.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
                    .heightIn(max = 680.dp)
                    .testTag("dialog_custom_object_test")
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (thumbBitmap != null) {
                                Image(
                                    bitmap = thumbBitmap,
                                    contentDescription = "عکس ${entry.labelFa}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SurfaceElevated)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = AmberPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "تست و تنظیم هوشمند",
                                    color = AmberPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = entry.labelFa,
                                    color = TextPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_close_calibration_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "بستن پنجره تست",
                                tint = TextSecondary
                            )
                        }
                    }

                    // Friendly instruction banner
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "حالا «${entry.labelFa}» را جلوی دوربین بگیرید تا با هم تست کنیم!",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                lineHeight = 22.sp
                            )
                            Text(
                                text = "اگر همه‌چیز را اشتباه تشخیص می‌دهد، دوربین را روی محیط خالی بگیرید و دکمه «جلوی دوربین نیست» را بزنید.",
                                color = TextSecondary,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp
                            )
                            Text(
                                text = "حساسیت فعلی: $thresholdPct٪ • نمونه مثبت: ${entry.augmentedSampleCount} • حافظه اشتباهات: ${entry.negativeSampleCount}",
                                color = RadarCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (isNeural) {
                                Text(
                                    text = "موتور عصبی MobileNetV3",
                                    color = SafeGreen,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    // Quick Sensitivity Presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CalibrationPresetChip(
                            label = "راحت $easyPct٪",
                            selected = entry.matchThreshold < easyMid,
                            onClick = { onSetThreshold(easyPreset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calib_preset_easy")
                        )
                        CalibrationPresetChip(
                            label = "متعادل $balancedPct٪",
                            selected = entry.matchThreshold in easyMid..strictMid,
                            onClick = { onSetThreshold(balancedPreset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calib_preset_balanced")
                        )
                        CalibrationPresetChip(
                            label = "دقیق $strictPct٪",
                            selected = entry.matchThreshold > strictMid,
                            onClick = { onSetThreshold(strictPreset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calib_preset_strict")
                        )
                    }

                    // Live camera probe buttons
                    Button(
                        onClick = onRunLiveTest,
                        enabled = !isBusy && hasCameraPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberPrimary,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "شیء الان جلوی دوربین است، تست زنده بگیر"
                            }
                            .testTag("btn_calib_run_live_test")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "شیء جلوی دوربینه (تست زنده)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    OutlinedButton(
                        onClick = onCaptureNegativeFrame,
                        enabled = !isBusy && hasCameraPermission,
                        border = BorderStroke(1.5.dp, DangerRed.copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "شیء جلوی دوربین نیست، این صحنه را به عنوان اشتباه ثبت کن"
                            }
                            .testTag("btn_calib_capture_negative")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = DangerRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "جلوی دوربین نیست (حذف اشتباه)",
                            color = DangerRed,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    // Live probe result card
                    if (result != null) {
                        val accent = if (result.matched) SafeGreen else WarningOrange
                        val simPct = (result.rawSimilarity * 100f).roundToInt()
                        val thrPct = (result.threshold * 100f).roundToInt()

                        Surface(
                            color = if (result.matched) SafeGreenDark.copy(alpha = 0.5f) else SurfaceElevated,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics {
                                    liveRegion = LiveRegionMode.Polite
                                }
                                .testTag("card_calib_result")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (result.matched) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = if (result.matched) "تشخیص داده شد" else "تشخیص داده نشد",
                                            color = accent,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    Text(
                                        text = "شباهت: $simPct٪ / حد: $thrPct٪",
                                        color = TextPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = { result.rawSimilarity.coerceIn(0f, 1f) },
                                    color = accent,
                                    trackColor = SurfaceDark,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )

                                Text(
                                    text = result.explanationFa,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp
                                )

                                if (hasCapturedTestFrame && !result.matched) {
                                    OutlinedButton(
                                        onClick = onAddLastFrameAsPhoto,
                                        enabled = !isBusy,
                                        border = BorderStroke(1.5.dp, RadarCyan),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("btn_calib_add_frame_as_photo")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddAPhoto,
                                            contentDescription = null,
                                            tint = RadarCyan,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "افزودن همین کادر به عکس‌های آموزشی",
                                            color = RadarCyan,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3 quick interactive feedback buttons
                    Text(
                        text = "نتیجه چطور بود؟",
                        color = TextSecondary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FeedbackActionButton(
                            label = "درست گفت",
                            icon = Icons.Rounded.CheckCircle,
                            tint = SafeGreen,
                            enabled = !isBusy,
                            onClick = { onSubmitFeedback(CalibrationFeedback.CONFIRMED_GOOD) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_calib_feedback_good")
                        )
                        FeedbackActionButton(
                            label = "اشتباه گفت",
                            icon = Icons.Rounded.ErrorOutline,
                            tint = DangerRed,
                            enabled = !isBusy,
                            onClick = { onSubmitFeedback(CalibrationFeedback.FALSE_POSITIVE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_calib_feedback_false_pos")
                        )
                        FeedbackActionButton(
                            label = "تشخیص نداد",
                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                            tint = WarningOrange,
                            enabled = !isBusy,
                            onClick = { onSubmitFeedback(CalibrationFeedback.MISSED_DETECTION) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_calib_feedback_missed")
                        )
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SurfaceElevated,
                            contentColor = TextPrimary
                        ),
                        border = BorderStroke(1.dp, SurfaceBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("btn_calib_done")
                    ) {
                        Text(
                            text = "تمام، عالیه!",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibrationPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) AmberPrimary else SurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) AmberPrimary else SurfaceBorder),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = "حساسیت $label"
            }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = label,
                color = if (selected) Color.Black else TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FeedbackActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, tint.copy(alpha = 0.75f)),
        modifier = modifier
            .height(64.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = label
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                color = TextPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
