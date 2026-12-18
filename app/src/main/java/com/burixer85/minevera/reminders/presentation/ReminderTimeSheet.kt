package com.burixer85.minevera.reminders.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.burixer85.minevera.R
import com.burixer85.minevera.core.presentation.component.card
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import com.burixer85.minevera.core.presentation.theme.tabular
import com.burixer85.minevera.reminders.ReminderScheduler
import com.burixer85.minevera.reminders.ReminderSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReminderViewModel @Inject constructor(
    private val settings: ReminderSettings,
    private val scheduler: ReminderScheduler,
) : ViewModel() {

    val hour: StateFlow<Int> = settings.hour
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReminderSettings.DEFAULT_HOUR)

    fun onHour(hour: Int) {
        viewModelScope.launch {
            settings.setHour(hour)
            scheduler.schedule(replace = true)
        }
    }
}

/** Bell in the home header; opens the sheet to choose when the daily reminder fires. */
@Composable
fun ReminderBell(viewModel: ReminderViewModel = hiltViewModel()) {
    val hour by viewModel.hour.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }
    Surface(
        onClick = { open = true },
        shape = RoundedCornerShape(14.dp),
        color = AppColors.Surface,
        modifier = Modifier.size(48.dp).card(radius = 14.dp, elevation = 4.dp),
    ) {
        Icon(
            Icons.Rounded.NotificationsNone,
            contentDescription = stringResource(R.string.reminder_button),
            tint = AppColors.Ink,
            modifier = Modifier.padding(12.dp),
        )
    }
    if (open) {
        ReminderTimeSheet(
            selected = hour,
            onPick = {
                viewModel.onHour(it)
                open = false
            },
            onDismiss = { open = false },
        )
    }
}

private val HOURS = (7..22).toList()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimeSheet(selected: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(stringResource(R.string.reminder_sheet_title), style = AppType.Title17)
            Text(
                stringResource(R.string.reminder_sheet_body),
                style = AppType.Label12,
                color = AppColors.Ink60,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
            HOURS.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    row.forEach { hour ->
                        val isSelected = hour == selected
                        Surface(
                            onClick = { onPick(hour) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) AppColors.Ink else AppColors.AccentSoft,
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    stringResource(R.string.reminder_hour, hour),
                                    style = AppType.Body14.bold().tabular(),
                                    color = if (isSelected) AppColors.Surface else AppColors.Ink80,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            }
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
