# ABYSSBOUND

A dark-fantasy Android game prototype built with Kotlin and the Android Canvas API.

## Current gameplay

- Portrait Android app with touch movement.
- Collect glowing shards to earn score and experience.
- Survive pursuing shades and elite shades.
- Use the **ИМПУЛЬС** button to damage nearby enemies.
- Three starting health points; collisions deal damage.
- Level up by collecting shards and defeating enemies.
- Each level increases maximum health; weapon strength and armor improve at milestone levels.
- Armor has a chance to block incoming damage.
- Restart after defeat.

## Controls

- Touch and drag in the arena to move the hero.
- Tap **ИМПУЛЬС** in the lower-right corner to attack nearby shades.
- Collect cyan shards and avoid enemy contact.

## Build APK

GitHub Actions workflow: `.github/workflows/android.yml`.

1. Open the **Actions** tab.
2. Select **Build Android APK** and open the latest successful run.
3. Download the `ABYSSBOUND-debug-apk` artifact.
4. Extract the archive and install `app-debug.apk` on your Android device.

The debug APK is intended for testing. A signed release build and store assets are separate tasks.

## Technology

- Kotlin
- Android SDK
- Gradle
- GitHub Actions

## Status

Playable prototype under active development. Persistent saves, multiple areas, full inventory UI, quests, bosses, audio, and final art are not implemented yet.
