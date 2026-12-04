import 'package:hijri/hijri_calendar.dart';
import 'package:shamsi_date/shamsi_date.dart';

/// مناسبت‌های رسمی تقویم ایران (به صورت آفلاین داخل برنامه)
class Occasion {
  final String title;
  final bool holiday;
  final bool lunar;
  const Occasion(this.title, {this.holiday = false, this.lunar = false});
}

class _Def {
  final int month;
  final int day;
  final String title;
  final bool holiday;
  const _Def(this.month, this.day, this.title, [this.holiday = false]);
}

/// مناسبت‌های خورشیدی (ماه، روز)
const List<_Def> _solar = [
  _Def(1, 1, 'جشن نوروز / آغاز سال نو', true),
  _Def(1, 2, 'عید نوروز', true),
  _Def(1, 3, 'عید نوروز', true),
  _Def(1, 4, 'عید نوروز', true),
  _Def(1, 12, 'روز جمهوری اسلامی', true),
  _Def(1, 13, 'روز طبیعت (سیزده‌به‌در)', true),
  _Def(1, 20, 'روز ملی فناوری هسته‌ای'),
  _Def(1, 25, 'روز بزرگداشت عطار نیشابوری'),
  _Def(1, 29, 'روز ارتش جمهوری اسلامی'),
  _Def(2, 1, 'روز بزرگداشت سعدی'),
  _Def(2, 3, 'روز بزرگداشت شیخ بهایی'),
  _Def(2, 12, 'روز معلم'),
  _Def(2, 25, 'روز بزرگداشت فردوسی'),
  _Def(2, 28, 'روز بزرگداشت خیام'),
  _Def(3, 3, 'فتح خرمشهر'),
  _Def(3, 14, 'رحلت امام خمینی', true),
  _Def(3, 15, 'قیام ۱۵ خرداد', true),
  _Def(4, 7, 'روز قوه قضاییه'),
  _Def(4, 14, 'روز قلم'),
  _Def(5, 8, 'روز بزرگداشت شیخ شهاب‌الدین سهروردی'),
  _Def(5, 14, 'صدور فرمان مشروطیت'),
  _Def(5, 17, 'روز خبرنگار'),
  _Def(6, 1, 'روز بزرگداشت ابوعلی سینا و روز پزشک'),
  _Def(6, 13, 'روز بزرگداشت ابوریحان بیرونی'),
  _Def(6, 31, 'آغاز هفته دفاع مقدس'),
  _Def(7, 7, 'روز آتش‌نشانی و ایمنی'),
  _Def(7, 8, 'روز بزرگداشت مولوی'),
  _Def(7, 20, 'روز بزرگداشت حافظ'),
  _Def(8, 13, 'روز ملی مبارزه با استکبار جهانی'),
  _Def(9, 16, 'روز دانشجو'),
  _Def(9, 30, 'شب یلدا'),
  _Def(10, 9, 'روز بصیرت و میثاق امت با ولایت'),
  _Def(11, 12, 'بازگشت امام خمینی به ایران و آغاز دهه فجر'),
  _Def(11, 22, 'پیروزی انقلاب اسلامی', true),
  _Def(12, 5, 'روز بزرگداشت خواجه نصیرالدین طوسی و روز مهندس'),
  _Def(12, 15, 'روز درختکاری'),
  _Def(12, 29, 'روز ملی شدن صنعت نفت', true),
];

