# Technical overview

## Stack

- **Kotlin 2.2** + **Jetpack Compose** (Material 3), MVVM
- **CameraX** + **ML Kit barcode scanning** for QR check-ins
- **Coil 3** for images, **Kotlin coroutines** for async work
- **Gradle (Kotlin DSL)** with a version catalog, AGP 9.5
- minSdk 25, targetSdk 37

## Architecture

Package `binary.seals.amc26`, under `app/src/main/java/binary/seals/amc26/`:

| Folder | Role |
|---|---|
| `model/` | Data classes: Event, Swipe, Stamp, Visit, Passport, Achievement, Avatar, Item |
| `data/` | Repositories: events, badges and items from JSON in `assets/`; swipes and passport saved to local files |
| `logic/` | Business rules: `SwipeManager` (deck), `StampManager` + `StampQr` (check-ins), `RewardManager` (badges), `AvatarManager` |
| `ui/<screen>/` | One folder per screen: Screen + ViewModel + UiState (`discover`, `favorites`, `liked`, `passport`, `avatar`) |
| `ui/components/` | Shared composables: header, bottom bar, event photo, empty states, launch splash |
| `ui/theme/` | Colours, typography (Instrument Sans), season themes |
| `di/AppContainer.kt` | Creates repositories and managers once |

**Threading rule:** only repositories switch to `Dispatchers.IO`. Managers and ViewModels never change dispatcher.

## QR check-ins

Each venue's code contains `amc26:stamp:<eventId>`. To print a sheet of codes (6 per A4 page):

```
python3 -m venv .venv && .venv/bin/pip install "qrcode[pil]"
.venv/bin/python tools/qr/make_stamp_sheet.py
```

The event page also has a **Simuler le scan** button that stamps without a real code, for demos.

## Build and run

Open the project in Android Studio (File, New, Project from Version Control), wait for Gradle to sync, then press **Run**.

```
./gradlew testDebugUnitTest          # unit tests
./gradlew connectedDebugAndroidTest  # UI tests, needs an emulator or device
./gradlew installStaging             # optimised R8 build, debug-signed: use for demos
```

R8 keep rules are in `app/src/main/keepRules/rules.keep` (CameraX and ML Kit must be kept, or the scanner crashes in optimised builds).

## Tests

About 230 tests across unit tests (`app/src/test`) and instrumented UI tests (`app/src/androidTest`).

## Tools

`tools/avatar/` holds the Python scripts that generate the avatar clothing vectors (hoodies, sponsor items, worn clothes).

## Credits

Event photos come from Wikimedia Commons; authors and licenses are listed in `app/src/main/assets/licenses/event-photos.txt`. Font: Instrument Sans (OFL).
