package com.hoangbinhan.snowscreen

import android.app.Application
import com.google.firebase.crashlytics.FirebaseCrashlytics

class SnowApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Crash reports only from release builds; debug crashes stay on the developer's machine.
        // Remote Config defaults are registered by RemoteConfigRepository.
        FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(!BuildConfig.DEBUG)
    }
}
