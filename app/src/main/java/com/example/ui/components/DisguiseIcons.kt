package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.DisguiseIcon
import com.example.data.IconShapeOption

fun iconClipShape(option: IconShapeOption, size: Dp): Shape = when (option) {
    IconShapeOption.CIRCLE -> CircleShape
    IconShapeOption.SQUIRCLE -> RoundedCornerShape(size * 0.34f)
    IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(size * 0.20f)
    IconShapeOption.SYSTEM -> RoundedCornerShape(size * 0.26f)
}

data class DisguiseIconVisual(
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color,
    val tint: Color,
)

fun disguiseVisual(type: DisguiseIcon): DisguiseIconVisual = when (type) {
    DisguiseIcon.CALCULATOR -> DisguiseIconVisual(
        icon = Icons.Rounded.Calculate,
        startColor = Color(0xFF1F2937),
        endColor = Color(0xFF111827),
        tint = Color(0xFF38BDF8),
    )
    DisguiseIcon.NOTES -> DisguiseIconVisual(
        icon = Icons.Rounded.Description,
        startColor = Color(0xFF3B2F0B),
        endColor = Color(0xFF231B06),
        tint = Color(0xFFFBBF24),
    )
    DisguiseIcon.CLOCK -> DisguiseIconVisual(
        icon = Icons.Rounded.Schedule,
        startColor = Color(0xFF1E2240),
        endColor = Color(0xFF11152A),
        tint = Color(0xFF818CF8),
    )
    DisguiseIcon.WEATHER -> DisguiseIconVisual(
        icon = Icons.Rounded.Cloud,
        startColor = Color(0xFF0C2A3B),
        endColor = Color(0xFF091B28),
        tint = Color(0xFF7DD3FC),
    )
    DisguiseIcon.CALENDAR -> DisguiseIconVisual(
        icon = Icons.Rounded.CalendarMonth,
        startColor = Color(0xFF2B1218),
        endColor = Color(0xFF1A0A0E),
        tint = Color(0xFFFF6D87),
    )
    DisguiseIcon.FILES -> DisguiseIconVisual(
        icon = Icons.Rounded.Folder,
        startColor = Color(0xFF0D2E23),
        endColor = Color(0xFF081D16),
        tint = Color(0xFF34D399),
    )
}

@Composable
fun DisguiseIconBadge(
    disguise: DisguiseIcon,
    size: Dp = 52.dp,
    shapeOption: IconShapeOption = IconShapeOption.SQUIRCLE,
    modifier: Modifier = Modifier,
) {
    val visual = disguiseVisual(disguise)
    val shape = iconClipShape(shapeOption, size)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(visual.startColor, visual.endColor)))
            .border(1.dp, visual.tint.copy(alpha = 0.28f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = visual.icon,
            contentDescription = disguise.label,
            tint = visual.tint,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}
