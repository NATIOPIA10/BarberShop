package com.natiopia.queue.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---- BRAND COLOURS (Melke Barber) -------------------------------------------------
private val Orange = Color(0xFFFF7D13)         // brand orange (#FF7D13)
private val OrangeLight = Color(0xFFFFEBDC)    // soft orange container background
private val Black = Color(0xFF0E0E0E)          // brand black (#0E0E0E)
private val OffWhite = Color(0xFFF9F9F9)       // brand off-white (#F9F9F9)
private val Gold = Color(0xFF9A6B00)           // accent: highlights, ticket cards
private val GoldLight = Color(0xFFFFEFC7)
private val Green = Color(0xFF108237)          // open / success
private val GreenLight = Color(0xFFE5F6EB)
// -----------------------------------------------------------------------------------

private val LightColors = lightColorScheme(
    primary = Orange, onPrimary = Color.White,
    primaryContainer = OrangeLight, onPrimaryContainer = Color(0xFF4A1E00),
    secondary = Gold, onSecondary = Color.White,
    secondaryContainer = GoldLight, onSecondaryContainer = Color(0xFF3A2A00),
    tertiary = Green, onTertiary = Color.White,
    tertiaryContainer = GreenLight, onTertiaryContainer = Color(0xFF00391F),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
    background = OffWhite, onBackground = Black,
    surface = Color.White, onSurface = Black,
    surfaceVariant = Color(0xFFF3F3F3), onSurfaceVariant = Color(0xFF666666),
    outline = Color(0xFF888888), outlineVariant = Color(0xFFE0E0E5),
    surfaceContainerLowest = Color.White, surfaceContainerLow = OffWhite,
    surfaceContainer = Color(0xFFF3F3F3), surfaceContainerHigh = Color(0xFFECECEC),
    surfaceContainerHighest = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Orange, onPrimary = Black,
    primaryContainer = Color(0xFF4A1E00), onPrimaryContainer = Color(0xFFFFDCC6),
    secondary = Color(0xFFE9C46A), onSecondary = Color(0xFF3A2A00),
    secondaryContainer = Color(0xFF574100), onSecondaryContainer = Color(0xFFFFEFC7),
    tertiary = Color(0xFF8FD6B5), onTertiary = Color(0xFF00391F),
    tertiaryContainer = Color(0xFF1B5239), onTertiaryContainer = Color(0xFFD2F0E1),
    error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFF9DEDC),
    background = Black, onBackground = OffWhite,
    surface = Color(0xFF181818), onSurface = OffWhite,
    surfaceVariant = Color(0xFF262626), onSurfaceVariant = Color(0xFFCCCCCC),
    outline = Color(0xFF888888), outlineVariant = Color(0xFF3C3C3C),
    surfaceContainerLowest = Black, surfaceContainerLow = Color(0xFF141414),
    surfaceContainer = Color(0xFF1E1E1E), surfaceContainerHigh = Color(0xFF262626),
    surfaceContainerHighest = Color(0xFF2C2C2C),
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun BarberShopTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
