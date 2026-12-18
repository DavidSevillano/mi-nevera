package com.burixer85.minevera.shopping.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burixer85.minevera.R
import com.burixer85.minevera.core.presentation.component.card
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.shopping.domain.ShoppingItem

@Composable
fun ShoppingListRoute(onBack: () -> Unit, viewModel: ShoppingListViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShoppingListScreen(
        state = state,
        onBack = onBack,
        onDraftChange = viewModel::onDraftChange,
        onAdd = viewModel::onAdd,
        onToggle = viewModel::onToggle,
        onClearChecked = viewModel::onClearChecked,
    )
}

@Composable
fun ShoppingListScreen(
    state: ShoppingListUiState,
    onBack: () -> Unit,
    onDraftChange: (String) -> Unit,
    onAdd: () -> Unit,
    onToggle: (ShoppingItem) -> Unit,
    onClearChecked: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back), tint = AppColors.Ink)
            }
        }
        Text(
            stringResource(R.string.shopping_title),
            style = AppType.Title28,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            OutlinedTextField(
                value = state.draft,
                onValueChange = onDraftChange,
                placeholder = { Text(stringResource(R.string.shopping_add_hint), style = AppType.Body14) },
                singleLine = true,
                textStyle = AppType.Body14,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onAdd() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppColors.Surface,
                    unfocusedContainerColor = AppColors.Surface,
                    focusedBorderColor = AppColors.Accent,
                    unfocusedBorderColor = AppColors.Divider,
                ),
                modifier = Modifier.weight(1f),
            )
            Surface(
                onClick = onAdd,
                shape = RoundedCornerShape(14.dp),
                color = AppColors.Accent,
                contentColor = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(56.dp),
            ) {
                Icon(Icons.Rounded.Add, stringResource(R.string.shopping_add), modifier = Modifier.padding(16.dp))
            }
        }

        if (state.items.isEmpty()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 24.dp)) {
                Text(stringResource(R.string.shopping_empty_title), style = AppType.Title17)
                Text(
                    stringResource(R.string.shopping_empty_body),
                    style = AppType.Body14,
                    color = AppColors.Ink60,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 16.dp)
                    .card(radius = 20.dp),
            ) {
                items(state.items, key = { it.key }) { item -> ShoppingRow(item, onClick = { onToggle(item) }) }
            }
            if (state.checkedCount > 0) {
                TextButton(
                    onClick = onClearChecked,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp),
                ) {
                    Text(
                        stringResource(R.string.shopping_clear_checked, state.checkedCount),
                        style = AppType.Body14,
                        color = AppColors.Danger,
                    )
                }
            } else {
                Spacer(Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ShoppingRow(item: ShoppingItem, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Icon(
            if (item.checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (item.checked) AppColors.Accent else AppColors.Ink60,
        )
        Text(item.emoji, style = AppType.Body14, modifier = Modifier.padding(start = 12.dp))
        Box(Modifier.padding(start = 8.dp).weight(1f)) {
            Text(
                item.name,
                style = AppType.Body14,
                color = if (item.checked) AppColors.Ink60 else AppColors.Ink,
                textDecoration = if (item.checked) TextDecoration.LineThrough else null,
            )
        }
    }
}
