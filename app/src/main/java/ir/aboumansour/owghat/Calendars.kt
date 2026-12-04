package ir.aboumansour.owghat

import android.icu.util.IslamicCalendar
import android.icu.util.ULocale

data class YMD(val y: Int, val m: Int, val d: Int)

fun gToEpoch(y0: Int, m: Int, d: Int): Long {
    val y = if (m <= 2) y0 - 1 else y0
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val mp = (m + 9) % 12
    val doy = (153 * mp + 2) / 5 + d - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era.toLong() * 146097 + doe - 719468
}

fun epochToG(z0: Long): YMD {
    val z = z0 + 719468
    val era = (if (z >= 0) z else z - 146096) / 146097
    val doe = (z - era * 146097).toInt()
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = if (mp < 10) mp + 3 else mp - 9
    val y = yoe + era.toInt() * 400 + (if (m <= 2) 1 else 0)
    return YMD(y, m, d)
}

fun g2j(gy: Int, gm: Int, gd: Int): YMD {
    val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 355666 + 365 * gy + (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 399) / 400 + gd + gdm[gm - 1]
    var jy = -1595 + 33 * (days / 12053); days %= 12053
    jy += 4 * (days / 1461); days %= 1461
    if (days > 365) { jy += (days - 1) / 365; days = (days - 1) % 365 }
    return if (days < 186) YMD(jy, 1 + days / 31, 1 + days % 31)
    else YMD(jy, 7 + (days - 186) / 30, 1 + (days - 186) % 30)
}

