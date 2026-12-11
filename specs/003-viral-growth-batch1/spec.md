# Feature Specification: Viral Growth Batch 1

**Feature Branch**: `003-viral-growth-batch1`

**Created**: 2026-12-11

**Status**: Draft

**Input**: User description: "Batch 1 for SnowScreen, planned now while the app is viral (20k installs overnight, v1.9, Christmas/New Year window ~3 weeks). Scope: (1) Crashlytics + Firebase Remote Config + funnel analytics events; (2) Improved overlay-permission onboarding; (3) Christmas theme pack; (4) Quick Settings Tile; (5) Localization incl. Play listing text. Constraints: keep Pro gating rules; do not regress the Pro restore flow or the Physics lock; minSdk 24, targetSdk 37."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Get through the overlay permission setup without getting lost (Priority: P1)

A new user opens the app and is asked to allow "Draw over other apps". Today many casual users leave at this step. The user is guided one step at a time, with a short visual for each step, and returns to the app automatically once permission is granted. Users on phones from manufacturers that restrict background apps also get a clear hint to allow autostart and remove battery restrictions, so the snow does not stop unexpectedly.

**Why this priority**: The overlay permission is the single biggest drop-off point. Every install that stalls here is lost, and the current spike is wasted without this step.

**Independent Test**: On a fresh install, follow the guide from start to finish on a device without the permission. Confirm each step is shown in order, the app returns to the main screen automatically after granting permission, and the manufacturer-specific hint appears for a supported brand.

**Acceptance Scenarios**:

1. **Given** a fresh install without overlay permission, **When** the user opens the app, **Then** a step-by-step guide explains what to do next, with one action per step.
2. **Given** the user grants the permission in system settings and returns to the app, **Then** the app detects the grant and shows the main screen without the user pressing anything.
3. **Given** the device is from a supported manufacturer (Xiaomi, Oppo, Samsung), **When** the guide reaches the final step, **Then** the user sees the matching autostart and battery-restriction instructions for that brand.
4. **Given** the user already granted permission, **When** the app opens, **Then** the guide does not appear.

---

### User Story 2 - Turn the snow on and off from the notification shade (Priority: P1)

A user who likes the snow can start or stop it from the Quick Settings panel without opening the app. The tile shows whether snow is currently running.

**Why this priority**: Gives daily-use value to people who already have the app, which supports retention. The change is small and independent.

**Independent Test**: Add the tile to Quick Settings, tap it to start the snow, confirm the overlay appears, tap again to stop it, and confirm the tile state matches what is shown on screen.

**Acceptance Scenarios**:

1. **Given** snow is stopped and the overlay permission is granted, **When** the user taps the tile, **Then** snow starts and the tile shows as active.
2. **Given** snow is running, **When** the user taps the tile, **Then** snow stops and the tile shows as inactive.
3. **Given** the overlay permission is not granted, **When** the user taps the tile, **Then** the app opens on the permission guide instead of starting snow.

---

### User Story 3 - Know what is breaking and where users drop off (Priority: P1)

The team can see crashes as they happen, and can see how many users reach each step: permission granted, first snow started, paywall viewed, purchase completed, and restore result. Paywall copy can be changed remotely. No personal data is sent beyond what is needed for these events, and analytics respects the existing consent choice in the EEA/UK/CH.

**Why this priority**: During the spike the team is blind without crash reports and funnel data. Without it, the other stories cannot be evaluated.

**Independent Test**: Trigger a test crash in a debug build and confirm it appears in the crash dashboard. Walk through the funnel on a test device and confirm each event appears in the analytics debug view. Change a paywall text remotely and confirm the new text appears on next launch.

**Acceptance Scenarios**:

1. **Given** the app crashes, **When** the user restarts it, **Then** the crash report is sent to the team.
2. **Given** a user completes each funnel step, **Then** each corresponding event is recorded once.
3. **Given** the paywall copy is changed remotely, **When** the app next launches, **Then** the new copy is shown.
4. **Given** a user in the EEA who has declined ad or analytics consent, **When** they use the app, **Then** no non-essential analytics events are sent.

---

### User Story 4 - Use the app in more languages (Priority: P2)

Users whose phone language is Vietnamese, Spanish, Portuguese (Brazil), Indonesian, Russian or Japanese see the app's interface and the Play Store listing in that language. Users with any other language see English.

