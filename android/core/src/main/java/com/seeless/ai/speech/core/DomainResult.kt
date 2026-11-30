package com.seeless.ai.speech.core

/**
 * Simple success/failure without depending on a Result library.
 */
sealed class DomainResult<out T> {
    data class Ok<T>(val value: T) : DomainResult<T>()
    data class Err(val error: DomainError) : DomainResult<Nothing>()

    val isOk: Boolean get() = this is Ok
    val isErr: Boolean get() = this is Err

    fun getOrNull(): T? = (this as? Ok)?.value
    fun errorOrNull(): DomainError? = (this as? Err)?.error

    inline fun <R> map(transform: (T) -> R): DomainResult<R> = when (this) {
        is Ok -> Ok(transform(value))
        is Err -> this
    }

    inline fun onOk(block: (T) -> Unit): DomainResult<T> {
        if (this is Ok) block(value)
        return this
    }

    inline fun onErr(block: (DomainError) -> Unit): DomainResult<T> {
        if (this is Err) block(error)
        return this
    }
}
