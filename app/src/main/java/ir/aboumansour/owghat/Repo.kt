package ir.aboumansour.owghat

import android.content.Context
import android.content.SharedPreferences
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

object Store {
    private lateinit var dir: File
    lateinit var prefs: SharedPreferences

    fun init(ctx: Context) {
        dir = File(ctx.filesDir, "owghat").apply { mkdirs() }
        prefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }

    fun loadCity(id: String): CityData? = try {
        val f = File(dir, "times_$id.json")
        if (!f.exists()) null else {
            val o = JSONObject(f.readText())
            val d = o.getJSONObject("days")
            val map = HashMap<String, List<String>>()
            for (k in d.keys()) {
                val a = d.getJSONArray(k)
                map[k] = List(a.length()) { a.getString(it) }
            }
            CityData(id, o.optLong("updatedAt"), map)
        }
    } catch (_: Exception) { null }

    fun saveCity(data: CityData) {
        val d = JSONObject()
        for ((k, v) in data.days) d.put(k, JSONArray(v))
        val o = JSONObject().put("cityId", data.cityId).put("updatedAt", data.updatedAt).put("days", d)
        val tmp = File(dir, "times_${data.cityId}.json.tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(File(dir, "times_${data.cityId}.json"))
    }

    fun deleteCity(id: String) { File(dir, "times_$id.json").delete() }
}

object Api {
    private const val BASE = "https://www.praytime-almahdyoon.com/api/public/prayertimes"

    private fun get(path: String, params: Map<String, String>, readTimeout: Int, attempts: Int): String {
        var last: Exception? = null
        val q = params.entries.joinToString("&") { it.key + "=" + URLEncoder.encode(it.value, "UTF-8") }
        for (i in 0 until attempts) {
            try {
                val c = URL("$BASE/$path?$q").openConnection() as HttpURLConnection
                c.connectTimeout = 15_000
                c.readTimeout = readTimeout
                c.setRequestProperty("User-Agent", "Mozilla/5.0")
                c.setRequestProperty("Accept", "application/json, text/plain, */*")
                c.setRequestProperty("Referer", "https://www.praytime-almahdyoon.com/")
                c.setRequestProperty("Origin", "https://www.praytime-almahdyoon.com")
                try {
                    val code = c.responseCode
                    if (code == 200) return c.inputStream.bufferedReader().use { it.readText() }
                    last = IOException("HTTP $code")
                } finally { c.disconnect() }
            } catch (e: Exception) { last = e }
            Thread.sleep(700L * (i + 1))
        }
        throw last ?: IOException("network")
    }

    private fun common(c: City) = mapOf(
        "latitude" to c.lat.toString(), "longitude" to c.lon.toString(),
        "timezone" to c.tz.toString(), "languageCode" to "en",
    )

    private fun parseDay(o: JSONObject): List<String>? {
        val out = ArrayList<String>(8)
        for (k in PRAYER_KEYS) {
            if (!o.has(k) || o.isNull(k)) return null
            out += o.get(k).toString()
        }
        return out
    }

    private fun apiKey(s: String?): String? {
        val p = s?.split('/') ?: return null
        if (p.size != 3) return null
        return "${p[2].trim()}-${p[1].trim().padStart(2, '0')}-${p[0].trim().padStart(2, '0')}"
    }

    /** از اول ماه شمسی جاری تا پایان ماه شمسی یک سال بعد */
    fun requiredDays(today: Long): List<Long> {
        val j = epochToJ(today)
        val start = jToEpoch(j.y, j.m, 1)
        val g = epochToG(today)
        val eb = epochToJ(gToEpoch(g.y + 1, g.m, minOf(g.d, 28)))
        val end = jToEpoch(eb.y, eb.m, jMonthLen(eb.y, eb.m))
        return (start..end).toList()
    }

    suspend fun download(
        city: City, existing: CityData?, progress: (Int, Int, String) -> Unit,
    ): Pair<CityData, Int> = withContext(Dispatchers.IO) {
        val today = epochDayOf(localNow(city.tz))
        val needed = requiredDays(today)
        val neededKeys = needed.map { dayKey(it) }.toHashSet()
        val todayKey = dayKey(today)
        val days = ConcurrentHashMap<String, List<String>>()
        existing?.days?.forEach { (k, v) -> if (k in neededKeys || k > todayKey) days[k] = v }
        val total = needed.size
        progress(needed.count { days.containsKey(dayKey(it)) }, total, "در حال دریافت اوقات سال جاری…")

        if (needed.any { !days.containsKey(dayKey(it)) }) {
            try {
                val g = epochToG(today)
                val arr = JSONArray(get("year", mapOf("year" to g.y.toString()) + common(city), 60_000, 2))
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val k = apiKey(o.optString("date")) ?: continue
                    val m = parseDay(o) ?: continue
                    if (k in neededKeys) days[k] = m
                }
            } catch (e: CancellationException) { throw e } catch (_: Exception) { }
        }

