package com.jabulile.zaka.data

import android.content.Context
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The SQL of the first migration, applied to a real SQLite database.
 *
 * This checks the statement, not a full version-1-to-2 upgrade: schema export
 * was off at version 1, so there is no committed schema to build that database
 * from, and hand-writing one from memory would test the copy rather than the
 * original. Version 2 is exported and committed, so the next migration can be
 * tested properly end to end — which is the whole reason for turning it on.
 */
@RunWith(RobolectricTestRunner::class)
class BudgetMigrationTest {
    @Test
    fun `the migration creates the budgets table and leaves everything else alone`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null) // in memory
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    // Stand in for what version 1 held.
                    db.execSQL("CREATE TABLE kept (id INTEGER PRIMARY KEY, note TEXT)")
                    db.execSQL("INSERT INTO kept VALUES (1, 'an expense from before')")
                }

                override fun onUpgrade(
                    db: androidx.sqlite.db.SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase.use { db ->
            ZakaDatabase.MIGRATION_1_2.migrate(db)

            db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='budgets'").use {
                assertTrue("the table is there", it.moveToFirst())
            }
            db.query("SELECT note FROM kept").use {
                it.moveToFirst()
                assertEquals("and nothing already stored was touched", "an expense from before", it.getString(0))
            }
            // Writable, and the category really is the key.
            db.execSQL("INSERT INTO budgets VALUES ('rent', 6500.0)")
            db.execSQL("INSERT OR REPLACE INTO budgets VALUES ('rent', 7000.0)")
            db.query("SELECT COUNT(*), amount FROM budgets").use {
                it.moveToFirst()
                assertEquals(1, it.getInt(0))
                assertEquals(7000.0, it.getDouble(1), 1e-9)
            }
        }
    }

    @Test
    fun `version 2 budgets become every-month budgets in version 3`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    // The budgets table exactly as version 2 created it.
                    ZakaDatabase.MIGRATION_1_2.migrate(db)
                    db.execSQL("INSERT INTO budgets VALUES ('rent', 6500.0)")
                    db.execSQL("INSERT INTO budgets VALUES ('groceries', 2500.5)")
                }

                override fun onUpgrade(
                    db: androidx.sqlite.db.SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase.use { db ->
            ZakaDatabase.MIGRATION_2_3.migrate(db)

            db.query("SELECT category, amount, month FROM budgets ORDER BY category").use {
                assertTrue(it.moveToFirst())
                assertEquals("groceries", it.getString(0))
                assertEquals(2500.5, it.getDouble(1), 1e-9)
                assertEquals("", it.getString(2))
                assertTrue(it.moveToNext())
                assertEquals("rent", it.getString(0))
                assertEquals("", it.getString(2))
            }
            // A category can now hold an every-month budget and a once-off.
            db.execSQL("INSERT INTO budgets VALUES ('rent', 7000.0, '2026-12')")
            db.query("SELECT COUNT(*) FROM budgets WHERE category = 'rent'").use {
                it.moveToFirst()
                assertEquals(2, it.getInt(0))
            }
        }
    }
}
