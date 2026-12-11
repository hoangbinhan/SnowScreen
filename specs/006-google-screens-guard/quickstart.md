# Quickstart & Verification Guide: Google Screens Guard

**Feature**: `006-google-screens-guard`  
**Date**: 2026-12-11

## 1. Automated Verification (JVM Unit Tests & Debug Build)
Run after implementation edits on Windows PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug --rerun-tasks
```

Expected checks:
- `SensitiveScreenRulesTest`: verifies all 6 whole packages, all 7 `(packageName, className)` pairs, negative cases (non-blocked Google activity / home launcher / null component), and package + class exact matching.
- `ForegroundGuardStateTest` (pure state-machine / polling interval tests): verifies 24h initial window (`86_400_000 ms`), incremental timestamp progression (`event.timeStamp + 1`), fast `300 ms` vs steady `1_000 ms` vs unpermitted `5_000 ms` cadence, and immediate reset/unguard when disabled, revoked, screen-off, or locked.
- `SnowSettingsTest`: verifies `googleGuardEnabled` defaults to `true`, persists independently, and stays enabled when non-Pro.
- Debug APK builds cleanly with zero lint/manifest protected-permission errors (`assembleDebug`).

## 2. Manual End-to-End Device Verification Scenarios

1. **Without Usage Access (Optionality Baseline)**
   - Keep Usage Access OFF for Snow Screen.
   - Verify the calm inline **Google Screens Guard** card sits between **Weather Presets** and **Snowflake Shapes** with no popup dialog on startup and no dismiss button.
   - Start snowfall and confirm all snow effects, presets, and Quick Settings Tile work normally.

2. **Granting Usage Access & In-Place UI Transition**
   - Tap the action button inside the Google Screens Guard card -> verify Android Usage Access settings opens (or Usage Access list on OEM ROMs).
   - Enable Usage Access for Snow Screen and navigate Back to the app.
   - Verify on return (`ON_RESUME`) the card transitions in-place to show `"Allowed"` + an enabled **Switch**.

3. **Auto-Hide & 400 ms Smooth Reveal on Protected Screens**
   - Start snowfall (works for both Free and Pro states).
   - Open **Google Play Store** (whole package) or trigger a runtime **Permission Dialog** or open **Gmail** inbox:
     - Snow disappears immediately (`<= ~350 ms`) and all buttons tap cleanly on the first try.
     - Foreground notification remains `"Snowing"` (not `"Paused"`).
   - Navigate back to Home screen:
     - Snow fades smoothly back in (`~400 ms`) from continuous falling positions without window flicker.

4. **In-App Toggle Live Update**
   - While snow is running, toggle the **Google Screens Guard** switch **OFF** -> verify snow stays visible even in Play Store/Gmail.
   - Toggle it back **ON** -> verify auto-hide resumes immediately without restarting the service.

5. **Manual Pause Precedence & Lock Screen Handling**
   - Tap **Pause** in the notification, open Play Store, then return Home -> snow must remain **paused** (`PAUSED`).
   - Resume snow, open Play Store, lock screen (`Power`), then unlock directly onto Play Store -> snow remains hidden immediately on unlock without a visible flash.
