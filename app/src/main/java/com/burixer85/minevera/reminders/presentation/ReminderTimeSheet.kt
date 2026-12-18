package com.burixer85.minevera.reminders.presentation

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.NotificationsOff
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import com.burixer85.minevera.R
import com.burixer85.minevera.core.presentation.component.PrimaryButton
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

/**
 * Bell in the home header; opens the sheet to choose when the daily reminder fires. When the phone does not let
 * the app notify, the bell is crossed out and the sheet offers to turn the reminders on.
 */
@Composable
fun ReminderBell(viewModel: ReminderViewModel = hiltViewModel()) {
    val hour by viewModel.hour.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var notificationsOn by remember { mutableStateOf(true) }
    // Checked again every time the app comes back, e.g. from the phone settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val openSettings = {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsOn = granted
        // Android only shows its dialog twice: after that the answer comes back "no" at once, so go to the settings.
        val activity = context as? Activity
        if (!granted && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
        ) {
            openSettings()
        }
    }
    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    ReminderBellButton(notificationsOn, onClick = { open = true })
    if (open) {
        ReminderTimeSheet(
            selected = hour,
            notificationsOn = notificationsOn,
            onEnable = { if (needsPermission) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else openSettings() },
            onPick = {
                viewModel.onHour(it)
                open = false
            },
            onDismiss = { open = false },
        )
    }
}

@Composable
fun ReminderBellButton(notificationsOn: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = AppColors.Surface,
        modifier = Modifier.size(48.dp).card(radius = 14.dp, elevation = 4.dp),
    ) {
        Icon(
            if (notificationsOn) Icons.Rounded.NotificationsNone else Icons.Rounded.NotificationsOff,
            contentDescription = stringResource(if (notificationsOn) R.string.reminder_button else R.string.reminder_off),
            tint = if (notificationsOn) AppColors.Ink else AppColors.Danger,
            modifier = Modifier.padding(12.dp),
        )
    }
}

private val HOURS = (7..22).toList()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimeSheet(
    selected: Int,
    notificationsOn: Boolean,
    onEnable: () -> Unit,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            if (!notificationsOn) NotificationsOffCard(onEnable)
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

@Composable
private fun NotificationsOffCard(onEnable: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 20.dp)
            .background(AppColors.DangerBg, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Text(stringResource(R.string.reminder_off_title), style = AppType.Title17, color = AppColors.Danger)
        Text(
            stringResource(R.string.reminder_off_body),
            style = AppType.Body14,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
        PrimaryButton(text = stringResource(R.string.reminder_enable), onClick = onEnable)
    }
}
