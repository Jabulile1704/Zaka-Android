package com.jabulile.zaka.ui

import android.content.Context
import android.content.Intent
import com.jabulile.zaka.MainActivity

/**
 * Opening the app straight onto one tab, from outside the app.
 *
 * The thing people actually want is a loyalty card on screen before the
 * cashier has finished scanning. Android will not let an app claim the power
 * button — a double press is a system gesture wired to the camera, and
 * `KEYCODE_POWER` is never delivered to applications at all — so the way in
 * is from the places the system *does* hand out: a Quick Settings tile and a
 * long press on the launcher icon. Both arrive here.
 */
object ZakaDestination {
    private const val EXTRA_TAB = "com.jabulile.zaka.extra.TAB"

    /** An intent that opens the app on [tab], reusing the task if it is running. */
    fun intent(context: Context, tab: ZakaTab): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_TAB, tab.name)
            // SINGLE_TOP so a second tap does not stack another copy of the
            // app; the running one is handed the new intent instead.
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

    /** The tab an intent asks for, or null when it names none. */
    fun tabOf(intent: Intent?): ZakaTab? =
        intent?.getStringExtra(EXTRA_TAB)?.let { name ->
            ZakaTab.entries.firstOrNull { it.name == name }
        }
}
