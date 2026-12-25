package com.example.model

enum class ObjectCategory(
    val id: String,
    val shortTitleFa: String,
    val titleFa: String,
    val examplesFa: String
) {
    PEOPLE(
        id = "people",
        shortTitleFa = "انسان",
        titleFa = "انسان و چهره",
        examplesFa = "شخص، صورت، دست، جمعیت"
    ),
    VEHICLES_STREET(
        id = "vehicles_street",
        shortTitleFa = "خودرو",
        titleFa = "خودرو و خیابان",
        examplesFa = "خودرو، موتور، دوچرخه، اتوبوس، خیابان"
    ),
    FURNITURE_HOME(
        id = "furniture_home",
        shortTitleFa = "مبلمان",
        titleFa = "مبلمان و خانه",
        examplesFa = "میز، صندلی، مبل، تخت، در، پله، پنجره"
    ),
    DAILY_PERSONAL(
        id = "daily_personal",
        shortTitleFa = "لوازم",
        titleFa = "لوازم روزمره",
        examplesFa = "گوشی، عینک، کیف، کفش، کتاب، بطری، ساعت"
    ),
    FOOD_KITCHEN(
        id = "food_kitchen",
        shortTitleFa = "خوراکی",
        titleFa = "خوراکی و آشپزخانه",
        examplesFa = "غذا، میوه، نان، لیوان، بشقاب، قاشق"
    ),
    ANIMALS_PLANTS(
        id = "animals_plants",
        shortTitleFa = "طبیعت",
        titleFa = "حیوانات و طبیعت",
        examplesFa = "سگ، گربه، پرنده، درخت، گل، گیاه"
    ),
    BUILDINGS_PLACES(
        id = "buildings_places",
        shortTitleFa = "ساختمان",
        titleFa = "ساختمان و محیط",
        examplesFa = "ساختمان، اتاق، دیوار، کف، پل"
    ),
    CUSTOM(
        id = "custom",
        shortTitleFa = "شخصی",
        titleFa = "اشیاء آموزش‌داده (شخصی)",
        examplesFa = "اشیائی که خودتان با ۱ تا چند عکس آموزش داده‌اید"
    )
}

data class CustomObjectPhoto(
    val id: String,
    val path: String,
    val sampleCount: Int
)

enum class CalibrationFeedback {
    CONFIRMED_GOOD,
    FALSE_POSITIVE,
    MISSED_DETECTION
}

