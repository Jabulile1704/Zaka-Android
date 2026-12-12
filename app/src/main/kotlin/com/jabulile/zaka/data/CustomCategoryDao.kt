package com.jabulile.zaka.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomCategoryDao {
    @Query("SELECT * FROM custom_categories ORDER BY addedAtEpochMillis, name")
    fun observeAll(): Flow<List<CustomCategoryEntity>>

    @Query("SELECT * FROM custom_categories ORDER BY addedAtEpochMillis, name")
    suspend fun all(): List<CustomCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: CustomCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CustomCategoryEntity>)

    @Query("DELETE FROM custom_categories WHERE name = :name")
    suspend fun delete(name: String)

    @Query("DELETE FROM custom_categories")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM expenses WHERE category = :raw")
    suspend fun expensesUsing(raw: String): Int

    @Query("UPDATE expenses SET category = :to WHERE category = :from")
    suspend fun moveExpenses(from: String, to: String)

    @Query("DELETE FROM budgets WHERE category = :raw")
    suspend fun deleteBudgets(raw: String)
}
