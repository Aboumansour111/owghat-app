@file:OptIn(ExperimentalMaterial3Api::class)

package ir.aboumansour.owghat

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.Surface
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

const val KAABA_LAT = 21.422487
const val KAABA_LON = 39.826206

/** آیکن قطب‌نما برای نوار پایین */
val QiblaIcon: ImageVector by lazy {
    ImageVector.Builder("qibla", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = addPathNodes(
                "M12,10.9c-0.61,0 -1.1,0.49 -1.1,1.1s0.49,1.1 1.1,1.1c0.61,0 1.1,-0.49 1.1,-1.1s-0.49,-1.1 -1.1,-1.1z" +
                    "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2z" +
                    "M12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8 8,3.59 8,8 -3.59,8 -8,8z" +
                    "M14.19,14.19L6,18l3.81,-8.19L18,6l-3.81,8.19z"
            ),
            fill = SolidColor(Color.Black),
        )
    }.build()
}

private fun rad(d: Double) = d * PI / 180.0
private fun deg(r: Double) = r * 180.0 / PI
fun norm360(d: Double): Double = ((d % 360.0) + 360.0) % 360.0

/** زاویه قبله (درجه از شمال جغرافیایی، ساعتگرد) - سمت اولیه دایره عظیمه */
fun qiblaBearing(lat: Double, lon: Double): Double {
    val p1 = rad(lat); val p2 = rad(KAABA_LAT); val dl = rad(KAABA_LON - lon)
    val y = sin(dl) * cos(p2)
    val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
    return norm360(deg(atan2(y, x)))
}

/** فاصله تا کعبه (کیلومتر، فرمول هاورسین) */
fun kaabaDistanceKm(lat: Double, lon: Double): Double {
    val p1 = rad(lat); val p2 = rad(KAABA_LAT)
    val dp = p2 - p1; val dl = rad(KAABA_LON - lon)
    val h = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
    return 2 * 6371.0088 * asin(min(1.0, sqrt(h)))
}

/** نقاط مسیر دایره عظیمه بین دو نقطه */
fun greatCircle(lat1: Double, lon1: Double, lat2: Double, lon2: Double, n: Int = 96): List<Pair<Double, Double>> {
    val p1 = rad(lat1); val l1 = rad(lon1); val p2 = rad(lat2); val l2 = rad(lon2)
    val x1 = cos(p1) * cos(l1); val y1 = cos(p1) * sin(l1); val z1 = sin(p1)
    val x2 = cos(p2) * cos(l2); val y2 = cos(p2) * sin(l2); val z2 = sin(p2)
    val dot = (x1 * x2 + y1 * y2 + z1 * z2).coerceIn(-1.0, 1.0)
    val om = kotlin.math.acos(dot)
    if (om < 1e-9) return listOf(lat1 to lon1, lat2 to lon2)
    val so = sin(om)
    return (0..n).map { i ->
        val t = i.toDouble() / n
        val a = sin((1 - t) * om) / so; val b = sin(t * om) / so
        val x = a * x1 + b * x2; val y = a * y1 + b * y2; val z = a * z1 + b * z2
        deg(atan2(z, sqrt(x * x + y * y))) to deg(atan2(y, x))
    }
}

// ---------------- نقشه جهان (Natural Earth ساده‌شده) ----------------
object WorldMap {
    @Volatile private var rings: List<FloatArray>? = null

    /** هر حلقه: [lon0, lat0, lon1, lat1, ...] */
    fun get(ctx: Context): List<FloatArray> {
        rings?.let { return it }
        synchronized(this) {
            rings?.let { return it }
            val out = ArrayList<FloatArray>(500)
            DataInputStream(ctx.assets.open("world.bin").buffered()).use { inp ->
                val n = inp.readInt()
                repeat(n) {
                    val m = inp.readUnsignedShort()
                    val a = FloatArray(m * 2)
                    for (i in 0 until m) {
                        a[2 * i] = inp.readShort() / 100f
                        a[2 * i + 1] = inp.readShort() / 100f
                    }
                    out += a
                }
            }
            rings = out
            return out
        }
    }
}

private fun mercY(lat: Double): Double = ln(tan(PI / 4 + rad(lat.coerceIn(-85.0, 85.0)) / 2))

