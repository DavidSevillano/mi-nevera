package com.burixer85.minevera.shopping.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burixer85.minevera.R
import com.burixer85.minevera.core.presentation.component.card
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold

/** Cart in the home header, with how many things are left to buy. */
@Composable
fun ShoppingListButton(onClick: () -> Unit, viewModel: ShoppingListViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShoppingListButton(pending = state.pending, onClick = onClick)
}

@Composable
fun ShoppingListButton(pending: Int, onClick: () -> Unit) {
    Box {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = AppColors.Surface,
            modifier = Modifier.size(48.dp).card(radius = 14.dp, elevation = 4.dp),
        ) {
            Icon(
                Icons.Outlined.ShoppingCart,
                contentDescription = stringResource(R.string.shopping_button),
                tint = AppColors.Ink,
                modifier = Modifier.padding(12.dp),
            )
        }
        if (pending > 0) {
            Text(
                pending.toString(),
                style = AppType.Label12.bold(),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .sizeIn(minWidth = 20.dp)
                    .background(AppColors.Accent, CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
    }
}
