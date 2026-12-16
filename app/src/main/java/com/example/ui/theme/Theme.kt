package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = DeepEmerald,
    onPrimary = Color.White,
    primaryContainer = MintEmerald,
    onPrimaryContainer = DeepEmerald,
    secondary = TealAccent,
    onSecondary = Color.White,
    secondaryContainer = SoftTeal,
    onSecondaryContainer = DeepEmerald,
    tertiary = AmberWarning,
    onTertiary = InkPrimary,
    tertiaryContainer = AmberSoft,
    onTertiaryContainer = AmberText,
    error = RedDanger,
    onError = Color.White,
    errorContainer = RedSoft,
    onErrorContainer = RedText,
    background = CreamBackground,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = WarmCream,
    onSurfaceVariant = InkSecondary,
    outline = BorderSubtle,
)

private val DarkColorScheme = darkColorScheme(
    primary = BrightEmerald,
    onPrimary = DeepEmerald,
    primaryContainer = RichEmerald,
    onPrimaryContainer = MintEmerald,
    secondary = Color(0xFF2DD4BF),
    onSecondary = DeepEmerald,
    secondaryContainer = Color(0xFF115E59),
    onSecondaryContainer = SoftTeal,
    tertiary = AmberWarning,
    onTertiary = InkPrimary,
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = AmberSoft,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = RedSoft,
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
)

val DairyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DairyLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DairyTypography,
        shapes = DairyShapes,
        content = content,
    )
}
