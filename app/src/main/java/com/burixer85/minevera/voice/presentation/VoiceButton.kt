package com.burixer85.minevera.voice.presentation

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.domain.shortDate
import com.burixer85.minevera.core.presentation.component.DateChip
import com.burixer85.minevera.core.presentation.component.ExpiryDatePickerDialog
import com.burixer85.minevera.core.presentation.component.LocationChips
import com.burixer85.minevera.core.presentation.component.PrimaryButton
import com.burixer85.minevera.core.presentation.component.ProductThumb
import com.burixer85.minevera.core.presentation.component.QuantityStepper
import com.burixer85.minevera.core.presentation.component.card
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import java.time.LocalDate

/** Microphone next to the scan button: listens, then shows what it understood before changing anything. */
@Composable
fun VoiceButton(viewModel: VoiceViewModel = hiltViewModel()) {
    val plan by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val prompt = stringResource(R.string.voice_prompt)
    val unavailable = stringResource(R.string.voice_unavailable)
    val recognizer = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        if (result.resultCode == Activity.RESULT_OK && !heard.isNullOrEmpty()) viewModel.onHeard(heard)
    }
    val listen = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, MAX_GUESSES)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        try {
            recognizer.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, unavailable, Toast.LENGTH_LONG).show()
        }
    }

    MicButton(onClick = listen)
    plan?.let {
        VoiceSheet(
            plan = it,
            today = viewModel.today,
            onNameChange = viewModel::onNameChange,
            onQuantityChange = viewModel::onQuantityChange,
            onDateChange = viewModel::onDateChange,
            onLocationChange = viewModel::onLocationChange,
            onOutcomeChange = viewModel::onOutcomeChange,
            onConfirm = viewModel::confirm,
            onTryAgain = { viewModel.dismiss(); listen() },
            onDismiss = viewModel::dismiss,
        )
    }
}

private const val MAX_GUESSES = 5

@Composable
fun MicButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = AppColors.Surface,
        modifier = modifier.size(56.dp).card(radius = 18.dp, elevation = 4.dp),
    ) {
        Icon(
            Icons.Rounded.Mic,
            contentDescription = stringResource(R.string.voice_button),
            tint = AppColors.Accent,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSheet(
    plan: VoicePlan,
    today: LocalDate,
    onNameChange: (String) -> Unit,
    onQuantityChange: (Int) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onLocationChange: (StorageLocation) -> Unit,
    onOutcomeChange: (ConsumptionOutcome) -> Unit,
    onConfirm: () -> Unit,
    onTryAgain: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
    ) {
        VoiceSheetContent(
            plan, today, onNameChange, onQuantityChange, onDateChange, onLocationChange, onOutcomeChange,
            onConfirm, onTryAgain,
        )
    }
}

/** What goes inside the voice sheet, apart from the sheet itself. */
@Composable
fun VoiceSheetContent(
    plan: VoicePlan,
    today: LocalDate,
    onNameChange: (String) -> Unit,
    onQuantityChange: (Int) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onLocationChange: (StorageLocation) -> Unit,
    onOutcomeChange: (ConsumptionOutcome) -> Unit,
    onConfirm: () -> Unit,
    onTryAgain: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.voice_heard, plan.heard), style = AppType.Body14, color = AppColors.Ink60)
        when (plan) {
            is VoicePlan.Add -> AddContent(plan, today, onNameChange, onQuantityChange, onDateChange, onLocationChange, onConfirm)
            is VoicePlan.Remove -> RemoveContent(plan, today, onOutcomeChange, onConfirm)
            is VoicePlan.NotFound -> Problem(
                stringResource(R.string.voice_not_found_title),
                stringResource(R.string.voice_not_found_body, plan.name),
                onTryAgain,
            )
            is VoicePlan.NotUnderstood -> Problem(
                stringResource(R.string.voice_not_understood_title),
                stringResource(R.string.voice_not_understood_body),
                onTryAgain,
            )
        }
    }
}

