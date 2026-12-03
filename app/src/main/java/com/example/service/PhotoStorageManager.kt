package com.example.service

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CapturedStorageStats(
    val count: Int = 0,
    val totalBytes: Long = 0L
)

class PhotoStorageManager(private val context: Context) {

    private val _storageStats = MutableStateFlow(CapturedStorageStats())
    val storageStats: StateFlow<CapturedStorageStats> = _storageStats.asStateFlow()

    private val writeLock = Any()

    init {
        refreshStats()
    }

    fun refreshStats(): CapturedStorageStats {
        val stats = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            queryMediaStoreItems().let { list ->
                CapturedStorageStats(
                    count = list.size,
                    totalBytes = list.sumOf { it.sizeBytes }
                )
            }
        } else {
            val files = legacyCaptureDir().listFiles()?.filter { it.isFile }.orEmpty()
            CapturedStorageStats(
                count = files.size,
                totalBytes = files.sumOf { it.length() }
            )
        }
        _storageStats.value = stats
        return stats
    }

    fun saveDetectionPhoto(jpegBytes: ByteArray, labelHint: String): String? {
        if (jpegBytes.isEmpty()) return null
        synchronized(writeLock) {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
            val safeHint = labelHint
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .take(18)
                .trim('_')
                .ifBlank { "obj" }
            val fileName = "didban_${timestamp}_${safeHint}.jpg"

            val savedPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToMediaStoreRingBuffer(jpegBytes, fileName)
            } else {
                saveToLegacyDirRingBuffer(jpegBytes, fileName)
            }
            refreshStats()
            return savedPath
        }
    }

    fun clearAllCapturedPhotos(): Int {
        synchronized(writeLock) {
            var deleted = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val items = queryMediaStoreItems()
                items.forEach { item ->
                    try {
                        deleted += context.contentResolver.delete(item.uri, null, null)
                    } catch (_: Exception) {
                    }
                }
            }
            val legacyFiles = legacyCaptureDir().listFiles()?.filter { it.isFile }.orEmpty()
            legacyFiles.forEach { file ->
                if (file.delete()) deleted++
            }
            refreshStats()
            return deleted
        }
    }

    private fun saveToMediaStoreRingBuffer(jpegBytes: ByteArray, fileName: String): String? {
        val resolver = context.contentResolver
        val existing = queryMediaStoreItems()
        val availableBytes = getAvailableStorageBytes(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                ?: context.filesDir
        )

        val toDelete = selectItemsToEvict(
            sizesOldestFirst = existing.map { it.sizeBytes },
            incomingBytes = jpegBytes.size.toLong(),
            availableFreeBytes = availableBytes
        )
        for (i in 0 until toDelete) {
            try {
                resolver.delete(existing[i].uri, null, null)
            } catch (_: Exception) {
            }
        }

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Didban")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val uri = try {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        } catch (_: Exception) {
            null
        } ?: return saveToLegacyDirRingBuffer(jpegBytes, fileName)

        return try {
            resolver.openOutputStream(uri)?.use { out ->
                out.write(jpegBytes)
                out.flush()
            } ?: throw IllegalStateException("Null output stream")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            }
            "Pictures/Didban/$fileName"
        } catch (_: Exception) {
            try {
                resolver.delete(uri, null, null)
            } catch (_: Exception) {
            }
            saveToLegacyDirRingBuffer(jpegBytes, fileName)
        }
    }

    private fun saveToLegacyDirRingBuffer(jpegBytes: ByteArray, fileName: String): String? {
        val dir = legacyCaptureDir()
        if (!dir.exists()) dir.mkdirs()

        val availableBytes = getAvailableStorageBytes(dir)
        evictOldestFiles(
            directory = dir,
            incomingBytes = jpegBytes.size.toLong(),
            availableFreeBytes = availableBytes
        )

        val outFile = File(dir, fileName)
        return try {
            outFile.outputStream().use { out ->
                out.write(jpegBytes)
                out.flush()
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun legacyCaptureDir(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            ?: File(context.filesDir, "pictures")
        return File(base, "Didban")
    }

    private data class StoredMediaItem(val uri: Uri, val sizeBytes: Long)

    private fun queryMediaStoreItems(): List<StoredMediaItem> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptyList()
        val result = mutableListOf<StoredMediaItem>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_ADDED
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val selectionArgs = arrayOf("${Environment.DIRECTORY_PICTURES}/Didban%")
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} ASC"

        try {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val uri = ContentUris.withAppendedId(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    result.add(StoredMediaItem(uri = uri, sizeBytes = size))
                }
            }
        } catch (_: Exception) {
        }
        return result
    }

    companion object {
        const val MIN_FREE_DEVICE_BYTES = 180L * 1024L * 1024L
        const val MAX_ALBUM_BYTES = 100L * 1024L * 1024L
        const val MAX_ALBUM_COUNT = 200

        fun getAvailableStorageBytes(path: File): Long {
            return try {
                val target = if (path.exists()) path else (path.parentFile ?: path)
                StatFs(target.absolutePath).availableBytes
            } catch (_: Exception) {
                Long.MAX_VALUE
            }
        }

        /**
         * Returns how many oldest items should be deleted before writing [incomingBytes].
         */
        fun selectItemsToEvict(
            sizesOldestFirst: List<Long>,
            incomingBytes: Long,
            availableFreeBytes: Long,
            maxAlbumBytes: Long = MAX_ALBUM_BYTES,
            maxAlbumCount: Int = MAX_ALBUM_COUNT,
            minFreeDeviceBytes: Long = MIN_FREE_DEVICE_BYTES
        ): Int {
            var remainingCount = sizesOldestFirst.size
            var remainingAlbumBytes = sizesOldestFirst.sum()
            var projectedFree = availableFreeBytes - incomingBytes
            var evictCount = 0

            while (evictCount < sizesOldestFirst.size) {
                val overCount = remainingCount >= maxAlbumCount
                val overAlbumQuota = (remainingAlbumBytes + incomingBytes) > maxAlbumBytes
                val lowDeviceSpace = projectedFree < minFreeDeviceBytes
                if (!overCount && !overAlbumQuota && !lowDeviceSpace) {
                    break
                }
                val freed = sizesOldestFirst[evictCount].coerceAtLeast(0L)
                remainingAlbumBytes = (remainingAlbumBytes - freed).coerceAtLeast(0L)
                projectedFree += freed
                remainingCount--
                evictCount++
            }
            return evictCount
        }

        fun evictOldestFiles(
            directory: File,
            incomingBytes: Long,
            availableFreeBytes: Long,
            maxAlbumBytes: Long = MAX_ALBUM_BYTES,
            maxAlbumCount: Int = MAX_ALBUM_COUNT,
            minFreeDeviceBytes: Long = MIN_FREE_DEVICE_BYTES
        ): Int {
            val filesOldestFirst = directory.listFiles()
                ?.filter { it.isFile }
                ?.sortedWith(compareBy<File> { it.lastModified() }.thenBy { it.name })
                .orEmpty()

            val toEvict = selectItemsToEvict(
                sizesOldestFirst = filesOldestFirst.map { it.length() },
                incomingBytes = incomingBytes,
                availableFreeBytes = availableFreeBytes,
                maxAlbumBytes = maxAlbumBytes,
                maxAlbumCount = maxAlbumCount,
                minFreeDeviceBytes = minFreeDeviceBytes
            )
            var deleted = 0
            for (i in 0 until toEvict) {
                if (filesOldestFirst[i].delete()) deleted++
            }
            return deleted
        }
    }
}
