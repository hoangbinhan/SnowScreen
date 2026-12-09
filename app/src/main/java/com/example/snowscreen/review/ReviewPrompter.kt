package com.hoangbinhan.snowscreen.review

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * One-time "rate this app" prompt using the Google Play In-App Review API.
 *
 * Rule: after the user has started the snow effect [START_THRESHOLD] times, the NEXT time they open the app the
 * review sheet is requested once, and never again (until the app is uninstalled and reinstalled; the prefs file is
 * excluded from backup so a reinstall starts fresh). Pro and free users are treated the same.
 *
 * Google decides whether the sheet is actually shown (quota), and the app is not told. [openStorePage] is the
 * always-available manual alternative.
 */
class ReviewPrompter(context: Context) {

    companion object {
        private const val PREF_NAME = "snow_screen_review_prefs"   // excluded from backup, see res/xml/*.xml
        private const val KEY_START_COUNT = "key_start_count"
        private const val KEY_PROMPTED = "key_prompted"
        private const val START_THRESHOLD = 3

        /** Opens the Play Store listing so the user can rate manually (header button). */
        fun openStorePage(context: Context) {
            val pkg = context.packageName
            val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(market)
            } catch (_: ActivityNotFoundException) {
                try {
                    context.startActivity(web)
                } catch (_: ActivityNotFoundException) {
                    // No Play Store and no browser: nothing sensible to do.
                }
            }
        }
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    /** Call each time the user successfully starts the snow effect. */
    fun recordStart() {
        if (prefs.getBoolean(KEY_PROMPTED, false)) return
        val count = prefs.getInt(KEY_START_COUNT, 0)
        if (count < START_THRESHOLD) prefs.edit().putInt(KEY_START_COUNT, count + 1).apply()
    }

    /**
     * Call once per app open (not on rotation). Because starts are only counted while the app is in use, the open that
     * triggers the prompt is always a later one than the open in which the threshold was reached.
     */
    fun maybeRequestReview(activity: Activity) {
        if (prefs.getBoolean(KEY_PROMPTED, false)) return
        if (prefs.getInt(KEY_START_COUNT, 0) < START_THRESHOLD) return

        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener { task ->
            if (!task.isSuccessful || activity.isFinishing || activity.isDestroyed) return@addOnCompleteListener
            // Mark as shown only now, so a failed request (offline, no Play Store) is retried on the next open.
            prefs.edit().putBoolean(KEY_PROMPTED, true).apply()
            manager.launchReviewFlow(activity, task.result)
        }
    }
}
