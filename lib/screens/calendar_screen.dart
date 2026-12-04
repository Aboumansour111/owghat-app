import 'package:flutter/material.dart';
import 'package:shamsi_date/shamsi_date.dart';

import '../data/occasions.dart';
import '../services/app_state.dart';
import '../services/storage.dart';
import '../utils/persian.dart';
import 'home_screen.dart';

class CalendarScreen extends StatefulWidget {
  const CalendarScreen({super.key});

  @override
  State<CalendarScreen> createState() => _CalendarScreenState();
}

class _CalendarScreenState extends State<CalendarScreen> {
  late int _year;
  late int _month;

  @override
  void initState() {
    super.initState();
    _goToday();
  }

  void _goToday() {
    final j = Jalali.fromDateTime(DateTime.now());
    _year = j.year;
    _month = j.month;
  }

  void _shift(int delta) {
    setState(() {
      var m = _month + delta;
      var y = _year;
      while (m > 12) {
        m -= 12;
        y++;
      }
      while (m < 1) {
        m += 12;
        y--;
      }
      _year = y;
      _month = m;
    });
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: appState,
      builder: (context, _) => _build(context),
    );
  }

  Widget _build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final data = appState.selectedData;
    final offset = appState.hijriOffset;
    final first = Jalali(_year, _month, 1);
    final len = first.monthLength;
    final lead = first.weekDay - 1; // شنبه = ۱
    final now = DateTime.now();
    final todayKey = dateKey(now);

    // تاریخ‌های قمری و میلادی ابتدا و انتهای ماه برای عنوان
    final g1 = first.toDateTime();
    final gN = Jalali(_year, _month, len).toDateTime();
    String hijriRange = '';
    try {
      final h1 = hijriFor(g1, offset);
      final hN = hijriFor(gN, offset);
      hijriRange = h1.hMonth == hN.hMonth
          ? '${hijriMonthNames[h1.hMonth - 1]} ${toFa(h1.hYear)}'
          : '${hijriMonthNames[h1.hMonth - 1]} – ${hijriMonthNames[hN.hMonth - 1]} ${toFa(hN.hYear)}';
    } catch (_) {}
    final gregRange = g1.month == gN.month
        ? '${gregorianMonthNames[g1.month - 1]} ${toFa(g1.year)}'
        : '${gregorianMonthNames[g1.month - 1]} – ${gregorianMonthNames[gN.month - 1]} ${toFa(gN.year)}';

    final monthOccasions = <MapEntry<int, Occasion>>[];
    final cells = <Widget>[];
    for (var i = 0; i < lead; i++) {
      cells.add(const SizedBox());
    }
    for (var d = 1; d <= len; d++) {
      final j = Jalali(_year, _month, d);
      final g = j.toDateTime();
      final occ = occasionsFor(g, hijriOffset: offset);
      for (final o in occ) {
        monthOccasions.add(MapEntry(d, o));
      }
      final holiday = j.weekDay == 7 || occ.any((o) => o.holiday);
      final key = dateKey(g);
      final isToday = key == todayKey;
      final hasData = data?.days.containsKey(key) ?? false;
      int? hDay;
      try {
        hDay = hijriFor(g, offset).hDay;
      } catch (_) {}
      final dayColor = holiday ? Colors.red.shade600 : scheme.onSurface;
      cells.add(InkWell(
        borderRadius: BorderRadius.circular(12),
        onTap: () => _showDay(context, g, data),
        child: Container(
          decoration: BoxDecoration(
            color: isToday ? scheme.primaryContainer : null,
            borderRadius: BorderRadius.circular(12),
            border: isToday ? Border.all(color: scheme.primary, width: 1.5) : null,
          ),
          child: Opacity(
            opacity: hasData ? 1 : 0.55,
            child: Column(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                Text(toFa(d),
                    style: TextStyle(
                        fontSize: 17, fontWeight: FontWeight.w700, color: dayColor)),
                Row(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Text(toFa(g.day),
                        style: TextStyle(fontSize: 9, color: scheme.onSurfaceVariant)),
                    if (hDay != null) ...[
                      const SizedBox(width: 4),
                      Text(toFa(hDay),
                          style: TextStyle(fontSize: 9, color: scheme.tertiary)),
                    ],
                  ],
                ),
                Container(
                  margin: const EdgeInsets.only(top: 2),
                  width: 5,
                  height: 5,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    color: occ.isEmpty
                        ? Colors.transparent
                        : (occ.any((o) => o.holiday) ? Colors.red.shade600 : scheme.primary),
                  ),
                ),
              ],
            ),
          ),
        ),
      ));
    }

    return Scaffold(
      appBar: AppBar(
        title: const Text('تقویم'),
        actions: [
          TextButton(
              onPressed: () => setState(_goToday), child: const Text('امروز')),
        ],
      ),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(12, 0, 12, 24),
        children: [
          Row(
            children: [
              IconButton(
                  tooltip: 'ماه قبل',
                  onPressed: () => _shift(-1),
                  icon: const Icon(Icons.chevron_right)),
              Expanded(
                child: Column(
                  children: [
                    Text('${jalaliMonthNames[_month - 1]} ${toFa(_year)}',
                        style: const TextStyle(fontSize: 20, fontWeight: FontWeight.w700)),
                    Text('$hijriRange  •  $gregRange',
                        style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant)),
                  ],
                ),
              ),
              IconButton(
                  tooltip: 'ماه بعد',
                  onPressed: () => _shift(1),
                  icon: const Icon(Icons.chevron_left)),
            ],
          ),
          const SizedBox(height: 8),
          Row(
            children: [
              for (var i = 0; i < 7; i++)
                Expanded(
                  child: Center(
                    child: Text(weekDayShort[i],
                        style: TextStyle(
                            fontWeight: FontWeight.w700,
                            color: i == 6 ? Colors.red.shade600 : scheme.primary)),
                  ),
                ),
            ],
          ),
          const SizedBox(height: 6),
          GridView.count(
            crossAxisCount: 7,
            shrinkWrap: true,
            physics: const NeverScrollableScrollPhysics(),
            mainAxisSpacing: 4,
            crossAxisSpacing: 4,
            childAspectRatio: 0.82,
            children: cells,
          ),
          const SizedBox(height: 12),
          if (monthOccasions.isNotEmpty)
            Card(
              elevation: 0,
              color: scheme.surfaceContainerHighest.withValues(alpha: 0.5),
              child: Padding(
                padding: const EdgeInsets.symmetric(vertical: 8),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Padding(
                      padding: const EdgeInsets.fromLTRB(16, 4, 16, 4),
                      child: Text('مناسبت‌های ${jalaliMonthNames[_month - 1]}',
                          style: TextStyle(
                              fontWeight: FontWeight.w700, color: scheme.primary)),
                    ),
                    for (final e in monthOccasions)
                      Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 3),
                        child: Text(
                          '${toFa(e.key)} ${jalaliMonthNames[_month - 1]}: ${e.value.title}${e.value.holiday ? ' (تعطیل)' : ''}',
                          style: TextStyle(
                              color: e.value.holiday ? Colors.red.shade600 : scheme.onSurface,
                              height: 1.5),
                        ),
                      ),
                  ],
                ),
              ),
            ),
          const SizedBox(height: 8),
          Text(
            'روزهای قرمز: جمعه و تعطیلات رسمی. تاریخ قمری به صورت محاسباتی است و ممکن است با تقویم رسمی یک روز اختلاف داشته باشد (قابل تنظیم در بخش شهرها).',
            style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant, height: 1.6),
          ),
        ],
      ),
    );
  }

  void _showDay(BuildContext context, DateTime g, CityData? data) {
    final scheme = Theme.of(context).colorScheme;
    final offset = appState.hijriOffset;
    final occ = occasionsFor(g, hijriOffset: offset);
    final holiday = isHolidayDate(g, hijriOffset: offset);
    final times = data?.days[dateKey(g)];
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      showDragHandle: true,
      builder: (ctx) => DraggableScrollableSheet(
        expand: false,
        initialChildSize: 0.7,
        maxChildSize: 0.95,
        builder: (ctx, controller) => ListView(
          controller: controller,
          padding: const EdgeInsets.fromLTRB(20, 0, 20, 24),
          children: [
            Text(jalaliLong(g),
                style: TextStyle(
                    fontSize: 20,
                    fontWeight: FontWeight.w700,
                    color: holiday ? Colors.red.shade600 : scheme.onSurface)),
            const SizedBox(height: 4),
            Text('${hijriLong(g, offset)}  •  ${gregorianLong(g)}',
                style: TextStyle(color: scheme.onSurfaceVariant)),
            if (appState.selectedCity != null)
              Text('شهر: ${appState.selectedCity!.name}',
                  style: TextStyle(color: scheme.onSurfaceVariant)),
            if (occ.isNotEmpty) ...[
              const SizedBox(height: 10),
              for (final o in occ)
                Padding(
                  padding: const EdgeInsets.only(top: 4),
                  child: Text('• ${o.title}${o.holiday ? ' (تعطیل رسمی)' : ''}',
                      style: TextStyle(
                          color: o.holiday ? Colors.red.shade600 : scheme.onSurface,
                          fontWeight: o.holiday ? FontWeight.w700 : FontWeight.w500)),
                ),
            ],
            const Divider(height: 28),
            if (times == null)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 16),
                child: Text('اوقات شرعی این روز ذخیره نشده است.',
                    textAlign: TextAlign.center,
                    style: TextStyle(color: scheme.onSurfaceVariant)),
              )
            else
              for (final k in prayerKeys)
                ListTile(
                  dense: true,
                  contentPadding: EdgeInsets.zero,
                  leading: Icon(iconForPrayer(k), color: scheme.primary),
                  title: Text(prayerNames[k] ?? k, style: const TextStyle(fontSize: 15)),
                  trailing: Text(toFa(times[k] ?? '--:--'),
                      style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w700)),
                ),
          ],
        ),
      ),
    );
  }
}
