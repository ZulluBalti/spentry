package com.spentry.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spentry.app.ui.icons.iconFor

@Composable
fun CategoryAvatar(
    iconName: String,
    colorArgb: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconColor: Color = Color.White,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(colorArgb)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = iconFor(iconName),
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

@Composable
fun IconAvatar(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconColor: Color = Color.White,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}
