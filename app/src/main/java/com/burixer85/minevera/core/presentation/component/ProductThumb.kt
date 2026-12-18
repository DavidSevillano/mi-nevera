package com.burixer85.minevera.core.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.burixer85.minevera.R
import com.burixer85.minevera.core.presentation.theme.AppColors

/**
 * Product photo from Open Food Facts on a soft tinted square; the emoji sits underneath and
 * shows whenever there is no photo or it has not loaded.
 */
@Composable
fun ProductThumb(emoji: String, imageUrl: String?, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val shape = RoundedCornerShape(size * 0.3f)
    Box(
        modifier = modifier.size(size).clip(shape).background(thumbBackground(emoji)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = emoji, fontSize = with(LocalDensity.current) { (size * 0.5f).toSp() })
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** [ProductThumb] that opens the picture picker when tapped; a small camera badge shows it can be changed. */
@Composable
fun EditableProductThumb(emoji: String, imageUrl: String?, onClick: () -> Unit, size: Dp = 48.dp) {
    val label = stringResource(R.string.image_title)
    Box(
        Modifier
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        ProductThumb(emoji, imageUrl, size = size)
        Icon(
            Icons.Rounded.PhotoCamera,
            contentDescription = null,
            tint = AppColors.Ink,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(4.dp, 4.dp)
                .size(maxOf(size * 0.34f, 18.dp))
                .background(AppColors.Surface, CircleShape)
                .border(1.dp, AppColors.Divider, CircleShape)
                .padding(3.dp),
        )
    }
}

private val EmojiTints = mapOf(
    "🥛" to Color(0xFFE7F0FA), "🧃" to Color(0xFFE7F0FA), "🐟" to Color(0xFFE7F0FA),
    "🍗" to Color(0xFFFBE9EC), "🥩" to Color(0xFFFBE9EC), "🍅" to Color(0xFFFBE9EC), "🍎" to Color(0xFFFBE9EC),
    "🧀" to Color(0xFFFDF3D6), "🍌" to Color(0xFFFDF3D6), "🥚" to Color(0xFFFDF3D6), "🥖" to Color(0xFFFDF3D6),
    "🥬" to Color(0xFFE6F4EA), "🥦" to Color(0xFFE6F4EA),
    "🍕" to Color(0xFFE6F1F6),
)

@Composable
@ReadOnlyComposable
private fun thumbBackground(emoji: String): Color =
    if (AppColors.IsDark) AppColors.ThumbBg else EmojiTints[emoji] ?: AppColors.ThumbBg
