package com.jabulile.zaka.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * The whole of Zaka's storage: one SQLite file on the device, no account and
 * no network.
 *
 * Schema export is on as of version 2, which is what the first migration was
 * always going to be the moment for: a migration is only trustworthy if there
 * is a committed schema for Room to validate it against.
 */
@Database(
    entities = [ExpenseEntity::class, LoyaltyCardEntity::class, BudgetEntity::class, CustomCategoryEntity::class],
    version = 5,
    exportSchema = true,
)
abstract class ZakaDatabase : RoomDatabase() {
    abstract fun expenses(): ExpenseDao

    abstract fun cards(): LoyaltyCardDao

    abstract fun budgets(): BudgetDao

    abstract fun customCategories(): CustomCategoryDao

    companion object {
        private const val FILE_NAME = "zaka.db"

        @Volatile
        private var instance: ZakaDatabase? = null

        fun get(context: Context): ZakaDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context).also { instance = it }
            }

        private fun build(context: Context): ZakaDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                ZakaDatabase::class.java,
                FILE_NAME,
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build()

        /**
         * Budgets arrive. Nothing already stored is touched: this adds a
         * table and reads none of the two that were here, so anybody
         * upgrading keeps every expense and every card.
         */
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(connection: SupportSQLiteDatabase) {
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS `budgets` (" +
                        "`category` TEXT NOT NULL, " +
                        "`amount` REAL NOT NULL, " +
                        "PRIMARY KEY(`category`))",
                )
            }
        }

        /**
         * Once-off budgets arrive: a month column, part of the key. SQLite
         * cannot change a primary key in place, so the table is rebuilt and
         * every budget already set is copied across as an every-month one,
         * which is exactly what it was.
         */
        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(connection: SupportSQLiteDatabase) {
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS `budgets_new` (" +
                        "`category` TEXT NOT NULL, " +
                        "`amount` REAL NOT NULL, " +
                        "`month` TEXT NOT NULL DEFAULT '', " +
                        "PRIMARY KEY(`category`, `month`))",
                )
                connection.execSQL(
                    "INSERT INTO `budgets_new` (`category`, `amount`, `month`) " +
                        "SELECT `category`, `amount`, '' FROM `budgets`",
                )
                connection.execSQL("DROP TABLE `budgets`")
                connection.execSQL("ALTER TABLE `budgets_new` RENAME TO `budgets`")
            }
        }

        /**
         * Custom categories arrive: a table of their names. Nothing stored is
         * read or changed, and a category picked for an expense lives in that
         * expense's own row, so this only adds the list to offer.
         */
        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(connection: SupportSQLiteDatabase) {
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS `custom_categories` (" +
                        "`name` TEXT NOT NULL, " +
                        "`addedAtEpochMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`name`))",
                )
            }
        }

        /** Each custom category gets the icon the person picked. */
        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(connection: SupportSQLiteDatabase) {
                connection.execSQL("ALTER TABLE `custom_categories` ADD COLUMN `icon` TEXT NOT NULL DEFAULT 'tag'")
            }
        }
    }
}
