import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

void main() => runApp(const IsleApp());

const ink = Color(0xFF090A10);
const surface = Color(0xFF121420);
const surfaceBorder = Color(0xFF23273E);
const accent = Color(0xFF8AA4FF);
const violetAccent = Color(0xFF9B90FF);
const mintAccent = Color(0xFF6EE7B7);
const secondary = Color(0xFF98A0B8);
const primaryText = Color(0xFFF5F7FF);

class IsleApp extends StatelessWidget {
  const IsleApp({super.key});
  @override
  Widget build(BuildContext context) => MaterialApp(
    debugShowCheckedModeBanner: false,
    title: 'Isle',
    theme: ThemeData(
      brightness: Brightness.dark,
      fontFamily: 'InstrumentSans',
      scaffoldBackgroundColor: ink,
      useMaterial3: true,
      colorScheme: ColorScheme.fromSeed(
        seedColor: accent,
        brightness: Brightness.dark,
        surface: surface,
        primary: accent,
      ),
      appBarTheme: const AppBarTheme(
        backgroundColor: ink,
        surfaceTintColor: Colors.transparent,
      ),
      cardTheme: CardThemeData(
        color: surface,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(24),
          side: const BorderSide(color: surfaceBorder, width: 1),
        ),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          backgroundColor: accent,
          foregroundColor: const Color(0xFF0A0D18),
          minimumSize: const Size(0, 52),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(18),
          ),
        ),
      ),
      dividerTheme: const DividerThemeData(color: Color(0xFF1F2336), space: 26),
    ),
    home: const IsleHome(),
  );
}

class IsleHome extends StatefulWidget {
  const IsleHome({super.key});
  @override
  State<IsleHome> createState() => _IsleHomeState();
}