// ---------------- موقعیت ----------------
private sealed class LocState {
    data object Idle : LocState()
    data object Explain : LocState()
    data object Loading : LocState()
    data class Fix(val lat: Double, val lon: Double, val acc: Float?) : LocState()
    data class Fallback(val reason: String, val gpsOff: Boolean) : LocState()
}

private fun hasLocPerm(ctx: Context) =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private fun requestFix(ctx: Context, onResult: (Location?, Boolean) -> Unit): () -> Unit {
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
    if (providers.isEmpty()) { onResult(null, true); return {} }
    var done = false
    val handler = android.os.Handler(Looper.getMainLooper())
    val listeners = ArrayList<LocationListener>()
    fun finish(l: Location?) {
        if (done) return
        done = true
        listeners.forEach { runCatching { lm.removeUpdates(it) } }
        handler.removeCallbacksAndMessages(null)
        onResult(l, false)
    }
    // آخرین موقعیت تازه (کمتر از ۱۰ دقیقه)
    val last = (providers + LocationManager.PASSIVE_PROVIDER).mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
        .maxByOrNull { it.time }
    for (p in providers) {
        val l = object : LocationListener {
            override fun onLocationChanged(location: Location) { finish(location) }
            @Deprecated("") override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        listeners += l
        runCatching { lm.requestLocationUpdates(p, 0L, 0f, l, Looper.getMainLooper()) }
    }
    if (last != null && System.currentTimeMillis() - last.time < 10 * 60_000L) finish(last)
    handler.postDelayed({ finish(last) }, 25_000L)
    return { if (!done) { done = true; listeners.forEach { runCatching { lm.removeUpdates(it) } }; handler.removeCallbacksAndMessages(null) } }
}

/** آیا موقعیت جدید از موقعیت فعلی بهتر است؟ (تازه‌تر یا دقیق‌تر) */
private fun isBetterFix(n: Location, cur: Location?): Boolean {
    if (cur == null) return true
    val dtMs = (n.elapsedRealtimeNanos - cur.elapsedRealtimeNanos) / 1_000_000L
    if (dtMs > 20_000L) return true
    if (dtMs < -20_000L) return false
    val na = if (n.hasAccuracy()) n.accuracy else 10_000f
    val ca = if (cur.hasAccuracy()) cur.accuracy else 10_000f
    val d = na - ca
    if (d < 0f) return true
    if (dtMs > 0 && d <= 0f) return true
    return dtMs > 0 && d <= 30f && n.provider == cur.provider
}

/** دریافت پیوسته موقعیت از GPS و شبکه */
@SuppressLint("MissingPermission")
private fun trackLocation(ctx: Context, onLoc: (Location) -> Unit): () -> Unit {
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val l = object : LocationListener {
        override fun onLocationChanged(location: Location) { onLoc(location) }
        @Deprecated("") override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }
    val all = runCatching { lm.allProviders }.getOrDefault(emptyList())
    for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
        if (p in all) runCatching { lm.requestLocationUpdates(p, 1000L, 0f, l, Looper.getMainLooper()) }
    }
    return { runCatching { lm.removeUpdates(l) } }
}

