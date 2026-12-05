package ir.aboumansour.owghat

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL

// ---------------- اذان‌گوها ----------------

data class AzanVoice(val id: String, val label: String, val file: String, val bytes: Long) {
    val url: String get() = "$AZAN_BASE/$file"
}

private const val AZAN_BASE = "https://github.com/Aboumansour111/owghat-app/releases/download/azan-audio"

val AZAN_VOICES = listOf(
    AzanVoice("saeedi", "شیخ حبیب سعیدی", "azan_saeedi.m4a", 3_964_150),
    AzanVoice("hamami", "سید حسن حمامی", "azan_hamami.m4a", 1_978_728),
)

/** وقت‌هایی که اذان دارند: اندیس در PRAYER_KEYS */
val AZAN_PRAYERS = listOf(1 to "اذان صبح", 3 to "اذان ظهر", 6 to "اذان مغرب")

fun azanName(idx: Int) = AZAN_PRAYERS.firstOrNull { it.first == idx }?.second ?: "اذان"

object AzanPrefs {
    fun p(ctx: Context): SharedPreferences = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    fun voice(ctx: Context): String = p(ctx).getString("azan_voice", AZAN_VOICES[0].id)!!
    fun enabled(ctx: Context, idx: Int) = p(ctx).getBoolean("azan_on_$idx", false)
    fun anyEnabled(ctx: Context) = AZAN_PRAYERS.any { enabled(ctx, it.first) }
}

object AzanFiles {
    fun dir(ctx: Context) = File(ctx.filesDir, "azan").apply { mkdirs() }
    fun file(ctx: Context, v: AzanVoice) = File(dir(ctx), v.file)
    fun part(ctx: Context, v: AzanVoice) = File(dir(ctx), v.file + ".part")
    fun has(ctx: Context, v: AzanVoice) = file(ctx, v).let { it.exists() && it.length() > 10_000 }

    /** صدای انتخاب‌شده، یا اگر دانلود نشده، هر صدای دانلودشده دیگر */
    fun playable(ctx: Context): File? {
        val sel = AZAN_VOICES.firstOrNull { it.id == AzanPrefs.voice(ctx) }
        if (sel != null && has(ctx, sel)) return file(ctx, sel)
        return AZAN_VOICES.firstOrNull { has(ctx, it) }?.let { file(ctx, it) }
    }
}

// ---------------- زمان‌بندی ----------------

object AzanScheduler {
    const val ACTION_FIRE = "ir.aboumansour.owghat.AZAN_FIRE"
    const val ACTION_DAILY = "ir.aboumansour.owghat.AZAN_DAILY"
    private const val CACHE_DAYS = 8

