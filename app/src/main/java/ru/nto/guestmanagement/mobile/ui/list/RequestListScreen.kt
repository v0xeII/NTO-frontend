package ru.nto.guestmanagement.mobile.ui.list

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.RequestSummary
import ru.nto.guestmanagement.mobile.data.formatDate
import ru.nto.guestmanagement.mobile.data.formatInterval
import ru.nto.guestmanagement.mobile.data.parseApi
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

private val MONTHS = listOf("янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")

private fun materialIcon(path: String): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black))
        .build()

private val RefreshIcon by lazy {
    materialIcon(
        "M17.65 6.35C16.2 4.9 14.21 4 12 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08" +
            "c-.82 2.33-3.04 4-5.65 4-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z",
    )
}
private val LogoutIcon by lazy {
    materialIcon(
        "M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5z" +
            "M4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z",
    )
}
private val ChevronIcon by lazy { materialIcon("M10 6L8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z") }
private val AddIcon by lazy { materialIcon("M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z") }
private val DocumentIcon by lazy {
    materialIcon(
        "M14 2H6c-1.1 0-1.99.9-1.99 2L4 20c0 1.1.89 2 1.99 2H18c1.1 0 2-.9 2-2V8l-6-6z" +
            "m2 16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5 9H13z",
    )
}

private data class Filter(val status: RequestStatus?, val label: Int, val tag: String)

private val FILTERS = listOf(
    Filter(null, R.string.filter_all, TestIds.REQUESTS_FILTER_ALL),
    Filter(RequestStatus.PENDING, R.string.filter_pending, TestIds.REQUESTS_FILTER_PENDING),
    Filter(RequestStatus.APPROVED, R.string.filter_approved, TestIds.REQUESTS_FILTER_APPROVED),
    Filter(RequestStatus.REJECTED, R.string.filter_rejected, TestIds.REQUESTS_FILTER_REJECTED),
    Filter(RequestStatus.CANCELLED, R.string.filter_cancelled, TestIds.REQUESTS_FILTER_CANCELLED),
)

@Composable
fun RequestListScreen(
    container: AppContainer,
    onOpenDetails: (Long) -> Unit,
    onAddRequest: () -> Unit,
    onLogout: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val viewModel = containerViewModel { RequestListViewModel(container) }
    val state = viewModel.state

    ResumeEffect { viewModel.refresh() }

    val latestOnLogout by rememberUpdatedState(onLogout)
    val latestOnSessionExpired by rememberUpdatedState(onSessionExpired)
    LaunchedEffect(state.loggedOut) { if (state.loggedOut) latestOnLogout() }
    LaunchedEffect(state.sessionExpired) { if (state.sessionExpired) latestOnSessionExpired() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .safeDrawingPadding()
            .padding(horizontal = 16.dp),
    ) {
        Header(onRefresh = viewModel::refresh, onLogout = viewModel::logout)
        Filters(selected = state.filter, onSelect = viewModel::selectFilter)

        val progressBar = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp).height(2.dp)
        if (state.loading && state.items != null) {
            LinearProgressIndicator(modifier = progressBar.clip(CircleShape), trackColor = Color.Transparent)
        } else {
            Spacer(progressBar)
        }

        if (state.offline) OfflineBanner()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val items = state.items
            when {
                items == null && state.initialError -> LoadError(onRetry = viewModel::refresh)
                items == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                items.isEmpty() -> EmptyState()
                else -> RequestCards(items = items, onOpen = onOpenDetails)
            }
        }

        Button(
            onClick = onAddRequest,
            shape = ControlShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .height(52.dp)
                .testTag(TestIds.REQUESTS_ADD),
        ) {
            Icon(AddIcon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_add), fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun Header(onRefresh: () -> Unit, onLogout: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
    ) {
        Text(
            text = "Заявки",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Ink,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onRefresh,
            modifier = Modifier
                .testTag(TestIds.REQUESTS_REFRESH)
                .semantics { contentDescription = "Обновить" },
        ) { Icon(RefreshIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        IconButton(
            onClick = onLogout,
            modifier = Modifier
                .testTag(TestIds.REQUESTS_LOGOUT)
                .semantics { contentDescription = "Выйти" },
        ) { Icon(LogoutIcon, contentDescription = null, tint = MutedText) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Filters(selected: RequestStatus?, onSelect: (RequestStatus?) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        FILTERS.forEach { filter ->
            FilterChip(
                selected = filter.status == selected,
                onClick = { onSelect(filter.status) },
                label = { Text(stringResource(filter.label)) },
                shape = ControlShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = Ink,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                border = null,
                modifier = Modifier.testTag(filter.tag),
            )
        }
    }
}

@Composable
private fun OfflineBanner() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(ControlShape)
            .background(OfflineTint)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = stringResource(R.string.offline),
            color = OfflineText,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.testTag(TestIds.REQUESTS_OFFLINE),
        )
        Text("Показаны последние загруженные данные", color = OfflineText, fontSize = 12.sp)
    }
}

@Composable
private fun RequestCards(items: List<RequestSummary>, onOpen: (Long) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        items.forEachIndexed { index, item ->
            RequestCard(index = index, item = item, onClick = { onOpen(item.id) })
        }
    }
}

