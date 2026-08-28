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
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Verifies B3: if the second leg of a transfer fails to write, neither leg persists. */
@RunWith(RobolectricTestRunner::class)
class TransferAtomicityTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `failure on the second leg leaves neither leg persisted`() = runTest {
        val fromAccount = testAccount(name = "Banco")
        db.accountDao().insert(fromAccount)

        val groupId = UUID.randomUUID().toString()
        val validLeg = testTransaction(
            accountId = fromAccount.id,
            type = "TRANSFER",
            signedAmountMinor = -10_000,
            transferGroupId = groupId,
        )
        // References an account that does not exist: the foreign key on account_id
        // rejects this leg, and Room's @Transaction wrapper must roll the first leg back too.
        val brokenLeg = testTransaction(
            accountId = "does-not-exist",
            type = "TRANSFER",
            signedAmountMinor = 10_000,
            transferGroupId = groupId,
        )

        assertFailsWith<Throwable> {
            db.transactionDao().insertTransferPair(validLeg, brokenLeg)
        }

        assertEquals(0, db.transactionDao().countAll())
    }
}
