package com.example.data

/**
 * 100% virtual human life & economy models for Virtual Man.
 * No real money, banking, or payment integrations exist anywhere in this module.
 */
enum class ShopCategory(val labelBn: String) {
  FOOD("খাবার"),
  SHIRT("শার্ট / পাঞ্জাবি"),
  PANT("প্যান্ট"),
  ACCESSORY("প্রয়োজনীয় জিনিস"),
  ROOM("রুমের জিনিস"),
  MEDICINE("ওষুধ"),
}

enum class DailyActivity(val labelBn: String, val isInterruptibleBusy: Boolean) {
  PLAYING_CRICKET("ভার্চুয়াল ক্রিকেট খেলছে", true),
  PLAYING_GUITAR("গিটারে পুরোনো বাংলা গান বাজাচ্ছে", true),
  SLEEPING("ঘুমাচ্ছে…", true),
  RESTING("বৃষ্টির দুপুরে বিশ্রাম নিচ্ছে", true),
  READING("বই পড়ছে", true),
  WORKING("কোডিং/কাজ করছে", false),
  CHILLING("চা খেয়ে আড্ডার মুডে আছে", false),
}

enum class WeatherType(val labelBn: String) {
  SUNNY("রোদেলা"),
  CLOUDY("মেঘলা আকাশ"),
  RAINY("টিপটিপ বৃষ্টি"),
  CLEAR_NIGHT("তারাভরা রাত"),
}

enum class HealthStatus(val labelBn: String) {
  HEALTHY("একদম সুস্থ"),
  TIRED("একটু ক্লান্ত"),
  COLD("হালকা সর্দি-জ্বর"),
  HEADACHE("মাথাব্যথা"),
}

data class VirtualShopItem(
  val id: String,
  val nameBn: String,
  val priceTaka: Int,
  val category: ShopCategory,
  val colorHex: Long,
  val secondaryColorHex: Long = 0xFFFFFFFF,
  val hungerRestore: Int = 0,
  val energyRestore: Int = 0,
  val descriptionBn: String,
  val styleTag: String = "casual",
)

data class VirtualJob(
  val id: String,
  val titleBn: String,
  val payTaka: Int,
  val energyCost: Int,
  val descriptionBn: String,
)

data class VirtualGoal(
  val id: String,
  val titleBn: String,
  val targetTaka: Int,
  val savedTaka: Int = 0,
  val completed: Boolean = false,
)

data class VirtualFriendUpdate(
  val id: String,
  val friendNameBn: String,
  val topicBn: String,
  val messageBn: String,
  val moodBn: String,
  val timestampMs: Long,
)

data class DiaryEntry(
  val id: String,
  val dateStr: String,
  val textBn: String,
  val weatherLabelBn: String,
  val doodleTag: String, // "tea", "rain", "cricket", "sleep", "shop", "angry", "goal"
  val timestampMs: Long,
)

data class LifeLogEntry(
  val id: String,
  val textBn: String,
  val timestampMs: Long,
  val amountDeltaTaka: Int = 0,
)

