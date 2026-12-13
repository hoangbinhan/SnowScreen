package com.hoangbinhan.snowscreen.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import android.os.PowerManager
import android.view.Choreographer
import android.view.View
import android.view.WindowInsets
import com.hoangbinhan.snowscreen.model.SnowSettings
import com.hoangbinhan.snowscreen.service.pile.SnowPileEffect
import com.hoangbinhan.snowscreen.service.snow.CrystalAtlas
import com.hoangbinhan.snowscreen.service.snow.CrystalLayerRenderer
import com.hoangbinhan.snowscreen.service.snow.SnowAtlas
import com.hoangbinhan.snowscreen.service.snow.SnowConfigMapper
import com.hoangbinhan.snowscreen.service.snow.SnowEngine
import com.hoangbinhan.snowscreen.service.snow.SnowLayerRenderer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class SnowView(context: Context, private var settings: SnowSettings = SnowSettings()) : View(context), Choreographer.FrameCallback {

    private data class Snowflake(
        var x: Float,
        var y: Float,
        var radius: Float,
        var speedY: Float,
        var alpha: Int,
        var baseAlpha: Int,
        var angle: Float,
        var angleSpeed: Float,
        var flakeType: Int, // 0..7
        var depthLayer: Int, // 0: Background, 1: Midground, 2: Foreground
        var isMelting: Boolean,
        var meltStartY: Float,
        var meltEndY: Float
    )

    private val snowflakes = mutableListOf<Snowflake>()
    private val path = Path()

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(230, 240, 245, 255)
        style = Paint.Style.STROKE
        strokeWidth = 2.0f
        strokeCap = Paint.Cap.ROUND
    }

    private var lastFrameTimeNanos: Long = 0L
    private val choreographer = Choreographer.getInstance()
    private var isAnimating = false
    // The service can be restarted by the system while the screen is off, so don't assume it's on.
    private val animationGate = SnowAnimationGate(
        initialScreenOn = (context.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive
    )
    private var onWindowRevealedFromHidden: (() -> Unit)? = null

    private var gustTimer = 0f
    private var currentGustWind = 0f
    private var tiltWind = 0f

    private val dpDensity = resources.displayMetrics.density
    private var classicEngine: SnowEngine? = null
    private var classicRenderer: CrystalLayerRenderer? = null
    private var mainEngine: SnowEngine? = null
    private var mainRenderer: SnowLayerRenderer? = null
    private var fgEngine: SnowEngine? = null
    private var fgRenderer: SnowLayerRenderer? = null

    /** Snow piling up at the bottom (Pro). Created only while it is switched on. */
    private var pile: SnowPileEffect? = null
    /** Space kept free under the pile, in px: the height of a button navigation bar, 0 with gestures. */
    private var pileBottomInset: Int = 0

    init {
        setBackgroundColor(Color.TRANSPARENT)
        syncEngines(instant = true)
        syncPile()
    }

    fun updateSettings(newSettings: SnowSettings) {
        settings = newSettings
        if (!newSettings.sensorTiltEnabled) {
            tiltWind = 0f
        }
        syncEngines(instant = false)
        syncPile()
        invalidate()
    }

    private fun syncPile() {
        if (settings.enableSnowPile) {
            val effect = pile ?: SnowPileEffect(dpDensity).also {
                it.bottomInset = pileBottomInset.toFloat()
                if (width > 0 && height > 0) it.resize(width, height)
                pile = it
            }
            effect.intensity = settings.flakeCount / 70f
        } else {
            pile?.clear()
            pile = null
        }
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

        if (mapped.classicCount > 0) {
            adjustLegacyFlakeCount(mapped.classicCount)
            refreshLegacyFlakeTypes()
        } else {
            snowflakes.clear()
        }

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

    private fun adjustLegacyFlakeCount(targetCount: Int) {
        if (targetCount <= 0) {
            snowflakes.clear()
            return
        }
        val w = width.toFloat().takeIf { it > 0f } ?: 1080f
        val h = height.toFloat().takeIf { it > 0f } ?: 1920f

        while (snowflakes.size < targetCount) {
            snowflakes.add(createLegacyFlake(w, h))
        }
        while (snowflakes.size > targetCount && snowflakes.isNotEmpty()) {
            snowflakes.removeAt(snowflakes.size - 1)
        }
    }

    private fun refreshLegacyFlakeTypes() {
        val enabled = SnowConfigMapper.enabledClassicTypes(settings)
        if (enabled.isEmpty()) return
        for (flake in snowflakes) {
            if (flake.flakeType !in enabled) {
                flake.flakeType = enabled[Random.nextInt(enabled.size)]
            }
        }
    }

    private fun getEnabledFlakeType(): Int {
        val enabled = SnowConfigMapper.enabledClassicTypes(settings)
        return if (enabled.isEmpty()) 0 else enabled[Random.nextInt(enabled.size)]
    }

    private fun createLegacyFlake(w: Float, h: Float, randomizeY: Boolean = true): Snowflake {
        val layerRoll = Random.nextFloat()
        val depthLayer = when {
            layerRoll < 0.3f -> 0
            layerRoll < 0.8f -> 1
            else -> 2
        }

        val (radius, speedY, baseAlpha) = when (depthLayer) {
            0 -> Triple(Random.nextFloat() * 2.5f + 1.5f, Random.nextFloat() * 1.0f + 0.8f, Random.nextInt(100, 150))
            1 -> Triple(Random.nextFloat() * 4.5f + 2.5f, Random.nextFloat() * 2.0f + 1.2f, Random.nextInt(150, 210))
            else -> Triple(Random.nextFloat() * 7.5f + 4.5f, Random.nextFloat() * 3.5f + 2.2f, Random.nextInt(210, 255))
        }

        val isMelting = Random.nextFloat() < 0.2f
        val startY = if (randomizeY) Random.nextFloat() * h else -radius * 4
        val endY = if (isMelting) startY + Random.nextFloat() * (h * 0.4f) + (h * 0.2f) else h * 2f

        return Snowflake(
            x = Random.nextFloat() * w,
            y = startY,
            radius = radius,
            speedY = speedY,
            alpha = baseAlpha,
            baseAlpha = baseAlpha,
            angle = Random.nextFloat() * 360f,
            angleSpeed = (Random.nextFloat() - 0.5f) * 2.5f,
            flakeType = getEnabledFlakeType(),
            depthLayer = depthLayer,
            isMelting = isMelting,
            meltStartY = startY,
            meltEndY = endY
        )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        snowflakes.clear()
        val count = SnowConfigMapper.map(settings, tiltWind).classicCount
        for (i in 0 until count) {
            snowflakes.add(createLegacyFlake(w.toFloat(), h.toFloat(), randomizeY = true))
        }
        classicEngine?.resize(w, h)
        mainEngine?.resize(w, h)
        fgEngine?.resize(w, h)
        pile?.resize(w, h)
    }

    /**
     * Keeps the pile above a button navigation bar so it sits on the bar's top edge instead of under the buttons.
     * With gesture navigation the inset is 0 and the pile sits on the bottom edge of the screen.
     */
    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        pileBottomInset = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
                insets.getInsets(WindowInsets.Type.tappableElement()).bottom
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                @Suppress("DEPRECATION") insets.tappableElementInsets.bottom
            else -> @Suppress("DEPRECATION") insets.systemWindowInsetBottom
        }
        pile?.bottomInset = pileBottomInset.toFloat()
        return super.onApplyWindowInsets(insets)
    }

    fun setOnWindowRevealedFromHidden(listener: (() -> Unit)?) {
        onWindowRevealedFromHidden = listener
    }

    /** Freezes the animation (no frame callbacks, no drawing) while paused; resumes without a time jump. */
    fun setPaused(paused: Boolean) {
        if (animationGate.paused == paused) return
        syncAnimationLoop(animationGate.setPaused(paused))
    }

    /** Stops the frame loop while the screen is off, and (re)starts it when the screen comes back. */
    fun setScreenOn(on: Boolean) {
        syncAnimationLoop(animationGate.setScreenOn(on))
    }

    private fun syncAnimationLoop(shouldAnimate: Boolean) {
        if (shouldAnimate) startAnimation() else stopAnimation()
    }

    private fun startAnimation() {
        if (!animationGate.shouldAnimate) return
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
        syncAnimationLoop(
            animationGate.onAttached(
                viewVisible = visibility == VISIBLE,
                windowVisible = windowVisibility == VISIBLE,
            )
        )
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        syncAnimationLoop(animationGate.onDetached())
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (changedView === this) {
            syncAnimationLoop(animationGate.onViewVisibilityChanged(visibility == VISIBLE))
        }
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        val outcome = animationGate.onWindowVisibilityChanged(visibility == VISIBLE)
        syncAnimationLoop(outcome.shouldAnimate)
        if (outcome.shouldRecoverOverlay) {
            onWindowRevealedFromHidden?.invoke()
        }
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

        if (snowflakes.isNotEmpty()) {
            updateLegacyWindGusts(deltaSec)
            updateLegacySnowflakes(deltaSec)
        }
        if (settings.enableNaturalClassic && SnowConfigMapper.hasClassicShapesEnabled(settings)) {
            classicEngine?.step(deltaSec)
        }
        if (settings.enableNaturalSnow) {
            mainEngine?.step(deltaSec)
            fgEngine?.step(deltaSec)
        }
        pile?.step(deltaSec)
        invalidate()

        choreographer.postFrameCallback(this)
    }

    private fun updateLegacyWindGusts(delta: Float) {
        if (settings.randomWindGusts) {
            gustTimer += delta
            if (gustTimer > 6f) {
                currentGustWind = (Random.nextFloat() - 0.5f) * 6.0f
                gustTimer = 0f
            } else if (gustTimer > 3f) {
                currentGustWind *= 0.95f
            }
        } else {
            currentGustWind = 0f
            gustTimer = 0f
        }
    }

    private fun updateLegacySnowflakes(delta: Float) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // When screen is landscape or heavily tilted, slightly dampen speed (30% reduction) for a smooth, gentle fall
        val isLandscape = w > h || abs(tiltWind) > 1.0f
        val orientationDampener = if (isLandscape) 0.7f else 1.0f

        val speedMul = settings.speedMultiplier * orientationDampener
        val sizeMul = settings.sizeMultiplier
        val baseWind = (settings.wind + currentGustWind + tiltWind) * orientationDampener

        for (flake in snowflakes) {
            val depthFactor = when (flake.depthLayer) {
                0 -> 0.6f
                1 -> 1.0f
                else -> 1.4f
            }

            flake.angle += flake.angleSpeed * delta * 25f
            val sway = sin(Math.toRadians(flake.angle.toDouble())).toFloat() * 1.5f

            val fallSpeed = (flake.speedY * speedMul).coerceAtLeast(0.7f)
            flake.y += fallSpeed * 45f * delta
            flake.x += (sway + baseWind * depthFactor) * 45f * delta

            if (flake.isMelting && flake.y >= flake.meltStartY) {
                val progress = (flake.y - flake.meltStartY) / (flake.meltEndY - flake.meltStartY)
                if (progress >= 1.0f) {
                    resetLegacyFlake(flake, w, h)
                } else {
                    flake.alpha = (flake.baseAlpha * (1.0f - progress)).toInt().coerceAtLeast(0)
                }
            }

            val boundMargin = flake.radius * 6 * sizeMul
            if (flake.y > h + boundMargin) {
                resetLegacyFlake(flake, w, h)
            }
            if (flake.x > w + boundMargin) {
                flake.x = -boundMargin
            } else if (flake.x < -boundMargin) {
                flake.x = w + boundMargin
            }
        }
    }

    private fun resetLegacyFlake(flake: Snowflake, w: Float, h: Float) {
        flake.y = -flake.radius * 4
        flake.x = Random.nextFloat() * w
        flake.alpha = flake.baseAlpha
        flake.flakeType = getEnabledFlakeType()
        flake.isMelting = Random.nextFloat() < 0.2f
        flake.meltStartY = Random.nextFloat() * (h * 0.3f)
        flake.meltEndY = flake.meltStartY + Random.nextFloat() * (h * 0.4f) + (h * 0.2f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val viewHeight = height.toFloat()

        if (!settings.enableNaturalClassic &&
            snowflakes.isNotEmpty() &&
            SnowConfigMapper.hasClassicShapesEnabled(settings)
        ) {
            drawLegacyClassicFlakes(canvas)
        } else if (settings.enableNaturalClassic &&
            SnowConfigMapper.hasClassicShapesEnabled(settings)
        ) {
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

        pile?.draw(canvas)
    }

    private fun drawLegacyClassicFlakes(canvas: Canvas) {
        val sizeMul = settings.sizeMultiplier
        for (layer in 0..2) {
            for (flake in snowflakes) {
                if (flake.depthLayer != layer || flake.alpha <= 0) continue

                val flakeColor = settings.colorForType(flake.flakeType)
                paint.color = flakeColor
                paint.alpha = flake.alpha
                strokePaint.color = if (flakeColor == SnowSettings.DEFAULT_SHAPE_COLOR) {
                    Color.rgb(240, 245, 255)
                } else {
                    flakeColor
                }
                strokePaint.alpha = (flake.alpha * 230) / 255

                val r = flake.radius * sizeMul
                val cx = flake.x
                val cy = flake.y

                canvas.save()
                canvas.rotate(flake.angle, cx, cy)
                drawLegacyFlake(canvas, flake.flakeType, cx, cy, r)
                canvas.restore()
            }
        }
    }

    private fun drawLegacyFlake(canvas: Canvas, flakeType: Int, cx: Float, cy: Float, r: Float) {
        when (flakeType) {
            0 -> {
                canvas.drawCircle(cx, cy, r * 0.35f, paint)
                for (i in 0..5) {
                    val angleRad = i * Math.PI / 3.0
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    canvas.drawLine(cx, cy, cx + cosA * r * 2.2f, cy + sinA * r * 2.2f, strokePaint)

                    val midX = cx + cosA * r * 1.3f
                    val midY = cy + sinA * r * 1.3f
                    drawBranch(canvas, midX, midY, angleRad + Math.PI / 4.0, r * 0.6f)
                    drawBranch(canvas, midX, midY, angleRad - Math.PI / 4.0, r * 0.6f)
                }
            }
            1 -> {
                canvas.drawCircle(cx, cy, r * 0.4f, paint)
                for (i in 0..5) {
                    val angleRad = i * Math.PI / 3.0
                    canvas.drawLine(
                        cx, cy,
                        cx + cos(angleRad).toFloat() * r * 1.8f,
                        cy + sin(angleRad).toFloat() * r * 1.8f,
                        strokePaint
                    )
                }
                for (i in 0..5) {
                    val a1 = i * Math.PI / 3.0
                    val a2 = (i + 1) * Math.PI / 3.0
                    canvas.drawLine(
                        cx + cos(a1).toFloat() * r * 1.8f,
                        cy + sin(a1).toFloat() * r * 1.8f,
                        cx + cos(a2).toFloat() * r * 1.8f,
                        cy + sin(a2).toFloat() * r * 1.8f,
                        strokePaint
                    )
                }
            }
            2 -> {
                canvas.drawCircle(cx, cy, r * 0.4f, paint)
                for (i in 0..3) {
                    val angleRad = i * Math.PI / 4.0
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    canvas.drawLine(
                        cx - cosA * r * 1.8f, cy - sinA * r * 1.8f,
                        cx + cosA * r * 1.8f, cy + sinA * r * 1.8f,
                        strokePaint
                    )
                }
            }
            3 -> {
                canvas.drawCircle(cx, cy, r * 0.7f, paint)
                for (i in 0..5) {
                    val angleRad = i * Math.PI / 3.0
                    canvas.drawCircle(
                        cx + cos(angleRad).toFloat() * r * 1.4f,
                        cy + sin(angleRad).toFloat() * r * 1.4f,
                        r * 0.3f,
                        paint
                    )
                }
            }
            4 -> {
                canvas.drawCircle(cx, cy, r * 0.3f, paint)
                for (i in 0..5) {
                    val angleRad = i * Math.PI / 3.0
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    val tipX = cx + cosA * r * 1.8f
                    val tipY = cy + sinA * r * 1.8f
                    canvas.drawLine(cx, cy, tipX, tipY, strokePaint)

                    path.reset()
                    path.moveTo(tipX, tipY)
                    path.lineTo(tipX - sinA * r * 0.3f, tipY + cosA * r * 0.3f)
                    path.lineTo(tipX + cosA * r * 0.4f, tipY + sinA * r * 0.4f)
                    path.lineTo(tipX + sinA * r * 0.3f, tipY - cosA * r * 0.3f)
                    path.close()
                    canvas.drawPath(path, paint)
                }
            }
            5 -> {
                for (i in 0..11) {
                    val angleRad = i * Math.PI / 6.0
                    val len = if (i % 2 == 0) r * 2.0f else r * 1.2f
                    canvas.drawLine(
                        cx, cy,
                        cx + cos(angleRad).toFloat() * len,
                        cy + sin(angleRad).toFloat() * len,
                        strokePaint
                    )
                }
                canvas.drawCircle(cx, cy, r * 0.4f, paint)
            }
            6 -> {
                for (i in 0..3) {
                    val angleRad = i * Math.PI / 2.0
                    val tipX = cx + cos(angleRad).toFloat() * r * 2.2f
                    val tipY = cy + sin(angleRad).toFloat() * r * 2.2f
                    canvas.drawLine(cx, cy, tipX, tipY, strokePaint)
                    canvas.drawCircle(tipX, tipY, r * 0.3f, paint)
                }
                for (i in 0..3) {
                    val angleRad = i * Math.PI / 2.0 + Math.PI / 4.0
                    canvas.drawLine(
                        cx, cy,
                        cx + cos(angleRad).toFloat() * r * 1.1f,
                        cy + sin(angleRad).toFloat() * r * 1.1f,
                        strokePaint
                    )
                }
            }
            7 -> canvas.drawCircle(cx, cy, r * 1.2f, paint)
        }
    }

    fun release() {
        onWindowRevealedFromHidden = null
        stopAnimation()
        snowflakes.clear()
        classicRenderer?.release()
        classicRenderer = null
        classicEngine = null
        mainRenderer?.release()
        mainRenderer = null
        mainEngine = null
        fgRenderer?.release()
        fgRenderer = null
        fgEngine = null
        pile?.clear()
        pile = null
    }

    private fun drawBranch(canvas: Canvas, mx1: Float, my1: Float, angle: Double, length: Float) {
        canvas.drawLine(
            mx1, my1,
            mx1 + cos(angle).toFloat() * length,
            my1 + sin(angle).toFloat() * length,
            strokePaint
        )
    }
}
