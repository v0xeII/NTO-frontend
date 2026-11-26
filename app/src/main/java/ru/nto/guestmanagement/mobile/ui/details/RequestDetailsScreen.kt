package ru.nto.guestmanagement.mobile.ui.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.RequestDetails
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.formatDate
import ru.nto.guestmanagement.mobile.data.formatDateTime
import ru.nto.guestmanagement.mobile.data.formatInterval
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.StatusLabel
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel
import ru.nto.guestmanagement.mobile.ui.refresh.ResumeEffect

private val ScreenBackground = Color(0xFFEEF2F8)
private val Ink = Color(0xFF111827)
private val MutedText = Color(0xFF6B7280)
private val ErrorTint = Color(0xFFFDECEC)
private val OfflineTint = Color(0xFFFFF3E0)
private val OfflineText = Color(0xFF9A4A06)

private val ControlShape = RoundedCornerShape(12.dp)
private val CardShape = RoundedCornerShape(16.dp)

private fun materialIcon(path: String): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black))
        .build()

private val BackIcon by lazy { materialIcon("M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z") }
private val RefreshIcon by lazy {
    materialIcon(
        "M17.65 6.35C16.2 4.9 14.21 4 12 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08" +
            "c-.82 2.33-3.04 4-5.65 4-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z",
    )
}

@Composable
fun RequestDetailsScreen(
    container: AppContainer,
    requestId: Long,
    onBack: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val viewModel = containerViewModel { RequestDetailsViewModel(container, requestId) }
    val state = viewModel.state

    ResumeEffect { viewModel.refresh() }

    val latestOnSessionExpired by rememberUpdatedState(onSessionExpired)
    LaunchedEffect(state.sessionExpired) { if (state.sessionExpired) latestOnSessionExpired() }

    val details = state.details
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .safeDrawingPadding(),
    ) {
        Header(id = details?.id, onBack = onBack, onRefresh = viewModel::refresh)

        val progressBar = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(2.dp)
        if (state.loading && details != null) {
            LinearProgressIndicator(modifier = progressBar.clip(CircleShape), trackColor = Color.Transparent)
        } else {
            Spacer(progressBar)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                details == null && state.loadError != null -> LoadErrorBlock(state.loadError, viewModel::refresh)
                details == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                else -> DetailsContent(details = details, state = state)
            }
        }

        if (details?.status == RequestStatus.PENDING) {
            CancelBar(cancelling = state.cancelling, onClick = viewModel::askCancel)
        }
    }

    if (state.confirmVisible && details != null) {
        ConfirmCancelDialog(details = details, onConfirm = viewModel::confirmCancel, onDismiss = viewModel::dismissCancel)
    }
}

@Composable
private fun Header(id: Long?, onBack: () -> Unit, onRefresh: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 4.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .testTag(TestIds.DETAILS_BACK)
                .semantics { contentDescription = "Назад" },
        ) { Icon(BackIcon, contentDescription = null, tint = Ink) }

        val title = MaterialTheme.typography.titleLarge
        Text("Заявка", style = title, fontWeight = FontWeight.SemiBold, color = Ink)
        if (id != null) {
            Text(" №", style = title, fontWeight = FontWeight.SemiBold, color = Ink)
            Text(
                text = id.toString(),
                style = title,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
                modifier = Modifier.testTag(TestIds.DETAILS_ID),
            )
        }
        Spacer(Modifier.weight(1f))
        IconButton(
            onClick = onRefresh,
            modifier = Modifier
                .testTag(TestIds.DETAILS_REFRESH)
                .semantics { contentDescription = "Обновить" },
        ) { Icon(RefreshIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
private fun DetailsContent(details: RequestDetails, state: DetailsUiState) {
    val color = colorResource(details.status.color)
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (state.offline) {
            Banner(
                text = stringResource(R.string.offline),
                hint = "Показаны последние загруженные данные",
                textColor = OfflineText,
                background = OfflineTint,
                tag = TestIds.DETAILS_OFFLINE,
            )
        }
        state.cancelError?.let { error ->
            Banner(
                text = stringResource(error),
                hint = null,
                textColor = MaterialTheme.colorScheme.error,
                background = ErrorTint,
                tag = TestIds.DETAILS_CANCEL_ERROR,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surface),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(color),
            )
            Column(Modifier.padding(16.dp)) {
                StatusLabel(status = details.status, tag = TestIds.DETAILS_STATUS)
                Text(
                    text = formatInterval(details.validFrom, details.validTo),
                    color = Ink,
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Text(formatDate(details.validFrom), color = MutedText, fontSize = 16.sp)
            }
        }

        if (details.status == RequestStatus.REJECTED) CommentBlock(details.comment)

        Card {
            InfoBlock(R.string.details_label_name, details.fullName, TestIds.DETAILS_NAME)
            InfoRow(R.string.details_label_phone, details.phone, TestIds.DETAILS_PHONE)
            details.organization?.let { InfoBlock(R.string.details_label_organization, it, TestIds.DETAILS_ORGANIZATION) }
            InfoBlock(R.string.details_label_purpose, details.purpose, TestIds.DETAILS_PURPOSE, last = true)
        }

        Card {
            InfoRow(R.string.details_label_from, formatDateTime(details.validFrom), TestIds.DETAILS_VALID_FROM)
            InfoRow(R.string.details_label_to, formatDateTime(details.validTo), TestIds.DETAILS_VALID_TO)
            InfoRow(R.string.details_label_created, formatDateTime(details.createdAt), TestIds.DETAILS_CREATED_AT)
            InfoRow(R.string.details_label_updated, formatDateTime(details.updatedAt), TestIds.DETAILS_UPDATED_AT, last = true)
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) { content() }
}

@Composable
private fun InfoRow(label: Int, value: String, tag: String, last: Boolean = false) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
    ) {
        Text(stringResource(label), color = MutedText, modifier = Modifier.width(110.dp))
        Text(
            text = value,
            color = Ink,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier
                .weight(1f)
                .testTag(tag),
        )
    }
    if (!last) HorizontalDivider(color = ScreenBackground)
}