        val missing = needed.filter { !days.containsKey(dayKey(it)) }
        val done = AtomicInteger(total - missing.size)
        val failed = AtomicInteger()
        val next = AtomicInteger()
        val msg = "در حال دریافت روزهای باقی‌مانده…"
        progress(done.get(), total, msg)
        coroutineScope {
            repeat(6) {
                launch {
                    while (true) {
                        ensureActive()
                        val i = next.getAndIncrement()
                        if (i >= missing.size) break
                        val ed = missing[i]
                        val g = epochToG(ed)
                        try {
                            val p = mapOf("day" to g.d.toString(), "month" to g.m.toString(), "year" to g.y.toString()) + common(city)
                            val m = parseDay(JSONObject(get("day", p, 25_000, 3)))
                            if (m != null) days[dayKey(ed)] = m else failed.incrementAndGet()
                        } catch (e: CancellationException) { throw e } catch (_: Exception) { failed.incrementAndGet() }
                        progress(done.incrementAndGet(), total, msg)
                    }
                }
            }
        }
        val data = CityData(city.id, System.currentTimeMillis(), HashMap(days))
        if (days.isNotEmpty()) Store.saveCity(data)
        data to failed.get()
    }
}

data class DlState(
    val city: City, val done: Int = 0, val total: Int = 0, val msg: String = "",
    val running: Boolean = true, val error: String? = null, val hasPartial: Boolean = false,
)

object AppState {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var app: Context
    private var inited = false
    private var job: Job? = null

    val ids = mutableStateListOf<String>()
    val data = mutableStateMapOf<String, CityData>()
    var selectedId by mutableStateOf<String?>(null)
    var hijriOffset by mutableIntStateOf(0)
    var themeMode by mutableIntStateOf(0) // 0 خودکار، ۱ روشن، ۲ تیره
    var download by mutableStateOf<DlState?>(null)

    val selectedCity: City? get() = cityById(selectedId)
    val selectedData: CityData? get() = selectedId?.let { data[it] }

    fun init(ctx: Context) {
        if (inited) return
        inited = true
        app = ctx.applicationContext
        CityDb.load(app)
        Store.init(app)
        val p = Store.prefs
        hijriOffset = p.getInt("hijriOffset", 0)
        themeMode = p.getInt("themeMode", 0)
        val saved = p.getString("downloaded", "")!!.split(',').filter { it.isNotBlank() && cityById(it) != null }
        for (id in saved) Store.loadCity(id)?.let { data[id] = it; ids += id }
        selectedId = p.getString("selected", null)?.takeIf { it in ids } ?: ids.firstOrNull()
        AzanState.init(app)
    }

    private fun save() {
        Store.prefs.edit()
            .putString("downloaded", ids.joinToString(","))
            .putString("selected", selectedId)
            .putInt("hijriOffset", hijriOffset)
            .putInt("themeMode", themeMode)
            .apply()
        AzanState.refresh()
        refreshWidget()
    }

    /** تازه‌سازی ابزارک صفحه اصلی پس از تغییر شهر یا ذخیره/حذف داده */
    private fun refreshWidget() {
        val ctx = app
        scope.launch(Dispatchers.IO) { try { OwghatWidget.updateAll(ctx) } catch (_: Exception) { } }
    }

    fun select(id: String) { selectedId = id; save() }
    fun changeOffset(v: Int) { hijriOffset = v.coerceIn(-3, 3); save() }
    fun changeTheme(v: Int) { themeMode = v; save() }

    fun daysLeft(id: String): Int? {
        val last = data[id]?.lastEpoch ?: return null
        val city = cityById(id) ?: return null
        return (last - epochDayOf(localNow(city.tz))).toInt() + 1
    }

    fun startDownload(city: City, fresh: Boolean) {
        job?.cancel()
        download = DlState(city, msg = "در حال اتصال به سرور…")
        job = scope.launch {
            try {
                val (d, failed) = Api.download(city, if (fresh) null else data[city.id]) { done, total, msg ->
                    scope.launch { download?.takeIf { it.running && it.city.id == city.id }?.let { download = it.copy(done = done, total = total, msg = msg) } }
                }
                if (d.days.isNotEmpty()) {
                    data[city.id] = d
                    if (city.id !in ids) ids += city.id
                    selectedId = city.id
                    save()
                }
                if (failed > 0) {
                    download = DlState(city, d.days.size, d.days.size + failed, running = false,
                        error = "دریافت ${fa(failed)} روز ناموفق بود. اتصال اینترنت را بررسی کرده و دوباره تلاش کنید.",
                        hasPartial = d.days.isNotEmpty())
                } else {
                    download = null
                    Toast.makeText(app, "اوقات ${city.name} با موفقیت ذخیره شد", Toast.LENGTH_SHORT).show()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                download = DlState(city, running = false,
                    error = "خطا در ارتباط با سرور. اتصال اینترنت را بررسی کنید.",
                    hasPartial = data[city.id] != null)
            }
        }
    }

    fun cancelDownload() { job?.cancel(); download = null }

    fun continuePartial() {
        download?.city?.let { if (it.id in ids) select(it.id) }
        download = null
    }

    fun delete(id: String) {
        Store.deleteCity(id)
        data.remove(id); ids.remove(id)
        if (selectedId == id) selectedId = ids.firstOrNull()
        save()
    }
}
