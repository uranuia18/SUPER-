package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = PrussianInk,
    onPrimary = Color.White,
    primaryContainer = PrussianInkLight,
    onPrimaryContainer = OnPrussianInkLight,
    secondary = OchreAmber,
    onSecondary = Color.White,
    secondaryContainer = OchreHoney,
    onSecondaryContainer = OnOchreHoney,
    tertiary = ForestSage,
    onTertiary = Color.White,
    tertiaryContainer = SoftMint,
    onTertiaryContainer = OnSoftMint,
    error = TerracottaRed,
    onError = Color.White,
    errorContainer = SoftBlush,
    onErrorContainer = OnSoftBlush,
    background = Parchment,
    onBackground = InkText,
    surface = Parchment,
    onSurface = InkText,
    surfaceVariant = SoftCream,
    onSurfaceVariant = MutedInk,
    surfaceContainerLowest = PaperWhite,
    surfaceContainerLow = Color(0xFFF7F3EC),
    surfaceContainer = SoftCream,
    surfaceContainerHigh = Sandstone,
    surfaceContainerHighest = Color(0xFFE1D8CA),
    outline = WarmOutline,
    outlineVariant = WarmOutlineStrong
)

private val DarkColorScheme = darkColorScheme(
    primary = SkySlate,
    onPrimary = OnSkySlate,
    primaryContainer = SkySlateContainer,
    onPrimaryContainer = Color(0xFFD0EAF7),
    secondary = BrightOchre,
    onSecondary = OnBrightOchre,
    secondaryContainer = BrightOchreContainer,
    onSecondaryContainer = Color(0xFFFCE3BA),
    tertiary = FreshSage,
    onTertiary = OnFreshSage,
    tertiaryContainer = FreshSageContainer,
    onTertiaryContainer = Color(0xFFC9F2DE),
    error = SoftCoral,
    onError = OnSoftCoral,
    errorContainer = SoftCoralContainer,
    onErrorContainer = Color(0xFFFAD3CF),
    background = DarkDesk,
    onBackground = WarmOffWhite,
    surface = DarkDesk,
    onSurface = WarmOffWhite,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkMutedText,
    surfaceContainerLowest = Color(0xFF0E1216),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceHigh,
    surfaceContainerHigh = DarkSurfaceHighest,
    surfaceContainerHighest = Color(0xFF36424E),
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DeutschWerkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography(isArabic),
            shapes = AppShapes,
            content = content
        )
    }
}
