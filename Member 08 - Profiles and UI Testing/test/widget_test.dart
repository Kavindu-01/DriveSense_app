import 'dart:convert';
import 'dart:io';
import 'dart:ui' as ui;

import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:drivesense_app/main.dart';
import 'package:drivesense_app/l10n/app_words.dart';
import 'package:drivesense_app/services/device_monitor.dart';
import 'package:drivesense_app/screens/release_ui.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  final calls = <String>[];
  late Map<String, dynamic> saved;
  late Map<String, dynamic> snapshot;
  setUpAll(() async {
    final font = FontLoader('NotoSinhala')
      ..addFont(rootBundle.load('assets/fonts/NotoSansSinhala.ttf'));
    await font.load();
    final icons = FontLoader('MaterialIcons')
      ..addFont(rootBundle.load('fonts/MaterialIcons-Regular.otf'));
    await icons.load();
  });
  setUp(() {
    calls.clear();
    saved = {
      'vehicle': 'motorcycle',
      'camera': true,
      'autoDispatch': false,
      'onboarded': true,
      'languageChosen': true,
      'language': 'en',
      'smsLanguage': 'en',
      'resumeChecks': false,
      'volume': 0.8,
      'countdown': 30,
    };
    snapshot = {
      'running': false,
      'countdown': -1,
      'hotspots': [],
      'route': [],
      'cameraPhase': 'idle',
    };
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(DeviceMonitor.channel, (call) async {
          calls.add(call.method);
          switch (call.method) {
            case 'settings':
              return jsonEncode(saved);
            case 'saveSettings':
              saved = Map<String, dynamic>.from(
                jsonDecode(call.arguments as String) as Map,
              );
              return true;
            case 'snapshot':
              return jsonEncode(snapshot);
            case 'history':
              return jsonEncode({'trips': [], 'events': []});
            default:
              return true;
          }
        });
  });
  tearDown(
    () => TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(DeviceMonitor.channel, null),
  );
  Future<void> phone(WidgetTester tester) async {
    tester.view.physicalSize = const Size(392, 852);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    await tester.pumpWidget(
      const RepaintBoundary(key: ValueKey('capture'), child: DriveSenseApp()),
    );
    await tester.pumpAndSettle();
  }

  Future<void> capture(WidgetTester tester, String name) async {
    await tester.runAsync(() async {
      final boundary = tester.renderObject<RenderRepaintBoundary>(
        find.byKey(const ValueKey('capture')),
      );
      final image = await boundary.toImage(pixelRatio: 1);
      final data = await image.toByteData(format: ui.ImageByteFormat.png);
      final dir = Directory('releases/previews')..createSync(recursive: true);
      File('${dir.path}/$name.png')
          .writeAsBytesSync(data!.buffer.asUint8List());
      image.dispose();
    });
  }

  testWidgets('Home uses simple controls without demo journeys', (
    tester,
  ) async {
    await phone(tester);
    expect(find.text('Safety checks are off'), findsOneWidget);
    expect(find.text('Current speed'), findsOneWidget);
    expect(find.textContaining('FPS'), findsNothing);
    await capture(tester, 'home-english');
    await tester.tap(find.text('Trips'));
    await tester.pumpAndSettle();
    expect(find.text('Your first journey starts here'), findsOneWidget);
    expect(calls, isNot(contains('testCountdown')));
    await tester.pumpWidget(const SizedBox());
  });
  testWidgets('Sinhala switch leaves SMS language independent', (tester) async {
    await phone(tester);
    await tester.tap(find.text('Settings'));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const ValueKey('app-en')));
    await tester.pumpAndSettle();
    await tester.tap(find.text('සිංහල').last);
    await tester.pumpAndSettle();
    expect(saved['language'], 'si');
    expect(saved['smsLanguage'], 'en');
    expect(find.text('යෙදුමේ භාෂාව'), findsWidgets);
    expect(
      find.text('හඬින් දෙන දැනුම්දීම් ඉංග්‍රීසියෙන් ඇහෙයි.'),
      findsOneWidget,
    );
    await tester.tap(find.text('ගමන').last);
    await tester.pumpAndSettle();
    await capture(tester, 'home-sinhala');
    expect(find.text('ආරක්ෂක පරීක්ෂා නවත්වලා'), findsOneWidget);
    await tester.pumpWidget(const SizedBox());
  });
  testWidgets('First launch asks for language before permissions', (
    tester,
  ) async {
    saved['onboarded'] = false;
    saved['languageChosen'] = false;
    await phone(tester);
    expect(find.text('Choose your language'), findsOneWidget);
    expect(calls, isNot(contains('permissions')));
    await tester.tap(find.text('සිංහල'));
    await tester.pumpAndSettle();
    expect(find.text('පරිස්සමට ගමන යන්න'), findsOneWidget);
    expect(calls, isNot(contains('permissions')));
    await capture(tester, 'setup-sinhala');
    await tester.pumpWidget(const SizedBox());
  });
  testWidgets('Camera failure shows a useful message without exception text', (
    tester,
  ) async {
    snapshot['cameraPhase'] = 'failed';
    snapshot['issue'] = 'camera';
    await phone(tester);
    await tester.scrollUntilVisible(find.text('Check your camera'), 200);
    await tester.tap(find.text('Check your camera').last);
    await tester.pumpAndSettle();
    expect(find.text('The camera couldn’t start'), findsWidgets);
    expect(find.text('Try again'), findsOneWidget);
    expect(find.textContaining('getClass'), findsNothing);
    expect(calls, contains('retryCamera'));
    await tester.pumpWidget(const SizedBox());
  });
  testWidgets('Appearance follows the phone dark setting', (tester) async {
    tester.platformDispatcher.platformBrightnessTestValue = Brightness.dark;
    addTearDown(tester.platformDispatcher.clearPlatformBrightnessTestValue);
    await phone(tester);
    expect(
      Theme.of(tester.element(find.byType(Scaffold).first)).brightness,
      Brightness.dark,
    );
    await capture(tester, 'home-dark');
    await tester.pumpWidget(const SizedBox());
  });
  testWidgets('Emergency help requires confirmation before starting an alert', (
    tester,
  ) async {
    await phone(tester);
    await tester.scrollUntilVisible(find.text('Emergency help'), 300);
    await tester.tap(find.text('Emergency help'));
    await tester.pumpAndSettle();
    expect(find.text('Start an alert?'), findsOneWidget);
    expect(calls, isNot(contains('testCountdown')));
    await tester.tap(find.text('Cancel'));
    await tester.pumpAndSettle();
    expect(calls, isNot(contains('testCountdown')));
    await tester.pumpWidget(const SizedBox());
  });
  test('Both languages have complete nonempty wording', () {
    for (final entry in AppWords.phrases.entries) {
      expect(entry.value.length, 2, reason: entry.key);
      expect(
        entry.value.every((v) => v.trim().isNotEmpty),
        isTrue,
        reason: entry.key,
      );
      if (entry.key != 'version') {
        expect(
          RegExp(r'[\u0D80-\u0DFF]').hasMatch(entry.value[1]),
          isTrue,
          reason: entry.key,
        );
      }
    }
    expect(const AppWords('si')('cameraRest', {'seconds': 12}), contains('12'));
    expect(
      const AppWords('en')('cameraRest', {'seconds': 12}),
      'Next camera check in 12s',
    );
  });
  test('Device errors keep codes instead of exposing raw exceptions', () async {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(
          DeviceMonitor.channel,
          (_) async => throw PlatformException(
            code: 'device',
            message: 'getClass() on a null object reference',
          ),
        );
    final m = DeviceMonitor();
    expect(await m.command('start'), isNull);
    expect(m.error, 'device');
    expect(m.running, isFalse);
    m.dispose();
  });
  testWidgets('Small Sinhala screen and large text keep controls usable', (
    tester,
  ) async {
    saved['language'] = 'si';
    tester.platformDispatcher.textScaleFactorTestValue = 1.6;
    addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);
    await phone(tester);
    tester.view.physicalSize = const Size(320, 780);
    await tester.pumpAndSettle();
    expect(tester.takeException(), isNull);
    await capture(tester, 'home-sinhala-small');
    await tester.tap(find.text('සැකසුම්').last);
    await tester.pumpAndSettle();
    expect(tester.takeException(), isNull);
    await tester.pumpWidget(const SizedBox());
  });
  testWidgets(
    'Covered phone reports paused eyes and driving fallback honestly',
    (tester) async {
      snapshot.addAll({
        'cameraPhase': 'covered',
        'eyeChecksAvailable': false,
        'fatigueMode': 'driving_patterns',
        'speedValid': true,
        'speed': 30,
      });
      await phone(tester);
      await tester.scrollUntilVisible(
        find.text('Eye checks paused — phone covered'),
        150,
      );
      expect(find.text('Eye checks paused — phone covered'), findsOneWidget);
      expect(find.text('Your eyes can be checked'), findsNothing);
      expect(tester.takeException(), isNull);
      await tester.pumpWidget(const SizedBox());
    },
  );
  testWidgets(
    'Trip summary displays top average and moving minimum without a fabricated route',
    (tester) async {
      final m = DeviceMonitor();
      m.settings = saved;
      m.history = {'events': []};
      await tester.pumpWidget(
        RepaintBoundary(
          key: const ValueKey('capture'),
          child: MaterialApp(
            theme: driveTheme(Brightness.light),
            home: TripPage(
              monitor: m,
              trip: {
                'id': 1794733904037,
                'distance': 1200,
                'duration': 180,
                'topSpeed': 54,
                'averageSpeed': 24,
                'minimumSpeed': 6,
                'score': 100,
                'events': 0,
                'fatigue': 0,
              },
              route: const [],
            ),
          ),
        ),
      );
      await tester.pumpAndSettle();
      await tester.scrollUntilVisible(find.text('Lowest moving speed'), 150);
      expect(find.text('54.0 km/h'), findsOneWidget);
      expect(find.text('24.0 km/h'), findsOneWidget);
      expect(find.text('6.0 km/h'), findsOneWidget);
      expect(find.text('No route was saved'), findsOneWidget);
      expect(tester.takeException(), isNull);
      await capture(tester, 'trip-speeds');
      await tester.pumpWidget(const SizedBox());
      m.dispose();
    },
  );
  test(
    'Polling publishes one complete update rather than three partial redraws',
    () async {
      final m = DeviceMonitor();
      var updates = 0;
      m.addListener(() => updates++);
      await m.refresh();
      expect(updates, 1);
      m.dispose();
    },
  );
}
