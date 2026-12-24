package com.example.service

import android.content.Context
import android.graphics.Bitmap
import com.example.model.CalibrationFeedback
import com.example.model.CalibrationProbeResult
import com.example.model.CustomObjectPhoto
import com.example.model.CustomObjectSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Persistent on-device prototype database for user-trained custom objects.
 * Supports:
 *  - Per-photo prototype storage (add/view/delete individual training photos)
 *  - Per-object sensitivity threshold (0.55..0.95)
 *  - Negative ("NOT this object") prototype bank to suppress false positives
 *  - Live frame evaluation & interactive calibration auto-tuning
 *  - Anti-spam hint tracking when an object triggers continuously
 */
class CustomObjectDatabase(context: Context) {

    private val storageDir = File(context.applicationContext.filesDir, DIR_NAME)
    private val registryFile = File(storageDir, REGISTRY_FILE_NAME)

    private data class PhotoEntry(
        val id: String,
        val path: String,
        val prototypes: List<FloatArray>
    )

    private data class StoredRecord(
        val id: String,
        val labelFa: String,
        val enabled: Boolean,
        val photoEntries: List<PhotoEntry>,
        val negativePrototypes: List<FloatArray>,
        val matchThreshold: Float,
        val positiveHits: Int,
        val falsePositives: Int,
        val missedCount: Int,
        val createdAtMs: Long,
        val allPositivePrototypes: List<FloatArray> = photoEntries.flatMap { it.prototypes },
        val positiveCentroid: FloatArray = CustomObjectFeatureExtractor.computeCentroid(allPositivePrototypes),
        val consecutiveMatchCount: Int = 0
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
                    val createdAt = obj.optLong("createdAtMs", System.currentTimeMillis())
                    val threshold = obj.optDouble(
                        "matchThreshold",
                        DEFAULT_MATCH_THRESHOLD.toDouble()
                    ).toFloat().coerceIn(
                        CustomObjectFeatureExtractor.MIN_MATCH_THRESHOLD,
                        CustomObjectFeatureExtractor.MAX_MATCH_THRESHOLD
                    )
                    val positiveHits = obj.optInt("positiveHits", 0).coerceAtLeast(0)
                    val falsePositives = obj.optInt("falsePositives", 0).coerceAtLeast(0)
                    val missedCount = obj.optInt("missedCount", 0).coerceAtLeast(0)

                    val photoEntries = mutableListOf<PhotoEntry>()
                    val photosArr = obj.optJSONArray("photoEntries")
                    if (photosArr != null) {
                        for (p in 0 until photosArr.length()) {
                            val pObj = photosArr.optJSONObject(p) ?: continue
                            val pId = pObj.optString("id").takeIf { it.isNotBlank() } ?: continue
                            val pPath = pObj.optString("path").orEmpty()
                            val protos = parseVectorArray(pObj.optJSONArray("prototypes"))
                            if (protos.isNotEmpty()) {
                                photoEntries.add(PhotoEntry(id = pId, path = pPath, prototypes = protos))
                            }
                        }
                    } else {
                        // Backward-compatible migration from legacy flat prototypes array
                        val legacyThumb = obj.optString("thumbnailPath").takeIf {
                            it.isNotBlank() && File(it).exists()
                        }.orEmpty()
                        val legacyProtos = parseVectorArray(obj.optJSONArray("prototypes"))
                        if (legacyProtos.isNotEmpty()) {
                            photoEntries.add(
                                PhotoEntry(
                                    id = "legacy_${id}",
                                    path = legacyThumb,
                                    prototypes = legacyProtos
                                )
                            )
                        }
                    }

                    val negativeProtos = parseVectorArray(obj.optJSONArray("negativePrototypes"))
                        .takeLast(MAX_NEGATIVE_PROTOTYPES)

                    if (photoEntries.isNotEmpty()) {
                        loaded.add(
                            StoredRecord(
                                id = id,
                                labelFa = labelFa,
                                enabled = enabled,
                                photoEntries = photoEntries.takeLast(MAX_PHOTOS_PER_OBJECT),
                                negativePrototypes = negativeProtos,
                                matchThreshold = threshold,
                                positiveHits = positiveHits,
                                falsePositives = falsePositives,
                                missedCount = missedCount,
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
     * Generates 18 augmented samples from [photo] and creates a new custom category or
     * appends a new photo entry to an existing category.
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
            val photoId = "ph_${UUID.randomUUID().toString().take(8)}"
            val photoPath = saveThumbnail("${prev.id}_$photoId", augResult.thumbnailBitmap).orEmpty()
            val newEntry = PhotoEntry(
                id = photoId,
                path = photoPath,
                prototypes = augResult.prototypes
            )
            val merged = (prev.photoEntries + newEntry)
            val trimmed = if (merged.size > MAX_PHOTOS_PER_OBJECT) {
                val dropped = merged.dropLast(MAX_PHOTOS_PER_OBJECT)
                dropped.forEach { deleteFileQuietly(it.path) }
                merged.takeLast(MAX_PHOTOS_PER_OBJECT)
            } else {
                merged
            }
            savedRecord = prev.copy(
                labelFa = cleanName,
                enabled = true,
                photoEntries = trimmed,
                allPositivePrototypes = trimmed.flatMap { it.prototypes },
                positiveCentroid = CustomObjectFeatureExtractor.computeCentroid(trimmed.flatMap { it.prototypes }),
                consecutiveMatchCount = 0
            )
            updatedList[existingIdx] = savedRecord
        } else {
            val newId = "obj_${UUID.randomUUID().toString().take(8)}"
            val photoId = "ph_${UUID.randomUUID().toString().take(8)}"
            val photoPath = saveThumbnail("${newId}_$photoId", augResult.thumbnailBitmap).orEmpty()
            val entry = PhotoEntry(
                id = photoId,
                path = photoPath,
                prototypes = augResult.prototypes
            )
            val protos = entry.prototypes
            savedRecord = StoredRecord(
                id = newId,
                labelFa = cleanName,
                enabled = true,
                photoEntries = listOf(entry),
                negativePrototypes = emptyList(),
                matchThreshold = DEFAULT_MATCH_THRESHOLD,
                positiveHits = 0,
                falsePositives = 0,
                missedCount = 0,
                createdAtMs = now,
                allPositivePrototypes = protos,
                positiveCentroid = CustomObjectFeatureExtractor.computeCentroid(protos)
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
    fun renameObject(id: String, newLabelFa: String): Boolean {
        val clean = newLabelFa.trim().take(36)
        if (clean.isBlank()) return false
        var changed = false
        records = records.map { rec ->
            if (rec.id == id && rec.labelFa != clean) {
                changed = true
                rec.copy(labelFa = clean)
            } else {
                rec
            }
        }
        if (changed) {
            persistToDisk()
            publishSummaries()
        }
        return changed
    }

    @Synchronized
    fun setObjectThreshold(id: String, threshold: Float) {
        val clamped = threshold.coerceIn(
            CustomObjectFeatureExtractor.MIN_MATCH_THRESHOLD,
            CustomObjectFeatureExtractor.MAX_MATCH_THRESHOLD
        )
        records = records.map { rec ->
            if (rec.id == id) {
                rec.copy(matchThreshold = clamped, consecutiveMatchCount = 0)
            } else {
                rec
            }
        }
        persistToDisk()
        publishSummaries()
    }

    @Synchronized
    fun deletePhotoFromObject(objectId: String, photoId: String): Boolean {
        val idx = records.indexOfFirst { it.id == objectId }
        if (idx < 0) return false
        val rec = records[idx]
        if (rec.photoEntries.size <= 1) return false

        val targetPhoto = rec.photoEntries.firstOrNull { it.id == photoId } ?: return false
        deleteFileQuietly(targetPhoto.path)

        val remaining = rec.photoEntries.filterNot { it.id == photoId }
        val remainingProtos = remaining.flatMap { it.prototypes }
        val updated = rec.copy(
            photoEntries = remaining,
            allPositivePrototypes = remainingProtos,
            positiveCentroid = CustomObjectFeatureExtractor.computeCentroid(remainingProtos),
            consecutiveMatchCount = 0
        )
        records = records.toMutableList().apply { set(idx, updated) }
        persistToDisk()
        publishSummaries()
        return true
    }

    @Synchronized
    fun resetObjectCalibration(id: String): Boolean {
        val idx = records.indexOfFirst { it.id == id }
        if (idx < 0) return false
        val rec = records[idx]
        val updated = rec.copy(
            negativePrototypes = emptyList(),
            matchThreshold = DEFAULT_MATCH_THRESHOLD,
            positiveHits = 0,
            falsePositives = 0,
            missedCount = 0,
            consecutiveMatchCount = 0
        )
        records = records.toMutableList().apply { set(idx, updated) }
        persistToDisk()
        publishSummaries()
        return true
    }

    @Synchronized
    fun setEnabled(id: String, enabled: Boolean) {
        records = records.map { rec ->
            if (rec.id == id) rec.copy(enabled = enabled, consecutiveMatchCount = 0) else rec
        }
        persistToDisk()
        publishSummaries()
    }

    @Synchronized
    fun deleteObject(id: String) {
        val target = records.firstOrNull { it.id == id }
        target?.photoEntries?.forEach { deleteFileQuietly(it.path) }
        records = records.filterNot { it.id == id }
        persistToDisk()
        publishSummaries()
    }

    @Synchronized
    fun clearAll() {
        records.forEach { rec ->
            rec.photoEntries.forEach { deleteFileQuietly(it.path) }
        }
        records = emptyList()
        persistToDisk()
        publishSummaries()
    }

    fun hasEnabledObjects(): Boolean = records.any { it.enabled }

    /**
     * Evaluates a live camera frame against a single custom object without modifying state.
     * Used by the interactive post-training test wizard.
     */
    fun evaluateLiveFrame(objectId: String, frameBitmap: Bitmap): CalibrationProbeResult? {
        val rec = records.firstOrNull { it.id == objectId } ?: return null
        val probe = CustomObjectFeatureExtractor.extractLiveFrameProbes(frameBitmap)
        if (!probe.hasEnoughDetail) {
            return CalibrationProbeResult(
                objectId = rec.id,
                objectLabelFa = rec.labelFa,
                rawSimilarity = 0f,
                positiveScore = 0f,
                negativePenalty = 0f,
                threshold = rec.matchThreshold,
                matched = false,
                explanationFa = "تصویر خیلی ساده یا تاریک است؛ شیء را با نور بهتر روبه‌روی دوربین بگیرید."
            )
        }

        val score = CustomObjectFeatureExtractor.scorePrototypesWithNegatives(
            frameDescriptors = probe.descriptors,
            positivePrototypes = rec.allPositivePrototypes,
            negativePrototypes = rec.negativePrototypes,
            cachedPositiveCentroid = rec.positiveCentroid
        )
        val matched = score.finalScore >= rec.matchThreshold
        val scorePct = (score.finalScore * 100f).roundToInt()
        val thrPct = (rec.matchThreshold * 100f).roundToInt()
        val negPct = (score.negativePenalty * 100f).roundToInt()
        val explanation = when {
            matched -> "تشخیص داده شد! شباهت $scorePct٪ (حد حساسیت: $thrPct٪). اگر درست است تایید کنید؛ اگر اشتباه است دکمه «اشتباه گفت» را بزنید."
            negPct >= 5 -> "تشخیص داده نشد (شباهت نهایی $scorePct٪ پس از کسر $negPct٪ جریمه شباهت به صحنه اشتباه). اگر شیء الان جلوی دوربین است، «تشخیص نداد» را بزنید."
            else -> "تشخیص داده نشد (شباهت $scorePct٪ کمتر از حد $thrPct٪). اگر شیء الان جلوی دوربین است، دکمه «تشخیص نداد» را بزنید تا حساسیت خودکار تنظیم شود."
        }

        return CalibrationProbeResult(
            objectId = rec.id,
            objectLabelFa = rec.labelFa,
            rawSimilarity = score.finalScore,
            positiveScore = score.positiveScore,
            negativePenalty = score.negativePenalty,
            threshold = rec.matchThreshold,
            matched = matched,
            explanationFa = explanation
        )
    }

    /**
     * Applies user feedback from live testing (CONFIRMED_GOOD, FALSE_POSITIVE, MISSED_DETECTION).
     * Automatically adjusts per-object threshold and optionally saves a negative prototype
     * from [frameBitmap] so lookalike backgrounds stop triggering false alarms.
     */
    @Synchronized
    fun applyCalibrationFeedback(
        objectId: String,
        feedback: CalibrationFeedback,
        frameBitmap: Bitmap? = null
    ): CalibrationProbeResult? {
        val idx = records.indexOfFirst { it.id == objectId }
        if (idx < 0) return null
        val rec = records[idx]

        val scoreObj = frameBitmap?.let { bmp ->
            val probe = CustomObjectFeatureExtractor.extractLiveFrameProbes(bmp)
            if (probe.hasEnoughDetail) {
                CustomObjectFeatureExtractor.scorePrototypesWithNegatives(
                    frameDescriptors = probe.descriptors,
                    positivePrototypes = rec.allPositivePrototypes,
                    negativePrototypes = rec.negativePrototypes,
                    cachedPositiveCentroid = rec.positiveCentroid
                )
            } else {
                null
            }
        }

        val suggestion = CustomObjectFeatureExtractor.suggestCalibrationUpdate(
            currentThreshold = rec.matchThreshold,
            measuredSimilarity = scoreObj?.finalScore,
            feedback = feedback
        )

        var updatedNegs = rec.negativePrototypes
        val candidateNeg = scoreObj?.bestProbeDescriptor
        if (suggestion.addNegativeFrame && candidateNeg != null) {
            val isDuplicate = updatedNegs.any {
                CustomObjectFeatureExtractor.cosineSimilarity(it, candidateNeg) > 0.985f
            }
            if (!isDuplicate) {
                updatedNegs = (updatedNegs + candidateNeg.copyOf()).takeLast(MAX_NEGATIVE_PROTOTYPES)
            }
        }

        val updated = rec.copy(
            negativePrototypes = updatedNegs,
            matchThreshold = suggestion.newThreshold,
            positiveHits = rec.positiveHits + if (feedback == CalibrationFeedback.CONFIRMED_GOOD) 1 else 0,
            falsePositives = rec.falsePositives + if (feedback == CalibrationFeedback.FALSE_POSITIVE) 1 else 0,
            missedCount = rec.missedCount + if (feedback == CalibrationFeedback.MISSED_DETECTION) 1 else 0,
            consecutiveMatchCount = 0
        )

        records = records.toMutableList().apply { set(idx, updated) }
        persistToDisk()
        publishSummaries()

        // Re-score the same frame against the updated calibration so user immediately sees the improvement
        val afterScore = frameBitmap?.let { bmp ->
            val probe = CustomObjectFeatureExtractor.extractLiveFrameProbes(bmp)
            if (probe.hasEnoughDetail) {
                CustomObjectFeatureExtractor.scorePrototypesWithNegatives(
                    frameDescriptors = probe.descriptors,
                    positivePrototypes = updated.allPositivePrototypes,
                    negativePrototypes = updated.negativePrototypes,
                    cachedPositiveCentroid = updated.positiveCentroid
                )
            } else {
                null
            }
        }
        val finalSim = afterScore?.finalScore ?: scoreObj?.finalScore ?: 0f

        return CalibrationProbeResult(
            objectId = updated.id,
            objectLabelFa = updated.labelFa,
            rawSimilarity = finalSim,
            positiveScore = afterScore?.positiveScore ?: scoreObj?.positiveScore ?: 0f,
            negativePenalty = afterScore?.negativePenalty ?: scoreObj?.negativePenalty ?: 0f,
            threshold = updated.matchThreshold,
            matched = finalSim >= updated.matchThreshold,
            explanationFa = suggestion.explanationFa
        )
    }

    /**
     * Matches a live camera frame against all enabled custom objects using each object's own
     * sensitivity threshold and negative prototype rejection.
     * Pass [minSimilarity] explicitly only to override per-object thresholds (e.g. unit tests).
     */
    fun matchFrame(
        frameBitmap: Bitmap,
        minSimilarity: Float? = null
    ): List<Pair<String, Float>> {
        val activeRecords = records.filter { it.enabled }
        if (activeRecords.isEmpty()) return emptyList()

        val probeResult = CustomObjectFeatureExtractor.extractLiveFrameProbes(frameBitmap)
        if (!probeResult.hasEnoughDetail) return emptyList()

        val matches = mutableListOf<Pair<String, Float>>()
        var hintChanged = false
        val updatedRecords = records.toMutableList()

        for (i in updatedRecords.indices) {
            val rec = updatedRecords[i]
            if (!rec.enabled) continue

            val score = CustomObjectFeatureExtractor.scorePrototypesWithNegatives(
                frameDescriptors = probeResult.descriptors,
                positivePrototypes = rec.allPositivePrototypes,
                negativePrototypes = rec.negativePrototypes,
                cachedPositiveCentroid = rec.positiveCentroid
            )
            val effectiveThreshold = minSimilarity ?: rec.matchThreshold
            if (score.finalScore >= effectiveThreshold) {
                val mapped = (0.58f + ((score.finalScore - effectiveThreshold) /
                    (1f - effectiveThreshold).coerceAtLeast(0.05f)) * 0.40f)
                    .coerceIn(0.55f, 0.99f)
                matches.add("${CUSTOM_PREFIX}${rec.labelFa}" to mapped)
                val nextConsec = rec.consecutiveMatchCount + 1
                if (nextConsec == ANTI_SPAM_CONSECUTIVE_LIMIT) {
                    hintChanged = true
                }
                updatedRecords[i] = rec.copy(consecutiveMatchCount = nextConsec.coerceAtMost(ANTI_SPAM_CONSECUTIVE_LIMIT + 5))
            } else if (rec.consecutiveMatchCount != 0) {
                if (rec.consecutiveMatchCount >= ANTI_SPAM_CONSECUTIVE_LIMIT) {
                    hintChanged = true
                }
                updatedRecords[i] = rec.copy(consecutiveMatchCount = 0)
            }
        }

        records = updatedRecords
        if (hintChanged) {
            publishSummaries()
        }
        return matches.sortedByDescending { it.second }
    }

    private fun parseVectorArray(arr: JSONArray?): List<FloatArray> {
        if (arr == null) return emptyList()
        val list = mutableListOf<FloatArray>()
        for (p in 0 until arr.length()) {
            val vecArr = arr.optJSONArray(p) ?: continue
            if (vecArr.length() != CustomObjectFeatureExtractor.FEATURE_DIM) continue
            val vec = FloatArray(vecArr.length())
            for (k in 0 until vecArr.length()) {
                vec[k] = vecArr.optDouble(k, 0.0).toFloat()
            }
            list.add(vec)
        }
        return list
    }

    private fun encodeVectorArray(list: List<FloatArray>): JSONArray {
        val protoArr = JSONArray()
        for (vec in list) {
            val vecArr = JSONArray()
            for (v in vec) {
                vecArr.put(v.toDouble())
            }
            protoArr.put(vecArr)
        }
        return protoArr
    }

    private fun saveThumbnail(name: String, bitmap: Bitmap): String? {
        return try {
            if (!storageDir.exists()) storageDir.mkdirs()
            val outFile = File(storageDir, "$name.jpg")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, stream)
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun deleteFileQuietly(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            File(path).delete()
        } catch (_: Exception) {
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
                obj.put("matchThreshold", rec.matchThreshold.toDouble())
                obj.put("positiveHits", rec.positiveHits)
                obj.put("falsePositives", rec.falsePositives)
                obj.put("missedCount", rec.missedCount)
                obj.put("createdAtMs", rec.createdAtMs)

                val photosArr = JSONArray()
                for (photo in rec.photoEntries) {
                    val pObj = JSONObject()
                    pObj.put("id", photo.id)
                    pObj.put("path", photo.path)
                    pObj.put("prototypes", encodeVectorArray(photo.prototypes))
                    photosArr.put(pObj)
                }
                obj.put("photoEntries", photosArr)
                obj.put("negativePrototypes", encodeVectorArray(rec.negativePrototypes))
                arr.put(obj)
            }
            registryFile.writeText(arr.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    private fun publishSummaries() {
        _summaries.value = records.map { it.toSummary() }
    }

    private fun StoredRecord.toSummary(): CustomObjectSummary {
        val photos = photoEntries.map { entry ->
            CustomObjectPhoto(
                id = entry.id,
                path = entry.path,
                sampleCount = entry.prototypes.size
            )
        }
        val validThumb = photoEntries.firstOrNull {
            it.path.isNotBlank() && File(it.path).exists()
        }?.path
        val hint = when {
            consecutiveMatchCount >= ANTI_SPAM_CONSECUTIVE_LIMIT ->
                "مدام تشخیص می‌دهد؛ دکمه «تست و تنظیم هوشمند» را بزنید تا اشتباهات حذف شود."
            missedCount >= 2 && positiveHits == 0 ->
                "چند بار تشخیص نداد؛ عکس جدید با نور بهتر یا زاویه دیگر اضافه کنید."
            falsePositives >= 2 ->
                "برای کاهش خطا، ۱ عکس نزدیک‌تر از خود شیء اضافه کنید."
            else -> null
        }
        return CustomObjectSummary(
            id = id,
            labelFa = labelFa,
            enabled = enabled,
            sourcePhotoCount = photoEntries.size,
            augmentedSampleCount = allPositivePrototypes.size,
            thumbnailPath = validThumb,
            createdAtMs = createdAtMs,
            matchThreshold = matchThreshold,
            negativeSampleCount = negativePrototypes.size,
            positiveHits = positiveHits,
            falsePositives = falsePositives,
            missedCount = missedCount,
            photos = photos,
            autoHintFa = hint
        )
    }

    companion object {
        const val CUSTOM_PREFIX = "custom:"
        const val DEFAULT_MATCH_THRESHOLD = CustomObjectFeatureExtractor.DEFAULT_MATCH_THRESHOLD
        private const val DIR_NAME = "custom_objects"
        private const val REGISTRY_FILE_NAME = "registry.json"
        private const val MAX_PHOTOS_PER_OBJECT = 5
        private const val MAX_NEGATIVE_PROTOTYPES = 18
        private const val ANTI_SPAM_CONSECUTIVE_LIMIT = 12
    }
}
