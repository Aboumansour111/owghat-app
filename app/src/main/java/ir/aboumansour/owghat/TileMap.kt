package ir.aboumansour.owghat

import android.content.Context
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

// ---------------- کاشی‌های نقشه (XYZ / Web Mercator) ----------------
object TileStore {
    private const val UA = "OwghatYamani/2.0.8 (ir.aboumansour.owghat)"
    private const val MAX_AGE = 30L * 24 * 3600 * 1000
    private const val DISK_MAX = 80L shl 20
    private const val DISK_TRIM_TO = 60L shl 20

    /** منبع اصلی OpenStreetMap، منبع جایگزین CARTO Voyager (داده‌ها از OSM) */
    private val SOURCES = arrayOf(
        "osm" to "https://tile.openstreetmap.org/%d/%d/%d.png",
        "carto" to "https://a.basemaps.cartocdn.com/rastertiles/voyager/%d/%d/%d.png",
    )

    private val mem = object : LruCache<String, ImageBitmap>(
        (Runtime.getRuntime().maxMemory() / 8).coerceAtMost(48L shl 20).toInt()
    ) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gate = Semaphore(4)
    private val pending: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val failedAt = ConcurrentHashMap<String, Long>()
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var preferred = 0
    @Volatile private var osmFailStreak = 0
    @Volatile private var trimmed = false
    @Volatile var wanted: Set<String> = emptySet()

    /** با هر کاشی تازه یکی زیاد می‌شود تا نقشه دوباره کشیده شود */
    var version by mutableIntStateOf(0)
        private set
    var okAny by mutableIntStateOf(0)
        private set
    var netFail by mutableIntStateOf(0)
        private set
    var usedCarto by mutableStateOf(false)
        private set

    val offline: Boolean get() = netFail >= 4 && okAny == 0

    fun resetFailures() { failedAt.clear(); netFail = 0; preferred = 0; osmFailStreak = 0 }

    fun key(z: Int, x: Int, y: Int) = "$z/$x/$y"
    fun peek(z: Int, x: Int, y: Int): ImageBitmap? = mem.get(key(z, x, y))

    fun request(ctx: Context, z: Int, x: Int, y: Int) {
        val k = key(z, x, y)
        if (mem.get(k) != null) return
        val f = failedAt[k]
        if (f != null && System.currentTimeMillis() - f < 15_000L) return
        if (!pending.add(k)) return
        val app = ctx.applicationContext
        scope.launch {
            try {
                if (!trimmed) { trimmed = true; runCatching { trimDisk(app) } }
                gate.withPermit {
                    if (k !in wanted) return@withPermit
                    val img = load(app, z, x, y)
                    if (img != null) {
                        mem.put(k, img)
                        main.post { okAny++; version++ }
                    } else {
                        failedAt[k] = System.currentTimeMillis()
                    }
                    Unit
                }
            } finally { pending.remove(k) }
        }
    }

    private fun load(ctx: Context, z: Int, x: Int, y: Int): ImageBitmap? {
        val dir = File(ctx.cacheDir, "tiles")
        val order = if (preferred == 0) intArrayOf(0, 1) else intArrayOf(1, 0)
        var stale: File? = null
        for (i in order) {
            val f = File(dir, "${SOURCES[i].first}/$z/$x/$y.png")
            if (!f.exists()) continue
            if (System.currentTimeMillis() - f.lastModified() < MAX_AGE) {
                val img = runCatching { decode(f.readBytes()) }.getOrNull()
                if (img != null) { if (i == 1) markCarto(); return img }
            } else if (stale == null) stale = f
        }
        for (i in order) {
            val bytes = fetch(String.format(Locale.US, SOURCES[i].second, z, x, y))
            val img = if (bytes != null) decode(bytes) else null
            if (bytes != null && img != null) {
                if (i == 0) osmFailStreak = 0 else markCarto()
                runCatching {
                    val f = File(dir, "${SOURCES[i].first}/$z/$x/$y.png")
                    f.parentFile?.mkdirs()
                    val tmp = File(f.path + ".tmp")
                    tmp.writeBytes(bytes)
                    if (!tmp.renameTo(f)) tmp.delete()
                }
                return img
            }
            if (i == 0 && ++osmFailStreak >= 3) preferred = 1
        }
        main.post { netFail++ }
        val s = stale ?: return null
        return runCatching { decode(s.readBytes()) }.getOrNull()
    }

