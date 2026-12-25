package com.example.service

import com.example.model.ObjectCategory
import com.example.model.RecognizedItem
import java.util.Locale

object PersianLabelDictionary {

    private data class LabelEntry(
        val persianName: String,
        val finglishName: String,
        val category: ObjectCategory
    )

    private val exactMap: Map<String, LabelEntry> = mapOf(
        // --- PEOPLE ---
        "person" to LabelEntry("شخص", "shakhs", ObjectCategory.PEOPLE),
        "human" to LabelEntry("انسان", "ensaan", ObjectCategory.PEOPLE),
        "people" to LabelEntry("جمعیت", "jamiat", ObjectCategory.PEOPLE),
        "crowd" to LabelEntry("جمعیت", "jamiat", ObjectCategory.PEOPLE),
        "face" to LabelEntry("صورت", "soorat", ObjectCategory.PEOPLE),
        "human face" to LabelEntry("صورت", "soorat", ObjectCategory.PEOPLE),
        "head" to LabelEntry("سر", "sar", ObjectCategory.PEOPLE),
        "hand" to LabelEntry("دست", "dast", ObjectCategory.PEOPLE),
        "finger" to LabelEntry("انگشت", "angosht", ObjectCategory.PEOPLE),
        "arm" to LabelEntry("بازو", "baazoo", ObjectCategory.PEOPLE),
        "leg" to LabelEntry("پا", "paa", ObjectCategory.PEOPLE),
        "foot" to LabelEntry("پا", "paa", ObjectCategory.PEOPLE),
        "man" to LabelEntry("مرد", "mard", ObjectCategory.PEOPLE),
        "woman" to LabelEntry("زن", "zan", ObjectCategory.PEOPLE),
        "child" to LabelEntry("کودک", "koodak", ObjectCategory.PEOPLE),
        "baby" to LabelEntry("نوزاد", "nozaad", ObjectCategory.PEOPLE),
        "boy" to LabelEntry("پسر", "pesar", ObjectCategory.PEOPLE),
        "girl" to LabelEntry("دختر", "dokhtar", ObjectCategory.PEOPLE),
        "smile" to LabelEntry("لبخند", "labkhand", ObjectCategory.PEOPLE),
        "hair" to LabelEntry("مو", "moo", ObjectCategory.PEOPLE),
        "beard" to LabelEntry("ریش", "reesh", ObjectCategory.PEOPLE),
        "eye" to LabelEntry("چشم", "cheshm", ObjectCategory.PEOPLE),
        "selfie" to LabelEntry("چهره", "chehreh", ObjectCategory.PEOPLE),
        "pedestrian" to LabelEntry("عابر پیاده", "aabereh piadeh", ObjectCategory.PEOPLE),

        // --- VEHICLES_STREET ---
        "car" to LabelEntry("خودرو", "khodro", ObjectCategory.VEHICLES_STREET),
        "vehicle" to LabelEntry("وسیله نقلیه", "vasileh naghlieh", ObjectCategory.VEHICLES_STREET),
        "automobile" to LabelEntry("خودرو", "khodro", ObjectCategory.VEHICLES_STREET),
        "sedan" to LabelEntry("خودرو سواری", "khodro savari", ObjectCategory.VEHICLES_STREET),
        "taxi" to LabelEntry("تاکسی", "taksi", ObjectCategory.VEHICLES_STREET),
        "bus" to LabelEntry("اتوبوس", "otoboos", ObjectCategory.VEHICLES_STREET),
        "truck" to LabelEntry("کامیون", "kamyon", ObjectCategory.VEHICLES_STREET),
        "van" to LabelEntry("ون", "van", ObjectCategory.VEHICLES_STREET),
        "motorcycle" to LabelEntry("موتورسیکلت", "motor seeklet", ObjectCategory.VEHICLES_STREET),
        "motorbike" to LabelEntry("موتورسیکلت", "motor seeklet", ObjectCategory.VEHICLES_STREET),
        "scooter" to LabelEntry("اسکوتر", "eskooter", ObjectCategory.VEHICLES_STREET),
        "bicycle" to LabelEntry("دوچرخه", "docharkheh", ObjectCategory.VEHICLES_STREET),
        "bike" to LabelEntry("دوچرخه", "docharkheh", ObjectCategory.VEHICLES_STREET),
        "train" to LabelEntry("قطار", "ghataar", ObjectCategory.VEHICLES_STREET),
        "subway" to LabelEntry("مترو", "metro", ObjectCategory.VEHICLES_STREET),
        "boat" to LabelEntry("قایق", "ghaayegh", ObjectCategory.VEHICLES_STREET),
        "ship" to LabelEntry("کشتی", "kashti", ObjectCategory.VEHICLES_STREET),
        "airplane" to LabelEntry("هواپیما", "havapeyma", ObjectCategory.VEHICLES_STREET),
        "tire" to LabelEntry("لاستیک", "lastik", ObjectCategory.VEHICLES_STREET),
        "wheel" to LabelEntry("چرخ", "charkh", ObjectCategory.VEHICLES_STREET),
        "traffic light" to LabelEntry("چراغ راهنما", "cheraghe rahnamayee", ObjectCategory.VEHICLES_STREET),
        "street light" to LabelEntry("چراغ خیابان", "cheraghe khiaban", ObjectCategory.VEHICLES_STREET),
        "road" to LabelEntry("خیابان", "khiaban", ObjectCategory.VEHICLES_STREET),
        "street" to LabelEntry("خیابان", "khiaban", ObjectCategory.VEHICLES_STREET),
        "asphalt" to LabelEntry("آسفالت", "asfalt", ObjectCategory.VEHICLES_STREET),
        "sidewalk" to LabelEntry("پیاده‌رو", "piadeh ro", ObjectCategory.VEHICLES_STREET),
        "crosswalk" to LabelEntry("خط عابر پیاده", "khatte aaber", ObjectCategory.VEHICLES_STREET),
        "highway" to LabelEntry("بزرگراه", "bozorgrah", ObjectCategory.VEHICLES_STREET),
        "parking" to LabelEntry("پارکینگ", "parking", ObjectCategory.VEHICLES_STREET),
        "parking meter" to LabelEntry("پارکومتر", "parkometr", ObjectCategory.VEHICLES_STREET),
        "fire hydrant" to LabelEntry("شیر آتش‌نشانی", "shire atash neshani", ObjectCategory.VEHICLES_STREET),
        "stop sign" to LabelEntry("تابلو ایست", "tablo eest", ObjectCategory.VEHICLES_STREET),
        "sign" to LabelEntry("تابلو", "tablo", ObjectCategory.VEHICLES_STREET),
        "traffic sign" to LabelEntry("تابلو راهنمایی", "tablo rahnamayee", ObjectCategory.VEHICLES_STREET),
        "helmet" to LabelEntry("کلاه ایمنی", "kolahe eemeni", ObjectCategory.VEHICLES_STREET),

        // --- FURNITURE_HOME ---
        "chair" to LabelEntry("صندلی", "sandali", ObjectCategory.FURNITURE_HOME),
        "armchair" to LabelEntry("مبل تک‌نفره", "moble tak nafareh", ObjectCategory.FURNITURE_HOME),
        "office chair" to LabelEntry("صندلی اداری", "sandali edari", ObjectCategory.FURNITURE_HOME),
        "stool" to LabelEntry("چهارپایه", "chahar payeh", ObjectCategory.FURNITURE_HOME),
        "bench" to LabelEntry("نیمکت", "neemkat", ObjectCategory.FURNITURE_HOME),
        "couch" to LabelEntry("مبل", "mobl", ObjectCategory.FURNITURE_HOME),
        "sofa" to LabelEntry("مبل", "mobl", ObjectCategory.FURNITURE_HOME),
        "table" to LabelEntry("میز", "meez", ObjectCategory.FURNITURE_HOME),
        "desk" to LabelEntry("میز کار", "meeze kaar", ObjectCategory.FURNITURE_HOME),
        "dining table" to LabelEntry("میز ناهارخوری", "meeze nahar khori", ObjectCategory.FURNITURE_HOME),
        "coffee table" to LabelEntry("میز جلو مبلی", "meeze jelo mobli", ObjectCategory.FURNITURE_HOME),
        "bed" to LabelEntry("تخت", "takht", ObjectCategory.FURNITURE_HOME),
        "mattress" to LabelEntry("تشک", "toshak", ObjectCategory.FURNITURE_HOME),
        "pillow" to LabelEntry("بالش", "baalesh", ObjectCategory.FURNITURE_HOME),
        "blanket" to LabelEntry("پتو", "patoo", ObjectCategory.FURNITURE_HOME),
        "furniture" to LabelEntry("مبلمان", "mobleman", ObjectCategory.FURNITURE_HOME),
        "door" to LabelEntry("در", "dar", ObjectCategory.FURNITURE_HOME),
        "door handle" to LabelEntry("دستگیره در", "dastgeereh dar", ObjectCategory.FURNITURE_HOME),
        "window" to LabelEntry("پنجره", "panjereh", ObjectCategory.FURNITURE_HOME),
        "curtain" to LabelEntry("پرده", "pardeh", ObjectCategory.FURNITURE_HOME),
        "stairs" to LabelEntry("پله", "pelleh", ObjectCategory.FURNITURE_HOME),
        "staircase" to LabelEntry("راه‌پله", "rah pelleh", ObjectCategory.FURNITURE_HOME),
        "handrail" to LabelEntry("نرده", "nardeh", ObjectCategory.FURNITURE_HOME),
        "cabinet" to LabelEntry("کمد", "komod", ObjectCategory.FURNITURE_HOME),
        "cupboard" to LabelEntry("کابینت", "kabinet", ObjectCategory.FURNITURE_HOME),
        "closet" to LabelEntry("کمد لباس", "komode lebas", ObjectCategory.FURNITURE_HOME),
        "wardrobe" to LabelEntry("کمد", "komod", ObjectCategory.FURNITURE_HOME),
        "drawer" to LabelEntry("کشو", "kesho", ObjectCategory.FURNITURE_HOME),
        "shelf" to LabelEntry("قفسه", "ghafaseh", ObjectCategory.FURNITURE_HOME),
        "bookcase" to LabelEntry("کتابخانه", "ketab khaneh", ObjectCategory.FURNITURE_HOME),
        "carpet" to LabelEntry("فرش", "farsh", ObjectCategory.FURNITURE_HOME),
        "rug" to LabelEntry("فرش", "farsh", ObjectCategory.FURNITURE_HOME),
        "lamp" to LabelEntry("چراغ", "cheragh", ObjectCategory.FURNITURE_HOME),
        "light" to LabelEntry("نور", "noor", ObjectCategory.FURNITURE_HOME),
        "chandelier" to LabelEntry("لوستر", "looster", ObjectCategory.FURNITURE_HOME),
        "mirror" to LabelEntry("آینه", "aayeneh", ObjectCategory.FURNITURE_HOME),
        "sink" to LabelEntry("روشویی", "rooshoyee", ObjectCategory.FURNITURE_HOME),
        "faucet" to LabelEntry("شیر آب", "shire aab", ObjectCategory.FURNITURE_HOME),
        "tap" to LabelEntry("شیر آب", "shire aab", ObjectCategory.FURNITURE_HOME),
        "toilet" to LabelEntry("توالت", "tooalet", ObjectCategory.FURNITURE_HOME),
        "bathtub" to LabelEntry("وان حمام", "vane hammam", ObjectCategory.FURNITURE_HOME),
        "shower" to LabelEntry("دوش حمام", "dooshe hammam", ObjectCategory.FURNITURE_HOME),
        "towel" to LabelEntry("حوله", "holeh", ObjectCategory.FURNITURE_HOME),
        "refrigerator" to LabelEntry("یخچال", "yakhchaal", ObjectCategory.FURNITURE_HOME),
        "fridge" to LabelEntry("یخچال", "yakhchaal", ObjectCategory.FURNITURE_HOME),
        "oven" to LabelEntry("فر", "fer", ObjectCategory.FURNITURE_HOME),
        "stove" to LabelEntry("اجاق گاز", "ojaghe gaaz", ObjectCategory.FURNITURE_HOME),
        "microwave" to LabelEntry("مایکروویو", "maykroveyv", ObjectCategory.FURNITURE_HOME),
        "toaster" to LabelEntry("توستر", "toster", ObjectCategory.FURNITURE_HOME),
        "washing machine" to LabelEntry("ماشین لباسشویی", "masheen lebasshooyee", ObjectCategory.FURNITURE_HOME),
        "fan" to LabelEntry("پنکه", "pankeh", ObjectCategory.FURNITURE_HOME),
        "heater" to LabelEntry("بخاری", "bokhari", ObjectCategory.FURNITURE_HOME),
        "air conditioner" to LabelEntry("کولر", "kooler", ObjectCategory.FURNITURE_HOME),
        "television" to LabelEntry("تلویزیون", "televizion", ObjectCategory.FURNITURE_HOME),
        "tv" to LabelEntry("تلویزیون", "televizion", ObjectCategory.FURNITURE_HOME),
        "monitor" to LabelEntry("مانیتور", "manitor", ObjectCategory.FURNITURE_HOME),
        "screen" to LabelEntry("صفحه‌نمایش", "safheh namayesh", ObjectCategory.FURNITURE_HOME),
        "trash can" to LabelEntry("سطل زباله", "satle zobaleh", ObjectCategory.FURNITURE_HOME),
        "waste container" to LabelEntry("سطل زباله", "satle zobaleh", ObjectCategory.FURNITURE_HOME),
        "vase" to LabelEntry("گلدان", "goldaan", ObjectCategory.FURNITURE_HOME),
        "clock" to LabelEntry("ساعت دیواری", "saa-at deevari", ObjectCategory.FURNITURE_HOME),

        // --- DAILY_PERSONAL ---
        "mobile phone" to LabelEntry("گوشی موبایل", "gooshee mobayl", ObjectCategory.DAILY_PERSONAL),
        "cell phone" to LabelEntry("گوشی موبایل", "gooshee mobayl", ObjectCategory.DAILY_PERSONAL),
        "smartphone" to LabelEntry("گوشی موبایل", "gooshee mobayl", ObjectCategory.DAILY_PERSONAL),
        "phone" to LabelEntry("تلفن", "telefon", ObjectCategory.DAILY_PERSONAL),
        "laptop" to LabelEntry("لپ‌تاپ", "lap top", ObjectCategory.DAILY_PERSONAL),
        "computer" to LabelEntry("کامپیوتر", "kampiooter", ObjectCategory.DAILY_PERSONAL),
        "keyboard" to LabelEntry("کیبورد", "keebord", ObjectCategory.DAILY_PERSONAL),
        "computer keyboard" to LabelEntry("کیبورد", "keebord", ObjectCategory.DAILY_PERSONAL),
        "mouse" to LabelEntry("ماوس", "moos", ObjectCategory.DAILY_PERSONAL),
        "computer mouse" to LabelEntry("ماوس", "moos", ObjectCategory.DAILY_PERSONAL),
        "tablet" to LabelEntry("تبلت", "tablet", ObjectCategory.DAILY_PERSONAL),
        "remote" to LabelEntry("کنترل", "kontrol", ObjectCategory.DAILY_PERSONAL),
        "remote control" to LabelEntry("کنترل", "kontrol", ObjectCategory.DAILY_PERSONAL),
        "headphones" to LabelEntry("هدفون", "hedfon", ObjectCategory.DAILY_PERSONAL),
        "earphones" to LabelEntry("هندزفری", "handzferee", ObjectCategory.DAILY_PERSONAL),
        "speaker" to LabelEntry("بلندگو", "bolandgoo", ObjectCategory.DAILY_PERSONAL),
        "camera" to LabelEntry("دوربین", "doorbeen", ObjectCategory.DAILY_PERSONAL),
        "charger" to LabelEntry("شارژر", "sharjer", ObjectCategory.DAILY_PERSONAL),
        "cable" to LabelEntry("کابل", "kabl", ObjectCategory.DAILY_PERSONAL),
        "glasses" to LabelEntry("عینک", "eynak", ObjectCategory.DAILY_PERSONAL),
        "eyewear" to LabelEntry("عینک", "eynak", ObjectCategory.DAILY_PERSONAL),
        "sunglasses" to LabelEntry("عینک آفتابی", "eynake aftabi", ObjectCategory.DAILY_PERSONAL),
        "watch" to LabelEntry("ساعت مچی", "saa-at mochi", ObjectCategory.DAILY_PERSONAL),
        "bag" to LabelEntry("کیف", "keef", ObjectCategory.DAILY_PERSONAL),
        "handbag" to LabelEntry("کیف دستی", "keefe dasti", ObjectCategory.DAILY_PERSONAL),
        "backpack" to LabelEntry("کوله‌پشتی", "kooleh poshti", ObjectCategory.DAILY_PERSONAL),
        "suitcase" to LabelEntry("چمدان", "chamedaan", ObjectCategory.DAILY_PERSONAL),
        "luggage" to LabelEntry("چمدان", "chamedaan", ObjectCategory.DAILY_PERSONAL),
        "wallet" to LabelEntry("کیف پول", "keefe pool", ObjectCategory.DAILY_PERSONAL),
        "purse" to LabelEntry("کیف پول", "keefe pool", ObjectCategory.DAILY_PERSONAL),
        "shoe" to LabelEntry("کفش", "kafsh", ObjectCategory.DAILY_PERSONAL),
        "shoes" to LabelEntry("کفش", "kafsh", ObjectCategory.DAILY_PERSONAL),
        "footwear" to LabelEntry("کفش", "kafsh", ObjectCategory.DAILY_PERSONAL),
        "sneakers" to LabelEntry("کتانی", "katani", ObjectCategory.DAILY_PERSONAL),
        "boot" to LabelEntry("پوتین", "pooteen", ObjectCategory.DAILY_PERSONAL),
        "sandal" to LabelEntry("صندل", "sandal", ObjectCategory.DAILY_PERSONAL),
        "sock" to LabelEntry("جوراب", "jooraab", ObjectCategory.DAILY_PERSONAL),
        "clothing" to LabelEntry("لباس", "lebas", ObjectCategory.DAILY_PERSONAL),
        "shirt" to LabelEntry("پیراهن", "peerahan", ObjectCategory.DAILY_PERSONAL),
        "t-shirt" to LabelEntry("تیشرت", "teeshert", ObjectCategory.DAILY_PERSONAL),
        "jacket" to LabelEntry("کاپشن", "kapshan", ObjectCategory.DAILY_PERSONAL),
        "coat" to LabelEntry("کت", "kot", ObjectCategory.DAILY_PERSONAL),
        "pants" to LabelEntry("شلوار", "shalvar", ObjectCategory.DAILY_PERSONAL),
        "jeans" to LabelEntry("شلوار جین", "shalvare jeen", ObjectCategory.DAILY_PERSONAL),
        "dress" to LabelEntry("لباس", "lebas", ObjectCategory.DAILY_PERSONAL),
        "tie" to LabelEntry("کراوات", "keravaat", ObjectCategory.DAILY_PERSONAL),
        "hat" to LabelEntry("کلاه", "kolah", ObjectCategory.DAILY_PERSONAL),
        "cap" to LabelEntry("کلاه", "kolah", ObjectCategory.DAILY_PERSONAL),
        "scarf" to LabelEntry("شال", "shaal", ObjectCategory.DAILY_PERSONAL),
        "glove" to LabelEntry("دستکش", "dastkesh", ObjectCategory.DAILY_PERSONAL),
        "belt" to LabelEntry("کمربند", "kamarband", ObjectCategory.DAILY_PERSONAL),
        "book" to LabelEntry("کتاب", "ketaab", ObjectCategory.DAILY_PERSONAL),
        "notebook" to LabelEntry("دفتر", "daftar", ObjectCategory.DAILY_PERSONAL),
        "paper" to LabelEntry("کاغذ", "kaghaz", ObjectCategory.DAILY_PERSONAL),
        "newspaper" to LabelEntry("روزنامه", "rooznameh", ObjectCategory.DAILY_PERSONAL),
        "magazine" to LabelEntry("مجله", "majalleh", ObjectCategory.DAILY_PERSONAL),
        "pen" to LabelEntry("خودکار", "khodkar", ObjectCategory.DAILY_PERSONAL),
        "pencil" to LabelEntry("مداد", "medaad", ObjectCategory.DAILY_PERSONAL),
        "scissors" to LabelEntry("قیچی", "gheychee", ObjectCategory.DAILY_PERSONAL),
        "key" to LabelEntry("کلید", "keleed", ObjectCategory.DAILY_PERSONAL),
        "lock" to LabelEntry("قفل", "ghofl", ObjectCategory.DAILY_PERSONAL),
        "umbrella" to LabelEntry("چتر", "chatr", ObjectCategory.DAILY_PERSONAL),
        "box" to LabelEntry("جعبه", "jaabeh", ObjectCategory.DAILY_PERSONAL),
        "cardboard box" to LabelEntry("کارتن", "karton", ObjectCategory.DAILY_PERSONAL),
        "tissue" to LabelEntry("دستمال کاغذی", "dastmaal kaghazi", ObjectCategory.DAILY_PERSONAL),
        "toothbrush" to LabelEntry("مسواک", "mesvaak", ObjectCategory.DAILY_PERSONAL),
        "hair drier" to LabelEntry("سشوار", "seshoo-aar", ObjectCategory.DAILY_PERSONAL),
        "soap" to LabelEntry("صابون", "saaboon", ObjectCategory.DAILY_PERSONAL),
        "medicine" to LabelEntry("دارو", "daaroo", ObjectCategory.DAILY_PERSONAL),
        "pill" to LabelEntry("قرص", "ghors", ObjectCategory.DAILY_PERSONAL),
        "banknote" to LabelEntry("اسکناس", "eskenaas", ObjectCategory.DAILY_PERSONAL),
        "money" to LabelEntry("پول", "pool", ObjectCategory.DAILY_PERSONAL),
        "cash" to LabelEntry("اسکناس", "eskenaas", ObjectCategory.DAILY_PERSONAL),
        "credit card" to LabelEntry("کارت بانکی", "karte banki", ObjectCategory.DAILY_PERSONAL),
        "toy" to LabelEntry("اسباب‌بازی", "asbaab bazi", ObjectCategory.DAILY_PERSONAL),
        "teddy bear" to LabelEntry("خرس عروسکی", "kherse aroosaki", ObjectCategory.DAILY_PERSONAL),
        "ball" to LabelEntry("توپ", "toop", ObjectCategory.DAILY_PERSONAL),
        "sports ball" to LabelEntry("توپ", "toop", ObjectCategory.DAILY_PERSONAL),
        "frisbee" to LabelEntry("فریزبی", "frizbee", ObjectCategory.DAILY_PERSONAL),
        "skis" to LabelEntry("چوب اسکی", "choobe eskee", ObjectCategory.DAILY_PERSONAL),
        "snowboard" to LabelEntry("اسنوبرد", "esnobord", ObjectCategory.DAILY_PERSONAL),
        "kite" to LabelEntry("بادبادک", "baad baadak", ObjectCategory.DAILY_PERSONAL),
        "baseball bat" to LabelEntry("چوب بیسبال", "choobe beysbaal", ObjectCategory.DAILY_PERSONAL),
        "baseball glove" to LabelEntry("دستکش بیسبال", "dastkeshe beysbaal", ObjectCategory.DAILY_PERSONAL),
        "skateboard" to LabelEntry("اسکیت‌برد", "eskeyt bord", ObjectCategory.DAILY_PERSONAL),
        "surfboard" to LabelEntry("تخته موج‌سواری", "takhteh moj savari", ObjectCategory.DAILY_PERSONAL),
        "tennis racket" to LabelEntry("راکت تنیس", "rakete tenis", ObjectCategory.DAILY_PERSONAL),

        // --- FOOD_KITCHEN ---
        "food" to LabelEntry("غذا", "ghazaa", ObjectCategory.FOOD_KITCHEN),
        "meal" to LabelEntry("غذا", "ghazaa", ObjectCategory.FOOD_KITCHEN),
        "dish" to LabelEntry("ظرف غذا", "zarfe ghaza", ObjectCategory.FOOD_KITCHEN),
        "bottle" to LabelEntry("بطری", "botri", ObjectCategory.FOOD_KITCHEN),
        "water bottle" to LabelEntry("بطری آب", "botri aab", ObjectCategory.FOOD_KITCHEN),
        "plastic bottle" to LabelEntry("بطری پلاستیکی", "botri plastiki", ObjectCategory.FOOD_KITCHEN),
        "cup" to LabelEntry("فنجان", "fenjaan", ObjectCategory.FOOD_KITCHEN),
        "mug" to LabelEntry("ماگ", "maag", ObjectCategory.FOOD_KITCHEN),
        "coffee cup" to LabelEntry("فنجان قهوه", "fenjaane ghahveh", ObjectCategory.FOOD_KITCHEN),
        "wine glass" to LabelEntry("گیلاس", "geelaas", ObjectCategory.FOOD_KITCHEN),
        "glass" to LabelEntry("لیوان", "leevan", ObjectCategory.FOOD_KITCHEN),
        "drinking glass" to LabelEntry("لیوان", "leevan", ObjectCategory.FOOD_KITCHEN),
        "tumbler" to LabelEntry("لیوان", "leevan", ObjectCategory.FOOD_KITCHEN),
        "plate" to LabelEntry("بشقاب", "boshghaab", ObjectCategory.FOOD_KITCHEN),
        "bowl" to LabelEntry("کاسه", "kaaseh", ObjectCategory.FOOD_KITCHEN),
        "spoon" to LabelEntry("قاشق", "ghaashogh", ObjectCategory.FOOD_KITCHEN),
        "fork" to LabelEntry("چنگال", "changaal", ObjectCategory.FOOD_KITCHEN),
        "knife" to LabelEntry("چاقو", "chaaghoo", ObjectCategory.FOOD_KITCHEN),
        "kitchen knife" to LabelEntry("چاقو آشپزخانه", "chaaghoo ashpaz khaneh", ObjectCategory.FOOD_KITCHEN),
        "tableware" to LabelEntry("ظرف", "zarf", ObjectCategory.FOOD_KITCHEN),
        "cutlery" to LabelEntry("قاشق و چنگال", "ghashogh o changal", ObjectCategory.FOOD_KITCHEN),
        "pot" to LabelEntry("قابلمه", "ghablameh", ObjectCategory.FOOD_KITCHEN),
        "pan" to LabelEntry("ماهیتابه", "mahitabeh", ObjectCategory.FOOD_KITCHEN),
        "kettle" to LabelEntry("کتری", "ketri", ObjectCategory.FOOD_KITCHEN),
        "teapot" to LabelEntry("قوری", "ghoori", ObjectCategory.FOOD_KITCHEN),
        "jar" to LabelEntry("شیشه مربا", "sheesheh morabba", ObjectCategory.FOOD_KITCHEN),
        "can" to LabelEntry("قوطی", "ghooti", ObjectCategory.FOOD_KITCHEN),
        "drink" to LabelEntry("نوشیدنی", "noosheedani", ObjectCategory.FOOD_KITCHEN),
        "beverage" to LabelEntry("نوشیدنی", "noosheedani", ObjectCategory.FOOD_KITCHEN),
        "water" to LabelEntry("آب", "aab", ObjectCategory.FOOD_KITCHEN),
        "tea" to LabelEntry("چای", "chay", ObjectCategory.FOOD_KITCHEN),
        "coffee" to LabelEntry("قهوه", "ghahveh", ObjectCategory.FOOD_KITCHEN),
        "juice" to LabelEntry("آبمیوه", "aab meeveh", ObjectCategory.FOOD_KITCHEN),
        "milk" to LabelEntry("شیر", "sheer", ObjectCategory.FOOD_KITCHEN),
        "bread" to LabelEntry("نان", "naan", ObjectCategory.FOOD_KITCHEN),
        "rice" to LabelEntry("برنج", "berenj", ObjectCategory.FOOD_KITCHEN),
        "meat" to LabelEntry("گوشت", "goosht", ObjectCategory.FOOD_KITCHEN),
        "chicken" to LabelEntry("مرغ", "morgh", ObjectCategory.FOOD_KITCHEN),
        "fish" to LabelEntry("ماهی", "maahi", ObjectCategory.FOOD_KITCHEN),
        "egg" to LabelEntry("تخم‌مرغ", "tokhm morgh", ObjectCategory.FOOD_KITCHEN),
        "cheese" to LabelEntry("پنیر", "paneer", ObjectCategory.FOOD_KITCHEN),
        "soup" to LabelEntry("سوپ", "soop", ObjectCategory.FOOD_KITCHEN),
        "salad" to LabelEntry("سالاد", "salaad", ObjectCategory.FOOD_KITCHEN),
        "sandwich" to LabelEntry("ساندویچ", "sandevich", ObjectCategory.FOOD_KITCHEN),
        "pizza" to LabelEntry("پیتزا", "peetza", ObjectCategory.FOOD_KITCHEN),
        "burger" to LabelEntry("همبرگر", "hamberger", ObjectCategory.FOOD_KITCHEN),
        "hot dog" to LabelEntry("هات‌داگ", "hat dog", ObjectCategory.FOOD_KITCHEN),
        "donut" to LabelEntry("دونات", "donat", ObjectCategory.FOOD_KITCHEN),
        "cake" to LabelEntry("کیک", "keyk", ObjectCategory.FOOD_KITCHEN),
        "cookie" to LabelEntry("بیسکویت", "biskooit", ObjectCategory.FOOD_KITCHEN),
        "chocolate" to LabelEntry("شکلات", "shokolat", ObjectCategory.FOOD_KITCHEN),
        "snack" to LabelEntry("خوراکی", "khoraki", ObjectCategory.FOOD_KITCHEN),
        "fruit" to LabelEntry("میوه", "meeveh", ObjectCategory.FOOD_KITCHEN),
        "apple" to LabelEntry("سیب", "seeb", ObjectCategory.FOOD_KITCHEN),
        "banana" to LabelEntry("موز", "mooz", ObjectCategory.FOOD_KITCHEN),
        "orange" to LabelEntry("پرتقال", "porteghaal", ObjectCategory.FOOD_KITCHEN),
        "broccoli" to LabelEntry("کلم بروکلی", "kalam brokoli", ObjectCategory.FOOD_KITCHEN),
        "carrot" to LabelEntry("هویج", "haveej", ObjectCategory.FOOD_KITCHEN),
        "tomato" to LabelEntry("گوجه‌فرنگی", "gojeh farangi", ObjectCategory.FOOD_KITCHEN),
        "cucumber" to LabelEntry("خیار", "khiyaar", ObjectCategory.FOOD_KITCHEN),
        "potato" to LabelEntry("سیب‌زمینی", "seeb zamini", ObjectCategory.FOOD_KITCHEN),
        "onion" to LabelEntry("پیاز", "piyaaz", ObjectCategory.FOOD_KITCHEN),
        "vegetable" to LabelEntry("سبزیجات", "sabzijaat", ObjectCategory.FOOD_KITCHEN),
        "lemon" to LabelEntry("لیمو", "leemoo", ObjectCategory.FOOD_KITCHEN),
        "grape" to LabelEntry("انگور", "angoor", ObjectCategory.FOOD_KITCHEN),
        "watermelon" to LabelEntry("هندوانه", "hendevaneh", ObjectCategory.FOOD_KITCHEN),
        "pomegranate" to LabelEntry("انار", "anaar", ObjectCategory.FOOD_KITCHEN),
        "nut" to LabelEntry("آجیل", "aajeel", ObjectCategory.FOOD_KITCHEN),

        // --- ANIMALS_PLANTS ---
        "dog" to LabelEntry("سگ", "sag", ObjectCategory.ANIMALS_PLANTS),
        "puppy" to LabelEntry("توله‌سگ", "tooleh sag", ObjectCategory.ANIMALS_PLANTS),
        "cat" to LabelEntry("گربه", "gorbeh", ObjectCategory.ANIMALS_PLANTS),
        "kitten" to LabelEntry("بچه‌گربه", "bacheh gorbeh", ObjectCategory.ANIMALS_PLANTS),
        "bird" to LabelEntry("پرنده", "parandeh", ObjectCategory.ANIMALS_PLANTS),
        "pigeon" to LabelEntry("کبوتر", "kabootar", ObjectCategory.ANIMALS_PLANTS),
        "sparrow" to LabelEntry("گنجشک", "gonjeshk", ObjectCategory.ANIMALS_PLANTS),
        "horse" to LabelEntry("اسب", "asb", ObjectCategory.ANIMALS_PLANTS),
        "cow" to LabelEntry("گاو", "gaav", ObjectCategory.ANIMALS_PLANTS),
        "sheep" to LabelEntry("گوسفند", "goosfand", ObjectCategory.ANIMALS_PLANTS),
        "elephant" to LabelEntry("فیل", "feel", ObjectCategory.ANIMALS_PLANTS),
        "bear" to LabelEntry("خرس", "khers", ObjectCategory.ANIMALS_PLANTS),
        "zebra" to LabelEntry("گورخر", "goorkhar", ObjectCategory.ANIMALS_PLANTS),
        "giraffe" to LabelEntry("زرافه", "zaraafeh", ObjectCategory.ANIMALS_PLANTS),
        "animal" to LabelEntry("حیوان", "heyvaan", ObjectCategory.ANIMALS_PLANTS),
        "pet" to LabelEntry("حیوان خانگی", "heyvane khanegi", ObjectCategory.ANIMALS_PLANTS),
        "insect" to LabelEntry("حشره", "hashareh", ObjectCategory.ANIMALS_PLANTS),
        "butterfly" to LabelEntry("پروانه", "parvaneh", ObjectCategory.ANIMALS_PLANTS),
        "tree" to LabelEntry("درخت", "derakht", ObjectCategory.ANIMALS_PLANTS),
        "plant" to LabelEntry("گیاه", "giaah", ObjectCategory.ANIMALS_PLANTS),
        "potted plant" to LabelEntry("گیاه گلدانی", "giaahe goldani", ObjectCategory.ANIMALS_PLANTS),
        "houseplant" to LabelEntry("گیاه آپارتمانی", "giaahe apartemani", ObjectCategory.ANIMALS_PLANTS),
        "flower" to LabelEntry("گل", "gol", ObjectCategory.ANIMALS_PLANTS),
        "rose" to LabelEntry("گل رز", "gole roz", ObjectCategory.ANIMALS_PLANTS),
        "leaf" to LabelEntry("برگ", "barg", ObjectCategory.ANIMALS_PLANTS),
        "grass" to LabelEntry("چمن", "chaman", ObjectCategory.ANIMALS_PLANTS),
        "lawn" to LabelEntry("چمن", "chaman", ObjectCategory.ANIMALS_PLANTS),
        "bush" to LabelEntry("بوته", "booteh", ObjectCategory.ANIMALS_PLANTS),
        "shrub" to LabelEntry("بوته", "booteh", ObjectCategory.ANIMALS_PLANTS),
        "branch" to LabelEntry("شاخه درخت", "shakheh derakht", ObjectCategory.ANIMALS_PLANTS),
        "wood" to LabelEntry("چوب", "choob", ObjectCategory.ANIMALS_PLANTS),
        "forest" to LabelEntry("جنگل", "jangal", ObjectCategory.ANIMALS_PLANTS),
        "park" to LabelEntry("پارک", "park", ObjectCategory.ANIMALS_PLANTS),
        "garden" to LabelEntry("باغچه", "baghcheh", ObjectCategory.ANIMALS_PLANTS),

        // --- BUILDINGS_PLACES ---
        "building" to LabelEntry("ساختمان", "sakhteman", ObjectCategory.BUILDINGS_PLACES),
        "house" to LabelEntry("خانه", "khaneh", ObjectCategory.BUILDINGS_PLACES),
        "home" to LabelEntry("خانه", "khaneh", ObjectCategory.BUILDINGS_PLACES),
        "apartment" to LabelEntry("آپارتمان", "aparteman", ObjectCategory.BUILDINGS_PLACES),
        "room" to LabelEntry("اتاق", "otagh", ObjectCategory.BUILDINGS_PLACES),
        "living room" to LabelEntry("اتاق نشیمن", "otaghe nesheeman", ObjectCategory.BUILDINGS_PLACES),
        "bedroom" to LabelEntry("اتاق خواب", "otaghe khaab", ObjectCategory.BUILDINGS_PLACES),
        "kitchen" to LabelEntry("آشپزخانه", "ashpaz khaneh", ObjectCategory.BUILDINGS_PLACES),
        "bathroom" to LabelEntry("حمام", "hammam", ObjectCategory.BUILDINGS_PLACES),
        "office" to LabelEntry("دفتر کار", "daftare kaar", ObjectCategory.BUILDINGS_PLACES),
        "shop" to LabelEntry("مغازه", "maghazeh", ObjectCategory.BUILDINGS_PLACES),
        "store" to LabelEntry("فروشگاه", "forooshgaah", ObjectCategory.BUILDINGS_PLACES),
        "restaurant" to LabelEntry("رستوران", "restooran", ObjectCategory.BUILDINGS_PLACES),
        "wall" to LabelEntry("دیوار", "deevaar", ObjectCategory.BUILDINGS_PLACES),
        "brick" to LabelEntry("آجر", "ajor", ObjectCategory.BUILDINGS_PLACES),
        "floor" to LabelEntry("کف زمین", "kafe zameen", ObjectCategory.BUILDINGS_PLACES),
        "tile" to LabelEntry("کاشی", "kaashi", ObjectCategory.BUILDINGS_PLACES),
        "ceiling" to LabelEntry("سقف", "saghf", ObjectCategory.BUILDINGS_PLACES),
        "roof" to LabelEntry("پشت‌بام", "poshte baam", ObjectCategory.BUILDINGS_PLACES),
        "fence" to LabelEntry("حصار", "hesaar", ObjectCategory.BUILDINGS_PLACES),
        "gate" to LabelEntry("دروازه", "darvazeh", ObjectCategory.BUILDINGS_PLACES),
        "bridge" to LabelEntry("پل", "pol", ObjectCategory.BUILDINGS_PLACES),
        "elevator" to LabelEntry("آسانسور", "asansor", ObjectCategory.BUILDINGS_PLACES),
        "escalator" to LabelEntry("پله‌برقی", "pelleh barghi", ObjectCategory.BUILDINGS_PLACES),
        "corridor" to LabelEntry("راهرو", "rahro", ObjectCategory.BUILDINGS_PLACES),
        "hallway" to LabelEntry("راهرو", "rahro", ObjectCategory.BUILDINGS_PLACES),
        "balcony" to LabelEntry("بالکن", "balkon", ObjectCategory.BUILDINGS_PLACES),
        "pole" to LabelEntry("تیر برق", "teere bargh", ObjectCategory.BUILDINGS_PLACES),
        "pillar" to LabelEntry("ستون", "sotoon", ObjectCategory.BUILDINGS_PLACES),
        "column" to LabelEntry("ستون", "sotoon", ObjectCategory.BUILDINGS_PLACES),
        "sky" to LabelEntry("آسمان", "aseman", ObjectCategory.BUILDINGS_PLACES),
        "cloud" to LabelEntry("ابر", "abr", ObjectCategory.BUILDINGS_PLACES),
        "waterway" to LabelEntry("جوی آب", "jooyeh aab", ObjectCategory.BUILDINGS_PLACES),
        "pool" to LabelEntry("استخر", "estakhr", ObjectCategory.BUILDINGS_PLACES),
        "fountain" to LabelEntry("آبنما", "aab nama", ObjectCategory.BUILDINGS_PLACES)
    )

