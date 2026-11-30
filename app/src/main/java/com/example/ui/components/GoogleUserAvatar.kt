package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * Circular Google profile avatar loaded asynchronously via Coil with an instant
 * initial-letter or Material icon fallback underneath so offline/loading states
 * always look polished.
 */
@Composable
fun GoogleUserAvatar(
    photoUrl: String?,
    displayName: String,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    borderColor: Color? = null,
    borderWidth: Dp = 1.5.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    fallbackIcon: ImageVector? = null
) {
    val initialChar = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"
    val cleanUrl = photoUrl?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    val ringModifier = if (borderColor != null) {
        Modifier.border(width = borderWidth, color = borderColor, shape = CircleShape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .then(ringModifier),
        contentAlignment = Alignment.Center
    ) {
        if (fallbackIcon != null) {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(size * 0.62f)
            )
        } else {
            Text(
                text = initialChar,
                style = if (size >= 40.dp) {
                    MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                } else {
                    MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                },
                color = contentColor
            )
        }

        if (cleanUrl != null) {
            val context = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(cleanUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}
