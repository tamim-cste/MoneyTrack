# MoneyTrack - personal money manager (Android)

Kotlin - Jetpack Compose (Material 3) - Room - Navigation Compose. Fully offline, data stays on the phone.

## Build & run
1. Install Android Studio (Koala or newer). Open this folder (`MoneyTrack`).
2. Let Gradle sync (it downloads the wrapper/dependencies; JDK 17 is bundled with Studio).
3. Pick a phone/emulator (Android 8.0+) and press Run. For a phone APK: Build > Build APK(s).

## Architecture (why it is easy to upgrade)
UI (Compose screens) -> ViewModels -> Repository -> Room DAOs.
- Screens never touch the database; all rules (limit checks, seeding, archiving) live in `data/Repository.kt`.
- Limits are stored per source (`Category.weeklyLimit / monthlyLimit`), so new rule types are additive.
- DB changes: bump `version` in `Database.kt` and add a Migration. Never use destructive migration.
- DI is a tiny `AppContainer` (MoneyApp.kt). Move to Hilt if the app grows.

## Folder map
data/    entities, DAOs, Room DB, Repository, settings
notify/  BudgetNotifier (alert channel + notifications)
ui/      AppNav, ViewModels, shared components, screens/

## Roadmap (planned upgrades)
v1.1 CSV/PDF export - backup & restore (JSON) - recurring bills (rent, internet) via WorkManager
v1.2 Overall monthly budget + savings goals - search/filter in History - app lock (biometric)
v1.3 Cloud backup (Drive) - home-screen widget - quick-add notification action
