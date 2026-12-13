package com.hoangbinhan.snowscreen.wallpaper

import android.content.Context
import android.graphics.Canvas
import android.os.Build
import com.hoangbinhan.snowscreen.billing.ProPreferences
import com.hoangbinhan.snowscreen.billing.RewardUnlock
import com.hoangbinhan.snowscreen.model.SnowPreferences
import com.hoangbinhan.snowscreen.model.SnowSettings
import com.hoangbinhan.snowscreen.service.snow.CrystalAtlas
import com.hoangbinhan.snowscreen.service.snow.CrystalLayerRenderer
import com.hoangbinhan.snowscreen.service.snow.SnowAtlas
import com.hoangbinhan.snowscreen.service.snow.SnowConfigMapper
import com.hoangbinhan.snowscreen.service.snow.SnowEngine
import com.hoangbinhan.snowscreen.service.snow.SnowLayerRenderer

/**
 * The snow for the live wallpaper: the same particle engines and renderers as the overlay
 * (natural snow, foreground bokeh, Pro crystals), drawn over a background (the picked photo for Pro).
 */
class WallpaperSnowScene(private val context: Context) {

    private val density = context.resources.displayMetrics.density
    private val background = WallpaperBackground(context)
    private var settings = SnowSettings()
    private var width = 0
    private var height = 0

    private var classicEngine: SnowEngine? = null
    private var classicRenderer: CrystalLayerRenderer? = null
    private var mainEngine: SnowEngine? = null
    private var mainRenderer: SnowLayerRenderer? = null
    private var fgEngine: SnowEngine? = null
    private var fgRenderer: SnowLayerRenderer? = null

    /** Reads the saved settings and Pro state again; called each time the wallpaper becomes visible. */
    fun reload() {
        val saved = SnowPreferences(context).load()
        val isPro = ProPreferences(context).isProUnlocked
        val newSettings = WallpaperSettingsGate.forWallpaper(
            saved,
            isPro = isPro,
            physicsUnlocked = RewardUnlock.physicsUnlocked.value
        )
        val first = classicEngine == null && mainEngine == null && fgEngine == null
        settings = newSettings
        sync(instant = first)
        background.setPhotoAllowed(isPro)
        background.reloadIfChanged()
    }

    fun resize(w: Int, h: Int) {
        width = w
        height = h
        classicEngine?.resize(w, h)
        mainEngine?.resize(w, h)
        fgEngine?.resize(w, h)
        background.resize(w, h)
    }

    fun step(dt: Float) {
        if (WallpaperSettingsGate.drawsCrystals(settings)) classicEngine?.step(dt)
        if (settings.enableNaturalSnow) {
            mainEngine?.step(dt)
            fgEngine?.step(dt)
        }
    }

    fun draw(canvas: Canvas) {
        background.draw(canvas)
        val h = height.toFloat()
        if (WallpaperSettingsGate.drawsCrystals(settings)) {
            val engine = classicEngine
            val renderer = classicRenderer
            if (engine != null && renderer != null) renderer.draw(canvas, engine, h, settings)
        }
        if (settings.enableNaturalSnow) {
            val color = settings.colorNaturalSnow
            val main = mainEngine
            val mainR = mainRenderer
            if (main != null && mainR != null) mainR.draw(canvas, main, h, color)
            val fg = fgEngine
            val fgR = fgRenderer
            if (fg != null && fgR != null) fgR.draw(canvas, fg, h, color)
        }
    }

    fun release() {
        classicRenderer?.release()
        classicRenderer = null
        classicEngine = null
        mainRenderer?.release()
        mainRenderer = null
        mainEngine = null
        fgRenderer?.release()
        fgRenderer = null
        fgEngine = null
        background.release()
    }

    /** Mirrors SnowView.syncEngines(), without the hand-drawn classic flakes. */
    private fun sync(instant: Boolean) {
        val mapped = SnowConfigMapper.map(settings, 0f)

        val rawClassic = mapped.classicConfig
        if (rawClassic != null) {
            val cfg = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                rawClassic.copy(density = rawClassic.density * 0.65f)
            } else {
                rawClassic
            }
            val engine = classicEngine ?: SnowEngine(cfg, density, seed = 3, enableClassicFeatures = true).also {
                classicEngine = it
                if (width > 0 && height > 0) it.resize(width, height)
            }
            if (classicRenderer == null) classicRenderer = CrystalLayerRenderer(CrystalAtlas.create())
            engine.setEnabledTypes(SnowConfigMapper.enabledClassicTypes(settings))
            engine.setConfig(cfg, instant = instant)
        } else {
            classicEngine?.clear()
        }

        val mainCfg = mapped.mainConfig
        if (mainCfg != null) {
            val engine = mainEngine ?: SnowEngine(mainCfg, density, seed = 1).also {
                mainEngine = it
                if (width > 0 && height > 0) it.resize(width, height)
            }
            if (mainRenderer == null) mainRenderer = SnowLayerRenderer(SnowAtlas.createMain())
            engine.setConfig(mainCfg, instant = instant)
        } else {
            mainEngine?.clear()
        }

        val bokehCfg = mapped.bokehConfig
        if (bokehCfg != null) {
            val engine = fgEngine ?: SnowEngine(bokehCfg, density, seed = 2).also {
                fgEngine = it
                if (width > 0 && height > 0) it.resize(width, height)
            }
            if (fgRenderer == null) fgRenderer = SnowLayerRenderer(SnowAtlas.createBokeh())
            engine.setConfig(bokehCfg, instant = instant)
        } else {
            fgEngine?.clear()
        }
    }
}
