import 'dart:convert';
import 'dart:io';

import 'package:path_provider/path_provider.dart';

/// ترتیب و نام اوقات (مطابق ربات تلگرام)
const List<String> prayerKeys = [
  'imsak',
  'fajr',
  'sunrise',
  'dhuhr',
  'aasr',
  'maghrib',
  'preferrableMaghrib',
  'midnight',
];

const Map<String, String> prayerNames = {
  'imsak': 'امساک',
  'fajr': 'اذان صبح',
  'sunrise': 'طلوع آفتاب',
  'dhuhr': 'اذان ظهر',
  'aasr': 'اذان عصر',
  'maghrib': 'غروب خورشید',
  'preferrableMaghrib': 'اذان مغرب',
  'midnight': 'نیمه‌شب شرعی',
};

class CityData {
  final String cityId;
  DateTime updatedAt;

  /// کلید: yyyy-MM-dd  مقدار: نگاشت نام وقت به ساعت HH:mm
  final Map<String, Map<String, String>> days;

  CityData(this.cityId, this.updatedAt, this.days);

  factory CityData.fromJson(Map<String, dynamic> j) {
    final raw = (j['days'] as Map<String, dynamic>? ?? {});
    final days = <String, Map<String, String>>{};
    raw.forEach((k, v) {
      days[k] = Map<String, String>.from(
          (v as Map).map((a, b) => MapEntry(a.toString(), b.toString())));
    });
    return CityData(
      j['cityId'] as String,
      DateTime.tryParse(j['updatedAt']?.toString() ?? '') ?? DateTime.now(),
      days,
    );
  }

  Map<String, dynamic> toJson() => {
        'cityId': cityId,
        'updatedAt': updatedAt.toIso8601String(),
        'days': days,
      };

  /// آخرین روزی که داده دارد
  DateTime? get lastDate {
    if (days.isEmpty) return null;
    final keys = days.keys.toList()..sort();
    return DateTime.tryParse(keys.last);
  }

  DateTime? get firstDate {
    if (days.isEmpty) return null;
    final keys = days.keys.toList()..sort();
    return DateTime.tryParse(keys.first);
  }
}

class AppSettings {
  String? selectedCityId;
  List<String> downloaded;
  int hijriOffset;

  AppSettings({this.selectedCityId, List<String>? downloaded, this.hijriOffset = 0})
      : downloaded = downloaded ?? [];

  factory AppSettings.fromJson(Map<String, dynamic> j) => AppSettings(
        selectedCityId: j['selectedCityId'] as String?,
        downloaded: (j['downloaded'] as List? ?? []).map((e) => e.toString()).toList(),
        hijriOffset: (j['hijriOffset'] as num?)?.toInt() ?? 0,
      );

  Map<String, dynamic> toJson() => {
        'selectedCityId': selectedCityId,
        'downloaded': downloaded,
        'hijriOffset': hijriOffset,
      };
}

class Storage {
  static Future<Directory> _dir() async {
    final d = await getApplicationDocumentsDirectory();
    final dir = Directory('${d.path}/owghat');
    if (!await dir.exists()) await dir.create(recursive: true);
    return dir;
  }

  static Future<AppSettings> loadSettings() async {
    try {
      final f = File('${(await _dir()).path}/settings.json');
      if (await f.exists()) {
        return AppSettings.fromJson(
            jsonDecode(await f.readAsString()) as Map<String, dynamic>);
      }
    } catch (_) {}
    return AppSettings();
  }

  static Future<void> saveSettings(AppSettings s) async {
    final f = File('${(await _dir()).path}/settings.json');
    await f.writeAsString(jsonEncode(s.toJson()));
  }

  static Future<CityData?> loadCity(String id) async {
    try {
      final f = File('${(await _dir()).path}/times_$id.json');
      if (await f.exists()) {
        return CityData.fromJson(
            jsonDecode(await f.readAsString()) as Map<String, dynamic>);
      }
    } catch (_) {}
    return null;
  }

  static Future<void> saveCity(CityData data) async {
    final dir = await _dir();
    final tmp = File('${dir.path}/times_${data.cityId}.json.tmp');
    await tmp.writeAsString(jsonEncode(data.toJson()));
    await tmp.rename('${dir.path}/times_${data.cityId}.json');
  }

  static Future<void> deleteCity(String id) async {
    final f = File('${(await _dir()).path}/times_$id.json');
    if (await f.exists()) await f.delete();
  }
}
