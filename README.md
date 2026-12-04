# Isle

A Luminous camera island for Android powered by real-time AGSL edge-glow shaders—with zero Accessibility Service, zero ads, and 100% on-device execution.

## Demo

![Isle Luminous Demo](assets/demo.gif)

[Watch full 1080p MP4](https://github.com/M4yankkkk/isle/releases/download/v1.0.0/isle-demo.mp4)

## Features

- **Luminous Gradients (Android 13+ AGSL + Canvas Fallback):** Smooth, animated bottom-edge light and subtle top grazing reflections rendered at 60fps with an adjustable speed slider (`1x`–`8x`).
- **Album-Reactive Music Card:** Samples primary & secondary colors from album art for the Luminous edge gradient, includes a scrubbable progress bar, live synced lyrics, and play/pause/skip controls.
- **Multi-Activity Support:** Swipe smoothly between **Music** and **Timer / Stopwatch** when both are active.
- **Charging Card:** Displays charging tier, wattage, ETA, and an emerald Luminous battery gauge ring.
- **App-Colored Notification Peeks:** Optional brief notification previews tinted dynamically from the app's launcher icon (with sender avatar support).
- **Smart Idle Pill Modes:**
  - **Tap zone only (Default):** Invisible touch area below your camera—zero status bar clutter when idle.
  - **Active only:** Compact pill appears only while music, a timer, or charging is active.
  - **Always visible:** Classic permanent camera pill.
- **Auto-Fit to Any Phone:** Reads Android's `DisplayCutout` path bounds to anchor to center or corner punch-holes, with quick presets and manual fine-tuning in **Studio → Camera alignment**.
- **Privacy First:** Does **not** use `AccessibilityService`, never uploads notification or media data, and hides automatically on lockscreen, landscape fullscreen, and selected apps.

---

## Download (`v1.0.0`)

Grab the latest signed APK from [**GitHub Releases**](https://github.com/M4yankkkk/isle/releases/latest) (also works directly with **Obtainium**).

- **Minimum Android:** Android 9 (API 28)
- **Best experience:** Android 13+ (hardware AGSL shaders + blur-behind)

### Note on Google Play Protect
Because Isle is currently distributed outside Google Play and uses `BIND_NOTIFICATION_LISTENER_SERVICE` + `SYSTEM_ALERT_WINDOW` for media controls and overlays, Google Play Protect (especially Enhanced Fraud Protection in some regions) may block sideloading from a file manager or browser.
- If prompted, tap **More details → Install anyway**, or install via **ADB** / **Obtainium**, or temporarily pause Play Protect scanning during installation.

### OEM Battery Tips
Some Android skins (MIUI / HyperOS, ColorOS / OxygenOS, OneUI, Nothing OS) may stop background overlay services. If Isle stops unexpectedly:
- Open **Access → Battery optimization** in Isle and set Isle to **Unrestricted**.

---

## Build from Source

```bash
git clone https://github.com/M4yankkkk/isle.git
cd isle
flutter pub get
flutter build apk --release
```

Without a local `android/key.properties` file, release builds automatically fall back to Android debug signing. To sign with your own keystore, create `android/key.properties`:

```properties
storePassword=YOUR_PASSWORD
keyPassword=YOUR_PASSWORD
keyAlias=YOUR_ALIAS
storeFile=your-release.jks
```

---

## License

Isle is licensed under the [GNU General Public License v3.0](LICENSE).
