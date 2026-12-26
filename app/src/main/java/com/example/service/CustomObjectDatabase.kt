package com.example.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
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
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Persistent on-device prototype database for user-trained custom objects.
 * Uses MobileNetV3-Small semantic embeddings (1024-dim) with YOLOv8n bounding-box crops
 * whenever the on-device ONNX runtime is available, and falls back gracefully to
 * [CustomObjectFeatureExtractor] (180-dim pixel descriptors) in JVM/Robolectric tests.
 *
 * Automatically migrates legacy `pixel_180` objects to `mnv3_1024` from their saved
 * JPEG thumbnails on disk the first time the neural engine loads.
 */
class CustomObjectDatabase(context: Context) {

    private val storageDir = File(context.applicationContext.filesDir, DIR_NAME)
    private val registryFile = File(storageDir, REGISTRY_FILE_NAME)
    private val neuralEmbedder: MobileNetV3Embedder? = MobileNetV3Embedder.tryLoad(context.applicationContext)

    val isNeuralEngineActive: Boolean
        get() = neuralEmbedder != null

    fun activeEngineId(): String = if (neuralEmbedder != null) {
        MobileNetV3Embedder.ENGINE_ID
    } else {
        ENGINE_PIXEL_180
    }

    private data class PhotoEntry(
        val id: String,
        val path: String,
        val prototypes: List<FloatArray>
    )

