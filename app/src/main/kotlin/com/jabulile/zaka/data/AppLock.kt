package com.jabulile.zaka.data

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * When Zaka should be locked.
 *
 * Locked at a cold start, and again after it has been out of sight for
 * [timeoutMillis]. Not the moment it leaves the screen: picking a backup file,
 * scanning a card or sharing an export all leave the app briefly, and asking
 * for a fingerprint after each of those would be a lock people turn off.
 *
 * The clock is the time since boot, not the wall clock, so changing the
 * phone's time cannot stretch the grace period.
 */
class AppLock(
    private val enabled: () -> Boolean,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
) {
    private val lockedState = MutableStateFlow(enabled())
    private var leftAt: Long? = null

    val locked: StateFlow<Boolean> = lockedState.asStateFlow()

    /** The app went out of sight. */
    fun onBackground() {
        leftAt = clock()
    }

    /** The app came back. Locks if it has been away long enough. */
    fun onForeground() {
        val left = leftAt ?: return
        leftAt = null
        if (enabled() && clock() - left >= timeoutMillis) lockedState.value = true
    }

    fun unlock() {
        lockedState.value = false
    }

    /** Turning the lock off also lets anyone already at the lock screen in. */
    fun settingChanged() {
        if (!enabled()) lockedState.value = false
    }

    companion object {
        const val DEFAULT_TIMEOUT_MILLIS = 30_000L
    }
}
