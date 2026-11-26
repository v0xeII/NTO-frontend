package ru.nto.guestmanagement.mobile.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel

private val ScreenBackground = Color(0xFFEEF2F8)
private val CellBackground = Color.White
private val CellBorder = Color(0xFFC5CCD8)
private val MutedText = Color(0xFF6B7280)
private val ErrorTint = Color(0xFFFDECEC)
private val Ink = Color(0xFF111827)

private val ControlShape = RoundedCornerShape(12.dp)

@Composable
fun LoginScreen(container: AppContainer, sessionExpired: Boolean, onLoggedIn: () -> Unit) {
    val viewModel = containerViewModel { LoginViewModel(container) }
    val state = viewModel.state
    val latestOnLoggedIn by rememberUpdatedState(onLoggedIn)

    LaunchedEffect(state.loggedIn) {
        if (state.loggedIn) latestOnLoggedIn()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground),
    ) {
        if (state.checkingSavedCode || state.loggedIn) return@Box

        LoginContent(
            state = state,
            sessionExpired = sessionExpired,
            onCodeChange = viewModel::onCodeChange,
            onSubmit = viewModel::submit,
        )
    }
}

@Composable
private fun LoginContent(
    state: LoginUiState,
    sessionExpired: Boolean,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (sessionExpired) SessionExpiredBanner()

                PassIcon()
                Text(
                    text = "Заявки на пропуск",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                )
                Text(text = "Введите код сотрудника", color = MutedText)

                Spacer(Modifier.height(4.dp))
                CodeCells(
                    code = state.code,
                    isError = state.error != null,
                    onCodeChange = onCodeChange,
                    onDone = onSubmit,
                )

                state.error?.let { error ->
                    Text(
                        text = loginErrorText(error),
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag(TestIds.AUTH_ERROR),
                    )
                }

                Text(
                    text = "4 символа: A–Z, a–z, 0–9.\nРегистр важен",
                    color = if (hasFormatProblem(state.code)) MaterialTheme.colorScheme.error else MutedText,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Box(Modifier.fillMaxWidth()) {
            Button(
                onClick = onSubmit,
                enabled = state.canSubmit,
                shape = ControlShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag(TestIds.AUTH_SUBMIT),
            ) {
                Text(stringResource(R.string.login_submit), fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            if (state.loading) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp)
                        .size(20.dp)
                        .testTag(TestIds.AUTH_LOADING),
                )
            }
        }
    }
}

private fun isCodeChar(char: Char): Boolean = char in 'A'..'Z' || char in 'a'..'z' || char in '0'..'9'

private fun hasFormatProblem(code: String): Boolean = code.length > 4 || code.any { !isCodeChar(it) }

@Composable
private fun CodeCells(
    code: String,
    isError: Boolean,
    onCodeChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    BasicTextField(
        value = code,
        onValueChange = onCodeChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .focusRequester(focusRequester)
            .testTag(TestIds.AUTH_CODE),
        decorationBox = { _ ->
            val cellCount = maxOf(4, code.length)
            val cellWidth = minOf(56, (300 - 10 * (cellCount - 1)) / cellCount).dp
            val errorColor = MaterialTheme.colorScheme.error
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(cellCount) { index ->
                    val char = code.getOrNull(index)
                    val active = index == code.length && index < cellCount
                    val invalid = char != null && (index >= 4 || !isCodeChar(char))
                    val borderColor = when {
                        isError || invalid -> errorColor
                        active -> MaterialTheme.colorScheme.primary
                        else -> CellBorder
                    }
                    Box(
                        modifier = Modifier
                            .width(cellWidth)
                            .height(64.dp)
                            .clip(ControlShape)
                            .background(if (invalid) ErrorTint else CellBackground)
                            .border(if (active || isError || invalid) 2.dp else 1.dp, borderColor, ControlShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = when (char) {
                                null -> ""
                                ' ' -> "␣"
                                else -> char.toString()
                            },
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = if (invalid) errorColor else Ink,
                            fontSize = 26.sp,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun PassIcon() {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(bottom = 8.dp)
            .size(76.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(primary),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .size(width = 48.dp, height = 34.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color.White)
                .padding(horizontal = 7.dp),
        ) {
            Box(
                Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(primary),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    Modifier
                        .size(width = 16.dp, height = 3.dp)
                        .clip(CircleShape)
                        .background(primary),
                )
                Box(
                    Modifier
                        .size(width = 10.dp, height = 3.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.45f)),
                )
            }
        }
    }
}

@Composable
private fun SessionExpiredBanner() {
    Text(
        text = stringResource(R.string.login_session_expired),
        color = MaterialTheme.colorScheme.error,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(ControlShape)
            .background(ErrorTint)
            .padding(12.dp)
            .testTag(TestIds.AUTH_SESSION_EXPIRED),
    )
}

@Composable
private fun loginErrorText(error: Int): String =
    if (error == R.string.login_error_unknown_code) "Неизвестный код сотрудника" else stringResource(error)