// ---------------- صفحه قبله‌نما ----------------
@Composable
fun QiblaScreen() {
    val ctx = LocalContext.current
    var state by remember { mutableStateOf<LocState>(if (hasLocPerm(ctx)) LocState.Loading else LocState.Explain) }
    var attempt by remember { mutableIntStateOf(0) }
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val bestFix = remember { arrayOfNulls<Location>(1) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        state = if (res.values.any { it }) LocState.Loading.also { attempt++ }
        else LocState.Fallback("اجازه دسترسی به موقعیت داده نشد.", false)
    }

    if (state is LocState.Loading) {
        DisposableEffect(attempt) {
            val cancel = requestFix(ctx) { loc, off ->
                state = when {
                    loc != null -> {
                        bestFix[0] = loc
                        LocState.Fix(loc.latitude, loc.longitude, if (loc.hasAccuracy()) loc.accuracy else null)
                    }
                    off -> LocState.Fallback("مکان‌یاب (GPS) گوشی خاموش است.", true)
                    else -> LocState.Fallback("موقعیت فعلی دریافت نشد.", false)
                }
            }
            onDispose { cancel() }
        }
    }

    // پس از اولین موقعیت، GPS و شبکه پیوسته خوانده می‌شوند و بهترین و تازه‌ترین موقعیت نگه داشته می‌شود
    if (state is LocState.Fix && hasLocPerm(ctx)) {
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        DisposableEffect(attempt, lifecycle) {
            var stop: (() -> Unit)? = null
            fun start() {
                if (stop != null) return
                stop = trackLocation(ctx) { n ->
                    val s = state as? LocState.Fix ?: return@trackLocation
                    val cur = bestFix[0]
                    if (!isBetterFix(n, cur)) return@trackLocation
                    bestFix[0] = n
                    val nAcc = if (n.hasAccuracy()) n.accuracy else null
                    val moved = cur == null || n.distanceTo(cur) >= 0.5f
                    if (moved || nAcc?.roundToInt() != s.acc?.roundToInt()) {
                        state = LocState.Fix(n.latitude, n.longitude, nAcc)
                    }
                }
            }
            fun halt() { stop?.invoke(); stop = null }
            val obs = LifecycleEventObserver { _, ev ->
                when (ev) {
                    Lifecycle.Event.ON_RESUME -> start()
                    Lifecycle.Event.ON_PAUSE -> halt()
                    else -> {}
                }
            }
            lifecycle.addObserver(obs)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) start()
            onDispose { lifecycle.removeObserver(obs); halt() }
        }
    }

    val city = AppState.selectedCity
    val point: Triple<Double, Double, String>? = when (val s = state) {
        is LocState.Fix -> Triple(s.lat, s.lon, "موقعیت فعلی شما")
        is LocState.Fallback -> city?.let { Triple(it.lat, it.lon, it.name) } ?: Triple(35.6892, 51.389, "تهران")
        else -> null
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle("قبله‌نما")
        when (val s = state) {
            LocState.Explain, LocState.Idle -> ExplainCard(
                onAllow = {
                    launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                },
                onSkip = { state = LocState.Fallback("از مختصات شهر انتخاب‌شده استفاده می‌شود.", false) },
            )
            LocState.Loading -> Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp)
                Spacer(Modifier.width(10.dp))
                Text("در حال یافتن موقعیت…")
            }
            is LocState.Fallback -> FallbackCard(s, point?.third ?: "",
                hasCity = city != null,
                onRetry = {
                    if (hasLocPerm(ctx)) { state = LocState.Loading; attempt++ }
                    else launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                },
                onSettings = { runCatching { ctx.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } })
            is LocState.Fix -> Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, tint = Sky, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("بر اساس موقعیت فعلی شما" + (s.acc?.let { " (دقت ${fa(it.roundToInt())} متر)" } ?: ""),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (point != null) {
            val (lat, lon, label) = point
            val bearing = remember(lat, lon) { qiblaBearing(lat, lon) }
            val distKm = remember(lat, lon) { kaabaDistanceKm(lat, lon) }
            InfoRow(bearing, distKm)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                listOf("نقشه", "قطب‌نما").forEachIndexed { i, t ->
                    SegmentedButton(selected = mode == i, onClick = { mode = i },
                        shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(t) }
                }
            }
            if (mode == 0) {
                val fix = state as? LocState.Fix
                val precise = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                QiblaMapMode(lat, lon, label, fix?.acc, fix != null, precise)
            } else QiblaCompass(lat, lon, bearing)
            if (state is LocState.Fix) {
                OutlinedButton(onClick = { state = LocState.Loading; attempt++ },
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(8.dp)) {
                    Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(6.dp)); Text("به‌روزرسانی موقعیت")
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ExplainCard(onAllow: () -> Unit, onSkip: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(72.dp).background(Brush.linearGradient(listOf(Navy, Sky)), CircleShape), contentAlignment = Alignment.Center) {
                Icon(QiblaIcon, null, tint = Color.White, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text("دسترسی به موقعیت مکانی", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "برای محاسبه دقیق جهت قبله و فاصله شما تا کعبه، برنامه به موقعیت مکانی شما نیاز دارد. " +
                    "موقعیت فقط روی همین گوشی برای محاسبه استفاده می‌شود و به هیچ جا ارسال نمی‌شود. " +
                    "اگر اجازه ندهید، جهت قبله بر اساس مختصات شهر انتخاب‌شده محاسبه می‌شود.",
                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAllow, colors = ButtonDefaults.buttonColors(containerColor = Navy, contentColor = Color.White)) {
                Icon(Icons.Default.LocationOn, null); Spacer(Modifier.width(6.dp)); Text("اجازه دسترسی")
            }
            OutlinedButton(onClick = onSkip) { Text("استفاده از شهر انتخاب‌شده") }
        }
    }
}

@Composable
private fun FallbackCard(s: LocState.Fallback, place: String, hasCity: Boolean, onRetry: () -> Unit, onSettings: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(s.reason, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (hasCity) "جهت قبله بر اساس مختصات شهر «$place» نمایش داده می‌شود."
                else "شهری انتخاب نشده است؛ جهت قبله بر اساس مختصات تهران نمایش داده می‌شود.",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = Navy, contentColor = Color.White)) {
                    Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(4.dp)); Text("تلاش دوباره")
                }
                if (s.gpsOff) OutlinedButton(onClick = onSettings) { Text("روشن کردن GPS") }
            }
        }
    }
}

