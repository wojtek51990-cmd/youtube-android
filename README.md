# YouTube Android Legacy

Lightweight Android client for searching and playing public YouTube videos through the Invidious API.

## Compatibility

- Minimum Android version: Android 4.4 (API 19), used as a provisional compatibility baseline until the target tablet's exact OS version is confirmed.
- Java-only application; no AndroidX or modern WebView dependency.
- Target SDK 28 and compile SDK 33.
- Progressive MP4 streams are preferred, with H.264/AAC and up to 480p prioritized for older hardware.

## Features

- Search videos and channels.
- Browse popular videos in Poland.
- Open a channel and list its videos.
- Paste a YouTube watch, Shorts, embed, or short link.
- In-app playback using Android's native VideoView.
- Fallback across public Invidious instances.
- No Google login, official YouTube app dependency, advertising SDK, or YouTube Data API key.

## Important limitations

The app depends on public Invidious instances, which are independent community services. They can be rate-limited, temporarily unavailable, or change their access rules. The player can only use stream formats offered by the selected instance and supported by the device's Android media codecs. This is not an official Google/YouTube application.

## Build and tests

GitHub Actions runs JVM unit tests, probes public API availability, installs and launches the app in an Android emulator, and builds a debug APK on every push to main. The APK is published as the workflow artifact named youtube-legacy-debug-apk.

Local build command:

    gradle testDebugUnitTest assembleDebug

minSdk 19 is a provisional compatibility choice. Confirm the tablet's Android version before treating device compatibility as proven.
