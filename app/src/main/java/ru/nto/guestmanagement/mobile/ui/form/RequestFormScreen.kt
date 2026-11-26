package ru.nto.guestmanagement.mobile.ui.form

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel

private val ScreenBackground = Color(0xFFEEF2F8)
private val FieldBorder = Color(0xFFD5DBE5)
private val Ink = Color(0xFF111827)
private val MutedText = Color(0xFF6B7280)
private val Placeholder = Color(0xFF9CA3AF)
private val ErrorTint = Color(0xFFFDECEC)

private val ControlShape = RoundedCornerShape(12.dp)
private val CardShape = RoundedCornerShape(16.dp)

private val BackIcon by lazy {
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = addPathNodes("M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z"),
            fill = SolidColor(Color.Black),
        )
        .build()
}

@Composable
fun RequestFormScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onCreated: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val viewModel = containerViewModel { RequestFormViewModel(container) }
    val state = viewModel.state

    val latestOnCreated by rememberUpdatedState(onCreated)
    val latestOnSessionExpired by rememberUpdatedState(onSessionExpired)
    LaunchedEffect(state.created) { if (state.created) latestOnCreated() }
    LaunchedEffect(state.sessionExpired) { if (state.sessionExpired) latestOnSessionExpired() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .safeDrawingPadding()
            .imePadding(),
    ) {
        Header(onBack = onBack)

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            val onChange = viewModel::onChange

            Section(title = "Гость") {
                FormTextField(FormField.FULL_NAME, stringResource(R.string.form_full_name), null,
                    state, onChange, capitalization = KeyboardCapitalization.Words)
                FormTextField(FormField.PHONE, stringResource(R.string.form_phone), "+79991234567",
                    state, onChange, keyboardType = KeyboardType.Phone)
                FormTextField(FormField.ORGANIZATION, stringResource(R.string.form_organization), null,
                    state, onChange)
                FormTextField(FormField.PURPOSE, stringResource(R.string.form_purpose), null,
                    state, onChange, capitalization = KeyboardCapitalization.Sentences, singleLine = false)
            }

            Section(title = "Время визита") {
                FormTextField(FormField.DATE, stringResource(R.string.form_date), "14.10.2026",
                    state, onChange, keyboardType = KeyboardType.Ascii)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormTextField(FormField.VALID_FROM, stringResource(R.string.form_time_from), "10:00",
                        state, onChange, keyboardType = KeyboardType.Ascii, modifier = Modifier.weight(1f))
                    FormTextField(FormField.VALID_TO, stringResource(R.string.form_time_to), "16:00",
                        state, onChange, keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done,
                        modifier = Modifier.weight(1f))
                }
                Text(
                    text = "Заявка действует в пределах одного дня",
                    color = MutedText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
        }

        BottomBar(state = state, onSubmit = viewModel::submit)
    }
}

@Composable
private fun Header(onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 16.dp, top = 4.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .testTag(TestIds.FORM_BACK)
                .semantics { contentDescription = "Назад" },
        ) { Icon(BackIcon, contentDescription = null, tint = Ink) }
        Text(
            text = "Новая заявка",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = Ink,
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
        content()
    }
}

@Composable
private fun errorText(state: FormUiState, field: FormField): String? =
    state.clientErrors[field]?.let { stringResource(it) } ?: state.serverErrors[field]

@Composable
private fun FieldError(field: FormField, text: String?) {
    if (text == null) return
    Text(
        text = text,
        color = MaterialTheme.colorScheme.error,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        modifier = Modifier
            .padding(top = 4.dp)
            .testTag(field.errorTag),
    )
}

@Composable
private fun FormTextField(
    field: FormField,
    label: String,
    example: String?,
    state: FormUiState,
    onChange: (FormField, String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    singleLine: Boolean = true,
) {
    val error = errorText(state, field)
    Column(modifier) {
        Text(
            text = label,
            color = if (error != null) MaterialTheme.colorScheme.error else MutedText,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        OutlinedTextField(
            value = state.input[field],
            onValueChange = { onChange(field, it) },
            placeholder = example?.let { { Text(it, color = Placeholder) } },
            isError = error != null,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 2,
            shape = ControlShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Ink,
                unfocusedTextColor = Ink,
                unfocusedBorderColor = FieldBorder,
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = capitalization,
                imeAction = if (singleLine) imeAction else ImeAction.Default,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(field.inputTag),
        )
        FieldError(field, error)
    }
}

@Composable
private fun BottomBar(state: FormUiState, onSubmit: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        val common = state.commonErrorRes?.let { stringResource(it) } ?: state.commonErrorText
        if (common != null) {
            Text(
                text = common,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ControlShape)
                    .background(ErrorTint)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag(TestIds.FORM_ERROR_COMMON),
            )
        }
        Box(Modifier.fillMaxWidth()) {
            Button(
                onClick = onSubmit,
                enabled = !state.sending,
                shape = ControlShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag(TestIds.FORM_SUBMIT),
            ) {
                Text(stringResource(R.string.form_submit), fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            if (state.sending) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp)
                        .size(20.dp)
                        .testTag(TestIds.FORM_LOADING),
                )
            }
        }
    }
}
