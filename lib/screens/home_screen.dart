import 'dart:async';
import 'dart:ui' show FontFeature;

import 'package:flutter/material.dart';
import 'package:shamsi_date/shamsi_date.dart';

import '../data/occasions.dart';
import '../services/app_state.dart';
import '../services/storage.dart';
import '../utils/persian.dart';
import '../utils/prayer_logic.dart';
import 'city_picker_screen.dart';

String jalaliLong(DateTime g) {
  final j = Jalali.fromDateTime(DateTime(g.year, g.month, g.day, 12));
  return '${jalaliWeekDayNames[j.weekDay - 1]} ${toFa(j.day)} ${jalaliMonthNames[j.month - 1]} ${toFa(j.year)}';
}

String hijriLong(DateTime g, int offset) {
  try {
    final h = hijriFor(g, offset);
    return '${toFa(h.hDay)} ${hijriMonthNames[h.hMonth - 1]} ${toFa(h.hYear)}';
  } catch (_) {
    return '';
  }
}

String gregorianLong(DateTime g) =>
    '${toFa(g.day)} ${gregorianMonthNames[g.month - 1]} ${toFa(g.year)}';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  Timer? _timer;
  DateTime _now = DateTime.now();

  @override
  void initState() {
    super.initState();
    _timer = Timer.periodic(const Duration(seconds: 1), (_) {
      if (mounted) setState(() => _now = DateTime.now());
    });
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: appState,
      builder: (context, _) {
        final city = appState.selectedCity;
        final data = appState.selectedData;
        if (city == null || data == null) return const SizedBox();
        return Scaffold(
          appBar: AppBar(
            title: const Text('اوقات شرعی یمانی'),
            actions: [
              IconButton(
                tooltip: 'تغییر شهر',
                icon: const Icon(Icons.swap_horiz),
                onPressed: () => _showCitySwitcher(context),
              ),
            ],
          ),
          body: _body(context, city.name, data),
        );
      },
    );
  }

  void _showCitySwitcher(BuildContext context) {
    showModalBottomSheet(
      context: context,
      showDragHandle: true,
      builder: (ctx) => SafeArea(
        child: ListView(
          shrinkWrap: true,
          children: [
            for (final c in appState.downloadedCities)
              ListTile(
                leading: Icon(c.id == appState.settings.selectedCityId
                    ? Icons.radio_button_checked
                    : Icons.radio_button_unchecked),
                title: Text(c.name),
                subtitle: Text(c.province),
                onTap: () {
                  appState.selectCity(c.id);
                  Navigator.pop(ctx);
                },
              ),
            ListTile(
              leading: const Icon(Icons.add_location_alt_outlined),
              title: const Text('افزودن شهر جدید'),
              onTap: () {
                Navigator.pop(ctx);
                Navigator.of(context).push(MaterialPageRoute(
                    builder: (_) => const ProvincePickerScreen()));
              },
            ),
          ],
        ),
      ),
    );
  }

  Widget _body(BuildContext context, String cityName, CityData data) {
    final scheme = Theme.of(context).colorScheme;
    final today = DateTime(_now.year, _now.month, _now.day);
    final todayTimes = data.days[dateKey(today)];
    final next = nextMoment(data, _now);
    final occasions = occasionsFor(today, hijriOffset: appState.hijriOffset);
    final isHoliday = isHolidayDate(today, hijriOffset: appState.hijriOffset);
    final last = data.lastDate;
    final daysLeft = last == null ? 0 : last.difference(today).inDays;

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 4, 16, 24),
      children: [
        // کارت تاریخ
        Card(
          elevation: 0,
          color: scheme.primaryContainer,
          child: Padding(
            padding: const EdgeInsets.all(18),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Icon(Icons.location_on, color: scheme.onPrimaryContainer, size: 20),
                    const SizedBox(width: 4),
                    Text(cityName,
                        style: TextStyle(
                            fontWeight: FontWeight.w700,
                            fontSize: 16,
                            color: scheme.onPrimaryContainer)),
                  ],
                ),
                const SizedBox(height: 10),
                Text(jalaliLong(today),
                    style: TextStyle(
                        fontSize: 22,
                        fontWeight: FontWeight.w700,
                        color: isHoliday ? Colors.red.shade700 : scheme.onPrimaryContainer)),
                const SizedBox(height: 6),
                Text(
                    '${hijriLong(today, appState.hijriOffset)}  •  ${gregorianLong(today)}',
                    style: TextStyle(color: scheme.onPrimaryContainer.withValues(alpha: 0.8))),
                if (occasions.isNotEmpty) ...[
                  const SizedBox(height: 10),
                  for (final o in occasions)
                    Padding(
                      padding: const EdgeInsets.only(top: 4),
                      child: Row(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Icon(Icons.event,
                              size: 18,
                              color: o.holiday ? Colors.red.shade700 : scheme.onPrimaryContainer),
                          const SizedBox(width: 6),
                          Expanded(
                            child: Text(
                              o.holiday ? '${o.title} (تعطیل رسمی)' : o.title,
                              style: TextStyle(
                                  color: o.holiday
                                      ? Colors.red.shade700
                                      : scheme.onPrimaryContainer,
                                  fontWeight: o.holiday ? FontWeight.w700 : FontWeight.w500),
                            ),
                          ),
                        ],
                      ),
                    ),
                ],
              ],
            ),
          ),
        ),
        if (todayTimes == null || daysLeft < 30) ...[
          const SizedBox(height: 8),
          Card(
            elevation: 0,
            color: scheme.errorContainer,
            child: ListTile(
              leading: Icon(Icons.warning_amber_rounded, color: scheme.onErrorContainer),
              title: Text(
                todayTimes == null
                    ? 'اوقات امروز ذخیره نشده است'
                    : 'داده‌های ذخیره‌شده فقط تا ${toFa(daysLeft)} روز دیگر کافی است',
                style: TextStyle(color: scheme.onErrorContainer),
              ),
              subtitle: Text('برای به‌روزرسانی به اینترنت متصل شوید و دانلود مجدد را بزنید.',
                  style: TextStyle(color: scheme.onErrorContainer)),
              trailing: IconButton(
                icon: Icon(Icons.refresh, color: scheme.onErrorContainer),
                onPressed: () {
                  final c = appState.selectedCity;
                  if (c == null) return;
                  Navigator.of(context).push(MaterialPageRoute(
                      builder: (_) => DownloadScreen(city: c, existing: data)));
                },
              ),
            ),
          ),
        ],
        if (next != null) ...[
          const SizedBox(height: 8),
          Card(
            elevation: 0,
            color: scheme.secondaryContainer,
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
              child: Row(
                children: [
                  Icon(Icons.timer_outlined, color: scheme.onSecondaryContainer, size: 30),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('وقت بعدی: ${prayerNames[next.key]}',
                            style: TextStyle(
                                color: scheme.onSecondaryContainer,
                                fontWeight: FontWeight.w700,
                                fontSize: 16)),
                        Text(
                            'ساعت ${toFa('${two(next.at.hour)}:${two(next.at.minute)}')}',
                            style: TextStyle(color: scheme.onSecondaryContainer)),
                      ],
                    ),
                  ),
                  Text(formatDuration(next.at.difference(_now)),
                      textDirection: TextDirection.ltr,
                      style: TextStyle(
                          fontSize: 24,
                          fontWeight: FontWeight.w700,
                          color: scheme.onSecondaryContainer,
                          fontFeatures: const [FontFeature.tabularFigures()])),
                ],
              ),
            ),
          ),
        ],
        const SizedBox(height: 8),
        if (todayTimes != null)
          Card(
            elevation: 0,
            color: scheme.surfaceContainerHighest.withValues(alpha: 0.5),
            child: Column(
              children: [
                for (final k in prayerKeys)
                  _timeRow(context, k, todayTimes[k] ?? '--:--',
                      next != null && next.key == k && next.dayKey == dateKey(today)),
              ],
            ),
          ),
        const SizedBox(height: 12),
        Text(
          'منبع: praytime-almahdyoon.com • ذخیره‌شده تا ${last == null ? '-' : jalaliLong(last)}',
          textAlign: TextAlign.center,
          style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant),
        ),
      ],
    );
  }

  Widget _timeRow(BuildContext context, String key, String time, bool highlight) {
    final scheme = Theme.of(context).colorScheme;
    return Container(
      margin: const EdgeInsets.symmetric(horizontal: 6, vertical: 3),
      decoration: BoxDecoration(
        color: highlight ? scheme.primary : Colors.transparent,
        borderRadius: BorderRadius.circular(14),
      ),
      child: ListTile(
        dense: false,
        leading: Icon(_iconFor(key), color: highlight ? scheme.onPrimary : scheme.primary),
        title: Text(prayerNames[key] ?? key,
            style: TextStyle(
                color: highlight ? scheme.onPrimary : scheme.onSurface,
                fontWeight: highlight ? FontWeight.w700 : FontWeight.w500)),
        trailing: Text(toFa(time),
            style: TextStyle(
                fontSize: 18,
                fontWeight: FontWeight.w700,
                color: highlight ? scheme.onPrimary : scheme.onSurface)),
      ),
    );
  }
}

IconData iconForPrayer(String key) => _iconFor(key);

IconData _iconFor(String key) {
  switch (key) {
    case 'imsak':
      return Icons.nights_stay_outlined;
    case 'fajr':
      return Icons.brightness_4_outlined;
    case 'sunrise':
      return Icons.wb_twilight;
    case 'dhuhr':
      return Icons.wb_sunny;
    case 'aasr':
      return Icons.wb_sunny_outlined;
    case 'maghrib':
      return Icons.nightlight_outlined;
    case 'preferrableMaghrib':
      return Icons.brightness_3_outlined;
    case 'midnight':
      return Icons.dark_mode_outlined;
  }
  return Icons.access_time;
}