class _IsleHomeState extends State<IsleHome> with WidgetsBindingObserver {
  static const channel = MethodChannel('dev.isle/app');
  Map<String, dynamic> status = {};
  Map<String, dynamic> settings = {};
  bool busy = false;
  bool loading = true;
  String? error;
  int page = 0;
  Timer? timer;
  bool refreshing = false;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    refresh();
    poll();
  }

  void poll() {
    timer?.cancel();
    timer = Timer.periodic(const Duration(seconds: 2), (_) => refresh());
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      refresh();
      poll();
    } else {
      timer?.cancel();
    }
  }

  Future<void> refresh() async {
    if (refreshing) return;
    refreshing = true;
    try {
      final result = await channel.invokeMapMethod<String, dynamic>('status');
      if (!mounted) return;
      setState(() {
        status = result ?? {};
        if (loading) {
          settings = Map<String, dynamic>.from(
            status['settings'] as Map? ?? defaults,
          );
        }
        loading = false;
      });
    } on PlatformException catch (e) {
      if (mounted) {
        setState(() {
          error = e.message;
          loading = false;
        });
      }
    } finally {
      refreshing = false;
    }
  }

  static const defaults = <String, dynamic>{
    'width': 110,
    'height': 34,
    'offset': 0,
    'horizontal': 0,
    'touchExtension': 30,
    'pillMode': 'hidden',
    'charging': true,
    'media': true,
    'notifications': false,
    'haptics': true,
    'outline': false,
    'autoHide': false,
    'hideApps':
        'com.google.android.apps.nbu.paisa.user,com.phonepe.app,net.one97.paytm',
    'mutedApps': '',
    'timeout': 5,
    'fontStyle': 'instrument',
    'dynamicAlbumColor': true,
    'keepLyricsOpen': true,
    'luminousSpeed': 4,
  };

  Future<void> action(String method) async {
    setState(() {
      busy = true;
      error = null;
    });
    try {
      await channel.invokeMethod<void>(method);
      await refresh();
    } on PlatformException catch (e) {
      if (mounted) {
        setState(() => error = e.message ?? 'Could not complete the action.');
      }
    } finally {
      if (mounted) setState(() => busy = false);
    }
  }

  Future<void> save(String key, dynamic value) async {
    setState(() {
      busy = true;
      error = null;
    });
    try {
      final saved = await channel.invokeMapMethod<String, dynamic>('save', {
        key: value,
      });
      if (mounted) {
        setState(() => settings = Map<String, dynamic>.from(saved ?? settings));
      }
    } on PlatformException catch (e) {
      if (mounted) {
        setState(() => error = e.message ?? 'Could not save settings.');
      }
    } finally {
      if (mounted) setState(() => busy = false);
    }
  }

  Future<void> saveMany(Map<String, dynamic> updates) async {
    setState(() {
      busy = true;
      error = null;
    });
    try {
      final saved = await channel.invokeMapMethod<String, dynamic>(
        'save',
        updates,
      );
      if (mounted) {
        setState(() => settings = Map<String, dynamic>.from(saved ?? settings));
      }
    } on PlatformException catch (e) {
      if (mounted) {
        setState(() => error = e.message ?? 'Could not save settings.');
      }
    } finally {
      if (mounted) setState(() => busy = false);
    }
  }

  bool flag(String key) => settings[key] == true;
  int number(String key) =>
      (settings[key] as num? ?? defaults[key] as num).round();

  @override
  void dispose() {
    timer?.cancel();
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final running = status['running'] == true;
    final paused = status['paused'] == true;
    return Scaffold(
      appBar: AppBar(
        title: const Text(
          'isle',
          style: TextStyle(
            fontSize: 28,
            fontWeight: FontWeight.w600,
            letterSpacing: -1.5,
            color: primaryText,
          ),
        ),
        actions: [
          Padding(
            padding: const EdgeInsets.only(right: 20),
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
              decoration: BoxDecoration(
                color: running && !paused
                    ? mintAccent.withValues(alpha: 0.12)
                    : surface,
                borderRadius: BorderRadius.circular(20),
                border: Border.all(
                  color: running && !paused
                      ? mintAccent.withValues(alpha: 0.35)
                      : surfaceBorder,
                ),
              ),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Container(
                    width: 6,
                    height: 6,
                    decoration: BoxDecoration(
                      color: running && !paused ? mintAccent : secondary,
                      shape: BoxShape.circle,
                    ),
                  ),
                  const SizedBox(width: 6),
                  Text(
                    running ? (paused ? 'PAUSED' : 'ACTIVE') : 'STANDBY',
                    style: TextStyle(
                      fontSize: 9,
                      fontWeight: FontWeight.w600,
                      letterSpacing: 1.4,
                      color: running && !paused ? mintAccent : secondary,
                    ),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
      body: loading
          ? const Center(child: CircularProgressIndicator())
          : Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 620),
                child: ListView(
                  key: ValueKey(page),
                  padding: const EdgeInsets.fromLTRB(20, 10, 20, 32),
                  children: [
                    if (error != null ||
                        (status['error'] as String? ?? '').isNotEmpty)
                      Padding(
                        padding: const EdgeInsets.only(bottom: 16),
                        child: Text(
                          error ?? status['error'] as String,
                          style: const TextStyle(color: Color(0xFFFFB4A9)),
                        ),
                      ),
                    ...switch (page) {
                      0 => home(),
                      1 => appearance(),
                      _ => access(),
                    },
                  ],
                ),
              ),
            ),
      bottomNavigationBar: NavigationBar(
        selectedIndex: page,
        onDestinationSelected: (v) => setState(() => page = v),
        backgroundColor: ink,
        indicatorColor: accent.withValues(alpha: 0.16),
        destinations: const [
          NavigationDestination(icon: Icon(Icons.blur_on), label: 'Island'),
          NavigationDestination(icon: Icon(Icons.tune), label: 'Studio'),
          NavigationDestination(
            icon: Icon(Icons.shield_outlined),
            label: 'Access',
          ),
        ],
      ),
    );
  }

  List<Widget> home() {
    final running = status['running'] == true;
    final permission = status['permission'] == true;
    final paused = status['paused'] == true;
    final pillMode = settings['pillMode'] as String? ?? 'hidden';

    return [
      const Text(
        'Luminous space.\nAround your camera.',
        style: TextStyle(
          fontSize: 31,
          height: 1.13,
          letterSpacing: -1.1,
          color: primaryText,
          fontWeight: FontWeight.w600,
        ),
      ),
      const SizedBox(height: 20),
      // Luminous Preview Hero Card
      Container(
        height: 186,
        decoration: BoxDecoration(
          borderRadius: BorderRadius.circular(28),
          border: Border.all(
            color: accent.withValues(alpha: 0.28),
            width: 1,
          ),
          gradient: const LinearGradient(
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
            colors: [
              Color(0xFF11131C),
              Color(0xFF13172B),
              Color(0xFF1D2856),
            ],
            stops: [0.0, 0.58, 1.0],
          ),
          boxShadow: [
            BoxShadow(
              color: const Color(0xFF4C6EFF).withValues(alpha: 0.14),
              blurRadius: 28,
              offset: const Offset(0, 12),
            ),
          ],
        ),
        child: Stack(
          alignment: Alignment.center,
          children: [
            // Soft bottom luminous edge glow
            Positioned(
              bottom: -24,
              left: 32,
              right: 32,
              child: Container(
                height: 44,
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.circular(40),
                  boxShadow: [
                    BoxShadow(
                      color: violetAccent.withValues(alpha: 0.42),
                      blurRadius: 34,
                      spreadRadius: 6,
                    ),
                  ],
                ),
              ),
            ),
            // Mini Pill Preview
            Positioned(
              top: 22,
              child: Container(
                width: pillMode == 'hidden' ? 34 : 110,
                height: 32,
                decoration: BoxDecoration(
                  color: pillMode == 'hidden'
                      ? Colors.white.withValues(alpha: 0.08)
                      : Colors.black,
                  borderRadius: BorderRadius.circular(20),
                  border: Border.all(
                    color: Colors.white.withValues(alpha: 0.14),
                    width: 0.8,
                  ),
                ),
                child: pillMode == 'hidden'
                    ? const Icon(
                        Icons.touch_app_outlined,
                        size: 15,
                        color: secondary,
                      )
                    : Align(
                        alignment: Alignment.centerRight,
                        child: Padding(
                          padding: const EdgeInsets.only(right: 11),
                          child: Container(
                            width: 5,
                            height: 5,
                            decoration: const BoxDecoration(
                              color: mintAccent,
                              shape: BoxShape.circle,
                            ),
                          ),
                        ),
                      ),
              ),
            ),
            const Positioned(
              top: 74,
              child: Text(
                'Music. Power. Timers. At a glance.',
                style: TextStyle(
                  color: primaryText,
                  fontSize: 13.5,
                  fontWeight: FontWeight.w500,
                ),
              ),
            ),
            Positioned(
              bottom: 18,
              child: running && !paused
                  ? FilledButton.tonalIcon(
                      onPressed: busy ? null : () => action('preview'),
                      style: FilledButton.styleFrom(
                        backgroundColor: Colors.white.withValues(alpha: 0.12),
                        foregroundColor: primaryText,
                        minimumSize: const Size(0, 38),
                        padding: const EdgeInsets.symmetric(horizontal: 16),
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(20),
                          side: BorderSide(
                            color: Colors.white.withValues(alpha: 0.18),
                          ),
                        ),
                      ),
                      icon: const Icon(Icons.open_in_full, size: 15),
                      label: const Text(
                        'Preview island',
                        style: TextStyle(fontSize: 12.5),
                      ),
                    )
                  : Text(
                      running && paused
                          ? 'Paused · screen is clear'
                          : 'Adapts automatically to your front camera',
                      style: const TextStyle(color: secondary, fontSize: 11.5),
                    ),
            ),
          ],
        ),
      ),
      const SizedBox(height: 18),
      if (!permission) ...[
        FilledButton.icon(
          onPressed: busy ? null : () => action('permission'),
          icon: const Icon(Icons.layers_outlined),
          label: const Text('Allow display over other apps'),
        ),
        const Padding(
          padding: EdgeInsets.symmetric(vertical: 12),
          child: Text(
            'One permission to get started. Music and notifications are optional.',
            style: TextStyle(color: secondary, height: 1.5),
          ),
        ),
      ],
      FilledButton.icon(
        onPressed: busy || !permission
            ? null
            : () => action(running ? 'pause' : 'start'),
        icon: Icon(running && !paused ? Icons.pause : Icons.play_arrow),
        label: Text(
          running ? (paused ? 'Resume Isle' : 'Pause Isle') : 'Turn on Isle',
        ),
      ),
      if (running)
        Padding(
          padding: const EdgeInsets.only(top: 6),
          child: Row(
            children: [
              Expanded(
                child: TextButton(
                  onPressed: busy || paused ? null : () => action('preview'),
                  child: const Text('Open island'),
                ),
              ),
              Expanded(
                child: TextButton(
                  onPressed: busy ? null : () => action('stop'),
                  child: const Text('Turn off'),
                ),
              ),
            ],
          ),
        ),
      if (status['suppressed'] == true && !paused)
        const Padding(
          padding: EdgeInsets.only(top: 8),
          child: Text(
            'Hidden by your screen or app rules.',
            style: TextStyle(color: secondary),
          ),
        ),
      const SizedBox(height: 22),
      label('LIVE ACTIVITIES'),
      card([
        toggle(
          'Charging',
          'Emerald Luminous ring & wattage when you plug in.',
          'charging',
          Icons.bolt,
        ),
        const Divider(),
        toggle(
          'Media controls',
          'Album-reactive Luminous glow, scrubbable bar & live lyrics.',
          'media',
          Icons.music_note_outlined,
        ),
        if (flag('media') && status['notificationAccess'] != true)
          permissionLink(),
        const Divider(),
        toggle(
          'Notification peeks',
          'Brief Luminous previews. Off until you enable.',
          'notifications',
          Icons.chat_bubble_outline,
        ),
        if (flag('notifications') && status['notificationAccess'] != true)
          permissionLink(),
        if (flag('notifications'))
          TextButton(
            onPressed: busy
                ? null
                : () => pickApps('mutedApps', 'Mute notifications from'),
            child: const Text('Choose muted apps'),
          ),
      ]),
      const SizedBox(height: 20),
      label('OUT OF YOUR WAY'),
      card([
        toggle(
          'Hide in selected apps',
          'Uses usage access. Automatically hides in fullscreen & lockscreen.',
          'autoHide',
          Icons.visibility_off_outlined,
        ),
        if (flag('autoHide') && status['usageAccess'] != true)
          TextButton(
            onPressed: busy ? null : () => action('usageAccess'),
            child: const Text('Grant usage access'),
          ),
        TextButton(
          onPressed: busy ? null : () => pickApps('hideApps', 'Hide Isle in'),
          child: const Text('Choose hidden apps'),
        ),
      ]),
      const SizedBox(height: 20),
      label('GESTURES'),
      card([
        const Text(
          'Tap or pull down below your camera to open · Swipe between Music and Timer · Swipe up to close.',
          style: TextStyle(fontSize: 12.5, color: secondary, height: 1.55),
        ),
      ]),
    ];
  }

  List<Widget> appearance() {
    final hasCutout = status['hasCutout'] == true;
    final fitSummary =
        '${number('width')} × ${number('height')} dp · ${hasCutout ? 'Auto-anchored to camera' : 'Centered top'}';

    return [
      const Text(
        'Luminous Studio.',
        style: TextStyle(
          fontSize: 30,
          letterSpacing: -1,
          color: primaryText,
          fontWeight: FontWeight.w600,
        ),
      ),
      const SizedBox(height: 8),
      const Text(
        'Fine-tune glow motion, pill behavior, typography, and camera alignment.',
        style: TextStyle(color: secondary, height: 1.5),
      ),
      const SizedBox(height: 22),
      label('LUMINOUS'),
      card([
        slider('Glow animation speed', 'luminousSpeed', 1, 8, unit: 'x'),
        const Divider(),
        toggle(
          'Dynamic album tint',
          'Samples colors from album art for the Luminous edge gradient.',
          'dynamicAlbumColor',
          Icons.palette_outlined,
        ),
        const Divider(),
        toggle(
          'Keep lyrics open',
          'Remember lyrics view when closing and reopening the player.',
          'keepLyricsOpen',
          Icons.lyrics_outlined,
        ),
      ]),
      const SizedBox(height: 20),
      label('IDLE PILL'),
      card([
        radioOption(
          'pillMode',
          'Tap zone only',
          'Never shows a compact pill; invisible touch area below your camera (Default).',
          'hidden',
          'hidden',
        ),
        const Divider(),
        radioOption(
          'pillMode',
          'Active only',
          'Clean status bar when idle; pill appears only during music, timer, or charging.',
          'active',
          'hidden',
        ),
        const Divider(),
        radioOption(
          'pillMode',
          'Always visible',
          'Keeps a permanent pill around your front camera.',
          'always',
          'hidden',
        ),
      ]),
      const SizedBox(height: 20),
      label('BEHAVIOR'),
      card([
        toggle(
          'Haptic feedback',
          'Subtle tick when opening or closing the island.',
          'haptics',
          Icons.vibration,
        ),
        const Divider(),
        slider('Auto-close after', 'timeout', 3, 15, unit: 's'),
      ]),
      const SizedBox(height: 20),
      label('TYPOGRAPHY'),
      card([
        radioOption(
          'fontStyle',
          'Instrument Sans',
          'Modern editorial geometric sans (Default)',
          'instrument',
          'instrument',
        ),
        const Divider(),
        radioOption(
          'fontStyle',
          'Plus Jakarta Sans',
          'Clean geometric display sans',
          'ntype',
          'instrument',
        ),
        const Divider(),
        radioOption(
          'fontStyle',
          'Inter',
          'Neutral, highly legible grotesque sans',
          'inter',
          'instrument',
        ),
        const Divider(),
        radioOption(
          'fontStyle',
          'Doto (Dot Matrix)',
          'Retro dot-matrix display',
          'ndot',
          'instrument',
        ),
        const Divider(),
        radioOption(
          'fontStyle',
          'System Default',
          'Standard Android system font',
          'system',
          'instrument',
        ),
      ]),
      const SizedBox(height: 20),
      label('CAMERA FIT'),
      card([
        Row(
          children: [
            const Icon(Icons.crop_free, size: 21, color: accent),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'Camera alignment',
                    style: TextStyle(fontSize: 15, color: primaryText),
                  ),
                  const SizedBox(height: 3),
                  Text(
                    fitSummary,
                    style: const TextStyle(fontSize: 12, color: secondary),
                  ),
                ],
              ),
            ),
            FilledButton.tonal(
              onPressed: busy ? null : openCameraFitSheet,
              style: FilledButton.styleFrom(
                backgroundColor: accent.withValues(alpha: 0.16),
                foregroundColor: accent,
                minimumSize: const Size(0, 38),
                padding: const EdgeInsets.symmetric(horizontal: 14),
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(14),
                ),
              ),
              child: const Text('Adjust'),
            ),
          ],
        ),
      ]),
    ];
  }

  List<Widget> access() => [
    const Text(
      'On your phone.\nOnly.',
      style: TextStyle(
        fontSize: 30,
        height: 1.13,
        letterSpacing: -1,
        color: primaryText,
        fontWeight: FontWeight.w600,
      ),
    ),
    const SizedBox(height: 10),
    const Text(
      'Each permission has one job. Only display over other apps is required to run Isle.',
      style: TextStyle(color: secondary, height: 1.5),
    ),
    const SizedBox(height: 22),
    card([
      permissionRow(
        'Display over other apps',
        'Draw the island around your front camera.',
        'permission',
        'permission',
      ),
      const Divider(),
      permissionRow(
        'Media & notification access',
        'Read active media sessions and optional notification previews. Stays in memory.',
        'notificationAccess',
        'notificationAccess',
      ),
      const Divider(),
      permissionRow(
        'Control notification',
        'Pause or stop Isle quickly from your notification shade.',
        'notificationPermission',
        'notifications',
      ),
      const Divider(),
      permissionRow(
        'Usage access',
        'Optional. Checks foreground app for your hide list.',
        'usageAccess',
        'usageAccess',
      ),
      const Divider(),
      permissionRow(
        'Battery optimization',
        'Optional. If your phone stops Isle in the background, allow unrestricted battery use.',
        'batteryExempt',
        'batterySettings',
      ),
    ]),
    const SizedBox(height: 20),
    card([
      const Text(
        'Zero tracking. No Accessibility Service.',
        style: TextStyle(
          fontSize: 16,
          fontWeight: FontWeight.w600,
          color: primaryText,
        ),
      ),
      const SizedBox(height: 8),
      const Text(
        'Isle never uploads notification text, media metadata, or usage data. Everything runs locally on-device.',
        style: TextStyle(color: secondary, height: 1.5, fontSize: 12.5),
      ),
      const SizedBox(height: 14),
      const Text(
        'ISLE LUMINOUS  /  1.0.0',
        style: TextStyle(color: secondary, fontSize: 11, letterSpacing: 1.8),
      ),
      TextButton.icon(
        onPressed: copyDiagnostics,
        icon: const Icon(Icons.copy, size: 16),
        label: const Text('Copy diagnostics'),
      ),
      if (status['notificationAccess'] == true &&
          status['listenerConnected'] != true)
        const Text(
          'Waiting for Android to connect the notification listener. If it stays disconnected, toggle access off and on.',
          style: TextStyle(color: secondary, fontSize: 12),
        ),
    ]),
  ];

  Widget label(String text) => Padding(
    padding: const EdgeInsets.only(left: 4, bottom: 10),
    child: Text(
      text,
      style: const TextStyle(
        fontSize: 10,
        fontWeight: FontWeight.w600,
        color: secondary,
        letterSpacing: 1.8,
      ),
    ),
  );

  Widget card(List<Widget> children) => Card(
    margin: EdgeInsets.zero,
    child: Padding(
      padding: const EdgeInsets.all(20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: children,
      ),
    ),
  );

  Widget toggle(String title, String description, String key, IconData icon) =>
      Row(
        crossAxisAlignment: CrossAxisAlignment.center,
        children: [
          Icon(icon, size: 21, color: accent),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: const TextStyle(fontSize: 15, color: primaryText),
                ),
                const SizedBox(height: 4),
                Text(
                  description,
                  style: const TextStyle(
                    fontSize: 12,
                    height: 1.4,
                    color: secondary,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(width: 8),
          Switch(
            value: flag(key),
            onChanged: busy ? null : (value) => save(key, value),
          ),
        ],
      );

  Widget radioOption(
    String settingKey,
    String name,
    String desc,
    String value,
    String fallback,
  ) {
    final selected = (settings[settingKey] as String? ?? fallback) == value;
    return InkWell(
      onTap: busy ? null : () => save(settingKey, value),
      borderRadius: BorderRadius.circular(12),
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 4),
        child: Row(
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    name,
                    style: TextStyle(
                      fontSize: 15,
                      fontWeight: selected ? FontWeight.w600 : FontWeight.w500,
                      color: selected ? accent : primaryText,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    desc,
                    style: const TextStyle(fontSize: 12, color: secondary),
                  ),
                ],
              ),
            ),
            Icon(
              selected ? Icons.radio_button_checked : Icons.radio_button_off,
              color: selected ? accent : secondary,
              size: 20,
            ),
          ],
        ),
      ),
    );
  }

  Widget permissionLink() => TextButton(
    onPressed: busy ? null : () => action('notificationAccess'),
    child: const Text('Connect notification access'),
  );

  Widget permissionRow(
    String title,
    String detail,
    String key,
    String method,
  ) => Column(
    crossAxisAlignment: CrossAxisAlignment.start,
    children: [
      Row(
        children: [
          Expanded(
            child: Text(
              title,
              style: const TextStyle(fontSize: 16, color: primaryText),
            ),
          ),
          Icon(
            status[key] == true ? Icons.check_circle : Icons.circle_outlined,
            color: status[key] == true ? mintAccent : secondary,
            size: 20,
          ),
        ],
      ),
      const SizedBox(height: 6),
      Text(
        detail,
        style: const TextStyle(color: secondary, fontSize: 12, height: 1.5),
      ),
      TextButton(
        onPressed: busy ? null : () => action(method),
        child: Text(status[key] == true ? 'Manage' : 'Allow'),
      ),
    ],
  );

  Widget slider(
    String title,
    String key,
    int min,
    int max, {
    String unit = 'dp',
  }) {
    final value = number(key);
    return Column(
      children: [
        Row(
          children: [
            Expanded(
              child: Text(
                '$title · $value $unit',
                style: const TextStyle(fontSize: 13, color: primaryText),
              ),
            ),
            IconButton(
              tooltip: 'Decrease $title',
              onPressed: busy || value <= min
                  ? null
                  : () => save(key, value - 1),
              icon: const Icon(Icons.remove, size: 18),
            ),
            IconButton(
              tooltip: 'Increase $title',
              onPressed: busy || value >= max
                  ? null
                  : () => save(key, value + 1),
              icon: const Icon(Icons.add, size: 18),
            ),
          ],
        ),
        Slider(
          value: value.toDouble().clamp(min.toDouble(), max.toDouble()),
          min: min.toDouble(),
          max: max.toDouble(),
          divisions: max - min,
          onChanged: busy
              ? null
              : (v) => setState(() => settings[key] = v.round()),
          onChangeEnd: busy ? null : (v) => save(key, v.round()),
        ),
      ],
    );
  }

  Future<void> openCameraFitSheet() async {
    await save('outline', true);
    if (!mounted) return;
    await showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      useSafeArea: true,
      backgroundColor: surface,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(28)),
      ),
      builder: (_) => StatefulBuilder(
        builder: (ctx, setSheetState) {
          Widget sheetSlider(String title, String key, int min, int max) {
            final value = number(key);
            return Column(
              children: [
                Row(
                  children: [
                    Expanded(
                      child: Text(
                        '$title · $value dp',
                        style: const TextStyle(fontSize: 13),
                      ),
                    ),
                    IconButton(
                      onPressed: value <= min
                          ? null
                          : () async {
                              await save(key, value - 1);
                              setSheetState(() {});
                            },
                      icon: const Icon(Icons.remove, size: 18),
                    ),
                    IconButton(
                      onPressed: value >= max
                          ? null
                          : () async {
                              await save(key, value + 1);
                              setSheetState(() {});
                            },
                      icon: const Icon(Icons.add, size: 18),
                    ),
                  ],
                ),
                Slider(
                  value: value.toDouble().clamp(min.toDouble(), max.toDouble()),
                  min: min.toDouble(),
                  max: max.toDouble(),
                  divisions: max - min,
                  onChanged: (v) {
                    setState(() => settings[key] = v.round());
                    setSheetState(() {});
                  },
                  onChangeEnd: (v) async {
                    await save(key, v.round());
                    setSheetState(() {});
                  },
                ),
              ],
            );
          }

          Future<void> applyPreset(int w, int h) async {
            await saveMany({
              'width': w,
              'height': h,
              'horizontal': 0,
              'offset': 0,
              'touchExtension': 30,
            });
            setSheetState(() {});
          }

          final detectedW = (status['detectedWidth'] as num?)?.toInt() ?? 0;
          final detectedH = (status['detectedHeight'] as num?)?.toInt() ?? 0;

          return Padding(
            padding: const EdgeInsets.fromLTRB(20, 16, 20, 24),
            child: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      const Expanded(
                        child: Text(
                          'Fit to camera',
                          style: TextStyle(
                            fontSize: 20,
                            fontWeight: FontWeight.w600,
                            color: primaryText,
                          ),
                        ),
                      ),
                      TextButton(
                        onPressed: () => Navigator.pop(ctx),
                        child: const Text('Done'),
                      ),
                    ],
                  ),
                  const Text(
                    'Red outline shows the pill; green shows the tap area below it.',
                    style: TextStyle(fontSize: 12, color: secondary),
                  ),
                  const SizedBox(height: 14),
                  Wrap(
                    spacing: 8,
                    runSpacing: 8,
                    children: [
                      if (detectedW > 0)
                        ActionChip(
                          avatar: const Icon(Icons.auto_fix_high, size: 16),
                          label: const Text('Auto-detect'),
                          onPressed: () => applyPreset(
                            (detectedW + 14).clamp(40, 200),
                            (detectedH + 8).clamp(24, 52),
                          ),
                        ),
                      ActionChip(
                        label: const Text('Small hole (90×32)'),
                        onPressed: () => applyPreset(90, 32),
                      ),
                      ActionChip(
                        label: const Text('Standard (110×34)'),
                        onPressed: () => applyPreset(110, 34),
                      ),
                      ActionChip(
                        label: const Text('Wide pill (146×36)'),
                        onPressed: () => applyPreset(146, 36),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  sheetSlider('Width', 'width', 16, 220),
                  sheetSlider('Height', 'height', 8, 80),
                  sheetSlider('Horizontal nudge', 'horizontal', -160, 160),
                  sheetSlider('Vertical nudge', 'offset', -40, 160),
                  sheetSlider('Tap reach below', 'touchExtension', 0, 80),
                ],
              ),
            ),
          );
        },
      ),
    );
    if (mounted) await save('outline', false);
  }

  Future<void> copyDiagnostics() async {
    final text = status.entries
        .where((e) => e.key != 'settings')
        .map((e) => '${e.key}: ${e.value}')
        .join('\n');
    await Clipboard.setData(
      ClipboardData(text: 'Isle\n$text\nSettings: $settings'),
    );
    if (mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Diagnostics copied')),
      );
    }
  }

  Future<void> pickApps(String key, String title) async {
    try {
      final apps = await channel.invokeListMethod<dynamic>('apps') ?? [];
      if (!mounted) return;
      final selected = (settings[key] as String? ?? '')
          .split(RegExp(r'[,\n]'))
          .map((s) => s.trim())
          .where((s) => s.isNotEmpty)
          .toSet();
      final result = await showModalBottomSheet<Set<String>>(
        context: context,
        isScrollControlled: true,
        useSafeArea: true,
        builder: (_) => AppPicker(
          title: title,
          apps: apps.map((a) => Map<String, dynamic>.from(a as Map)).toList(),
          selected: selected,
        ),
      );
      if (result != null && mounted) await save(key, result.join(','));
    } on PlatformException catch (e) {
      if (mounted) setState(() => error = e.message);
    }
  }
}

