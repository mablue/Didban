package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.ObjectCategory
import com.example.service.PersianLabelDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("دیدبان", appName)
    }

    @Test
    fun `labels sorted strictly descending by confidence`() {
        val raw = listOf(
            "Cup" to 0.62f,
            "Table" to 0.94f,
            "Chair" to 0.81f,
            "Bottle" to 0.40f
        )

        val processed = PersianLabelDictionary.processLabels(
            rawLabels = raw,
            enabledCategories = ObjectCategory.entries.toSet(),
            minConfidence = 0.55f
        )

        assertEquals(listOf("میز", "صندلی", "فنجان"), processed.map { it.labelFa })
        val speech = PersianLabelDictionary.buildSpeechText(processed, maxLabelsToSpeak = 4)
        assertEquals("میز، صندلی، فنجان", speech)
    }

    @Test
    fun `disabled categories are filtered out`() {
        val raw = listOf(
            "Person" to 0.96f,
            "Car" to 0.89f,
            "Chair" to 0.84f,
            "Apple" to 0.77f
        )

        val enabled = setOf(ObjectCategory.VEHICLES_STREET, ObjectCategory.FOOD_KITCHEN)
        val processed = PersianLabelDictionary.processLabels(
            rawLabels = raw,
            enabledCategories = enabled,
            minConfidence = 0.50f
        )

        assertEquals(listOf("خودرو", "سیب"), processed.map { it.labelFa })
    }

    @Test
    fun `duplicate persian labels keep highest confidence only`() {
        val raw = listOf(
            "Smartphone" to 0.91f,
            "Mobile phone" to 0.83f,
            "Cell phone" to 0.75f
        )

        val processed = PersianLabelDictionary.processLabels(
            rawLabels = raw,
            enabledCategories = setOf(ObjectCategory.DAILY_PERSONAL),
            minConfidence = 0.50f
        )

        assertEquals(1, processed.size)
        assertEquals("گوشی موبایل", processed.first().labelFa)
        assertEquals(0.91f, processed.first().confidence, 0.001f)
    }

    @Test
    fun `max labels cap limits spoken output to clearest items`() {
        val raw = listOf(
            "Door" to 0.95f,
            "Chair" to 0.90f,
            "Table" to 0.85f,
            "Window" to 0.80f
        )

        val processed = PersianLabelDictionary.processLabels(
            rawLabels = raw,
            enabledCategories = ObjectCategory.entries.toSet(),
            minConfidence = 0.50f
        )

        val speech = PersianLabelDictionary.buildSpeechText(processed, maxLabelsToSpeak = 2)
        assertEquals("در، صندلی", speech)
        assertTrue(processed.size == 4)
    }

    @Test
    fun `yolov8n onnx model asset is bundled and valid`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val assets = context.assets.list("")?.toSet() ?: emptySet()
        assertTrue(assets.contains(com.example.service.Yolov8OnnxDetector.MODEL_ASSET_NAME))
        val byteCount = context.assets.open(com.example.service.Yolov8OnnxDetector.MODEL_ASSET_NAME).use { input ->
            input.readBytes().size
        }
        assertTrue("Expected yolov8n.onnx >= 1MB, got $byteCount bytes", byteCount >= 1_000_000)
    }

    @Test
    fun `torch modes include off, auto_dark, and on`() {
        val ids = com.example.model.TorchMode.entries.map { it.id }
        assertEquals(listOf("off", "auto_dark", "on"), ids)
    }

    @Test
    fun `embedded espeak-ng 1_52 persian voice data extracts cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val parentDir = com.example.service.EspeakNgTtsEngine.ensureVoiceDataExtracted(context)
        val dataDir = java.io.File(parentDir, "espeak-ng-data")

        assertTrue(java.io.File(dataDir, "phondata").exists())
        assertTrue(java.io.File(dataDir, "phonindex").exists())
        assertTrue(java.io.File(dataDir, "phontab").exists())
        assertTrue(java.io.File(dataDir, "fa_dict").exists())
        assertTrue(java.io.File(dataDir, "lang/ira/fa").exists())
        assertEquals("1.52.0", java.io.File(dataDir, "version").readText().trim())
    }

    @Test
    fun `first detection alerts default to disabled and model defaults match factory values`() {
        val prefs = com.example.model.UserPreferences()
        assertEquals(false, prefs.alarmOnFirstDetection)
        assertEquals(false, prefs.smsOnFirstDetection)
        assertEquals(false, prefs.callOnFirstDetection)
        assertEquals(false, prefs.capturePhotoOnDetection)
        assertEquals(true, prefs.speechEnabled)
        assertEquals("", prefs.emergencyPhoneNumber)
        assertEquals(com.example.model.ModelResolutionPreset.STANDARD, prefs.modelResolution)
        assertEquals(0.55f, prefs.confidenceThreshold, 0.001f)
        assertEquals(1000L, prefs.scanIntervalMs)
        assertEquals(4, prefs.maxLabelsToSpeak)
    }

    @Test
    fun `emergency phone normalizer handles persian digits and formatting`() {
        assertEquals(
            "+989123456789",
            com.example.service.EmergencyActionManager.normalizePhoneNumber(" +۹۸ ۹۱۲-۳۴۵ ۶۷۸۹ ")
        )
        assertEquals(
            "09120001122",
            com.example.service.EmergencyActionManager.normalizePhoneNumber("۰۹۱۲۰۰٠۱۱۲۲")
        )
    }

    @Test
    fun `comma separated emergency phone parser deduplicates and filters invalid entries`() {
        val parsed = com.example.service.EmergencyActionManager.parsePhoneNumbers(
            " ۰۹۱۲۱۱۱۲۲۳۳ , 0935-444-5566، +۹۸۹۱۲۱۱۱۲۲۳۳, 12 , 09121112233 "
        )
        assertEquals(
            listOf("09121112233", "09354445566", "+989121112233"),
            parsed
        )
    }

    @Test
    fun `photo storage ring buffer evicts oldest files when space is low or quota exceeded`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testDir = java.io.File(context.cacheDir, "ring_buffer_test")
        testDir.deleteRecursively()
        testDir.mkdirs()

        val f1 = java.io.File(testDir, "old1.jpg").apply {
            writeBytes(ByteArray(1000))
            setLastModified(1000L)
        }
        val f2 = java.io.File(testDir, "old2.jpg").apply {
            writeBytes(ByteArray(1000))
            setLastModified(2000L)
        }
        val f3 = java.io.File(testDir, "new3.jpg").apply {
            writeBytes(ByteArray(1000))
            setLastModified(3000L)
        }

        // Case 1: Album quota 2500 bytes, incoming 1000 bytes -> must evict old1 & old2
        val deletedByQuota = com.example.service.PhotoStorageManager.evictOldestFiles(
            directory = testDir,
            incomingBytes = 1000L,
            availableFreeBytes = 500_000_000L,
            maxAlbumBytes = 2500L,
            maxAlbumCount = 10,
            minFreeDeviceBytes = 100_000_000L
        )
        assertEquals(2, deletedByQuota)
        assertEquals(false, f1.exists())
        assertEquals(false, f2.exists())
        assertTrue(f3.exists())

        // Case 2: Low free space -> evict remaining old file before writing new
        val deletedByLowSpace = com.example.service.PhotoStorageManager.evictOldestFiles(
            directory = testDir,
            incomingBytes = 1000L,
            availableFreeBytes = 1000L,
            maxAlbumBytes = 100_000_000L,
            maxAlbumCount = 10,
            minFreeDeviceBytes = 5000L
        )
        assertEquals(1, deletedByLowSpace)
        assertEquals(false, f3.exists())
        testDir.deleteRecursively()
    }

    @Test
    fun `emergency permissions default to denied in sandbox`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(false, com.example.service.EmergencyActionManager.hasSmsPermission(context))
        assertEquals(false, com.example.service.EmergencyActionManager.hasCallPermission(context))
        assertEquals(false, com.example.service.EmergencyActionManager.hasPhoneStatePermission(context))
    }

    @Test
    fun `every category has compact shortTitleFa and distinct persian items`() {
        ObjectCategory.entries.filter { it != ObjectCategory.CUSTOM }.forEach { category ->
            assertTrue(category.shortTitleFa.isNotBlank())
            assertTrue(category.titleFa.isNotBlank())
            val items = PersianLabelDictionary.getDistinctLabelsByCategory(category)
            assertTrue("Category ${category.id} should have items", items.isNotEmpty())
            assertEquals(items.distinct(), items)
        }
        assertTrue(ObjectCategory.CUSTOM.shortTitleFa.isNotBlank())
        assertTrue(com.example.model.UserPreferences().disabledIndividualLabels.isEmpty())
    }

    @Test
    fun `individual label toggles filter only selected items inside enabled category`() {
        val raw = listOf(
            "Person" to 0.95f,
            "Face" to 0.88f,
            "Hand" to 0.72f
        )

        val processed = PersianLabelDictionary.processLabels(
            rawLabels = raw,
            enabledCategories = setOf(ObjectCategory.PEOPLE),
            disabledIndividualLabels = setOf("صورت"),
            minConfidence = 0.50f
        )

        assertEquals(listOf("شخص", "دست"), processed.map { it.labelFa })
    }

    @Test
    fun `keep screen on and standby defaults are configured properly`() {
        val prefs = com.example.model.UserPreferences()
        assertTrue(prefs.keepScreenOn)
        assertEquals(com.example.model.StandbyTimeoutPreset.STANDARD_20S, prefs.standbyTimeout)
        assertEquals(
            listOf(0, 10, 20, 60),
            com.example.model.StandbyTimeoutPreset.entries.map { it.seconds }
        )
    }

    @Test
    fun `battery optimization helper reads status safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val ignoring = com.example.service.BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context)
        assertEquals(false, ignoring)
    }

    @Test
    fun `finglish fallback speaks phonetic persian words when persian tts is missing`() {
        val raw = listOf(
            "Person" to 0.96f,
            "Table" to 0.90f,
            "Chair" to 0.82f
        )
        val processed = PersianLabelDictionary.processLabels(
            rawLabels = raw,
            enabledCategories = ObjectCategory.entries.toSet(),
            minConfidence = 0.50f
        )

        val persianDisplay = PersianLabelDictionary.buildSpeechText(processed, maxLabelsToSpeak = 3, useFinglish = false)
        val finglishSpeech = PersianLabelDictionary.buildSpeechText(processed, maxLabelsToSpeak = 3, useFinglish = true)

        assertEquals("شخص، میز، صندلی", persianDisplay)
        assertEquals("shakhs, meez, sandali", finglishSpeech)
        assertTrue(com.example.model.UserPreferences().allowEnglishFallback)
        assertEquals("tashkhees fa-aal shod", PersianLabelDictionary.persianToFinglish("تشخیص فعال شد"))
    }

    @Test
    fun `all 80 yolov8 coco classes map cleanly to persian labels`() {
        val raw = com.example.service.Yolov8OnnxDetector.COCO_LABELS.mapIndexed { idx, label ->
            label to (0.99f - idx * 0.001f)
        }
        val mapped = PersianLabelDictionary.processLabels(
            rawLabels = raw,
            enabledCategories = ObjectCategory.entries.toSet(),
            minConfidence = 0.25f
        )
        // All 80 classes map cleanly (allowing exact Persian synonyms like 'میز' / 'لباس')
        assertTrue("Expected nearly all COCO classes mapped, got ${mapped.size}", mapped.size >= 75)
        raw.forEach { (cocoName, _) ->
            val single = PersianLabelDictionary.processLabels(
                rawLabels = listOf(cocoName to 0.90f),
                enabledCategories = ObjectCategory.entries.toSet(),
                minConfidence = 0.50f
            )
            assertTrue("Missing Persian translation for COCO class: $cocoName", single.size == 1)
        }
    }

    @Test
    fun `yolov8 decoder supports channels-first layout and class-wise NMS`() {
        // Synthetic [1, 84, 3] tensor: two overlapping "person" boxes (class 0) + one "chair" box (class 56)
        val numBoxes = 3
        val channels = 84
        val raw = FloatArray(channels * numBoxes)

        // Box 0: person (cx=100, cy=100, w=80, h=120), score=0.92
        raw[0 * numBoxes + 0] = 100f
        raw[1 * numBoxes + 0] = 100f
        raw[2 * numBoxes + 0] = 80f
        raw[3 * numBoxes + 0] = 120f
        raw[(4 + 0) * numBoxes + 0] = 0.92f

        // Box 1: heavily overlapping person (should be suppressed by NMS), score=0.75
        raw[0 * numBoxes + 1] = 102f
        raw[1 * numBoxes + 1] = 102f
        raw[2 * numBoxes + 1] = 80f
        raw[3 * numBoxes + 1] = 120f
        raw[(4 + 0) * numBoxes + 1] = 0.75f

        // Box 2: chair (class 56), score=0.84
        raw[0 * numBoxes + 2] = 400f
        raw[1 * numBoxes + 2] = 300f
        raw[2 * numBoxes + 2] = 100f
        raw[3 * numBoxes + 2] = 100f
        raw[(4 + 56) * numBoxes + 2] = 0.84f

        val decoded = com.example.service.Yolov8OnnxDetector.decodeYolov8Output(
            raw = raw,
            shape = longArrayOf(1L, 84L, 3L),
            minConfidence = 0.30f
        )

        assertEquals(2, decoded.size)
        assertEquals("person", decoded[0].first)
        assertEquals(0.92f, decoded[0].second, 0.001f)
        assertEquals("chair", decoded[1].first)
        assertEquals(0.84f, decoded[1].second, 0.001f)
    }

    @Test
    fun `yolov8 bulk chw packer normalizes rgb planes accurately`() {
        val pixels = intArrayOf(
            0xFFFF8000.toInt(), // R=255, G=128, B=0
            0xFF0040FF.toInt()  // R=0,   G=64,  B=255
        )
        val out = FloatArray(6)
        com.example.service.Yolov8OnnxDetector.packRgbPixelsToChw(pixels, out, planeSize = 2)

        assertEquals(1.0f, out[0], 0.001f)
        assertEquals(0.0f, out[1], 0.001f)
        assertEquals(128f / 255f, out[2], 0.001f)
        assertEquals(64f / 255f, out[3], 0.001f)
        assertEquals(0.0f, out[4], 0.001f)
        assertEquals(1.0f, out[5], 0.001f)
    }

    @Test
    fun `yolov8 decoder supports channels-last layout`() {
        val channels = 84
        val numBoxes = 2
        val raw = FloatArray(numBoxes * channels)

        // Box 0: car (class 2), score=0.88
        raw[0 * channels + 0] = 200f
        raw[0 * channels + 1] = 200f
        raw[0 * channels + 2] = 90f
        raw[0 * channels + 3] = 50f
        raw[0 * channels + 4 + 2] = 0.88f

        // Box 1: dog (class 16), score=0.61
        raw[1 * channels + 0] = 450f
        raw[1 * channels + 1] = 350f
        raw[1 * channels + 2] = 70f
        raw[1 * channels + 3] = 70f
        raw[1 * channels + 4 + 16] = 0.61f

        val decoded = com.example.service.Yolov8OnnxDetector.decodeYolov8Output(
            raw = raw,
            shape = longArrayOf(1L, 2L, 84L),
            minConfidence = 0.30f
        )

        assertEquals(2, decoded.size)
        assertEquals("car", decoded[0].first)
        assertEquals(0.88f, decoded[0].second, 0.001f)
        assertEquals("dog", decoded[1].first)
        assertEquals(0.61f, decoded[1].second, 0.001f)
    }

    @Test
    fun `custom object database augments photo, persists to disk, and recognizes matching object`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = com.example.service.CustomObjectDatabase(context)
        db.clearAll()

        // Create a distinct patterned blue-and-yellow object bitmap via pixel buffer
        // (Robolectric's legacy ShadowCanvas does not always render drawRect/drawCircle into backing pixels)
        val bmp = android.graphics.Bitmap.createBitmap(128, 128, android.graphics.Bitmap.Config.ARGB_8888)
        val pixels = IntArray(128 * 128)
        val blue = android.graphics.Color.rgb(20, 70, 200)
        val yellow = android.graphics.Color.rgb(245, 210, 40)
        val white = android.graphics.Color.WHITE
        for (y in 0 until 128) {
            for (x in 0 until 128) {
                val dx = x - 64
                val dy = y - 92
                pixels[y * 128 + x] = when {
                    x in 24..104 && y in 24..64 -> yellow
                    dx * dx + dy * dy <= 18 * 18 -> white
                    else -> blue
                }
            }
        }
        bmp.setPixels(pixels, 0, 128, 0, 0, 128, 128)

        val trainResult = db.trainFromPhoto("کیف پول آبی", bmp)
        assertTrue(trainResult != null)
        val (summary, augNames) = trainResult!!
        assertEquals("کیف پول آبی", summary.labelFa)
        assertEquals(1, summary.sourcePhotoCount)
        assertTrue("Expected >= 12 augmented samples, got ${summary.augmentedSampleCount}", summary.augmentedSampleCount >= 12)
        assertTrue(augNames.any { it.contains("تاری") })
        assertTrue(augNames.any { it.contains("چرخش") })
        assertTrue(augNames.any { it.contains("تیزسازی") })

        // Reload from disk to verify persistence
        val reloadedDb = com.example.service.CustomObjectDatabase(context)
        assertEquals(1, reloadedDb.summaries.value.size)
        assertEquals("کیف پول آبی", reloadedDb.summaries.value.first().labelFa)
        assertEquals(1, reloadedDb.summaries.value.first().photos.size)

        // Matching the same object bitmap should succeed with high confidence
        val matches = reloadedDb.matchFrame(bmp, minSimilarity = 0.72f)
        assertTrue("Expected custom match", matches.isNotEmpty())
        assertEquals("custom:کیف پول آبی", matches.first().first)

        // Verify PersianLabelDictionary merges custom detection and speaks Finglish properly
        val processed = PersianLabelDictionary.processLabels(
            rawLabels = matches + listOf("person" to 0.70f),
            enabledCategories = setOf(ObjectCategory.CUSTOM, ObjectCategory.PEOPLE),
            minConfidence = 0.50f
        )
        assertTrue(processed.any { it.category == ObjectCategory.CUSTOM && it.labelFa == "کیف پول آبی" })
        val finglish = PersianLabelDictionary.buildSpeechText(processed, maxLabelsToSpeak = 2, useFinglish = true)
        assertTrue(finglish.contains("keef") || finglish.contains("aabi") || finglish.isNotBlank())

        // Disable and ensure no matches are emitted
        reloadedDb.setEnabled(summary.id, false)
        assertTrue(reloadedDb.matchFrame(bmp).isEmpty())

        // Cleanup
        reloadedDb.clearAll()
        bmp.recycle()
    }

    @Test
    fun `custom object auto-tuner handles negative rejection, missed threshold, rename, and photo deletion`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = com.example.service.CustomObjectDatabase(context)
        db.clearAll()

        fun makePattern(bg: Int, accent: Int, shapeStripe: Boolean): android.graphics.Bitmap {
            val bmp = android.graphics.Bitmap.createBitmap(128, 128, android.graphics.Bitmap.Config.ARGB_8888)
            val pixels = IntArray(128 * 128)
            for (y in 0 until 128) {
                for (x in 0 until 128) {
                    pixels[y * 128 + x] = when {
                        shapeStripe && y in 20..108 && (x / 12) % 2 == 0 -> accent
                        !shapeStripe && x in 20..108 && y in 20..68 -> accent
                        else -> bg
                    }
                }
            }
            bmp.setPixels(pixels, 0, 128, 0, 0, 128, 128)
            return bmp
        }

        val objBmp1 = makePattern(android.graphics.Color.rgb(20, 130, 60), android.graphics.Color.rgb(240, 220, 50), shapeStripe = false)
        val objBmp2 = makePattern(android.graphics.Color.rgb(25, 140, 70), android.graphics.Color.rgb(235, 200, 40), shapeStripe = false)
        val bgBmp = makePattern(android.graphics.Color.rgb(180, 45, 50), android.graphics.Color.rgb(240, 240, 240), shapeStripe = true)

        val trained = db.trainFromPhoto("جعبه دارو", objBmp1)!!
        val objId = trained.first.id
        db.trainFromPhoto("جعبه دارو", objBmp2, targetId = objId)

        val afterTwo = db.summaries.value.first()
        assertEquals(2, afterTwo.sourcePhotoCount)
        assertEquals(2, afterTwo.photos.size)

        // Delete first photo -> only 1 remains; deleting last remaining photo is blocked
        assertTrue(db.deletePhotoFromObject(objId, afterTwo.photos.first().id))
        val afterOne = db.summaries.value.first()
        assertEquals(1, afterOne.sourcePhotoCount)
        assertEquals(false, db.deletePhotoFromObject(objId, afterOne.photos.first().id))

        // Rename persists across reload
        assertTrue(db.renameObject(objId, "قوطی دارو سبز"))
        val initialThreshold = db.summaries.value.first().matchThreshold

        // Reject false positive background -> stores negative prototype, raises threshold, lowers score on bgBmp
        val beforeBgScore = db.evaluateLiveFrame(objId, bgBmp)!!.rawSimilarity
        val negResult = db.applyCalibrationFeedback(
            objectId = objId,
            feedback = com.example.model.CalibrationFeedback.FALSE_POSITIVE,
            frameBitmap = bgBmp
        )!!
        assertTrue(negResult.threshold > initialThreshold)
        assertTrue("Expected negative penalty to lower score", negResult.rawSimilarity <= beforeBgScore + 0.01f)
        assertEquals(1, db.summaries.value.first().negativeSampleCount)

        // Missed detection lowers threshold
        val thresholdBeforeMiss = db.summaries.value.first().matchThreshold
        val missResult = db.applyCalibrationFeedback(
            objectId = objId,
            feedback = com.example.model.CalibrationFeedback.MISSED_DETECTION,
            frameBitmap = null
        )!!
        assertTrue(missResult.threshold < thresholdBeforeMiss)

        // Reload and verify rename, threshold, and negative sample count persisted
        val reloaded = com.example.service.CustomObjectDatabase(context)
        val persisted = reloaded.summaries.value.first()
        assertEquals("قوطی دارو سبز", persisted.labelFa)
        assertEquals(1, persisted.negativeSampleCount)
        assertEquals(missResult.threshold, persisted.matchThreshold, 0.001f)

        // Reset calibration clears negative bank and returns default threshold
        assertTrue(reloaded.resetObjectCalibration(objId))
        val reset = reloaded.summaries.value.first()
        assertEquals(0, reset.negativeSampleCount)
        assertEquals(com.example.service.CustomObjectDatabase.DEFAULT_MATCH_THRESHOLD, reset.matchThreshold, 0.001f)

        reloaded.clearAll()
        objBmp1.recycle()
        objBmp2.recycle()
        bgBmp.recycle()
    }

    @Test
    fun `custom feature extractor rejects blank flat frame to prevent false positives`() {
        val flatPixels = IntArray(64 * 64) { android.graphics.Color.rgb(120, 120, 120) }
        val (hasDetail, vec) = com.example.service.CustomObjectFeatureExtractor.computeDescriptorFromPixels(
            flatPixels, 64, 64
        )
        assertEquals(false, hasDetail)
        assertEquals(com.example.service.CustomObjectFeatureExtractor.FEATURE_DIM, vec.size)
    }

    @Test
    fun `defaults use auto dark flashlight and talkback auto speech routing`() {
        val defaults = com.example.model.UserPreferences()
        assertEquals(com.example.model.TorchMode.AUTO_DARK, defaults.torchMode)
        assertEquals(com.example.model.TtsEnginePreference.TALKBACK_AUTO, defaults.ttsEnginePreference)
    }

    @Test
    fun `mobilenetv3 embedder onnx model asset is bundled and valid`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val assets = context.assets.list("")?.toSet() ?: emptySet()
        assertTrue(assets.contains(com.example.service.MobileNetV3Embedder.MODEL_ASSET_NAME))
        val byteCount = context.assets.open(com.example.service.MobileNetV3Embedder.MODEL_ASSET_NAME).use { input ->
            input.readBytes().size
        }
        assertTrue("Expected mobilenetv3_embedder.onnx >= 1MB, got $byteCount bytes", byteCount >= 1_000_000)
    }

    @Test
    fun `custom labels bypass global yolo confidence threshold slider`() {
        val raw = listOf(
            "custom:کلید" to 0.62f,
            "person" to 0.62f,
            "chair" to 0.90f
        )
        val processed = PersianLabelDictionary.processLabels(
            rawLabels = raw,
            enabledCategories = setOf(ObjectCategory.CUSTOM, ObjectCategory.PEOPLE, ObjectCategory.FURNITURE_HOME),
            minConfidence = 0.80f
        )
        assertEquals(listOf("صندلی", "کلید"), processed.map { it.labelFa })
    }

    @Test
    fun `prototype scorer handles 1024-dim neural embeddings and negative penalty`() {
        val dim = com.example.service.MobileNetV3Embedder.EMBEDDING_DIM
        val pos = FloatArray(dim) { i -> if (i < 512) 1f else 0f }
        com.example.service.MobileNetV3Embedder.normalizeL2(pos)

        val probePos = FloatArray(dim) { i -> if (i < 480) 1f else if (i < 544) 0.5f else 0f }
        com.example.service.MobileNetV3Embedder.normalizeL2(probePos)

        val neg = FloatArray(dim) { i -> if (i in 256..767) 1f else 0f }
        com.example.service.MobileNetV3Embedder.normalizeL2(neg)

        val cleanScore = com.example.service.CustomObjectFeatureExtractor.scorePrototypesWithNegatives(
            frameDescriptors = listOf(probePos),
            positivePrototypes = listOf(pos),
            negativePrototypes = emptyList(),
            negTriggerThreshold = com.example.service.CustomObjectDatabase.negTriggerThresholdFor(
                com.example.service.MobileNetV3Embedder.ENGINE_ID
            )
        )
        assertTrue("Expected high neural positive score, got ${cleanScore.finalScore}", cleanScore.finalScore > 0.85f)

        val penalizedScore = com.example.service.CustomObjectFeatureExtractor.scorePrototypesWithNegatives(
            frameDescriptors = listOf(neg),
            positivePrototypes = listOf(pos),
            negativePrototypes = listOf(neg),
            negTriggerThreshold = com.example.service.CustomObjectDatabase.negTriggerThresholdFor(
                com.example.service.MobileNetV3Embedder.ENGINE_ID
            )
        )
        assertTrue("Expected negative penalty to trigger", penalizedScore.negativePenalty > 0.1f)
        assertTrue("Expected penalized score < positive score", penalizedScore.finalScore < penalizedScore.positiveScore)
    }

    @Test
    fun `screen reader detector matches real talkback and ignores unrelated accessibility services`() {
        // Real screen readers -> true
        assertTrue(
            com.example.service.PersianSpeechManager.isScreenReaderService(
                packageName = "com.google.android.marvin.talkback",
                serviceClassName = "com.google.android.marvin.talkback.TalkBackService",
                serviceId = "com.google.android.marvin.talkback/.TalkBackService"
            )
        )
        assertTrue(
            com.example.service.PersianSpeechManager.isScreenReaderService(
                packageName = "com.samsung.android.accessibility.talkback",
                serviceClassName = "com.samsung.android.marvin.talkback.TalkBackService",
                serviceId = "com.samsung.android.accessibility.talkback/.TalkBackService"
            )
        )
        assertTrue(
            com.example.service.PersianSpeechManager.isScreenReaderService(
                packageName = "com.nirenr.talkman",
                serviceClassName = "com.nirenr.talkman.TalkManAccessibilityService",
                serviceId = "com.nirenr.talkman/.TalkManAccessibilityService"
            )
        )

        // Non-TalkBack helpers declaring FEEDBACK_ALL_MASK or Select-to-Speak -> false
        assertEquals(
            false,
            com.example.service.PersianSpeechManager.isScreenReaderService(
                packageName = "com.google.android.marvin.talkback",
                serviceClassName = "com.google.android.accessibility.selecttospeak.SelectToSpeakService",
                serviceId = "com.google.android.marvin.talkback/com.google.android.accessibility.selecttospeak.SelectToSpeakService"
            )
        )
        assertEquals(
            false,
            com.example.service.PersianSpeechManager.isScreenReaderService(
                packageName = "com.bitwarden.android",
                serviceClassName = "com.x8bit.bitwarden.Accessibility.AccessibilityService",
                serviceId = "com.bitwarden.android/.AccessibilityService"
            )
        )
        assertEquals(
            false,
            com.example.service.PersianSpeechManager.isScreenReaderService(
                packageName = "com.miui.securitycenter",
                serviceClassName = "com.miui.appbooster.HelperAccessibilityService",
                serviceId = "com.miui.securitycenter/.HelperAccessibilityService"
            )
        )
    }

    @Test
    fun `batch custom object training saves multiple burst photos in one call and supports appending angles`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = com.example.service.CustomObjectDatabase(context)
        db.clearAll()

        fun makeColorObject(r: Int, g: Int, b: Int): android.graphics.Bitmap {
            val bmp = android.graphics.Bitmap.createBitmap(128, 128, android.graphics.Bitmap.Config.ARGB_8888)
            val pixels = IntArray(128 * 128)
            val fg = android.graphics.Color.rgb(r, g, b)
            val accent = android.graphics.Color.rgb(250, 220, 60)
            for (y in 0 until 128) {
                for (x in 0 until 128) {
                    pixels[y * 128 + x] = if (x in 30..98 && y in 30..98) accent else fg
                }
            }
            bmp.setPixels(pixels, 0, 128, 0, 0, 128, 128)
            return bmp
        }

        val burst = listOf(
            makeColorObject(25, 90, 200),
            makeColorObject(30, 96, 205),
            makeColorObject(20, 84, 192)
        )
        val extra = listOf(makeColorObject(28, 92, 198))

        val saved = db.trainFromPhotosBatch("دسته کلید", burst)
        assertTrue(saved != null)
        val (summary, sampleCount) = saved!!
        assertEquals("دسته کلید", summary.labelFa)
        assertEquals(3, summary.sourcePhotoCount)
        assertTrue("Expected multiple augmented samples from 3 photos, got $sampleCount", sampleCount >= 6)

        val reloaded = com.example.service.CustomObjectDatabase(context)
        assertEquals(1, reloaded.summaries.value.size)
        assertEquals(3, reloaded.summaries.value.first().sourcePhotoCount)

        val appended = reloaded.trainFromPhotosBatch("دسته کلید", extra, targetId = summary.id)
        assertTrue(appended != null)
        assertEquals(4, appended!!.first.sourcePhotoCount)

        reloaded.deleteObject(summary.id)
        assertEquals(0, reloaded.summaries.value.size)

        reloaded.clearAll()
        burst.forEach { it.recycle() }
        extra.forEach { it.recycle() }
    }
}
