import 'dart:convert';
import 'dart:io';

import 'package:drivesense_app/main.dart';
import 'package:drivesense_app/screens/release_ui.dart';
import 'package:drivesense_app/services/device_monitor.dart';
import 'package:flutter/material.dart';
import 'package:flutter_map/flutter_map.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  late DeviceMonitor monitor;
  late List<String> requests;
  setUpAll(() => initializeDateFormatting('si'));

  setUp(() {
    monitor = DeviceMonitor()..settings = {'language': 'en', 'onboarded': true};
    requests = [];
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(DeviceMonitor.channel, (call) async {
          requests.add(call.method);
          return switch (call.method) {
            'recentRoutes' => jsonEncode([
              [
                [6.8, 79.9],
                [6.83, 79.92],
                [6.86, 79.94],
              ],
              [
                [6.8001, 79.9],
                [6.83, 79.9201],
                [6.86, 79.9401],
              ],
              [
                [6.8, 79.9],
                [6.85, 79.85],
                [6.86, 79.94],
              ],
            ]),
            'settings' => jsonEncode(monitor.settings),
            'snapshot' => jsonEncode(monitor.state),
            'history' => '{"trips":[],"events":[]}',
            'tripEvents' => '[]',
            _ => true,
          };
        });
  });

  tearDown(() {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(DeviceMonitor.channel, null);
    monitor.dispose();
  });

  Widget screen(Widget child) => MaterialApp(
    theme: driveTheme(Brightness.light),
    home: Scaffold(body: child),
  );

  testWidgets(
    'Map combines repeats and keeps all 90 zones visible in overview',
    (tester) async {
      monitor.state['hotspots'] = jsonDecode(
        File('data/hotspots/crash_hotspots.json').readAsStringSync(),
      );
      await tester.pumpWidget(screen(MapViewPage(monitor: monitor)));
      await tester.pumpAndSettle();
      final circles = tester
          .widget<CircleLayer>(find.byType(CircleLayer))
          .circles;
      expect(circles.length, 90);
      expect(
        circles.every(
          (circle) => circle.radius == 100 && circle.useRadiusInMeter,
        ),
        isTrue,
      );
      expect(
        tester
            .widget<PolylineLayer>(find.byType(PolylineLayer))
            .polylines
            .length,
        2,
      );
      expect(
        tester.widget<JourneyMap>(find.byType(JourneyMap)).groups.first.count,
        2,
      );
      expect(find.byType(ChoiceChip), findsNothing);
      expect(find.text('Add location file'), findsNothing);
      expect(find.byTooltip('Katukurunda Junction'), findsNothing);
      await tester.tap(find.byTooltip('Show all hotspot zones'));
      await tester.pumpAndSettle();
      expect(
        tester.widget<JourneyMap>(find.byType(JourneyMap)).overview,
        isTrue,
      );
    },
  );

  testWidgets(
    'Long trip score shows a separate unavailable fatigue assessment',
    (tester) async {
      final trip = <String, dynamic>{
        'id': 1,
        'scoreVersion': 3,
        'scoreStatus': 'provisional',
        'duration': 3600,
        'distance': 27000,
        'score': 94,
        'gpsObservedSeconds': 1800,
        'eyeObservedSeconds': 0,
        'safetyScore': 95,
        'smoothnessScore': 90,
        'events': 2,
        'fatigue': 0,
      };
      await tester.pumpWidget(
        MaterialApp(
          home: TripPage(monitor: monitor, trip: trip, route: const []),
        ),
      );
      await tester.pumpAndSettle();
      await tester.scrollUntilVisible(find.text('94'), 180);
      expect(find.text('94'), findsOneWidget);
      await tester.scrollUntilVisible(
        find.text('Fatigue coverage unavailable'),
        180,
      );
      expect(find.text('Scored 0:30:00 of 1:00:00'), findsOneWidget);
    },
  );

  for (final language in ['en', 'si']) {
    testWidgets(
      'Release settings and help render in $language without practice actions',
      (tester) async {
        monitor.settings['language'] = language;
        await tester.pumpWidget(screen(SettingsView(monitor: monitor)));
        await tester.pumpAndSettle();
        expect(tester.takeException(), isNull);
        expect(find.text('Personal test number'), findsNothing);
        await tester.pumpWidget(MaterialApp(home: HelpPage(monitor: monitor)));
        await tester.pumpAndSettle();
        expect(find.text('Practise cancelling an alert'), findsNothing);
        expect(find.text('Open the test number'), findsNothing);
        expect(requests, isNot(contains('testCountdown')));
        expect(tester.takeException(), isNull);
      },
    );
  }

  testWidgets(
    'Camera setup offers recovery without camera comparison controls',
    (tester) async {
      monitor.state.addAll({
        'running': true,
        'cameraPhase': 'failed',
        'countdown': -1,
      });
      await tester.pumpWidget(
        MaterialApp(home: CameraCheckPage(monitor: monitor)),
      );
      await tester.pumpAndSettle();
      expect(find.text('Compare camera approaches'), findsNothing);
      expect(find.text('Try again'), findsOneWidget);
      expect(requests, isNot(contains('cameraTest')));
    },
  );
}
