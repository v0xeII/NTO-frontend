package ru.nto.guestmanagement.mobile.data

sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>

    data object Unauthorized : ApiResult<Nothing>

    data object NotFound : ApiResult<Nothing>

    data class Conflict(val message: String?) : ApiResult<Nothing>

    data class FieldErrors(val errors: Map<String, String>) : ApiResult<Nothing>

    data class Failure(val message: String?) : ApiResult<Nothing>

    data object Network : ApiResult<Nothing>
}
