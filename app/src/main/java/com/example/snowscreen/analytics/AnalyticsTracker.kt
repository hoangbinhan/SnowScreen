package com.hoangbinhan.snowscreen.analytics

import android.content.Context
import android.os.Bundle
import androidx.core.content.edit
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Single place for funnel events (see specs/003-viral-growth-batch1/contracts/analytics-events.md).
 * Collection itself is switched by consent through [setCollectionAllowed].
 * Events carry no personal data.
 */
class AnalyticsTracker(context: Context) {

    private val firebase = FirebaseAnalytics.getInstance(context.applicationContext)
    private val prefs = context.applicationContext
        .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "snow_screen_analytics_prefs"
        private const val KEY_PREFIX = "once_"

        const val EVENT_PERMISSION_GRANTED = "permission_granted"
        const val EVENT_FIRST_SNOW_START = "first_snow_start"
        const val EVENT_PAYWALL_VIEWED = "paywall_viewed"
        const val EVENT_PURCHASE_COMPLETED = "purchase_completed"
        const val EVENT_PRO_TRIAL_STARTED = "pro_trial_started"
        const val EVENT_RESTORE_RESULT = "restore_result"
        const val EVENT_TILE_TOGGLED = "tile_toggled"
    }

    /** False when consent is required and not given; true otherwise. */
    fun setCollectionAllowed(allowed: Boolean) {
        firebase.setAnalyticsCollectionEnabled(allowed)
    }

    fun permissionGranted(source: String) =
        logOnce(EVENT_PERMISSION_GRANTED, bundle("source" to source))

    fun firstSnowStart() =
        logOnce(EVENT_FIRST_SNOW_START, Bundle())

    fun paywallViewed(origin: String) =
        log(EVENT_PAYWALL_VIEWED, bundle("origin" to origin))

    fun purchaseCompleted(origin: String) =
        log(EVENT_PURCHASE_COMPLETED, bundle("origin" to origin))

    /** A rewarded ad paid out and the 1-hour Pro trial started, from the paywall at [origin]. */
    fun proTrialStarted(origin: String) =
        log(EVENT_PRO_TRIAL_STARTED, bundle("origin" to origin))

    fun restoreResult(result: String, origin: String) =
        log(EVENT_RESTORE_RESULT, bundle("result" to result, "origin" to origin))

    fun tileToggled(action: String) =
        log(EVENT_TILE_TOGGLED, bundle("action" to action))

    /** Standard Firebase "share" event, so it shows up in the default reports. */
    fun appShared(source: String) =
        log(FirebaseAnalytics.Event.SHARE, bundle(FirebaseAnalytics.Param.METHOD to source, FirebaseAnalytics.Param.CONTENT_TYPE to "app_link"))

    private fun log(name: String, params: Bundle) {
        firebase.logEvent(name, params)
    }

    /** One-time events are recorded once per install. */
    private fun logOnce(name: String, params: Bundle) {
        val key = KEY_PREFIX + name
        if (prefs.getBoolean(key, false)) return
        prefs.edit { putBoolean(key, true) }
        log(name, params)
    }

    private fun bundle(vararg pairs: Pair<String, String>): Bundle =
        Bundle().apply { pairs.forEach { (k, v) -> putString(k, v) } }
}
