package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class NetRouteSemanticColors(
    val wifiAccent: Color,
    val wifiContainer: Color,
    val onWifiContainer: Color,
    val mobileAccent: Color,
    val mobileContainer: Color,
    val onMobileContainer: Color,
    val autoAccent: Color,
    val autoContainer: Color,
    val onAutoContainer: Color,
    val blockAccent: Color,
    val blockContainer: Color,
    val onBlockContainer: Color,
    val warningAccent: Color
)

private val LightSemanticColors = NetRouteSemanticColors(
    wifiAccent = SapphirePrimary,
    wifiContainer = SapphireContainerLight,
    onWifiContainer = SapphireContainerDark,
    mobileAccent = TealSecondary,
    mobileContainer = TealContainerLight,
    onMobileContainer = TealContainerDark,
    autoAccent = IndigoTertiary,
    autoContainer = IndigoContainerLight,
    onAutoContainer = IndigoContainerDark,
    blockAccent = CoralError,
    blockContainer = CoralContainerLight,
    onBlockContainer = CoralContainerDark,
    warningAccent = AmberWarning
)

private val DarkSemanticColors = NetRouteSemanticColors(
    wifiAccent = SapphireLight,
    wifiContainer = SapphireContainerDark,
    onWifiContainer = SapphireContainerLight,
    mobileAccent = TealLight,
    mobileContainer = TealContainerDark,
    onMobileContainer = TealContainerLight,
    autoAccent = IndigoLight,
    autoContainer = IndigoContainerDark,
    onAutoContainer = IndigoContainerLight,
    blockAccent = CoralLight,
    blockContainer = CoralContainerDark,
    onBlockContainer = CoralContainerLight,
    warningAccent = AmberLight
)

val LocalNetRouteColors = staticCompositionLocalOf { LightSemanticColors }

private val DarkColorScheme = darkColorScheme(
    primary = SapphireLight,
    onPrimary = MidnightNavy,
    primaryContainer = SapphireContainerDark,
    onPrimaryContainer = SapphireContainerLight,
    secondary = TealLight,
    onSecondary = MidnightNavy,
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = TealContainerLight,
    tertiary = IndigoLight,
    onTertiary = MidnightNavy,
    tertiaryContainer = IndigoContainerDark,
    onTertiaryContainer = IndigoContainerLight,
    error = CoralLight,
    onError = MidnightNavy,
    errorContainer = CoralContainerDark,
    onErrorContainer = CoralContainerLight,
    background = DeepSlate,
    onBackground = TextPrimaryDark,
    surface = SlateSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateContainerDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = SlateSurfaceDark,
    surfaceContainer = SlateContainerDark,
    surfaceContainerHigh = SlateHighDark,
    outline = OutlineDark,
    outlineVariant = SlateHighDark
)

private val LightColorScheme = lightColorScheme(
    primary = SapphirePrimary,
    onPrimary = PureWhite,
    primaryContainer = SapphireContainerLight,
    onPrimaryContainer = SapphireContainerDark,
    secondary = TealSecondary,
    onSecondary = PureWhite,
    secondaryContainer = TealContainerLight,
    onSecondaryContainer = TealContainerDark,
    tertiary = IndigoTertiary,
    onTertiary = PureWhite,
    tertiaryContainer = IndigoContainerLight,
    onTertiaryContainer = IndigoContainerDark,
    error = CoralError,
    onError = PureWhite,
    errorContainer = CoralContainerLight,
    onErrorContainer = CoralContainerDark,
    background = PorcelainIce,
    onBackground = TextPrimaryLight,
    surface = PureWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = IceSurface,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = PureWhite,
    surfaceContainer = IceSurface,
    surfaceContainerHigh = IceContainer,
    outline = OutlineLight,
    outlineVariant = IceContainer
)

val NetRouteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NetRouteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalNetRouteColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NetRouteTypography,
            shapes = NetRouteShapes,
            content = content
        )
    }
}
