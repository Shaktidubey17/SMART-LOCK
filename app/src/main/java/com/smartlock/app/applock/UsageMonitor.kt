package com.smartlock.app.applock

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build

/**
 * Finds the package that most recently came to the foreground, using Usage Access data.
 * Only the package name is read; no app content, notifications or input are observed.
 */
object UsageMonitor {

    private const val LOOKBACK_MS = 5_000L

    fun foregroundPackage(context: Context): String? {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val now = System.currentTimeMillis()
        val events = runCatching { usm.queryEvents(now - LOOKBACK_MS, now) }.getOrNull() ?: return null

        // ACTIVITY_RESUMED is API 29+. On API 26-28 the same signal is MOVE_TO_FOREGROUND (value 1).
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            UsageEvents.Event.MOVE_TO_FOREGROUND
        }

        var last: String? = null
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == foregroundType) {
                last = event.packageName
            }
        }
        return last
    }
}
