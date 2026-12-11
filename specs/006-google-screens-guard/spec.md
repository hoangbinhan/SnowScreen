# Feature Specification: Google Screens Guard (Auto-Hide Overlay on Touch-Protected Screens)

**Feature Branch**: `006-google-screens-guard`  
**Created**: 2026-12-11  
**Status**: Draft  
**Input**: User description: "tôi thấy 1 app cũng làm hiệu ứng snowfall tương tự như app của chúng ta, họ có cái là google quard. Tôi có xin được spec của tính năng đó trên app của họ GOOGLE_SCREENS_QUARD_SPEC.md bạn hãy đọc nó, làm rõ và hãy đưa ra phương án apply cho app của chúng ta. Hiện tại nếu tôi bật hiệu ứng thì dùng một số app của google không thể nhấn dược"

## Clarifications

### Session 2026-12-11

- Q: Đối với 7 ứng dụng Google trong Tập B (Google App, Gmail, Drive, Docs, Calendar, Contacts, Wallet) và màn hình Cài đặt hệ thống, Google Screens Guard bản v1 nên áp dụng phạm vi khớp màn hình nào? → A: Option A — Dùng đúng danh sách gốc trong `GOOGLE_SCREENS_QUARD_SPEC.md` (6 package toàn phần + 7 Activity chính của Google).
- Q: Thẻ Google Screens Guard nên đặt ở vị trí nào trên màn hình chính và người dùng có thể ẩn (dismiss) thẻ khi chưa cấp quyền không? → A: Option A — Đặt cố định một thẻ gọn nhẹ giữa Weather Presets và Snowflake Shapes, chuyển trạng thái tại chỗ từ "Cần cấp quyền + Open Settings" sang "Allowed + Công tắc Bật/Tắt", không cần nút Dismiss.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Automatic Overlay Hiding on Touch-Blocked Google & System Screens (Priority: P1)

While snowfall is active over the user's screen, the user switches to a Google or system screen that blocks touch input whenever any screen overlay is visible (such as permission prompts, app installers, Google Play Store, Google sign-in/payment dialogs, Gmail, Google App, Drive, Docs, Calendar, Contacts, or Wallet). As soon as that protected screen opens, the snow overlay vanishes immediately so every button and control responds normally to taps. When the user leaves the protected screen (returning to the Home screen or another normal app), snowfall fades back in smoothly from where it left off without restarting the effect.

**Why this priority**: This directly solves the core user pain point ("currently when snow is active, buttons in some Google apps cannot be tapped") without forcing users to manually pause or stop snow every time they open a Google or system dialog.

**Independent Test**: Enable snow overlay and grant foreground-app detection permission; open a protected screen (e.g., Play Store or a system permission dialog), verify taps work immediately while snow is hidden, then exit to Home screen and verify snow fades back in smoothly.

**Acceptance Scenarios**:

1. **Given** snowfall is active and foreground-app detection permission is granted, **When** the user opens a protected Google or system screen, **Then** the snow overlay disappears immediately without blocking any touch inputs on that screen and pauses snow motion in the background to save resources.
2. **Given** the snow overlay is temporarily hidden by Google Screens Guard on a protected screen, **When** the user navigates away to a non-protected app or the Home screen, **Then** the snow overlay smoothly fades back into view (approx. 0.4 seconds) and resumes falling seamlessly.
3. **Given** the user manually paused snowfall beforehand, **When** the user enters and then exits a protected screen, **Then** snowfall remains manually paused upon exiting rather than unexpectedly resuming.
4. **Given** the screen turns off or the device is locked, **When** the user leaves the device idle or unlocks later, **Then** background foreground monitoring stops while locked/screen-off and immediately resumes accurate protection once unlocked.

---

### User Story 2 - Optional Foreground Detection Permission Discovery & Status Feedback (Priority: P2)

A user opens SnowScreen without having granted foreground-app detection permission yet. Inside the app, they see a clear, understandable explanation of why some Google screens ignore taps while snowing and a one-tap action to open the system permission screen. Because this feature is optional, declining or ignoring the permission leaves all snow effects working normally. Once the user grants the permission and returns to SnowScreen, the app immediately recognizes the new permission state and updates the UI status without requiring an app restart.

**Why this priority**: Without clear onboarding, permission shortcut, and instant status feedback on return from device Settings, users won't discover or trust an optional sensitive permission.

**Independent Test**: Launch SnowScreen with the permission revoked, verify snow still starts and runs normally, tap the prompt to open system settings, grant access, navigate back to SnowScreen, and verify the UI reflects the granted state right away.

**Acceptance Scenarios**:

1. **Given** foreground detection permission is not granted, **When** the user views the SnowScreen main control screen, **Then** they see a calm, non-blocking, non-dismissible inline card positioned fixed between the Weather Presets and Snowflake Shapes sections explaining why some Google screens ignore taps while snowing and offering a one-tap button to open Usage Access settings (without showing an intrusive startup popup dialog).
2. **Given** the user taps the permission action button, **When** the system settings page opens, **Then** they are guided to SnowScreen's Usage Access toggle (with a safe fallback to the general Usage Access list if the device manufacturer does not support deep-linking directly to the app entry).
3. **Given** the user toggles the permission in device settings and returns to SnowScreen, **When** SnowScreen resumes into the foreground, **Then** the same fixed card transitions in-place to a compact "Allowed" status card with a persistent on/off switch (enabled by default), or reverts in-place to the permission prompt state if permission was revoked.
4. **Given** Usage Access permission is granted and the user toggles the in-app Google Screens Guard switch off (even while snowfall is already active), **When** snowfall runs or the user opens a protected Google screen, **Then** the running overlay immediately reflects the switch state and stays visible instead of auto-hiding until the user turns the switch back on.
5. **Given** the user prefers not to grant this permission, **When** they start or customize snowfall, **Then** SnowScreen continues to operate normally without nagging or disabling any snow features.

---

### User Story 3 - Protected Screen Scope & Battery-Conscious Responsiveness (Priority: P3)

While switching rapidly between apps (for example, tapping a link into Play Store or opening Gmail), the overlay reacts fast enough that users do not experience missed taps. Once the user stays on a single screen for a sustained period, background monitoring slows down automatically to minimize battery usage. Protected coverage includes both whole system/Google utility packages (app store, sign-in/payment services, permission prompts, package installers) and primary entry screens of key Google productivity apps.

**Why this priority**: Rapid transition responsiveness prevents frustrating first-tap failures, while adaptive slowdown and screen-off suspension prevent noticeable battery drain during all-day snow usage.

**Independent Test**: Switch into a protected app and immediately tap controls within half a second to verify responsiveness; leave the device idle on a non-protected screen and verify no excessive battery or rendering activity occurs while hidden or locked.

**Acceptance Scenarios**:

1. **Given** snowfall is active and the user switches from a normal app to a protected screen, **When** the transition occurs, **Then** the overlay hides within roughly one-third of a second so immediate taps land cleanly.
2. **Given** the user opens a system permission dialog or installer popup over another app, **When** that dialog takes focus, **Then** Google Screens Guard detects it and hides the snow overlay until the dialog closes.
3. **Given** protected apps match the built-in curated Google and Android system rule set, **When** the user opens any listed package or primary screen, **Then** the overlay hides consistently while remaining visible on all other apps and the Home screen.

### Edge Cases

- What happens when the device manufacturer blocks direct navigation to the app-specific usage-access settings screen? The app gracefully falls back to the general usage-access list screen instead of crashing or failing silently.
- What happens if the user revokes foreground detection permission from device settings while snowfall is already running and currently hidden by the guard? The running service detects the revoked permission within a few seconds, clears its hidden guard state, and smoothly restores snow visibility without needing a service restart.
- What happens if the user switches rapidly into a protected screen and back out before the 0.4-second fade-in finishes? Ongoing reveal animations are canceled immediately on re-entering a protected screen so the overlay never lingers partially visible to block touches.
- What happens if snowfall is stopped or paused via Quick Settings Tile or Notification actions while currently hidden by Google Screens Guard? User stop/pause commands cleanly take precedence and update notification/service state consistently without reviving the overlay unintentionally.
- What happens when SnowScreen itself opens a Google-provided overlay/dialog (such as Play Billing purchase sheet or permission dialog)? Because Play Services / Play Store / Permission Controller are in the protected scope, Google Screens Guard hides snow so the user can complete purchases or grant permissions unobstructed.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST provide Google Screens Guard as a free capability available to all users without requiring a Pro upgrade.
- **FR-002**: System MUST treat foreground-app detection permission as strictly optional; all existing snowfall rendering, presets, customization, and Quick Settings Tile features MUST continue functioning normally if the user declines or revokes it.
- **FR-003**: System MUST provide a fixed, calm, non-blocking, non-dismissible inline Google Screens Guard card positioned between Weather Presets and Snowflake Shapes on the main screen (without a forced startup dialog) when Usage Access permission is missing, explaining why certain Google screens ignore taps while snow is active and offering a one-tap action to open system permission settings with fallback handling for manufacturer variations.
- **FR-004**: System MUST refresh the permission status automatically whenever the user returns to the app's main screen; once Usage Access is granted, the same inline card MUST transition in-place to a compact "Allowed" status card containing a persistent on/off switch (defaulting to enabled) that controls auto-hiding live even while snowfall is already running, and reverting in-place to the prompt state if permission is later revoked.
- **FR-005**: When active with Usage Access granted and the in-app Google Screens Guard switch enabled, the overlay service MUST perform an immediate initial foreground check on service start and device unlock (to avoid flashing snow over an already-open protected screen) and then monitor foreground screen transitions using adaptive timing: fast detection right after screen switches (~300 ms within the first 10 seconds), lower-frequency steady-state checks (~1000 ms) after remaining on one screen, slow fallback checks (~5000 ms) when permission is missing, and complete suspension while the device screen is off or locked (as well as pausing polling and clearing any active guard hide immediately when the user turns the in-app guard switch off).
- **FR-006**: System MUST determine protected status using the built-in curated rule set for v1 (no user custom app picker or broad installed-package query needed):
  - Whole-package rules: Google Play Store (`com.android.vending`), Google Play Services dialogs (`com.google.android.gms`), Google & AOSP Permission Controller (`com.google.android.permissioncontroller`, `com.android.permissioncontroller`), and Google & AOSP Package Installer (`com.google.android.packageinstaller`, `com.android.packageinstaller`).
  - Specific screen `(packageName, className)` rules: Google App (`com.google.android.googlequicksearchbox` / `GoogleAppActivity`), Gmail (`com.google.android.gm` / `MailActivityGmail`), Google Drive (`com.google.android.apps.docs` / `NavigationActivity`), Google Docs (`com.google.android.apps.docs.editors.docs` / `HomescreenActivity`), Google Calendar (`com.google.android.calendar` / `AllInOneCalendarActivity`), Google Contacts (`com.google.android.contacts` / `PeopleActivity`), and Google Wallet (`com.google.android.apps.walletnfcrel` / `WalletActivity`).
