package ru.nto.guestmanagement.mobile.ui.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.RequestSummary
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.refresh.RefreshGate

data class ListUiState(
    val filter: RequestStatus? = null,
    val items: List<RequestSummary>? = null,
    val loading: Boolean = false,
    val initialError: Boolean = false,
    val offline: Boolean = false,
    val sessionExpired: Boolean = false,
    val loggedOut: Boolean = false,
)

class RequestListViewModel(private val container: AppContainer) : ViewModel() {
    private val api = RequestsApi(container.httpClient)
    private val gate = RefreshGate()

    var state by mutableStateOf(ListUiState())
        private set

    fun refresh() {
        gate.launch(viewModelScope) { load() }
    }

    fun selectFilter(filter: RequestStatus?) {
        if (filter == state.filter) return
        gate.cancel()
        state = state.copy(filter = filter, items = null, initialError = false, offline = false)
        refresh()
    }

    fun logout() {
        gate.cancel()
        viewModelScope.launch {
            container.session.clear()
            state = state.copy(loggedOut = true)
        }
    }

    private suspend fun load() {
        state = state.copy(loading = true)
        val code = container.session.current() ?: return expireSession()

        state = when (val result = api.list(code, state.filter)) {
            is ApiResult.Success -> state.copy(
                items = result.value,
                loading = false,
                initialError = false,
                offline = false,
            )
            ApiResult.Unauthorized -> return expireSession()
            else -> {
                val hasItems = state.items != null
                state.copy(loading = false, initialError = !hasItems, offline = hasItems)
            }
        }
    }

    private suspend fun expireSession() {
        container.session.clear()
        state = state.copy(loading = false, sessionExpired = true)
    }
}
