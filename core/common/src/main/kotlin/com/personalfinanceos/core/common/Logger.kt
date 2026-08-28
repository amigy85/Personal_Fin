package com.personalfinanceos.core.common

/**
 * Every operation a use case may report to a log sink. Deliberately a closed enum with no
 * free-form parameter — no amount, name, description or identifier can reach a log line
 * through this API. That is the R1 control: a type the sensitive data structurally cannot
 * pass through is more reliable than reviewer discipline.
 */
enum class LogOperation {
    CREATE_ACCOUNT, EDIT_ACCOUNT, ARCHIVE_ACCOUNT, UNARCHIVE_ACCOUNT, DELETE_ACCOUNT,
    RECORD_TRANSACTION, EDIT_TRANSACTION, DELETE_TRANSACTION, TRANSFER,
}

sealed interface LogEvent {
    val operation: LogOperation

    data class OperationSucceeded(override val operation: LogOperation) : LogEvent
    data class OperationFailed(override val operation: LogOperation) : LogEvent
}

interface Logger {
    fun log(event: LogEvent)
}

object NoOpLogger : Logger {
    override fun log(event: LogEvent) = Unit
}