@Composable
private fun InfoRow(bearing: Double, distKm: Double) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        InfoTile("جهت قبله", "${fa(String.format(java.util.Locale.US, "%.1f", bearing))}°", "از شمال جغرافیایی", Modifier.weight(1f))
        InfoTile("فاصله تا کعبه", "${fa(groupDigits(distKm.roundToInt()))} کیلومتر", "مسیر دایره عظیمه", Modifier.weight(1f))
    }
}

private fun groupDigits(n: Int): String {
    val s = n.toString(); val sb = StringBuilder()
    for (i in s.indices) { if (i > 0 && (s.length - i) % 3 == 0) sb.append('٬'); sb.append(s[i]) }
    return sb.toString()
}

@Composable
private fun InfoTile(title: String, value: String, sub: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Navy, Color(0xFF0B7FC4))))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(title, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(sub, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
    }
}

// ---------------- حالت نقشه ----------------
@Composable
fun QiblaMap(lat: Double, lon: Double, label: String) {
    val ctx = LocalContext.current
    var rings by remember { mutableStateOf<List<FloatArray>?>(null) }
    LaunchedEffect(Unit) { rings = withContext(Dispatchers.IO) { runCatching { WorldMap.get(ctx) }.getOrNull() } }
    val path = remember(lat, lon) { greatCircle(lat, lon, KAABA_LAT, KAABA_LON) }
    val dark = MaterialTheme.colorScheme.background.let { (it.red + it.green + it.blue) < 1.2f }
    val sea = if (dark) Color(0xFF0E1B3A) else Color(0xFFD6EEFB)
    val land = if (dark) Color(0xFF26304F) else Color(0xFFF7F3EA)
    val border = if (dark) Color(0xFF55608A) else Color(0xFFB9AE9E)
    val tm = rememberTextMeasurer()
    val labelStyle = TextStyle(fontFamily = Vazir, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (dark) Color.White else Navy)
    Box(
        Modifier.fillMaxWidth().padding(16.dp).aspectRatio(0.95f).clip(RoundedCornerShape(26.dp)).background(sea)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // محدوده نمایش: هر دو نقطه و کل مسیر
            var minLon = path.minOf { it.second }; var maxLon = path.maxOf { it.second }
            var minY = path.minOf { mercY(it.first) }; var maxY = path.maxOf { mercY(it.first) }
            val minSpan = 0.14 // حداقل دامنه (رادیان) ≈ ۸ درجه
            val cxL = (minLon + maxLon) / 2; val cyM = (minY + maxY) / 2
            var spanX = max(rad(maxLon - minLon), minSpan); var spanY = max(maxY - minY, minSpan)
            spanX *= 1.45; spanY *= 1.45
            val aspect = size.width / size.height
            if (spanX / spanY > aspect) spanY = spanX / aspect else spanX = spanY * aspect
            minLon = cxL - deg(spanX) / 2; maxLon = cxL + deg(spanX) / 2
            minY = cyM - spanY / 2; maxY = cyM + spanY / 2
            val sx = size.width / (maxLon - minLon); val sy = size.height / (maxY - minY)
            fun px(lo: Double) = ((lo - minLon) * sx).toFloat()
            fun py(la: Double) = ((maxY - mercY(la)) * sy).toFloat()

            // شبکه طول و عرض
            val step = when { maxLon - minLon > 60 -> 20; maxLon - minLon > 25 -> 10; else -> 5 }
            val gridC = (if (dark) Color.White else Navy).copy(alpha = 0.07f)
            var g = (Math.floor(minLon / step) * step).toInt()
            while (g <= maxLon) { drawLine(gridC, Offset(px(g.toDouble()), 0f), Offset(px(g.toDouble()), size.height), 1f); g += step }
            g = -80
            while (g <= 80) { val y = py(g.toDouble()); if (y in 0f..size.height) drawLine(gridC, Offset(0f, y), Offset(size.width, y), 1f); g += step }

            rings?.let { rs ->
                val p = Path()
                for (r in rs) {
                    // حذف حلقه‌های کاملاً بیرون از محدوده
                    var inside = false
                    var i = 0
                    while (i < r.size) {
                        val lo = r[i]; val la = r[i + 1]
                        if (lo >= minLon - 10 && lo <= maxLon + 10 && la > -85 && la < 85) { inside = true; break }
                        i += 2
                    }
                    if (!inside) continue
                    p.moveTo(px(r[0].toDouble()), py(r[1].toDouble()))
                    i = 2
                    while (i < r.size) { p.lineTo(px(r[i].toDouble()), py(r[i + 1].toDouble())); i += 2 }
                    p.close()
                }
                clipRect {
                    drawPath(p, land)
                    drawPath(p, border, style = Stroke(width = 1.2f, join = StrokeJoin.Round))
                }
            }

            // مسیر دایره عظیمه
            val gp = Path()
            path.forEachIndexed { i, (la, lo) -> if (i == 0) gp.moveTo(px(lo), py(la)) else gp.lineTo(px(lo), py(la)) }
            drawPath(gp, Sky.copy(alpha = 0.35f), style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(gp, Brush.linearGradient(listOf(Navy, Sky, StarYellow), Offset(px(lon), py(lat)), Offset(px(KAABA_LON), py(KAABA_LAT))),
                style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f))))

            // نشانگر کعبه
            val k = Offset(px(KAABA_LON), py(KAABA_LAT))
            val ks = 13.dp.toPx()
            drawCircle(StarYellow.copy(alpha = 0.35f), ks * 1.3f, k)
            drawRoundRect(Color(0xFF111111), topLeft = Offset(k.x - ks / 2, k.y - ks / 2), size = Size(ks, ks),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
            drawRect(Color(0xFFE0B300), topLeft = Offset(k.x - ks / 2, k.y - ks / 2 + ks * 0.22f), size = Size(ks, ks * 0.14f))

            // نشانگر کاربر
            val u = Offset(px(lon), py(lat))
            drawCircle(Sky.copy(alpha = 0.3f), 14.dp.toPx(), u)
            drawCircle(Color.White, 8.dp.toPx(), u)
            drawCircle(Navy, 5.5.dp.toPx(), u)

            fun drawLabel(text: String, at: Offset, below: Boolean) {
                val l = tm.measure(text, labelStyle)
                val w = l.size.width.toFloat(); val h = l.size.height.toFloat()
                val x = (at.x - w / 2).coerceIn(6f, size.width - w - 6f)
                val y = (if (below) at.y + 14.dp.toPx() else at.y - 14.dp.toPx() - h).coerceIn(6f, size.height - h - 6f)
                drawRoundRect((if (dark) Color.Black else Color.White).copy(alpha = 0.75f), Offset(x - 6f, y - 2f), Size(w + 12f, h + 4f),
                    androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                drawText(l, topLeft = Offset(x, y))
            }
            drawLabel("کعبه", k, k.y < u.y)
            drawLabel(label, u, u.y <= k.y)
        }
    }
    Text("مسیر کوتاه‌ترین فاصله روی کره زمین (دایره عظیمه) از محل شما تا کعبه", style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
}

