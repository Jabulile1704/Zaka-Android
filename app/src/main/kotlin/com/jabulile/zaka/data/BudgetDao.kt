package com.jabulile.zaka.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    /** The every-month budgets, and the once-offs for [month] only. */
    @Query("SELECT * FROM budgets WHERE month = '' OR month = :month")
    fun observeFor(month: String): Flow<List<BudgetEntity>>

    /** Sets or changes one. Upsert, because category and month are the key. */
    @Upsert
    suspend fun put(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE category = :category AND month = :month")
    suspend fun remove(category: String, month: String)

    /** Once-offs for months already over: they will never apply again. */
    @Query("DELETE FROM budgets WHERE month != '' AND month < :month")
    suspend fun removeOnceOffsBefore(month: String)

    @Query("SELECT * FROM budgets")
    suspend fun all(): List<BudgetEntity>

    @Insert
    suspend fun insertAll(budgets: List<BudgetEntity>)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}
