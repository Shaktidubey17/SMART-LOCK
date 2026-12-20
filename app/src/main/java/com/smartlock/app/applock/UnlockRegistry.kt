package com.smartlock.app.applock

import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks which protected apps the user has unlocked in the current session.
 *
 * An app stays unlocked only while it remains in the foreground. As soon as the user leaves it
 * (switches to another app or the home screen), its unlock is forgotten and the gate will show
 * again the next time it is opened. Nothing is persisted, so a restart of SMART LOCK re-locks all apps.
 */
object UnlockRegistry {

    private val unlocked: MutableSet<String> = ConcurrentHashMap.newKeySet()

    fun unlock(packageName: String) {
        unlocked.add(packageName)
    }

    fun isUnlocked(packageName: String): Boolean = unlocked.contains(packageName)

    /** Called by the monitor when [packageName] is no longer in the foreground. */
    fun onLeft(packageName: String) {
        unlocked.remove(packageName)
    }

    fun clear() {
        unlocked.clear()
    }
}
