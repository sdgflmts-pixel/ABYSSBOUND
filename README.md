# ABYSSBOUND

A dark-fantasy Android game prototype built with Kotlin and Android Canvas.

## Current gameplay

- Portrait Android app with touch movement.
- Collect glowing shards to earn score and experience.
- Survive pursuing shades and elite shades.
- Use the **ИМПУЛЬС** button to damage nearby enemies.
- Level up to increase maximum health and improve weapon/armor milestones.
- Armor can block incoming damage.
- Open **ИНВЕНТАРЬ** to inspect equipment, healing potions and records.
- Elite enemies can drop healing potions; tap the potion row in the inventory to use one.
- Persistent local records: lifetime shards, best level, best run score and potion count.
- The simulation pauses while the inventory is open.

## Controls

- Touch and drag in the arena to move.
- Tap **ИМПУЛЬС** in the lower-right corner to attack nearby shades.
- Tap **ИНВЕНТАРЬ** in the lower-left corner to open the inventory.
- In the inventory, tap the healing-potion row to restore up to two health points.

## Build APK

GitHub Actions workflow: `.github/workflows/android.yml`.

1. Open the **Actions** tab.
2. Select **Build Android APK** and open the latest successful run.
3. Download the `ABYSSBOUND-debug-apk` artifact.
4. Extract it and install `app-debug.apk` on your Android device.

The debug APK is for testing. A signed release build and store assets are separate tasks.

## Technology

- Kotlin
- Android SDK
- Gradle
- GitHub Actions
- SharedPreferences for local save data

## Status

Playable prototype under active development. Persistent save currently stores progression records and potion count, not a full mid-run snapshot. Multiple areas, quests, full boss encounters, audio, final art and a release signing setup remain future work.
