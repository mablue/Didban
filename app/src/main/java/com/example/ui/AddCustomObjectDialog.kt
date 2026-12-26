package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.SafeGreenDark
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

private enum class AddFlowStep {
    NAME_INPUT,
    AUTO_CAPTURING,
    REVIEW_AND_SAVE
}

private const val DEFAULT_BURST_SHOTS = 3
private const val MAX_BURST_SHOTS = 5

private val QuickObjectSuggestions = listOf("کلید", "دارو", "کیف پول", "عینک", "لیوان", "کنترل")

/**
 * Sleek, fast, zero-confusion auto-burst capture dialog right over the Home Screen.
 * Automatically grabs 3 clean shots without closing or showing manual test jargon,
 * then asks simply: save now or grab another angle.
 */
@Composable
fun AddCustomObjectDialog(
    initialLabelFa: String = "",
    targetObjectId: String? = null,
    isSaving: Boolean,
    hasCameraPermission: Boolean,
    onSetBurstCaptureMode: (Boolean) -> Unit,
    onRequestFrame: ((Bitmap?) -> Unit) -> Unit,
    onSpeakCue: (String) -> Unit,
    onSaveBatch: (labelFa: String, bitmaps: List<Bitmap>, targetId: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isAddingAnglesOnly = targetObjectId != null && initialLabelFa.isNotBlank()

    var objectName by remember(initialLabelFa) { mutableStateOf(initialLabelFa) }
    var step by remember(isAddingAnglesOnly) {
        mutableStateOf(if (isAddingAnglesOnly) AddFlowStep.AUTO_CAPTURING else AddFlowStep.NAME_INPUT)
    }
    var captureTargetCount by remember { mutableIntStateOf(if (isAddingAnglesOnly) 2 else DEFAULT_BURST_SHOTS) }
    var captureTrigger by remember { mutableIntStateOf(0) }
    var captureErrorFa by remember { mutableStateOf<String?>(null) }

    val capturedShots = remember { mutableStateListOf<Bitmap>() }
    var handedOffToSave by remember { mutableStateOf(false) }

    // Pause heavy YOLO inference during dialog capture so frames arrive in milliseconds
    DisposableEffect(Unit) {
        onSetBurstCaptureMode(true)
        onDispose {
            onSetBurstCaptureMode(false)
            if (!handedOffToSave) {
                capturedShots.forEach { bmp ->
                    try {
                        if (!bmp.isRecycled) bmp.recycle()
                    } catch (_: Exception) {
                    }
                }
                capturedShots.clear()
            }
        }
    }

    // Automatic burst shot loop — runs cleanly inside dialog without flashing or closing
    LaunchedEffect(step, captureTrigger) {
        if (step != AddFlowStep.AUTO_CAPTURING) return@LaunchedEffect
        captureErrorFa = null
        val startCount = capturedShots.size
        val goalTotal = (startCount + captureTargetCount).coerceAtMost(MAX_BURST_SHOTS)

        if (startCount == 0) {
            onSpeakCue("ثابت نگه دارید، در حال عکس گرفتن")
            delay(250L)
        } else {
            onSpeakCue("زاویه جدید")
            delay(350L)
        }

        while (capturedShots.size < goalTotal) {
            val frame = captureSingleFrame(onRequestFrame)
            if (frame != null && !frame.isRecycled) {
                capturedShots.add(frame)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                val num = capturedShots.size
                if (capturedShots.size < goalTotal) {
                    onSpeakCue("$num")
                    delay(420L)
                }
            } else {
                captureErrorFa = "دوربین آماده نبود، دوباره تلاش کنید"
                onSpeakCue("عکس گرفته نشد، دوباره امتحان کنید")
                break
            }
        }

        if (capturedShots.isNotEmpty()) {
            step = AddFlowStep.REVIEW_AND_SAVE
            onSpeakCue("آماده شد. از زاویه دیگر بگیرم یا ذخیره کنم؟")
        } else {
            step = AddFlowStep.NAME_INPUT
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_BURST_SHOTS)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val loaded = uris.take(MAX_BURST_SHOTS).mapNotNull { uri ->
                decodeSampledGalleryBitmap(context, uri, maxSize = 512)
            }
            if (loaded.isNotEmpty()) {
                val room = (MAX_BURST_SHOTS - capturedShots.size).coerceAtLeast(0)
                capturedShots.addAll(loaded.take(room))
                if (loaded.size > room) {
                    loaded.drop(room).forEach {
                        try {
                            it.recycle()
                        } catch (_: Exception) {
                        }
                    }
                }
                if (capturedShots.isNotEmpty()) {
                    step = AddFlowStep.REVIEW_AND_SAVE
                    onSpeakCue("عکس‌ها آماده شد. ذخیره کنم؟")
                }
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(
                    width = 2.dp,
                    color = when (step) {
                        AddFlowStep.AUTO_CAPTURING -> RadarCyan
                        AddFlowStep.REVIEW_AND_SAVE -> SafeGreen
                        AddFlowStep.NAME_INPUT -> AmberPrimary
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("dialog_add_custom_object")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Clean Header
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
                            Surface(
                                color = when (step) {
                                    AddFlowStep.AUTO_CAPTURING -> RadarCyan.copy(alpha = 0.2f)
                                    AddFlowStep.REVIEW_AND_SAVE -> SafeGreenDark
                                    AddFlowStep.NAME_INPUT -> AmberContainer
                                },
                                shape = CircleShape,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = when (step) {
                                            AddFlowStep.AUTO_CAPTURING -> Icons.Rounded.CameraAlt
                                            AddFlowStep.REVIEW_AND_SAVE -> Icons.Rounded.CheckCircle
                                            AddFlowStep.NAME_INPUT -> Icons.Rounded.AutoAwesome
                                        },
                                        contentDescription = null,
                                        tint = when (step) {
                                            AddFlowStep.AUTO_CAPTURING -> RadarCyan
                                            AddFlowStep.REVIEW_AND_SAVE -> SafeGreen
                                            AddFlowStep.NAME_INPUT -> AmberPrimary
                                        },
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = when (step) {
                                        AddFlowStep.NAME_INPUT -> "افزودن شیء جدید"
                                        AddFlowStep.AUTO_CAPTURING -> "در حال عکس‌برداری..."
                                        AddFlowStep.REVIEW_AND_SAVE -> "ذخیره «${objectName.trim()}»"
                                    },
                                    color = TextPrimary,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = when (step) {
                                        AddFlowStep.NAME_INPUT -> "برنامه خودش ۳ عکس پیاپی می‌گیرد"
                                        AddFlowStep.AUTO_CAPTURING -> "شیء را جلوی دوربین ثابت نگه دارید"
                                        AddFlowStep.REVIEW_AND_SAVE -> "${capturedShots.size} عکس گرفته شد"
                                    },
                                    color = TextSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        IconButton(
                            onClick = { if (!isSaving) onDismiss() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_close_add_custom_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "بستن پنجره",
                                tint = TextSecondary
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "add_custom_step"
                    ) { currentStep ->
                        when (currentStep) {
                            AddFlowStep.NAME_INPUT -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OutlinedTextField(
                                        value = objectName,
                                        onValueChange = { objectName = it },
                                        label = { Text("نام شیء") },
                                        placeholder = { Text("مثلاً: کیف پول، دارو، کلید") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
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
                                            .testTag("input_quick_add_custom_name")
                                    )

                                    // Fast 1-tap common Persian object chips
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        QuickObjectSuggestions.forEach { suggestion ->
                                            val selected = objectName.trim() == suggestion
                                            Surface(
                                                color = if (selected) AmberPrimary else SurfaceElevated,
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) AmberPrimary else SurfaceBorder
                                                ),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .clickable {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        objectName = suggestion
                                                    }
                                                    .semantics {
                                                        role = Role.Button
                                                        contentDescription = "انتخاب نام $suggestion"
                                                    }
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 14.dp)
                                                ) {
                                                    Text(
                                                        text = suggestion,
                                                        color = if (selected) Color.Black else TextPrimary,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (captureErrorFa != null) {
                                        Text(
                                            text = captureErrorFa!!,
                                            color = DangerRed,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.semantics {
                                                liveRegion = LiveRegionMode.Polite
                                            }
                                        )
                                    }

                                    val canStart = objectName.trim().isNotBlank() && !isSaving
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                captureTargetCount = DEFAULT_BURST_SHOTS
                                                step = AddFlowStep.AUTO_CAPTURING
                                                captureTrigger++
                                            },
                                            enabled = canStart && hasCameraPermission,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = AmberPrimary,
                                                contentColor = Color.Black
                                            ),
                                            shape = RoundedCornerShape(18.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier
                                                .weight(1.4f)
                                                .height(62.dp)
                                                .semantics {
                                                    role = Role.Button
                                                    contentDescription = "شروع عکاسی خودکار با دوربین"
                                                }
                                                .testTag("btn_quick_add_camera")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CameraAlt,
                                                contentDescription = null,
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "شروع عکاسی",
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                galleryPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            enabled = canStart,
                                            border = BorderStroke(
                                                1.5.dp,
                                                if (canStart) RadarCyan else SurfaceBorder
                                            ),
                                            shape = RoundedCornerShape(18.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(62.dp)
                                                .semantics {
                                                    role = Role.Button
                                                    contentDescription = "انتخاب عکس از گالری گوشی"
                                                }
                                                .testTag("btn_quick_add_gallery")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PhotoLibrary,
                                                contentDescription = null,
                                                tint = if (canStart) RadarCyan else TextSecondary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "گالری",
                                                color = if (canStart) RadarCyan else TextSecondary,
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                            }

                            AddFlowStep.AUTO_CAPTURING -> {
                                val expectedTotal = (capturedShots.size.coerceAtMost(MAX_BURST_SHOTS)).coerceAtLeast(0)
                                val displaySlots = maxOf(DEFAULT_BURST_SHOTS, capturedShots.size + 1)
                                    .coerceAtMost(MAX_BURST_SHOTS)

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics { liveRegion = LiveRegionMode.Polite }
                                ) {
                                    LinearProgressIndicator(
                                        progress = { (expectedTotal.toFloat() / displaySlots.toFloat()).coerceIn(0.15f, 1f) },
                                        color = RadarCyan,
                                        trackColor = SurfaceElevated,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                                    ) {
                                        for (idx in 0 until displaySlots) {
                                            val shot = capturedShots.getOrNull(idx)
                                            BurstShotSlot(bitmap = shot, indexLabel = "${idx + 1}")
                                        }
                                    }

                                    Text(
                                        text = "لطفاً گوشی را کمی آرام بچرخانید تا زوایای مختلف ثبت شود",
                                        color = RadarCyan,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            AddFlowStep.REVIEW_AND_SAVE -> {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    // Captured shots strip with 1-tap remove
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        capturedShots.forEachIndexed { idx, bmp ->
                                            val imgBmp = remember(bmp) {
                                                if (!bmp.isRecycled) bmp.asImageBitmap() else null
                                            }
                                            Box(modifier = Modifier.size(84.dp)) {
                                                if (imgBmp != null) {
                                                    Image(
                                                        bitmap = imgBmp,
                                                        contentDescription = "عکس شماره ${idx + 1}",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(RoundedCornerShape(16.dp))
                                                            .border(
                                                                2.dp,
                                                                SafeGreen.copy(alpha = 0.8f),
                                                                RoundedCornerShape(16.dp)
                                                            )
                                                    )
                                                }
                                                if (capturedShots.size > 1 && !isSaving) {
                                                    IconButton(
                                                        onClick = {
                                                            val removed = capturedShots.removeAt(idx)
                                                            try {
                                                                if (!removed.isRecycled) removed.recycle()
                                                            } catch (_: Exception) {
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .align(Alignment.TopStart)
                                                            .size(48.dp)
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .size(22.dp)
                                                                .background(DangerRed, CircleShape)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Close,
                                                                contentDescription = "حذف عکس شماره ${idx + 1}",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Friendly simple question
                                    Surface(
                                        color = SafeGreenDark.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, SafeGreen.copy(alpha = 0.65f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (capturedShots.size < MAX_BURST_SHOTS) {
                                                "عالی شد! از چند زاویه دیگر هم عکس بگیرم یا همین رو ذخیره کنم؟"
                                            } else {
                                                "فوق‌العاده! ۵ زاویه کامل ثبت شد. آماده ذخیره است."
                                            },
                                            color = TextPrimary,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Black,
                                            lineHeight = 22.sp,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                        )
                                    }

                                    // Save OR Add another angle
                                    Button(
                                        onClick = {
                                            val clean = objectName.trim()
                                            if (clean.isNotBlank() && capturedShots.isNotEmpty() && !isSaving) {
                                                handedOffToSave = true
                                                val snapshot = capturedShots.toList()
                                                capturedShots.clear()
                                                onSaveBatch(clean, snapshot, targetObjectId)
                                            }
                                        },
                                        enabled = !isSaving && capturedShots.isNotEmpty() && objectName.trim().isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SafeGreen,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(62.dp)
                                            .semantics {
                                                role = Role.Button
                                                contentDescription = "ذخیره شیء و پایان"
                                            }
                                            .testTag("btn_save_burst_custom_object")
                                    ) {
                                        if (isSaving) {
                                            CircularProgressIndicator(
                                                color = Color.Black,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("در حال ذخیره...", fontSize = 17.sp, fontWeight = FontWeight.Black)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "ذخیره و تمام",
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }

                                    if (capturedShots.size < MAX_BURST_SHOTS && hasCameraPermission) {
                                        OutlinedButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                captureTargetCount = 1
                                                step = AddFlowStep.AUTO_CAPTURING
                                                captureTrigger++
                                            },
                                            enabled = !isSaving,
                                            border = BorderStroke(1.5.dp, RadarCyan),
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp)
                                                .semantics {
                                                    role = Role.Button
                                                    contentDescription = "گرفتن عکس از یک زاویه دیگر"
                                                }
                                                .testTag("btn_capture_extra_angle")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddAPhoto,
                                                contentDescription = null,
                                                tint = RadarCyan,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "زاویه دیگر بگیر",
                                                color = RadarCyan,
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BurstShotSlot(
    bitmap: Bitmap?,
    indexLabel: String
) {
    val imgBmp = remember(bitmap) {
        if (bitmap != null && !bitmap.isRecycled) bitmap.asImageBitmap() else null
    }
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 2.dp,
            color = if (imgBmp != null) SafeGreen else SurfaceBorder
        ),
        modifier = Modifier.size(72.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (imgBmp != null) {
                Image(
                    bitmap = imgBmp,
                    contentDescription = "عکس $indexLabel گرفته شد",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = indexLabel,
                    color = TextMuted,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

private suspend fun captureSingleFrame(
    onRequestFrame: ((Bitmap?) -> Unit) -> Unit
): Bitmap? = suspendCancellableCoroutine { cont ->
    onRequestFrame { bmp ->
        if (cont.isActive) {
            cont.resume(bmp)
        } else {
            try {
                bmp?.recycle()
            } catch (_: Exception) {
            }
        }
    }
}

private fun decodeSampledGalleryBitmap(context: Context, uri: Uri, maxSize: Int): Bitmap? {
    return try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width.coerceAtLeast(1)
                val h = info.size.height.coerceAtLeast(1)
                val scale = maxOf(1, maxOf(w, h) / maxSize)
                decoder.setTargetSampleSize(scale)
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sample > maxSize) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }
        raw?.let { bmp ->
            if (bmp.config != Bitmap.Config.ARGB_8888) {
                bmp.copy(Bitmap.Config.ARGB_8888, false).also { bmp.recycle() }
            } else {
                bmp
            }
        }
    } catch (_: Exception) {
        null
    }
}
