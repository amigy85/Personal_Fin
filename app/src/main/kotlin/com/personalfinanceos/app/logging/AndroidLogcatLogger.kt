package com.personalfinanceos.app.logging

import android.util.Log
import com.personalfinanceos.app.BuildConfig
import com.personalfinanceos.core.common.LogEvent
import com.personalfinanceos.core.common.Logger

/**
 * The only place a log line is written. [LogEvent] structurally carries no amount, account
 * name, description or identifier — R1 — so there is nothing sensitive this class could
 * print even if it tried. Silent outside debug builds; diagnostic logging is off in release,
 * per project.md.
 */
class AndroidLogcatLogger(private val enabled: Boolean = BuildConfig.DEBUG) : Logger {
    override fun log(event: LogEvent) {
        if (!enabled) return
        val outcome = if (event is LogEvent.OperationSucceeded) "OK" else "FAILED"
        Log.d(TAG, "${event.operation} $outcome")
    }

    companion object {
        private const val TAG = "PersonalFinanceOS"
    }
}
