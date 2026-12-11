package com.hoangbinhan.snowscreen.service.guard

import android.app.Activity
import android.app.AppOpsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings

/** Checks and launches Android's optional Usage Access permission settings across API 24–37. */
object UsageAccessHelper {

    fun hasUsageAccess(context: Context): Boolean {
        val appContext = context.applicationContext
        val appOps = appContext.getSystemService(AppOpsManager::class.java) ?: return false
        val uid = Process.myUid()
        val pkg = appContext.packageName
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, uid, pkg)
        } else {
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, uid, pkg)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        val flags = if (context !is Activity) Intent.FLAG_ACTIVITY_NEW_TASK else 0
        val packageSpecific = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            if (flags != 0) addFlags(flags)
        }
        try {
            context.startActivity(packageSpecific)
            return
        } catch (_: ActivityNotFoundException) {
            // OEM ROMs may reject package-scoped Usage Access URIs; fall back to list screen.
        } catch (_: SecurityException) {
            // Fall back to unscoped Usage Access settings screen.
        }

        val fallback = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            if (flags != 0) addFlags(flags)
        }
        try {
            context.startActivity(fallback)
        } catch (_: ActivityNotFoundException) {
            // Safe no-op if the device has no Usage Access settings activity.
        }
    }
}
