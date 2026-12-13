package com.hoangbinhan.snowscreen

import android.app.Application
import android.content.Context
import com.hoangbinhan.snowscreen.locale.AppLanguages
import com.google.firebase.crashlytics.FirebaseCrashlytics

class SnowApplication : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLanguages.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        // Crash reports only from release builds; debug crashes stay on the developer's machine.
        // Remote Config defaults are registered by RemoteConfigRepository.
        FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(!BuildConfig.DEBUG)
    }
}
