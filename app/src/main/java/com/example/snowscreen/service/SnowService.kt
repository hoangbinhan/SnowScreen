package com.hoangbinhan.snowscreen.service

import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.hoangbinhan.snowscreen.MainActivity
import com.hoangbinhan.snowscreen.R
import com.hoangbinhan.snowscreen.billing.ProPreferences
import com.hoangbinhan.snowscreen.billing.ProTrialPolicy
import com.hoangbinhan.snowscreen.model.SnowPreferences
import com.hoangbinhan.snowscreen.model.SnowSettings
import com.hoangbinhan.snowscreen.model.WeatherMode
import com.hoangbinhan.snowscreen.service.guard.ForegroundScreenMonitor
import java.lang.ref.WeakReference

class SnowService : Service(), SensorEventListener {

    private var windowManager: WindowManager? = null
    private var snowView: SnowView? = null
    private var currentSettings = SnowSettings()

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var keyguardManager: KeyguardManager? = null
    private var powerManager: PowerManager? = null
    private var foregroundMonitor: ForegroundScreenMonitor? = null
    private var isGuarded = false
    private var isBillingGuarded = false
    private val isAnyGuardActive: Boolean
        get() = isGuarded || isBillingGuarded
    private val mainHandler = Handler(Looper.getMainLooper())