// ---------------- حالت قطب‌نما ----------------
private class CompassSensor(private val ctx: Context, private val onHeading: (Float, Int) -> Unit) : SensorEventListener {
    private val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotVec = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    val available: Boolean get() = mag != null && (rotVec != null || acc != null)
    private val g = FloatArray(3); private val m = FloatArray(3)
    private var hasG = false; private var hasM = false
    private val r = FloatArray(9); private val rr = FloatArray(9); private val o = FloatArray(3)
    private var accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
    private var sx = 0.0; private var sy = 0.0; private var init = false

    fun start() {
        if (!available) return
        if (rotVec != null) sm.registerListener(this, rotVec, SensorManager.SENSOR_DELAY_GAME)
        else acc?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        // مغناطیس‌سنج همیشه ثبت می‌شود تا دقت آن (نیاز به کالیبراسیون) معلوم شود
        mag?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() = sm.unregisterListener(this)

    @Suppress("DEPRECATION")
    private fun displayRotation(): Int = runCatching {
        if (Build.VERSION.SDK_INT >= 30) (ctx.display?.rotation ?: Surface.ROTATION_0)
        else (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
    }.getOrDefault(Surface.ROTATION_0)

    override fun onSensorChanged(e: SensorEvent) {
        when (e.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> { SensorManager.getRotationMatrixFromVector(r, e.values); emit() }
            Sensor.TYPE_ACCELEROMETER -> { System.arraycopy(e.values, 0, g, 0, 3); hasG = true; fromAccMag() }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(e.values, 0, m, 0, 3); hasM = true
                if (rotVec == null) fromAccMag()
            }
        }
    }

    private fun fromAccMag() {
        if (!hasG || !hasM) return
        if (SensorManager.getRotationMatrix(r, null, g, m)) emit()
    }

    private fun emit() {
        val (ax, ay) = when (displayRotation()) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(r, ax, ay, rr)
        SensorManager.getOrientation(rr, o)
        val a = o[0].toDouble()
        // فیلتر پایین‌گذر روی بردار واحد (بدون پرش در ۰/۳۶۰)
        if (!init) { sx = sin(a); sy = cos(a); init = true } else {
            val k = 0.12
            sx += k * (sin(a) - sx); sy += k * (cos(a) - sy)
        }
        onHeading(norm360(deg(atan2(sx, sy))).toFloat(), accuracy)
    }

    override fun onAccuracyChanged(sensor: Sensor, acc: Int) {
        if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) accuracy = acc
    }
}