    fun canExact(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    private fun fireIntent(ctx: Context, idx: Int, at: Long): PendingIntent {
        val i = Intent(ctx, AzanReceiver::class.java).setAction(ACTION_FIRE)
            .putExtra("idx", idx).putExtra("at", at)
        return PendingIntent.getBroadcast(ctx, 100 + idx, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** زمان‌های اذان چند روز آینده (UTC) برای شهر انتخاب‌شده، با حافظه پنهان برای وقتی که فایل شهر در دسترس نیست */
    fun upcoming(ctx: Context): List<Pair<Int, Long>> {
        val prefs = AzanPrefs.p(ctx)
        val fresh = runCatching {
            CityDb.load(ctx); Store.init(ctx)
            val ids = prefs.getString("downloaded", "")!!.split(',').filter { it.isNotBlank() }
            val id = prefs.getString("selected", null)?.takeIf { it in ids } ?: ids.firstOrNull()
            val city = cityById(id) ?: return@runCatching null
            val data = Store.loadCity(city.id) ?: return@runCatching null
            val off = (city.tz * 3_600_000).toLong()
            val today = epochDayOf(localNow(city.tz))
            val out = ArrayList<Pair<Int, Long>>()
            for (ed in today - 1..today + CACHE_DAYS) for (m in momentsOf(data, ed)) {
                if (AZAN_PRAYERS.any { it.first == m.idx }) out += m.idx to (m.at - off)
            }
            out.sortedBy { it.second }
        }.getOrNull()
        if (fresh != null) {
            prefs.edit().putString("azan_cache", fresh.joinToString(",") { "${it.first}:${it.second}" }).apply()
            return fresh
        }
        return prefs.getString("azan_cache", "")!!.split(',').mapNotNull {
            val p = it.split(':'); if (p.size != 2) null else (p[0].toIntOrNull() ?: return@mapNotNull null) to (p[1].toLongOrNull() ?: return@mapNotNull null)
        }
    }

    /** اذان بعدی که زمان‌بندی شده (برای نمایش در تنظیمات) */
    fun next(ctx: Context): Pair<Int, Long>? {
        val now = System.currentTimeMillis()
        return upcoming(ctx).firstOrNull { it.second > now + 1000 && AzanPrefs.enabled(ctx, it.first) }
    }

    @SuppressLint("MissingPermission")
    fun reschedule(ctx: Context) {
        val app = ctx.applicationContext
        val am = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()
        val list = if (AzanPrefs.anyEnabled(app)) upcoming(app) else emptyList()
        for ((idx, _) in AZAN_PRAYERS) {
            val pi = fireIntent(app, idx, 0)
            am.cancel(pi)
            if (!AzanPrefs.enabled(app, idx)) continue
            val at = list.firstOrNull { it.first == idx && it.second > now + 1000 }?.second ?: continue
            val p = fireIntent(app, idx, at)
            try {
                if (canExact(app)) {
                    val show = PendingIntent.getActivity(app, 99, Intent(app, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), p)
                } else if (Build.VERSION.SDK_INT >= 23) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
                } else am.set(AlarmManager.RTC_WAKEUP, at, p)
            } catch (_: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
            }
        }
        // بازبینی روزانه زمان‌ها
        val daily = PendingIntent.getBroadcast(app, 200, Intent(app, AzanReceiver::class.java).setAction(ACTION_DAILY),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.cancel(daily)
        if (AzanPrefs.anyEnabled(app)) {
            am.setInexactRepeating(AlarmManager.RTC_WAKEUP, now + AlarmManager.INTERVAL_HALF_DAY, AlarmManager.INTERVAL_DAY, daily)
        }
    }
}

class AzanReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val pending = goAsync()
        try {
            // بوت، به‌روزرسانی برنامه، تغییر ساعت/منطقه زمانی: ابزارک صفحه اصلی هم تازه شود
            if (intent.action != AzanScheduler.ACTION_FIRE && intent.action != AzanScheduler.ACTION_DAILY) {
                try { OwghatWidget.updateAll(ctx) } catch (_: Exception) { }
            }
            if (intent.action == AzanScheduler.ACTION_FIRE) {
                val idx = intent.getIntExtra("idx", -1)
                val at = intent.getLongExtra("at", 0L)
                val late = System.currentTimeMillis() - at
                if (idx >= 0 && AzanPrefs.enabled(ctx, idx) && late < 10 * 60_000L && AzanFiles.playable(ctx) != null) {
                    val s = Intent(ctx, AzanService::class.java).putExtra("idx", idx)
                    try {
                        if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(s) else ctx.startService(s)
                    } catch (_: Exception) { }
                }
            }
            AzanScheduler.reschedule(ctx)
        } finally {
            pending.finish()
        }
    }
}

// ---------------- پخش اذان ----------------

class AzanService : Service() {
    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { finish(); return START_NOT_STICKY }
        val idx = intent?.getIntExtra("idx", -1) ?: -1
        val n = buildNotification(this, idx)
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(NOTIF_ID, n)
        val f = AzanFiles.playable(this)
        if (f == null) { finish(); return START_NOT_STICKY }
        player?.release()
        try {
            val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            val am = getSystemService(AUDIO_SERVICE) as AudioManager
            if (Build.VERSION.SDK_INT >= 26) {
                focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attrs)
                    .setOnAudioFocusChangeListener { if (it == AudioManager.AUDIOFOCUS_LOSS) finish() }.build()
                    .also { am.requestAudioFocus(it) }
            }
            player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setWakeMode(this@AzanService, PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(f.absolutePath)
                setOnCompletionListener { finish() }
                setOnErrorListener { _, _, _ -> finish(); true }
                prepare()
                start()
            }
        } catch (_: Exception) { finish() }
        return START_NOT_STICKY
    }

    private fun finish() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        if (Build.VERSION.SDK_INT >= 26) focus?.let { (getSystemService(AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(it) }
        focus = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        runCatching { player?.release() }
        player = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "ir.aboumansour.owghat.AZAN_STOP"
        private const val NOTIF_ID = 1404
        private const val CHANNEL = "azan"

        fun buildNotification(ctx: Context, idx: Int): Notification {
            val nm = ctx.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(NotificationChannel(CHANNEL, "پخش اذان", NotificationManager.IMPORTANCE_HIGH).apply {
                    setSound(null, null); description = "اعلان هنگام پخش اذان"
                })
            }
            val stop = PendingIntent.getService(ctx, 1, Intent(ctx, AzanService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val open = PendingIntent.getActivity(ctx, 2, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val city = runCatching {
                CityDb.load(ctx); cityById(AzanPrefs.p(ctx).getString("selected", null))?.name
            }.getOrNull()
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, CHANNEL) else @Suppress("DEPRECATION") Notification.Builder(ctx)
            b.setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle("${azanName(idx)} — در حال پخش")
                .setContentText(if (city != null) "به افق $city" else "اوقات شرعی یمانی")
                .setContentIntent(open)
                .setDeleteIntent(stop)
                .setOngoing(true)
                .setCategory(Notification.CATEGORY_ALARM)
                .addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?, "توقف", stop).build())
            if (Build.VERSION.SDK_INT < 26) { @Suppress("DEPRECATION") b.setPriority(Notification.PRIORITY_HIGH) }
            return b.build()
        }
    }
}

