package com.hoangbinhan.snowscreen.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import com.hoangbinhan.snowscreen.R

/**
 * Opens the system share sheet with a ready-made invite message and the Play Store link,
 * so users can pass the app on to friends (the main growth loop after a viral spike).
 */
object AppSharer {

    fun storeLink(packageName: String): String =
        "https://play.google.com/store/apps/details?id=$packageName"

    fun share(context: Context) {
        val message = context.getString(R.string.share_app_message, storeLink(context.packageName))
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name))
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(send, context.getString(R.string.share_app_chooser_title))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            // No app can share text: nothing sensible to do.
        }
    }
}
