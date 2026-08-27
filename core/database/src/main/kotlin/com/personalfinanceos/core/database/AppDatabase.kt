package com.personalfinanceos.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Schema v1 — inaugural. There is no migration to write yet, only one to prepare: the test
 * harness in [MigrationTest] is set up now so v2 is never the first migration ever attempted.
 *
 * `fallbackToDestructiveMigration` is never called here, in any build variant — a failed
 * migration must fail closed, never silently drop the user's financial history.
 */
@Database(
    entities = [AccountEntity::class, TransactionEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        const val DATABASE_NAME = "personal_finance_os.db"

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DATABASE_NAME)
                .build()
    }
}
