# Quickstart: Viral Growth Batch 1 validation

## Prerequisites

- Debug build on a physical device (Android 7.0+) and, ideally, one Xiaomi or Samsung device.
- Firebase DebugView enabled (`adb shell setprop debug.firebase.analytics.app com.hoangbinhan.snowscreen`).
- Play license tester account for purchase tests (see the previous Pro restore plan).

## Build

```powershell
.\gradlew.bat app:assembleDebug app:testDebugUnitTest
```

## Scenarios

1. **Permission guide** (US1): fresh install, open the app, follow the guide. Expect five steps in order, the OEM step matching the device, and automatic return to the main screen after granting the permission.
2. **Quick Settings tile** (US2): add the tile, tap to start (overlay appears), tap to stop. Without permission, the tap opens the guide.
3. **Analytics and crashes** (US3): in DebugView, confirm `permission_granted`, `first_snow_start`, `paywall_viewed` and `restore_result` appear once with expected parameters. Change a paywall headline in the Firebase console and relaunch to see the new copy. Trigger a test crash in a debug build and confirm it appears in Crashlytics.
4. **Consent**: on a test device set to the EEA debug geography, decline consent; confirm no analytics events appear in DebugView.
5. **Localization** (US4): switch the device language to each of vi, es, pt-BR, id, ru, ja; open the main screen, the guide and the Pro dialog; confirm no English text remains (except brand names).

## Regression checks (must still pass)

- Physics card remains locked for non-Pro users; Tilt and Gusts never run for them, even from the tile.
- Pro purchase and restore behave as in the previous release, including the restore messages.
- Core snow (presets, shapes) remains usable without Pro.
- Natural Snowfall is on for a fresh install.
- `SnowConfigMapperTest` and `SnowEngineTest` pass.
