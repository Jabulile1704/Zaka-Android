package com.jabulile.zaka.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTest {
    private var now = 0L
    private var enabled = true
    private fun lock() = AppLock(enabled = { enabled }, timeoutMillis = 30_000, clock = { now })

    @Test
    fun `a cold start is locked when the lock is on`() {
        assertTrue(lock().locked.value)
    }

    @Test
    fun `a cold start is open when the lock is off`() {
        enabled = false
        assertFalse(lock().locked.value)
    }

    @Test
    fun `a short trip away, to a file picker or the camera, does not lock`() {
        val lock = lock().apply { unlock() }
        lock.onBackground()
        now += 29_999
        lock.onForeground()

        assertFalse(lock.locked.value)
    }

    @Test
    fun `being away for the timeout locks`() {
        val lock = lock().apply { unlock() }
        lock.onBackground()
        now += 30_000
        lock.onForeground()

        assertTrue(lock.locked.value)
    }

    @Test
    fun `coming back without having left does not lock`() {
        val lock = lock().apply { unlock() }
        now += 60_000
        lock.onForeground()

        assertFalse(lock.locked.value)
    }

    @Test
    fun `turning the lock off opens the lock screen`() {
        val lock = lock()
        enabled = false
        lock.settingChanged()

        assertFalse(lock.locked.value)
    }

    @Test
    fun `with the lock off, being away never locks`() {
        enabled = false
        val lock = lock()
        lock.onBackground()
        now += 600_000
        lock.onForeground()

        assertFalse(lock.locked.value)
    }
}
