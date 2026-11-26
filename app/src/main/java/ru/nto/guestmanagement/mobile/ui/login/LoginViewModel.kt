package ru.nto.guestmanagement.mobile.ui.login

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer

private val CODE_FORMAT = Regex("[A-Za-z0-9]{4}")

fun isValidCode(code: String): Boolean = CODE_FORMAT.matches(code)

data class LoginUiState(
    val checkingSavedCode: Boolean = true,
    val code: String = "",
    val loading: Boolean = false,
    @StringRes val error: Int? = null,
    val loggedIn: Boolean = false,
) {
    val canSubmit: Boolean get() = isValidCode(code) && !loading
}

class LoginViewModel(private val container: AppContainer) : ViewModel() {
    private val api = RequestsApi(container.httpClient)

    var state by mutableStateOf(LoginUiState())
        private set

    init {
        viewModelScope.launch {
            val saved = container.session.current()
            state = if (saved != null) {
                state.copy(checkingSavedCode = false, loggedIn = true)
            } else {
                state.copy(checkingSavedCode = false)
            }
        }
    }

    fun onCodeChange(newCode: String) {
        state = state.copy(code = newCode, error = null)
    }

    fun submit() {
        if (!state.canSubmit) return
        val code = state.code
        state = state.copy(loading = true, error = null)

        viewModelScope.launch {
            val result = api.auth(code)
            state = when (result) {
                is ApiResult.Success -> {
                    container.session.save(code)
                    state.copy(loading = false, loggedIn = true)
                }
                ApiResult.Unauthorized -> state.copy(loading = false, error = R.string.login_error_unknown_code)
                ApiResult.Network -> state.copy(loading = false, error = R.string.login_error_network)
                else -> state.copy(loading = false, error = R.string.login_error_other)
            }
        }
    }
}
