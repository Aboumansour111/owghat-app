package ir.aboumansour.owghat

data class City(
    val id: String, val name: String, val province: String, val country: String,
    val lat: Double, val lon: Double, val tz: Double,
)

data class Province(val name: String, val country: String, val cities: List<City>)

const val IRAN = "ایران"
const val AFG = "افغانستان"

val ALL_CITIES = listOf(
    City("arak", "اراک", "مرکزی", IRAN, 34.0873496, 49.7022387, 3.5),
    City("ardabil", "اردبیل", "اردبیل", IRAN, 38.24317569999999, 48.2976116, 3.5),
    City("urmia", "ارومیه", "آذربایجان غربی", IRAN, 37.5498061, 45.0786282, 3.5),
    City("isfahan", "اصفهان", "اصفهان", IRAN, 32.6538966, 51.66596560000001, 3.5),
    City("ahvaz", "اهواز", "خوزستان", IRAN, 31.3183272, 48.6706187, 3.5),
    City("ilam", "ایلام", "ایلام", IRAN, 33.6349736, 46.415281, 3.5),
    City("bojnurd", "بجنورد", "خراسان شمالی", IRAN, 37.4744863, 57.3233079, 3.5),
    City("bandarabbas", "بندرعباس", "هرمزگان", IRAN, 27.1962543, 56.2883647, 3.5),
    City("bushehr", "بوشهر", "بوشهر", IRAN, 28.9144913, 50.8279019, 3.5),
    City("birjand", "بیرجند", "خراسان جنوبی", IRAN, 32.8733165, 59.2162938, 3.5),
    City("tabriz", "تبریز", "آذربایجان شرقی", IRAN, 38.0791831, 46.2886732, 3.5),
    City("tehran", "تهران", "تهران", IRAN, 35.7218583, 51.3346954, 3.5),
    City("khorramabad", "خرم‌آباد", "لرستان", IRAN, 33.4646833, 48.33896439999999, 3.5),
    City("rasht", "رشت", "گیلان", IRAN, 37.2712671, 49.5920736, 3.5),
    City("zahedan", "زاهدان", "سیستان و بلوچستان", IRAN, 29.4893049, 60.8639982, 3.5),
    City("zanjan", "زنجان", "زنجان", IRAN, 36.6830045, 48.5087209, 3.5),
    City("sari", "ساری", "مازندران", IRAN, 36.5658729, 53.0586328, 3.5),
    City("semnan", "سمنان", "سمنان", IRAN, 35.5767039, 53.3949167, 3.5),
    City("sanandaj", "سنندج", "کردستان", IRAN, 35.3118606, 46.9963942, 3.5),
    City("shahrekord", "شهرکرد", "چهارمحال و بختیاری", IRAN, 32.3274483, 50.8649748, 3.5),
    City("shiraz", "شیراز", "فارس", IRAN, 29.5926119, 52.5835646, 3.5),
    City("qazvin", "قزوین", "قزوین", IRAN, 36.2795045, 50.0045669, 3.5),
    City("qom", "قم", "قم", IRAN, 34.6415764, 50.8746035, 3.5),
    City("karaj", "کرج", "البرز", IRAN, 35.8438581, 50.97149950000001, 3.5),
    City("kerman", "کرمان", "کرمان", IRAN, 30.2839379, 57.0833628, 3.5),
    City("kermanshah", "کرمانشاه", "کرمانشاه", IRAN, 34.3276924, 47.0777685, 3.5),
    City("gorgan", "گرگان", "گلستان", IRAN, 36.8418265, 54.4333563, 3.5),
    City("mashhad", "مشهد", "خراسان رضوی", IRAN, 36.2972006, 59.60669, 3.5),
    City("hamedan", "همدان", "همدان", IRAN, 34.7983275, 48.5148102, 3.5),
    City("yasuj", "یاسوج", "کهگیلویه و بویراحمد", IRAN, 30.6637542, 51.594851, 3.5),
    City("yazd", "یزد", "یزد", IRAN, 31.8974232, 54.3568562, 3.5),
    City("shushtar", "شوشتر", "خوزستان", IRAN, 32.0465314, 48.8550226, 3.5),
    City("garmsar", "گرمسار", "سمنان", IRAN, 35.2207116, 52.3390856, 3.5),
    City("azadshahr", "آزادشهر", "گلستان", IRAN, 37.08719440000001, 55.1738513, 3.5),
    City("torbatheydarieh", "تربت حیدریه", "خراسان رضوی", IRAN, 35.2874996, 59.22154759999999, 3.5),
    City("chenaran", "چناران", "خراسان رضوی", IRAN, 36.6380511, 59.1183681, 3.5),
    City("damghan", "دامغان", "سمنان", IRAN, 36.1629254, 54.33398030000001, 3.5),
    City("dezful", "دزفول", "خوزستان", IRAN, 32.3839747, 48.399618, 3.5),
    City("sabzevar", "سبزوار", "خراسان رضوی", IRAN, 36.2151823, 57.6678228, 3.5),
    City("shahrud", "شاهرود", "سمنان", IRAN, 36.4182558, 54.9691735, 3.5),
    City("golbahar", "گلبهار", "خراسان رضوی", IRAN, 36.5723656, 59.1928117, 3.5),
    City("mahshahr", "ماهشهر", "خوزستان", IRAN, 30.5549969, 49.187884, 3.5),
    City("malayer", "ملایر", "همدان", IRAN, 34.3031914, 48.8139903, 3.5),
    City("mianrud", "میانرود", "مازندران", IRAN, 36.513413, 52.4708823, 3.5),
    City("bamyan", "بامیان", "ولایت بامیان", AFG, 34.806916, 67.8222566, 4.5),
    City("ghazni", "غزنی", "ولایت غزنی", AFG, 33.5471303, 68.4221352, 4.5),
    City("kabul", "کابل", "ولایت کابل", AFG, 34.5553494, 69.207486, 4.5),
    City("herat", "هرات", "ولایت هرات", AFG, 34.352865, 62.20402869999999, 4.5)
)

