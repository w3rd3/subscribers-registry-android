package com.freebuff.subscribers.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * لوحة ألوان التطبيق. تتبدّل بين الوضع الفاتح والمظلم،
 * وتُقرأ داخل الواجهة عبر [LocalAppColors].
 */
data class AppColors(
    val navy: Color,
    val onNavy: Color,
    val onNavyMuted: Color,
    val primary: Color,
    val teal: Color,
    val green: Color,
    val red: Color,
    val amber: Color,
    val bg: Color,
    val card: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val paidRow: Color,
    val paidBorder: Color,
    val greenSoft: Color,
    val amberSoft: Color,
    val blueSoft: Color,
    val redSoft: Color,
    val fieldBg: Color,
    val softBg: Color,
    val formLabel: Color
)

val LightAppColors = AppColors(
    navy = Color(0xFF132A6B),
    onNavy = Color.White,
    onNavyMuted = Color(0xFFC7D5F6),
    primary = Color(0xFF1D4ED8),
    teal = Color(0xFF0F766E),
    green = Color(0xFF12805C),
    red = Color(0xFFC02B45),
    amber = Color(0xFFA4620A),
    bg = Color(0xFFEEF2F9),
    card = Color.White,
    ink = Color(0xFF101A33),
    muted = Color(0xFF6B7A99),
    line = Color(0xFFE2E8F4),
    paidRow = Color(0xFFF3FCF8),
    paidBorder = Color(0xFFCDEEDF),
    greenSoft = Color(0xFFE3F7EE),
    amberSoft = Color(0xFFFDF2E0),
    blueSoft = Color(0xFFE8EFFD),
    redSoft = Color(0xFFFDEEF1),
    fieldBg = Color(0xFFF9FBFF),
    softBg = Color(0xFFF5F8FF),
    formLabel = Color(0xFF28365A)
)

val DarkAppColors = AppColors(
    navy = Color(0xFF0C1730),
    onNavy = Color(0xFFEDF2FB),
    onNavyMuted = Color(0xFF9DB2DA),
    primary = Color(0xFF5B93F5),
    teal = Color(0xFF2DD4BF),
    green = Color(0xFF34D399),
    red = Color(0xFFF87171),
    amber = Color(0xFFFBBF24),
    bg = Color(0xFF0A1120),
    card = Color(0xFF121B2D),
    ink = Color(0xFFE8EEFB),
    muted = Color(0xFF93A4C4),
    line = Color(0xFF24314D),
    paidRow = Color(0xFF0F2A22),
    paidBorder = Color(0xFF1D4A3A),
    greenSoft = Color(0xFF10352B),
    amberSoft = Color(0xFF33260F),
    blueSoft = Color(0xFF16274A),
    redSoft = Color(0xFF3A1A22),
    fieldBg = Color(0xFF16233B),
    softBg = Color(0xFF16233B),
    formLabel = Color(0xFFC7D5F6)
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }

private val LightColors = lightColorScheme(
    primary = LightAppColors.primary,
    onPrimary = Color.White,
    secondary = LightAppColors.teal,
    onSecondary = Color.White,
    background = LightAppColors.bg,
    onBackground = LightAppColors.ink,
    surface = LightAppColors.card,
    onSurface = LightAppColors.ink,
    surfaceVariant = LightAppColors.softBg,
    onSurfaceVariant = LightAppColors.formLabel,
    outline = LightAppColors.line,
    error = LightAppColors.red
)

private val DarkColors = darkColorScheme(
    primary = DarkAppColors.primary,
    onPrimary = Color(0xFF08132B),
    secondary = DarkAppColors.teal,
    onSecondary = Color(0xFF04211C),
    background = DarkAppColors.bg,
    onBackground = DarkAppColors.ink,
    surface = DarkAppColors.card,
    onSurface = DarkAppColors.ink,
    surfaceVariant = DarkAppColors.softBg,
    onSurfaceVariant = DarkAppColors.formLabel,
    outline = DarkAppColors.line,
    error = DarkAppColors.red
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SubscribersTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAppColors provides if (darkTheme) DarkAppColors else LightAppColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            shapes = AppShapes,
            content = content
        )
    }
}