@Composable
private fun RequestCard(index: Int, item: RequestSummary, onClick: () -> Unit) {
    val color = colorResource(item.status.color)
    val from = parseApi(item.validFrom)
    val latestOnClick by rememberUpdatedState(onClick)
    val interaction = remember { MutableInteractionSource() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .testTag(TestIds.requestsPos(index))
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .indication(interaction, LocalIndication.current)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        val press = PressInteraction.Press(offset)
                        interaction.emit(press)
                        val end = if (tryAwaitRelease()) {
                            PressInteraction.Release(press)
                        } else {
                            PressInteraction.Cancel(press)
                        }
                        interaction.emit(end)
                    },
                    onTap = { latestOnClick() },
                )
            }
            .semantics { onClick { latestOnClick(); true } },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .width(60.dp)
                .fillMaxHeight()
                .background(color.copy(alpha = 0.12f))
                .padding(vertical = 10.dp),
        ) {
            val dateInk = lerp(color, Color.Black, 0.25f)
            Text(from.dayOfMonth.toString(), color = dateInk, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(MONTHS[from.monthValue - 1], color = dateInk, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Text(
                text = item.fullName,
                color = Ink,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag(TestIds.REQUEST_NAME),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatInterval(item.validFrom, item.validTo),
                    color = Ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag(TestIds.REQUEST_TIME),
                )
                Text("  ·  ", color = MutedText, fontSize = 14.sp)
                Text(
                    text = formatDate(item.validFrom),
                    color = MutedText,
                    fontSize = 14.sp,
                    modifier = Modifier.testTag(TestIds.REQUEST_DATE),
                )
            }
            StatusLabel(status = item.status, tag = TestIds.REQUEST_STATUS, modifier = Modifier.padding(top = 2.dp))
        }

        Icon(
            ChevronIcon,
            contentDescription = null,
            tint = MutedText.copy(alpha = 0.6f),
            modifier = Modifier
                .padding(horizontal = 6.dp)
                .size(22.dp),
        )
    }
}

@Composable
private fun EmptyState() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(bottom = 8.dp)
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface),
        ) {
            Icon(DocumentIcon, contentDescription = null, tint = MutedText.copy(alpha = 0.7f), modifier = Modifier.size(32.dp))
        }
        Text(
            text = stringResource(R.string.list_empty),
            style = MaterialTheme.typography.titleMedium,
            color = Ink,
            modifier = Modifier.testTag(TestIds.REQUESTS_EMPTY),
        )
        Text(
            text = "Оформите заявку для гостя — она появится здесь",
            color = MutedText,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LoadError(onRetry: () -> Unit) {
    val error = MaterialTheme.colorScheme.error
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(CardShape)
            .background(ErrorTint)
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.list_error),
            color = error,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag(TestIds.REQUESTS_ERROR),
        )
        Text("Проверьте соединение с сервером и повторите попытку", color = Ink)
        Button(
            onClick = onRetry,
            shape = ControlShape,
            colors = ButtonDefaults.buttonColors(containerColor = error, contentColor = MaterialTheme.colorScheme.onError),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Text(stringResource(R.string.action_retry))
        }
    }
}
