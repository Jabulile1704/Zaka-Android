package com.jabulile.zaka.data

import androidx.room.withTransaction
import com.jabulile.zaka.core.ExpenseCategory

/**
 * Takes a snapshot of everything, and puts one back.
 *
 * Restoring **replaces** what is on the phone rather than merging into it:
 * merging would double every expense the moment someone restored the same
 * backup twice, and there is no field that says two rows are the same
 * purchase. The screen asks before calling [restore].
 */
class BackupRepository(
    private val database: ZakaDatabase,
    private val preferences: ZakaPreferences,
) {
    suspend fun snapshot(): BackupSnapshot = BackupSnapshot(
        expenses = database.expenses().all(),
        cards = database.cards().all(),
        budgets = database.budgets().all(),
        customCategories = database.customCategories().all(),
        monthlyIncome = preferences.monthlyIncome,
    )

    /** One transaction: either all of it is restored or none of it is. */
    suspend fun restore(snapshot: BackupSnapshot) {
        database.withTransaction {
            database.expenses().deleteAll()
            database.cards().deleteAll()
            database.budgets().deleteAll()
            database.customCategories().deleteAll()
            database.expenses().insertAll(snapshot.expenses)
            database.cards().insertAll(snapshot.cards)
            database.budgets().insertAll(snapshot.budgets)
            // Every custom category any restored row uses is offered again,
            // even from a backup that has no list of them.
            val used = (snapshot.expenses.map { it.categoryRaw } + snapshot.budgets.map { it.category })
                .mapNotNull { ExpenseCategory.customOrNull(it)?.label }
                .map { CustomCategoryEntity(it, 0L) }
            database.customCategories().insertAll(snapshot.customCategories + used)
        }
        preferences.monthlyIncome = snapshot.monthlyIncome
    }
}