data class VirtualLifeState(
  val walletTaka: Int = 350,
  val hunger: Int = 72, // 0 = খুব খিদে পেয়েছে, 100 = পেট একদম ভরা
  val health: Int = 92, // 0..100
  val healthStatus: HealthStatus = HealthStatus.HEALTHY,
  val isSleeping: Boolean = false,
  val lampOn: Boolean = true,
  val currentActivity: DailyActivity = DailyActivity.PLAYING_CRICKET,
  val weather: WeatherType = WeatherType.RAINY,
  val angerLevel: Int = 0, // 0..3 (never swears/curses!)
  val annoyanceCount: Int = 0,
  val pendingRefusedJobId: String? = null,
  val pendingRefusalNoteBn: String? = null,
  val totalEarned: Int = 0,
  val totalSpent: Int = 0,
  val mealsEatenCount: Int = 0,
  val lastMealTimeMs: Long = System.currentTimeMillis() - (2L * 60L * 60L * 1000L),
  val lastMealNameBn: String = "দুধ চা আর বিস্কুট",
  val lastAutoSimMs: Long = System.currentTimeMillis(),
  val equippedShirtId: String = "shirt_white",
  val equippedPantId: String = "pant_grey",
  val equippedAccessoryId: String? = null,
  val ownedItemIds: Set<String> = setOf("shirt_white", "pant_grey", "room_bed"),
  val goal: VirtualGoal = VirtualGoal(
    id = "goal_guitar",
    titleBn = "নতুন অ্যাকোস্টিক গিটার",
    targetTaka = 800,
    savedTaka = 120,
  ),
  val friendUpdates: List<VirtualFriendUpdate> = defaultFriendUpdates(),
  val diaryEntries: List<DiaryEntry> = listOf(
    DiaryEntry(
      id = "diary_init",
      dateStr = "আজ",
      textBn = "আজ নতুন ভার্চুয়াল জীবন শুরু করলাম! জানালা দিয়ে টিপটিপ বৃষ্টি দেখছি আর চা বানাচ্ছি।",
      weatherLabelBn = "টিপটিপ বৃষ্টি",
      doodleTag = "rain",
      timestampMs = System.currentTimeMillis(),
    )
  ),
  val logs: List<LifeLogEntry> = listOf(
    LifeLogEntry(
      id = "init_life",
      textBn = "নতুন ভার্চুয়াল জীবন শুরু! পকেটে এখন ৳ ৩৫০ আছে।",
      timestampMs = System.currentTimeMillis(),
      amountDeltaTaka = 0,
    )
  ),
)

fun defaultFriendUpdates(): List<VirtualFriendUpdate> {
  val now = System.currentTimeMillis()
  return listOf(
    VirtualFriendUpdate(
      id = "fr_rafi",
      friendNameBn = "রাফি",
      topicBn = "ক্রিকেট তর্ক",
      messageBn = "রাফি বলছে সাকিব নাকি আজকাল আর ভালো ফর্মে নেই — আমি তো মানিনি, একদম তর্ক বেঁধে গেছে!",
      moodBn = "মজার তর্ক",
      timestampMs = now - 40L * 60_000L,
    ),
    VirtualFriendUpdate(
      id = "fr_tania",
      friendNameBn = "তানিয়া",
      topicBn = "বৃষ্টি আর গান",
      messageBn = "তানিয়া বৃষ্টির একটা ছবি পাঠিয়ে বলল পুরোনো বাংলা গান শুনতে — আমি বললাম আগে দুধ চা দাও!",
      moodBn = "হাসিখুশি",
      timestampMs = now - 95L * 60_000L,
    ),
    VirtualFriendUpdate(
      id = "fr_sakib",
      friendNameBn = "সাকিব",
      topicBn = "সকালের ঘুম",
      messageBn = "সাকিব সকাল ৬টায় জগিংয়ে ডেকেছিল, আমি সাফ বলে দিয়েছি সকাল ৯টার আগে পৃথিবী চিনি না!",
      moodBn = "আলসে মুড",
      timestampMs = now - 160L * 60_000L,
    ),
  )
}

object VirtualLifeCatalog {

  val foodItems: List<VirtualShopItem> = listOf(
    VirtualShopItem(
      id = "food_milk_tea",
      nameBn = "গরম দুধ চা",
      priceTaka = 15,
      category = ShopCategory.FOOD,
      colorHex = 0xFFB45309,
      hungerRestore = 12,
      energyRestore = 14,
      descriptionBn = "মন ভালো করার এক নম্বর ওষুধ!",
    ),
    VirtualShopItem(
      id = "food_paratha_egg",
      nameBn = "সকালের পরোটা-ডিম",
      priceTaka = 45,
      category = ShopCategory.FOOD,
      colorHex = 0xFFD97706,
      hungerRestore = 32,
      energyRestore = 18,
      descriptionBn = "সকালের নাস্তায় দারুণ জমে।",
    ),
    VirtualShopItem(
      id = "food_lunch_fish",
      nameBn = "দুপুরের ভাত-মাছ",
      priceTaka = 90,
      category = ShopCategory.FOOD,
      colorHex = 0xFF0F766E,
      hungerRestore = 52,
      energyRestore = 24,
      descriptionBn = "গরম ভাত, ডাল আর রুই মাছের ঝোল!",
    ),
    VirtualShopItem(
      id = "food_khichuri",
      nameBn = "বৃষ্টিভেজা খিচুড়ি-ডিম ভাজা",
      priceTaka = 110,
      category = ShopCategory.FOOD,
      colorHex = 0xFFCA8A04,
      hungerRestore = 58,
      energyRestore = 28,
      descriptionBn = "বৃষ্টির দিনে খিচুড়ি না হলে চলে না!",
    ),
    VirtualShopItem(
      id = "food_dinner_chicken",
      nameBn = "রাতের ভাত-মুরগি",
      priceTaka = 120,
      category = ShopCategory.FOOD,
      colorHex = 0xFFBE123C,
      hungerRestore = 62,
      energyRestore = 25,
      descriptionBn = "পেট ভরে খেয়ে আরামে ঘুম দেব।",
    ),
  )

