import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mobile/core/models/settings.dart';
import 'package:mobile/core/persistence/settings_storage.dart';
import 'package:mobile/features/settings/presentation/settings_page.dart';

void main() {
  testWidgets('SettingsPage renders all controls and toggles', (WidgetTester tester) async {
    tester.view.physicalSize = const Size(1080, 2400);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(() => tester.view.resetPhysicalSize());

    final storage = SettingsStorage();
    const initial = HanglySettings.defaults;

    await tester.pumpWidget(MaterialApp(
      home: SettingsPage(
        initialSettings: initial,
        storage: storage,
      ),
    ));
    await tester.pumpAndSettle();

    // Verify section headers
    expect(find.text('APPEARANCE & ROPE'), findsOneWidget);
    expect(find.text('PHYSICS & INTERACTION'), findsOneWidget);
    expect(find.text('ANDROID BACKGROUND & OVERLAY'), findsOneWidget);
    expect(find.text('SUPPORT & ABOUT'), findsOneWidget);

    // Verify sliders
    expect(find.text('Charm Size'), findsOneWidget);
    expect(find.text('Rope Length'), findsOneWidget);
    expect(find.text('Motion Intensity'), findsOneWidget);

    // Verify switches
    expect(find.text('Haptic Feedback'), findsOneWidget);
    expect(find.text('Device Motion (Sensors)'), findsOneWidget);
    expect(find.text('Always-On Overlay Mode'), findsOneWidget);
    expect(find.text('Exclude from Screenshots'), findsOneWidget);

    // Verify Support & About options
    expect(find.text('Buy me a Coffee'), findsOneWidget);
    expect(find.text('Privacy Policy'), findsOneWidget);
    expect(find.text('Version'), findsOneWidget);

    // Verify Reset button
    expect(find.text('Reset to Defaults'), findsOneWidget);
  });

  testWidgets('Tapping Buy me a Coffee opens the creator URL', (WidgetTester tester) async {
    tester.view.physicalSize = const Size(1080, 2400);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(() => tester.view.resetPhysicalSize());

    const channel = MethodChannel('hangly/overlay');
    final List<MethodCall> log = <MethodCall>[];
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (MethodCall methodCall) async {
      log.add(methodCall);
      if (methodCall.method == 'openUrl') return true;
      return null;
    });
    addTearDown(() {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(channel, null);
    });

    await tester.pumpWidget(MaterialApp(
      home: SettingsPage(
        initialSettings: HanglySettings.defaults,
        storage: SettingsStorage(),
      ),
    ));
    await tester.pumpAndSettle();

    await tester.ensureVisible(find.text('Buy me a Coffee'));
    await tester.tap(find.text('Buy me a Coffee'));
    await tester.pumpAndSettle();

    expect(
      log.any((call) =>
          call.method == 'openUrl' &&
          (call.arguments as Map?)?['url'] ==
              'upi://pay?pa=srishanth232007%40okicici&pn=Srishanth&cu=INR&tn=Support%20TrackX%20Development'),
      isTrue,
    );
  });
}
