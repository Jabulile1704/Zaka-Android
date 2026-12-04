package com.jabulile.zaka.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Reads return `Flow`, writes suspend.
 *
 * SwiftData re-ran a `@Query` view whenever the store changed; a Room `Flow`
 * is the same idea with the wiring visible. Every ordering is `date DESC, id
 * DESC` so two expenses logged in the same millisecond still come back in a
 * stable order — without the tiebreak the list can reshuffle on recomposition.
 */
@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query(
        """
        SELECT * FROM expenses
        WHERE date >= :from AND date < :until
        ORDER BY date DESC, id DESC
        """,
    )
    fun observeBetween(from: Long, until: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE date >= :from AND date < :until")
    fun observeTotalBetween(from: Long, until: Long): Flow<Double>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun find(id: Long): ExpenseEntity?

    @Insert
    suspend fun insert(expense: ExpenseEntity): Long

    /** Returns the number of rows changed, which is 0 if it has gone. */
    @Update
    suspend fun update(expense: ExpenseEntity): Int

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM expenses ORDER BY date DESC, id DESC")
    suspend fun all(): List<ExpenseEntity>

    @Insert
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}