@Composable
private fun AddContent(
    plan: VoicePlan.Add,
    today: LocalDate,
    onNameChange: (String) -> Unit,
    onQuantityChange: (Int) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onLocationChange: (StorageLocation) -> Unit,
    onConfirm: () -> Unit,
) {
    var pickingDate by remember { mutableStateOf(false) }

    Text(stringResource(R.string.voice_add_title), style = AppType.Title17)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ProductThumb(plan.emoji, plan.imageUrl)
        OutlinedTextField(
            value = plan.name,
            onValueChange = onNameChange,
            singleLine = true,
            textStyle = AppType.Body14,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AppColors.Accent),
            modifier = Modifier.weight(1f),
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.manual_expiry), style = AppType.Body14, modifier = Modifier.weight(1f))
        if (plan.expiry != null) {
            DateChip(plan.expiry, onClick = { pickingDate = true })
        } else {
            Surface(
                onClick = { pickingDate = true },
                shape = RoundedCornerShape(12.dp),
                color = AppColors.WarnBg,
                border = BorderStroke(1.dp, AppColors.Warn.copy(alpha = 0.25f)),
            ) {
                Text(
                    stringResource(R.string.voice_pick_date),
                    style = AppType.Label12.bold(),
                    color = AppColors.Warn,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.detail_units), style = AppType.Body14, modifier = Modifier.weight(1f))
        QuantityStepper(plan.quantity, onChange = onQuantityChange)
    }
    LocationChips(plan.location, onSelect = onLocationChange)
    PrimaryButton(
        text = stringResource(R.string.voice_save),
        onClick = onConfirm,
        enabled = plan.expiry != null && plan.name.isNotBlank(),
    )

    if (pickingDate) {
        ExpiryDatePickerDialog(
            plan.expiry ?: today.plusDays(DEFAULT_DAYS),
            onPick = onDateChange,
            onDismiss = { pickingDate = false },
        )
    }
}

private const val DEFAULT_DAYS = 7L

@Composable
private fun RemoveContent(
    plan: VoicePlan.Remove,
    today: LocalDate,
    onOutcomeChange: (ConsumptionOutcome) -> Unit,
    onConfirm: () -> Unit,
) {
    Text(stringResource(R.string.voice_remove_title), style = AppType.Title17)
    plan.takes.forEach { take ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProductThumb(take.item.emoji, take.item.imageUrl)
            Column(Modifier.weight(1f)) {
                Text(take.item.name, style = AppType.Body14.bold())
                Text(
                    stringResource(R.string.voice_expires, shortDate(take.item.expiryDate, today)),
                    style = AppType.Label12,
                    color = AppColors.Ink60,
                )
            }
            Text("×${take.quantity}", style = AppType.Title17)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutcomeChip(R.string.detail_eaten, plan.outcome == ConsumptionOutcome.EATEN) { onOutcomeChange(ConsumptionOutcome.EATEN) }
        OutcomeChip(R.string.detail_thrown, plan.outcome == ConsumptionOutcome.THROWN) { onOutcomeChange(ConsumptionOutcome.THROWN) }
    }
    PrimaryButton(text = stringResource(R.string.voice_remove), onClick = onConfirm)
}

@Composable
private fun OutcomeChip(label: Int, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) AppColors.Ink else AppColors.AccentSoft,
    ) {
        Text(
            stringResource(label),
            style = AppType.Label12.bold(),
            color = if (selected) AppColors.Surface else AppColors.Ink80,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun Problem(title: String, body: String, onTryAgain: () -> Unit) {
    Text(title, style = AppType.Title17)
    Text(body, style = AppType.Body14, color = AppColors.Ink80)
    PrimaryButton(text = stringResource(R.string.voice_try_again), onClick = onTryAgain, icon = Icons.Rounded.Mic)
}