- **FR-007**: Immediately upon detecting a protected foreground screen, the service MUST cancel any ongoing reveal animation, make the snow overlay completely invisible and zero-opacity at zero delay so underlying touches are never obscured, and pause animation frame updates to avoid wasted processing while hidden.
- **FR-008**: Upon leaving a protected foreground screen (provided the user has not manually paused or stopped snowfall), the service MUST make the overlay visible, resume animation updates smoothly from existing particle positions, and fade opacity back to full visibility over 400 ms without tearing down and recreating the overlay window.
- **FR-009**: System MUST isolate Google Screens Guard auto-hide state from user-initiated Pause/Resume actions (via notification or app controls) so auto-hiding never alters the user's pause preference or notification Pause/Resume state.
- **FR-010**: System MUST evaluate all foreground-app events strictly in memory on-device and MUST NOT store, log to crash reports, or transmit analytics about which third-party apps or screens the user opens.

### Key Entities

- **Protected Screen Rule**: Defines whether a foreground screen triggers overlay hiding, either matching an entire application package (e.g., Play Store, permission dialogs, installers) or a specific application package plus screen identifier pair (e.g., Gmail main inbox screen).
- **Guard Monitoring State**: Runtime state tracking whether foreground detection permission is available, whether the user's Google Screens Guard preference is enabled (`true` by default), the last observed foreground screen, time of last screen change (to choose adaptive polling cadence), and whether the overlay is currently hidden by Google Screens Guard independently of user manual pause.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of taps on protected Google and system screens listed in the curated protected set (Play Store, Permission dialogs, Package Installer, Wallet, Gmail, Google App, Drive, Docs, Calendar, Contacts) register cleanly on the first attempt once Google Screens Guard is active, with overlay hiding occurring within 350 ms of switching screens.
- **SC-002**: Returning from any protected screen restores snowfall smoothly via a 400 ms fade-in with zero lost particle state or full-screen flicker in 100% of transitions.
- **SC-003**: Foreground monitoring consumes zero CPU/polling wakeups while the screen is off or locked, and drops to at most 1 check per second once the user remains on the same screen for more than 10 seconds.
- **SC-004**: Users without foreground-app detection permission granted experience zero crashes, zero forced permission loops, and 100% continuity of all existing snow features.
- **SC-005**: Zero third-party foreground app identifiers are ever persisted or transmitted off-device.

## Assumptions

- **Platform Behavior**: Android enforces touch-obscuring filters (`filterTouchesWhenObscured` / obscured-touch window rules) inside sensitive system and Google applications whenever an active visible overlay window sits above them; setting the overlay view invisible at zero opacity removes the obscuring condition without removing the window.
- **Permission Grant Model**: Usage/foreground access on Android must be manually toggled by the user in system Settings and cannot be granted via a standard runtime allow/deny popup dialog.
- **Curated Screen Identifiers**: Confirmed for v1 to follow exact rule parity with `GOOGLE_SCREENS_QUARD_SPEC.md` (6 whole packages + 7 specific Google main Activity pairs, excluding `com.android.settings` and secondary sub-activities for v1); any manufacturer-specific or additional screens can be added incrementally in future updates without altering core guard architecture.
- **Privacy Compliance**: Keeping foreground screen inspection strictly ephemeral and local aligns with Google Play Store user-data policies for optional convenience features.
