package com.smartlock.app.applock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.smartlock.app.MainActivity
import com.smartlock.app.R
import com.smartlock.app.SmartLockApp
import com.smartlock.app.permissions.PermissionChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Foreground service that watches which app is in front and shows [LockGateActivity] over apps
 * the user chose to protect.
 *
 * Transparency rules implemented here:
 * - It runs only after the user presses "Start protection" in App Lock.
 * - A persistent notification states that protection is active and can be stopped from it.
 * - It stops itself, and reports so, when Usage Access is revoked.
 * - It never gates the SMART LOCK app itself, the system UI, the phone/dialer, or emergency apps.
 *
 * Limitation: on some Android versions and manufacturer builds, starting an activity from the
 * background can be restricted. In that case the gate may appear with a short delay or not at all;
 * the status shown in the App Lock screen reflects the service state, not a guaranteed block.
 */
class AppLockService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var loopJob: Job? = null
    private var lastForeground: String? = null
    private var protectedPackages: Set<String> = emptySet()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        createChannel()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(getString(R.string.applock_service_running)),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )

        if (!PermissionChecker.hasUsageAccess(this)) {
            _status.value = Status.NO_USAGE_ACCESS
            stopSelf()
            return START_NOT_STICKY
        }

        if (loopJob == null) {
            _status.value = Status.RUNNING
            loopJob = scope.launch { monitorLoop() }
        }
        return START_STICKY
    }

    private suspend fun monitorLoop() {
        val container = (applicationContext as SmartLockApp).container
        var tick = 0
        // Cancellation (from onDestroy) ends this loop through the suspending delay() call.
        while (true) {
            if (!PermissionChecker.hasUsageAccess(this)) {
                _status.value = Status.NO_USAGE_ACCESS
                stopSelf()
                return
            }
            if (tick % REFRESH_EVERY_TICKS == 0) {
                protectedPackages = container.appLocks.enabledPackages() - EXCLUDED_PACKAGES - packageName
            }
            tick++

            val foreground = UsageMonitor.foregroundPackage(this)
            if (foreground != null && foreground != lastForeground) {
                lastForeground?.let { previous ->
                    if (previous != packageName) UnlockRegistry.onLeft(previous)
                }
                lastForeground = foreground
                if (foreground in protectedPackages && !UnlockRegistry.isUnlocked(foreground)) {
                    LockGateActivity.launch(this, foreground)
                }
            }
            delay(TICK_MS)
        }
    }

    override fun onDestroy() {
        loopJob?.cancel()
        loopJob = null
        lastForeground = null
        _status.value = Status.STOPPED
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.applock_title),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AppLockService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(openApp)
            .addAction(0, getString(R.string.applock_stop), stopIntent)
            .build()
    }

    enum class Status { STOPPED, RUNNING, NO_USAGE_ACCESS }

    companion object {
        private const val CHANNEL_ID = "applock_status"
        private const val NOTIFICATION_ID = 4101
        private const val TICK_MS = 750L
        private const val REFRESH_EVERY_TICKS = 8
        const val ACTION_STOP = "com.smartlock.app.applock.STOP"

        /** Packages that are never gated, so emergency, telephony and system UI keep working. */
        private val EXCLUDED_PACKAGES = setOf(
            "com.android.systemui",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.emergency",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.samsung.android.dialer"
        )

        private val _status = MutableStateFlow(Status.STOPPED)
        val status: StateFlow<Status> = _status

        fun start(context: Context) {
            val intent = Intent(context, AppLockService::class.java)
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, AppLockService::class.java).setAction(ACTION_STOP))
        }
    }
}
