import 'package:flutter/foundation.dart';

import '../data/cities.dart';
import 'storage.dart';

class AppState extends ChangeNotifier {
  AppSettings settings = AppSettings();
  final Map<String, CityData> cityData = {};
  bool loaded = false;

  City? get selectedCity => cityById(settings.selectedCityId);

  CityData? get selectedData =>
      settings.selectedCityId == null ? null : cityData[settings.selectedCityId];

  List<City> get downloadedCities => settings.downloaded
      .map(cityById)
      .whereType<City>()
      .where((c) => cityData.containsKey(c.id))
      .toList();

  int get hijriOffset => settings.hijriOffset;

  Future<void> init() async {
    settings = await Storage.loadSettings();
    for (final id in List<String>.from(settings.downloaded)) {
      final d = await Storage.loadCity(id);
      if (d != null) {
        cityData[id] = d;
      } else {
        settings.downloaded.remove(id);
      }
    }
    if (settings.selectedCityId != null &&
        !cityData.containsKey(settings.selectedCityId)) {
      settings.selectedCityId =
          settings.downloaded.isNotEmpty ? settings.downloaded.first : null;
    }
    loaded = true;
    notifyListeners();
  }

  Future<void> addCityData(CityData data, {bool select = true}) async {
    cityData[data.cityId] = data;
    if (!settings.downloaded.contains(data.cityId)) {
      settings.downloaded.add(data.cityId);
    }
    if (select || settings.selectedCityId == null) {
      settings.selectedCityId = data.cityId;
    }
    await Storage.saveSettings(settings);
    notifyListeners();
  }

  Future<void> selectCity(String id) async {
    settings.selectedCityId = id;
    await Storage.saveSettings(settings);
    notifyListeners();
  }

  Future<void> removeCity(String id) async {
    cityData.remove(id);
    settings.downloaded.remove(id);
    await Storage.deleteCity(id);
    if (settings.selectedCityId == id) {
      settings.selectedCityId =
          settings.downloaded.isNotEmpty ? settings.downloaded.first : null;
    }
    await Storage.saveSettings(settings);
    notifyListeners();
  }

  Future<void> setHijriOffset(int v) async {
    settings.hijriOffset = v.clamp(-3, 3).toInt();
    await Storage.saveSettings(settings);
    notifyListeners();
  }
}

final appState = AppState();
