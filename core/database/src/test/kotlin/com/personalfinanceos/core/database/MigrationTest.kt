package com.personalfinanceos.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Schema v1 is inaugural — there is no migration to run yet. This mounts the
 * [MigrationTestHelper] harness against the exported v1 schema JSON so that when v2 exists,
 * its migration is never the first one this project ever tests.
 */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun `schema v1 creates cleanly from the exported schema`() {
        helper.createDatabase(TEST_DB_NAME, 1).close()
    }

    companion object {
        private const val TEST_DB_NAME = "migration-test"
    }
}
