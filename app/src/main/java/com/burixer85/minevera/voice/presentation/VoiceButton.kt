package com.burixer85.minevera.voice.presentation

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.burixer85.minevera.home.presentation.component.locationLabel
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
        try {
            recognizer.launch(recognizeSpeechIntent(prompt))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, unavailable, Toast.LENGTH_LONG).show()
        }
    }

    MicButton(onClick = listen)
    plan?.let {
        VoiceSheet(
            plan = it,
            today = viewModel.today,
            actions = VoiceSheetActions(
                onNameChange = viewModel::onNameChange,
                onQuantityChange = viewModel::onQuantityChange,
                onDateChange = viewModel::onDateChange,
                onLocationChange = viewModel::onLocationChange,
                onRemoveItem = viewModel::onRemoveItem,
                onOutcomeChange = viewModel::onOutcomeChange,
                onConfirm = viewModel::confirm,
                onTryAgain = { viewModel.dismiss(); listen() },
                onListenMore = listen,
            ),
            onDismiss = viewModel::dismiss,
        )
    }
}

private const val MAX_GUESSES = 5

/**
 * Google's dictation in Spanish, with a few guesses so the parser can pick one it understands. It is not asked to
 * stay offline: on phones without its offline Spanish pack that makes it refuse to listen, and it goes offline by
 * itself when it can.
 */
internal fun recognizeSpeechIntent(prompt: String): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
    .putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
    .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, MAX_GUESSES)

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

/** What the voice sheet can ask for; the [Int]s say which product of the sentence. */
class VoiceSheetActions(
    val onNameChange: (Int, String) -> Unit = { _, _ -> },
    val onQuantityChange: (Int, Int) -> Unit = { _, _ -> },
    val onDateChange: (Int, LocalDate) -> Unit = { _, _ -> },
    val onLocationChange: (Int, StorageLocation) -> Unit = { _, _ -> },
    val onRemoveItem: (Int) -> Unit = {},
    val onOutcomeChange: (ConsumptionOutcome) -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onTryAgain: () -> Unit = {},
    val onListenMore: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSheet(plan: VoicePlan, today: LocalDate, actions: VoiceSheetActions, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
    ) {
        VoiceSheetContent(plan, today, actions)
    }
}

/** What goes inside the voice sheet, apart from the sheet itself. */
@Composable
fun VoiceSheetContent(plan: VoicePlan, today: LocalDate, actions: VoiceSheetActions) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.voice_heard, plan.heard), style = AppType.Body14, color = AppColors.Ink60)
        when (plan) {
            is VoicePlan.Add -> AddContent(plan, today, actions)
            is VoicePlan.Remove -> RemoveContent(plan, today, actions)
            is VoicePlan.NotFound -> Problem(
                stringResource(R.string.voice_not_found_title),
                stringResource(R.string.voice_not_found_body, plan.name),
                actions.onTryAgain,
            )
            is VoicePlan.NotUnderstood -> Problem(
                stringResource(R.string.voice_not_understood_title),
                stringResource(R.string.voice_not_understood_body),
                actions.onTryAgain,
            )
        }
    }
}

@Composable
private fun AddContent(plan: VoicePlan.Add, today: LocalDate, actions: VoiceSheetActions) {
    var pickingDateFor by remember { mutableStateOf<Int?>(null) }

    Text(stringResource(R.string.voice_add_title), style = AppType.Title17)
    if (plan.items.size == 1) {
        OneProduct(plan.items.single(), actions, onPickDate = { pickingDateFor = 0 })
    } else {
        plan.items.forEachIndexed { index, item ->
            ProductRow(item, onPickDate = { pickingDateFor = index }, onDrop = { actions.onRemoveItem(index) })
        }
    }
    ListenMoreButton(actions.onListenMore)
    PrimaryButton(text = stringResource(R.string.voice_save), onClick = actions.onConfirm, enabled = plan.ready)

    pickingDateFor?.let { index ->
        ExpiryDatePickerDialog(
            plan.items.getOrNull(index)?.expiry ?: today.plusDays(DEFAULT_DAYS),
            onPick = { actions.onDateChange(index, it) },
            onDismiss = { pickingDateFor = null },
        )
    }
}

/** A single product can be fully edited here. */
@Composable
private fun OneProduct(item: VoicePlan.AddItem, actions: VoiceSheetActions, onPickDate: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ProductThumb(item.emoji, item.imageUrl)
        OutlinedTextField(
            value = item.name,
            onValueChange = { actions.onNameChange(0, it) },
            singleLine = true,
            textStyle = AppType.Body14,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AppColors.Accent),
            modifier = Modifier.weight(1f),
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.manual_expiry), style = AppType.Body14, modifier = Modifier.weight(1f))
        ExpiryChip(item.expiry, onPickDate)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.detail_units), style = AppType.Body14, modifier = Modifier.weight(1f))
        QuantityStepper(item.quantity, onChange = { actions.onQuantityChange(0, it) })
    }
    LocationChips(item.location, onSelect = { actions.onLocationChange(0, it) })
}

/** One of several products: its date can be chosen and it can be left out. */
@Composable
private fun ProductRow(item: VoicePlan.AddItem, onPickDate: () -> Unit, onDrop: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ProductThumb(item.emoji, item.imageUrl, size = 44.dp)
        Column(Modifier.weight(1f)) {
            Text(item.name, style = AppType.Body14.bold())
            Text(
                "×${item.quantity} · ${stringResource(locationLabel(item.location))}",
                style = AppType.Label12,
                color = AppColors.Ink60,
            )
        }
        ExpiryChip(item.expiry, onPickDate)
        IconButton(onClick = onDrop, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.voice_drop, item.name),
                tint = AppColors.Ink60,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ExpiryChip(expiry: LocalDate?, onClick: () -> Unit) {
    if (expiry != null) {
        DateChip(expiry, onClick = onClick)
    } else {
        Surface(
            onClick = onClick,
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

private const val DEFAULT_DAYS = 7L

/** Says more products before saving; they go on the same list. */
@Composable
private fun ListenMoreButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = AppColors.AccentSoft,
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Mic, contentDescription = null, tint = AppColors.Accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.voice_more), style = AppType.Body14.bold(), color = AppColors.Accent)
        }
    }
}

@Composable
private fun RemoveContent(plan: VoicePlan.Remove, today: LocalDate, actions: VoiceSheetActions) {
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
    if (plan.missing.isNotEmpty()) {
        Text(
            stringResource(R.string.voice_missing, plan.missing.joinToString(", ")),
            style = AppType.Body14,
            color = AppColors.Warn,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutcomeChip(R.string.detail_eaten, plan.outcome == ConsumptionOutcome.EATEN) {
            actions.onOutcomeChange(ConsumptionOutcome.EATEN)
        }
        OutcomeChip(R.string.detail_thrown, plan.outcome == ConsumptionOutcome.THROWN) {
            actions.onOutcomeChange(ConsumptionOutcome.THROWN)
        }
    }
    PrimaryButton(text = stringResource(R.string.voice_remove), onClick = actions.onConfirm)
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
