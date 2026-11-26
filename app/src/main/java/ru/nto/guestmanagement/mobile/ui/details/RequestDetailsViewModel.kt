package ru.nto.guestmanagement.mobile.ui.details

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestDetails
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.refresh.RefreshGate

enum class LoadError { NOT_FOUND, FAILED }

data class DetailsUiState(
    val details: RequestDetails? = null,
    val loading: Boolean = false,
    val loadError: LoadError? = null,
    val offline: Boolean = false,
    val confirmVisible: Boolean = false,
    val cancelling: Boolean = false,
    val cancelError: Int? = null,
    val sessionExpired: Boolean = false,
)

class RequestDetailsViewModel(
    private val container: AppContainer,
    private val requestId: Long,
) : ViewModel() {
    private val api = RequestsApi(container.httpClient)
    private val gate = RefreshGate()

    var state by mutableStateOf(DetailsUiState())
        private set

    fun refresh() {
        if (state.cancelling) return
        gate.launch(viewModelScope) { load() }
    }

    fun askCancel() {
        if (state.details?.status == RequestStatus.PENDING && !state.cancelling) state = state.copy(confirmVisible = true)
    }

    fun dismissCancel() {
        state = state.copy(confirmVisible = false)
    }

    fun confirmCancel() {
        if (state.cancelling) return
        gate.cancel()
        state = state.copy(loading = false, confirmVisible = false, cancelling = true, cancelError = null)

        viewModelScope.launch {
            val code = container.session.current() ?: return@launch expireSession()
            when (val result = api.cancel(code, requestId)) {
                is ApiResult.Success -> state = state.copy(
                    details = result.value,
                    cancelling = false,
                    cancelError = null,
                    offline = false,
                )
                is ApiResult.Conflict -> {
                    state = state.copy(cancelling = false, cancelError = R.string.details_cancel_conflict)
                    gate.launch(viewModelScope) { load() }
                }
                ApiResult.Unauthorized -> expireSession()
                ApiResult.Network -> state = state.copy(cancelling = false, cancelError = R.string.details_cancel_network)
                is ApiResult.Failure -> state = state.copy(
                    cancelling = false,
                    cancelError = if (result.message?.startsWith("HTTP 5") == true) {
                        R.string.details_cancel_network
                    } else {
                        R.string.details_cancel_other
                    },
                )
                else -> state = state.copy(cancelling = false, cancelError = R.string.details_cancel_other)
            }
        }
    }

    private suspend fun load() {
        state = state.copy(loading = true)
        val code = container.session.current() ?: return expireSession()

        when (val result = api.get(code, requestId)) {
            is ApiResult.Success -> state = state.copy(
                details = result.value,
                loading = false,
                loadError = null,
                offline = false,
            )
            ApiResult.Unauthorized -> expireSession()
            else -> state = if (state.details != null) {
                state.copy(loading = false, offline = true)
            } else {
                state.copy(
                    loading = false,
                    loadError = if (result == ApiResult.NotFound) LoadError.NOT_FOUND else LoadError.FAILED,
                )
            }
        }
    }

    private suspend fun expireSession() {
        container.session.clear()
        state = state.copy(loading = false, cancelling = false, sessionExpired = true)
    }
}
