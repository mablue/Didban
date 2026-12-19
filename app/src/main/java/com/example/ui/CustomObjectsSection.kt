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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CustomObjectSummary
import androidx.compose.ui.res.painterResource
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

@Composable
fun CustomObjectsSection(
    customObjects: List<CustomObjectSummary>,
    trainingStatus: String?,
    isTraining: Boolean,
    hasCameraPermission: Boolean,
    onCaptureFromCamera: (labelFa: String, targetId: String?) -> Unit,
    onTrainFromBitmap: (labelFa: String, bitmap: Bitmap, targetId: String?) -> Unit,
    onToggleCustomObject: (String, Boolean) -> Unit,
    onDeleteCustomObject: (String) -> Unit
) {
    val context = LocalContext.current
    var objectName by remember { mutableStateOf("") }
    var pendingTargetId by remember { mutableStateOf<String?>(null) }
    var pendingTargetName by remember { mutableStateOf("") }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bmp = decodeSampledBitmap(context, uri, maxSize = 512)
            val label = if (pendingTargetId != null && pendingTargetName.isNotBlank()) {
                pendingTargetName
            } else {
                objectName.trim()
            }
            if (bmp != null && label.isNotBlank()) {
                onTrainFromBitmap(label, bmp, pendingTargetId)
                if (pendingTargetId == null) objectName = ""
            }
        }
        pendingTargetId = null
        pendingTargetName = ""
    }

    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_didban_custom_photo_1797689236398),
                contentDescription = "با گرفتن ۱ تا ۲ عکس، شیء جدید را به برنامه یاد بدهید",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(14.dp))
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = AmberPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "یاد دادن شیء جدید با عکس",
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Text(
                text = "اسم را بنویسید و ۱ تا ۲ عکس بگیرید تا برنامه آن را بشناسد و بخواند.",
                color = TextSecondary,
                fontSize = 13.5.sp,
                lineHeight = 20.sp
            )

            OutlinedTextField(
                value = objectName,
                onValueChange = { objectName = it },
                label = { Text("نام شیء (مثلاً: کیف پول، جعبه دارو، کلید)") },
                placeholder = { Text("نام فارسی دلخواه...") },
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
                    .fillMaxWidth()
                    .testTag("input_custom_object_name")
            )

            val canTrain = objectName.trim().isNotBlank() && !isTraining
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val clean = objectName.trim()
                        if (clean.isNotBlank()) {
                            onCaptureFromCamera(clean, null)
                            objectName = ""
                        }
                    },
                    enabled = canTrain && hasCameraPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberPrimary,
                        contentColor = Color.Black
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = "گرفتن عکس با دوربین و یاد دادن شیء"
                        }
                        .testTag("btn_train_from_camera")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("با دوربین", fontSize = 15.sp, fontWeight = FontWeight.Black)
                }

                OutlinedButton(
                    onClick = {
                        pendingTargetId = null
                        pendingTargetName = ""
                        galleryPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = canTrain,
                    border = BorderStroke(1.5.dp, if (canTrain) RadarCyan else SurfaceBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = "انتخاب عکس از گالری گوشی برای یاد دادن شیء"
                        }
                        .testTag("btn_train_from_gallery")
                ) {
                    Icon(
                        Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = if (canTrain) RadarCyan else TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "از گالری",
                        color = if (canTrain) RadarCyan else TextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            if (isTraining || trainingStatus != null) {
                Surface(
                    color = SafeGreenDark.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isTraining) AmberPrimary else SafeGreen.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isTraining) {
                            CircularProgressIndicator(
                                color = AmberPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = trainingStatus ?: "در حال پردازش...",
                            color = if (isTraining) AmberPrimary else SafeGreen,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (customObjects.isNotEmpty()) {
                Text(
                    text = "دیتابیس اشیاء شخصی (${customObjects.size} مورد):",
                    color = TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )

                customObjects.forEach { entry ->
                    CustomObjectRow(
                        entry = entry,
                        onToggle = { onToggleCustomObject(entry.id, !entry.enabled) },
                        onAddMoreFromCamera = {
                            onCaptureFromCamera(entry.labelFa, entry.id)
                        },
                        onAddMoreFromGallery = {
                            pendingTargetId = entry.id
                            pendingTargetName = entry.labelFa
                            galleryPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onDelete = { onDeleteCustomObject(entry.id) },
                        hasCameraPermission = hasCameraPermission
                    )
                }
            } else {
                Text(
                    text = "هنوز شیء شخصی اضافه نکرده‌اید. نام آن را بنویسید و با دوربین یا گالری ۱ تا ۲ عکس بگیرید.",
                    color = WarningOrange.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun CustomObjectRow(
    entry: CustomObjectSummary,
    hasCameraPermission: Boolean,
    onToggle: () -> Unit,
    onAddMoreFromCamera: () -> Unit,
    onAddMoreFromGallery: () -> Unit,
    onDelete: () -> Unit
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

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (entry.enabled) SafeGreen.copy(alpha = 0.65f) else SurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_obj_row_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .semantics(mergeDescendants = true) {
                        role = Role.Switch
                        stateDescription = if (entry.enabled) "فعال" else "غیرفعال"
                        contentDescription = "شیء شخصی ${entry.labelFa}، ${entry.sourcePhotoCount} عکس و ${entry.augmentedSampleCount} نمونه آموزشی، وضعیت: ${if (entry.enabled) "فعال" else "غیرفعال"}"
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
                                .size(60.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceElevated)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(28.dp))
                        }
                    }

                    Column {
                        Text(
                            text = entry.labelFa,
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "${entry.sourcePhotoCount} عکس • ${entry.augmentedSampleCount} نمونه",
                            color = if (entry.enabled) SafeGreen else TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onAddMoreFromCamera,
                    enabled = hasCameraPermission,
                    border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .semantics {
                            contentDescription = "افزودن عکس جدید با دوربین برای بهبود تشخیص ${entry.labelFa}"
                        }
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("عکس جدید", color = AmberPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onAddMoreFromGallery,
                    border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .semantics {
                            contentDescription = "افزودن عکس از گالری برای ${entry.labelFa}"
                        }
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("از گالری", color = RadarCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_delete_custom_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "حذف ${entry.labelFa} از دیتابیس",
                        tint = DangerRed
                    )
                }
            }
        }
    }
}

private fun decodeSampledBitmap(context: Context, uri: Uri, maxSize: Int): Bitmap? {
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
