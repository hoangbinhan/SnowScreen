package com.hoangbinhan.snowscreen.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.os.Build
import android.os.PowerManager
import android.view.Choreographer
import android.view.View
import com.hoangbinhan.snowscreen.model.SnowSettings
import com.hoangbinhan.snowscreen.service.snow.CrystalAtlas
import com.hoangbinhan.snowscreen.service.snow.CrystalLayerRenderer
import com.hoangbinhan.snowscreen.service.snow.SnowAtlas
import com.hoangbinhan.snowscreen.service.snow.SnowConfigMapper
import com.hoangbinhan.snowscreen.service.snow.SnowEngine
import com.hoangbinhan.snowscreen.service.snow.SnowLayerRenderer

class SnowView(context: Context, private var settings: SnowSettings = SnowSettings()) : View(context), Choreographer.FrameCallback {

    private var lastFrameTimeNanos: Long = 0L
    private val choreographer = Choreographer.getInstance()
    private var isAnimating = false
    private var paused = false
    // The service can be restarted by the system while the screen is off, so don't assume it's on.
    private var screenOn = (context.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive

    private var tiltWind = 0f

    private val dpDensity = resources.displayMetrics.density
    private var classicEngine: SnowEngine? = null
    private var classicRenderer: CrystalLayerRenderer? = null
    private var mainEngine: SnowEngine? = null
    private var mainRenderer: SnowLayerRenderer? = null
    private var fgEngine: SnowEngine? = null
    private var fgRenderer: SnowLayerRenderer? = null

    init {
        setBackgroundColor(Color.TRANSPARENT)
        syncEngines(instant = true)
    }

    fun updateSettings(newSettings: SnowSettings) {
        settings = newSettings
        if (!newSettings.sensorTiltEnabled) {
            tiltWind = 0f
        }
        syncEngines(instant = false)
        invalidate()
    }

    fun updateTilt(tiltX: Float) {
        val newTilt = if (settings.sensorTiltEnabled) {
            // Smooth sideways wind drift from sensor X axis tilt
            -(tiltX * 0.2f).coerceIn(-2.0f, 2.0f)
        } else {
            0f
        }
        if (newTilt != tiltWind) {
            tiltWind = newTilt
            syncEngines(instant = false)
        }
    }

    private fun syncEngines(instant: Boolean) {
        val mapped = SnowConfigMapper.map(settings, tiltWind)

        val rawClassicCfg = mapped.classicConfig
        if (rawClassicCfg != null) {
            // Adaptive particle cap on pre-API 29 software drawBitmap path keeps interactions smooth
            val classicCfg = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                rawClassicCfg.copy(density = rawClassicCfg.density * 0.65f)
            } else {
                rawClassicCfg
            }
            val engine = classicEngine ?: SnowEngine(
                classicCfg,
                dpDensity,
                seed = 3,
                enableClassicFeatures = true
            ).also {
                classicEngine = it
                if (width > 0 && height > 0) it.resize(width, height)
            }
            if (classicRenderer == null) {
                classicRenderer = CrystalLayerRenderer(CrystalAtlas.create())
            }
            engine.setEnabledTypes(SnowConfigMapper.enabledClassicTypes(settings))
            engine.setConfig(classicCfg, instant = instant)
        } else {
            classicEngine?.clear()
        }

        val mainCfg = mapped.mainConfig
        if (mainCfg != null) {
            val engine = mainEngine ?: SnowEngine(mainCfg, dpDensity, seed = 1).also {
                mainEngine = it
                if (width > 0 && height > 0) it.resize(width, height)
            }
            if (mainRenderer == null) {
                mainRenderer = SnowLayerRenderer(SnowAtlas.createMain())
            }
            engine.setConfig(mainCfg, instant = instant)
        } else {
            mainEngine?.clear()
        }

        val bokehCfg = mapped.bokehConfig
        if (bokehCfg != null) {
            val engine = fgEngine ?: SnowEngine(bokehCfg, dpDensity, seed = 2).also {
                fgEngine = it
                if (width > 0 && height > 0) it.resize(width, height)
            }
            if (fgRenderer == null) {
                fgRenderer = SnowLayerRenderer(SnowAtlas.createBokeh())
            }
            engine.setConfig(bokehCfg, instant = instant)
        } else {
            fgEngine?.clear()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        classicEngine?.resize(w, h)
        mainEngine?.resize(w, h)
        fgEngine?.resize(w, h)
    }

    /** Freezes the animation (no frame callbacks, no drawing) while paused; resumes without a time jump. */
    fun setPaused(paused: Boolean) {
        if (this.paused == paused) return
        this.paused = paused
        if (paused) stopAnimation() else startAnimation()
    }

    /** Stops the frame loop while the screen is off, and (re)starts it when the screen comes back. */
    fun setScreenOn(on: Boolean) {
        screenOn = on
        if (on) startAnimation() else stopAnimation()
    }

    private fun startAnimation() {
        if (paused || !screenOn || !isAttachedToWindow) return
        // Remove first: this revives a stalled loop without ever running two loops at once.
        choreographer.removeFrameCallback(this)
        isAnimating = true
        lastFrameTimeNanos = 0L
        choreographer.postFrameCallback(this)
        invalidate()
    }

    private fun stopAnimation() {
        isAnimating = false
        choreographer.removeFrameCallback(this)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startAnimation()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stopAnimation()
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!isAnimating) return

        // Clamped so a long gap between frames doesn't throw every flake off screen at once.
        val deltaSec = if (lastFrameTimeNanos == 0L) {
            0.016f
        } else {
            ((frameTimeNanos - lastFrameTimeNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
        }
        lastFrameTimeNanos = frameTimeNanos

        if (SnowConfigMapper.hasClassicShapesEnabled(settings)) {
            classicEngine?.step(deltaSec)
        }
        if (settings.enableNaturalSnow) {
            mainEngine?.step(deltaSec)
            fgEngine?.step(deltaSec)
        }
        invalidate()

        choreographer.postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val viewHeight = height.toFloat()

        if (SnowConfigMapper.hasClassicShapesEnabled(settings)) {
            classicRenderer?.let { renderer ->
                classicEngine?.let { engine -> renderer.draw(canvas, engine, viewHeight, settings) }
            }
        }

        if (settings.enableNaturalSnow) {
            val naturalColor = settings.colorNaturalSnow
            mainRenderer?.let { renderer ->
                mainEngine?.let { engine -> renderer.draw(canvas, engine, viewHeight, naturalColor) }
            }
            fgRenderer?.let { renderer ->
                fgEngine?.let { engine -> renderer.draw(canvas, engine, viewHeight, naturalColor) }
            }
        }
    }

    fun release() {
        stopAnimation()
        classicRenderer?.release()
        classicRenderer = null
        classicEngine = null
        mainRenderer?.release()
        mainRenderer = null
        mainEngine = null
        fgRenderer?.release()
        fgRenderer = null
        fgEngine = null
    }
}
