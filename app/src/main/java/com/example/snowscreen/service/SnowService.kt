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
import android.os.IBinder
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.hoangbinhan.snowscreen.MainActivity
import com.hoangbinhan.snowscreen.R
import com.hoangbinhan.snowscreen.model.SnowPreferences
import com.hoangbinhan.snowscreen.model.SnowSettings

class SnowService : Service(), SensorEventListener {

    private var windowManager: WindowManager? = null
    private var snowView: SnowView? = null
    private var currentSettings = SnowSettings()

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var keyguardManager: KeyguardManager? = null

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
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_RESUME = "ACTION_RESUME"

        const val EXTRA_FLAKE_COUNT = "EXTRA_FLAKE_COUNT"
        const val EXTRA_SPEED = "EXTRA_SPEED"
        const val EXTRA_SIZE = "EXTRA_SIZE"
        const val EXTRA_WIND = "EXTRA_WIND"
        const val EXTRA_TILT_ENABLED = "EXTRA_TILT_ENABLED"
        const val EXTRA_GUSTS_ENABLED = "EXTRA_GUSTS_ENABLED"
        const val EXTRA_DENDRITE = "EXTRA_DENDRITE"
        const val EXTRA_HEXAGON = "EXTRA_HEXAGON"
        const val EXTRA_STAR = "EXTRA_STAR"
        const val EXTRA_CLUSTER = "EXTRA_CLUSTER"
        const val EXTRA_DIAMOND = "EXTRA_DIAMOND"
        const val EXTRA_STAR12 = "EXTRA_STAR12"
        const val EXTRA_CROSS = "EXTRA_CROSS"
        const val EXTRA_DUST = "EXTRA_DUST"

        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "snow_service_channel"

        var isRunning = false
            private set

        var isPaused = false
            private set
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // Covers both a normal Start and a restart by the system, where no settings arrive in the intent.
        currentSettings = SnowPreferences(this).load()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        keyguardManager = getSystemService(KEYGUARD_SERVICE) as KeyguardManager

        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, screenFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun onScreenOff() {
        snowView?.setScreenOn(false)
        unregisterSensor()
    }

    private fun onScreenOn() {
        if (snowView == null) return
        // While locked the overlay is hidden by the system; USER_PRESENT brings us back here after unlock.
        if (keyguardManager?.isKeyguardLocked != true) {
            reattachOverlay()
        }
        snowView?.setScreenOn(true)
        unregisterSensor()
        if (currentSettings.sensorTiltEnabled) {
            registerSensor()
        }
    }

    /**
     * Gives the snow a fresh window after the screen was off. Some devices (reported on One UI)
     * leave the old overlay stuck on its last frame until the app is brought to the foreground.
     */
    private fun reattachOverlay() {
        val view = snowView ?: return
        try {
            if (view.parent != null) {
                windowManager?.removeViewImmediate(view)
            }
            windowManager?.addView(view, overlayParams())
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
            ACTION_UPDATE -> {
                val count = intent.getIntExtra(EXTRA_FLAKE_COUNT, currentSettings.flakeCount)
                val speed = intent.getFloatExtra(EXTRA_SPEED, currentSettings.speedMultiplier)
                val size = intent.getFloatExtra(EXTRA_SIZE, currentSettings.sizeMultiplier)
                val wind = intent.getFloatExtra(EXTRA_WIND, currentSettings.wind)
                val tiltEnabled = intent.getBooleanExtra(EXTRA_TILT_ENABLED, currentSettings.sensorTiltEnabled)
                val gustsEnabled = intent.getBooleanExtra(EXTRA_GUSTS_ENABLED, currentSettings.randomWindGusts)
                
                val enableDendrite = intent.getBooleanExtra(EXTRA_DENDRITE, currentSettings.enableDendrite)
                val enableHexagon = intent.getBooleanExtra(EXTRA_HEXAGON, currentSettings.enableHexagon)
                val enableStar = intent.getBooleanExtra(EXTRA_STAR, currentSettings.enableStar)
                val enableCluster = intent.getBooleanExtra(EXTRA_CLUSTER, currentSettings.enableCluster)
                val enableDiamond = intent.getBooleanExtra(EXTRA_DIAMOND, currentSettings.enableDiamond)
                val enableStar12 = intent.getBooleanExtra(EXTRA_STAR12, currentSettings.enableStar12)
                val enableCross = intent.getBooleanExtra(EXTRA_CROSS, currentSettings.enableCross)
                val enableDust = intent.getBooleanExtra(EXTRA_DUST, currentSettings.enableDust)

                val wasTiltEnabled = currentSettings.sensorTiltEnabled
                currentSettings = SnowSettings(
                    flakeCount = count,
                    speedMultiplier = speed,
                    sizeMultiplier = size,
                    wind = wind,
                    sensorTiltEnabled = tiltEnabled,
                    randomWindGusts = gustsEnabled,
                    enableDendrite = enableDendrite,
                    enableHexagon = enableHexagon,
                    enableStar = enableStar,
                    enableCluster = enableCluster,
                    enableDiamond = enableDiamond,
                    enableStar12 = enableStar12,
                    enableCross = enableCross,
                    enableDust = enableDust
                )
                snowView?.updateSettings(currentSettings)

                if (tiltEnabled && !wasTiltEnabled) {
                    registerSensor()
                } else if (!tiltEnabled && wasTiltEnabled) {
                    unregisterSensor()
                }
            }
            else -> {
                if (!isRunning) {
                    startForegroundServiceWithNotification()
                    showSnowOverlay()
                    if (currentSettings.sensorTiltEnabled) {
                        registerSensor()
                    }
                    isRunning = true
                }
            }
        }
        return START_STICKY
    }

    private fun setPaused(paused: Boolean) {
        isPaused = paused
        snowView?.setPaused(paused)
        snowView?.visibility = if (paused) View.GONE else View.VISIBLE
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .notify(NOTIFICATION_ID, buildNotification())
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
                "Snow Effect Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the snow effect running over your screen and status bar"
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
            .setContentTitle("Snow Screen")
            .setContentText(if (isPaused) "Snow paused" else "Snow effect active")
            .setSmallIcon(R.drawable.ic_stat_snow)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, if (isPaused) "Resume" else "Pause", toggleIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun showSnowOverlay() {
        if (snowView != null) return

        snowView = SnowView(this, currentSettings)

        try {
            windowManager?.addView(snowView, overlayParams())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun overlayParams(): WindowManager.LayoutParams {
        val layoutParamFlags = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED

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
            snowView = null
        }
    }
}