    private fun markCarto() { if (!usedCarto) main.post { usedCarto = true } }

    private fun decode(b: ByteArray): ImageBitmap? =
        BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap()

    private fun fetch(url: String): ByteArray? = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8_000
        c.readTimeout = 12_000
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", UA)
        try {
            if (c.responseCode == 200) c.inputStream.use { it.readBytes() } else null
        } finally { c.disconnect() }
    } catch (_: Exception) { null }

    private fun trimDisk(ctx: Context) {
        val dir = File(ctx.cacheDir, "tiles")
        if (!dir.exists()) return
        val files = dir.walkTopDown().filter { it.isFile }.toMutableList()
        var total = files.sumOf { it.length() }
        if (total <= DISK_MAX) return
        files.sortBy { it.lastModified() }
        for (f in files) {
            if (total <= DISK_TRIM_TO) break
            val l = f.length()
            if (f.delete()) total -= l
        }
    }
}

// ---------------- تبدیل‌های Web Mercator (۰..۱) ----------------
private fun lonToX(lon: Double) = (lon + 180.0) / 360.0
private fun latToY(lat: Double): Double {
    val s = sin(lat.coerceIn(-85.05112878, 85.05112878) * PI / 180.0)
    return 0.5 - ln((1 + s) / (1 - s)) / (4 * PI)
}

private const val MIN_ZOOM = 3.0
private const val MAX_ZOOM = 19.0
private val QiblaGreen = Color(0xFF0B8043)
private val UserBlue = Color(0xFF1A73E8)

val MyLocationIcon: ImageVector by lazy {
    ImageVector.Builder("myloc", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = addPathNodes(
                "M12,8c-2.21,0 -4,1.79 -4,4s1.79,4 4,4 4,-1.79 4,-4 -1.79,-4 -4,-4z" +
                    "M20.94,11c-0.46,-4.17 -3.77,-7.48 -7.94,-7.94L13,1h-2v2.06C6.83,3.52 3.52,6.83 3.06,11L1,11v2h2.06" +
                    "c0.46,4.17 3.77,7.48 7.94,7.94L11,23h2v-2.06c4.17,-0.46 7.48,-3.77 7.94,-7.94L23,13v-2h-2.06z" +
                    "M12,19c-3.87,0 -7,-3.13 -7,-7s3.13,-7 7,-7 7,3.13 7,7 -3.13,7 -7,7z"
            ),
            fill = SolidColor(Color.Black),
        )
    }.build()
}

/**
 * حالت «نقشه» قبله‌نما: نقشه خیابانی (کاشی‌های OSM) با خط قبله.
 * اگر کاشی‌ها بارگذاری نشوند، نقشه آفلاین جهان نمایش داده می‌شود.
 */
