package ir.aboumansour.owghat

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

/** ابزارک صفحه اصلی: تاریخ امروز و اوقات شرعی شهر انتخاب‌شده (بدون شمارش معکوس) */
class OwghatWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        render(ctx, mgr, ids)
        scheduleMidnight(ctx)
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        super.onReceive(ctx, intent)
        when (intent.action) {
            ACTION_MIDNIGHT, Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> updateAll(ctx)
        }
    }

    override fun onDisabled(ctx: Context) { cancelMidnight(ctx) }

    companion object {
        const val ACTION_MIDNIGHT = "ir.aboumansour.owghat.WIDGET_MIDNIGHT"
        private const val RC_MIDNIGHT = 300
        private val NAME_IDS = intArrayOf(R.id.w_n0, R.id.w_n1, R.id.w_n2, R.id.w_n3, R.id.w_n4, R.id.w_n5, R.id.w_n6, R.id.w_n7)
        private val TIME_IDS = intArrayOf(R.id.w_t0, R.id.w_t1, R.id.w_t2, R.id.w_t3, R.id.w_t4, R.id.w_t5, R.id.w_t6, R.id.w_t7)

        /** به‌روزرسانی همه نمونه‌های ابزارک (پس از تغییر شهر، ذخیره داده، بوت، تغییر ساعت/روز) */
        fun updateAll(context: Context) {
            val ctx = context.applicationContext
            val mgr = AppWidgetManager.getInstance(ctx) ?: return
            val ids = try { mgr.getAppWidgetIds(ComponentName(ctx, OwghatWidget::class.java)) } catch (_: Exception) { null }
            if (ids == null || ids.isEmpty()) { cancelMidnight(ctx); return }
            render(ctx, mgr, ids)
            scheduleMidnight(ctx)
        }

        /** شهر انتخاب‌شده (همان منطق AppState.init) */
        private fun selectedCity(ctx: Context): City? {
            CityDb.load(ctx); Store.init(ctx)
            val p = Store.prefs
            val ids = p.getString("downloaded", "")!!.split(',').filter { it.isNotBlank() && cityById(it) != null }
            val id = p.getString("selected", null)?.takeIf { it in ids } ?: ids.firstOrNull()
            return cityById(id)
        }

        private fun render(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
            val rv = RemoteViews(ctx.packageName, R.layout.widget_owghat)
            val ok = try { fill(ctx, rv) } catch (_: Exception) { false }
            if (!ok) {
                rv.setViewVisibility(R.id.w_grid, View.GONE)
                rv.setViewVisibility(R.id.w_empty, View.VISIBLE)
            }
            val open = PendingIntent.getActivity(ctx, 0,
                Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            rv.setOnClickPendingIntent(R.id.w_root, open)
            try { mgr.updateAppWidget(ids, rv) } catch (_: Exception) { }
        }

        private fun fill(ctx: Context, rv: RemoteViews): Boolean {
            val city = selectedCity(ctx)
            val ed = epochDayOf(localNow(city?.tz ?: 3.5))
            rv.setTextViewText(R.id.w_city, city?.name ?: ctx.getString(R.string.widget_label))
            rv.setTextViewText(R.id.w_shamsi, "${WEEKDAYS[faWeekday(ed)]} ${shamsiText(ed)}")
            rv.setTextViewText(R.id.w_greg, gregText(ed))
            if (city == null) return false
            val times = Store.loadCity(city.id)?.days?.get(dayKey(ed))
            if (times == null || times.size < PRAYER_NAMES.size) return false
            for (i in PRAYER_NAMES.indices) {
                rv.setTextViewText(NAME_IDS[i], PRAYER_NAMES[i])
                rv.setTextViewText(TIME_IDS[i], fmtHM(times[i]))
            }
            rv.setViewVisibility(R.id.w_grid, View.VISIBLE)
            rv.setViewVisibility(R.id.w_empty, View.GONE)
            return true
        }

        private fun midnightIntent(ctx: Context): PendingIntent =
            PendingIntent.getBroadcast(ctx, RC_MIDNIGHT,
                Intent(ctx, OwghatWidget::class.java).setAction(ACTION_MIDNIGHT),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        /** هشدار غیردقیق برای نیمه‌شب محلی شهر (بدون نیاز به مجوز تازه) */
        private fun scheduleMidnight(ctx: Context) {
            try {
                val tz = (try { selectedCity(ctx) } catch (_: Exception) { null })?.tz ?: 3.5
                val off = (tz * 3_600_000).toLong()
                val at = (epochDayOf(localNow(tz)) + 1) * DAY_MS - off + 5_000L
                val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                am.setAndAllowWhileIdle(AlarmManager.RTC, at, midnightIntent(ctx))
            } catch (_: Exception) { }
        }

        private fun cancelMidnight(ctx: Context) {
            try { (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(midnightIntent(ctx)) } catch (_: Exception) { }
        }
    }
}
