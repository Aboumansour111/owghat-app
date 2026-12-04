import '../utils/persian.dart';

/// فهرست شهرها و استان‌ها (برگرفته از ربات تلگرام اوقات شرعی)
class City {
  final String id;
  final String name;
  final String province;
  final String country; // 'ایران' یا 'افغانستان'
  final double lat;
  final double lon;
  final double timezone;

  const City(this.id, this.name, this.province, this.country, this.lat,
      this.lon, this.timezone);
}

class Province {
  final String name;
  final String country;
  final List<City> cities;
  const Province(this.name, this.country, this.cities);
}

const String iran = 'ایران';
const String afghanistan = 'افغانستان';

const List<City> allCities = [
  City('arak', 'اراک', 'مرکزی', iran, 34.0873496, 49.7022387, 3.5),
  City('ardabil', 'اردبیل', 'اردبیل', iran, 38.24317569999999, 48.2976116, 3.5),
  City('urmia', 'ارومیه', 'آذربایجان غربی', iran, 37.5498061, 45.0786282, 3.5),
  City('isfahan', 'اصفهان', 'اصفهان', iran, 32.6538966, 51.66596560000001, 3.5),
  City('ahvaz', 'اهواز', 'خوزستان', iran, 31.3183272, 48.6706187, 3.5),
  City('ilam', 'ایلام', 'ایلام', iran, 33.6349736, 46.415281, 3.5),
  City('bojnurd', 'بجنورد', 'خراسان شمالی', iran, 37.4744863, 57.3233079, 3.5),
  City('bandarabbas', 'بندرعباس', 'هرمزگان', iran, 27.1962543, 56.2883647, 3.5),
  City('bushehr', 'بوشهر', 'بوشهر', iran, 28.9144913, 50.8279019, 3.5),
  City('birjand', 'بیرجند', 'خراسان جنوبی', iran, 32.8733165, 59.2162938, 3.5),
  City('tabriz', 'تبریز', 'آذربایجان شرقی', iran, 38.0791831, 46.2886732, 3.5),
  City('tehran', 'تهران', 'تهران', iran, 35.7218583, 51.3346954, 3.5),
  City('khorramabad', 'خرم‌آباد', 'لرستان', iran, 33.4646833, 48.33896439999999, 3.5),
  City('rasht', 'رشت', 'گیلان', iran, 37.2712671, 49.5920736, 3.5),
  City('zahedan', 'زاهدان', 'سیستان و بلوچستان', iran, 29.4893049, 60.8639982, 3.5),
  City('zanjan', 'زنجان', 'زنجان', iran, 36.6830045, 48.5087209, 3.5),
  City('sari', 'ساری', 'مازندران', iran, 36.5658729, 53.0586328, 3.5),
  City('semnan', 'سمنان', 'سمنان', iran, 35.5767039, 53.3949167, 3.5),
  City('sanandaj', 'سنندج', 'کردستان', iran, 35.3118606, 46.9963942, 3.5),
  City('shahrekord', 'شهرکرد', 'چهارمحال و بختیاری', iran, 32.3274483, 50.8649748, 3.5),
  City('shiraz', 'شیراز', 'فارس', iran, 29.5926119, 52.5835646, 3.5),
  City('qazvin', 'قزوین', 'قزوین', iran, 36.2795045, 50.0045669, 3.5),
  City('qom', 'قم', 'قم', iran, 34.6415764, 50.8746035, 3.5),
  City('karaj', 'کرج', 'البرز', iran, 35.8438581, 50.97149950000001, 3.5),
  City('kerman', 'کرمان', 'کرمان', iran, 30.2839379, 57.0833628, 3.5),
  City('kermanshah', 'کرمانشاه', 'کرمانشاه', iran, 34.3276924, 47.0777685, 3.5),
  City('gorgan', 'گرگان', 'گلستان', iran, 36.8418265, 54.4333563, 3.5),
  City('mashhad', 'مشهد', 'خراسان رضوی', iran, 36.2972006, 59.60669, 3.5),
  City('hamedan', 'همدان', 'همدان', iran, 34.7983275, 48.5148102, 3.5),
  City('yasuj', 'یاسوج', 'کهگیلویه و بویراحمد', iran, 30.6637542, 51.594851, 3.5),
  City('yazd', 'یزد', 'یزد', iran, 31.8974232, 54.3568562, 3.5),
  City('shushtar', 'شوشتر', 'خوزستان', iran, 32.0465314, 48.8550226, 3.5),
  City('garmsar', 'گرمسار', 'سمنان', iran, 35.2207116, 52.3390856, 3.5),
  City('azadshahr', 'آزادشهر', 'گلستان', iran, 37.08719440000001, 55.1738513, 3.5),
  City('torbatheydarieh', 'تربت حیدریه', 'خراسان رضوی', iran, 35.2874996, 59.22154759999999, 3.5),
  City('chenaran', 'چناران', 'خراسان رضوی', iran, 36.6380511, 59.1183681, 3.5),
  City('damghan', 'دامغان', 'سمنان', iran, 36.1629254, 54.33398030000001, 3.5),
  City('dezful', 'دزفول', 'خوزستان', iran, 32.3839747, 48.399618, 3.5),
  City('sabzevar', 'سبزوار', 'خراسان رضوی', iran, 36.2151823, 57.6678228, 3.5),
  City('shahrud', 'شاهرود', 'سمنان', iran, 36.4182558, 54.9691735, 3.5),
  City('golbahar', 'گلبهار', 'خراسان رضوی', iran, 36.5723656, 59.1928117, 3.5),
  City('mahshahr', 'ماهشهر', 'خوزستان', iran, 30.5549969, 49.187884, 3.5),
  City('malayer', 'ملایر', 'همدان', iran, 34.3031914, 48.8139903, 3.5),
  City('mianrud', 'میانرود', 'مازندران', iran, 36.513413, 52.4708823, 3.5),
  City('bamyan', 'بامیان', 'ولایت بامیان', afghanistan, 34.806916, 67.8222566, 4.5),
  City('ghazni', 'غزنی', 'ولایت غزنی', afghanistan, 33.5471303, 68.4221352, 4.5),
  City('kabul', 'کابل', 'ولایت کابل', afghanistan, 34.5553494, 69.207486, 4.5),
  City('herat', 'هرات', 'ولایت هرات', afghanistan, 34.352865, 62.20402869999999, 4.5),
];

City? cityById(String? id) {
  if (id == null) return null;
  for (final c in allCities) {
    if (c.id == id) return c;
  }
  return null;
}

/// گروه‌بندی شهرها بر اساس استان؛ استان‌های ایران به ترتیب الفبا و سپس افغانستان
List<Province> buildProvinces() {
  final map = <String, List<City>>{};
  final countryOf = <String, String>{};
  for (final c in allCities) {
    map.putIfAbsent(c.province, () => []).add(c);
    countryOf[c.province] = c.country;
  }
  final list = map.entries
      .map((e) => Province(
          e.key,
          countryOf[e.key]!,
          List<City>.from(e.value)
            ..sort((a, b) => faCompare(a.name, b.name))))
      .toList();
  list.sort((a, b) {
    if (a.country != b.country) return a.country == iran ? -1 : 1;
    return faCompare(a.name, b.name);
  });
  return list;
}