@Composable
fun QiblaMapMode(lat: Double, lon: Double, label: String, acc: Float?, isFix: Boolean, precisePerm: Boolean) {
    if (TileStore.offline) {
        Card(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) {
            Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("نقشه خیابان‌ها بارگذاری نشد (اینترنت در دسترس نیست). نقشه آفلاین نمایش داده می‌شود.",
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                TextButton(onClick = { TileStore.resetFailures() }) {
                    Icon(Icons.Default.Refresh, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("دوباره")
                }
            }
        }
        QiblaMap(lat, lon, label)
    } else {
        StreetQiblaMap(lat, lon, label, acc, isFix, precisePerm)
        Text("خط سبز، جهت قبله از محل شماست؛ آن را با خیابان‌ها و ساختمان‌های اطراف مقایسه کنید.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
    }
}

@Composable
private fun StreetQiblaMap(lat: Double, lon: Double, label: String, acc: Float?, isFix: Boolean, precisePerm: Boolean) {
    val ctx = LocalContext.current
    val tilePx = with(LocalDensity.current) { 256.dp.toPx() }
    val startZoom = when {
        !isFix -> 12.0
        acc == null || acc <= 150f -> 17.0
        acc <= 1500f -> 15.0
        else -> 13.0
    }
    var cx by remember { mutableDoubleStateOf(lonToX(lon)) }
    var cy by remember { mutableDoubleStateOf(latToY(lat)) }
    var zoom by remember { mutableDoubleStateOf(startZoom) }
    var follow by remember { mutableStateOf(true) }
    var userZoomed by remember { mutableStateOf(false) }

    LaunchedEffect(lat, lon, follow) { if (follow) { cx = lonToX(lon); cy = latToY(lat) } }
    // وقتی موقعیت دقیق‌تر شد و کاربر هنوز بزرگ‌نمایی نکرده، به سطح خیابان برو
    LaunchedEffect(acc, isFix) {
        if (isFix && !userZoomed && (acc == null || acc <= 150f) && zoom < 17.0) zoom = 17.0
    }

    val gc = remember(lat, lon) { greatCircle(lat, lon, KAABA_LAT, KAABA_LON, 256) }
    val bearing = remember(lat, lon) { qiblaBearing(lat, lon) }
    val tm = rememberTextMeasurer()
    val labelStyle = TextStyle(fontFamily = Vazir, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Navy)

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.82f).clip(RoundedCornerShape(26.dp)).background(Color(0xFFEDE9E2))) {
            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { p ->
                            val w = size.width / 2.0; val h = size.height / 2.0
                            val w0 = tilePx * 2.0.pow(zoom)
                            val nz = (zoom + 1).coerceAtMost(MAX_ZOOM)
                            val w1 = tilePx * 2.0.pow(nz)
                            if (follow) { zoom = nz } else {
                                val wx = cx + (p.x - w) / w0; val wy = cy + (p.y - h) / w0
                                cx = (wx - (p.x - w) / w1).let { it - floor(it) }
                                cy = (wy - (p.y - h) / w1).coerceIn(0.0, 1.0)
                                zoom = nz
                            }
                            userZoomed = true
                        })
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { centroid, pan, zc, _ ->
                            val hw = size.width / 2.0; val hh = size.height / 2.0
                            val w0 = tilePx * 2.0.pow(zoom)
                            val nz = (zoom + ln(zc.toDouble()) / ln(2.0)).coerceIn(MIN_ZOOM, MAX_ZOOM)
                            val w1 = tilePx * 2.0.pow(nz)
                            if (zc != 1f) userZoomed = true
                            if (follow && pan.getDistance() < 3f) {
                                // در حالت دنبال‌کردن، بزرگ‌نمایی حول موقعیت کاربر
                                zoom = nz
                            } else {
                                val wx = cx + (centroid.x - hw) / w0
                                val wy = cy + (centroid.y - hh) / w0
                                val nx = wx - (centroid.x - hw) / w1 - pan.x / w1
                                val ny = wy - (centroid.y - hh) / w1 - pan.y / w1
                                cx = nx - floor(nx)
                                cy = ny.coerceIn(0.0, 1.0)
                                zoom = nz
                                follow = false
                            }
                        }
                    }
            ) {
                @Suppress("UNUSED_VARIABLE") val v = TileStore.version // بازکشی با رسیدن کاشی تازه
                val w = size.width; val h = size.height
                val z = zoom
                val worldPx = tilePx * 2.0.pow(z)
                val tz = floor(z + 0.25).toInt().coerceIn(0, 19)
                val n = 1 shl tz
                val ts = worldPx / n
                val left = cx * worldPx - w / 2.0
                val top = cy * worldPx - h / 2.0
                val x0 = floor(left / ts).toInt(); val x1 = floor((left + w) / ts).toInt()
                val y0 = max(0, floor(top / ts).toInt()); val y1 = min(n - 1, floor((top + h) / ts).toInt())

                // کاشی‌ها
                val missing = ArrayList<IntArray>()
                for (ty in y0..y1) for (txr in x0..x1) {
                    val tx = Math.floorMod(txr, n)
                    val dl = txr * ts - left; val dt = ty * ts - top
                    val dL = floor(dl).toInt(); val dT = floor(dt).toInt()
                    val dst = IntSize(floor(dl + ts).toInt() - dL, floor(dt + ts).toInt() - dT)
                    val img = TileStore.peek(tz, tx, ty)
                    if (img != null) {
                        drawImage(img, srcOffset = IntOffset.Zero, srcSize = IntSize(img.width, img.height),
                            dstOffset = IntOffset(dL, dT), dstSize = dst)
                    } else {
                        missing += intArrayOf(tz, tx, ty)
                        // تا رسیدن کاشی، بخشی از کاشی پدر بزرگ‌شده نمایش داده می‌شود
                        for (d in 1..6) {
                            if (tz - d < 0) break
                            val p = TileStore.peek(tz - d, tx shr d, ty shr d) ?: continue
                            val sub = max(1, p.width shr d)
                            val sx = (tx - ((tx shr d) shl d)) * sub
                            val sy = (ty - ((ty shr d) shl d)) * sub
                            drawImage(p, srcOffset = IntOffset(sx, sy), srcSize = IntSize(sub, sub),
                                dstOffset = IntOffset(dL, dT), dstSize = dst)
                            break
                        }
                    }
                }
                TileStore.wanted = missing.mapTo(HashSet()) { TileStore.key(it[0], it[1], it[2]) }
                for (m in missing) TileStore.request(ctx, m[0], m[1], m[2])

                fun sx(lo: Double): Float { var dx = lonToX(lo) - cx; dx -= Math.rint(dx); return (w / 2.0 + dx * worldPx).toFloat() }
                fun sy(la: Double): Float = (h / 2.0 + (latToY(la) - cy) * worldPx).toFloat()
                val u = Offset(sx(lon), sy(lat))
                val casing = 9.dp.toPx(); val lineW = 5.dp.toPx()

                if (z < 10.0) {
                    // بزرگ‌نمایی کم: مسیر دایره عظیمه تا کعبه
                    val p = Path()
                    gc.forEachIndexed { i, (la, lo) -> if (i == 0) p.moveTo(sx(lo), sy(la)) else p.lineTo(sx(lo), sy(la)) }
                    drawPath(p, Color.White, style = Stroke(casing, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(p, QiblaGreen, style = Stroke(lineW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    val k = Offset(sx(KAABA_LON), sy(KAABA_LAT))
                    val ks = 14.dp.toPx()
                    drawCircle(StarYellow.copy(alpha = 0.45f), ks * 1.2f, k)
                    drawRoundRect(Color(0xFF111111), topLeft = Offset(k.x - ks / 2, k.y - ks / 2), size = Size(ks, ks),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                    drawRect(Color(0xFFE0B300), topLeft = Offset(k.x - ks / 2, k.y - ks / 2 + ks * 0.22f), size = Size(ks, ks * 0.14f))
                    val l = tm.measure("کعبه", labelStyle)
                    val lx = k.x - l.size.width / 2f; val ly = k.y + ks
                    drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(lx - 6f, ly - 2f),
                        Size(l.size.width + 12f, l.size.height + 4f), androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                    drawText(l, topLeft = Offset(lx, ly))
                } else {
                    // سطح خیابان: سمت اولیه دایره عظیمه، امتداد تا لبه صفحه
                    val b = bearing * PI / 180.0
                    val dir = Offset(sin(b).toFloat(), -cos(b).toFloat())
                    val len = hypot(u.x - w / 2, u.y - h / 2) + hypot(w, h)
                    val end = u + dir * len
                    drawLine(Color.White, u, end, casing, StrokeCap.Round)
                    drawLine(QiblaGreen, u, end, lineW, StrokeCap.Round)
                    // پیکان‌های جهت روی خط
                    val perp = Offset(-dir.y, dir.x)
                    val step = 90.dp.toPx(); val ah = 9.dp.toPx(); val aw = 7.dp.toPx()
                    var t = 60.dp.toPx()
                    while (t < len) {
                        val c = u + dir * t
                        if (c.x > -ah && c.x < w + ah && c.y > -ah && c.y < h + ah) {
                            val tri = Path().apply {
                                moveTo((c + dir * ah).x, (c + dir * ah).y)
                                lineTo((c - dir * (ah * 0.6f) + perp * aw).x, (c - dir * (ah * 0.6f) + perp * aw).y)
                                lineTo((c - dir * (ah * 0.6f) - perp * aw).x, (c - dir * (ah * 0.6f) - perp * aw).y)
                                close()
                            }
                            drawPath(tri, Color.White, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
                            drawPath(tri, QiblaGreen)
                        }
                        t += step
                    }
                    // برچسب «سمت قبله»
                    val lp = u + dir * 120.dp.toPx() + perp * 22.dp.toPx()
                    if (lp.x in 0f..w && lp.y in 0f..h) {
                        val l = tm.measure("سمت قبله", labelStyle.copy(color = QiblaGreen))
                        val lx = (lp.x - l.size.width / 2f).coerceIn(4f, w - l.size.width - 4f)
                        val ly = (lp.y - l.size.height / 2f).coerceIn(4f, h - l.size.height - 4f)
                        drawRoundRect(Color.White.copy(alpha = 0.9f), Offset(lx - 6f, ly - 2f),
                            Size(l.size.width + 12f, l.size.height + 4f), androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                        drawText(l, topLeft = Offset(lx, ly))
                    }
                }

                // دایره دقت و نشانگر کاربر
                if (isFix && acc != null && acc > 0f) {
                    val mpp = cos(lat * PI / 180.0) * 40_075_016.686 / worldPx
                    val r = (acc / mpp).toFloat()
                    if (r > 4.dp.toPx()) {
                        drawCircle(UserBlue.copy(alpha = 0.16f), r, u)
                        drawCircle(UserBlue.copy(alpha = 0.5f), r, u, style = Stroke(1.5.dp.toPx()))
                    }
                }
                drawCircle(Color.Black.copy(alpha = 0.18f), 11.dp.toPx(), u + Offset(0f, 1.5.dp.toPx()))
                drawCircle(Color.White, 10.dp.toPx(), u)
                drawCircle(if (isFix) UserBlue else Navy, 7.dp.toPx(), u)
                if (!isFix) {
                    val l = tm.measure(label, labelStyle)
                    val lx = (u.x - l.size.width / 2f).coerceIn(4f, w - l.size.width - 4f); val ly = u.y + 14.dp.toPx()
                    drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(lx - 6f, ly - 2f),
                        Size(l.size.width + 12f, l.size.height + 4f), androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                    drawText(l, topLeft = Offset(lx, ly))
                }
            }

            // نشان دقت
            Column(Modifier.align(Alignment.TopStart).padding(10.dp).widthIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.92f), shadowElevation = 2.dp) {
                    Text(
                        when {
                            !isFix -> "مختصات شهر «$label»"
                            acc != null -> "دقت: ${fa(acc.roundToInt())} متر"
                            else -> "دقت: نامشخص"
                        },
                        color = Navy, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                val hint = when {
                    !isFix -> null
                    !precisePerm -> "فقط اجازه «موقعیت تقریبی» داده شده؛ برای دقت بیشتر، در تنظیمات گوشی اجازه «موقعیت دقیق» را بدهید."
                    acc != null && acc > 50f -> "دقت موقعیت کم است؛ GPS را روشن کنید، در فضای باز بایستید و چند لحظه صبر کنید."
                    else -> null
                }
                if (hint != null) {
                    Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFFFF4D6).copy(alpha = 0.95f), shadowElevation = 2.dp) {
                        Text(hint, color = Color(0xFF5D4200), style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
                if (TileStore.okAny == 0) {
                    Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.85f)) {
                        Text("در حال بارگذاری نقشه…", color = Color.DarkGray, style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }

            // دکمه‌ها
            Column(Modifier.align(Alignment.BottomEnd).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                SmallFloatingActionButton(onClick = { zoom = (floor(zoom) + 1).coerceAtMost(MAX_ZOOM); userZoomed = true },
                    containerColor = Color.White, contentColor = Navy) { Icon(Icons.Default.Add, "بزرگ‌نمایی") }
                SmallFloatingActionButton(onClick = { zoom = (Math.ceil(zoom) - 1).coerceAtLeast(MIN_ZOOM); userZoomed = true },
                    containerColor = Color.White, contentColor = Navy) { Text("−", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                SmallFloatingActionButton(onClick = {
                    follow = true; cx = lonToX(lon); cy = latToY(lat)
                    if (zoom < 16.0) zoom = if (isFix) 17.0 else 12.0
                }, containerColor = if (follow) UserBlue else Color.White, contentColor = if (follow) Color.White else UserBlue) {
                    Icon(MyLocationIcon, "مرکز روی من")
                }
            }

            // انتساب
            Surface(Modifier.align(Alignment.BottomStart).padding(8.dp), shape = RoundedCornerShape(8.dp),
                color = Color.White.copy(alpha = 0.8f)) {
                Text(if (TileStore.usedCarto) "© OpenStreetMap  © CARTO" else "© OpenStreetMap",
                    fontSize = 10.sp, color = Color(0xFF333333),
                    modifier = Modifier.clickable { openUrl(ctx, "https://www.openstreetmap.org/copyright") }
                        .padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }
    }
}