fun cityById(id: String?): City? = ALL_CITIES.firstOrNull { it.id == id }

private const val FA_ALPHA = "آابپتثجچحخدذرزژسشصضطظعغفقکگلمنوهی"

fun faCompare(a: String, b: String): Int {
    fun rank(c: Char): Int { val i = FA_ALPHA.indexOf(c); return if (i < 0) 1000 + c.code else i }
    for (i in 0 until minOf(a.length, b.length)) {
        val r = rank(a[i]) - rank(b[i]); if (r != 0) return r
    }
    return a.length - b.length
}

/** استان‌های ایران به ترتیب الفبا و سپس ولایات افغانستان */
val PROVINCES: List<Province> by lazy {
    ALL_CITIES.groupBy { it.province }
        .map { (p, cs) -> Province(p, cs.first().country, cs.sortedWith { a, b -> faCompare(a.name, b.name) }) }
        .sortedWith { a, b ->
            if (a.country != b.country) (if (a.country == IRAN) -1 else 1) else faCompare(a.name, b.name)
        }
}

val PRAYER_KEYS = listOf("imsak", "fajr", "sunrise", "dhuhr", "aasr", "maghrib", "preferrableMaghrib", "midnight")
val PRAYER_NAMES = listOf("امساک", "اذان صبح", "طلوع آفتاب", "اذان ظهر", "اذان عصر", "غروب خورشید", "اذان مغرب", "نیمه‌شب شرعی")

const val DAY_MS = 86_400_000L

/** کلید روز: yyyy-MM-dd ، مقدار: ۸ زمان به ترتیب PRAYER_KEYS */
class CityData(val cityId: String, val updatedAt: Long, val days: Map<String, List<String>>) {
    val lastKey: String? get() = days.keys.maxOrNull()
    val lastEpoch: Long? get() = lastKey?.let { keyToEpoch(it) }
}

data class Moment(val idx: Int, val at: Long)

fun p2(n: Int) = if (n < 10) "0$n" else n.toString()

fun dayKey(ed: Long): String { val g = epochToG(ed); return "${g.y}-${p2(g.m)}-${p2(g.d)}" }

fun keyToEpoch(k: String): Long { val p = k.split('-'); return gToEpoch(p[0].toInt(), p[1].toInt(), p[2].toInt()) }

fun parseHM(s: String): Int? {
    val p = s.trim().split(':'); if (p.size < 2) return null
    val h = p[0].trim().toIntOrNull() ?: return null
    val m = p[1].trim().take(2).toIntOrNull() ?: return null
    return h * 60 + m
}

/** «اکنون» به وقت محلی شهر (میلی‌ثانیه از مبدأ، با افست ثابت شهر) */
fun localNow(tz: Double): Long = System.currentTimeMillis() + (tz * 3_600_000).toLong()

fun epochDayOf(localMs: Long): Long = Math.floorDiv(localMs, DAY_MS)

fun momentsOf(data: CityData?, ed: Long): List<Moment> {
    val t = data?.days?.get(dayKey(ed)) ?: return emptyList()
    return t.mapIndexedNotNull { i, s ->
        val mins = parseHM(s) ?: return@mapIndexedNotNull null
        var at = ed * DAY_MS + mins * 60_000L
        if (i == 7 && mins < 720) at += DAY_MS
        Moment(i, at)
    }
}

fun aroundMoments(data: CityData?, now: Long): List<Moment> {
    val ed = epochDayOf(now)
    return (momentsOf(data, ed - 1) + momentsOf(data, ed) + momentsOf(data, ed + 1)).sortedBy { it.at }
}

fun fmtHM(s: String?): String = s?.trim()?.take(5)?.let { fa(it) } ?: "—"

fun fmtCountdown(ms: Long): String {
    val t = (ms.coerceAtLeast(0) / 1000)
    return fa("${p2((t / 3600).toInt())}:${p2(((t / 60) % 60).toInt())}:${p2((t % 60).toInt())}")
}