**Why this priority**: Viral traffic comes from many countries. Without localization, non-English users see an English-only app and are less likely to keep it or rate it.

**Independent Test**: Set the phone language to each supported language, open the app, and confirm all visible text is translated and no English text remains on the main screens and dialogs. Confirm the Play Store listing exists in each language.

**Acceptance Scenarios**:

1. **Given** the phone language is Vietnamese, **When** the app opens, **Then** all main screen and dialog text is in Vietnamese.
2. **Given** the phone language is not supported, **When** the app opens, **Then** the app shows English.
3. **Given** a new string is added to the app, **Then** it is available in English as a fallback for every supported language.

---

### Edge Cases

- The user denies overlay permission twice: the guide must stay available and not loop endlessly.
- The user toggles the Quick Settings tile while the service is starting or stopping: the tile must show the state that matches the actual overlay after a short delay.
- Remote configuration cannot be reached (offline first launch): the app must use the built-in default paywall copy.
- A phone language is supported but a specific string is missing a translation: English text must appear for that string only, not break the screen.
- Restore and purchase flows (including the Physics lock and Pro gating from the previous release) must keep working unchanged.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The app MUST present the overlay permission as a step-by-step guide with one action per step.
- **FR-002**: The app MUST detect when overlay permission is granted and advance to the main screen without requiring further user input.
- **FR-003**: The app MUST show manufacturer-specific instructions for autostart and battery restrictions to users on Xiaomi, Oppo and Samsung devices.
- **FR-004**: The app MUST provide a Quick Settings tile that starts and stops the snow overlay and reflects whether it is running.
- **FR-005**: When overlay permission is missing, the Quick Settings tile MUST direct the user to the permission guide instead of starting the overlay.
- **FR-006**: The app MUST record analytics events for: overlay permission granted, first snow start, paywall viewed, purchase completed, and restore result (found, not found, unavailable).
- **FR-007**: The app MUST send crash reports to the team.
- **FR-008**: The app MUST use remotely configurable values for paywall copy, with built-in defaults used when no remote values are available.
- **FR-009**: The app MUST NOT send non-essential analytics events to users who have declined consent where consent is required.
- **FR-010**: The app MUST display all user-facing text in Vietnamese, Spanish, Portuguese (Brazil), Indonesian, Russian and Japanese when the device language is one of these, and in English otherwise.
- **FR-011**: The Play Store listing MUST be provided in each supported language.
- **FR-012**: Core snow effects MUST remain free for all users.
- **FR-013**: Physics controls, the configuration sliders and ad removal MUST remain Pro-only, as they are now.
- **FR-014**: The Pro purchase and restore behavior MUST remain unchanged in result, including the restore messages shown to users.

### Key Entities

- **Paywall Copy Setting**: Remotely controlled text shown on the purchase prompt, with defaults.
- **Funnel Event**: A named, one-time record of a user reaching a step (permission granted, first start, paywall viewed, purchase, restore result).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: At least 80% of new users who open the app complete overlay permission setup within their first session (up from current unmeasured baseline, to be recorded in the first week).
- **SC-002**: Crashes are visible to the team within one hour of occurring during the holiday window.
- **SC-003**: Users can start or stop snow from the Quick Settings panel in under 3 seconds.
- **SC-004**: Users on Vietnamese, Spanish, Portuguese, Indonesian, Russian and Japanese phone languages see no untranslated text on the main screens.
- **SC-005**: The paywall copy can be changed for all users within one day, without publishing a new app version.
- **SC-006**: No existing Pro purchase is lost after this release: 100% of users who have Pro before the release still have it after updating and reinstalling.
- **SC-007**: Core snow remains available to all users with no added paywall on the basic snow effect.

## Assumptions

- The holiday window (Christmas/New Year) is the target period for this batch's growth work.
- Crash reporting and remote configuration use the existing Firebase project already linked to the app.
- Consent for non-essential analytics follows the existing consent flow used for ads in the EEA, UK and Switzerland.
- Manufacturer-specific guidance covers Xiaomi, Oppo and Samsung only in this batch; other manufacturers get the generic instructions.
- Translations are produced by the team or a translation service; this spec does not define the translation process.
- The Play Store listing text is updated in each supported language before release.
- The Quick Settings tile is available on Android 7.0 and later, which is within the app's minimum supported version.
- Physics and sliders remain Pro-only; this batch does not change which features are free.
