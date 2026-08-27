package com.personalfinanceos.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

/** Verifies B2: a duplicate active-account name is rejected by the database itself, not
 *  only by UI validation. */
@RunWith(RobolectricTestRunner::class)
class AccountDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: AccountDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        dao = db.accountDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `duplicate active name fails at the database level`() = runTest {
        dao.insert(testAccount(name = "M-Pesa"))

        assertFailsWith<android.database.sqlite.SQLiteConstraintException> {
            dao.insert(testAccount(name = "m-pesa "))
        }
    }

    @Test
    fun `archiving an account frees its name for reuse`() = runTest {
        val first = testAccount(name = "M-Pesa")
        dao.insert(first)
        dao.archive(first.id, archivedAt = 1L, updatedAt = 1L)

        // Should not throw: the archived row's name_normalized is NULL, so the unique
        // index no longer sees a conflict.
        dao.insert(testAccount(name = "M-Pesa"))

        assertNotNull(dao.findById(first.id))
    }

    @Test
    fun `unarchiving re-validates the name against active accounts`() = runTest {
        val first = testAccount(name = "M-Pesa")
        dao.insert(first)
        dao.archive(first.id, archivedAt = 1L, updatedAt = 1L)
        dao.insert(testAccount(name = "M-Pesa"))

        assertFailsWith<android.database.sqlite.SQLiteConstraintException> {
            dao.unarchive(first.id, nameNormalized = AccountEntity.normalize("M-Pesa"), updatedAt = 2L)
        }
    }
}
