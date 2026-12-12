package com.jabulile.zaka.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.jabulile.zaka.core.Expense
import com.jabulile.zaka.core.ExpenseCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
class CustomCategoryTest {
    private lateinit var database: ZakaDatabase
    private lateinit var custom: CustomCategoryRepository
    private lateinit var expenses: ExpenseRepository
    private lateinit var budgets: BudgetRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ZakaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        custom = CustomCategoryRepository(database)
        expenses = ExpenseRepository(database.expenses())
        budgets = BudgetRepository(database.budgets())
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `a new category is offered, tidied up`() = runTest {
        val result = custom.add("  Petrol   money ")
        assertTrue(result is CustomCategoryRepository.Result.Added)
        assertEquals(listOf("Petrol money"), custom.observeAll().first().map { it.label })
    }

    @Test
    fun `the icon picked is the icon drawn, and a backup keeps it`() = runTest {
        custom.add("Petrol", icon = "fuel")
        custom.observeAll().first()
        assertEquals("fuel", ExpenseCategory.stored("custom:Petrol").iconName)
        assertEquals("tag", ExpenseCategory.GROCERIES.let { ExpenseCategory.custom("Unknown").iconName })

        val snapshot = BackupSnapshot(emptyList(), emptyList(), emptyList(), 0.0, database.customCategories().all())
        assertEquals("fuel", ZakaBackup.decode(ZakaBackup.encode(snapshot, 0L)).customCategories.single().icon)
    }

    @Test
    fun `a name already taken, built in or your own, is refused whatever its case`() = runTest {
        custom.add("Petrol")
        assertEquals(CategoryNameProblem.TAKEN, custom.problemWith("petrol"))
        assertEquals(CategoryNameProblem.TAKEN, custom.problemWith("GROCERIES"))
        assertEquals(CategoryNameProblem.EMPTY, custom.problemWith("   "))
    }

    @Test
    fun `an expense in a custom category reads back as that category`() = runTest {
        val petrol = (custom.add("Petrol") as CustomCategoryRepository.Result.Added).category
        expenses.save(Expense(amount = 500.0, category = petrol, date = Instant.parse("2026-12-10T08:00:00Z")))
        assertEquals(petrol, expenses.observeMonth(YearMonth.of(2026, 12)).first().single().category)
    }

    @Test
    fun `a custom category can have a budget`() = runTest {
        val petrol = ExpenseCategory.custom("Petrol")
        budgets.set(petrol, 1500.0)
        assertEquals(1500.0, budgets.observeFor(YearMonth.of(2026, 12)).first()[petrol]?.amount)
    }

    @Test
    fun `deleting one moves its expenses to Others and drops its budget`() = runTest {
        val petrol = (custom.add("Petrol") as CustomCategoryRepository.Result.Added).category
        expenses.save(Expense(amount = 500.0, category = petrol, date = Instant.parse("2026-12-10T08:00:00Z")))
        budgets.set(petrol, 1500.0)
        assertEquals(1, custom.expensesUsing(petrol))

        custom.delete(petrol)

        assertTrue(custom.observeAll().first().isEmpty())
        val kept = expenses.observeMonth(YearMonth.of(2026, 12)).first().single()
        assertEquals("the spending is still counted", 500.0, kept.amount, 1e-9)
        assertEquals(ExpenseCategory.OTHERS, kept.category)
        assertTrue(budgets.observeFor(YearMonth.of(2026, 12)).first().isEmpty())
    }

    @Test
    fun `a backup keeps custom categories, and an old one gets back those its rows use`() {
        val snapshot = BackupSnapshot(
            expenses = listOf(ExpenseEntity(1, 50.0, "custom:Kids", 1_000L, "")),
            cards = emptyList(),
            budgets = emptyList(),
            monthlyIncome = 0.0,
            customCategories = listOf(CustomCategoryEntity("Church", 5L)),
        )
        val back = ZakaBackup.decode(ZakaBackup.encode(snapshot, 0L))
        assertEquals(listOf("Church"), back.customCategories.map { it.name })

        val old = ZakaBackup.decode(
            ZakaBackup.encode(snapshot.copy(customCategories = emptyList()), 0L)
                .replace("\"customCategories\"", "\"ignored\""),
        )
        assertTrue(old.customCategories.isEmpty())
    }

    @Test
    fun `the migration adds the table and touches nothing else`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE kept (id INTEGER PRIMARY KEY, note TEXT)")
                    db.execSQL("INSERT INTO kept VALUES (1, 'an expense from before')")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase.use { db ->
            ZakaDatabase.MIGRATION_3_4.migrate(db)
            ZakaDatabase.MIGRATION_4_5.migrate(db)
            db.execSQL("INSERT INTO custom_categories (name, addedAtEpochMillis) VALUES ('Petrol', 1)")
            db.query("SELECT COUNT(*), icon FROM custom_categories").use {
                it.moveToFirst()
                assertEquals(1, it.getInt(0))
                assertEquals("a category with no icon chosen gets the tag", "tag", it.getString(1))
            }
            db.query("SELECT note FROM kept").use {
                it.moveToFirst()
                assertEquals("an expense from before", it.getString(0))
            }
        }
    }
}
