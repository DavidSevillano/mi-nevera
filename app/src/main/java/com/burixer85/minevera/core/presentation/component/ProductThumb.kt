package com.burixer85.minevera.core.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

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

private val EmojiTints = mapOf(
    "🥛" to Color(0xFFE7F0FA), "🧃" to Color(0xFFE7F0FA), "🐟" to Color(0xFFE7F0FA),
    "🍗" to Color(0xFFFBE9EC), "🥩" to Color(0xFFFBE9EC), "🍅" to Color(0xFFFBE9EC), "🍎" to Color(0xFFFBE9EC),
    "🧀" to Color(0xFFFDF3D6), "🍌" to Color(0xFFFDF3D6), "🥚" to Color(0xFFFDF3D6), "🥖" to Color(0xFFFDF3D6),
    "🥬" to Color(0xFFE6F4EA), "🥦" to Color(0xFFE6F4EA),
    "🍕" to Color(0xFFE6F1F6),
)

private fun thumbBackground(emoji: String): Color = EmojiTints[emoji] ?: Color(0xFFF3EEE4)
