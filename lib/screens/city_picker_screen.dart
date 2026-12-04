import 'package:flutter/material.dart';

import '../data/cities.dart';
import '../services/app_state.dart';
import '../services/downloader.dart';
import '../services/storage.dart';
import '../utils/persian.dart';

/// مرحله ۱: انتخاب استان
class ProvincePickerScreen extends StatelessWidget {
  final bool firstRun;
  const ProvincePickerScreen({super.key, this.firstRun = false});

  @override
  Widget build(BuildContext context) {
    final provinces = buildProvinces();
    final scheme = Theme.of(context).colorScheme;
    final children = <Widget>[];
    if (firstRun) {
      children.add(Padding(
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 8),
        child: Card(
          color: scheme.primaryContainer,
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('خوش آمدید',
                    style: TextStyle(
                        fontSize: 18,
                        fontWeight: FontWeight.w700,
                        color: scheme.onPrimaryContainer)),
                const SizedBox(height: 6),
                Text(
                  'استان و شهر خود را انتخاب کنید. اوقات شرعی یک سال آینده یک‌بار دانلود می‌شود و پس از آن برنامه بدون اینترنت کار می‌کند.',
                  style: TextStyle(color: scheme.onPrimaryContainer, height: 1.6),
                ),
              ],
            ),
          ),
        ),
      ));
    }
    String? lastCountry;
    for (final p in provinces) {
      if (p.country != lastCountry) {
        lastCountry = p.country;
        children.add(Padding(
          padding: const EdgeInsets.fromLTRB(24, 16, 24, 4),
          child: Text(p.country,
              style: TextStyle(
                  color: scheme.primary, fontWeight: FontWeight.w700, fontSize: 15)),
        ));
      }
      children.add(ListTile(
        leading: CircleAvatar(
          backgroundColor: scheme.secondaryContainer,
          child: Icon(Icons.map_outlined, color: scheme.onSecondaryContainer),
        ),
        title: Text(p.name),
        subtitle: Text('${toFa(p.cities.length)} شهر'),
        trailing: const Icon(Icons.chevron_left),
        onTap: () => Navigator.of(context).push(MaterialPageRoute(
            builder: (_) => CityListScreen(province: p))),
      ));
    }
    children.add(const SizedBox(height: 24));
    return Scaffold(
      appBar: AppBar(title: Text(firstRun ? 'اوقات شرعی یمانی' : 'انتخاب استان')),
      body: ListView(children: children),
    );
  }
}

/// مرحله ۲: انتخاب شهر
class CityListScreen extends StatelessWidget {
  final Province province;
  const CityListScreen({super.key, required this.province});

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Scaffold(
      appBar: AppBar(title: Text('استان ${province.name}')),
      body: ListView(
        children: [
          for (final c in province.cities)
            ListTile(
              leading: CircleAvatar(
                backgroundColor: scheme.tertiaryContainer,
                child: Icon(Icons.location_on_outlined,
                    color: scheme.onTertiaryContainer),
              ),
              title: Text(c.name),
              subtitle: Text(appState.cityData.containsKey(c.id)
                  ? 'دانلود شده'
                  : 'منطقه زمانی: ${toFa(c.timezone)}+'),
              trailing: const Icon(Icons.download_outlined),
              onTap: () async {
                if (appState.cityData.containsKey(c.id)) {
                  await appState.selectCity(c.id);
                  if (context.mounted) {
                    Navigator.of(context).popUntil((r) => r.isFirst);
                  }
                  return;
                }
                Navigator.of(context).push(MaterialPageRoute(
                    builder: (_) => DownloadScreen(city: c)));
              },
            ),
        ],
      ),
    );
  }
}

/// دانلود اوقات با نمایش پیشرفت و امکان تلاش مجدد
class DownloadScreen extends StatefulWidget {
  final City city;
  final CityData? existing;
  const DownloadScreen({super.key, required this.city, this.existing});

  @override
  State<DownloadScreen> createState() => _DownloadScreenState();
}

class _DownloadScreenState extends State<DownloadScreen> {
  int _done = 0;
  int _total = 0;
  String _message = 'در حال آماده‌سازی…';
  String? _error;
  CityData? _partial;
  bool _running = false;

  @override
  void initState() {
    super.initState();
    _start();
  }

  Future<void> _start() async {
    setState(() {
      _running = true;
      _error = null;
    });
    final dl = Downloader();
    try {
      final data = await dl.download(
        widget.city,
        existing: _partial ?? widget.existing,
        onProgress: (d, t, m) {
          if (mounted) {
            setState(() {
              _done = d;
              _total = t;
              _message = m;
            });
          }
        },
      );
      await appState.addCityData(data);
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(
            content: Text('اوقات شرعی ${widget.city.name} با موفقیت ذخیره شد')));
        Navigator.of(context).popUntil((r) => r.isFirst);
      }
    } on PartialDownloadException catch (e) {
      _partial = e.partial;
      if (mounted) setState(() => _error = e.message);
    } catch (e) {
      if (mounted) setState(() => _error = e.toString());
    } finally {
      dl.close();
      if (mounted) setState(() => _running = false);
    }
  }

  Future<void> _continueWithPartial() async {
    final p = _partial;
    if (p == null) return;
    await appState.addCityData(p);
    if (mounted) Navigator.of(context).popUntil((r) => r.isFirst);
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final progress = _total == 0 ? null : _done / _total;
    return PopScope(
      canPop: !_running,
      child: Scaffold(
        appBar: AppBar(title: Text('دانلود اوقات ${widget.city.name}')),
        body: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Icon(
                _error == null ? Icons.cloud_download_outlined : Icons.cloud_off_outlined,
                size: 72,
                color: _error == null ? scheme.primary : scheme.error,
              ),
              const SizedBox(height: 24),
              if (_error == null) ...[
                Text(_message, textAlign: TextAlign.center),
                const SizedBox(height: 16),
                ClipRRect(
                  borderRadius: BorderRadius.circular(8),
                  child: LinearProgressIndicator(value: progress, minHeight: 10),
                ),
                const SizedBox(height: 12),
                Text(
                  _total == 0
                      ? ''
                      : '${toFa(_done)} از ${toFa(_total)} روز (${toFa(((progress ?? 0) * 100).round())}٪)',
                  textAlign: TextAlign.center,
                ),
              ] else ...[
                Text(_error!,
                    textAlign: TextAlign.center,
                    style: TextStyle(color: scheme.error, height: 1.6)),
                const SizedBox(height: 24),
                FilledButton.icon(
                  onPressed: _running ? null : _start,
                  icon: const Icon(Icons.refresh),
                  label: const Text('تلاش مجدد'),
                ),
                if (_partial != null && _partial!.days.isNotEmpty) ...[
                  const SizedBox(height: 8),
                  OutlinedButton(
                    onPressed: _continueWithPartial,
                    child: Text(
                        'ادامه با ${toFa(_partial!.days.length)} روز دریافت‌شده'),
                  ),
                ],
              ],
            ],
          ),
        ),
      ),
    );
  }
}
