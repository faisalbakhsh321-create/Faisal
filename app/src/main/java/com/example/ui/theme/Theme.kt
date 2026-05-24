package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CosmicColorScheme = darkColorScheme(
    primary = AmethystPrimary,
    secondary = AstralSecondary,
    tertiary = ZenithTertiary,
    background = DeepSpaceBg,
    surface = StellarCardBg,
    onBackground = CosmicWhite,
    onSurface = CosmicWhite,
    onPrimary = DeepSpaceBg,
    onSecondary = DeepSpaceBg,
    onTertiary = DeepSpaceBg,
    secondaryContainer = Color(0x1AF59E0B), // Subtle amber highlight gold
    primaryContainer = Color(0x1E818CF8)    // Subtle indigo highlight purple
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // We enforce our premium dark style for mystical cohesion!
    dynamicColor: Boolean = false, // Enforce brand identity, do not override with system colors
    content: @Composable () -> Unit,
) {
    // We enforce CosmicColorScheme for a premium cosmic reading atmosphere
    MaterialTheme(
        colorScheme = CosmicColorScheme,
        typography = Typography,
        content = content
    )
}