    /** Drops Pro-only settings when a 1-hour ad trial runs out while the snow is on screen. */
    private val trialEndRunnable = Runnable { reapplyProGates() }
    private val overlayRecoveryRunnable = Runnable {
        if (isRunning && !isPaused && !isAnyGuardActive && isScreenActiveAndUnlocked() && snowView != null) {
            reattachOverlay(fadeInOnReveal = false)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> onScreenOff()
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> onScreenOn()
            }
        }
    }

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_UPDATE = "ACTION_UPDATE"
        private const val TRIAL_END_GRACE_MS = 500L
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_RESUME = "ACTION_RESUME"
        const val ACTION_BILLING_GUARD_START = "ACTION_BILLING_GUARD_START"
        const val ACTION_BILLING_GUARD_END = "ACTION_BILLING_GUARD_END"

        const val EXTRA_FLAKE_COUNT = "EXTRA_FLAKE_COUNT"
        const val EXTRA_SPEED = "EXTRA_SPEED"
        const val EXTRA_SIZE = "EXTRA_SIZE"
        const val EXTRA_WIND = "EXTRA_WIND"
        const val EXTRA_TILT_ENABLED = "EXTRA_TILT_ENABLED"
        const val EXTRA_GUSTS_ENABLED = "EXTRA_GUSTS_ENABLED"
        const val EXTRA_3D_SNOW = "EXTRA_3D_SNOW"
        const val EXTRA_NATURAL_CLASSIC = "EXTRA_NATURAL_CLASSIC"
        const val EXTRA_GOOGLE_GUARD = "EXTRA_GOOGLE_GUARD"
        const val EXTRA_DENDRITE = "EXTRA_DENDRITE"
        const val EXTRA_HEXAGON = "EXTRA_HEXAGON"
        const val EXTRA_STAR = "EXTRA_STAR"
        const val EXTRA_CLUSTER = "EXTRA_CLUSTER"
        const val EXTRA_DIAMOND = "EXTRA_DIAMOND"
        const val EXTRA_STAR12 = "EXTRA_STAR12"
        const val EXTRA_CROSS = "EXTRA_CROSS"
        const val EXTRA_DUST = "EXTRA_DUST"
        const val EXTRA_NATURAL_SNOW = "EXTRA_NATURAL_SNOW"
        const val EXTRA_COLOR_DENDRITE = "EXTRA_COLOR_DENDRITE"
        const val EXTRA_COLOR_HEXAGON = "EXTRA_COLOR_HEXAGON"
        const val EXTRA_COLOR_STAR = "EXTRA_COLOR_STAR"
        const val EXTRA_COLOR_CLUSTER = "EXTRA_COLOR_CLUSTER"
        const val EXTRA_COLOR_DIAMOND = "EXTRA_COLOR_DIAMOND"
        const val EXTRA_COLOR_STAR12 = "EXTRA_COLOR_STAR12"
        const val EXTRA_COLOR_CROSS = "EXTRA_COLOR_CROSS"
        const val EXTRA_COLOR_DUST = "EXTRA_COLOR_DUST"
        const val EXTRA_COLOR_NATURAL_SNOW = "EXTRA_COLOR_NATURAL_SNOW"
        const val EXTRA_WEATHER_MODE = "EXTRA_WEATHER_MODE"
        const val EXTRA_LIGHT_BORDER = "EXTRA_LIGHT_BORDER"
        const val EXTRA_SNOW_PILE = "EXTRA_SNOW_PILE"
        const val EXTRA_SANTA_SLEIGH = "EXTRA_SANTA_SLEIGH"
        const val EXTRA_FALLING_GIFTS = "EXTRA_FALLING_GIFTS"
        const val EXTRA_FIREWORKS = "EXTRA_FIREWORKS"

        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "snow_service_channel"
        private const val GUARD_FADE_IN_MS = 400L

        var isRunning = false
            private set

        var isPaused = false
            private set

        private var activeInstance: WeakReference<SnowService>? = null

        /**
         * Temporarily hides or restores the overlay around in-app Google Play Billing sheets
         * so Play Payment never drops taps under filterTouchesWhenObscured, even without Usage Access.
         */
        fun setBillingGuarded(context: Context, active: Boolean) {
            val runningService = activeInstance?.get()
            if (runningService != null) {
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    runningService.setBillingGuarded(active)
                } else {
                    runningService.mainHandler.post { runningService.setBillingGuarded(active) }
                }
                return
            }
            if (!isRunning) return
            val action = if (active) ACTION_BILLING_GUARD_START else ACTION_BILLING_GUARD_END
            context.startService(Intent(context, SnowService::class.java).apply { this.action = action })
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        activeInstance = WeakReference(this)
        // Covers both a normal Start and a restart by the system, where no settings arrive in the intent.
        currentSettings = SnowPreferences(this).load().withProGates()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        keyguardManager = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
        powerManager = getSystemService(POWER_SERVICE) as PowerManager
        foregroundMonitor = ForegroundScreenMonitor(this) { guarded ->
            updateGuardState(newIsGuarded = guarded)
        }

        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, screenFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun isScreenActiveAndUnlocked(): Boolean {
        val interactive = powerManager?.isInteractive != false
        val locked = keyguardManager?.isKeyguardLocked == true
        return interactive && !locked
    }

    private fun updateGuardMonitoring(syncImmediate: Boolean) {
        val monitor = foregroundMonitor ?: return
        val active = (isRunning || snowView != null) && currentSettings.googleGuardEnabled
        monitor.updateMonitoring(
            enabled = active,
            screenActiveAndUnlocked = isScreenActiveAndUnlocked(),
            syncImmediate = syncImmediate,
        )
    }

    private fun scheduleOverlayRecovery() {
        if (!isRunning || isPaused || isAnyGuardActive || !isScreenActiveAndUnlocked()) return
        mainHandler.removeCallbacks(overlayRecoveryRunnable)
        mainHandler.post(overlayRecoveryRunnable)
    }

    private fun updateGuardState(
        newIsGuarded: Boolean = isGuarded,
        newIsBillingGuarded: Boolean = isBillingGuarded,
    ) {
        val wasAnyGuard = isAnyGuardActive
        isGuarded = newIsGuarded
        isBillingGuarded = newIsBillingGuarded
        val nowAnyGuard = isAnyGuardActive
        if (wasAnyGuard != nowAnyGuard) {
            syncOverlayPresentation(fadeInOnReveal = wasAnyGuard && !nowAnyGuard)
        }
    }

    private fun setBillingGuarded(active: Boolean) {
        if (isBillingGuarded == active) return
        val wasAnyGuard = isAnyGuardActive
        isBillingGuarded = active
        if (active) {
            if (!wasAnyGuard) {
                syncOverlayPresentation(fadeInOnReveal = false)
            }
            return
        }
        if (isRunning) {
            updateGuardMonitoring(syncImmediate = true)
        }
        if (wasAnyGuard && !isAnyGuardActive && snowView?.visibility != View.VISIBLE) {
            syncOverlayPresentation(fadeInOnReveal = true)
        }
    }

    private fun onScreenOff() {
        mainHandler.removeCallbacks(overlayRecoveryRunnable)
        snowView?.setScreenOn(false)
        unregisterSensor()
        foregroundMonitor?.updateMonitoring(
            enabled = false,
            screenActiveAndUnlocked = false,
            syncImmediate = false,
        )
    }

    private fun onScreenOn() {
        // The trial timer does not tick in deep sleep, so check again when the screen comes back.
        reapplyProGates()
        if (snowView == null) return
        // While locked the overlay is hidden by the system; USER_PRESENT brings us back here after unlock.
        if (keyguardManager?.isKeyguardLocked != true) {
            updateGuardMonitoring(syncImmediate = true)
            reattachOverlay(fadeInOnReveal = false)
        }
        snowView?.setScreenOn(true)
        unregisterSensor()
        if (currentSettings.sensorTiltEnabled) {
            registerSensor()
        }
    }

    /**
     * Gives the snow a fresh window after being hidden (screen off, OS overlay suppression, or Guard).
     * Reuses the same [SnowView] instance so particle state stays intact while avoiding stale surfaces.
     */
    private fun reattachOverlay(fadeInOnReveal: Boolean = false) {
        val view = snowView ?: return
        mainHandler.removeCallbacks(overlayRecoveryRunnable)
        try {
            if (view.parent != null) {
                windowManager?.removeViewImmediate(view)
            }
            val shouldFadeIn = fadeInOnReveal && !isPaused && !isAnyGuardActive
            applyOverlayPresentationState(view, fadeInOnReveal = shouldFadeIn, deferFade = shouldFadeIn)
            windowManager?.addView(view, overlayParams())
            if (shouldFadeIn) {
                view.post {
                    if (isRunning && snowView === view && !isPaused && !isAnyGuardActive && view.isAttachedToWindow) {
                        view.animate().alpha(1f).setDuration(GUARD_FADE_IN_MS).start()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> if (isRunning) setPaused(true)
            ACTION_RESUME -> if (isRunning) setPaused(false)
            ACTION_BILLING_GUARD_START -> if (isRunning) setBillingGuarded(true)
            ACTION_BILLING_GUARD_END -> if (isRunning) setBillingGuarded(false)
            ACTION_UPDATE -> {
                val wasTiltEnabled = currentSettings.sensorTiltEnabled
                currentSettings = applyIntentExtras(intent, currentSettings)
                snowView?.updateSettings(currentSettings)
                if (isRunning) {
                    updateGuardMonitoring(syncImmediate = true)
                }

                if (currentSettings.sensorTiltEnabled && !wasTiltEnabled) {
                    registerSensor()
                } else if (!currentSettings.sensorTiltEnabled && wasTiltEnabled) {
                    unregisterSensor()
                }
            }
            else -> {
                if (intent != null) {
                    currentSettings = applyIntentExtras(intent, currentSettings)
                }
                if (!isRunning) {
                    isRunning = true
                    startForegroundServiceWithNotification()
                    showSnowOverlay()
                    if (currentSettings.sensorTiltEnabled) {
                        registerSensor()
                    }
                } else {
                    snowView?.updateSettings(currentSettings)
                    updateGuardMonitoring(syncImmediate = true)
                }
            }
        }
        return START_STICKY
    }

    private fun setPaused(paused: Boolean) {
        isPaused = paused
        syncOverlayPresentation(fadeInOnReveal = false)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .notify(NOTIFICATION_ID, buildNotification())
    }

    /** Applies manual pause (View.GONE) and automatic/billing guard (alpha=0/INVISIBLE) independently. */
    private fun syncOverlayPresentation(fadeInOnReveal: Boolean) {
        val view = snowView ?: return
        val revealingFromHidden = !isPaused && !isAnyGuardActive && view.visibility != View.VISIBLE
        if (revealingFromHidden && view.parent != null) {
            reattachOverlay(fadeInOnReveal = fadeInOnReveal)
        } else {
            applyOverlayPresentationState(view, fadeInOnReveal = fadeInOnReveal)
        }
    }

    private fun applyOverlayPresentationState(
        view: SnowView,
        fadeInOnReveal: Boolean,
        deferFade: Boolean = false,
    ) {
        view.animate().cancel()
        when {
            isPaused -> {
                view.setPaused(true)
                view.visibility = View.GONE
            }
            isAnyGuardActive -> {
                view.setPaused(true)
                view.alpha = 0f
                view.visibility = View.INVISIBLE
            }
            else -> {
                val wasHidden = view.visibility != View.VISIBLE
                view.visibility = View.VISIBLE
                if (fadeInOnReveal && (wasHidden || deferFade || view.alpha < 1f)) {
                    view.alpha = 0f
                    if (!deferFade) {
                        view.animate().alpha(1f).setDuration(GUARD_FADE_IN_MS).start()
                    }
                } else {
                    view.alpha = 1f
                }
                view.setPaused(false)
            }
        }
    }

    private fun registerSensor() {
        accelerometer?.let { sensor ->
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        }
    }

    private fun unregisterSensor() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val tiltX = event.values[0]
            snowView?.updateTilt(tiltX)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun startForegroundServiceWithNotification() {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = buildNotification()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val toggleIntent = PendingIntent.getService(
            this, 2,
            Intent(this, SnowService::class.java).apply {
                action = if (isPaused) ACTION_RESUME else ACTION_PAUSE
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 3,
            Intent(this, SnowService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(
                getString(if (isPaused) R.string.notification_text_paused else R.string.notification_text_active)
            )
            .setSmallIcon(R.drawable.ic_stat_snow)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                0,
                getString(if (isPaused) R.string.notification_action_resume else R.string.notification_action_pause),
                toggleIntent
            )
            .addAction(0, getString(R.string.notification_action_stop), stopIntent)
            .build()
    }

    private fun showSnowOverlay() {
        if (snowView != null) return

        val view = SnowView(this, currentSettings).apply {
            setOnWindowRevealedFromHidden(::scheduleOverlayRecovery)
        }
        snowView = view
        updateGuardMonitoring(syncImmediate = true)
        applyOverlayPresentationState(view, fadeInOnReveal = false)

        try {
            windowManager?.addView(view, overlayParams())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun applyIntentExtras(intent: Intent, base: SnowSettings): SnowSettings {
        val weatherName = intent.getStringExtra(EXTRA_WEATHER_MODE)
        val weatherMode = WeatherMode.entries.find { it.name == weatherName } ?: base.weatherMode
        return SnowSettings(
            flakeCount = intent.getIntExtra(EXTRA_FLAKE_COUNT, base.flakeCount),
            speedMultiplier = intent.getFloatExtra(EXTRA_SPEED, base.speedMultiplier),
            sizeMultiplier = intent.getFloatExtra(EXTRA_SIZE, base.sizeMultiplier),
            wind = intent.getFloatExtra(EXTRA_WIND, base.wind),
            sensorTiltEnabled = intent.getBooleanExtra(EXTRA_TILT_ENABLED, base.sensorTiltEnabled),
            randomWindGusts = intent.getBooleanExtra(EXTRA_GUSTS_ENABLED, base.randomWindGusts),
            enable3dSnow = intent.getBooleanExtra(EXTRA_3D_SNOW, base.enable3dSnow),
            enableNaturalClassic = intent.getBooleanExtra(EXTRA_NATURAL_CLASSIC, base.enableNaturalClassic),
            googleGuardEnabled = intent.getBooleanExtra(EXTRA_GOOGLE_GUARD, base.googleGuardEnabled),
            enableDendrite = intent.getBooleanExtra(EXTRA_DENDRITE, base.enableDendrite),
            enableHexagon = intent.getBooleanExtra(EXTRA_HEXAGON, base.enableHexagon),
            enableStar = intent.getBooleanExtra(EXTRA_STAR, base.enableStar),
            enableCluster = intent.getBooleanExtra(EXTRA_CLUSTER, base.enableCluster),
            enableDiamond = intent.getBooleanExtra(EXTRA_DIAMOND, base.enableDiamond),
            enableStar12 = intent.getBooleanExtra(EXTRA_STAR12, base.enableStar12),
            enableCross = intent.getBooleanExtra(EXTRA_CROSS, base.enableCross),
            enableDust = intent.getBooleanExtra(EXTRA_DUST, base.enableDust),
            enableNaturalSnow = intent.getBooleanExtra(EXTRA_NATURAL_SNOW, base.enableNaturalSnow),
            colorDendrite = intent.getIntExtra(EXTRA_COLOR_DENDRITE, base.colorDendrite),
            colorHexagon = intent.getIntExtra(EXTRA_COLOR_HEXAGON, base.colorHexagon),
            colorStar = intent.getIntExtra(EXTRA_COLOR_STAR, base.colorStar),
            colorCluster = intent.getIntExtra(EXTRA_COLOR_CLUSTER, base.colorCluster),
            colorDiamond = intent.getIntExtra(EXTRA_COLOR_DIAMOND, base.colorDiamond),
            colorStar12 = intent.getIntExtra(EXTRA_COLOR_STAR12, base.colorStar12),
            colorCross = intent.getIntExtra(EXTRA_COLOR_CROSS, base.colorCross),
            colorDust = intent.getIntExtra(EXTRA_COLOR_DUST, base.colorDust),
            colorNaturalSnow = intent.getIntExtra(EXTRA_COLOR_NATURAL_SNOW, base.colorNaturalSnow),
            weatherMode = weatherMode,
            enableLightBorder = intent.getBooleanExtra(EXTRA_LIGHT_BORDER, base.enableLightBorder),
            enableSnowPile = intent.getBooleanExtra(EXTRA_SNOW_PILE, base.enableSnowPile),
            enableSantaSleigh = intent.getBooleanExtra(EXTRA_SANTA_SLEIGH, base.enableSantaSleigh),
            enableFallingGifts = intent.getBooleanExtra(EXTRA_FALLING_GIFTS, base.enableFallingGifts),
            enableFireworks = intent.getBooleanExtra(EXTRA_FIREWORKS, base.enableFireworks)
        ).withProGates()
    }

    /**
     * Physics & Smart Toggles, Custom Shape Colors and Holiday Effects are Pro-only.
     * Without the purchase they are forced to safe defaults, whatever was saved or sent.
     */
    private fun SnowSettings.withProGates(): SnowSettings {
        val proPreferences = ProPreferences(this@SnowService)
        val nowMs = System.currentTimeMillis()
        scheduleTrialEnd(proPreferences, nowMs)
        return if (proPreferences.hasProAccess(nowMs)) {
            this
        } else {
            copy(
                sensorTiltEnabled = false,
                randomWindGusts = false,
                enable3dSnow = false,
                enableNaturalClassic = false
            ).withAllShapeColors(SnowSettings.DEFAULT_SHAPE_COLOR)
                .withHolidayEffectsOff()
        }
    }

    /** Re-arms the timer that removes Pro settings at the end of a running ad trial. */
    private fun scheduleTrialEnd(proPreferences: ProPreferences, nowMs: Long) {
        mainHandler.removeCallbacks(trialEndRunnable)
        if (proPreferences.isProUnlocked) return
        val leftMs = ProTrialPolicy.remainingMs(proPreferences.proTrialUntilMs, nowMs)
        if (leftMs > 0L) {
            mainHandler.postDelayed(trialEndRunnable, leftMs + TRIAL_END_GRACE_MS)
        }
    }

    private fun reapplyProGates() {
        val gated = currentSettings.withProGates()
        if (gated == currentSettings) return
        currentSettings = gated
        // Tilt input is ignored by SnowView once tilt is off; the sensor is released at the next screen off.
        snowView?.updateSettings(currentSettings)
    }

    private fun overlayParams(): WindowManager.LayoutParams {
        val layoutParamFlags = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            layoutParamFlags,
            PixelFormat.TRANSLUCENT
        ).apply {
            // SHORT_EDGES is deprecated on API 35+; ALWAYS (API 30+) draws into the cutout area on every edge.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            // On API 30+ the system otherwise shrinks the window to stay clear of the navigation bar, which
            // leaves an empty strip under the gesture handle. Fill the whole screen; the system bars still
            // draw above this overlay and it takes no touches, so navigation keeps working.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        val restartServiceIntent = Intent(applicationContext, SnowService::class.java).apply {
            action = ACTION_START
        }
        val restartServicePendingIntent = PendingIntent.getService(
            applicationContext, 1, restartServiceIntent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmService = applicationContext.getSystemService(ALARM_SERVICE) as AlarmManager
        alarmService.set(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + 1000,
            restartServicePendingIntent
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        mainHandler.removeCallbacks(overlayRecoveryRunnable)
        mainHandler.removeCallbacks(trialEndRunnable)
        foregroundMonitor?.stop()
        foregroundMonitor = null
        isGuarded = false
        isBillingGuarded = false
        unregisterReceiver(screenReceiver)
        unregisterSensor()
        isRunning = false
        isPaused = false
        if (snowView != null && windowManager != null) {
            try {
                windowManager?.removeView(snowView)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            snowView?.release()
            snowView = null
        }
    }
}
