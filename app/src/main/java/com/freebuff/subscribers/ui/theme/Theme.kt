package com.freebuff.subscribers.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Navy = Color(0xFF132A6B)
val Primary = Color(0xFF1D4ED8)
val Teal = Color(0xFF0F766E)
val Green = Color(0xFF12805C)
val Red = Color(0xFFC02B45)
val Amber = Color(0xFFA4620A)
val Bg = Color(0xFFEEF2F9)
val Ink = Color(0xFF101A33)
val Muted = Color(0xFF6B7A99)
val Line = Color(0xFFE2E8F4)
val PaidRow = Color(0xFFF3FCF8)
val GreenSoft = Color(0xFFE3F7EE)
val AmberSoft = Color(0xFFFDF2E0)
val BlueSoft = Color(0xFFE8EFFD)

private val LightColors = lightColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    secondary = Teal,
    onSecondary = Color.White,
    background = Bg,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF4F7FD),
    onSurfaceVariant = Color(0xFF28365A),
    outline = Line,
    error = Red
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SubscribersTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        shapes = AppShapes,
        content = content
    )
}
