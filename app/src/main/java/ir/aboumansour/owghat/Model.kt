package ir.aboumansour.owghat

data class City(
    val id: String, val name: String, val province: String, val country: String,
    val lat: Double, val lon: Double, val tz: Double, val capital: Boolean = false,
) {
    /** کلید جستجو: نام نرمال‌شده */
    val key: String by lazy { normFa(name) }
}

data class Province(val name: String, val country: String, val cities: List<City>) {
    val key: String by lazy { normFa(name) }
}

const val IRAN = "ایران"
const val AFG = "افغانستان"

/** یکسان‌سازی حروف عربی/فارسی، حذف فاصله و نیم‌فاصله برای جستجو */
fun normFa(s: String): String {
    val sb = StringBuilder(s.length)
    for (ch in s) {
        when (ch) {
            'ي', 'ى', 'ئ' -> sb.append('ی')
            'ك' -> sb.append('ک')
            'ۀ', 'ة' -> sb.append('ه')
            'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
            'ؤ' -> sb.append('و')
            ' ', '\u200c', '\u200d', '\u00a0', '-', '_', '(', ')', '.', 'ـ' -> {}
            else -> if (ch.code !in 0x064B..0x065F && ch.code != 0x0670) sb.append(ch)
        }
    }
    return sb.toString()
}

/** فهرست شهرها از assets/cities.tsv (شناسه، نام، استان، کشور ۰/۱، عرض، طول، منطقه زمانی، مرکز استان) */
object CityDb {
    @Volatile var all: List<City> = emptyList()
        private set
    @Volatile private var byId: Map<String, City> = emptyMap()

    @Synchronized
    fun load(ctx: android.content.Context) {
        if (all.isNotEmpty()) return
        val out = ArrayList<City>(1500)
        ctx.assets.open("cities.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
            for (ln in lines) {
                val f = ln.split('\t'); if (f.size < 8) continue
                out += City(
                    id = f[0], name = f[1], province = f[2], country = if (f[3] == "1") AFG else IRAN,
                    lat = f[4].toDouble(), lon = f[5].toDouble(), tz = f[6].toDouble(), capital = f[7] == "1",
                )
            }
        }
        byId = out.associateBy { it.id }
        all = out
    }

    fun get(id: String?): City? = if (id == null) null else byId[id]
}

val ALL_CITIES: List<City> get() = CityDb.all

fun cityById(id: String?): City? = CityDb.get(id)

private const val FA_ALPHA = "آابپتثجچحخدذرزژسشصضطظعغفقکگلمنوهی"

fun faCompare(a: String, b: String): Int {
    fun rank(c: Char): Int { val i = FA_ALPHA.indexOf(c); return if (i < 0) 1000 + c.code else i }
    for (i in 0 until minOf(a.length, b.length)) {
        val r = rank(a[i]) - rank(b[i]); if (r != 0) return r
    }
    return a.length - b.length
}

/** استان‌های ایران به ترتیب الفبا و سپس ولایات افغانستان؛ در هر استان، مرکز استان اول و سپس به ترتیب الفبا */
val PROVINCES: List<Province> by lazy {
    ALL_CITIES.groupBy { it.province }
        .map { (p, cs) ->
            Province(p, cs.first().country, cs.sortedWith { a, b ->
                if (a.capital != b.capital) (if (a.capital) -1 else 1) else faCompare(a.name, b.name)
            })
        }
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
