import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/config/app_config.dart';
import '../core/providers.dart';
import '../features/authentication/auth_controller.dart';
import 'router.dart';
import 'theme/app_theme.dart';

class _ToggleThemeIntent extends Intent {
  const _ToggleThemeIntent();
}

class EtpmDesktopApp extends ConsumerStatefulWidget {
  const EtpmDesktopApp({super.key});

  @override
  ConsumerState<EtpmDesktopApp> createState() => _EtpmDesktopAppState();
}

class _EtpmDesktopAppState extends ConsumerState<EtpmDesktopApp> {
  @override
  void initState() {
    super.initState();
    Future.microtask(() => ref.read(authControllerProvider.notifier).bootstrapSession());
  }

  @override
  Widget build(BuildContext context) {
    final router = ref.watch(routerProvider);
    final themeMode = ref.watch(themeModeProvider);

    return Shortcuts(
      shortcuts: const <ShortcutActivator, Intent>{
        SingleActivator(LogicalKeyboardKey.keyT, control: true, shift: true): _ToggleThemeIntent(),
      },
      child: Actions(
        actions: <Type, Action<Intent>>{
          _ToggleThemeIntent: CallbackAction<_ToggleThemeIntent>(
            onInvoke: (_) {
              ref.read(themeModeProvider.notifier).toggle();
              return null;
            },
          ),
        },
        child: MaterialApp.router(
          title: '${AppConfig.appName} — ${AppConfig.appSubtitle}',
          debugShowCheckedModeBanner: false,
          theme: AppTheme.light(),
          darkTheme: AppTheme.dark(),
          themeMode: themeMode,
          routerConfig: router,
        ),
      ),
    );
  }
}