    private data class StoredRecord(
        val id: String,
        val labelFa: String,
        val enabled: Boolean,
        val engineType: String,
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
        var migratedAny = false

        if (registryFile.exists()) {
            try {
                val arr = JSONArray(registryFile.readText(Charsets.UTF_8))
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val labelFa = obj.optString("labelFa").takeIf { it.isNotBlank() } ?: continue
                    val enabled = obj.optBoolean("enabled", true)
                    val createdAt = obj.optLong("createdAtMs", System.currentTimeMillis())
                    val storedEngineRaw = obj.optString("engineType", ENGINE_PIXEL_180)
                    val positiveHits = obj.optInt("positiveHits", 0).coerceAtLeast(0)
                    val falsePositives = obj.optInt("falsePositives", 0).coerceAtLeast(0)
                    val missedCount = obj.optInt("missedCount", 0).coerceAtLeast(0)

                    val expectedDim = if (storedEngineRaw == MobileNetV3Embedder.ENGINE_ID) {
                        MobileNetV3Embedder.EMBEDDING_DIM
                    } else {
                        CustomObjectFeatureExtractor.FEATURE_DIM
                    }

                    val photoEntries = mutableListOf<PhotoEntry>()
                    val photosArr = obj.optJSONArray("photoEntries")
                    if (photosArr != null) {
                        for (p in 0 until photosArr.length()) {
                            val pObj = photosArr.optJSONObject(p) ?: continue
                            val pId = pObj.optString("id").takeIf { it.isNotBlank() } ?: continue
                            val pPath = pObj.optString("path").orEmpty()
                            val protos = parseVectorArray(pObj.optJSONArray("prototypes"), expectedDim)
                            if (protos.isNotEmpty() || (pPath.isNotBlank() && File(pPath).exists())) {
                                photoEntries.add(PhotoEntry(id = pId, path = pPath, prototypes = protos))
                            }
                        }
                    } else {
                        val legacyThumb = obj.optString("thumbnailPath").takeIf {
                            it.isNotBlank() && File(it).exists()
                        }.orEmpty()
                        val legacyProtos = parseVectorArray(obj.optJSONArray("prototypes"), CustomObjectFeatureExtractor.FEATURE_DIM)
                        if (legacyProtos.isNotEmpty()) {
                            photoEntries.add(
                                PhotoEntry(
                                    id = "legacy_$id",
                                    path = legacyThumb,
                                    prototypes = legacyProtos
                                )
                            )
                        }
                    }

                    val negativeProtos = parseVectorArray(obj.optJSONArray("negativePrototypes"), expectedDim)
                        .takeLast(MAX_NEGATIVE_PROTOTYPES)

                    val bounds = thresholdBoundsFor(storedEngineRaw)
                    val threshold = obj.optDouble(
                        "matchThreshold",
                        defaultThresholdFor(storedEngineRaw).toDouble()
                    ).toFloat().coerceIn(bounds.start, bounds.endInclusive)

                    val finalRecord = if (
                        neuralEmbedder != null &&
                        storedEngineRaw != MobileNetV3Embedder.ENGINE_ID &&
                        photoEntries.isNotEmpty()
                    ) {
                        val reembedded = reembedPhotosWithNeural(photoEntries)
                        if (reembedded.isNotEmpty()) {
                            migratedAny = true
                            val neuralProtos = reembedded.flatMap { it.prototypes }
                            StoredRecord(
                                id = id,
                                labelFa = labelFa,
                                enabled = enabled,
                                engineType = MobileNetV3Embedder.ENGINE_ID,
                                photoEntries = reembedded.takeLast(MAX_PHOTOS_PER_OBJECT),
                                negativePrototypes = emptyList(),
                                matchThreshold = MobileNetV3Embedder.DEFAULT_NEURAL_THRESHOLD,
                                positiveHits = 0,
                                falsePositives = 0,
                                missedCount = 0,
                                createdAtMs = createdAt,
                                allPositivePrototypes = neuralProtos,
                                positiveCentroid = CustomObjectFeatureExtractor.computeCentroid(neuralProtos)
                            )
                        } else {
                            val usablePhotos = photoEntries.filter { it.prototypes.isNotEmpty() }
                            if (usablePhotos.isEmpty()) null else StoredRecord(
                                id = id,
                                labelFa = labelFa,
                                enabled = enabled,
                                engineType = storedEngineRaw,
                                photoEntries = usablePhotos.takeLast(MAX_PHOTOS_PER_OBJECT),
                                negativePrototypes = negativeProtos,
                                matchThreshold = threshold,
                                positiveHits = positiveHits,
                                falsePositives = falsePositives,
                                missedCount = missedCount,
                                createdAtMs = createdAt
                            )
                        }
                    } else {
                        val usablePhotos = photoEntries.filter { it.prototypes.isNotEmpty() }
                        if (usablePhotos.isEmpty()) null else StoredRecord(
                            id = id,
                            labelFa = labelFa,
                            enabled = enabled,
                            engineType = storedEngineRaw,
                            photoEntries = usablePhotos.takeLast(MAX_PHOTOS_PER_OBJECT),
                            negativePrototypes = negativeProtos,
                            matchThreshold = threshold,
                            positiveHits = positiveHits,
                            falsePositives = falsePositives,
                            missedCount = missedCount,
                            createdAtMs = createdAt
                        )
                    }

                    if (finalRecord != null) {
                        loaded.add(finalRecord)
                    }
                }
            } catch (_: Exception) {
            }
        }
        records = loaded
        if (migratedAny) {
            persistToDisk()
        }
        publishSummaries()
    }

    private fun reembedPhotosWithNeural(photoEntries: List<PhotoEntry>): List<PhotoEntry> {
        val embedder = neuralEmbedder ?: return emptyList()
        val migrated = mutableListOf<PhotoEntry>()
        for (entry in photoEntries.takeLast(MAX_PHOTOS_PER_OBJECT)) {
            if (entry.path.isBlank() || !File(entry.path).exists()) continue
            val bmp = try {
                BitmapFactory.decodeFile(entry.path)
            } catch (_: Exception) {
                null
            } ?: continue
            try {
                val (_, protos) = embedder.extractTrainingEmbeddings(bmp)
                if (protos.isNotEmpty()) {
                    migrated.add(PhotoEntry(id = entry.id, path = entry.path, prototypes = protos))
                }
            } finally {
                try {
                    bmp.recycle()
                } catch (_: Exception) {
                }
            }
        }
        return migrated
    }

    /**
     * Extracts semantic embeddings (MobileNetV3-Small on device) or 18 pixel augmentations
     * (JVM fallback) from [photo] and creates a new custom object or appends a photo to an existing one.
     */
    @Synchronized
    fun trainFromPhoto(
        labelFa: String,
        photo: Bitmap,
        targetId: String? = null
    ): Pair<CustomObjectSummary, List<String>>? {
        val cleanName = labelFa.trim().take(36)
        if (cleanName.isBlank()) return null

        val embedder = neuralEmbedder
        val augNames: List<String>
        val newProtos: List<FloatArray>
        val thumbnailBitmap: Bitmap
        val usedEngine: String

        if (embedder != null) {
            val (names, vecs) = embedder.extractTrainingEmbeddings(photo)
            if (vecs.isEmpty()) return null
            augNames = names
            newProtos = vecs
            thumbnailBitmap = createSquareThumbnail(photo, THUMB_SIZE)
            usedEngine = MobileNetV3Embedder.ENGINE_ID
        } else {
            val augResult = CustomObjectFeatureExtractor.extractTrainingAugmentations(photo)
            augNames = augResult.augmentationNames
            newProtos = augResult.prototypes
            thumbnailBitmap = augResult.thumbnailBitmap
            usedEngine = ENGINE_PIXEL_180
        }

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
            val photoPath = saveThumbnail("${prev.id}_$photoId", thumbnailBitmap).orEmpty()
            val newEntry = PhotoEntry(id = photoId, path = photoPath, prototypes = newProtos)

            val compatiblePrevPhotos = when {
                prev.engineType == usedEngine -> prev.photoEntries
                usedEngine == MobileNetV3Embedder.ENGINE_ID -> reembedPhotosWithNeural(prev.photoEntries)
                else -> emptyList()
            }
            val merged = compatiblePrevPhotos + newEntry
            val trimmed = if (merged.size > MAX_PHOTOS_PER_OBJECT) {
                val dropped = merged.dropLast(MAX_PHOTOS_PER_OBJECT)
                dropped.forEach { deleteFileQuietly(it.path) }
                merged.takeLast(MAX_PHOTOS_PER_OBJECT)
            } else {
                merged
            }

            val allProtos = trimmed.flatMap { it.prototypes }
            val keepCalibration = prev.engineType == usedEngine
            val bounds = thresholdBoundsFor(usedEngine)
            savedRecord = prev.copy(
                labelFa = cleanName,
                enabled = true,
                engineType = usedEngine,
                photoEntries = trimmed,
                negativePrototypes = if (keepCalibration) prev.negativePrototypes else emptyList(),
                matchThreshold = if (keepCalibration) {
                    prev.matchThreshold.coerceIn(bounds.start, bounds.endInclusive)
                } else {
                    defaultThresholdFor(usedEngine)
                },
                allPositivePrototypes = allProtos,
                positiveCentroid = CustomObjectFeatureExtractor.computeCentroid(allProtos),
                consecutiveMatchCount = 0
            )
            updatedList[existingIdx] = savedRecord
        } else {
            val newId = "obj_${UUID.randomUUID().toString().take(8)}"
            val photoId = "ph_${UUID.randomUUID().toString().take(8)}"
            val photoPath = saveThumbnail("${newId}_$photoId", thumbnailBitmap).orEmpty()
            val entry = PhotoEntry(id = photoId, path = photoPath, prototypes = newProtos)
            savedRecord = StoredRecord(
                id = newId,
                labelFa = cleanName,
                enabled = true,
                engineType = usedEngine,
                photoEntries = listOf(entry),
                negativePrototypes = emptyList(),
                matchThreshold = defaultThresholdFor(usedEngine),
                positiveHits = 0,
                falsePositives = 0,
                missedCount = 0,
                createdAtMs = now,
                allPositivePrototypes = newProtos,
                positiveCentroid = CustomObjectFeatureExtractor.computeCentroid(newProtos)
            )
            updatedList.add(0, savedRecord)
        }

        try {
            thumbnailBitmap.recycle()
        } catch (_: Exception) {
        }

        records = updatedList
        persistToDisk()
        publishSummaries()

        return savedRecord.toSummary() to augNames
    }

    /**
     * Batch-trains a custom object from multiple real burst/angle [photos] in one pass,
     * persisting to disk only once for noticeably faster responsiveness.
     */
    @Synchronized
    fun trainFromPhotosBatch(
        labelFa: String,
        photos: List<Bitmap>,
        targetId: String? = null
    ): Pair<CustomObjectSummary, Int>? {
        val cleanName = labelFa.trim().take(36)
        val usablePhotos = photos.filter { !it.isRecycled && it.width > 1 && it.height > 1 }
        if (cleanName.isBlank() || usablePhotos.isEmpty()) return null

        val embedder = neuralEmbedder
        val useFastBurst = usablePhotos.size >= 2
        val newEntries = mutableListOf<PhotoEntry>()
        val usedEngine = activeEngineId()

        for (photo in usablePhotos.take(MAX_PHOTOS_PER_OBJECT)) {
            val protos: List<FloatArray>
            val thumbBmp: Bitmap
            if (embedder != null) {
                val (_, vecs) = if (useFastBurst) {
                    embedder.extractFastAngleEmbeddings(photo)
                } else {
                    embedder.extractTrainingEmbeddings(photo)
                }
                if (vecs.isEmpty()) continue
                protos = vecs
                thumbBmp = createSquareThumbnail(photo, THUMB_SIZE)
            } else {
                val aug = CustomObjectFeatureExtractor.extractTrainingAugmentations(photo)
                protos = aug.prototypes
                thumbBmp = aug.thumbnailBitmap
            }

            val photoId = "ph_${UUID.randomUUID().toString().take(8)}"
            val photoPath = saveThumbnail("${cleanName.hashCode().toUInt()}_$photoId", thumbBmp).orEmpty()
            try {
                thumbBmp.recycle()
            } catch (_: Exception) {
            }
            newEntries.add(PhotoEntry(id = photoId, path = photoPath, prototypes = protos))
        }

        if (newEntries.isEmpty()) return null

        val now = System.currentTimeMillis()
        val existingIdx = when {
            targetId != null -> records.indexOfFirst { it.id == targetId }
            else -> records.indexOfFirst { it.labelFa.equals(cleanName, ignoreCase = true) }
        }

        val updatedList = records.toMutableList()
        val savedRecord: StoredRecord

        if (existingIdx >= 0) {
            val prev = updatedList[existingIdx]
            val compatiblePrevPhotos = when {
                prev.engineType == usedEngine -> prev.photoEntries
                usedEngine == MobileNetV3Embedder.ENGINE_ID -> reembedPhotosWithNeural(prev.photoEntries)
                else -> emptyList()
            }
            val merged = compatiblePrevPhotos + newEntries
            val trimmed = if (merged.size > MAX_PHOTOS_PER_OBJECT) {
                val dropped = merged.dropLast(MAX_PHOTOS_PER_OBJECT)
                dropped.forEach { deleteFileQuietly(it.path) }
                merged.takeLast(MAX_PHOTOS_PER_OBJECT)
            } else {
                merged
            }
            val allProtos = trimmed.flatMap { it.prototypes }
            val keepCalibration = prev.engineType == usedEngine
            val bounds = thresholdBoundsFor(usedEngine)
            savedRecord = prev.copy(
                labelFa = cleanName,
                enabled = true,
                engineType = usedEngine,
                photoEntries = trimmed,
                negativePrototypes = if (keepCalibration) prev.negativePrototypes else emptyList(),
                matchThreshold = if (keepCalibration) {
                    prev.matchThreshold.coerceIn(bounds.start, bounds.endInclusive)
                } else {
                    defaultThresholdFor(usedEngine)
                },
                allPositivePrototypes = allProtos,
                positiveCentroid = CustomObjectFeatureExtractor.computeCentroid(allProtos),
                consecutiveMatchCount = 0
            )
            updatedList[existingIdx] = savedRecord
        } else {
            val newId = "obj_${UUID.randomUUID().toString().take(8)}"
            val allProtos = newEntries.flatMap { it.prototypes }
            savedRecord = StoredRecord(
                id = newId,
                labelFa = cleanName,
                enabled = true,
                engineType = usedEngine,
                photoEntries = newEntries,
                negativePrototypes = emptyList(),
                matchThreshold = defaultThresholdFor(usedEngine),
                positiveHits = 0,
                falsePositives = 0,
                missedCount = 0,
                createdAtMs = now,
                allPositivePrototypes = allProtos,
                positiveCentroid = CustomObjectFeatureExtractor.computeCentroid(allProtos)
            )
            updatedList.add(0, savedRecord)
        }

        records = updatedList
        persistToDisk()
        publishSummaries()

        val addedSamples = newEntries.sumOf { it.prototypes.size }
        return savedRecord.toSummary() to addedSamples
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
        records = records.map { rec ->
            if (rec.id == id) {
                val bounds = thresholdBoundsFor(rec.engineType)
                val clamped = threshold.coerceIn(bounds.start, bounds.endInclusive)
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
            matchThreshold = defaultThresholdFor(rec.engineType),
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
    fun evaluateLiveFrame(
        objectId: String,
        frameBitmap: Bitmap,
        candidateBoxes: List<RectF> = emptyList()
    ): CalibrationProbeResult? {
        val rec = records.firstOrNull { it.id == objectId } ?: return null
        val probes = extractProbesForEngine(rec.engineType, frameBitmap, candidateBoxes)
        if (probes.isEmpty()) {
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
            frameDescriptors = probes,
            positivePrototypes = rec.allPositivePrototypes,
            negativePrototypes = rec.negativePrototypes,
            cachedPositiveCentroid = rec.positiveCentroid,
            negTriggerThreshold = negTriggerThresholdFor(rec.engineType)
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
        frameBitmap: Bitmap? = null,
        candidateBoxes: List<RectF> = emptyList()
    ): CalibrationProbeResult? {
        val idx = records.indexOfFirst { it.id == objectId }
        if (idx < 0) return null
        val rec = records[idx]
        val bounds = thresholdBoundsFor(rec.engineType)
        val negTrigger = negTriggerThresholdFor(rec.engineType)
        val step = if (rec.engineType == MobileNetV3Embedder.ENGINE_ID) 0.04f else 0.05f

        val probes = frameBitmap?.let { bmp ->
            extractProbesForEngine(rec.engineType, bmp, candidateBoxes)
        }.orEmpty()

        val scoreObj = if (probes.isNotEmpty()) {
            CustomObjectFeatureExtractor.scorePrototypesWithNegatives(
                frameDescriptors = probes,
                positivePrototypes = rec.allPositivePrototypes,
                negativePrototypes = rec.negativePrototypes,
                cachedPositiveCentroid = rec.positiveCentroid,
                negTriggerThreshold = negTrigger
            )
        } else {
            null
        }

        val suggestion = CustomObjectFeatureExtractor.suggestCalibrationUpdate(
            currentThreshold = rec.matchThreshold,
            measuredSimilarity = scoreObj?.finalScore,
            feedback = feedback,
            minThreshold = bounds.start,
            maxThreshold = bounds.endInclusive,
            step = step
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

        // Re-score the same cached probes against the updated calibration for instant feedback
        val afterScore = if (probes.isNotEmpty()) {
            CustomObjectFeatureExtractor.scorePrototypesWithNegatives(
                frameDescriptors = probes,
                positivePrototypes = updated.allPositivePrototypes,
                negativePrototypes = updated.negativePrototypes,
                cachedPositiveCentroid = updated.positiveCentroid,
                negTriggerThreshold = negTrigger
            )
        } else {
            null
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
     * Caches neural and pixel probes once per frame across all enabled records.
     */
    fun matchFrame(
        frameBitmap: Bitmap,
        minSimilarity: Float? = null,
        candidateBoxes: List<RectF> = emptyList()
    ): List<Pair<String, Float>> {
        val activeRecords = records.filter { it.enabled }
        if (activeRecords.isEmpty()) return emptyList()

        val needNeural = activeRecords.any { it.engineType == MobileNetV3Embedder.ENGINE_ID } && neuralEmbedder != null
        val needPixel = activeRecords.any { it.engineType != MobileNetV3Embedder.ENGINE_ID }

        val neuralProbes = if (needNeural) {
            neuralEmbedder?.extractLiveFrameProbes(frameBitmap, candidateBoxes).orEmpty()
        } else {
            emptyList()
        }
        val pixelProbes = if (needPixel) {
            val res = CustomObjectFeatureExtractor.extractLiveFrameProbes(frameBitmap)
            if (res.hasEnoughDetail) res.descriptors else emptyList()
        } else {
            emptyList()
        }

        if (neuralProbes.isEmpty() && pixelProbes.isEmpty()) return emptyList()

        val matches = mutableListOf<Pair<String, Float>>()
        var hintChanged = false
        val updatedRecords = records.toMutableList()

        for (i in updatedRecords.indices) {
            val rec = updatedRecords[i]
            if (!rec.enabled) continue

            val isNeural = rec.engineType == MobileNetV3Embedder.ENGINE_ID
            val probes = if (isNeural) neuralProbes else pixelProbes
            if (probes.isEmpty()) continue

            val score = CustomObjectFeatureExtractor.scorePrototypesWithNegatives(
                frameDescriptors = probes,
                positivePrototypes = rec.allPositivePrototypes,
                negativePrototypes = rec.negativePrototypes,
                cachedPositiveCentroid = rec.positiveCentroid,
                negTriggerThreshold = negTriggerThresholdFor(rec.engineType)
            )
            val effectiveThreshold = minSimilarity ?: rec.matchThreshold
            if (score.finalScore >= effectiveThreshold) {
                val mapped = if (isNeural) {
                    val span = 0.30f
                    (0.62f + ((score.finalScore - effectiveThreshold) / span) * 0.36f)
                        .coerceIn(0.62f, 0.98f)
                } else {
                    (0.58f + ((score.finalScore - effectiveThreshold) /
                        (1f - effectiveThreshold).coerceAtLeast(0.05f)) * 0.40f)
                        .coerceIn(0.55f, 0.99f)
                }
                matches.add("${CUSTOM_PREFIX}${rec.labelFa}" to mapped)
                val nextConsec = rec.consecutiveMatchCount + 1
                if (nextConsec == ANTI_SPAM_CONSECUTIVE_LIMIT) {
                    hintChanged = true
                }
                updatedRecords[i] = rec.copy(
                    consecutiveMatchCount = nextConsec.coerceAtMost(ANTI_SPAM_CONSECUTIVE_LIMIT + 5)
                )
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

    fun close() {
        try {
            neuralEmbedder?.close()
        } catch (_: Exception) {
        }
    }

    private fun extractProbesForEngine(
        engineType: String,
        frameBitmap: Bitmap,
        candidateBoxes: List<RectF>
    ): List<FloatArray> {
        return if (engineType == MobileNetV3Embedder.ENGINE_ID) {
            neuralEmbedder?.extractLiveFrameProbes(frameBitmap, candidateBoxes).orEmpty()
        } else {
            val probe = CustomObjectFeatureExtractor.extractLiveFrameProbes(frameBitmap)
            if (probe.hasEnoughDetail) probe.descriptors else emptyList()
        }
    }

    private fun createSquareThumbnail(source: Bitmap, targetSize: Int): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val side = min(w, h)
        val left = (w - side) / 2
        val top = (h - side) / 2
        val out = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(
            source,
            Rect(left, top, left + side, top + side),
            Rect(0, 0, targetSize, targetSize),
            paint
        )
        return out
    }

    private fun parseVectorArray(arr: JSONArray?, expectedDim: Int): List<FloatArray> {
        if (arr == null) return emptyList()
        val list = mutableListOf<FloatArray>()
        for (p in 0 until arr.length()) {
            val vecArr = arr.optJSONArray(p) ?: continue
            if (vecArr.length() != expectedDim) continue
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
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, stream)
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
                obj.put("engineType", rec.engineType)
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
            autoHintFa = hint,
            engineType = engineType
        )
    }

    companion object {
        const val CUSTOM_PREFIX = "custom:"
        const val ENGINE_PIXEL_180 = "pixel_180"
        const val DEFAULT_MATCH_THRESHOLD = CustomObjectFeatureExtractor.DEFAULT_MATCH_THRESHOLD
        private const val DIR_NAME = "custom_objects"
        private const val REGISTRY_FILE_NAME = "registry.json"
        private const val MAX_PHOTOS_PER_OBJECT = 5
        private const val MAX_NEGATIVE_PROTOTYPES = 18
        private const val ANTI_SPAM_CONSECUTIVE_LIMIT = 12
        private const val THUMB_SIZE = 320

        fun thresholdBoundsFor(engineType: String): ClosedFloatingPointRange<Float> =
            if (engineType == MobileNetV3Embedder.ENGINE_ID) {
                MobileNetV3Embedder.MIN_NEURAL_THRESHOLD..MobileNetV3Embedder.MAX_NEURAL_THRESHOLD
            } else {
                CustomObjectFeatureExtractor.MIN_MATCH_THRESHOLD..CustomObjectFeatureExtractor.MAX_MATCH_THRESHOLD
            }

        fun defaultThresholdFor(engineType: String): Float =
            if (engineType == MobileNetV3Embedder.ENGINE_ID) {
                MobileNetV3Embedder.DEFAULT_NEURAL_THRESHOLD
            } else {
                CustomObjectFeatureExtractor.DEFAULT_MATCH_THRESHOLD
            }

        fun negTriggerThresholdFor(engineType: String): Float =
            if (engineType == MobileNetV3Embedder.ENGINE_ID) 0.42f else 0.56f

        /** Returns (easy, balanced, strict) preset thresholds for the given engine. */
        fun presetsFor(engineType: String): Triple<Float, Float, Float> =
            if (engineType == MobileNetV3Embedder.ENGINE_ID) {
                Triple(0.48f, 0.56f, 0.66f)
            } else {
                Triple(0.68f, 0.78f, 0.87f)
            }
    }
}
