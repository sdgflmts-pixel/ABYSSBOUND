# ABYSSBOUND

Dark-fantasy Android game prototype built with Kotlin and Android Canvas.

## Gameplay implemented

- Touch movement in a portrait arena.
- Collect shards for score and experience.
- Shades pursue the hero; elite shades have more health and can drop healing potions.
- Tap **ИМПУЛЬС** to damage nearby enemies.
- Persistent progression: level, experience, health, weapon, armor, kills, zone and relic count are saved locally.
- Five-level zone progression changes the arena palette; boss victories award depth relics.
- Pause overlay with continue and return-to-menu actions.
- Armor has a chance to block incoming damage.
- Inventory overlay displays weapon, armor, potion count and records.
- Use a healing potion from the inventory to restore up to two health points.
- The simulation pauses while inventory is open.
- SharedPreferences stores run progression, lifetime shards, best level, best score, potions and relics.

## Controls

- Drag/touch the arena to move.
- Tap **ИМПУЛЬС** at bottom-right to attack.
- Tap **ИНВЕНТАРЬ** at bottom-left to open inventory.
- Tap the potion row to use a potion when health is missing.
- Tap **ЗАКРЫТЬ** to resume.

## Build APK

The workflow is in `.github/workflows/android.yml`.

1. Open the **Actions** tab.
2. Select **Build Android APK** and open the latest successful run.
3. Download the `ABYSSBOUND-debug-apk` artifact.
4. Extract it and install `app-debug.apk` on your Android device.

Debug APK is for testing only. Release signing and store preparation are separate.

## Tech

Kotlin, Android SDK, Gradle, GitHub Actions, SharedPreferences.

## Known scope

This remains an early playable prototype. This is still an evolving 2D action-RPG prototype. Distinct dungeon layouts, quest system, full equipment-slot management, dedicated boss attack patterns, sound, final artwork, automated tests and release signing remain future work.
