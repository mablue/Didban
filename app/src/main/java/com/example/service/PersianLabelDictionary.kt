package com.example.service

import com.example.model.ObjectCategory
import com.example.model.RecognizedItem
import java.util.Locale

object PersianLabelDictionary {

    private data class LabelEntry(
        val persianName: String,
        val category: ObjectCategory
    )

    private val exactMap: Map<String, LabelEntry> = mapOf(
        // --- PEOPLE ---
        "person" to LabelEntry("شخص", ObjectCategory.PEOPLE),
        "human" to LabelEntry("انسان", ObjectCategory.PEOPLE),
        "people" to LabelEntry("جمعیت", ObjectCategory.PEOPLE),
        "crowd" to LabelEntry("جمعیت", ObjectCategory.PEOPLE),
        "face" to LabelEntry("صورت", ObjectCategory.PEOPLE),
        "human face" to LabelEntry("صورت", ObjectCategory.PEOPLE),
        "head" to LabelEntry("سر", ObjectCategory.PEOPLE),
        "hand" to LabelEntry("دست", ObjectCategory.PEOPLE),
        "finger" to LabelEntry("انگشت", ObjectCategory.PEOPLE),
        "arm" to LabelEntry("بازو", ObjectCategory.PEOPLE),
        "leg" to LabelEntry("پا", ObjectCategory.PEOPLE),
        "foot" to LabelEntry("پا", ObjectCategory.PEOPLE),
        "man" to LabelEntry("مرد", ObjectCategory.PEOPLE),
        "woman" to LabelEntry("زن", ObjectCategory.PEOPLE),
        "child" to LabelEntry("کودک", ObjectCategory.PEOPLE),
        "baby" to LabelEntry("نوزاد", ObjectCategory.PEOPLE),
        "boy" to LabelEntry("پسر", ObjectCategory.PEOPLE),
        "girl" to LabelEntry("دختر", ObjectCategory.PEOPLE),
        "smile" to LabelEntry("لبخند", ObjectCategory.PEOPLE),
        "hair" to LabelEntry("مو", ObjectCategory.PEOPLE),
        "beard" to LabelEntry("ریش", ObjectCategory.PEOPLE),
        "eye" to LabelEntry("چشم", ObjectCategory.PEOPLE),
        "selfie" to LabelEntry("چهره", ObjectCategory.PEOPLE),
        "pedestrian" to LabelEntry("عابر پیاده", ObjectCategory.PEOPLE),

        // --- VEHICLES_STREET ---
        "car" to LabelEntry("خودرو", ObjectCategory.VEHICLES_STREET),
        "vehicle" to LabelEntry("وسیله نقلیه", ObjectCategory.VEHICLES_STREET),
        "automobile" to LabelEntry("خودرو", ObjectCategory.VEHICLES_STREET),
        "sedan" to LabelEntry("خودرو سواری", ObjectCategory.VEHICLES_STREET),
        "taxi" to LabelEntry("تاکسی", ObjectCategory.VEHICLES_STREET),
        "bus" to LabelEntry("اتوبوس", ObjectCategory.VEHICLES_STREET),
        "truck" to LabelEntry("کامیون", ObjectCategory.VEHICLES_STREET),
        "van" to LabelEntry("ون", ObjectCategory.VEHICLES_STREET),
        "motorcycle" to LabelEntry("موتورسیکلت", ObjectCategory.VEHICLES_STREET),
        "motorbike" to LabelEntry("موتورسیکلت", ObjectCategory.VEHICLES_STREET),
        "scooter" to LabelEntry("اسکوتر", ObjectCategory.VEHICLES_STREET),
        "bicycle" to LabelEntry("دوچرخه", ObjectCategory.VEHICLES_STREET),
        "bike" to LabelEntry("دوچرخه", ObjectCategory.VEHICLES_STREET),
        "train" to LabelEntry("قطار", ObjectCategory.VEHICLES_STREET),
        "subway" to LabelEntry("مترو", ObjectCategory.VEHICLES_STREET),
        "boat" to LabelEntry("قایق", ObjectCategory.VEHICLES_STREET),
        "ship" to LabelEntry("کشتی", ObjectCategory.VEHICLES_STREET),
        "airplane" to LabelEntry("هواپیما", ObjectCategory.VEHICLES_STREET),
        "tire" to LabelEntry("لاستیک", ObjectCategory.VEHICLES_STREET),
        "wheel" to LabelEntry("چرخ", ObjectCategory.VEHICLES_STREET),
        "traffic light" to LabelEntry("چراغ راهنما", ObjectCategory.VEHICLES_STREET),
        "street light" to LabelEntry("چراغ خیابان", ObjectCategory.VEHICLES_STREET),
        "road" to LabelEntry("خیابان", ObjectCategory.VEHICLES_STREET),
        "street" to LabelEntry("خیابان", ObjectCategory.VEHICLES_STREET),
        "asphalt" to LabelEntry("آسفالت", ObjectCategory.VEHICLES_STREET),
        "sidewalk" to LabelEntry("پیاده‌رو", ObjectCategory.VEHICLES_STREET),
        "crosswalk" to LabelEntry("خط عابر پیاده", ObjectCategory.VEHICLES_STREET),
        "highway" to LabelEntry("بزرگراه", ObjectCategory.VEHICLES_STREET),
        "parking" to LabelEntry("پارکینگ", ObjectCategory.VEHICLES_STREET),
        "sign" to LabelEntry("تابلو", ObjectCategory.VEHICLES_STREET),
        "traffic sign" to LabelEntry("تابلو راهنمایی", ObjectCategory.VEHICLES_STREET),
        "helmet" to LabelEntry("کلاه ایمنی", ObjectCategory.VEHICLES_STREET),

        // --- FURNITURE_HOME ---
        "chair" to LabelEntry("صندلی", ObjectCategory.FURNITURE_HOME),
        "armchair" to LabelEntry("مبل تک‌نفره", ObjectCategory.FURNITURE_HOME),
        "office chair" to LabelEntry("صندلی اداری", ObjectCategory.FURNITURE_HOME),
        "stool" to LabelEntry("چهارپایه", ObjectCategory.FURNITURE_HOME),
        "bench" to LabelEntry("نیمکت", ObjectCategory.FURNITURE_HOME),
        "couch" to LabelEntry("مبل", ObjectCategory.FURNITURE_HOME),
        "sofa" to LabelEntry("مبل", ObjectCategory.FURNITURE_HOME),
        "table" to LabelEntry("میز", ObjectCategory.FURNITURE_HOME),
        "desk" to LabelEntry("میز کار", ObjectCategory.FURNITURE_HOME),
        "dining table" to LabelEntry("میز ناهارخوری", ObjectCategory.FURNITURE_HOME),
        "coffee table" to LabelEntry("میز جلو مبلی", ObjectCategory.FURNITURE_HOME),
        "bed" to LabelEntry("تخت", ObjectCategory.FURNITURE_HOME),
        "mattress" to LabelEntry("تشک", ObjectCategory.FURNITURE_HOME),
        "pillow" to LabelEntry("بالش", ObjectCategory.FURNITURE_HOME),
        "blanket" to LabelEntry("پتو", ObjectCategory.FURNITURE_HOME),
        "furniture" to LabelEntry("مبلمان", ObjectCategory.FURNITURE_HOME),
        "door" to LabelEntry("در", ObjectCategory.FURNITURE_HOME),
        "door handle" to LabelEntry("دستگیره در", ObjectCategory.FURNITURE_HOME),
        "window" to LabelEntry("پنجره", ObjectCategory.FURNITURE_HOME),
        "curtain" to LabelEntry("پرده", ObjectCategory.FURNITURE_HOME),
        "stairs" to LabelEntry("پله", ObjectCategory.FURNITURE_HOME),
        "staircase" to LabelEntry("راه‌پله", ObjectCategory.FURNITURE_HOME),
        "handrail" to LabelEntry("نرده", ObjectCategory.FURNITURE_HOME),
        "cabinet" to LabelEntry("کمد", ObjectCategory.FURNITURE_HOME),
        "cupboard" to LabelEntry("کابینت", ObjectCategory.FURNITURE_HOME),
        "closet" to LabelEntry("کمد لباس", ObjectCategory.FURNITURE_HOME),
        "wardrobe" to LabelEntry("کمد", ObjectCategory.FURNITURE_HOME),
        "drawer" to LabelEntry("کشو", ObjectCategory.FURNITURE_HOME),
        "shelf" to LabelEntry("قفسه", ObjectCategory.FURNITURE_HOME),
        "bookcase" to LabelEntry("کتابخانه", ObjectCategory.FURNITURE_HOME),
        "carpet" to LabelEntry("فرش", ObjectCategory.FURNITURE_HOME),
        "rug" to LabelEntry("فرش", ObjectCategory.FURNITURE_HOME),
        "lamp" to LabelEntry("چراغ", ObjectCategory.FURNITURE_HOME),
        "light" to LabelEntry("نور", ObjectCategory.FURNITURE_HOME),
        "chandelier" to LabelEntry("لوستر", ObjectCategory.FURNITURE_HOME),
        "mirror" to LabelEntry("آینه", ObjectCategory.FURNITURE_HOME),
        "sink" to LabelEntry("روشویی", ObjectCategory.FURNITURE_HOME),
        "faucet" to LabelEntry("شیر آب", ObjectCategory.FURNITURE_HOME),
        "tap" to LabelEntry("شیر آب", ObjectCategory.FURNITURE_HOME),
        "toilet" to LabelEntry("توالت", ObjectCategory.FURNITURE_HOME),
        "bathtub" to LabelEntry("وان حمام", ObjectCategory.FURNITURE_HOME),
        "shower" to LabelEntry("دوش حمام", ObjectCategory.FURNITURE_HOME),
        "towel" to LabelEntry("حوله", ObjectCategory.FURNITURE_HOME),
        "refrigerator" to LabelEntry("یخچال", ObjectCategory.FURNITURE_HOME),
        "fridge" to LabelEntry("یخچال", ObjectCategory.FURNITURE_HOME),
        "oven" to LabelEntry("فر", ObjectCategory.FURNITURE_HOME),
        "stove" to LabelEntry("اجاق گاز", ObjectCategory.FURNITURE_HOME),
        "microwave" to LabelEntry("مایکروویو", ObjectCategory.FURNITURE_HOME),
        "washing machine" to LabelEntry("ماشین لباسشویی", ObjectCategory.FURNITURE_HOME),
        "fan" to LabelEntry("پنکه", ObjectCategory.FURNITURE_HOME),
        "heater" to LabelEntry("بخاری", ObjectCategory.FURNITURE_HOME),
        "air conditioner" to LabelEntry("کولر", ObjectCategory.FURNITURE_HOME),
        "television" to LabelEntry("تلویزیون", ObjectCategory.FURNITURE_HOME),
        "tv" to LabelEntry("تلویزیون", ObjectCategory.FURNITURE_HOME),
        "monitor" to LabelEntry("مانیتور", ObjectCategory.FURNITURE_HOME),
        "screen" to LabelEntry("صفحه‌نمایش", ObjectCategory.FURNITURE_HOME),
        "trash can" to LabelEntry("سطل زباله", ObjectCategory.FURNITURE_HOME),
        "waste container" to LabelEntry("سطل زباله", ObjectCategory.FURNITURE_HOME),
        "vase" to LabelEntry("گلدان", ObjectCategory.FURNITURE_HOME),
        "clock" to LabelEntry("ساعت دیواری", ObjectCategory.FURNITURE_HOME),

        // --- DAILY_PERSONAL ---
        "mobile phone" to LabelEntry("گوشی موبایل", ObjectCategory.DAILY_PERSONAL),
        "cell phone" to LabelEntry("گوشی موبایل", ObjectCategory.DAILY_PERSONAL),
        "smartphone" to LabelEntry("گوشی موبایل", ObjectCategory.DAILY_PERSONAL),
        "phone" to LabelEntry("تلفن", ObjectCategory.DAILY_PERSONAL),
        "laptop" to LabelEntry("لپ‌تاپ", ObjectCategory.DAILY_PERSONAL),
        "computer" to LabelEntry("کامپیوتر", ObjectCategory.DAILY_PERSONAL),
        "keyboard" to LabelEntry("کیبورد", ObjectCategory.DAILY_PERSONAL),
        "computer keyboard" to LabelEntry("کیبورد", ObjectCategory.DAILY_PERSONAL),
        "mouse" to LabelEntry("ماوس", ObjectCategory.DAILY_PERSONAL),
        "computer mouse" to LabelEntry("ماوس", ObjectCategory.DAILY_PERSONAL),
        "tablet" to LabelEntry("تبلت", ObjectCategory.DAILY_PERSONAL),
        "remote control" to LabelEntry("کنترل", ObjectCategory.DAILY_PERSONAL),
        "headphones" to LabelEntry("هدفون", ObjectCategory.DAILY_PERSONAL),
        "earphones" to LabelEntry("هندزفری", ObjectCategory.DAILY_PERSONAL),
        "speaker" to LabelEntry("بلندگو", ObjectCategory.DAILY_PERSONAL),
        "camera" to LabelEntry("دوربین", ObjectCategory.DAILY_PERSONAL),
        "charger" to LabelEntry("شارژر", ObjectCategory.DAILY_PERSONAL),
        "cable" to LabelEntry("کابل", ObjectCategory.DAILY_PERSONAL),
        "glasses" to LabelEntry("عینک", ObjectCategory.DAILY_PERSONAL),
        "eyewear" to LabelEntry("عینک", ObjectCategory.DAILY_PERSONAL),
        "sunglasses" to LabelEntry("عینک آفتابی", ObjectCategory.DAILY_PERSONAL),
        "watch" to LabelEntry("ساعت مچی", ObjectCategory.DAILY_PERSONAL),
        "bag" to LabelEntry("کیف", ObjectCategory.DAILY_PERSONAL),
        "handbag" to LabelEntry("کیف دستی", ObjectCategory.DAILY_PERSONAL),
        "backpack" to LabelEntry("کوله‌پشتی", ObjectCategory.DAILY_PERSONAL),
        "suitcase" to LabelEntry("چمدان", ObjectCategory.DAILY_PERSONAL),
        "luggage" to LabelEntry("چمدان", ObjectCategory.DAILY_PERSONAL),
        "wallet" to LabelEntry("کیف پول", ObjectCategory.DAILY_PERSONAL),
        "purse" to LabelEntry("کیف پول", ObjectCategory.DAILY_PERSONAL),
        "shoe" to LabelEntry("کفش", ObjectCategory.DAILY_PERSONAL),
        "shoes" to LabelEntry("کفش", ObjectCategory.DAILY_PERSONAL),
        "footwear" to LabelEntry("کفش", ObjectCategory.DAILY_PERSONAL),
        "sneakers" to LabelEntry("کتانی", ObjectCategory.DAILY_PERSONAL),
        "boot" to LabelEntry("پوتین", ObjectCategory.DAILY_PERSONAL),
        "sandal" to LabelEntry("صندل", ObjectCategory.DAILY_PERSONAL),
        "sock" to LabelEntry("جوراب", ObjectCategory.DAILY_PERSONAL),
        "clothing" to LabelEntry("لباس", ObjectCategory.DAILY_PERSONAL),
        "shirt" to LabelEntry("پیراهن", ObjectCategory.DAILY_PERSONAL),
        "t-shirt" to LabelEntry("تیشرت", ObjectCategory.DAILY_PERSONAL),
        "jacket" to LabelEntry("کاپشن", ObjectCategory.DAILY_PERSONAL),
        "coat" to LabelEntry("کت", ObjectCategory.DAILY_PERSONAL),
        "pants" to LabelEntry("شلوار", ObjectCategory.DAILY_PERSONAL),
        "jeans" to LabelEntry("شلوار جین", ObjectCategory.DAILY_PERSONAL),
        "dress" to LabelEntry("لباس", ObjectCategory.DAILY_PERSONAL),
        "hat" to LabelEntry("کلاه", ObjectCategory.DAILY_PERSONAL),
        "cap" to LabelEntry("کلاه", ObjectCategory.DAILY_PERSONAL),
        "scarf" to LabelEntry("شال", ObjectCategory.DAILY_PERSONAL),
        "glove" to LabelEntry("دستکش", ObjectCategory.DAILY_PERSONAL),
        "belt" to LabelEntry("کمربند", ObjectCategory.DAILY_PERSONAL),
        "book" to LabelEntry("کتاب", ObjectCategory.DAILY_PERSONAL),
        "notebook" to LabelEntry("دفتر", ObjectCategory.DAILY_PERSONAL),
        "paper" to LabelEntry("کاغذ", ObjectCategory.DAILY_PERSONAL),
        "newspaper" to LabelEntry("روزنامه", ObjectCategory.DAILY_PERSONAL),
        "magazine" to LabelEntry("مجله", ObjectCategory.DAILY_PERSONAL),
        "pen" to LabelEntry("خودکار", ObjectCategory.DAILY_PERSONAL),
        "pencil" to LabelEntry("مداد", ObjectCategory.DAILY_PERSONAL),
        "scissors" to LabelEntry("قیچی", ObjectCategory.DAILY_PERSONAL),
        "key" to LabelEntry("کلید", ObjectCategory.DAILY_PERSONAL),
        "lock" to LabelEntry("قفل", ObjectCategory.DAILY_PERSONAL),
        "umbrella" to LabelEntry("چتر", ObjectCategory.DAILY_PERSONAL),
        "box" to LabelEntry("جعبه", ObjectCategory.DAILY_PERSONAL),
        "cardboard box" to LabelEntry("کارتن", ObjectCategory.DAILY_PERSONAL),
        "tissue" to LabelEntry("دستمال کاغذی", ObjectCategory.DAILY_PERSONAL),
        "toothbrush" to LabelEntry("مسواک", ObjectCategory.DAILY_PERSONAL),
        "soap" to LabelEntry("صابون", ObjectCategory.DAILY_PERSONAL),
        "medicine" to LabelEntry("دارو", ObjectCategory.DAILY_PERSONAL),
        "pill" to LabelEntry("قرص", ObjectCategory.DAILY_PERSONAL),
        "banknote" to LabelEntry("اسکناس", ObjectCategory.DAILY_PERSONAL),
        "money" to LabelEntry("پول", ObjectCategory.DAILY_PERSONAL),
        "cash" to LabelEntry("اسکناس", ObjectCategory.DAILY_PERSONAL),
        "credit card" to LabelEntry("کارت بانکی", ObjectCategory.DAILY_PERSONAL),
        "toy" to LabelEntry("اسباب‌بازی", ObjectCategory.DAILY_PERSONAL),
        "ball" to LabelEntry("توپ", ObjectCategory.DAILY_PERSONAL),

        // --- FOOD_KITCHEN ---
        "food" to LabelEntry("غذا", ObjectCategory.FOOD_KITCHEN),
        "meal" to LabelEntry("غذا", ObjectCategory.FOOD_KITCHEN),
        "dish" to LabelEntry("ظرف غذا", ObjectCategory.FOOD_KITCHEN),
        "bottle" to LabelEntry("بطری", ObjectCategory.FOOD_KITCHEN),
        "water bottle" to LabelEntry("بطری آب", ObjectCategory.FOOD_KITCHEN),
        "plastic bottle" to LabelEntry("بطری پلاستیکی", ObjectCategory.FOOD_KITCHEN),
        "cup" to LabelEntry("فنجان", ObjectCategory.FOOD_KITCHEN),
        "mug" to LabelEntry("ماگ", ObjectCategory.FOOD_KITCHEN),
        "coffee cup" to LabelEntry("فنجان قهوه", ObjectCategory.FOOD_KITCHEN),
        "glass" to LabelEntry("لیوان", ObjectCategory.FOOD_KITCHEN),
        "drinking glass" to LabelEntry("لیوان", ObjectCategory.FOOD_KITCHEN),
        "tumbler" to LabelEntry("لیوان", ObjectCategory.FOOD_KITCHEN),
        "plate" to LabelEntry("بشقاب", ObjectCategory.FOOD_KITCHEN),
        "bowl" to LabelEntry("کاسه", ObjectCategory.FOOD_KITCHEN),
        "spoon" to LabelEntry("قاشق", ObjectCategory.FOOD_KITCHEN),
        "fork" to LabelEntry("چنگال", ObjectCategory.FOOD_KITCHEN),
        "knife" to LabelEntry("چاقو", ObjectCategory.FOOD_KITCHEN),
        "kitchen knife" to LabelEntry("چاقو آشپزخانه", ObjectCategory.FOOD_KITCHEN),
        "tableware" to LabelEntry("ظرف", ObjectCategory.FOOD_KITCHEN),
        "cutlery" to LabelEntry("قاشق و چنگال", ObjectCategory.FOOD_KITCHEN),
        "pot" to LabelEntry("قابلمه", ObjectCategory.FOOD_KITCHEN),
        "pan" to LabelEntry("ماهیتابه", ObjectCategory.FOOD_KITCHEN),
        "kettle" to LabelEntry("کتری", ObjectCategory.FOOD_KITCHEN),
        "teapot" to LabelEntry("قوری", ObjectCategory.FOOD_KITCHEN),
        "jar" to LabelEntry("شیشه مربا", ObjectCategory.FOOD_KITCHEN),
        "can" to LabelEntry("قوطی", ObjectCategory.FOOD_KITCHEN),
        "drink" to LabelEntry("نوشیدنی", ObjectCategory.FOOD_KITCHEN),
        "beverage" to LabelEntry("نوشیدنی", ObjectCategory.FOOD_KITCHEN),
        "water" to LabelEntry("آب", ObjectCategory.FOOD_KITCHEN),
        "tea" to LabelEntry("چای", ObjectCategory.FOOD_KITCHEN),
        "coffee" to LabelEntry("قهوه", ObjectCategory.FOOD_KITCHEN),
        "juice" to LabelEntry("آبمیوه", ObjectCategory.FOOD_KITCHEN),
        "milk" to LabelEntry("شیر", ObjectCategory.FOOD_KITCHEN),
        "bread" to LabelEntry("نان", ObjectCategory.FOOD_KITCHEN),
        "rice" to LabelEntry("برنج", ObjectCategory.FOOD_KITCHEN),
        "meat" to LabelEntry("گوشت", ObjectCategory.FOOD_KITCHEN),
        "chicken" to LabelEntry("مرغ", ObjectCategory.FOOD_KITCHEN),
        "fish" to LabelEntry("ماهی", ObjectCategory.FOOD_KITCHEN),
        "egg" to LabelEntry("تخم‌مرغ", ObjectCategory.FOOD_KITCHEN),
        "cheese" to LabelEntry("پنیر", ObjectCategory.FOOD_KITCHEN),
        "soup" to LabelEntry("سوپ", ObjectCategory.FOOD_KITCHEN),
        "salad" to LabelEntry("سالاد", ObjectCategory.FOOD_KITCHEN),
        "sandwich" to LabelEntry("ساندویچ", ObjectCategory.FOOD_KITCHEN),
        "pizza" to LabelEntry("پیتزا", ObjectCategory.FOOD_KITCHEN),
        "burger" to LabelEntry("همبرگر", ObjectCategory.FOOD_KITCHEN),
        "cake" to LabelEntry("کیک", ObjectCategory.FOOD_KITCHEN),
        "cookie" to LabelEntry("بیسکویت", ObjectCategory.FOOD_KITCHEN),
        "chocolate" to LabelEntry("شکلات", ObjectCategory.FOOD_KITCHEN),
        "snack" to LabelEntry("خوراکی", ObjectCategory.FOOD_KITCHEN),
        "fruit" to LabelEntry("میوه", ObjectCategory.FOOD_KITCHEN),
        "apple" to LabelEntry("سیب", ObjectCategory.FOOD_KITCHEN),
        "banana" to LabelEntry("موز", ObjectCategory.FOOD_KITCHEN),
        "orange" to LabelEntry("پرتقال", ObjectCategory.FOOD_KITCHEN),
        "tomato" to LabelEntry("گوجه‌فرنگی", ObjectCategory.FOOD_KITCHEN),
        "cucumber" to LabelEntry("خیار", ObjectCategory.FOOD_KITCHEN),
        "potato" to LabelEntry("سیب‌زمینی", ObjectCategory.FOOD_KITCHEN),
        "onion" to LabelEntry("پیاز", ObjectCategory.FOOD_KITCHEN),
        "vegetable" to LabelEntry("سبزیجات", ObjectCategory.FOOD_KITCHEN),
        "lemon" to LabelEntry("لیمو", ObjectCategory.FOOD_KITCHEN),
        "grape" to LabelEntry("انگور", ObjectCategory.FOOD_KITCHEN),
        "watermelon" to LabelEntry("هندوانه", ObjectCategory.FOOD_KITCHEN),
        "pomegranate" to LabelEntry("انار", ObjectCategory.FOOD_KITCHEN),
        "nut" to LabelEntry("آجیل", ObjectCategory.FOOD_KITCHEN),

        // --- ANIMALS_PLANTS ---
        "dog" to LabelEntry("سگ", ObjectCategory.ANIMALS_PLANTS),
        "puppy" to LabelEntry("توله‌سگ", ObjectCategory.ANIMALS_PLANTS),
        "cat" to LabelEntry("گربه", ObjectCategory.ANIMALS_PLANTS),
        "kitten" to LabelEntry("بچه‌گربه", ObjectCategory.ANIMALS_PLANTS),
        "bird" to LabelEntry("پرنده", ObjectCategory.ANIMALS_PLANTS),
        "pigeon" to LabelEntry("کبوتر", ObjectCategory.ANIMALS_PLANTS),
        "sparrow" to LabelEntry("گنجشک", ObjectCategory.ANIMALS_PLANTS),
        "horse" to LabelEntry("اسب", ObjectCategory.ANIMALS_PLANTS),
        "cow" to LabelEntry("گاو", ObjectCategory.ANIMALS_PLANTS),
        "sheep" to LabelEntry("گوسفند", ObjectCategory.ANIMALS_PLANTS),
        "animal" to LabelEntry("حیوان", ObjectCategory.ANIMALS_PLANTS),
        "pet" to LabelEntry("حیوان خانگی", ObjectCategory.ANIMALS_PLANTS),
        "insect" to LabelEntry("حشره", ObjectCategory.ANIMALS_PLANTS),
        "butterfly" to LabelEntry("پروانه", ObjectCategory.ANIMALS_PLANTS),
        "tree" to LabelEntry("درخت", ObjectCategory.ANIMALS_PLANTS),
        "plant" to LabelEntry("گیاه", ObjectCategory.ANIMALS_PLANTS),
        "houseplant" to LabelEntry("گیاه آپارتمانی", ObjectCategory.ANIMALS_PLANTS),
        "flower" to LabelEntry("گل", ObjectCategory.ANIMALS_PLANTS),
        "rose" to LabelEntry("گل رز", ObjectCategory.ANIMALS_PLANTS),
        "leaf" to LabelEntry("برگ", ObjectCategory.ANIMALS_PLANTS),
        "grass" to LabelEntry("چمن", ObjectCategory.ANIMALS_PLANTS),
        "lawn" to LabelEntry("چمن", ObjectCategory.ANIMALS_PLANTS),
        "bush" to LabelEntry("بوته", ObjectCategory.ANIMALS_PLANTS),
        "shrub" to LabelEntry("بوته", ObjectCategory.ANIMALS_PLANTS),
        "branch" to LabelEntry("شاخه درخت", ObjectCategory.ANIMALS_PLANTS),
        "wood" to LabelEntry("چوب", ObjectCategory.ANIMALS_PLANTS),
        "forest" to LabelEntry("جنگل", ObjectCategory.ANIMALS_PLANTS),
        "park" to LabelEntry("پارک", ObjectCategory.ANIMALS_PLANTS),
        "garden" to LabelEntry("باغچه", ObjectCategory.ANIMALS_PLANTS),

        // --- BUILDINGS_PLACES ---
        "building" to LabelEntry("ساختمان", ObjectCategory.BUILDINGS_PLACES),
        "house" to LabelEntry("خانه", ObjectCategory.BUILDINGS_PLACES),
        "home" to LabelEntry("خانه", ObjectCategory.BUILDINGS_PLACES),
        "apartment" to LabelEntry("آپارتمان", ObjectCategory.BUILDINGS_PLACES),
        "room" to LabelEntry("اتاق", ObjectCategory.BUILDINGS_PLACES),
        "living room" to LabelEntry("اتاق نشیمن", ObjectCategory.BUILDINGS_PLACES),
        "bedroom" to LabelEntry("اتاق خواب", ObjectCategory.BUILDINGS_PLACES),
        "kitchen" to LabelEntry("آشپزخانه", ObjectCategory.BUILDINGS_PLACES),
        "bathroom" to LabelEntry("حمام", ObjectCategory.BUILDINGS_PLACES),
        "office" to LabelEntry("دفتر کار", ObjectCategory.BUILDINGS_PLACES),
        "shop" to LabelEntry("مغازه", ObjectCategory.BUILDINGS_PLACES),
        "store" to LabelEntry("فروشگاه", ObjectCategory.BUILDINGS_PLACES),
        "restaurant" to LabelEntry("رستوران", ObjectCategory.BUILDINGS_PLACES),
        "wall" to LabelEntry("دیوار", ObjectCategory.BUILDINGS_PLACES),
        "brick" to LabelEntry("آجر", ObjectCategory.BUILDINGS_PLACES),
        "floor" to LabelEntry("کف زمین", ObjectCategory.BUILDINGS_PLACES),
        "tile" to LabelEntry("کاشی", ObjectCategory.BUILDINGS_PLACES),
        "ceiling" to LabelEntry("سقف", ObjectCategory.BUILDINGS_PLACES),
        "roof" to LabelEntry("پشت‌بام", ObjectCategory.BUILDINGS_PLACES),
        "fence" to LabelEntry("حصار", ObjectCategory.BUILDINGS_PLACES),
        "gate" to LabelEntry("دروازه", ObjectCategory.BUILDINGS_PLACES),
        "bridge" to LabelEntry("پل", ObjectCategory.BUILDINGS_PLACES),
        "elevator" to LabelEntry("آسانسور", ObjectCategory.BUILDINGS_PLACES),
        "escalator" to LabelEntry("پله‌برقی", ObjectCategory.BUILDINGS_PLACES),
        "corridor" to LabelEntry("راهرو", ObjectCategory.BUILDINGS_PLACES),
        "hallway" to LabelEntry("راهرو", ObjectCategory.BUILDINGS_PLACES),
        "balcony" to LabelEntry("بالکن", ObjectCategory.BUILDINGS_PLACES),
        "pole" to LabelEntry("تیر برق", ObjectCategory.BUILDINGS_PLACES),
        "pillar" to LabelEntry("ستون", ObjectCategory.BUILDINGS_PLACES),
        "column" to LabelEntry("ستون", ObjectCategory.BUILDINGS_PLACES),
        "sky" to LabelEntry("آسمان", ObjectCategory.BUILDINGS_PLACES),
        "cloud" to LabelEntry("ابر", ObjectCategory.BUILDINGS_PLACES),
        "waterway" to LabelEntry("جوی آب", ObjectCategory.BUILDINGS_PLACES),
        "pool" to LabelEntry("استخر", ObjectCategory.BUILDINGS_PLACES),
        "fountain" to LabelEntry("آبنما", ObjectCategory.BUILDINGS_PLACES)
    )

