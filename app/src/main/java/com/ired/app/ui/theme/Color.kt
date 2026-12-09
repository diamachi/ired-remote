package com.ired.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class IredPalette(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val card: Color,
    val border: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val dpadCenter: Color,
    val dpadRing: Color,
    val isDark: Boolean
)

val DarkPalette = IredPalette(
    background = Color(0xFF0D0F12),
    surface = Color(0xFF16191E),
    surfaceVariant = Color(0xFF222630),
    card = Color(0xFF1B1E26),
    border = Color(0xFF2B313E),
    borderSubtle = Color(0xFF1F242F),
    textPrimary = Color(0xFFF5F7FA),
    textSecondary = Color(0xFF9CA3AF),
    textMuted = Color(0xFF8B93A1),
    dpadCenter = Color(0xFF262C38),
    dpadRing = Color(0xFF181C24),
    isDark = true
)

val LightPalette = IredPalette(
    background = Color(0xFFF3F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE8ECF2),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFD3DAE4),
    borderSubtle = Color(0xFFE3E8EF),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF4B5563),
    textMuted = Color(0xFF5B6472),
    dpadCenter = Color(0xFFE2E8F0),
    dpadRing = Color(0xFFEDF1F6),
    isDark = false
)

val LocalIredPalette = staticCompositionLocalOf { DarkPalette }

val AppBackground: Color @Composable @ReadOnlyComposable get() = LocalIredPalette.current.background
val AppSurface: Color @Composable @ReadOnlyComposable get() = LocalIredPalette.current.surface
val SurfaceVariant: Color @Composable @ReadOnlyComposable get() = LocalIredPalette.current.surfaceVariant
val CardBackground: Color @Composable @ReadOnlyComposable get() = LocalIredPalette.current.card
val BorderColor: Color @Composable @ReadOnlyComposable get() = LocalIredPalette.current.border
val BorderSubtle: Color @Composable @ReadOnlyComposable get() = LocalIredPalette.current.borderSubtle
val TextPrimary: Color @Composable @ReadOnlyComposable get() = LocalIredPalette.current.textPrimary
val TextSecondary: Color @Composable @ReadOnlyComposable get() = LocalIredPalette.current.textSecondary
val TextMuted: Color @Composable @ReadOnlyComposable get() = LocalIredPalette.current.textMuted
val DpadCenter: Color @Composable @ReadOnlyComposable get() = LocalIredPalette.current.dpadCenter
val DpadRing: Color @Composable @ReadOnlyComposable get() = LocalIredPalette.current.dpadRing

// Accents
val AccentRed = Color(0xFFFF453A)
val AccentGreen = Color(0xFF30D158)
val AccentBlue = Color(0xFF0A84FF)
val AccentOrange = Color(0xFFFF9F0A)
val AccentYellow = Color(0xFFFFD60A)
val AccentPurple = Color(0xFFBF5AF2)
val AccentCyan = Color(0xFF64D2FF)

val GlowBlue = Color(0x330A84FF)

// Panasonic AC Dedicated Palette
val AcLcdBackground = Color(0xFF102624)
val AcLcdBorder = Color(0xFF235550)
val AcLcdText = Color(0xFF80CBC4)
val AcPowerOn = Color(0xFF2E7D32)
val AcPowerOff = Color(0xFFC62828)

// Cherry Lights Dedicated Palette
val CherryCardBg = Color(0xFF211324)
val CherryCardBorder = Color(0xFF45244C)
val CherryHeader = Color(0xFFE2A6EC)
val CherryPatternBg = Color(0xFF27192C)
val CherryPatternBorder = Color(0xFF3F2146)
val CherryPatternText = Color(0xFFF3C4FB)

// Pre-allocated Shapes (avoid repeated allocations during recomposition)
val ShapeCircle = androidx.compose.foundation.shape.CircleShape
val Shape4 = RoundedCornerShape(4.dp)
val Shape6 = RoundedCornerShape(6.dp)
val Shape8 = RoundedCornerShape(8.dp)
val Shape10 = RoundedCornerShape(10.dp)
val Shape12 = RoundedCornerShape(12.dp)
val Shape16 = RoundedCornerShape(16.dp)
val Shape18 = RoundedCornerShape(18.dp)
val Shape20 = RoundedCornerShape(20.dp)
val Shape28 = RoundedCornerShape(28.dp)
