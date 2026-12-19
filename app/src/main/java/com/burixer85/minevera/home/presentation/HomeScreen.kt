package com.burixer85.minevera.home.presentation

import com.burixer85.minevera.home.presentation.component.SummaryBanner
import com.burixer85.minevera.home.presentation.component.TrafficDot
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burixer85.minevera.BuildConfig
import com.burixer85.minevera.R
import com.burixer85.minevera.core.presentation.component.BottomActionButton
import com.burixer85.minevera.core.presentation.component.card
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.tabular
import com.burixer85.minevera.home.presentation.component.EatFirstCard
import com.burixer85.minevera.home.presentation.component.EmptyFridge
import com.burixer85.minevera.home.presentation.component.ItemListCard
import com.burixer85.minevera.home.presentation.component.LocationFilterRow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeRoute(
    onOpenItem: (Long) -> Unit,
    onScan: () -> Unit,
    headerActions: @Composable () -> Unit = {},
    voiceButton: (@Composable () -> Unit)? = null,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onFilter = viewModel::onFilter,
        onQuery = viewModel::onQuery,
        onEatOne = viewModel::onEatOne,
        onOpenItem = onOpenItem,
        onScan = onScan,
        onLoadSample = if (BuildConfig.DEBUG) viewModel::onLoadSample else null,
        headerActions = headerActions,
        voiceButton = voiceButton,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onFilter: (LocationFilter) -> Unit,
    onQuery: (String) -> Unit,
    onEatOne: (Long) -> Unit,
    onOpenItem: (Long) -> Unit,
    onScan: () -> Unit,
    onLoadSample: (() -> Unit)?,
    modifier: Modifier = Modifier,
    headerActions: @Composable () -> Unit = {},
    voiceButton: (@Composable () -> Unit)? = null,
) {
    var searching by rememberSaveable { mutableStateOf(state.query.isNotEmpty()) }
    val thisWeekColor = AppColors.Warn
    val laterColor = AppColors.Ok

    // The scan button grows with a large font and the navigation bar: the list always ends clear of it.
    val density = LocalDensity.current
    var bottomBarHeight by remember { mutableStateOf(120.dp) }
    Box(modifier.fillMaxSize().background(AppColors.Background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomBarHeight),
        ) {
            item {
                Header(
                    today = state.today,
                    onSearch = {
                        searching = !searching
                        if (!searching) onQuery("")
                    },
                    actions = headerActions,
                )
            }
            item {
                AnimatedVisibility(visible = searching) {
                    SearchField(query = state.query, onQuery = onQuery)
                }
            }
            if (state.isEmpty) {
                item { EmptyFridge(onLoadSample = onLoadSample) }
                return@LazyColumn
            }
            item { SummaryBanner(state.summary, Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) }
            item {
                LocationFilterRow(
                    selected = state.filter,
                    counts = state.counts,
                    onSelect = onFilter,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
            if (state.eatFirst.isNotEmpty()) {
                item {
                    EatFirstCard(
                        rows = state.eatFirst,
                        onEatOne = onEatOne,
                        onOpen = onOpenItem,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    )
                }
            }
            section(R.string.home_this_week, thisWeekColor, state.thisWeek, state.today, onOpenItem)
            section(R.string.home_later, laterColor, state.later, state.today, onOpenItem)
            if (!state.isLoading && state.query.isNotBlank() &&
                state.eatFirst.isEmpty() && state.thisWeek.isEmpty() && state.later.isEmpty()
            ) {
                item {
                    Text(
                        stringResource(R.string.home_no_results, state.query),
                        style = AppType.Body14,
                        color = AppColors.Ink60,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }
        }

        BottomActionButton(
            text = stringResource(R.string.scan_shopping),
            onClick = onScan,
            icon = Icons.Rounded.QrCodeScanner,
            leading = voiceButton,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { bottomBarHeight = with(density) { it.height.toDp() } },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.section(
    title: Int,
    color: Color,
    rows: List<ItemRow>,
    today: LocalDate,
    onOpen: (Long) -> Unit,
) {
    if (rows.isEmpty()) return
    item {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
        ) {
            TrafficDot(color, Modifier.align(Alignment.CenterVertically))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(title), style = AppType.Title17, modifier = Modifier.weight(1f))
            Text(rows.size.toString(), style = AppType.Label12.tabular(), color = AppColors.Ink60)
        }
    }
    item { ItemListCard(rows, today, onOpen, Modifier.padding(horizontal = 16.dp)) }
}

@Composable
private fun Header(today: LocalDate, onSearch: () -> Unit, actions: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                today.format(HEADER_DATE).replaceFirstChar { it.titlecase(SPANISH) },
                style = AppType.Label12,
                color = AppColors.Ink60,
            )
            Text(stringResource(R.string.home_title), style = AppType.Title28)
        }
        actions()
        Spacer(Modifier.size(8.dp))
        Surface(
            onClick = onSearch,
            shape = RoundedCornerShape(14.dp),
            color = AppColors.Surface,
            modifier = Modifier.size(48.dp).card(radius = 14.dp, elevation = 4.dp),
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = stringResource(R.string.home_search),
                tint = AppColors.Ink,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        singleLine = true,
        placeholder = { Text(stringResource(R.string.home_search_hint), style = AppType.Body14) },
        textStyle = AppType.Body14,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = AppColors.Surface,
            unfocusedContainerColor = AppColors.Surface,
            focusedBorderColor = AppColors.Accent,
            unfocusedBorderColor = AppColors.Divider,
        ),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
    )
}

private val SPANISH = Locale.forLanguageTag("es-ES")
private val HEADER_DATE = DateTimeFormatter.ofPattern("EEEE d MMM", SPANISH)
