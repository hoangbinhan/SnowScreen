package com.hoangbinhan.snowscreen.wallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import java.io.File

object WallpaperLauncher {

    /** What to do after one of the [pickerIntents] screens closes. */
    enum class PickerOutcome { DONE, TRY_NEXT, STOP }

    /**
     * A screen that closes almost at once without setting the wallpaper didn't really open (some phones
     * accept the intent and close right away), so the next way in is tried. If the user looked at it and
     * backed out, stop there.
     */
    fun afterPicker(resultOk: Boolean, snowActive: Boolean, elapsedMs: Long): PickerOutcome = when {
        resultOk || snowActive -> PickerOutcome.DONE
        elapsedMs < QUICK_CLOSE_MS -> PickerOutcome.TRY_NEXT
        else -> PickerOutcome.STOP
    }

    private const val QUICK_CLOSE_MS = 1500L
    private const val TAG = "SnowWallpaper"

    /**
     * Ways to the snow wallpaper, best first: its own preview with a "Set wallpaper" button, the system
     * list of live wallpapers, then the phone's wallpaper app. Launched for a result, so no NEW_TASK flag
     * (with it the result comes back at once as cancelled).
     */
    fun pickerIntents(context: Context): List<Intent> = listOf(
        Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(context, SnowWallpaperService::class.java)
        ),
        Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER),
        Intent(Intent.ACTION_SET_WALLPAPER)
    )

    /** Logged so a failing phone shows in Logcat which way in it refused. */
    fun logSkipped(intent: Intent, reason: String) {
        Log.w(TAG, "Wallpaper picker ${intent.action} skipped: $reason")
    }

    fun isSnowWallpaperActive(context: Context): Boolean = try {
        WallpaperManager.getInstance(context).wallpaperInfo?.packageName == context.packageName
    } catch (_: Exception) {
        false
    }

    /**
     * Copies a picked photo into app storage, scaled down to about screen size, for the wallpaper
     * background. Runs on a background thread. Returns false if the photo couldn't be read.
     */
    fun savePickedPhoto(context: Context, uri: Uri): Boolean {
        val metrics = context.resources.displayMetrics
        val maxSide = maxOf(metrics.widthPixels, metrics.heightPixels).coerceAtLeast(1080)
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return false
            val bitmap = uprightByExif(context, uri, decoded)
            val target = WallpaperBackground.file(context)
            val temp = File(context.filesDir, WallpaperBackground.FILE_NAME + ".tmp")
            temp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bitmap.recycle()
            temp.renameTo(target)
        } catch (_: Exception) {
            false
        } catch (_: OutOfMemoryError) {
            false
        }
    }

    /** Camera photos are often stored sideways with an EXIF note; turn them upright. */
    private fun uprightByExif(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val degrees = try {
            context.contentResolver.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }
        if (degrees == 0f) return bitmap
        val rotated = Bitmap.createBitmap(
            bitmap, 0, 0, bitmap.width, bitmap.height,
            Matrix().apply { postRotate(degrees) }, true
        )
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    fun clearPhoto(context: Context) {
        WallpaperBackground.file(context).delete()
    }
}
