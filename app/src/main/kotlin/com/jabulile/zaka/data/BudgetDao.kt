package com.jabulile.zaka.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets")
    fun observeAll(): Flow<List<BudgetEntity>>

    /** Sets or changes one. Upsert, because the category is the key. */
    @Upsert
    suspend fun put(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE category = :category")
    suspend fun remove(category: String)

    @Query("SELECT * FROM budgets")
    suspend fun all(): List<BudgetEntity>

    @Insert
    suspend fun insertAll(budgets: List<BudgetEntity>)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}
