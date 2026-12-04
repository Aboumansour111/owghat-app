import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;
import 'package:shamsi_date/shamsi_date.dart';

import '../data/cities.dart';
import '../utils/persian.dart';
import 'storage.dart';

typedef ProgressCallback = void Function(int done, int total, String message);

class DownloadException implements Exception {
  final String message;
  DownloadException(this.message);
  @override
  String toString() => message;
}

/// دریافت اوقات شرعی از praytime-almahdyoon.com و ذخیره محلی
class Downloader {
  static const _base = 'https://www.praytime-almahdyoon.com/api/public/prayertimes';
  static const _headers = {
    'User-Agent': 'Mozilla/5.0',
    'Accept': 'application/json, text/plain, */*',
    'Referer': 'https://www.praytime-almahdyoon.com/',
    'Origin': 'https://www.praytime-almahdyoon.com',
  };

  final http.Client _client = http.Client();

  /// بازه لازم: از اول ماه شمسی جاری تا پایان ماه شمسی یک سال بعد
  static List<DateTime> requiredDates(DateTime now) {
    final today = DateTime(now.year, now.month, now.day, 12);
    final j = Jalali.fromDateTime(today);
    final start = Jalali(j.year, j.month, 1).toDateTime();
    final endBase = Jalali.fromDateTime(DateTime(today.year + 1, today.month, today.day, 12));
    final end = Jalali(endBase.year, endBase.month, endBase.monthLength).toDateTime();
    final list = <DateTime>[];
    var d = DateTime(start.year, start.month, start.day);
    final last = DateTime(end.year, end.month, end.day);
    while (!d.isAfter(last)) {
      list.add(d);
      d = DateTime(d.year, d.month, d.day + 1);
    }
    return list;
  }

  Map<String, String>? _parseDay(dynamic o) {
    if (o is! Map) return null;
    final m = <String, String>{};
    for (final k in prayerKeys) {
      final v = o[k];
      if (v == null) return null;
      m[k] = v.toString();
    }
    return m;
  }

  /// "dd/MM/yyyy" → yyyy-MM-dd
  String? _keyFromApiDate(String? s) {
    if (s == null) return null;
    final p = s.split('/');
    if (p.length != 3) return null;
    return '${p[2]}-${p[1].padLeft(2, '0')}-${p[0].padLeft(2, '0')}';
  }

  Future<dynamic> _getJson(String path, Map<String, String> params,
      {Duration timeout = const Duration(seconds: 25), int attempts = 3}) async {
    Object? lastErr;
    for (var i = 0; i < attempts; i++) {
      try {
        final uri = Uri.parse('$_base/$path').replace(queryParameters: params);
        final res = await _client.get(uri, headers: _headers).timeout(timeout);
        if (res.statusCode == 200) {
          return jsonDecode(utf8.decode(res.bodyBytes));
        }
        lastErr = 'HTTP ${res.statusCode}';
      } catch (e) {
        lastErr = e;
      }
      await Future.delayed(Duration(milliseconds: 600 * (i + 1)));
    }
    throw DownloadException('خطا در ارتباط با سرور: $lastErr');
  }

  Map<String, String> _common(City c) => {
        'latitude': c.lat.toString(),
        'longitude': c.lon.toString(),
        'timezone': c.timezone.toString(),
        'languageCode': 'en',
      };

  /// دانلود کامل یا تکمیل داده‌های ناقص یک شهر
  Future<CityData> download(City city, {CityData? existing, ProgressCallback? onProgress}) async {
    final now = DateTime.now();
    final needed = requiredDates(now);
    final neededKeys = needed.map(dateKey).toSet();
    final todayKey = dateKey(now);

    final days = <String, Map<String, String>>{};
    // داده‌های قبلی را (به جز روزهای گذشته‌ی خارج از بازه) نگه می‌داریم
    if (existing != null) {
      existing.days.forEach((k, v) {
        if (neededKeys.contains(k) || k.compareTo(todayKey) > 0) days[k] = v;
      });
    }

    var total = needed.length;
    var done = needed.where((d) => days.containsKey(dateKey(d))).length;
    onProgress?.call(done, total, 'در حال دریافت اوقات سال جاری…');

    // ۱) سرویس سالانه: اوقات کل سال میلادی جاری سرور را در یک درخواست می‌دهد
    if (done < total) {
      try {
        final data = await _getJson('year', {
          'year': now.year.toString(),
          ..._common(city),
        }, timeout: const Duration(seconds: 60), attempts: 2);
        if (data is List) {
          for (final o in data) {
            if (o is! Map) continue;
            final k = _keyFromApiDate(o['date']?.toString());
            final m = _parseDay(o);
            if (k != null && m != null && neededKeys.contains(k)) days[k] = m;
          }
        }
      } catch (_) {
        // اگر سرویس سالانه پاسخ نداد، همه روزها تک‌تک دریافت می‌شوند
      }
    }

    // ۲) روزهای باقی‌مانده (مثلاً سال بعد) را روزبه‌روز دریافت می‌کنیم
    final missing = needed.where((d) => !days.containsKey(dateKey(d))).toList();
    done = total - missing.length;
    onProgress?.call(done, total, 'در حال دریافت روزهای باقی‌مانده…');

    var failed = 0;
    var index = 0;
    Future<void> worker() async {
      while (true) {
        if (index >= missing.length) return;
        final d = missing[index++];
        try {
          final o = await _getJson('day', {
            'day': d.day.toString(),
            'month': d.month.toString(),
            'year': d.year.toString(),
            ..._common(city),
          });
          final m = _parseDay(o);
          if (m != null) {
            days[dateKey(d)] = m;
          } else {
            failed++;
          }
        } catch (_) {
          failed++;
        }
        done++;
        onProgress?.call(done, total, 'در حال دریافت روزهای باقی‌مانده…');
      }
    }

    await Future.wait(List.generate(6, (_) => worker()));

    final result = CityData(city.id, DateTime.now(), days);
    if (days.isNotEmpty) await Storage.saveCity(result);

    if (failed > 0) {
      throw PartialDownloadException(
          'دریافت ${toFa(failed)} روز ناموفق بود. اتصال اینترنت را بررسی کرده و دوباره تلاش کنید.',
          result);
    }
    return result;
  }

  void close() => _client.close();
}

class PartialDownloadException extends DownloadException {
  final CityData partial;
  PartialDownloadException(super.message, this.partial);
}