@Composable
private fun InfoBlock(label: Int, value: String, tag: String, last: Boolean = false) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
    ) {
        Text(stringResource(label), color = MutedText, fontSize = 12.sp, lineHeight = 16.sp)
        Text(
            text = value,
            color = Ink,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            modifier = Modifier.testTag(tag),
        )
    }
    if (!last) HorizontalDivider(color = ScreenBackground)
}

@Composable
private fun CommentBlock(comment: String?) {
    val error = MaterialTheme.colorScheme.error
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(CardShape)
            .background(ErrorTint),
    ) {
        Box(
            Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(error),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            Text(
                stringResource(R.string.details_label_comment),
                color = error,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = comment ?: "—",
                color = Ink,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                modifier = Modifier.testTag(TestIds.DETAILS_COMMENT),
            )
        }
    }
}

@Composable
private fun Banner(text: String, hint: String?, textColor: Color, background: Color, tag: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ControlShape)
            .background(background)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.testTag(tag),
        )
        if (hint != null) Text(hint, color = textColor, fontSize = 12.sp)
    }
}

@Composable
private fun LoadErrorBlock(error: LoadError, onRetry: () -> Unit) {
    val errorColor = MaterialTheme.colorScheme.error
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(CardShape)
            .background(ErrorTint)
            .padding(16.dp),
    ) {
        Text(
            text = if (error == LoadError.NOT_FOUND) "Заявка не найдена" else stringResource(R.string.details_error),
            color = errorColor,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag(TestIds.DETAILS_ERROR),
        )
        Text(
            text = if (error == LoadError.NOT_FOUND) {
                "Возможно, она была удалена. Попробуйте обновить"
            } else {
                "Проверьте соединение с сервером и повторите попытку"
            },
            color = Ink,
        )
        Button(
            onClick = onRetry,
            shape = ControlShape,
            colors = ButtonDefaults.buttonColors(containerColor = errorColor, contentColor = MaterialTheme.colorScheme.onError),
            modifier = Modifier
                .padding(top = 8.dp)
                .testTag(TestIds.DETAILS_RETRY),
        ) {
            Text(stringResource(R.string.action_retry))
        }
    }
}

@Composable
private fun CancelBar(cancelling: Boolean, onClick: () -> Unit) {
    val error = MaterialTheme.colorScheme.error
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        OutlinedButton(
            onClick = onClick,
            enabled = !cancelling,
            shape = ControlShape,
            border = BorderStroke(1.dp, if (cancelling) MutedText.copy(alpha = 0.4f) else error),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = error,
                containerColor = MaterialTheme.colorScheme.surface,
                disabledContainerColor = MaterialTheme.colorScheme.surface,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag(TestIds.DETAILS_CANCEL),
        ) {
            Text(stringResource(R.string.details_cancel), fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
        if (cancelling) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = error,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
                    .size(20.dp),
            )
        }
    }
}

@Composable
private fun ConfirmCancelDialog(details: RequestDetails, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.details_cancel_title), color = Ink) },
        text = {
            Text(
                "Заявка для ${details.fullName} на ${formatDate(details.validFrom)} " +
                    "${formatInterval(details.validFrom, details.validTo)} будет отменена. " +
                    stringResource(R.string.details_cancel_text),
                color = MutedText,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag(TestIds.DETAILS_CANCEL_DISMISS)) {
                Text(stringResource(R.string.action_back))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(TestIds.DETAILS_CANCEL_CONFIRM)) {
                Text(stringResource(R.string.details_cancel), color = MaterialTheme.colorScheme.error)
            }
        },
    )
}
