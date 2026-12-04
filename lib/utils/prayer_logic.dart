import '../services/storage.dart';
import 'persian.dart';

class PrayerMoment {
  final String key;
  final DateTime at;
  final String dayKey; // روزی که این وقت به آن تعلق دارد
  const PrayerMoment(this.key, this.at, this.dayKey);
}

DateTime? _parse(DateTime day, String hhmm) {
  final p = hhmm.trim().split(':');
  if (p.length < 2) return null;
  final h = int.tryParse(p[0]);
  final m = int.tryParse(p[1]);
  if (h == null || m == null) return null;
  return DateTime(day.year, day.month, day.day, h, m);
}

/// زمان‌های یک روز به صورت DateTime (نیمه‌شب شرعی بعد از ۰۰:۰۰ به روز بعد می‌رود)
List<PrayerMoment> momentsOf(CityData data, DateTime day) {
  final key = dateKey(day);
  final times = data.days[key];
  if (times == null) return [];
  final out = <PrayerMoment>[];
  for (final k in prayerKeys) {
    final v = times[k];
    if (v == null) continue;
    var t = _parse(day, v);
    if (t == null) continue;
    if (k == 'midnight' && t.hour < 12) t = t.add(const Duration(days: 1));
    out.add(PrayerMoment(k, t, key));
  }
  return out;
}

/// نزدیک‌ترین وقت شرعی پس از اکنون
PrayerMoment? nextMoment(CityData data, DateTime now) {
  final today = DateTime(now.year, now.month, now.day);
  final all = <PrayerMoment>[
    ...momentsOf(data, DateTime(today.year, today.month, today.day - 1)),
    ...momentsOf(data, today),
    ...momentsOf(data, DateTime(today.year, today.month, today.day + 1)),
  ]..sort((a, b) => a.at.compareTo(b.at));
  for (final m in all) {
    if (m.at.isAfter(now)) return m;
  }
  return null;
}
