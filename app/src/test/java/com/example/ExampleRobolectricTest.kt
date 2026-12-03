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
    fun `mlkit acceleration analytics storage file is pre-created`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.service.CameraObjectAnalyzer.ensureMlKitAccelerationStorage(context)

        val storageFile = java.io.File(
            java.io.File(context.filesDir, "com.google.mlkit.acceleration"),
            "com.google.perception.acceleration_analytics_storage_v2."
        )
        assertTrue(storageFile.exists())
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
        ObjectCategory.entries.forEach { category ->
            assertTrue(category.shortTitleFa.isNotBlank())
            assertTrue(category.titleFa.isNotBlank())
            val items = PersianLabelDictionary.getDistinctLabelsByCategory(category)
            assertTrue("Category ${category.id} should have items", items.isNotEmpty())
            assertEquals(items.distinct(), items)
        }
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
}


