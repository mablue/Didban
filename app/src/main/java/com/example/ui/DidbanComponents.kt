package com.example.ui

import android.graphics.BitmapFactory
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.model.CustomObjectSummary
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
        border = BorderStroke(2.dp, DangerRed),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = AmberPrimary,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = "صدای فارسی نصب نیست",
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onInstallPersianVoice,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberPrimary,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("btn_install_tts")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نصب صدا", fontSize = 16.sp, fontWeight = FontWeight.Black)
                }
                OutlinedButton(
                    onClick = onRefreshTts,
                    border = BorderStroke(1.5.dp, TextPrimary.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("btn_refresh_tts")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "بررسی مجدد صدای فارسی",
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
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
        border = BorderStroke(2.5.dp, if (isAlarmPlaying || isCallSequenceActive) DangerRed else WarningOrange),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Assertive }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = if (isAlarmPlaying) DangerRed else AmberPrimary,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = statusText,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isAlarmPlaying) {
                    Button(
                        onClick = onStopAlarm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DangerRed,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("btn_stop_alarm")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("قطع آژیر", fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                }
                if (isCallSequenceActive) {
                    Button(
                        onClick = onStopCallSequence,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarningOrange,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("btn_stop_call_seq")
                    ) {
                        Icon(Icons.Rounded.CallEnd, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("قطع تماس", fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                }
                OutlinedButton(
                    onClick = onRearm,
                    border = BorderStroke(1.5.dp, SafeGreen),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("btn_rearm_alert")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = SafeGreen, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("آماده", color = SafeGreen, fontSize = 15.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun CameraViewportCard(
    hasCameraPermission: Boolean,
    batterySaverHidePreview: Boolean,
    onPreviewReady: (PreviewView) -> Unit,
    onRequestPermission: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(224.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(SurfaceDark)
            .border(
                width = 3.dp,
                color = if (!hasCameraPermission) AmberPrimary else SafeGreen,
                shape = RoundedCornerShape(26.dp)
            )
            .semantics {
                contentDescription = if (hasCameraPermission) {
                    "نمای دوربین زنده"
                } else {
                    "نیاز به اجازه دوربین"
                }
            }
            .testTag("camera_viewport_card"),
        contentAlignment = Alignment.Center
    ) {
        if (!hasCameraPermission) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_didban_camera_guide_1797689232046),
                    contentDescription = "راهنمای گرفتن گوشی به سمت اشیاء",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                )
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRequestPermission()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberPrimary,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("btn_grant_camera")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "روشن کردن دوربین",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        } else if (batterySaverHidePreview) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_didban_listening_1797689235325),
                    contentDescription = "در حال دیدن و خواندن",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Text(
                    text = "دارم می‌بینم",
                    color = SafeGreen,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.weight(1f)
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
            // High-contrast corner frame so low-vision users clearly see camera center
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 18.dp.toPx()
                val arm = 28.dp.toPx()
                val stroke = 4.dp.toPx()
                drawLine(AmberPrimary, Offset(inset, inset), Offset(inset + arm, inset), stroke, StrokeCap.Round)
                drawLine(AmberPrimary, Offset(inset, inset), Offset(inset, inset + arm), stroke, StrokeCap.Round)
                drawLine(AmberPrimary, Offset(size.width - inset, inset), Offset(size.width - inset - arm, inset), stroke, StrokeCap.Round)
                drawLine(AmberPrimary, Offset(size.width - inset, inset), Offset(size.width - inset, inset + arm), stroke, StrokeCap.Round)
                drawLine(AmberPrimary, Offset(inset, size.height - inset), Offset(inset + arm, size.height - inset), stroke, StrokeCap.Round)
                drawLine(AmberPrimary, Offset(inset, size.height - inset), Offset(inset, size.height - inset - arm), stroke, StrokeCap.Round)
                drawLine(AmberPrimary, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - arm, size.height - inset), stroke, StrokeCap.Round)
                drawLine(AmberPrimary, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - arm), stroke, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun SpokenPhraseCard(
    spokenText: String,
    speechEnabled: Boolean,
    hasEnabledCategories: Boolean,
    isUsingTalkBack: Boolean = false
) {
    val hasSpoken = hasEnabledCategories && spokenText.isNotBlank()

    Surface(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 2.5.dp,
            color = when {
                !speechEnabled -> DangerRed
                hasSpoken -> AmberPrimary
                else -> RadarCyan.copy(alpha = 0.7f)
            }
        ),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.horizontalGradient(
                    colors = when {
                        !speechEnabled -> listOf(SurfaceElevated, DangerRedContainer.copy(alpha = 0.55f))
                        hasSpoken -> listOf(SurfaceElevated, AmberContainer.copy(alpha = 0.72f))
                        else -> listOf(SurfaceElevated, SurfaceDark)
                    }
                )
            )
            .semantics(mergeDescendants = true) {
                if (hasSpoken && !isUsingTalkBack) {
                    liveRegion = LiveRegionMode.Polite
                }
                contentDescription = if (hasSpoken) {
                    "الان می‌بینم: $spokenText"
                } else {
                    "دوربین را به سمت محیط بگیرید"
                }
            }
            .testTag("spoken_phrase_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (hasSpoken && speechEnabled) {
                Surface(
                    color = AmberPrimary,
                    shape = CircleShape,
                    modifier = Modifier.size(58.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            } else {
                Image(
                    painter = painterResource(
                        id = if (!speechEnabled) R.drawable.img_didban_paused_1797689235272
                        else R.drawable.img_didban_listening_1797689235325
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        !hasEnabledCategories -> "یک گروه روشن کن"
                        hasSpoken -> spokenText
                        else -> "دوربین را بگیر"
                    },
                    color = TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 34.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!speechEnabled) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "صدا خاموش است",
                        color = DangerRed,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun DetectedItemRow(
    rank: Int,
    item: RecognizedItem,
    customThumbnailPath: String? = null,
    onTapSpeak: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val visual = item.category.visual()
    val thumbBitmap = remember(customThumbnailPath) {
        customThumbnailPath?.let { path ->
            try {
                BitmapFactory.decodeFile(path)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }
    val barCount = when {
        item.confidence >= 0.78f -> 3
        item.confidence >= 0.58f -> 2
        else -> 1
    }

    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            width = if (rank == 1) 2.5.dp else 1.5.dp,
            color = if (rank == 1) AmberPrimary else visual.accentColor.copy(alpha = 0.65f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 82.dp)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onTapSpeak()
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = "${item.labelFa}. برای شنیدن نام ضربه بزنید"
            }
            .testTag("detected_item_${rank}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Big photo thumbnail (for custom trained objects) OR large color-coded category picture icon
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap,
                    contentDescription = item.labelFa,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(2.dp, visual.accentColor, RoundedCornerShape(16.dp))
                )
            } else {
                Surface(
                    color = visual.containerColor,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(2.dp, visual.accentColor),
                    modifier = Modifier.size(58.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = visual.icon,
                            contentDescription = null,
                            tint = visual.accentColor,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            // Huge readable Persian word
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.labelFa,
                    color = TextPrimary,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                // Super simple 3-bar clarity indicator (easy for non-readers!)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (step in 1..3) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (step <= barCount) {
                                        if (rank == 1) AmberPrimary else SafeGreen
                                    } else {
                                        SurfaceBorder
                                    }
                                )
                        )
                    }
                }
            }

            // Clear big speaker tap icon so users know tapping reads it aloud
            Surface(
                color = if (rank == 1) AmberPrimary else SurfaceVariantDark,
                shape = CircleShape,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = if (rank == 1) Color.Black else AmberPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

private sealed interface HomeGridTile {
    data class BuiltIn(val category: ObjectCategory) : HomeGridTile
    data class Custom(val entry: CustomObjectSummary) : HomeGridTile
    data object AddCustom : HomeGridTile
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SimpleCategoryGrid(
    enabledCategories: Set<ObjectCategory>,
    onToggleCategory: (ObjectCategory) -> Unit,
    customObjects: List<CustomObjectSummary> = emptyList(),
    onToggleCustomObject: (String, Boolean) -> Unit = { _, _ -> },
    onManageCustomObject: (CustomObjectSummary) -> Unit = {},
    onAddCustomObjectClick: () -> Unit = {}
) {
    val haptics = LocalHapticFeedback.current
    val builtInCategories = ObjectCategory.entries.filter { it != ObjectCategory.CUSTOM }
    val allTiles = buildList<HomeGridTile> {
        builtInCategories.forEach { add(HomeGridTile.BuiltIn(it)) }
        customObjects.forEach { add(HomeGridTile.Custom(it)) }
        add(HomeGridTile.AddCustom)
    }
    val activeCount = builtInCategories.count { it in enabledCategories } +
        customObjects.count { it.enabled }
    val totalCount = builtInCategories.size + customObjects.size
    val rows = allTiles.chunked(2)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "گروه‌ها و اشیاء شخصی، $activeCount از $totalCount مورد روشن است"
            }
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { tile ->
                    when (tile) {
                        is HomeGridTile.BuiltIn -> {
                            val category = tile.category
                            val enabled = category in enabledCategories
                            val visual = category.visual()
                            Surface(
                                color = if (enabled) visual.containerColor else SurfaceDark,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    width = if (enabled) 2.5.dp else 1.5.dp,
                                    color = if (enabled) visual.accentColor else SurfaceBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(68.dp)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onToggleCategory(category)
                                    }
                                    .semantics(mergeDescendants = true) {
                                        role = Role.Switch
                                        stateDescription = if (enabled) "روشن" else "خاموش"
                                        contentDescription = "${category.shortTitleFa}، ${if (enabled) "روشن" else "خاموش"}. برای تغییر ضربه بزنید"
                                    }
                                    .testTag("chip_cat_${category.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = visual.icon,
                                            contentDescription = null,
                                            tint = if (enabled) visual.accentColor else TextMuted,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Text(
                                            text = category.shortTitleFa,
                                            color = if (enabled) TextPrimary else TextMuted,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (enabled) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = visual.accentColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }

                        is HomeGridTile.Custom -> {
                            val entry = tile.entry
                            val enabled = entry.enabled
                            val visual = ObjectCategory.CUSTOM.visual()
                            val thumbBitmap = remember(entry.thumbnailPath) {
                                entry.thumbnailPath?.let { path ->
                                    try {
                                        BitmapFactory.decodeFile(path)?.asImageBitmap()
                                    } catch (_: Exception) {
                                        null
                                    }
                                }
                            }
                            Surface(
                                color = if (enabled) visual.containerColor else SurfaceDark,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    width = if (enabled) 2.5.dp else 1.5.dp,
                                    color = if (enabled) visual.accentColor else SurfaceBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(68.dp)
                                    .testTag("chip_custom_${entry.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .combinedClickable(
                                                onClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onToggleCustomObject(entry.id, !enabled)
                                                },
                                                onLongClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onManageCustomObject(entry)
                                                }
                                            )
                                            .padding(start = 10.dp, end = 2.dp)
                                            .semantics(mergeDescendants = true) {
                                                role = Role.Switch
                                                stateDescription = if (enabled) "روشن" else "خاموش"
                                                contentDescription = "شیء شخصی ${entry.labelFa}، ${if (enabled) "روشن" else "خاموش"}. برای تغییر ضربه بزنید و برای مدیریت نگه دارید"
                                            }
                                    ) {
                                        Box {
                                            if (thumbBitmap != null) {
                                                Image(
                                                    bitmap = thumbBitmap,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .border(
                                                            width = 1.5.dp,
                                                            color = if (enabled) visual.accentColor else SurfaceBorder,
                                                            shape = RoundedCornerShape(10.dp)
                                                        )
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = if (enabled) visual.accentColor else TextMuted,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                            if (enabled) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = visual.accentColor,
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .size(16.dp)
                                                        .background(SurfaceDark, CircleShape)
                                                )
                                            }
                                        }
                                        Text(
                                            text = entry.labelFa,
                                            color = if (enabled) TextPrimary else TextMuted,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onManageCustomObject(entry)
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("btn_manage_custom_${entry.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "مدیریت و حذف ${entry.labelFa}",
                                            tint = if (enabled) TextPrimary else TextMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HomeGridTile.AddCustom -> {
                            Surface(
                                color = AmberContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(2.dp, AmberPrimary.copy(alpha = 0.9f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(68.dp)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAddCustomObjectClick()
                                    }
                                    .semantics(mergeDescendants = true) {
                                        role = Role.Button
                                        contentDescription = "افزودن شیء جدید با دوربین یا گالری"
                                    }
                                    .testTag("chip_add_custom_object")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = AmberPrimary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "افزودن شیء",
                                        color = AmberPrimary,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun CameraErrorBanner(
    message: String,
    onDismiss: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DangerRedContainer),
        border = BorderStroke(2.dp, DangerRed),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Assertive }
            .testTag("banner_camera_error")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = DangerRed,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = message,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_dismiss_camera_error")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "بستن پیام",
                    tint = TextPrimary,
                    modifier = Modifier.size(24.dp)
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
        color = SurfaceElevated.copy(alpha = 0.85f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(18.dp)
        ) {
            Image(
                painter = painterResource(
                    id = if (isPaused) R.drawable.img_didban_paused_1797689235272
                    else R.drawable.img_didban_camera_guide_1797689232046
                ),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(
                text = when {
                    isPaused -> "برای دیدن دوباره، «شروع» را بزنید"
                    !hasEnabledCategories -> "یکی از گروه‌های پایین را روشن کنید"
                    else -> "گوشی را آرام به سمت جلو بگیرید"
                },
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 26.sp,
                modifier = Modifier.weight(1f)
            )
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
                stateDescription = "صفحه تاریک"
                contentDescription = if (isPaused) {
                    "صفحه تاریک و متوقف است. هر جای صفحه بزنید روشن می‌شود"
                } else {
                    "صفحه تاریک است اما برنامه بیدار است. هر جای صفحه بزنید روشن می‌شود"
                }
            }
            .testTag("standby_black_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.NightlightRound,
                contentDescription = null,
                tint = Color(0xFF475569),
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = if (isPaused) "استراحت" else "بیدار و در حال دیدن",
                color = Color(0xFF64748B),
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
            if (isAlarmPlaying) {
                Text(
                    text = "هشدار فعال است",
                    color = AmberPrimary.copy(alpha = 0.85f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
            } else if (lastSpokenText.isNotBlank() && !isPaused) {
                Text(
                    text = lastSpokenText,
                    color = Color(0xFF475569),
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = Color(0xFF475569),
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "بزن تا صفحه روشن شود",
                    color = Color(0xFF475569),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
