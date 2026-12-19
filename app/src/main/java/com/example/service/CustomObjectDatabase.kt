package com.example.service

import android.content.Context
import android.graphics.Bitmap
import com.example.model.CustomObjectSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Persistent on-device prototype database for user-trained custom objects.
 * Stores metadata + augmented L2-normalized feature vectors in filesDir/custom_objects/registry.json
 * along with compact JPEG thumbnails for preview.
 */
class CustomObjectDatabase(context: Context) {

    private val storageDir = File(context.applicationContext.filesDir, DIR_NAME)
    private val registryFile = File(storageDir, REGISTRY_FILE_NAME)

    private data class StoredRecord(
        val id: String,
        val labelFa: String,
        val enabled: Boolean,
        val sourcePhotoCount: Int,
        val prototypes: List<FloatArray>,
        val thumbnailPath: String?,
        val createdAtMs: Long
    )

    @Volatile
    private var records: List<StoredRecord> = emptyList()

    private val _summaries = MutableStateFlow<List<CustomObjectSummary>>(emptyList())
    val summaries: StateFlow<List<CustomObjectSummary>> = _summaries.asStateFlow()

    init {
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
        reloadFromDisk()
    }

    @Synchronized
    fun reloadFromDisk() {
        val loaded = mutableListOf<StoredRecord>()
        if (registryFile.exists()) {
            try {
                val arr = JSONArray(registryFile.readText(Charsets.UTF_8))
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val labelFa = obj.optString("labelFa").takeIf { it.isNotBlank() } ?: continue
                    val enabled = obj.optBoolean("enabled", true)
                    val sourceCount = obj.optInt("sourcePhotoCount", 1).coerceAtLeast(1)
                    val createdAt = obj.optLong("createdAtMs", System.currentTimeMillis())
                    val thumbPath = obj.optString("thumbnailPath").takeIf {
                        it.isNotBlank() && File(it).exists()
                    }
                    val protoArr = obj.optJSONArray("prototypes") ?: continue
                    val protos = mutableListOf<FloatArray>()
                    for (p in 0 until protoArr.length()) {
                        val vecArr = protoArr.optJSONArray(p) ?: continue
                        val vec = FloatArray(vecArr.length())
                        for (k in 0 until vecArr.length()) {
                            vec[k] = vecArr.optDouble(k, 0.0).toFloat()
                        }
                        if (vec.size == CustomObjectFeatureExtractor.FEATURE_DIM) {
                            protos.add(vec)
                        }
                    }
                    if (protos.isNotEmpty()) {
                        loaded.add(
                            StoredRecord(
                                id = id,
                                labelFa = labelFa,
                                enabled = enabled,
                                sourcePhotoCount = sourceCount,
                                prototypes = protos,
                                thumbnailPath = thumbPath,
                                createdAtMs = createdAt
                            )
                        )
                    }
                }
            } catch (_: Exception) {
            }
        }
        records = loaded
        publishSummaries()
    }

    /**
     * Generates augmented samples (rotations, mirror flip, crops, lighting shifts) from [photo]
     * and creates a new custom category or appends samples to an existing category with the same name.
     * Returns the summary and the list of augmentation labels generated.
     */
    @Synchronized
    fun trainFromPhoto(
        labelFa: String,
        photo: Bitmap,
        targetId: String? = null
    ): Pair<CustomObjectSummary, List<String>>? {
        val cleanName = labelFa.trim().take(36)
        if (cleanName.isBlank()) return null

        val augResult = CustomObjectFeatureExtractor.extractTrainingAugmentations(photo)
        val now = System.currentTimeMillis()
        val existingIdx = when {
            targetId != null -> records.indexOfFirst { it.id == targetId }
            else -> records.indexOfFirst { it.labelFa.equals(cleanName, ignoreCase = true) }
        }

        val updatedList = records.toMutableList()
        val savedRecord: StoredRecord

        if (existingIdx >= 0) {
            val prev = updatedList[existingIdx]
            val thumbPath = prev.thumbnailPath ?: saveThumbnail(prev.id, augResult.thumbnailBitmap)
            val mergedProtos = (prev.prototypes + augResult.prototypes).takeLast(MAX_PROTOTYPES_PER_OBJECT)
            savedRecord = prev.copy(
                labelFa = cleanName,
                enabled = true,
                sourcePhotoCount = prev.sourcePhotoCount + 1,
                prototypes = mergedProtos,
                thumbnailPath = thumbPath
            )
            updatedList[existingIdx] = savedRecord
        } else {
            val newId = "obj_${UUID.randomUUID().toString().take(8)}"
            val thumbPath = saveThumbnail(newId, augResult.thumbnailBitmap)
            savedRecord = StoredRecord(
                id = newId,
                labelFa = cleanName,
                enabled = true,
                sourcePhotoCount = 1,
                prototypes = augResult.prototypes.takeLast(MAX_PROTOTYPES_PER_OBJECT),
                thumbnailPath = thumbPath,
                createdAtMs = now
            )
            updatedList.add(0, savedRecord)
        }

        augResult.thumbnailBitmap.recycle()

        records = updatedList
        persistToDisk()
        publishSummaries()

        return savedRecord.toSummary() to augResult.augmentationNames
    }

    @Synchronized
    fun setEnabled(id: String, enabled: Boolean) {
        records = records.map { rec ->
            if (rec.id == id) rec.copy(enabled = enabled) else rec
        }
        persistToDisk()
        publishSummaries()
    }

    @Synchronized
    fun deleteObject(id: String) {
        val target = records.firstOrNull { it.id == id }
        target?.thumbnailPath?.let { path ->
            try {
                File(path).delete()
            } catch (_: Exception) {
            }
        }
        records = records.filterNot { it.id == id }
        persistToDisk()
        publishSummaries()
    }

    @Synchronized
    fun clearAll() {
        records.forEach { rec ->
            rec.thumbnailPath?.let { path ->
                try {
                    File(path).delete()
                } catch (_: Exception) {
                }
            }
        }
        records = emptyList()
        persistToDisk()
        publishSummaries()
    }

    fun hasEnabledObjects(): Boolean = records.any { it.enabled }

    /**
     * Matches a live camera frame against all enabled custom objects using multi-crop
     * prototypical cosine similarity. Returns ("custom:<label>", confidence) pairs.
     */
    fun matchFrame(
        frameBitmap: Bitmap,
        minSimilarity: Float = DEFAULT_MATCH_THRESHOLD
    ): List<Pair<String, Float>> {
        val activeRecords = records.filter { it.enabled }
        if (activeRecords.isEmpty()) return emptyList()

        val probeResult = CustomObjectFeatureExtractor.extractLiveFrameProbes(frameBitmap)
        if (!probeResult.hasEnoughDetail) return emptyList()

        val matches = mutableListOf<Pair<String, Float>>()
        for (rec in activeRecords) {
            val rawSim = CustomObjectFeatureExtractor.scorePrototypes(
                frameDescriptors = probeResult.descriptors,
                objectPrototypes = rec.prototypes
            )
            if (rawSim >= minSimilarity) {
                // Map cosine similarity [threshold..1.0] into clear confidence scale [0.58..0.98]
                val mapped = (0.58f + ((rawSim - minSimilarity) / (1f - minSimilarity).coerceAtLeast(0.05f)) * 0.40f)
                    .coerceIn(0.55f, 0.99f)
                matches.add("${CUSTOM_PREFIX}${rec.labelFa}" to mapped)
            }
        }
        return matches.sortedByDescending { it.second }
    }

    private fun saveThumbnail(id: String, bitmap: Bitmap): String? {
        return try {
            if (!storageDir.exists()) storageDir.mkdirs()
            val outFile = File(storageDir, "$id.jpg")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, stream)
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun persistToDisk() {
        try {
            if (!storageDir.exists()) storageDir.mkdirs()
            val arr = JSONArray()
            for (rec in records) {
                val obj = JSONObject()
                obj.put("id", rec.id)
                obj.put("labelFa", rec.labelFa)
                obj.put("enabled", rec.enabled)
                obj.put("sourcePhotoCount", rec.sourcePhotoCount)
                obj.put("createdAtMs", rec.createdAtMs)
                if (rec.thumbnailPath != null) {
                    obj.put("thumbnailPath", rec.thumbnailPath)
                }
                val protoArr = JSONArray()
                for (vec in rec.prototypes) {
                    val vecArr = JSONArray()
                    for (v in vec) {
                        vecArr.put(v.toDouble())
                    }
                    protoArr.put(vecArr)
                }
                obj.put("prototypes", protoArr)
                arr.put(obj)
            }
            registryFile.writeText(arr.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    private fun publishSummaries() {
        _summaries.value = records.map { it.toSummary() }
    }

    private fun StoredRecord.toSummary(): CustomObjectSummary = CustomObjectSummary(
        id = id,
        labelFa = labelFa,
        enabled = enabled,
        sourcePhotoCount = sourcePhotoCount,
        augmentedSampleCount = prototypes.size,
        thumbnailPath = thumbnailPath,
        createdAtMs = createdAtMs
    )

    companion object {
        const val CUSTOM_PREFIX = "custom:"
        const val DEFAULT_MATCH_THRESHOLD = 0.78f
        private const val DIR_NAME = "custom_objects"
        private const val REGISTRY_FILE_NAME = "registry.json"
        private const val MAX_PROTOTYPES_PER_OBJECT = 50
    }
}
