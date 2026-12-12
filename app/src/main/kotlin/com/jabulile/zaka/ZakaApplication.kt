package com.jabulile.zaka

import android.app.Application
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.jabulile.zaka.data.AppLock
import com.jabulile.zaka.data.BackupRepository
import com.jabulile.zaka.data.BudgetRepository
import com.jabulile.zaka.data.CustomCategoryRepository
import com.jabulile.zaka.data.ExpenseRepository
import com.jabulile.zaka.data.LoyaltyCardRepository
import com.jabulile.zaka.data.ZakaDatabase
import com.jabulile.zaka.data.ZakaPreferences
import com.jabulile.zaka.ui.ZakaDestination
import com.jabulile.zaka.ui.ZakaTab

/**
 * Where the one database and the two repositories live.
 *
 * This is the whole of Zaka's dependency injection. Three repositories over one
 * database, constructed once and handed down the composable tree, is cheaper
 * to read than a graph — see [docs/ARCHITECTURE.md].
 */
class ZakaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        registerCardsShortcut()
    }

    /**
     * Long press the launcher icon and the cards are one tap away.
     *
     * Declared here rather than in `res/xml/shortcuts.xml` because a static
     * shortcut has to name its target package as a literal, and this app
     * installs as `.debug` alongside the real one. A shortcut that silently
     * pointed at the wrong package would be the kind of thing nobody notices
     * until a tester reports that nothing happens.
     */
    private fun registerCardsShortcut() {
        val shortcut = ShortcutInfoCompat.Builder(this, SHORTCUT_CARDS)
            .setShortLabel(getString(R.string.shortcut_cards_short))
            .setLongLabel(getString(R.string.shortcut_cards_long))
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_shortcut_cards))
            .setIntent(ZakaDestination.intent(this, ZakaTab.CARDS))
            .build()
        runCatching { ShortcutManagerCompat.setDynamicShortcuts(this, listOf(shortcut)) }
    }

    private val database: ZakaDatabase by lazy { ZakaDatabase.get(this) }

    val expenses: ExpenseRepository by lazy { ExpenseRepository(database.expenses()) }

    val cards: LoyaltyCardRepository by lazy { LoyaltyCardRepository(database.cards()) }

    val budgets: BudgetRepository by lazy { BudgetRepository(database.budgets()) }

    val customCategories: CustomCategoryRepository by lazy { CustomCategoryRepository(database) }

    val preferences: ZakaPreferences by lazy { ZakaPreferences(this) }

    val backups: BackupRepository by lazy { BackupRepository(database, preferences) }

    /**
     * Held by the process rather than the activity, so turning the phone
     * sideways does not lock the app, and a process the system killed in the
     * background starts locked again.
     */
    val appLock: AppLock by lazy { AppLock(enabled = { preferences.appLockEnabled }) }

    private companion object {
        const val SHORTCUT_CARDS = "cards"
    }
}
