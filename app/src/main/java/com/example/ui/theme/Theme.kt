package com.example.ui.theme

import android.os.Build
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

private val DarkColorScheme = darkColorScheme(
    primary = JadePrimaryDark,
    onPrimary = ObsidianOnPrimaryDark,
    primaryContainer = ForestContainerDark,
    onPrimaryContainer = MintOnContainerDark,
    secondary = GoldSecondaryDark,
    onSecondary = EspressoOnSecondaryDark,
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = CreamGoldOnContainerDark,
    tertiary = SeafoamTertiaryDark,
    onTertiary = DeepTealOnTertiaryDark,
    tertiaryContainer = TealContainerDark,
    onTertiaryContainer = LightTealOnContainerDark,
    background = ObsidianForestBackground,
    onBackground = IvoryOnBackgroundDark,
    surface = EmeraldSurfaceDark,
    onSurface = IvoryOnBackgroundDark,
    surfaceVariant = ElevatedCardSurfaceDark,
    onSurfaceVariant = SageMutedOnSurfaceDark,
    outline = ForestOutlineDark,
    outlineVariant = HairlineOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = IvoryOnPrimary,
    primaryContainer = MintSageContainer,
    onPrimaryContainer = DeepPineOnContainer,
    secondary = BrassSecondary,
    onSecondary = WhiteOnSecondary,
    secondaryContainer = ParchmentGoldContainer,
    onSecondaryContainer = BronzeOnContainer,
    tertiary = SlateTealTertiary,
    onTertiary = WhiteOnTertiary,
    tertiaryContainer = MistTealContainer,
    onTertiaryContainer = DeepTealOnContainer,
    background = AlabasterBackground,
    onBackground = CharcoalOnBackground,
    surface = PureCardSurface,
    onSurface = CharcoalOnBackground,
    surfaceTint = Color.Transparent,
    surfaceVariant = WarmStoneSurfaceVariant,
    onSurfaceVariant = MutedSageOnSurfaceVariant,
    outline = StoneOutline,
    outlineVariant = SubtleHairlineOutline
)

val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PfpAgentTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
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
