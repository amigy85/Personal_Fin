package com.personalfinanceos.app.testing

import android.os.Looper
import androidx.compose.ui.test.junit4.ComposeTestRule
import org.robolectric.Shadows.shadowOf

/**
 * `ComposeTestRule.waitForIdle()` drains pending recomposition and frame work, but under
 * Robolectric it does not pump the main [Looper]'s message queue — which is where a
 * coroutine resumed via `withContext(Dispatchers.Main)` (the pattern every screen in this
 * app uses after an async use-case call) actually runs. A single idle pass is still not
 * enough on its own: Room's query/transaction executors are real background threads, so the
 * DB work can still be in flight — genuinely running on another OS thread — at the moment
 * that single pass executes, with nothing yet posted back to main for it to drain. This
 * polls with a real (small) sleep between passes so the background work gets actual
 * wall-clock time to finish and post its result back, rather than racing it once.
 */
fun ComposeTestRule.waitForAsyncWork(timeoutMillis: Long = 800, stepMillis: Long = 20) {
    val deadline = System.currentTimeMillis() + timeoutMillis
    do {
        shadowOf(Looper.getMainLooper()).idle()
        waitForIdle()
        Thread.sleep(stepMillis)
    } while (System.currentTimeMillis() < deadline)
    shadowOf(Looper.getMainLooper()).idle()
    waitForIdle()
}