// ---------------- وضعیت رابط کاربری: دانلود و پیش‌نمایش ----------------

data class VoiceDl(val done: Long = 0, val total: Long = 0, val running: Boolean = true, val error: String? = null)

object AzanState {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val jobs = HashMap<String, Job>()
    private lateinit var app: Context

    var voice by mutableStateOf(AZAN_VOICES[0].id)
    val enabled = mutableStateMapOf<Int, Boolean>()
    val downloaded = mutableStateMapOf<String, Boolean>()
    val dl = mutableStateMapOf<String, VoiceDl>()
    var playing by mutableStateOf<String?>(null)
    var nextText by mutableStateOf<String?>(null)
    var tick by mutableStateOf(0)
    private var preview: MediaPlayer? = null

    fun init(ctx: Context) {
        app = ctx.applicationContext
        voice = AzanPrefs.voice(app)
        for ((i, _) in AZAN_PRAYERS) enabled[i] = AzanPrefs.enabled(app, i)
        for (v in AZAN_VOICES) downloaded[v.id] = AzanFiles.has(app, v)
        refresh()
    }

    /** زمان‌بندی دوباره و به‌روز کردن متن «اذان بعدی» */
    fun refresh() {
        if (!::app.isInitialized) return
        scope.launch {
            val nx = withContext(Dispatchers.IO) { AzanScheduler.reschedule(app); AzanScheduler.next(app) }
            nextText = nx?.let { (idx, at) ->
                val tz = AppState.selectedCity?.tz ?: 3.5
                val local = at + (tz * 3_600_000).toLong()
                val mins = ((local % DAY_MS) / 60_000).toInt()
                val dayDiff = epochDayOf(local) - epochDayOf(localNow(tz))
                val day = when (dayDiff) { 0L -> "امروز"; 1L -> "فردا"; else -> "" }
                "${azanName(idx)} $day ساعت ${fa("${p2(mins / 60)}:${p2(mins % 60)}")}".replace("  ", " ")
            }
        }
    }

    fun hasAnyVoice() = downloaded.values.any { it }

    fun selectVoice(id: String) {
        voice = id
        AzanPrefs.p(app).edit().putString("azan_voice", id).apply()
    }

    fun setEnabled(idx: Int, on: Boolean) {
        enabled[idx] = on
        AzanPrefs.p(app).edit().putBoolean("azan_on_$idx", on).apply()
        refresh()
    }

