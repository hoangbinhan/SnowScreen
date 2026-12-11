# Research: Viral Growth Batch 1

Resolves the technical choices in [plan.md](./plan.md). No NEEDS CLARIFICATION markers remain.

## 1. Crash reporting and remote config

- **Decision**: add `com.google.firebase:firebase-crashlytics` and `com.google.firebase:firebase-config` under the existing Firebase BOM 33.7.0; apply the Crashlytics Gradle plugin (`com.google.firebase.crashlytics` 3.x) in the root and app build files.
- **Rationale**: `google-services.json` and the Firebase BOM already exist, so no new project is required. Remote Config avoids a release just to change paywall text.
- **Alternatives**: Sentry or Bugsnag for crashes (second vendor, more setup); a hosted JSON file for remote copy (no fallback logic or caching).

## 2. Analytics consent

- **Decision**: gate Firebase Analytics with `setAnalyticsCollectionEnabled` using the UMP consent state already read in `AdManager.initialize`. Expose a single `AnalyticsTracker`.
- **Rationale**: UMP covers ads, and the same EEA/UK/CH consent is the honest basis for analytics. Users in other regions have no consent requirement, so collection stays on.
- **Alternatives**: consent-mode v2 with Firebase Consent Mode APIs (more correct for Google Ads, but out of scope here; revisit if ads attribution is added).

## 3. Permission onboarding

- **Decision**: refine `PermissionGuideDialog` (exists, 4 steps with images in `res/guide/`). Add a fifth OEM step chosen by `Build.MANUFACTURER` (Xiaomi, Oppo, Samsung; generic otherwise) and rely on the existing `ON_RESUME` check to advance.
- **Rationale**: the guide is already wired to permission state; a new screen would duplicate it.
- **Alternatives**: a separate onboarding activity (larger change, same result).

## 4. Quick Settings tile

- **Decision**: `TileService` subclass, declared with `android.permission.BIND_QUICK_SETTINGS_TILE` and an intent filter for `android.service.quicksettings.action.QS_TILE`. Tap sends `SnowService.ACTION_START` or `ACTION_STOP`; `SnowService.isRunning` drives tile state.
- **Rationale**: `TileService` exists from API 24, matching minSdk. Starting a foreground service from a tile tap is allowed because the user interacted with it.
- **Alternatives**: a home-screen widget (larger scope; Batch 3 candidate).

## 5. Localization

- **Decision**: extract hard-coded strings from `MainActivity.kt`, `ProUnlockDialog.kt`, `PermissionGuideDialog`, `ReviewPrompter`, `BillingManager` toast text, and the notification text in `SnowService`. Add locale folders vi, es, pt-rBR, in (Indonesian), ru, ja. Default `values/` stays English.
- **Rationale**: only `app_name` is currently a resource, so extraction is the main cost of this item.
- **Translation source**: open decision (see below). Machine-drafted translations are reviewed by a native speaker before release.
- **Play listing**: store text in `specs/003-viral-growth-batch1/listing/<locale>.md` and paste into Play Console manually; the Console API is not used.

## Open decisions for the user

- **Translation source**: professional translators, native-speaker review of machine drafts, or machine translation only? Affects the schedule and quality for ja and ru most.
- **Analytics on EEA users who decline**: confirm that zero analytics is acceptable (the plan assumes yes).
