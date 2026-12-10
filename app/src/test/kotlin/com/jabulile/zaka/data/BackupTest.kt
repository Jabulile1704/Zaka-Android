package com.jabulile.zaka.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackupTest {
    private lateinit var database: ZakaDatabase
    private lateinit var preferences: ZakaPreferences
    private lateinit var backups: BackupRepository

    private val sample = BackupSnapshot(
        expenses = listOf(
            // Newest first, the order the database hands them back in.
            ExpenseEntity(id = 9, amount = 6_500.0, categoryRaw = "rent", dateEpochMillis = 1_764_100_000_000, note = ""),
            ExpenseEntity(id = 7, amount = 129.99, categoryRaw = "groceries", dateEpochMillis = 1_764_000_000_000, note = "Milk, \"bread\" & eggs\nweekly"),
        ),
        cards = listOf(
            LoyaltyCardEntity(id = 3, name = "Clicks", number = "6009876543210", symbologyRaw = "ean13", tintHex = "1E5AA8", addedAtEpochMillis = 1_763_000_000_000),
        ),
        budgets = listOf(BudgetEntity(category = "groceries", amount = 2_500.5)),
        monthlyIncome = 18_250.75,
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ZakaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferences = ZakaPreferences(context)
        backups = BackupRepository(database, preferences)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `a backup reads back exactly as it was written`() {
        val text = ZakaBackup.encode(sample, exportedAtEpochMillis = 1L)

        assertEquals(sample, ZakaBackup.decode(text))
    }

    @Test
    fun `restoring replaces what is on the phone, it does not add to it`() = runTest {
        database.expenses().insert(ExpenseEntity(amount = 1.0, categoryRaw = "other", dateEpochMillis = 0, note = "old"))
        database.budgets().put(BudgetEntity("gym", 300.0))
        preferences.monthlyIncome = 1.0

        backups.restore(sample)
        // The same backup twice must not double anything.
        backups.restore(sample)

        assertEquals(sample, backups.snapshot())
    }

    @Test
    fun `a backup taken here restores onto an empty phone`() = runTest {
        backups.restore(sample)
        val text = ZakaBackup.encode(backups.snapshot(), exportedAtEpochMillis = 1L)

        database.clearAllTables()
        preferences.monthlyIncome = 0.0
        backups.restore(ZakaBackup.decode(text))

        assertEquals(sample, backups.snapshot())
    }

    @Test
    fun `a file that is not a Zaka backup is refused`() {
        listOf("", "hello", "{}", "[]", """{"app":"other","format":1}""").forEach { text ->
            assertThrows(text, BackupFormatException::class.java) { ZakaBackup.decode(text) }
        }
    }

    @Test
    fun `a backup from a newer Zaka is refused rather than half read`() {
        val newer = ZakaBackup.encode(sample, 1L).replace("\"format\": 1", "\"format\": 99")

        val error = assertThrows(BackupFormatException::class.java) { ZakaBackup.decode(newer) }
        assertTrue(error.message!!.contains("newer"))
    }

    @Test
    fun `a damaged row refuses the whole file`() {
        val broken = ZakaBackup.encode(sample, 1L).replace("129.99", "-5")

        assertThrows(BackupFormatException::class.java) { ZakaBackup.decode(broken) }
    }

    @Test
    fun `a restore that fails part way leaves everything as it was`() = runTest {
        backups.restore(sample)
        // Two expenses with the same id: the second insert fails inside the
        // transaction, after the tables were already cleared.
        val clash = sample.copy(expenses = sample.expenses + sample.expenses.first())

        runCatching { backups.restore(clash) }

        assertEquals(sample.expenses, backups.snapshot().expenses)
        assertEquals(sample.cards, backups.snapshot().cards)
    }

    @Test
    fun `a hand edited or broken card tint is cleaned rather than kept`() {
        val text = ZakaBackup.encode(sample, 1L)
        val hashed = text.replace("\"1E5AA8\"", "\"#1e5aa8\"")
        assertEquals("1E5AA8", ZakaBackup.decode(hashed).cards.single().tintHex)
        val broken = text.replace("\"1E5AA8\"", "\"not a colour\"")
        assertEquals(com.jabulile.zaka.core.CardTint.palette[0], ZakaBackup.decode(broken).cards.single().tintHex)
    }

    @Test
    fun `values the app could never hold refuse the whole file`() {
        val text = ZakaBackup.encode(sample, 1L)
        listOf(
            text.replace("129.99", "1e300"),
            text.replace("129.99", "100000000"),
            text.replace("1764000000000", "-5"),
            text.replace("1764000000000", "253402300799000"),
            text.replace("\"Clicks\"", "\"   \""),
            text.replace("\"6009876543210\"", "\"\""),
        ).forEach { assertThrows(BackupFormatException::class.java) { ZakaBackup.decode(it) } }
    }

    @Test
    fun `an absurd income is dropped rather than shown`() {
        val text = ZakaBackup.encode(sample, 1L).replace("18250.75", "1e308")
        assertEquals(0.0, ZakaBackup.decode(text).monthlyIncome, 0.0)
    }

    @Test
    fun `a once-off budget survives a backup, and old backups read as every month`() {
        val withOnceOff = sample.copy(budgets = sample.budgets + BudgetEntity("dates", 900.0, "2026-12"))
        assertEquals(withOnceOff.budgets, ZakaBackup.decode(ZakaBackup.encode(withOnceOff, 1L)).budgets)

        val old = ZakaBackup.encode(sample, 1L).replace(Regex(",\\s*\"month\": \"\""), "")
        assertTrue(!old.contains("\"month\""))
        assertEquals("", ZakaBackup.decode(old).budgets.single().month)

        val bad = ZakaBackup.encode(withOnceOff, 1L).replace("2026-12", "2026-13")
        assertThrows(BackupFormatException::class.java) { ZakaBackup.decode(bad) }
    }
}
