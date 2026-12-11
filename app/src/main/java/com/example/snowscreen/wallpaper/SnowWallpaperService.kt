package com.hoangbinhan.snowscreen.wallpaper

import android.graphics.Canvas
import android.os.Build
import android.service.wallpaper.WallpaperService
import android.view.Choreographer
import android.view.SurfaceHolder

/**
 * Live wallpaper: snow on the home screen, and on the lock screen when the user picks
 * "Home and lock screen" (Android hides overlay windows over the lock screen, wallpapers are not hidden).
 * Animates only while visible.
 */
class SnowWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = SnowWallpaperEngine()

    inner class SnowWallpaperEngine : Engine(), Choreographer.FrameCallback {

        private val choreographer = Choreographer.getInstance()
        private var scene: WallpaperSnowScene? = null
        private var visible = false
        private var lastFrameNanos = 0L
        private var useHardwareCanvas = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(false)
            scene = WallpaperSnowScene(this@SnowWallpaperService).also { it.reload() }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            scene?.resize(width, height)
            drawFrame()
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            choreographer.removeFrameCallback(this)
            if (isVisible) {
                // Picks up changes made in the app (sliders, Pro, a new photo) since last time.
                scene?.reload()
                lastFrameNanos = 0L
                choreographer.postFrameCallback(this)
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            choreographer.removeFrameCallback(this)
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            visible = false
            choreographer.removeFrameCallback(this)
            scene?.release()
            scene = null
            super.onDestroy()
        }

        override fun doFrame(frameTimeNanos: Long) {
            if (!visible) return
            val dt = if (lastFrameNanos == 0L) {
                0.016f
            } else {
                ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
            }
            lastFrameNanos = frameTimeNanos
            scene?.step(dt)
            drawFrame()
            choreographer.postFrameCallback(this)
        }

        private fun drawFrame() {
            val currentScene = scene ?: return
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = lockCanvas(holder)
                if (canvas != null) currentScene.draw(canvas)
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: IllegalArgumentException) {
                        // Surface went away between lock and post.
                    }
                }
            }
        }

        private fun lockCanvas(holder: SurfaceHolder): Canvas? {
            if (useHardwareCanvas && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    return holder.lockHardwareCanvas()
                } catch (_: Exception) {
                    // Some devices refuse a hardware canvas on wallpaper surfaces; use software from now on.
                    useHardwareCanvas = false
                }
            }
            return try {
                holder.lockCanvas()
            } catch (_: Exception) {
                null
            }
        }
    }
}