    private fun resolveLabel(rawLabel: String): LabelEntry? {
        val normalized = rawLabel.trim().lowercase(Locale.US)
        exactMap[normalized]?.let { return it }

        return when {
            normalized.contains("person") || normalized.contains("human") ||
                normalized.contains("face") || normalized.contains("crowd") ->
                LabelEntry("شخص", ObjectCategory.PEOPLE)

            normalized.contains("car") || normalized.contains("vehicle") ||
                normalized.contains("motor") || normalized.contains("bike") ||
                normalized.contains("bus") || normalized.contains("truck") ->
                LabelEntry("وسیله نقلیه", ObjectCategory.VEHICLES_STREET)

            normalized.contains("road") || normalized.contains("street") ||
                normalized.contains("traffic") || normalized.contains("sidewalk") ->
                LabelEntry("خیابان", ObjectCategory.VEHICLES_STREET)

            normalized.contains("chair") || normalized.contains("seat") ->
                LabelEntry("صندلی", ObjectCategory.FURNITURE_HOME)

            normalized.contains("table") || normalized.contains("desk") ->
                LabelEntry("میز", ObjectCategory.FURNITURE_HOME)

            normalized.contains("door") || normalized.contains("stair") ||
                normalized.contains("window") || normalized.contains("furniture") ->
                LabelEntry("تجهیزات خانه", ObjectCategory.FURNITURE_HOME)

            normalized.contains("phone") || normalized.contains("laptop") ||
                normalized.contains("computer") || normalized.contains("electronic") ->
                LabelEntry("وسیله الکترونیکی", ObjectCategory.DAILY_PERSONAL)

            normalized.contains("bag") || normalized.contains("shoe") ||
                normalized.contains("cloth") || normalized.contains("shirt") ->
                LabelEntry("پوشاک و وسایل", ObjectCategory.DAILY_PERSONAL)

            normalized.contains("food") || normalized.contains("fruit") ||
                normalized.contains("drink") || normalized.contains("dish") ||
                normalized.contains("bottle") || normalized.contains("cup") ->
                LabelEntry("خوراکی و ظرف", ObjectCategory.FOOD_KITCHEN)

            normalized.contains("dog") || normalized.contains("cat") ||
                normalized.contains("bird") || normalized.contains("animal") ->
                LabelEntry("حیوان", ObjectCategory.ANIMALS_PLANTS)

            normalized.contains("tree") || normalized.contains("plant") ||
                normalized.contains("flower") || normalized.contains("grass") ->
                LabelEntry("گیاه", ObjectCategory.ANIMALS_PLANTS)

            normalized.contains("build") || normalized.contains("house") ||
                normalized.contains("wall") || normalized.contains("room") ||
                normalized.contains("floor") ->
                LabelEntry("ساختمان و محیط", ObjectCategory.BUILDINGS_PLACES)

            else -> null
        }
    }