/// مناسبت‌های قمری (ماه، روز). روز ۳۰ صفر به صورت ویژه (آخر صفر) محاسبه می‌شود.
const List<_Def> _lunar = [
  _Def(1, 1, 'آغاز سال هجری قمری'),
  _Def(1, 9, 'تاسوعای حسینی', true),
  _Def(1, 10, 'عاشورای حسینی', true),
  _Def(1, 12, 'شهادت امام زین‌العابدین (ع)'),
  _Def(2, 20, 'اربعین حسینی', true),
  _Def(2, 28, 'رحلت رسول اکرم (ص) و شهادت امام حسن مجتبی (ع)', true),
  _Def(3, 8, 'شهادت امام حسن عسکری (ع)', true),
  _Def(3, 17, 'میلاد رسول اکرم (ص) و امام جعفر صادق (ع)', true),
  _Def(5, 5, 'ولادت حضرت زینب (س) و روز پرستار'),
  _Def(6, 3, 'شهادت حضرت فاطمه زهرا (س)', true),
  _Def(6, 20, 'ولادت حضرت فاطمه زهرا (س) و روز زن'),
  _Def(7, 1, 'ولادت امام محمد باقر (ع)'),
  _Def(7, 13, 'ولادت امام علی (ع) و روز پدر', true),
  _Def(7, 27, 'مبعث رسول اکرم (ص)', true),
  _Def(8, 3, 'ولادت امام حسین (ع) و روز پاسدار'),
  _Def(8, 4, 'ولادت حضرت ابوالفضل (ع)'),
  _Def(8, 5, 'ولادت امام زین‌العابدین (ع)'),
  _Def(8, 15, 'ولادت حضرت قائم (عج) - نیمه شعبان', true),
  _Def(9, 1, 'آغاز ماه مبارک رمضان'),
  _Def(9, 15, 'ولادت امام حسن مجتبی (ع)'),
  _Def(9, 19, 'شب قدر و ضربت خوردن امام علی (ع)'),
  _Def(9, 21, 'شهادت امام علی (ع)', true),
  _Def(9, 23, 'شب قدر'),
  _Def(10, 1, 'عید سعید فطر', true),
  _Def(10, 2, 'تعطیل به مناسبت عید سعید فطر', true),
  _Def(10, 25, 'شهادت امام جعفر صادق (ع)', true),
  _Def(11, 1, 'ولادت حضرت معصومه (س) و روز دختران'),
  _Def(11, 11, 'ولادت امام رضا (ع)'),
  _Def(12, 9, 'روز عرفه'),
  _Def(12, 10, 'عید سعید قربان', true),
  _Def(12, 18, 'عید سعید غدیر خم', true),
];

/// تاریخ قمری با اعمال جابه‌جایی دستی (برای تطبیق با تقویم رسمی ایران)
HijriCalendar hijriFor(DateTime g, int offset) {
  final d = DateTime(g.year, g.month, g.day + offset, 12);
  return HijriCalendar.fromDate(d);
}

List<Occasion> occasionsFor(DateTime g, {int hijriOffset = 0}) {
  final j = Jalali.fromDateTime(DateTime(g.year, g.month, g.day, 12));
  final result = <Occasion>[];
  for (final d in _solar) {
    if (d.month == j.month && d.day == j.day) {
      result.add(Occasion(d.title, holiday: d.holiday));
    }
  }
  try {
    final h = hijriFor(g, hijriOffset);
    for (final d in _lunar) {
      if (d.month == h.hMonth && d.day == h.hDay) {
        result.add(Occasion(d.title, holiday: d.holiday, lunar: true));
      }
    }
    // شهادت امام رضا (ع): آخرین روز ماه صفر (۲۹ یا ۳۰)
    if (h.hMonth == 2 && h.hDay >= 29) {
      final next = hijriFor(DateTime(g.year, g.month, g.day + 1), hijriOffset);
      if (next.hMonth != 2) {
        result.add(const Occasion('شهادت امام رضا (ع)',
            holiday: true, lunar: true));
      }
    }
  } catch (_) {
    // خارج از بازه پشتیبانی تقویم قمری
  }
  return result;
}

bool isHolidayDate(DateTime g, {int hijriOffset = 0}) {
  final j = Jalali.fromDateTime(DateTime(g.year, g.month, g.day, 12));
  if (j.weekDay == 7) return true;
  return occasionsFor(g, hijriOffset: hijriOffset).any((o) => o.holiday);
}