  val medicineItems: List<VirtualShopItem> = listOf(
    VirtualShopItem(
      id = "med_ginger_tea",
      nameBn = "গরম আদা-পানি ও লেবু",
      priceTaka = 25,
      category = ShopCategory.MEDICINE,
      colorHex = 0xFF65A30D,
      energyRestore = 14,
      descriptionBn = "সর্দি-কাশি আর গলাব্যথায় আরাম দেয়।",
    ),
    VirtualShopItem(
      id = "med_fever_pill",
      nameBn = "জ্বর-মাথাব্যথার ওষুধ",
      priceTaka = 60,
      category = ShopCategory.MEDICINE,
      colorHex = 0xFF0EA5E9,
      energyRestore = 22,
      descriptionBn = "দ্রুত সুস্থ হয়ে উঠতে ভার্চুয়াল ওষুধ।",
    ),
  )

  val shirtItems: List<VirtualShopItem> = listOf(
    VirtualShopItem(
      id = "shirt_white",
      nameBn = "সাদা টি-শার্ট",
      priceTaka = 0,
      category = ShopCategory.SHIRT,
      colorHex = 0xFFF1F5F9,
      secondaryColorHex = 0xFFCBD5E1,
      descriptionBn = "আমার সাধারণ প্রতিদিনের টি-শার্ট।",
      styleTag = "tee",
    ),
    VirtualShopItem(
      id = "shirt_blue_check",
      nameBn = "নীল চেক শার্ট",
      priceTaka = 260,
      category = ShopCategory.SHIRT,
      colorHex = 0xFF2563EB,
      secondaryColorHex = 0xFF93C5FD,
      descriptionBn = "আড্ডায় যাওয়ার জন্য স্মার্ট লুক।",
      styleTag = "check",
    ),
    VirtualShopItem(
      id = "shirt_yellow_rain",
      nameBn = "হলুদ বর্ষার শার্ট",
      priceTaka = 320,
      category = ShopCategory.SHIRT,
      colorHex = 0xFFEAB308,
      secondaryColorHex = 0xFFFEF08A,
      descriptionBn = "বৃষ্টিতে পরলে মনটাও ঝলমলে লাগে!",
      styleTag = "collar",
    ),
    VirtualShopItem(
      id = "shirt_teal_panjabi",
      nameBn = "টিল পাঞ্জাবি",
      priceTaka = 380,
      category = ShopCategory.SHIRT,
      colorHex = 0xFF0D9488,
      secondaryColorHex = 0xFF99F6E4,
      descriptionBn = "উৎসব আর শুক্রবারের জন্য সেরা!",
      styleTag = "panjabi",
    ),
    VirtualShopItem(
      id = "shirt_black_hoodie",
      nameBn = "কালো হুডি",
      priceTaka = 450,
      category = ShopCategory.SHIRT,
      colorHex = 0xFF1E293B,
      secondaryColorHex = 0xFF475569,
      descriptionBn = "রাতে কোডিং আর গান শোনার স্টাইল।",
      styleTag = "hoodie",
    ),
  )