fun j2g(jy0: Int, jm: Int, jd: Int): YMD {
    val jy = jy0 + 1595
    var days = -355668 + 365 * jy + (jy / 33) * 8 + ((jy % 33) + 3) / 4 + jd +
        (if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186)
    var gy = 400 * (days / 146097); days %= 146097
    if (days > 36524) { days--; gy += 100 * (days / 36524); days %= 36524; if (days >= 365) days++ }
    gy += 4 * (days / 1461); days %= 1461
    if (days > 365) { gy += (days - 1) / 365; days = (days - 1) % 365 }
    var gd = days + 1
    val leap = (gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0
    val sal = intArrayOf(0, 31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    var gm = 0
    while (gm < 13 && gd > sal[gm]) { gd -= sal[gm]; gm++ }
    return YMD(gy, gm, gd)
}

fun epochToJ(ed: Long): YMD { val g = epochToG(ed); return g2j(g.y, g.m, g.d) }
fun jToEpoch(jy: Int, jm: Int, jd: Int): Long { val g = j2g(jy, jm, jd); return gToEpoch(g.y, g.m, g.d) }
fun jMonthLen(jy: Int, jm: Int): Int = when {
    jm <= 6 -> 31
    jm <= 11 -> 30
    else -> (jToEpoch(jy + 1, 1, 1) - jToEpoch(jy, 12, 1)).toInt()
}

/** ۰ = شنبه ... ۶ = جمعه */
fun faWeekday(ed: Long): Int = (((ed % 7) + 7 + 5) % 7).toInt()

private val islamic: IslamicCalendar by lazy {
    IslamicCalendar(android.icu.util.TimeZone.getTimeZone("GMT"), ULocale("en")).apply {
        calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
    }
}

/** تاریخ قمری (ام‌القری) با جابه‌جایی دستی کاربر */
fun hijri(ed: Long, offset: Int): YMD = synchronized(islamic) {
    islamic.timeInMillis = (ed + offset) * DAY_MS + 43_200_000L
    YMD(islamic.get(IslamicCalendar.YEAR), islamic.get(IslamicCalendar.MONTH) + 1, islamic.get(IslamicCalendar.DAY_OF_MONTH))
}

fun fa(s: Any?): String {
    val str = s.toString(); val sb = StringBuilder(str.length)
    for (c in str) sb.append(if (c in '0'..'9') '۰' + (c - '0') else c)
    return sb.toString()
}

val J_MONTHS = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")
val WEEKDAYS = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
val WEEK_SHORT = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
val H_MONTHS = listOf("محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی", "جمادی‌الاول", "جمادی‌الثانی", "رجب", "شعبان", "رمضان", "شوال", "ذی‌القعده", "ذی‌الحجه")
val G_MONTHS = listOf("ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن", "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر")

fun shamsiText(ed: Long): String { val j = epochToJ(ed); return "${fa(j.d)} ${J_MONTHS[j.m - 1]} ${fa(j.y)}" }
fun hijriText(ed: Long, off: Int): String { val h = hijri(ed, off); return "${fa(h.d)} ${H_MONTHS[h.m - 1]} ${fa(h.y)}" }
fun gregText(ed: Long): String { val g = epochToG(ed); return "${fa(g.d)} ${G_MONTHS[g.m - 1]} ${fa(g.y)}" }

// ---------------- مناسبت‌ها ----------------
data class Occasion(val title: String, val holiday: Boolean, val lunar: Boolean)
private class D(val m: Int, val d: Int, val t: String, val h: Boolean = false)

private val SOLAR = listOf(
    D(1, 1, "جشن نوروز / آغاز سال نو", true),
    D(1, 2, "عید نوروز", true),
    D(1, 3, "عید نوروز", true),
    D(1, 4, "عید نوروز", true),
    D(1, 12, "روز جمهوری اسلامی", true),
    D(1, 13, "روز طبیعت (سیزده‌به‌در)", true),
    D(1, 20, "روز ملی فناوری هسته‌ای"),
    D(1, 25, "روز بزرگداشت عطار نیشابوری"),
    D(1, 29, "روز ارتش جمهوری اسلامی"),
    D(2, 1, "روز بزرگداشت سعدی"),
    D(2, 3, "روز بزرگداشت شیخ بهایی"),
    D(2, 12, "روز معلم"),
    D(2, 25, "روز بزرگداشت فردوسی"),
    D(2, 28, "روز بزرگداشت خیام"),
    D(3, 3, "فتح خرمشهر"),
    D(3, 14, "رحلت امام خمینی", true),
    D(3, 15, "قیام ۱۵ خرداد", true),
    D(4, 7, "روز قوه قضاییه"),
    D(4, 14, "روز قلم"),
    D(5, 8, "روز بزرگداشت شیخ شهاب‌الدین سهروردی"),
    D(5, 14, "صدور فرمان مشروطیت"),
    D(5, 17, "روز خبرنگار"),
    D(6, 1, "روز بزرگداشت ابوعلی سینا و روز پزشک"),
    D(6, 13, "روز بزرگداشت ابوریحان بیرونی"),
    D(6, 31, "آغاز هفته دفاع مقدس"),
    D(7, 7, "روز آتش‌نشانی و ایمنی"),
    D(7, 8, "روز بزرگداشت مولوی"),
    D(7, 20, "روز بزرگداشت حافظ"),
    D(8, 13, "روز ملی مبارزه با استکبار جهانی"),
    D(9, 16, "روز دانشجو"),
    D(9, 30, "شب یلدا"),
    D(10, 9, "روز بصیرت و میثاق امت با ولایت"),
    D(11, 12, "بازگشت امام خمینی به ایران و آغاز دهه فجر"),
    D(11, 22, "پیروزی انقلاب اسلامی", true),
    D(12, 5, "روز بزرگداشت خواجه نصیرالدین طوسی و روز مهندس"),
    D(12, 15, "روز درختکاری"),
    D(12, 29, "روز ملی شدن صنعت نفت", true)
)

private val LUNAR = listOf(
    D(1, 1, "آغاز سال هجری قمری"),
    D(1, 9, "تاسوعای حسینی", true),
    D(1, 10, "عاشورای حسینی", true),
    D(1, 12, "شهادت امام زین‌العابدین (ع)"),
    D(2, 20, "اربعین حسینی", true),
    D(2, 28, "رحلت رسول اکرم (ص) و شهادت امام حسن مجتبی (ع)", true),
    D(3, 8, "شهادت امام حسن عسکری (ع)", true),
    D(3, 17, "میلاد رسول اکرم (ص) و امام جعفر صادق (ع)", true),
    D(5, 5, "ولادت حضرت زینب (س) و روز پرستار"),
    D(6, 3, "شهادت حضرت فاطمه زهرا (س)", true),
    D(6, 20, "ولادت حضرت فاطمه زهرا (س) و روز زن"),
    D(7, 1, "ولادت امام محمد باقر (ع)"),
    D(7, 13, "ولادت امام علی (ع) و روز پدر", true),
    D(7, 27, "مبعث رسول اکرم (ص)", true),
    D(8, 3, "ولادت امام حسین (ع) و روز پاسدار"),
    D(8, 4, "ولادت حضرت ابوالفضل (ع)"),
    D(8, 5, "ولادت امام زین‌العابدین (ع)"),
    D(8, 15, "ولادت حضرت قائم (عج) - نیمه شعبان", true),
    D(9, 1, "آغاز ماه مبارک رمضان"),
    D(9, 15, "ولادت امام حسن مجتبی (ع)"),
    D(9, 19, "شب قدر و ضربت خوردن امام علی (ع)"),
    D(9, 21, "شهادت امام علی (ع)", true),
    D(9, 23, "شب قدر"),
    D(10, 1, "عید سعید فطر", true),
    D(10, 2, "تعطیل به مناسبت عید سعید فطر", true),
    D(10, 25, "شهادت امام جعفر صادق (ع)", true),
    D(11, 1, "ولادت حضرت معصومه (س) و روز دختران"),
    D(11, 11, "ولادت امام رضا (ع)"),
    D(12, 9, "روز عرفه"),
    D(12, 10, "عید سعید قربان", true),
    D(12, 18, "عید سعید غدیر خم", true)
)

fun occasionsFor(ed: Long, off: Int): List<Occasion> {
    val out = ArrayList<Occasion>(2)
    val j = epochToJ(ed)
    for (o in SOLAR) if (o.m == j.m && o.d == j.d) out += Occasion(o.t, o.h, false)
    try {
        val h = hijri(ed, off)
        for (o in LUNAR) if (o.m == h.m && o.d == h.d) out += Occasion(o.t, o.h, true)
        if (h.m == 2 && h.d >= 29 && hijri(ed + 1, off).m != 2) out += Occasion("شهادت امام رضا (ع)", true, true)
    } catch (_: Exception) { }
    return out
}

fun isHoliday(ed: Long, occ: List<Occasion>): Boolean = faWeekday(ed) == 6 || occ.any { it.holiday }