    fun download(v: AzanVoice) {
        jobs[v.id]?.cancel()
        dl[v.id] = VoiceDl(total = v.bytes)
        jobs[v.id] = scope.launch {
            var lastErr: Exception? = null
            for (attempt in 0 until 4) {
                try {
                    withContext(Dispatchers.IO) { fetch(v) }
                    dl.remove(v.id)
                    downloaded[v.id] = true
                    refresh()
                    return@launch
                } catch (e: CancellationException) { throw e } catch (e: Exception) {
                    lastErr = e
                    delay(1500L * (attempt + 1))
                }
            }
            dl[v.id] = (dl[v.id] ?: VoiceDl()).copy(running = false,
                error = "دانلود ناموفق بود؛ مشکل در اتصال به اینترنت. اتصال را بررسی کرده و دوباره تلاش کنید." +
                    if (lastErr is IOException && lastErr.message?.startsWith("HTTP") == true) " (${lastErr.message})" else "")
        }
    }

    private suspend fun fetch(v: AzanVoice) = withContext(Dispatchers.IO) {
        val part = AzanFiles.part(app, v)
        var have = if (part.exists()) part.length() else 0L
        val c = URL(v.url).openConnection() as HttpURLConnection
        c.instanceFollowRedirects = true
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.setRequestProperty("User-Agent", "owghat-android")
        if (have > 0) c.setRequestProperty("Range", "bytes=$have-")
        try {
            val code = c.responseCode
            if (code == 416) { have = 0; part.delete(); throw IOException("HTTP 416") }
            if (code != 200 && code != 206) throw IOException("HTTP $code")
            if (code == 200) have = 0
            val len = c.contentLengthLong
            val total = if (len > 0) len + have else v.bytes
            RandomAccessFile(part, "rw").use { raf ->
                raf.setLength(have); raf.seek(have)
                c.inputStream.use { ins ->
                    val buf = ByteArray(32 * 1024)
                    var done = have
                    var lastUi = 0L
                    while (true) {
                        ensureActive()
                        val r = ins.read(buf); if (r < 0) break
                        raf.write(buf, 0, r); done += r
                        val now = System.currentTimeMillis()
                        if (now - lastUi > 150) {
                            lastUi = now
                            val d = done
                            scope.launch { dl[v.id]?.takeIf { it.running }?.let { dl[v.id] = it.copy(done = d, total = total) } }
                        }
                    }
                    if (len > 0 && done < total) throw IOException("incomplete")
                }
            }
            val f = AzanFiles.file(app, v)
            f.delete()
            if (!part.renameTo(f)) throw IOException("rename")
        } finally { c.disconnect() }
    }

    fun cancel(v: AzanVoice) { jobs[v.id]?.cancel(); dl.remove(v.id) }

    fun delete(v: AzanVoice) {
        if (playing == v.id) stopPreview()
        AzanFiles.file(app, v).delete(); AzanFiles.part(app, v).delete()
        downloaded[v.id] = false
        refresh()
    }

    fun togglePreview(v: AzanVoice) {
        if (playing == v.id) { stopPreview(); return }
        stopPreview()
        val f = AzanFiles.file(app, v); if (!f.exists()) return
        try {
            preview = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                setDataSource(f.absolutePath)
                setOnCompletionListener { stopPreview() }
                prepare(); start()
            }
            playing = v.id
        } catch (_: Exception) { stopPreview() }
    }

    fun stopPreview() {
        runCatching { preview?.stop() }; runCatching { preview?.release() }
        preview = null; playing = null
    }
}

// ---------------- مجوزها و تنظیمات سیستم ----------------

fun needsNotifPermission(ctx: Context) = Build.VERSION.SDK_INT >= 33 &&
    ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

fun isIgnoringBattery(ctx: Context): Boolean {
    val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(ctx.packageName)
}

@SuppressLint("BatteryLife")
fun openBatterySettings(ctx: Context) {
    val tries = listOf(
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")),
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
    )
    for (i in tries) {
        try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: Exception) { }
    }
}

fun openExactAlarmSettings(ctx: Context) {
    if (Build.VERSION.SDK_INT < 31) return
    try {
        ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        try {
            ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) { }
    }
}
