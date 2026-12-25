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
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CustomObjectSummary
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.RadarCyan
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.SafeGreenDark
import com.example.ui.theme.SurfaceBorder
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
    onRenameCustomObject: (String, String) -> Unit,
    onSetCustomObjectThreshold: (String, Float) -> Unit,
    onDeleteCustomObjectPhoto: (String, String) -> Unit,
    onResetCustomObjectCalibration: (String) -> Unit,
    onOpenCalibrationTest: (String) -> Unit,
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
                    .height(120.dp)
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
                    text = "یاد دادن شیء جدید (موتور عصبی آفلاین)",
                    color = TextPrimary,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Text(
                text = "اسم را بنویسید و ۱ تا ۵ عکس بگیرید. برنامه با موتور عصبی MobileNetV3 و برش هوشمند اشیاء آموزش می‌دهد و بعد برای تست و تنظیم دقیق با شما همراه می‌شود.",
                color = TextSecondary,
                fontSize = 12.5.sp,
                lineHeight = 19.sp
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
                        .height(56.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = "گرفتن عکس با دوربین و یاد دادن شیء"
                        }
                        .testTag("btn_train_from_camera")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("با دوربین", fontSize = 14.5.sp, fontWeight = FontWeight.Black)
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
                        .height(56.dp)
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
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "از گالری",
                        color = if (canTrain) RadarCyan else TextSecondary,
                        fontSize = 14.5.sp,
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
                            text = trainingStatus ?: "در حال پردازش ویژگی‌های عصبی...",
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
                    CustomObjectEditorCard(
                        entry = entry,
                        hasCameraPermission = hasCameraPermission,
                        onToggle = { onToggleCustomObject(entry.id, !entry.enabled) },
                        onRename = { newName -> onRenameCustomObject(entry.id, newName) },
                        onSetThreshold = { thr -> onSetCustomObjectThreshold(entry.id, thr) },
                        onDeletePhoto = { photoId -> onDeleteCustomObjectPhoto(entry.id, photoId) },
                        onResetCalibration = { onResetCustomObjectCalibration(entry.id) },
                        onOpenCalibrationTest = { onOpenCalibrationTest(entry.id) },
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
                        onDelete = { onDeleteCustomObject(entry.id) }
                    )
                }
            } else {
                Text(
                    text = "هنوز شیء شخصی اضافه نکرده‌اید. نام آن را بنویسید و با دوربین یا گالری ۱ تا ۵ عکس بگیرید.",
                    color = WarningOrange.copy(alpha = 0.85f),
                    fontSize = 11.5.sp
                )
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