  val pantItems: List<VirtualShopItem> = listOf(
    VirtualShopItem(
      id = "pant_grey",
      nameBn = "ছাই জিন্স",
      priceTaka = 0,
      category = ShopCategory.PANT,
      colorHex = 0xFF64748B,
      secondaryColorHex = 0xFF475569,
      descriptionBn = "আমার পুরোনো আরামদায়ক জিন্স।",
    ),
    VirtualShopItem(
      id = "pant_trouser",
      nameBn = "আরামদায়ক ট্রাউজার",
      priceTaka = 220,
      category = ShopCategory.PANT,
      colorHex = 0xFF334155,
      secondaryColorHex = 0xFF94A3B8,
      descriptionBn = "বাসায় বসে আড্ডা দেওয়ার জন্য পারফেক্ট।",
    ),
    VirtualShopItem(
      id = "pant_formal_black",
      nameBn = "কালো ফরমাল প্যান্ট",
      priceTaka = 280,
      category = ShopCategory.PANT,
      colorHex = 0xFF0F172A,
      secondaryColorHex = 0xFF334155,
      descriptionBn = "কাজ আর মিটিংয়ের জন্য একদম ফিট।",
    ),
    VirtualShopItem(
      id = "pant_khaki",
      nameBn = "খাকি চিনোস",
      priceTaka = 310,
      category = ShopCategory.PANT,
      colorHex = 0xFFA16207,
      secondaryColorHex = 0xFF713F12,
      descriptionBn = "পাঞ্জাবি আর শার্ট দুটোর সাথেই দারুণ মানায়।",
    ),
  )

  val accessoryItems: List<VirtualShopItem> = listOf(
    VirtualShopItem(
      id = "acc_tea_cup",
      nameBn = "নিজের চা-কাপ",
      priceTaka = 140,
      category = ShopCategory.ACCESSORY,
      colorHex = 0xFFFB923C,
      secondaryColorHex = 0xFFFFEDD5,
      descriptionBn = "হাতে সবসময় গরম দুধ চা থাকবে!",
    ),
    VirtualShopItem(
      id = "acc_umbrella",
      nameBn = "রঙিন ছাতা",
      priceTaka = 160,
      category = ShopCategory.ACCESSORY,
      colorHex = 0xFF0EA5E9,
      secondaryColorHex = 0xFF0369A1,
      descriptionBn = "বৃষ্টিতে ভিজব না, আবার রোদও লাগবে না!",
    ),
    VirtualShopItem(
      id = "acc_cricket_cap",
      nameBn = "ক্রিকেট ক্যাপ",
      priceTaka = 190,
      category = ShopCategory.ACCESSORY,
      colorHex = 0xFF16A34A,
      secondaryColorHex = 0xFFDC2626,
      descriptionBn = "বাংলাদেশ ম্যাচের দিন পরব!",
    ),
    VirtualShopItem(
      id = "acc_sunglasses",
      nameBn = "কালো সানগ্লাস",
      priceTaka = 200,
      category = ShopCategory.ACCESSORY,
      colorHex = 0xFF111827,
      secondaryColorHex = 0xFF38BDF8,
      descriptionBn = "ভাব নয়, রোদ থেকে চোখ বাঁচানোর জন্য!",
    ),
    VirtualShopItem(
      id = "acc_headphones",
      nameBn = "গানের হেডফোন",
      priceTaka = 350,
      category = ShopCategory.ACCESSORY,
      colorHex = 0xFF7C3AED,
      secondaryColorHex = 0xFFC4B5FD,
      descriptionBn = "পুরোনো বাংলা গান শোনার সেরা সঙ্গী।",
    ),
  )

