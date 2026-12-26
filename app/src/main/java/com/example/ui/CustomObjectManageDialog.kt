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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CustomObjectSummary
import com.example.service.CustomObjectDatabase
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Clean, minimal Home Screen quick-manage dialog for any custom object.
 * Provides ONLY essential controls: ON/OFF, rename, 3-pill accuracy, add angle, and safe delete.
 */
@Composable
fun CustomObjectManageDialog(
    entry: CustomObjectSummary,
    hasCameraPermission: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onRename: (String) -> Unit,
    onSetThreshold: (Float) -> Unit,
    onAddMoreAngles: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var editedName by remember(entry.id, entry.labelFa) { mutableStateOf(entry.labelFa) }
    var confirmDelete by remember(entry.id) { mutableStateOf(false) }

    val thumbBitmap = remember(entry.thumbnailPath) {
        entry.thumbnailPath?.let { path ->
            try {
                BitmapFactory.decodeFile(path)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }

    val (easyPreset, balancedPreset, strictPreset) = remember(entry.engineType) {
        CustomObjectDatabase.presetsFor(entry.engineType)
    }
    val easyMid = (easyPreset + balancedPreset) / 2f
    val strictMid = (balancedPreset + strictPreset) / 2f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.5.dp, RadarCyan.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .testTag("dialog_manage_custom_object")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header with big thumbnail + active switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (thumbBitmap != null) {
                                Image(
                                    bitmap = thumbBitmap,
                                    contentDescription = entry.labelFa,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(SurfaceElevated)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = AmberPrimary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = entry.labelFa,
                                    color = TextPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "${entry.sourcePhotoCount} زاویه ذخیره‌شده",
                                    color = if (entry.enabled) SafeGreen else TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Switch(
                            checked = entry.enabled,
                            onCheckedChange = onToggleEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = SafeGreen
                            ),
                            modifier = Modifier.testTag("switch_manage_custom_enabled")
                        )

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_close_manage_custom")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "بستن",
                                tint = TextSecondary
                            )
                        }
                    }

                    // Rename row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = editedName,
                            onValueChange = { editedName = it },
                            label = { Text("نام شیء") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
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
                                .testTag("input_manage_rename_custom")
                        )
                        Button(
                            onClick = { onRename(editedName.trim()) },
                            enabled = editedName.trim().isNotBlank() && editedName.trim() != entry.labelFa,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafeGreen,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("btn_manage_save_rename")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "ذخیره نام جدید",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Simple 3-choice sensitivity pills (no confusing slider!)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "دقت تشخیص",
                            color = TextSecondary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SimpleAccuracyPill(
                                label = "راحت",
                                active = entry.matchThreshold < easyMid,
                                onClick = { onSetThreshold(easyPreset) },
                                modifier = Modifier.weight(1f)
                            )
                            SimpleAccuracyPill(
                                label = "متعادل",
                                active = entry.matchThreshold in easyMid..strictMid,
                                onClick = { onSetThreshold(balancedPreset) },
                                modifier = Modifier.weight(1f)
                            )
                            SimpleAccuracyPill(
                                label = "دقیق",
                                active = entry.matchThreshold > strictMid,
                                onClick = { onSetThreshold(strictPreset) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Add another angle button (launches fast auto-burst!)
                    Button(
                        onClick = onAddMoreAngles,
                        enabled = hasCameraPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberPrimary,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "افزودن زاویه جدید برای ${entry.labelFa}"
                            }
                            .testTag("btn_manage_add_angle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddAPhoto,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "افزودن زاویه جدید",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    // Safe inline delete confirmation
                    if (!confirmDelete) {
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            border = BorderStroke(1.5.dp, DangerRed.copy(alpha = 0.85f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("btn_manage_delete_custom")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = DangerRed,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "حذف «${entry.labelFa}»",
                                color = DangerRed,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    } else {
                        Surface(
                            color = DangerRedContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, DangerRed),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = onDelete,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DangerRed,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("btn_manage_confirm_delete")
                                ) {
                                    Text("بله، حذف شود", fontWeight = FontWeight.Black, fontSize = 14.sp)
                                }
                                OutlinedButton(
                                    onClick = { confirmDelete = false },
                                    border = BorderStroke(1.dp, SurfaceBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("انصراف", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
private fun SimpleAccuracyPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (active) AmberPrimary else SurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, if (active) AmberPrimary else SurfaceBorder),
        modifier = modifier
            .height(50.dp)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.RadioButton
                selected = active
                contentDescription = "دقت $label"
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (active) Color.Black else TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}
