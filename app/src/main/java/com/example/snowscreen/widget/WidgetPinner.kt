package com.hoangbinhan.snowscreen.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build

/** Asks the launcher to add the countdown widget (Android 8+ launchers that support pinning). */
object WidgetPinner {

    fun canPin(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

    /** Returns false when the launcher can't pin, so the caller can explain how to add it by hand. */
    fun requestPin(context: Context): Boolean {
        if (!canPin(context)) return false
        return AppWidgetManager.getInstance(context).requestPinAppWidget(
            ComponentName(context, CountdownWidgetProvider::class.java),
            null,
            null
        )
    }
}