  val roomItems: List<VirtualShopItem> = listOf(
    VirtualShopItem(
      id = "room_bed",
      nameBn = "আরামদায়ক বিছানা",
      priceTaka = 0,
      category = ShopCategory.ROOM,
      colorHex = 0xFF0F766E,
      secondaryColorHex = 0xFFCCFBF1,
      descriptionBn = "রাতে ঘুমানোর জন্য আমার নিজের খাট।",
    ),
    VirtualShopItem(
      id = "room_kettle",
      nameBn = "চায়ের কেটলি ও টেবিল",
      priceTaka = 180,
      category = ShopCategory.ROOM,
      colorHex = 0xFFB45309,
      secondaryColorHex = 0xFFFEF3C7,
      descriptionBn = "রুমেই গরম দুধ চা বানানোর সেটআপ!",
    ),
    VirtualShopItem(
      id = "room_fan",
      nameBn = "সিলিং ফ্যান",
      priceTaka = 260,
      category = ShopCategory.ROOM,
      colorHex = 0xFF475569,
      secondaryColorHex = 0xFFCBD5E1,
      descriptionBn = "গরমের দিনে ঠাণ্ডা বাতাস!",
    ),
    VirtualShopItem(
      id = "room_desk",
      nameBn = "কোডিং ও পড়ার টেবিল",
      priceTaka = 320,
      category = ShopCategory.ROOM,
      colorHex = 0xFF92400E,
      secondaryColorHex = 0xFFFDE68A,
      descriptionBn = "কাজ আর পড়াশোনার গোছানো ডেস্ক।",
    ),
    VirtualShopItem(
      id = "room_bookshelf",
      nameBn = "ছোট বইয়ের তাক",
      priceTaka = 340,
      category = ShopCategory.ROOM,
      colorHex = 0xFF78350F,
      secondaryColorHex = 0xFF2DD4BF,
      descriptionBn = "হুমায়ূন, রবীন্দ্রনাথ আর কোডিংয়ের বই!",
    ),
    VirtualShopItem(
      id = "room_guitar",
      nameBn = "রুমের গিটার",
      priceTaka = 480,
      category = ShopCategory.ROOM,
      colorHex = 0xFFD97706,
      secondaryColorHex = 0xFF451A03,
      descriptionBn = "বৃষ্টির রাতে গিটারে পুরোনো গান!",
    ),
  )

  val upcomingGoals: List<Pair<String, Int>> = listOf(
    "নতুন অ্যাকোস্টিক গিটার" to 800,
    "রুমের জন্য বড় বইয়ের তাক" to 650,
    "বর্ষা স্পেশাল কক্সবাজার ভার্চুয়াল ট্যুর" to 1200,
    "স্টুডিও মাইক্রোফোন সেট" to 950,
  )

  val allItems: List<VirtualShopItem> =
    foodItems + medicineItems + shirtItems + pantItems + accessoryItems + roomItems

  val jobs: List<VirtualJob> = listOf(
    VirtualJob(
      id = "job_song",
      titleBn = "বাংলা গান লেখা",
      payTaka = 120,
      energyCost = 10,
      descriptionBn = "মন ছুঁয়ে যাওয়া দুই লাইন গানের কথা লিখে আয়।",
    ),
    VirtualJob(
      id = "job_cricket",
      titleBn = "ক্রিকেট বিশ্লেষণ",
      payTaka = 140,
      energyCost = 12,
      descriptionBn = "পিচ রিপোর্ট আর ম্যাচ প্রেডিকশন লিখে আয়।",
    ),
    VirtualJob(
      id = "job_tuition",
      titleBn = "টিউশনি পড়ানো",
      payTaka = 160,
      energyCost = 16,
      descriptionBn = "ভার্চুয়াল ছোট ভাইবোনদের অঙ্ক-বিজ্ঞান পড়ানো।",
    ),
    VirtualJob(
      id = "job_coding",
      titleBn = "কোডিং প্রজেক্ট",
      payTaka = 180,
      energyCost = 18,
      descriptionBn = "কোটলিন আর অ্যাপ বানিয়ে ফ্রিল্যান্সিং আয়।",
    ),
    VirtualJob(
      id = "job_design",
      titleBn = "গ্রাফিক ডিজাইন",
      payTaka = 200,
      energyCost = 20,
      descriptionBn = "দারুণ পোস্টার আর লোগো বানিয়ে আয়।",
    ),
  )

  fun findItem(id: String?): VirtualShopItem? = id?.let { target -> allItems.firstOrNull { it.id == target } }
  fun findJob(id: String?): VirtualJob? = id?.let { target -> jobs.firstOrNull { it.id == target } }
  fun defaultShirt(): VirtualShopItem = shirtItems.first()
  fun defaultPant(): VirtualShopItem = pantItems.first()
}
