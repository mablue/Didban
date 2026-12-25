package com.example.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CustomObjectSummary
import com.example.service.CustomObjectDatabase
import com.example.service.MobileNetV3Embedder
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningOrange
import kotlin.math.roundToInt

@Composable
fun CustomObjectEditorCard(
    entry: CustomObjectSummary,
    hasCameraPermission: Boolean,
    onToggle: () -> Unit,
    onRename: (String) -> Unit,
    onSetThreshold: (Float) -> Unit,
    onDeletePhoto: (String) -> Unit,
    onResetCalibration: () -> Unit,
    onOpenCalibrationTest: () -> Unit,
    onAddMoreFromCamera: () -> Unit,
    onAddMoreFromGallery: () -> Unit,
    onDelete: () -> Unit
) {
    var isExpanded by remember(entry.id) { mutableStateOf(false) }
    var editedName by remember(entry.id, entry.labelFa) { mutableStateOf(entry.labelFa) }
    var sliderThreshold by remember(entry.id, entry.matchThreshold) { mutableFloatStateOf(entry.matchThreshold) }

    val thumbBitmap = remember(entry.thumbnailPath) {
        entry.thumbnailPath?.let { path ->
            try {
                BitmapFactory.decodeFile(path)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }

    val isNeural = entry.engineType == MobileNetV3Embedder.ENGINE_ID
    val thresholdBounds = remember(entry.engineType) {
        CustomObjectDatabase.thresholdBoundsFor(entry.engineType)
    }
    val (easyPreset, balancedPreset, strictPreset) = remember(entry.engineType) {
        CustomObjectDatabase.presetsFor(entry.engineType)
    }
    val easyPct = (easyPreset * 100f).roundToInt()
    val balancedPct = (balancedPreset * 100f).roundToInt()
    val strictPct = (strictPreset * 100f).roundToInt()
    val easyMid = (easyPreset + balancedPreset) / 2f
    val strictMid = (balancedPreset + strictPreset) / 2f
    val thresholdPct = (sliderThreshold * 100f).roundToInt()

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            when {
                entry.autoHintFa != null -> WarningOrange
                entry.enabled -> SafeGreen.copy(alpha = 0.65f)
                else -> SurfaceBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_obj_row_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Main toggle row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .semantics(mergeDescendants = true) {
                        role = Role.Switch
                        stateDescription = if (entry.enabled) "فعال" else "غیرفعال"
                        contentDescription = "شیء شخصی ${entry.labelFa}، ${entry.sourcePhotoCount} عکس و ${entry.augmentedSampleCount} نمونه آموزشی، حساسیت $thresholdPct درصد، وضعیت: ${if (entry.enabled) "فعال" else "غیرفعال"}"
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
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
                                .size(58.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceElevated)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = RadarCyan,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = entry.labelFa,
                            color = TextPrimary,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "${entry.sourcePhotoCount} عکس • ${entry.augmentedSampleCount} نمونه • حساسیت $thresholdPct٪",
                            color = if (entry.enabled) SafeGreen else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (isNeural) {
                            Text(
                                text = "موتور عصبی MobileNetV3",
                                color = SafeGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        if (entry.negativeSampleCount > 0) {
                            Text(
                                text = "${entry.negativeSampleCount} پس‌زمینه اشتباه حذف‌شده",
                                color = RadarCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Switch(
                    checked = entry.enabled,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.Black,
                        checkedTrackColor = SafeGreen
                    ),
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }

            // Smart auto-hint if object spams or repeatedly misses
            if (entry.autoHintFa != null) {
                Surface(
                    color = WarningOrange.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, WarningOrange.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = WarningOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = entry.autoHintFa,
                            color = WarningOrange,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Primary actions: Interactive Test + Expand Edit/Sensitivity
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenCalibrationTest,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberPrimary,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = "تست و تنظیم هوشمند تشخیص ${entry.labelFa}"
                        }
                        .testTag("btn_test_custom_${entry.id}")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تست و تنظیم هوشمند", fontSize = 12.5.sp, fontWeight = FontWeight.Black, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { isExpanded = !isExpanded },
                    border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .semantics {
                            role = Role.Button
                            stateDescription = if (isExpanded) "باز" else "بسته"
                            contentDescription = "ویرایش عکس‌ها، نام و حساسیت ${entry.labelFa}"
                        }
                        .testTag("btn_expand_custom_${entry.id}")
                ) {
                    Text("ویرایش", color = RadarCyan, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = RadarCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Expandable editor panel
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Rename row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = editedName,
                            onValueChange = { editedName = it },
                            label = { Text("ویرایش نام") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AmberPrimary,
                                unfocusedBorderColor = SurfaceBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = AmberPrimary,
                                unfocusedLabelColor = TextSecondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_rename_custom_${entry.id}")
                        )
                        Button(
                            onClick = { onRename(editedName) },
                            enabled = editedName.trim().isNotBlank() && editedName.trim() != entry.labelFa,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafeGreen,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("btn_save_rename_${entry.id}")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "ذخیره نام جدید", modifier = Modifier.size(20.dp))
                        }
                    }

                    // Per-object sensitivity slider + presets
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("حساسیت تشخیص این شیء", color = TextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                Text("$thresholdPct٪", color = AmberPrimary, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            }
                            Slider(
                                value = sliderThreshold.coerceIn(thresholdBounds.start, thresholdBounds.endInclusive),
                                onValueChange = { sliderThreshold = it },
                                onValueChangeFinished = { onSetThreshold(sliderThreshold) },
                                valueRange = thresholdBounds,
                                colors = SliderDefaults.colors(
                                    thumbColor = AmberPrimary,
                                    activeTrackColor = AmberPrimary,
                                    inactiveTrackColor = SurfaceDark
                                ),
                                modifier = Modifier
                                    .semantics {
                                        contentDescription = "حساسیت تشخیص ${entry.labelFa}، مقدار فعلی $thresholdPct درصد"
                                    }
                                    .testTag("slider_threshold_${entry.id}")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ThresholdMiniPill(
                                    label = "راحت $easyPct٪",
                                    active = sliderThreshold < easyMid,
                                    onClick = {
                                        sliderThreshold = easyPreset
                                        onSetThreshold(easyPreset)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                ThresholdMiniPill(
                                    label = "متعادل $balancedPct٪",
                                    active = sliderThreshold in easyMid..strictMid,
                                    onClick = {
                                        sliderThreshold = balancedPreset
                                        onSetThreshold(balancedPreset)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                ThresholdMiniPill(
                                    label = "دقیق $strictPct٪",
                                    active = sliderThreshold > strictMid,
                                    onClick = {
                                        sliderThreshold = strictPreset
                                        onSetThreshold(strictPreset)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Individual saved photos strip with delete controls
                    if (entry.photos.isNotEmpty()) {
                        Text(
                            text = "عکس‌های ذخیره‌شده (${entry.photos.size} از ۵):",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            entry.photos.forEachIndexed { idx, photo ->
                                val bmp = remember(photo.path) {
                                    if (photo.path.isNotBlank()) {
                                        try {
                                            BitmapFactory.decodeFile(photo.path)?.asImageBitmap()
                                        } catch (_: Exception) {
                                            null
                                        }
                                    } else null
                                }
                                Box(modifier = Modifier.size(78.dp)) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = "عکس شماره ${idx + 1} از ${entry.labelFa}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(SurfaceElevated)
                                        ) {
                                            Text("${idx + 1}", color = TextPrimary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (entry.photos.size > 1) {
                                        IconButton(
                                            onClick = { onDeletePhoto(photo.id) },
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .size(48.dp)
                                                .testTag("btn_delete_photo_${photo.id}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .background(DangerRed, CircleShape)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "حذف عکس شماره ${idx + 1}",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Add photo actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onAddMoreFromCamera,
                            enabled = hasCameraPermission,
                            border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.75f)),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_add_cam_${entry.id}")
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("عکس با دوربین", color = AmberPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onAddMoreFromGallery,
                            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.75f)),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_add_gal_${entry.id}")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("از گالری", color = RadarCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Reset calibration & full delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onResetCalibration,
                            border = BorderStroke(1.dp, SurfaceBorder),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_reset_calib_${entry.id}")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("بازنشانی تنظیم", color = TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onDelete,
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.8f)),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_delete_custom_${entry.id}")
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("حذف شیء", color = DangerRed, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThresholdMiniPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (active) AmberPrimary else SurfaceDark,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (active) AmberPrimary else SurfaceBorder),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.RadioButton
                selected = active
                contentDescription = "حساسیت $label"
            }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = label,
                color = if (active) Color.Black else TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
