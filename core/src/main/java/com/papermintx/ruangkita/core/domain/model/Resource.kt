package com.papermintx.ruangkita.core.domain.model

/**
 * Representasi status data generik untuk Clean Architecture.
 * 100% Pure Kotlin tanpa dependensi Android atau Firebase.
 */
sealed class Resource<out T>(
    val data: T? = null,
    val message: String? = null
) {
    class Success<T>(data: T) : Resource<T>(data = data)

    class Loading<T>(data: T? = null) : Resource<T>(data = data)

    class Error<T>(
        message: String,
        data: T? = null,
        val cause: Throwable? = null
    ) : Resource<T>(data = data, message = message)

    val isSuccess: Boolean
        get() = this is Success

    val isLoading: Boolean
        get() = this is Loading

    val isError: Boolean
        get() = this is Error

    fun getOrNull(): T? = data

    fun <R> map(transform: (T) -> R): Resource<R> = when (this) {
        is Success -> Success(transform(data!!))
        is Loading -> Loading(data?.let(transform))
        is Error -> Error(message ?: "Unknown error", data?.let(transform), cause)
    }
}
