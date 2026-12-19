package com.burixer85.minevera.share.presentation

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burixer85.minevera.R
import com.burixer85.minevera.core.presentation.component.PrimaryButton
import com.burixer85.minevera.core.presentation.component.card
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.tabular
import com.burixer85.minevera.core.sync.ShareState
import com.burixer85.minevera.core.sync.normalizeShareCode

/** Button in the home header that opens the sharing sheet; absent from builds without Firebase. */
@Composable
fun ShareFridgeButton(viewModel: ShareViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.share is ShareState.Unavailable) return
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val shared = state.share is ShareState.On

    Surface(
        onClick = { open = true },
        shape = RoundedCornerShape(14.dp),
        color = AppColors.Surface,
        modifier = Modifier.size(48.dp).card(radius = 14.dp, elevation = 4.dp),
    ) {
        Icon(
            if (shared) Icons.Rounded.Group else Icons.Outlined.GroupAdd,
            contentDescription = stringResource(if (shared) R.string.share_button_on else R.string.share_button),
            tint = if (shared) AppColors.Accent else AppColors.Ink,
            modifier = Modifier.padding(12.dp),
        )
    }
    Spacer(Modifier.size(8.dp))

    if (open) {
        val sendText = stringResource(R.string.share_send_text, (state.share as? ShareState.On)?.code.orEmpty())
        ShareSheet(
            state = state,
            onCreate = viewModel::onCreate,
            onJoin = viewModel::onJoin,
            onLeave = viewModel::onLeave,
            onSendCode = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, sendText)
                context.startActivity(Intent.createChooser(send, null))
            },
            onDismiss = { open = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSheet(
    state: ShareUiState,
    onCreate: () -> Unit,
    onJoin: (String) -> Unit,
    onLeave: () -> Unit,
    onSendCode: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
    ) {
        ShareSheetContent(state, onCreate, onJoin, onLeave, onSendCode)
    }
}

@Composable
fun ShareSheetContent(
    state: ShareUiState,
    onCreate: () -> Unit,
    onJoin: (String) -> Unit,
    onLeave: () -> Unit,
    onSendCode: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
        when (val share = state.share) {
            is ShareState.On -> Shared(share.code, state.busy, onLeave, onSendCode)
            else -> NotShared(state.busy, onCreate, onJoin)
        }
        state.error?.let { error ->
            Text(
                stringResource(
                    when (error) {
                        ShareError.Offline -> R.string.share_error_offline
                        ShareError.NotFound -> R.string.share_error_not_found
                    },
                ),
                style = AppType.Body14,
                color = AppColors.Danger,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun NotShared(busy: Boolean, onCreate: () -> Unit, onJoin: (String) -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    Text(stringResource(R.string.share_title_off), style = AppType.Title17)
    Text(
        stringResource(R.string.share_body_off),
        style = AppType.Body14,
        color = AppColors.Ink60,
        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
    )
    PrimaryButton(
        text = stringResource(R.string.share_create),
        onClick = onCreate,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        stringResource(R.string.share_have_code),
        style = AppType.Body14,
        color = AppColors.Ink80,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
    )
    OutlinedTextField(
        value = code,
        onValueChange = { code = normalizeShareCode(it).take(CODE_LENGTH) },
        singleLine = true,
        label = { Text(stringResource(R.string.share_code_hint)) },
        textStyle = AppType.Title17.tabular(),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = AppColors.Surface,
            unfocusedContainerColor = AppColors.Surface,
            focusedBorderColor = AppColors.Accent,
            unfocusedBorderColor = AppColors.Divider,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
    PrimaryButton(
        text = stringResource(R.string.share_join),
        onClick = { onJoin(code) },
        enabled = !busy && code.length == CODE_LENGTH,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}

@Composable
private fun ColumnScope.Shared(code: String, busy: Boolean, onLeave: () -> Unit, onSendCode: (String) -> Unit) {
    Text(stringResource(R.string.share_title_on), style = AppType.Title17)
    Text(
        stringResource(R.string.share_body_on),
        style = AppType.Body14,
        color = AppColors.Ink60,
        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
    )
    Surface(shape = RoundedCornerShape(16.dp), color = AppColors.AccentSoft, modifier = Modifier.fillMaxWidth()) {
        Text(
            code,
            style = AppType.Title28.copy(fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = 6.sp).tabular(),
            color = AppColors.Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 20.dp),
        )
    }
    PrimaryButton(
        text = stringResource(R.string.share_send_code),
        onClick = { onSendCode(code) },
        icon = Icons.Rounded.Share,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
    )
    TextButton(
        onClick = onLeave,
        enabled = !busy,
        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
    ) {
        Text(stringResource(R.string.share_leave), style = AppType.Body14, color = AppColors.Danger)
    }
}

private const val CODE_LENGTH = 6
