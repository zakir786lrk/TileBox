package com.zakir786lrk.tilebox.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import com.zakir786lrk.tilebox.MainActivity
import com.zakir786lrk.tilebox.R
import com.zakir786lrk.tilebox.data.CaffeinePresetEntry
import com.zakir786lrk.tilebox.data.PreferencesManager
import com.zakir786lrk.tilebox.utils.CaffeineController
import com.zakir786lrk.tilebox.utils.Constants

/**
 * Foreground service keeping the screen awake for a configured duration or indefinitely.
 * Adapted from OpenAppsLabs/Coffee (GPLv3) and extended for TileBox's multi-toggle Caffeine tile.
 */
class CaffeineService : Service() {

    private lateinit var prefsManager: PreferencesManager
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private val notificationManager by lazy {
        getSystemService(NOTIFICATION_SERVICE) as NotificationManager
    }

    private var activeDurationMinutes: Int = CaffeinePresetEntry.OFF_DURATION
    private var endTimeElapsedMs: Long = 0L

    private val timerRunnable = object : Runnable {
        override fun run() {
            if (activeDurationMinutes == CaffeinePresetEntry.INFINITE_DURATION) {
                return
            }

            val remainingMs = endTimeElapsedMs - SystemClock.elapsedRealtime()
            if (remainingMs <= 0L) {
                stopCaffeine()
                return
            }

            val formatted = CaffeineController.formatRemainingTime(remainingMs)
            notificationManager.notify(
                Constants.CAFFEINE_NOTIFICATION_ID,
                buildNotification(
                    contentText = getString(R.string.caffeine_notification_time_remaining, formatted),
                    includeExtendAction = true
                )
            )
            handler.postDelayed(this, 1000L)
        }
    }

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF &&
                prefsManager.isCaffeineStopOnScreenOffEnabled()
            ) {
                stopCaffeine()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        prefsManager = PreferencesManager.getInstance(applicationContext)
        createNotificationChannel()

        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenStateReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(screenStateReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            Constants.ACTION_CAFFEINE_STOP -> stopCaffeine()
            Constants.ACTION_CAFFEINE_EXTEND -> handleExtend()
            else -> {
                val requestedDuration = intent?.getIntExtra(
                    Constants.EXTRA_CAFFEINE_DURATION_MINUTES,
                    CaffeinePresetEntry.OFF_DURATION
                ) ?: CaffeinePresetEntry.OFF_DURATION

                if (requestedDuration == CaffeinePresetEntry.OFF_DURATION) {
                    val savedState = prefsManager.getCaffeineRuntimeStateBlocking()
                    if (savedState.isActive && savedState.durationMinutes != CaffeinePresetEntry.OFF_DURATION) {
                        startCaffeine(savedState.durationMinutes)
                    } else {
                        stopCaffeine()
                    }
                } else {
                    startCaffeine(requestedDuration)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startCaffeine(durationMinutes: Int) {
        activeDurationMinutes = durationMinutes
        handler.removeCallbacks(timerRunnable)

        val isInfinite = durationMinutes == CaffeinePresetEntry.INFINITE_DURATION
        endTimeElapsedMs = if (isInfinite) {
            0L
        } else {
            SystemClock.elapsedRealtime() + durationMinutes * 60_000L
        }

        prefsManager.setCaffeineRuntimeState(
            isActive = true,
            durationMinutes = durationMinutes,
            endTimeElapsedMs = endTimeElapsedMs
        )

        val initialText = if (isInfinite) {
            getString(R.string.caffeine_notification_infinite)
        } else {
            getString(
                R.string.caffeine_notification_time_remaining,
                CaffeineController.formatRemainingTime(durationMinutes * 60_000L)
            )
        }

        val notification = buildNotification(
            contentText = initialText,
            includeExtendAction = !isInfinite
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                Constants.CAFFEINE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(Constants.CAFFEINE_NOTIFICATION_ID, notification)
        }

        applyScreenRetention(isInfinite = isInfinite)
        CaffeineController.requestTileUpdate(applicationContext)

        if (!isInfinite) {
            handler.postDelayed(timerRunnable, 1000L)
        }
    }

    private fun handleExtend() {
        if (activeDurationMinutes <= 0) return

        val extendMillis = Constants.CAFFEINE_EXTEND_MINUTES * 60_000L
        val now = SystemClock.elapsedRealtime()
        endTimeElapsedMs = endTimeElapsedMs.coerceAtLeast(now) + extendMillis
        activeDurationMinutes = ((endTimeElapsedMs - now + 59_999L) / 60_000L).toInt()
            .coerceAtLeast(1)

        prefsManager.setCaffeineRuntimeState(
            isActive = true,
            durationMinutes = activeDurationMinutes,
            endTimeElapsedMs = endTimeElapsedMs
        )

        applyScreenRetention(isInfinite = false)
        handler.removeCallbacks(timerRunnable)
        handler.post(timerRunnable)
        CaffeineController.requestTileUpdate(applicationContext)
    }

    private fun applyScreenRetention(isInfinite: Boolean) {
        val useAlternateMode = prefsManager.isCaffeineUseAlternateModeEnabled()
        if (useAlternateMode && Settings.System.canWrite(applicationContext)) {
            if (prefsManager.getCaffeineSavedOriginalTimeout() == null) {
                val originalTimeout = runCatching {
                    Settings.System.getInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT)
                }.getOrNull()
                if (originalTimeout != null) {
                    prefsManager.setCaffeineSavedOriginalTimeout(originalTimeout)
                }
            }

            if (prefsManager.getCaffeineSavedOriginalTimeout() != null) {
                val updated = runCatching {
                    Settings.System.putInt(
                        contentResolver,
                        Settings.System.SCREEN_OFF_TIMEOUT,
                        Int.MAX_VALUE
                    )
                }.getOrDefault(false)
                if (updated) {
                    releaseWakeLock()
                    return
                } else {
                    prefsManager.setCaffeineSavedOriginalTimeout(null)
                }
            }
        } else {
            CaffeineController.restoreSavedScreenTimeoutIfNeeded(applicationContext, prefsManager)
        }

        acquireScreenWakeLock(isInfinite)
    }

    @Suppress("DEPRECATION")
    private fun acquireScreenWakeLock(isInfinite: Boolean) {
        releaseWakeLock()
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        val newLock = powerManager.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "TileBox::CaffeineWakeLock"
        ).apply {
            setReferenceCounted(false)
        }
        wakeLock = newLock

        try {
            if (isInfinite) {
                newLock.acquire()
            } else {
                val remaining = (endTimeElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                newLock.acquire(remaining + 2000L)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to acquire Caffeine wake lock", e)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock ->
            runCatching {
                if (lock.isHeld) {
                    lock.release()
                }
            }
        }
        wakeLock = null
    }

    private fun stopCaffeine() {
        handler.removeCallbacksAndMessages(null)
        releaseWakeLock()
        CaffeineController.restoreSavedScreenTimeoutIfNeeded(applicationContext, prefsManager)
        prefsManager.setCaffeineRuntimeState(
            isActive = false,
            durationMinutes = CaffeinePresetEntry.OFF_DURATION,
            endTimeElapsedMs = 0L
        )
        CaffeineController.requestTileUpdate(applicationContext)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(
        contentText: String,
        includeExtendAction: Boolean
    ): Notification {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val openAppIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(Intent.EXTRA_COMPONENT_NAME, CaffeineTileService::class.java.name)
            },
            flags
        )

        val stopIntent = PendingIntent.getService(
            this,
            REQ_STOP,
            Intent(this, CaffeineService::class.java).apply {
                action = Constants.ACTION_CAFFEINE_STOP
            },
            flags
        )

        val builder = NotificationCompat.Builder(this, Constants.CAFFEINE_CHANNEL_ID)
            .setContentTitle(getString(R.string.caffeine_notification_title))
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_caffeine_on)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, getString(R.string.caffeine_action_stop), stopIntent)

        if (includeExtendAction) {
            val extendIntent = PendingIntent.getService(
                this,
                REQ_EXTEND,
                Intent(this, CaffeineService::class.java).apply {
                    action = Constants.ACTION_CAFFEINE_EXTEND
                },
                flags
            )
            builder.addAction(0, getString(R.string.caffeine_action_extend), extendIntent)
        }

        return builder.build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            Constants.CAFFEINE_CHANNEL_ID,
            getString(R.string.caffeine_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.caffeine_channel_description)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        isRunning = false
        handler.removeCallbacksAndMessages(null)
        releaseWakeLock()
        CaffeineController.restoreSavedScreenTimeoutIfNeeded(applicationContext, prefsManager)
        prefsManager.setCaffeineRuntimeState(
            isActive = false,
            durationMinutes = CaffeinePresetEntry.OFF_DURATION,
            endTimeElapsedMs = 0L
        )
        CaffeineController.requestTileUpdate(applicationContext)
        runCatching { unregisterReceiver(screenStateReceiver) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "CaffeineService"
        private const val REQ_OPEN_APP = 100
        private const val REQ_STOP = 101
        private const val REQ_EXTEND = 102

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}
