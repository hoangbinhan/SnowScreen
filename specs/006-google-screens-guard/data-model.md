# Data Model: Google Screens Guard

**Feature**: `006-google-screens-guard`  
**Date**: 2026-12-11

## 1. Persistent Configuration (`SnowSettings` & `SnowPreferences`)

| Entity / Field | Type | Default | Storage Key (`snow_settings`) | Pro Gated | Notes |
| --- | --- | --- | --- | --- | --- |
| `SnowSettings.googleGuardEnabled` | `Boolean` | `true` | `"google_guard_enabled"` | No (Free) | Enables automatic hiding on protected screens when Usage Access is granted. Not reset by `WeatherMode` presets or `withProGates()`. |

## 2. Domain Rule Types (`com.hoangbinhan.snowscreen.service.guard`)

### `ScreenComponent`
- `packageName: String` — Foreground application package identifier from `UsageEvents.Event`.
- `className: String` — Foreground activity class name (empty string if null).

### `SensitiveScreenRules` (Curated v1 Rule Set)
- `blockedPackages: Set<String>` (whole-package match):
  1. `com.android.vending` (Google Play Store)
  2. `com.google.android.gms` (Google Play Services dialogs/sign-in/billing/autofill)
  3. `com.android.permissioncontroller` (AOSP Permission Controller)
  4. `com.google.android.permissioncontroller` (Google Permission Controller)
  5. `com.android.packageinstaller` (AOSP Package Installer)
  6. `com.google.android.packageinstaller` (Google Package Installer)
- `blockedActivities: Set<ScreenComponent>` (exact `(packageName, className)` match):
  1. `com.google.android.googlequicksearchbox` / `com.google.android.apps.search.googleapp.activity.GoogleAppActivity` (Google App)
  2. `com.google.android.gm` / `com.google.android.apps.gmail.libraries.mailactivity.MailActivityGmail` (Gmail)
  3. `com.google.android.apps.docs` / `com.google.android.apps.docs.drive.app.navigation.NavigationActivity` (Google Drive)
  4. `com.google.android.apps.docs.editors.docs` / `com.google.android.apps.docs.editors.homescreen.HomescreenActivity` (Google Docs)
  5. `com.google.android.calendar` / `com.google.android.calendar.allinone.AllInOneCalendarActivity` (Google Calendar)
  6. `com.google.android.contacts` / `com.google.android.apps.contacts.activities.PeopleActivity` (Google Contacts)
  7. `com.google.android.apps.walletnfcrel` / `com.google.android.apps.wallet.main.WalletActivity` (Google Wallet)

**Matching Predicate**:
`isSensitive(component) == component != null && (component.packageName in blockedPackages || component in blockedActivities)`

## 3. Runtime Monitoring State Machine (`ForegroundScreenMonitor`)

| Field | Type | Initial | Description |
| --- | --- | --- | --- |
| `monitoringActive` | `Boolean` | `false` | True only when `SnowService` is running, `googleGuardEnabled == true`, screen is ON, and Keyguard is unlocked. |
| `lastQueryTimestamp` | `Long` | `0L` | Upper-bound exclusive wall timestamp (`event.timeStamp + 1L`) for incremental `queryEvents`; `0L` triggers a 24h (`86_400_000 ms`) lookback. |
| `currentComponent` | `ScreenComponent?` | `null` | Ephemeral latest `ACTIVITY_RESUMED` screen kept strictly in RAM. |
| `lastChangeElapsedMs` | `Long` | `0L` | `elapsedRealtime()` timestamp of last foreground component transition. |

### Polling Cadence Rules
- **Suspended (`0` wakeups)**: `!monitoringActive` (service stopped, `googleGuardEnabled == false`, screen off, or Keyguard locked) -> cancel callbacks, clear `currentComponent = null`, reset `lastQueryTimestamp = 0L`, emit unguarded (`false`).
- **No Permission Fallback (`5_000 ms`)**: `monitoringActive && !hasUsageAccess()` -> clear `currentComponent = null`, reset `lastQueryTimestamp = 0L`, emit unguarded (`false`), reschedule in `5_000 ms`.
- **Fast Switch Window (`300 ms`)**: `monitoringActive && hasUsageAccess() && (nowElapsedMs - lastChangeElapsedMs < 10_000L)`.
- **Steady State (`1_000 ms`)**: `monitoringActive && hasUsageAccess() && (nowElapsedMs - lastChangeElapsedMs >= 10_000L)`.

## 4. Overlay Presentation State (`SnowService` + `SnowView`)

| Manual `isPaused` | Guard `isGuarded` | Resulting `SnowView` State | Notification State |
| --- | --- | --- | --- |
| `true` | `false` / `true` | `animate().cancel()`, `visibility = View.GONE`, `setPaused(true)` | Paused (`ACTION_RESUME`) |
| `false` | `true` | `animate().cancel()`, `alpha = 0f`, `visibility = View.INVISIBLE`, `setPaused(true)` | Active (`ACTION_PAUSE`) |
| `false` | `false` | `setPaused(false)`, `visibility = View.VISIBLE`, `alpha(1f)` (`400 ms` fade when exiting `isGuarded`, immediate `alpha = 1f` when exiting manual pause) | Active (`ACTION_PAUSE`) |