data class CalibrationProbeResult(
    val objectId: String,
    val objectLabelFa: String,
    val rawSimilarity: Float,
    val positiveScore: Float,
    val negativePenalty: Float,
    val threshold: Float,
    val matched: Boolean,
    val explanationFa: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class CustomObjectSummary(
    val id: String,
    val labelFa: String,
    val enabled: Boolean,
    val sourcePhotoCount: Int,
    val augmentedSampleCount: Int,
    val thumbnailPath: String?,
    val createdAtMs: Long,
    val matchThreshold: Float = 0.78f,
    val negativeSampleCount: Int = 0,
    val positiveHits: Int = 0,
    val falsePositives: Int = 0,
    val missedCount: Int = 0,
    val photos: List<CustomObjectPhoto> = emptyList(),
    val autoHintFa: String? = null,
    val engineType: String = "mnv3_1024"
)

data class RecognizedItem(
    val rawLabelEn: String,
    val labelFa: String,
    val category: ObjectCategory,
    val confidence: Float
)

enum class TorchMode(
    val id: String,
    val titleFa: String,
    val shortTitleFa: String
) {
    OFF(
        id = "off",
        titleFa = "همیشه خاموش",
        shortTitleFa = "خاموش"
    ),
    AUTO_DARK(
        id = "auto_dark",
        titleFa = "خودکار در تاریکی شدید",
        shortTitleFa = "خودکار"
    ),
    ON(
        id = "on",
        titleFa = "همیشه روشن",
        shortTitleFa = "روشن"
    )
}

enum class TtsEnginePreference(
    val id: String,
    val titleFa: String,
    val shortTitleFa: String
) {
    TALKBACK_AUTO(
        id = "talkback_auto",
        titleFa = "هماهنگ با تاک‌بک (وقتی تاک‌بک روشن است، فقط از صدای خود تاک‌بک می‌خواند)",
        shortTitleFa = "تاک‌بک"
    ),
    ESPEAK_EMBEDDED(
        id = "espeak_embedded",
        titleFa = "موتور داخلی eSpeak-NG 1.52 (فارسی آفلاین)",
        shortTitleFa = "داخلی فارسی"
    ),
    ANDROID_SYSTEM(
        id = "android_system",
        titleFa = "موتور گفتار سیستم اندروید",
        shortTitleFa = "سیستم"
    )
}

enum class ModelResolutionPreset(
    val id: String,
    val width: Int,
    val height: Int,
    val titleFa: String,
    val shortTitleFa: String
) {
    FAST_LOW_POWER(
        id = "fast_320",
        width = 320,
        height = 240,
        titleFa = "۳۲۰×۲۴۰ (سریع و کم‌مصرف)",
        shortTitleFa = "۳۲۰×۲۴۰"
    ),
    STANDARD(
        id = "standard_640",
        width = 640,
        height = 480,
        titleFa = "۶۴۰×۴۸۰ (استاندارد)",
        shortTitleFa = "۶۴۰×۴۸۰"
    ),
    HIGH_DETAIL(
        id = "high_1280",
        width = 1280,
        height = 720,
        titleFa = "۱۲۸۰×۷۲۰ (دقت بالا)",
        shortTitleFa = "۱۲۸۰×۷۲۰"
    )
}

enum class StandbyTimeoutPreset(
    val id: String,
    val seconds: Int,
    val shortTitleFa: String,
    val titleFa: String
) {
    OFF(
        id = "off",
        seconds = 0,
        shortTitleFa = "خاموش",
        titleFa = "بدون حالت استندبای (صفحه همیشه روشن)"
    ),
    FAST_10S(
        id = "10s",
        seconds = 10,
        shortTitleFa = "۱۰ ثانیه",
        titleFa = "پس از ۱۰ ثانیه بی‌حرکتی"
    ),
    STANDARD_20S(
        id = "20s",
        seconds = 20,
        shortTitleFa = "۲۰ ثانیه",
        titleFa = "پس از ۲۰ ثانیه بی‌حرکتی (پیشنهادی)"
    ),
    ONE_MINUTE(
        id = "60s",
        seconds = 60,
        shortTitleFa = "۶۰ ثانیه",
        titleFa = "پس از ۶۰ ثانیه بی‌حرکتی"
    )
}

data class UserPreferences(
    val enabledCategories: Set<ObjectCategory> = ObjectCategory.entries.toSet(),
    val disabledIndividualLabels: Set<String> = emptySet(),
    val speechEnabled: Boolean = true,
    val speechSpeed: Float = 1.3f,
    val confidenceThreshold: Float = DEFAULT_CONFIDENCE_THRESHOLD,
    val scanIntervalMs: Long = DEFAULT_SCAN_INTERVAL_MS,
    val maxLabelsToSpeak: Int = DEFAULT_MAX_LABELS_TO_SPEAK,
    val modelResolution: ModelResolutionPreset = DEFAULT_MODEL_RESOLUTION,
    val batterySaverHidePreview: Boolean = false,
    val keepScreenOn: Boolean = true,
    val standbyTimeout: StandbyTimeoutPreset = DEFAULT_STANDBY_TIMEOUT,
    val autoMaxVolume: Boolean = true,
    val allowEnglishFallback: Boolean = true,
    val torchMode: TorchMode = TorchMode.AUTO_DARK,
    val ttsEnginePreference: TtsEnginePreference = TtsEnginePreference.TALKBACK_AUTO,
    val alarmOnFirstDetection: Boolean = false,
    val smsOnFirstDetection: Boolean = false,
    val callOnFirstDetection: Boolean = false,
    val emergencyPhoneNumber: String = "",
    val capturePhotoOnDetection: Boolean = false
) {
    companion object {
        const val DEFAULT_CONFIDENCE_THRESHOLD = 0.55f
        const val DEFAULT_SCAN_INTERVAL_MS = 1000L
        const val DEFAULT_MAX_LABELS_TO_SPEAK = 4
        val DEFAULT_MODEL_RESOLUTION = ModelResolutionPreset.STANDARD
        val DEFAULT_STANDBY_TIMEOUT = StandbyTimeoutPreset.STANDARD_20S
    }
}

enum class TtsStatus {
    INITIALIZING,
    PERSIAN_READY,
    PERSIAN_MISSING_DATA,
    ERROR
}
