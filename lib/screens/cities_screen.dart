import 'package:flutter/material.dart';

import '../services/app_state.dart';
import '../utils/persian.dart';
import 'city_picker_screen.dart';
import 'home_screen.dart';

class CitiesScreen extends StatelessWidget {
  const CitiesScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: appState,
      builder: (context, _) {
        final scheme = Theme.of(context).colorScheme;
        final cities = appState.downloadedCities;
        return Scaffold(
          appBar: AppBar(title: const Text('شهرها و تنظیمات')),
          floatingActionButton: FloatingActionButton.extended(
            onPressed: () => Navigator.of(context).push(
                MaterialPageRoute(builder: (_) => const ProvincePickerScreen())),
            icon: const Icon(Icons.add_location_alt_outlined),
            label: const Text('افزودن شهر'),
          ),
          body: ListView(
            padding: const EdgeInsets.fromLTRB(12, 0, 12, 96),
            children: [
              Padding(
                padding: const EdgeInsets.fromLTRB(8, 8, 8, 4),
                child: Text('شهرهای دانلودشده',
                    style: TextStyle(fontWeight: FontWeight.w700, color: scheme.primary)),
              ),
              for (final c in cities)
                Card(
                  elevation: 0,
                  color: c.id == appState.settings.selectedCityId
                      ? scheme.primaryContainer
                      : scheme.surfaceContainerHighest.withValues(alpha: 0.5),
                  child: ListTile(
                    onTap: () => appState.selectCity(c.id),
                    leading: Icon(c.id == appState.settings.selectedCityId
                        ? Icons.radio_button_checked
                        : Icons.radio_button_unchecked),
                    title: Text('${c.name} (${c.province})'),
                    subtitle: Builder(builder: (_) {
                      final d = appState.cityData[c.id]!;
                      final last = d.lastDate;
                      return Text(
                          '${toFa(d.days.length)} روز • تا ${last == null ? '-' : jalaliLong(last)}',
                          style: const TextStyle(fontSize: 12));
                    }),
                    trailing: PopupMenuButton<String>(
                      onSelected: (v) async {
                        if (v == 'refresh') {
                          Navigator.of(context).push(MaterialPageRoute(
                              builder: (_) => DownloadScreen(
                                  city: c, existing: appState.cityData[c.id])));
                        } else if (v == 'full') {
                          Navigator.of(context).push(MaterialPageRoute(
                              builder: (_) => DownloadScreen(city: c)));
                        } else if (v == 'delete') {
                          final ok = await showDialog<bool>(
                            context: context,
                            builder: (ctx) => AlertDialog(
                              title: const Text('حذف شهر'),
                              content: Text('داده‌های ${c.name} حذف شود؟'),
                              actions: [
                                TextButton(
                                    onPressed: () => Navigator.pop(ctx, false),
                                    child: const Text('انصراف')),
                                FilledButton(
                                    onPressed: () => Navigator.pop(ctx, true),
                                    child: const Text('حذف')),
                              ],
                            ),
                          );
                          if (ok == true) await appState.removeCity(c.id);
                        }
                      },
                      itemBuilder: (_) => const [
                        PopupMenuItem(value: 'refresh', child: Text('به‌روزرسانی (تکمیل یک سال آینده)')),
                        PopupMenuItem(value: 'full', child: Text('دانلود مجدد کامل')),
                        PopupMenuItem(value: 'delete', child: Text('حذف')),
                      ],
                    ),
                  ),
                ),
              const SizedBox(height: 16),
              Card(
                elevation: 0,
                color: scheme.surfaceContainerHighest.withValues(alpha: 0.5),
                child: Padding(
                  padding: const EdgeInsets.all(16),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Text('تنظیم تاریخ قمری',
                          style: TextStyle(fontWeight: FontWeight.w700)),
                      const SizedBox(height: 4),
                      Text(
                        'اگر تاریخ قمری نمایش‌داده‌شده با تقویم رسمی (رؤیت هلال) اختلاف دارد، آن را جابه‌جا کنید. مناسبت‌های قمری هم بر همین اساس جابه‌جا می‌شوند.',
                        style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant, height: 1.6),
                      ),
                      const SizedBox(height: 8),
                      Row(
                        children: [
                          IconButton.filledTonal(
                              onPressed: () => appState.setHijriOffset(appState.hijriOffset + 1),
                              icon: const Icon(Icons.add)),
                          Expanded(
                            child: Column(
                              children: [
                                Text(
                                    appState.hijriOffset == 0
                                        ? 'بدون جابه‌جایی'
                                        : '${toFa(appState.hijriOffset.abs())} روز ${appState.hijriOffset > 0 ? 'جلوتر' : 'عقب‌تر'}',
                                    style: const TextStyle(fontWeight: FontWeight.w700)),
                                Text('امروز: ${hijriLong(DateTime.now(), appState.hijriOffset)}',
                                    style: const TextStyle(fontSize: 12)),
                              ],
                            ),
                          ),
                          IconButton.filledTonal(
                              onPressed: () => appState.setHijriOffset(appState.hijriOffset - 1),
                              icon: const Icon(Icons.remove)),
                        ],
                      ),
                    ],
                  ),
                ),
              ),
            ],
          ),
        );
      },
    );
  }
}