    private val labelsByCategoryCache: Map<ObjectCategory, List<String>> by lazy {
        ObjectCategory.entries.associateWith { category ->
            exactMap.values
                .asSequence()
                .filter { it.category == category }
                .map { it.persianName }
                .distinct()
                .toList()
        }
    }

    fun getDistinctLabelsByCategory(category: ObjectCategory): List<String> =
        labelsByCategoryCache[category].orEmpty()

    /**
     * Filters by confidence, enabled categories, and disabled individual labels,
     * deduplicates by Persian name keeping the highest confidence entry,
     * and sorts strictly descending by confidence (clearest detections first).
     */
    fun processLabels(
        rawLabels: List<Pair<String, Float>>,
        enabledCategories: Set<ObjectCategory>,
        minConfidence: Float,
        maxCount: Int = Int.MAX_VALUE,
        disabledIndividualLabels: Set<String> = emptySet()
    ): List<RecognizedItem> {
        if (enabledCategories.isEmpty() || rawLabels.isEmpty() || maxCount <= 0) {
            return emptyList()
        }

        val bestByPersianName = LinkedHashMap<String, RecognizedItem>()

        val sortedRaw = rawLabels
            .asSequence()
            .filter { it.second >= minConfidence }
            .sortedByDescending { it.second }

        for ((rawText, confidence) in sortedRaw) {
            val entry = resolveLabel(rawText) ?: continue
            if (entry.category !in enabledCategories) continue
            if (entry.persianName in disabledIndividualLabels) continue

            val existing = bestByPersianName[entry.persianName]
            if (existing == null || confidence > existing.confidence) {
                bestByPersianName[entry.persianName] = RecognizedItem(
                    rawLabelEn = rawText,
                    labelFa = entry.persianName,
                    category = entry.category,
                    confidence = confidence
                )
            }
        }

        return bestByPersianName.values
            .sortedByDescending { it.confidence }
            .take(maxCount)
    }

    /**
     * Builds concise Persian speech text containing only detected object names
     * ordered from clearest to weaker, e.g. "میز، صندلی، لیوان".
     */
    fun buildSpeechText(
        items: List<RecognizedItem>,
        maxLabelsToSpeak: Int,
        allowEnglishFallback: Boolean = false
    ): String {
        if (items.isEmpty() || maxLabelsToSpeak <= 0) return ""
        return items
            .take(maxLabelsToSpeak)
            .joinToString(separator = "، ") { item ->
                if (allowEnglishFallback) item.rawLabelEn else item.labelFa
            }
    }
}
