package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = MarketEmerald,
    onPrimary = Color.White,
    primaryContainer = MarketEmeraldContainer,
    onPrimaryContainer = MarketOnEmeraldContainer,
    secondary = Terracotta,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = Saffron,
    onTertiary = Color.White,
    tertiaryContainer = SaffronContainer,
    onTertiaryContainer = OnSaffronContainer,
    background = WarmIvory,
    onBackground = InkDark,
    surface = WarmIvory,
    onSurface = InkDark,
    surfaceVariant = WarmSurfaceLow,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = WarmSurfaceCard,
    surfaceContainerLow = WarmSurfaceLow,
    surfaceContainer = WarmSurfaceLow,
    surfaceContainerHigh = WarmSurfaceHigh,
    outline = WarmOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldLight,
    onPrimary = Color(0xFF003829),
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = MarketEmeraldContainer,
    secondary = TerracottaLight,
    onSecondary = Color(0xFF5A1D0A),
    secondaryContainer = TerracottaDarkContainer,
    onSecondaryContainer = TerracottaContainer,
    tertiary = SaffronLight,
    onTertiary = Color(0xFF3F2800),
    background = ForestBackground,
    onBackground = CreamText,
    surface = ForestSurface,
    onSurface = CreamText,
    surfaceVariant = ForestSurfaceHigh,
    onSurfaceVariant = CreamMuted,
    surfaceContainerLowest = ForestSurface,
    surfaceContainerLow = ForestSurface,
    surfaceContainer = ForestSurfaceHigh,
    surfaceContainerHigh = Color(0xFF2B3B34),
    outline = ForestOutline
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CompraListaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
