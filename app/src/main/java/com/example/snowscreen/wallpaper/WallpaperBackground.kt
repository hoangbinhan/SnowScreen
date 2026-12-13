package com.hoangbinhan.snowscreen.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import java.io.File

/**
 * What sits behind the snow on the wallpaper: the user's own photo (center-cropped),
 * or the app's night-sky gradient when none was picked.
 * The photo is a Pro feature: without Pro the night sky shows, and the saved photo is kept on disk
 * so it comes back after a purchase or a restore.
 */
class WallpaperBackground(private val context: Context) {

    companion object {
        const val FILE_NAME = "wallpaper_background.jpg"

        fun file(context: Context): File = File(context.filesDir, FILE_NAME)
    }

    private var width = 0
    private var height = 0
    private var photo: Bitmap? = null
    private var loadedStamp = -1L
    private var photoAllowed = false
    private val matrix = Matrix()
    private val photoPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val gradientPaint = Paint()

    fun resize(w: Int, h: Int) {
        if (w == width && h == height) return
        width = w
        height = h
        gradientPaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(0xFF0B132B.toInt(), 0xFF1C2541.toInt(), 0xFF3A506B.toInt()),
            null,
            Shader.TileMode.CLAMP
        )
        loadedStamp = -1L
        reloadIfChanged()
    }

    /** Whether the picked photo may be drawn (Pro only). Takes effect on the next [reloadIfChanged]. */
    fun setPhotoAllowed(allowed: Boolean) {
        photoAllowed = allowed
    }

    /** Loads the picked photo again if it changed since the last load (cheap check otherwise). */
    fun reloadIfChanged() {
        if (width <= 0 || height <= 0) return
        val f = file(context)
        val stamp = if (WallpaperSettingsGate.showsPhoto(photoAllowed, f.exists())) f.lastModified() else 0L
        if (stamp == loadedStamp) return
        loadedStamp = stamp
        photo?.recycle()
        photo = if (stamp == 0L) null else decodeSampled(f)
        updateMatrix()
    }

    fun draw(canvas: Canvas) {
        val bmp = photo
        if (bmp != null && !bmp.isRecycled) {
            canvas.drawBitmap(bmp, matrix, photoPaint)
        } else {
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), gradientPaint)
        }
    }

    fun release() {
        photo?.recycle()
        photo = null
    }

    private fun decodeSampled(f: File): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= width && bounds.outHeight / (sample * 2) >= height) {
            sample *= 2
        }
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
    } catch (e: OutOfMemoryError) {
        null
    }

    private fun updateMatrix() {
        val bmp = photo ?: return
        val scale = maxOf(width / bmp.width.toFloat(), height / bmp.height.toFloat())
        matrix.reset()
        matrix.setScale(scale, scale)
        matrix.postTranslate((width - bmp.width * scale) / 2f, (height - bmp.height * scale) / 2f)
    }
}
