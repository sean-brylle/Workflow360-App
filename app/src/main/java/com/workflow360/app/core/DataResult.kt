package com.workflow360.app.core

import kotlin.coroutines.cancellation.CancellationException

/** Outcome of a one-shot (suspend) operation. Screens use UiState, repositories use this. */
sealed interface DataResult<out T> {
    data class Success<T>(val data: T) : DataResult<T>
    data class Error(val message: String, val cause: Throwable? = null) : DataResult<Nothing>
}

inline fun <T, R> DataResult<T>.map(transform: (T) -> R): DataResult<R> = when (this) {
    is DataResult.Success -> DataResult.Success(transform(data))
    is DataResult.Error -> this
}

/**
 * Runs [block] and turns any unexpected exception into DataResult.Error so a database or
 * network problem can never crash a ViewModel. Coroutine cancellation is re-thrown on purpose.
 */
inline fun <T> guarded(block: () -> DataResult<T>): DataResult<T> =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DataResult.Error(e.message ?: "Unexpected error", e)
    }