    private val finglishByPersian: Map<String, String> by lazy {
        exactMap.values.associate { it.persianName to it.finglishName } + mapOf(
            "تجهیزات خانه" to "tajhizate khaneh",
            "وسیله الکترونیکی" to "vasileh elektroneeki",
            "پوشاک و وسایل" to "pooshak o vasayel",
            "خوراکی و ظرف" to "khoraki o zarf"
        )
    }

    private fun resolveLabel(rawLabel: String): LabelEntry? {
        val normalized = rawLabel.trim().lowercase(Locale.US)
        exactMap[normalized]?.let { return it }

        return when {
            normalized.contains("person") || normalized.contains("human") ||
                normalized.contains("face") || normalized.contains("crowd") ->
                LabelEntry("شخص", "shakhs", ObjectCategory.PEOPLE)

            normalized.contains("car") || normalized.contains("vehicle") ||
                normalized.contains("motor") || normalized.contains("bike") ||
                normalized.contains("bus") || normalized.contains("truck") ->
                LabelEntry("وسیله نقلیه", "vasileh naghlieh", ObjectCategory.VEHICLES_STREET)

            normalized.contains("road") || normalized.contains("street") ||
                normalized.contains("traffic") || normalized.contains("sidewalk") ->
                LabelEntry("خیابان", "khiaban", ObjectCategory.VEHICLES_STREET)

            normalized.contains("chair") || normalized.contains("seat") ->
                LabelEntry("صندلی", "sandali", ObjectCategory.FURNITURE_HOME)

            normalized.contains("table") || normalized.contains("desk") ->
                LabelEntry("میز", "meez", ObjectCategory.FURNITURE_HOME)

            normalized.contains("door") || normalized.contains("stair") ||
                normalized.contains("window") || normalized.contains("furniture") ->
                LabelEntry("تجهیزات خانه", "tajhizate khaneh", ObjectCategory.FURNITURE_HOME)

            normalized.contains("phone") || normalized.contains("laptop") ||
                normalized.contains("computer") || normalized.contains("electronic") ->
                LabelEntry("وسیله الکترونیکی", "vasileh elektroneeki", ObjectCategory.DAILY_PERSONAL)

            normalized.contains("bag") || normalized.contains("shoe") ||
                normalized.contains("cloth") || normalized.contains("shirt") ->
                LabelEntry("پوشاک و وسایل", "pooshak o vasayel", ObjectCategory.DAILY_PERSONAL)

            normalized.contains("food") || normalized.contains("fruit") ||
                normalized.contains("drink") || normalized.contains("dish") ||
                normalized.contains("bottle") || normalized.contains("cup") ->
                LabelEntry("خوراکی و ظرف", "khoraki o zarf", ObjectCategory.FOOD_KITCHEN)

            normalized.contains("dog") || normalized.contains("cat") ||
                normalized.contains("bird") || normalized.contains("animal") ->
                LabelEntry("حیوان", "heyvaan", ObjectCategory.ANIMALS_PLANTS)

            normalized.contains("tree") || normalized.contains("plant") ||
                normalized.contains("flower") || normalized.contains("grass") ->
                LabelEntry("گیاه", "giaah", ObjectCategory.ANIMALS_PLANTS)

            normalized.contains("build") || normalized.contains("house") ||
                normalized.contains("wall") || normalized.contains("room") ||
                normalized.contains("floor") ->
                LabelEntry("ساختمان و محیط", "sakhteman o moheet", ObjectCategory.BUILDINGS_PLACES)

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
     * Converts any Persian text (labels or status confirmations) to phonetic Finglish
     * so English TTS engines can pronounce Persian words naturally when Persian voice data is missing.
     */
    fun persianToFinglish(persianText: String): String {
        val trimmed = persianText.trim()
        if (trimmed.isEmpty()) return ""

        val phraseDictionary = mapOf(
            "تشخیص فعال شد" to "tashkhees fa-aal shod",
            "متوقف شد" to "motavaghef shod",
            "هیچ دسته‌ای فعال نیست" to "heech dasteh-ee fa-aal neest",
            "گویش صوتی فعال شد" to "gooyesh soti fa-aal shod",
            "تست سرعت گفتار دیدبان" to "teste sorate goftare deedban",
            "تنظیمات مدل به حالت پیش‌فرض بازگشت" to "tanzimate model be halate pishfarz bazgasht",
            "هشدار اولین تشخیص دوباره آماده شد" to "hoshdare avaleen tashkhees dobareh amadeh shod",
            "ذخیره خودکار عکس هنگام تشخیص فعال شد" to "zakhireh khodkare aks fa-aal shod",
            "عکس‌های ذخیره‌شده پاک شدند" to "akshaye zakhireh shodeh pak shodand",
            "فلش همیشه خاموش" to "felash hameesheh khamoosh",
            "فلش خودکار در تاریکی شدید" to "felash khodkar dar tareekee shadeed",
            "فلش همیشه روشن" to "felash hameesheh roshan",
            "موتور داخلی فارسی فعال شد" to "motore dakheli farsi fa-aal shod",
            "موتور گفتار سیستم اندروید انتخاب شد" to "motore goftare system android entekhab shod",
            "روشن نگه داشتن صفحه با حالت استندبای فعال شد" to "roshan negah dashtane safheh ba estandby fa-aal shod",
            "روشن نگه داشتن دائمی صفحه غیرفعال شد" to "roshan negah dashtane daemi safheh gheyrefaal shod"
        )
        phraseDictionary[trimmed]?.let { return it }

        // Handle comma-separated detected object lists cleanly via finglishByPersian lookup first
        if (trimmed.contains("،") || trimmed.contains(",")) {
            val parts = trimmed.split("،", ",").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.isNotEmpty() && parts.all { it in finglishByPersian }) {
                return parts.joinToString(", ") { finglishByPersian.getValue(it) }
            }
        }

        finglishByPersian[trimmed]?.let { return it }

        // Character-by-character phonetic Persian -> Finglish fallback
        val sb = StringBuilder(trimmed.length * 2)
        val chars = trimmed.toCharArray()
        for (i in chars.indices) {
            val c = chars[i]
            val atWordStart = i == 0 || chars[i - 1] == ' ' || chars[i - 1] == '\u200c'
            val mapped = when (c) {
                'آ' -> "aa"
                'ا', 'أ', 'إ' -> if (atWordStart) "a" else "aa"
                'ب' -> "b"
                'پ' -> "p"
                'ت', 'ط' -> "t"
                'ث', 'س', 'ص' -> "s"
                'ج' -> "j"
                'چ' -> "ch"
                'ح', 'ه' -> "h"
                'خ' -> "kh"
                'د' -> "d"
                'ذ', 'ز', 'ض', 'ظ' -> "z"
                'ر' -> "r"
                'ژ' -> "zh"
                'ش' -> "sh"
                'ع', 'ء' -> "a"
                'غ', 'ق' -> "gh"
                'ف' -> "f"
                'ک', 'ك' -> "k"
                'گ' -> "g"
                'ل' -> "l"
                'م' -> "m"
                'ن' -> "n"
                'و' -> if (atWordStart) "v" else "oo"
                'ی', 'ي', 'ئ' -> if (atWordStart) "y" else "ee"
                'ة' -> "eh"
                'ً', 'ٌ', 'ٍ', 'َ', 'ُ', 'ِ', 'ّ', 'ْ' -> ""
                '\u200c' -> " "
                '،' -> ", "
                '۰' -> "0"
                '۱' -> "1"
                '۲' -> "2"
                '۳' -> "3"
                '۴' -> "4"
                '۵' -> "5"
                '۶' -> "6"
                '۷' -> "7"
                '۸' -> "8"
                '۹' -> "9"
                else -> c.toString()
            }
            sb.append(mapped)
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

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
            .filter {
                it.first.startsWith(CustomObjectDatabase.CUSTOM_PREFIX) || it.second >= minConfidence
            }
            .sortedByDescending { it.second }

        for ((rawText, confidence) in sortedRaw) {
            val entry = if (rawText.startsWith(CustomObjectDatabase.CUSTOM_PREFIX)) {
                val customName = rawText.removePrefix(CustomObjectDatabase.CUSTOM_PREFIX).trim()
                if (customName.isBlank()) continue
                LabelEntry(
                    persianName = customName,
                    finglishName = persianToFinglish(customName),
                    category = ObjectCategory.CUSTOM
                )
            } else {
                resolveLabel(rawText) ?: continue
            }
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
     * Builds concise speech text containing only detected object names
     * ordered from clearest to weaker, e.g. "میز، صندلی، لیوان".
     * When [useFinglish] is true, emits phonetic Finglish words for English TTS engines.
     */
    fun buildSpeechText(
        items: List<RecognizedItem>,
        maxLabelsToSpeak: Int,
        useFinglish: Boolean = false
    ): String {
        if (items.isEmpty() || maxLabelsToSpeak <= 0) return ""
        val separator = if (useFinglish) ", " else "، "
        return items
            .take(maxLabelsToSpeak)
            .joinToString(separator = separator) { item ->
                if (useFinglish) {
                    finglishByPersian[item.labelFa] ?: persianToFinglish(item.labelFa)
                } else {
                    item.labelFa
                }
            }
    }
}
