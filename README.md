# Encircle Search

**Circle it. Search it.** Draw around anything on your Android screen and look it up with Google Lens, from whatever app you're in.

<a href="https://play.google.com/store/apps/details?id=com.izhandroid.lenssearch"><img src="docs/google-play-badge.svg" alt="Get it on Google Play" height="56"></a>

<p>
  <img src="docs/img/circle_done.webp" alt="Circling a plant on a web page" width="220">
  <img src="docs/img/home_ready.webp" alt="Home screen with capture style choice" width="220">
  <img src="docs/img/home_dark.webp" alt="Home screen in dark mode" width="220">
</p>

## What it does

Encircle Search registers as your phone's **digital assistant app**. Open it with the assistant gesture (swipe up from a bottom corner, or long-press Home) and it captures the screen and hands it to Google Lens.

- **Two capture styles:** *Instant* sends the whole screen. *Circle* lets you draw around one thing and sends only that.
- **No permissions:** no internet, microphone, camera, location or storage access.
- **Nothing kept:** captures live in memory only, are readable only by Lens, and are dropped within 10 minutes.
- **Material 3 Expressive:** follows your wallpaper colors in light and dark mode, set in Roboto Flex.

## How it works

1. `LensAssistService` is a `VoiceInteractionService`, which makes the app eligible for the assistant role.
2. On the gesture, Android starts `LensSession` and passes the screenshot to `onHandleScreenshot` (this requires "Use screenshot" to be on in the assistant settings).
3. In Circle mode, `CaptureStageView` shows the overlay where you draw, and the capture is cropped to your selection.
4. The image is kept in `ShotVault` (memory only), served by the non-exported `ShotProvider`, and opened by Lens through a read grant scoped to the Lens package (`LensHandoff`).

The home and setup-guide screens are Jetpack Compose. The capture overlay stays on Views so it shows up instantly.

## Requirements

- Android 9 (API 28) or later
- The Google app or Google Lens installed

## Building

Requires JDK 21 and the Android SDK with API 37.

```bash
./gradlew assembleDebug
```

Install on a connected device:

```bash
./gradlew installDebug
```

Then open the app and follow the two setup steps: choose Encircle Search as the digital assistant app, and turn on "Use screenshot". Phones that hide the setting get a guide in the app, including `adb` commands.

| | |
|---|---|
| Package | `com.izhandroid.lenssearch` |
| Min / target / compile SDK | 28 / 36 / 37 |
| Toolchain | AGP 9.2.1, Kotlin 2.2.10, Gradle 9.4.1 |
| UI | Compose BOM 2026.09.00, Material 3 1.5.0 |

## Project layout

```
app/src/main/java/com/izhandroid/lenssearch/
├── assist/     Assistant service, session, phone-brand setup paths
├── capture/    In-memory capture store, content provider, Lens handoff
├── settings/   Preferences
└── ui/         Compose screens (home, help), theme, capture overlay
docs/           GitHub Pages site: landing page and privacy policy
```

## Privacy

See the [privacy policy](docs/privacy/index.html). In short: the app collects nothing.

## License

Copyright © 2026 Izhan Ali. All rights reserved. See [LICENSE](LICENSE).

Google Play, the Google Play logo and Google Lens are trademarks of Google LLC. Encircle Search is not made by or affiliated with Google.
