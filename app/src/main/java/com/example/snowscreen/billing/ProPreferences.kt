package com.hoangbinhan.snowscreen.billing

import android.content.Context
import android.content.SharedPreferences

class ProPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "snow_screen_pro_prefs"
        private const val KEY_PRO_UNLOCKED = "key_pro_unlocked"
        private const val KEY_PRO_TRIAL_UNTIL = "key_pro_trial_until_ms"
    }

    /** Uses only the stored purchase state in all build variants (debug mirrors production). */
    var isProUnlocked: Boolean
        get() = prefs.getBoolean(KEY_PRO_UNLOCKED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_PRO_UNLOCKED, value).apply()
        }

    /** When the 1-hour Pro trial from a rewarded ad ends (wall clock ms), or 0 if none was started. */
    var proTrialUntilMs: Long
        get() = prefs.getLong(KEY_PRO_TRIAL_UNTIL, 0L)
        set(value) {
            prefs.edit().putLong(KEY_PRO_TRIAL_UNTIL, value).apply()
        }

    fun isTrialActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        ProTrialPolicy.isActive(proTrialUntilMs, nowMs)

    /** Pro features are on: bought, or inside a running ad trial. */
    fun hasProAccess(nowMs: Long = System.currentTimeMillis()): Boolean =
        isProUnlocked || isTrialActive(nowMs)

    /** Starts (or restarts) a 1-hour trial and returns its end time. */
    fun startTrial(nowMs: Long = System.currentTimeMillis()): Long {
        val until = ProTrialPolicy.endFor(nowMs)
        // commit() so the overlay service reads the new value right away.
        prefs.edit().putLong(KEY_PRO_TRIAL_UNTIL, until).commit()
        return until
    }
}
