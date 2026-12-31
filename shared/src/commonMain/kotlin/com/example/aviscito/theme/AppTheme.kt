package com.example.aviscito.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val light = lightColorScheme(
    primary = Color(0xFF57418D),
    primaryContainer = Color(0xFFEEE8FA),
    onPrimaryContainer = Color(0xFF2F214C),
    secondary = Color(0xFF555762),
    secondaryContainer = Color(0xFFDFEFE7),
    onSecondaryContainer = Color(0xFF245741),
    background = Color(0xFFFAFAFC),
    onBackground = Color(0xFF22232B),
    surface = Color(0xFFFAFAFC),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F5F8),
    surfaceContainer = Color(0xFFF0F0F4),
    surfaceContainerHigh = Color(0xFFECECF2),
    surfaceContainerHighest = Color(0xFFE5E5ED),
    onSurface = Color(0xFF22232B),
    onSurfaceVariant = Color(0xFF595B69),
    surfaceVariant = Color(0xFFECECF2),
    outline = Color(0xFF777986),
    outlineVariant = Color(0xFFDCDDE5),
)

private val dark = darkColorScheme(
    primary = Color(0xFFC4ACFF),
    onPrimary = Color(0xFF2C1D4D),
    primaryContainer = Color(0xFF332947),
    onPrimaryContainer = Color(0xFFF0E6FF),
    secondary = Color(0xFFBDBECB),
    secondaryContainer = Color(0xFF213D32),
    onSecondaryContainer = Color(0xFFABDEC3),
    background = Color(0xFF1D1E25),
    onBackground = Color(0xFFEDEDF4),
    surface = Color(0xFF1D1E25),
    surfaceContainerLowest = Color(0xFF21222A),
    surfaceContainerLow = Color(0xFF191A20),
    surfaceContainer = Color(0xFF25262E),
    surfaceContainerHigh = Color(0xFF2A2B35),
    surfaceContainerHighest = Color(0xFF323440),
    onSurface = Color(0xFFEDEDF4),
    onSurfaceVariant = Color(0xFFB8BAC8),
    surfaceVariant = Color(0xFF323440),
    outline = Color(0xFF838696),
    outlineVariant = Color(0xFF373945),
)

private val baseType = Typography()
private val AviscitoTypography = Typography(
    headlineLarge = baseType.headlineLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold),
    headlineMedium = baseType.headlineMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold),
    titleLarge = baseType.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = baseType.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = baseType.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) dark else light,
        typography = AviscitoTypography,
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
        ),
        content = content,
    )
}