class AppPicker extends StatefulWidget {
  const AppPicker({
    super.key,
    required this.title,
    required this.apps,
    required this.selected,
  });
  final String title;
  final List<Map<String, dynamic>> apps;
  final Set<String> selected;
  @override
  State<AppPicker> createState() => _AppPickerState();
}

class _AppPickerState extends State<AppPicker> {
  late final selected = {...widget.selected};
  String search = '';
  final packageInput = TextEditingController();
  @override
  void dispose() {
    packageInput.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final installed = widget.apps.map((a) => a['package']).toSet();
    final apps =
        [
              ...widget.apps,
              ...selected
                  .where((p) => !installed.contains(p))
                  .map((p) => {'name': p, 'package': p}),
            ]
            .where(
              (a) => '${a['name']} ${a['package']}'.toLowerCase().contains(
                search.toLowerCase(),
              ),
            )
            .toList();
    return SizedBox(
      height: MediaQuery.sizeOf(context).height * .85,
      child: Padding(
        padding: EdgeInsets.fromLTRB(
          20,
          20,
          20,
          MediaQuery.viewInsetsOf(context).bottom + 12,
        ),
        child: Column(
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(
                    widget.title,
                    style: const TextStyle(fontSize: 21),
                  ),
                ),
                TextButton(
                  onPressed: () => Navigator.pop(context, selected),
                  child: const Text('Save'),
                ),
              ],
            ),
            TextField(
              decoration: const InputDecoration(
                hintText: 'Search apps',
                prefixIcon: Icon(Icons.search),
              ),
              onChanged: (v) => setState(() => search = v),
            ),
            const SizedBox(height: 12),
            Expanded(
              child: ListView.builder(
                itemCount: apps.length,
                itemBuilder: (context, i) {
                  final p = apps[i]['package'] as String;
                  return CheckboxListTile(
                    contentPadding: EdgeInsets.zero,
                    title: Text(apps[i]['name'] as String),
                    subtitle: Text(p, style: const TextStyle(fontSize: 10)),
                    value: selected.contains(p),
                    onChanged: (v) => setState(() {
                      if (v == true) {
                        selected.add(p);
                      } else {
                        selected.remove(p);
                      }
                    }),
                  );
                },
              ),
            ),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: packageInput,
                    decoration: const InputDecoration(
                      hintText: 'Or enter a package name',
                    ),
                    autocorrect: false,
                  ),
                ),
                IconButton(
                  tooltip: 'Add package',
                  onPressed: () {
                    final p = packageInput.text.trim();
                    if (RegExp(r'^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$')
                        .hasMatch(p)) {
                      setState(() {
                        selected.add(p);
                        search = '';
                        packageInput.clear();
                      });
                    }
                  },
                  icon: const Icon(Icons.add),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}
