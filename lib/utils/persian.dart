const _faDigits = ['۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹'];

/// تبدیل ارقام لاتین به فارسی
String toFa(Object? input) {
  final s = input.toString();
  final b = StringBuffer();
  for (final ch in s.split('')) {
    final code = ch.codeUnitAt(0);
    if (code >= 48 && code <= 57) {
      b.write(_faDigits[code - 48]);
    } else {
      b.write(ch);
    }
  }
  return b.toString();
}

const jalaliMonthNames = [
  'فروردین', 'اردیبهشت', 'خرداد', 'تیر', 'مرداد', 'شهریور',
  'مهر', 'آبان', 'آذر', 'دی', 'بهمن', 'اسفند',
];

/// weekDay در shamsi_date: ۱ = شنبه ... ۷ = جمعه
const jalaliWeekDayNames = [
  'شنبه', 'یکشنبه', 'دوشنبه', 'سه‌شنبه', 'چهارشنبه', 'پنجشنبه', 'جمعه',
];

const weekDayShort = ['ش', 'ی', 'د', 'س', 'چ', 'پ', 'ج'];

const hijriMonthNames = [
  'محرم', 'صفر', 'ربیع‌الاول', 'ربیع‌الثانی', 'جمادی‌الاول', 'جمادی‌الثانی',
  'رجب', 'شعبان', 'رمضان', 'شوال', 'ذی‌القعده', 'ذی‌الحجه',
];

const gregorianMonthNames = [
  'ژانویه', 'فوریه', 'مارس', 'آوریل', 'مه', 'ژوئن',
  'ژوئیه', 'اوت', 'سپتامبر', 'اکتبر', 'نوامبر', 'دسامبر',
];

const _faAlphabet = 'آابپتثجچحخدذرزژسشصضطظعغفقکگلمنوهی';

/// مقایسه بر اساس ترتیب الفبای فارسی
int faCompare(String a, String b) {
  int rank(String ch) {
    final i = _faAlphabet.indexOf(ch);
    return i < 0 ? 1000 + ch.codeUnitAt(0) : i;
  }

  final la = a.length, lb = b.length;
  for (var i = 0; i < la && i < lb; i++) {
    final r = rank(a[i]) - rank(b[i]);
    if (r != 0) return r;
  }
  return la - lb;
}

String two(int n) => n.toString().padLeft(2, '0');

/// کلید تاریخ میلادی به صورت yyyy-MM-dd
String dateKey(DateTime d) => '${d.year}-${two(d.month)}-${two(d.day)}';

DateTime dateOnly(DateTime d) => DateTime(d.year, d.month, d.day);

/// قالب‌بندی مدت زمان شمارش معکوس
String formatDuration(Duration d) {
  if (d.isNegative) d = Duration.zero;
  final h = d.inHours;
  final m = d.inMinutes % 60;
  final s = d.inSeconds % 60;
  return toFa('${two(h)}:${two(m)}:${two(s)}');
}
