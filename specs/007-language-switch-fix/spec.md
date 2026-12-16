# Spec: Language switch takes effect at once

**Feature**: `007-language-switch-fix`
**Date**: 2026-12-16
**Status**: Implemented on master, waiting for a device test

## Problem

Picking another language in the first-launch picker or with the language button under Start left the
app in the old language.

## Cause

The app ships as an Android App Bundle with Google Play's default language splits. Play then installs
only the translations for the phone's own languages. The in-app picker switches the locale correctly
(`LocaleManager` on Android 13+, our own preference and `recreate()` before that), but the chosen
language's `values-*` resources are not on the phone, so Android falls back to the default strings.
Builds installed straight from Android Studio carry every translation, which is why it only shows up
in a Play install. (Not confirmed on a device: no Android SDK in the cloud session.)

## Changes

1. `app/build.gradle.kts`: `bundle { language { enableSplit = false } }`, so every install carries all
   24 translations (strings only, a few hundred KB at most).
2. Running snow service: the foreground notification and its channel name are rebuilt in the new
   language right away (`onConfigurationChanged` on Android 13+, `SnowService.refreshLanguage()` from the
   picker on Android 12 and older). Before, they kept the old language until the service restarted.
3. Android 12 and older: choosing "phone's language" after another language now switches contexts back
   to the system locales (before, a context could keep the old choice), and the first-launch picker
   preselects the phone's real language, not the app's current default locale.
4. Language list and locale matching moved to plain-Kotlin `LanguageCatalog` so JVM tests cover them.
5. Separate small request: the ON / PAUSED / OFF status pill at the top right of the main screen is
   removed. The `status_*` strings stay in the resources, unused.

## Tests

`LanguageCatalogTest` (JVM): phone locale matching, every choice has a `values-*` folder, the
`locales_config.xml` list equals the in-app list, and language splits stay off in `build.gradle.kts`.

## Device check

1. Build a release bundle, upload to internal testing, install from Play.
2. Open the language button, pick a language other than the phone's (for example Русский): every
   screen switches at once.
3. With the snow running, switch language: the notification text and buttons switch too.
4. Pick "phone's language": the app goes back to the phone's language.
5. The top right of the main screen shows only the share and rate buttons.
