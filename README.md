# ABYSSBOUND

A dark-fantasy Android game prototype. The project is being built incrementally with a native Kotlin/Canvas foundation.

## Current prototype

- Portrait Android app (min SDK 23).
- Touch movement: drag your finger to guide the hero.
- Collect glowing shards to increase your score.
- Avoid pursuing shades; collisions reduce your three lives.
- A new shade appears after every five collected shards.
- Restart screen after the run ends.

## Build

The repository includes a GitHub Actions workflow at `.github/workflows/android.yml`.

1. Open the **Actions** tab.
2. Select **Build Android APK**.
3. Open the latest successful run.
4. Download the `ABYSSBOUND-debug-apk` artifact.
5. Extract it and install `app-debug.apk` on an Android device.

The debug APK is for testing, not Play Store distribution. A signed release build and store assets will be prepared separately.

## Technology

- Kotlin
- Android SDK
- Gradle
- GitHub Actions

## Status

Early playable prototype. Art, sound, progression, persistence, levels, and a complete combat system are not implemented yet.
