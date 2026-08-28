package com.personalfinanceos.core.common

/**
 * Typed outcome for domain operations — the domain returns this, never throws, for any
 * expected failure. Named `Result` to match the shape documented in `design.md`; importing
 * this type shadows `kotlin.Result` within the importing file, which is intentional.
 */
sealed interface Result<out T, out E> {
    data class Ok<out T>(val value: T) : Result<T, Nothing>
    data class Err<out E>(val error: E) : Result<Nothing, E>
}

inline fun <T, E, R> Result<T, E>.map(transform: (T) -> R): Result<R, E> = when (this) {
    is Result.Ok -> Result.Ok(transform(value))
    is Result.Err -> this
}

inline fun <T, E> Result<T, E>.onOk(action: (T) -> Unit): Result<T, E> {
    if (this is Result.Ok) action(value)
    return this
}

inline fun <T, E> Result<T, E>.onErr(action: (E) -> Unit): Result<T, E> {
    if (this is Result.Err) action(error)
    return this
}

fun <T, E> Result<T, E>.getOrNull(): T? = (this as? Result.Ok)?.value
fun <T, E> Result<T, E>.errorOrNull(): E? = (this as? Result.Err)?.error
val Result<*, *>.isOk: Boolean get() = this is Result.Ok