@Composable
private fun QiblaCompass(lat: Double, lon: Double, qibla: Double) {
    val ctx = LocalContext.current
    val view = LocalView.current
    var rawHeading by remember { mutableFloatStateOf(0f) }
    var acc by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }
    var got by remember { mutableStateOf(false) }
    val decl = remember(lat, lon) {
        GeomagneticField(lat.toFloat(), lon.toFloat(), 0f, System.currentTimeMillis()).declination
    }
    val sensor = remember { CompassSensor(ctx) { h, a -> rawHeading = h; acc = a; got = true } }
    val heading = norm360((rawHeading + decl).toDouble()).toFloat()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, sensor) {
        val obs = LifecycleEventObserver { _, ev ->
            when (ev) {
                Lifecycle.Event.ON_RESUME -> sensor.start()
                Lifecycle.Event.ON_PAUSE -> sensor.stop()
                else -> {}
            }
        }
        lifecycle.addObserver(obs)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) sensor.start()
        onDispose { lifecycle.removeObserver(obs); sensor.stop() }
    }

    if (!sensor.available) {
        Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(18.dp)) {
                Text("این گوشی حسگر قطب‌نما (مغناطیس‌سنج) ندارد.", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("از حالت «نقشه» استفاده کنید، یا با کمک یک نشانه ثابت: قبله در زاویه ${fa(qibla.roundToInt())}° از شمال جغرافیایی (ساعتگرد) است.",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
        return
    }

    val diff = remember(heading, qibla) { (((qibla - heading) % 360 + 540) % 360 - 180).toFloat() }
    val aligned = got && abs(diff) <= 3f
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(aligned) {
        if (aligned && !wasAligned) {
            view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY)
        }
        wasAligned = aligned
    }
    val ringColor by animateColorAsState(if (aligned) Color(0xFF2E7D32) else Navy, label = "ring")
    val glowColor by animateColorAsState(if (aligned) Color(0xFF4CAF50) else Sky, label = "glow")
    val tm = rememberTextMeasurer()
    val dark = MaterialTheme.colorScheme.background.let { (it.red + it.green + it.blue) < 1.2f }
    val face = if (dark) Color(0xFF181B34) else Color.White
    val tickC = if (dark) Color(0xFFB0B3C9) else Color(0xFF5A5E73)

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (acc <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("∞", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(10.dp))
                    Text("دقت قطب‌نما کم است. گوشی را چند بار به شکل عدد ۸ در هوا حرکت دهید و از وسایل فلزی و مغناطیسی دور شوید.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text(
            when {
                !got -> "در حال خواندن حسگرها…"
                aligned -> "رو به قبله هستید ✓"
                diff > 0 -> "${fa(abs(diff).roundToInt())}° به راست بچرخید"
                else -> "${fa(abs(diff).roundToInt())}° به چپ بچرخید"
            },
            fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium,
            color = if (aligned) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 8.dp),
        )
        Box(Modifier.fillMaxWidth().padding(20.dp).aspectRatio(1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = center; val R = size.minDimension / 2
                // هاله
                drawCircle(Brush.radialGradient(listOf(glowColor.copy(alpha = 0.35f), Color.Transparent), c, R), R, c)
                // حلقه بیرونی
                drawCircle(Brush.sweepGradient(listOf(ringColor, Sky, StarYellow, ringColor), c), R * 0.94f, c)
                drawCircle(face, R * 0.86f, c)
                // نشانگر ثابت بالا
                val tri = Path().apply {
                    moveTo(c.x, c.y - R * 0.99f); lineTo(c.x - R * 0.06f, c.y - R * 0.87f); lineTo(c.x + R * 0.06f, c.y - R * 0.87f); close()
                }
                drawPath(tri, if (aligned) Color(0xFF4CAF50) else StarYellow)
                rotate(-heading, c) {
                    for (d in 0 until 360 step 5) {
                        val major = d % 30 == 0
                        val r0 = R * (if (major) 0.74f else 0.79f); val r1 = R * 0.84f
                        val a = rad(d.toDouble() - 90)
                        drawLine(if (d % 90 == 0) Navy.copy(alpha = if (dark) 1f else 0.9f).let { if (dark) Sky else it } else tickC.copy(alpha = if (major) 0.9f else 0.45f),
                            Offset(c.x + r0 * cos(a).toFloat(), c.y + r0 * sin(a).toFloat()),
                            Offset(c.x + r1 * cos(a).toFloat(), c.y + r1 * sin(a).toFloat()),
                            if (major) 3f else 1.5f, StrokeCap.Round)
                    }
                    val names = listOf("ش" to 0, "ق" to 90, "ج" to 180, "غ" to 270)
                    for ((t, d) in names) {
                        val st = TextStyle(fontFamily = Vazir, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                            color = if (d == 0) HolidayRed else (if (dark) Color.White else Navy))
                        val l = tm.measure(t, st)
                        val a = rad(d.toDouble() - 90); val rr = R * 0.62f
                        val p = Offset(c.x + rr * cos(a).toFloat(), c.y + rr * sin(a).toFloat())
                        rotate(d.toFloat(), p) { drawText(l, topLeft = Offset(p.x - l.size.width / 2f, p.y - l.size.height / 2f)) }
                    }
                    // پیکان قبله
                    val qa = rad(qibla - 90)
                    val tip = Offset(c.x + R * 0.7f * cos(qa).toFloat(), c.y + R * 0.7f * sin(qa).toFloat())
                    val perp = rad(qibla)
                    val w = R * 0.07f
                    val arrow = Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(c.x + w * cos(perp).toFloat(), c.y + w * sin(perp).toFloat())
                        lineTo(c.x - w * cos(perp).toFloat(), c.y - w * sin(perp).toFloat())
                        close()
                    }
                    drawPath(arrow, Brush.linearGradient(listOf(Navy, if (aligned) Color(0xFF4CAF50) else Sky), c, tip))
                    // کعبه سر پیکان
                    val ks = R * 0.16f
                    val kc = Offset(c.x + R * 0.7f * cos(qa).toFloat(), c.y + R * 0.7f * sin(qa).toFloat())
                    rotate(-(-heading), kc) {
                        translate(kc.x - ks / 2, kc.y - ks / 2) {
                            drawRoundRect(Color(0xFF111111), size = Size(ks, ks), cornerRadius = androidx.compose.ui.geometry.CornerRadius(ks * 0.12f))
                            drawRect(Color(0xFFE0B300), topLeft = Offset(0f, ks * 0.22f), size = Size(ks, ks * 0.14f))
                        }
                    }
                }
                // مرکز
                drawCircle(Brush.linearGradient(listOf(Navy, Sky)), R * 0.1f, c)
                drawCircle(Color.White, R * 0.04f, c)
            }
        }
        Text("سمت فعلی گوشی: ${fa(heading.roundToInt())}°  •  انحراف مغناطیسی: ${fa(String.format(java.util.Locale.US, "%.1f", decl))}°",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("گوشی را صاف و افقی نگه دارید.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
