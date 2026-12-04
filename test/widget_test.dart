import 'package:flutter_test/flutter_test.dart';
import 'package:owghat/utils/persian.dart';

void main() {
  test('persian digits', () {
    expect(toFa('12:05'), '۱۲:۰۵');
  });
}
