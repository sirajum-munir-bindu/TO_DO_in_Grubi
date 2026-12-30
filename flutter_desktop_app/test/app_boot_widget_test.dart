import 'package:etpm_desktop/app/app.dart';
import 'package:etpm_desktop/core/providers.dart';
import 'package:etpm_desktop/core/storage/preferences_storage.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  testWidgets('Desktop app boots cleanly to Login screen with validation and theme toggle', (tester) async {
    SharedPreferences.setMockInitialValues({});
    final prefs = await SharedPreferences.getInstance();

    tester.view.physicalSize = const Size(1360, 820);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(() => tester.view.resetPhysicalSize());

    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          preferencesStorageProvider.overrideWithValue(PreferencesStorage(prefs)),
        ],
        child: const EtpmDesktopApp(),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Employee Task & Project Management'), findsOneWidget);
    expect(find.text('Sign in'), findsOneWidget);

    // Trigger form validation on empty submit
    await tester.tap(find.text('Sign in'));
    await tester.pump();
    expect(find.text('Enter a valid email address.'), findsOneWidget);
    expect(find.text('Password is required.'), findsOneWidget);

    // Toggle theme via top-right icon button
    await tester.tap(find.byTooltip('Toggle theme'));
    await tester.pump();
    expect(prefs.getString('etpm_theme_mode'), 'dark');
  });
}
