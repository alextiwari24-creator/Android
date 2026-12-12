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

private val CloudDroidDarkScheme = darkColorScheme(
    primary = AndroidMint,
    onPrimary = OnAndroidMint,
    primaryContainer = AndroidMintContainer,
    onPrimaryContainer = OnAndroidMintContainer,
    secondary = CloudCyan,
    onSecondary = OnCloudCyan,
    secondaryContainer = CloudCyanContainer,
    onSecondaryContainer = OnCloudCyanContainer,
    tertiary = AmberVolt,
    onTertiary = Color(0xFF281900),
    tertiaryContainer = AmberVoltContainer,
    onTertiaryContainer = OnAmberVoltContainer,
    error = ErrorCoral,
    onError = OnErrorCoral,
    errorContainer = ErrorCoralContainer,
    onErrorContainer = OnErrorCoralContainer,
    background = ObsidianBg,
    onBackground = IceWhite,
    surface = CarbonSurface,
    onSurface = IceWhite,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = CoolMutedText,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = Color(0xFF0F1520),
    surfaceContainer = CarbonSurface,
    surfaceContainerHigh = SlateSurfaceVariant,
    surfaceContainerHighest = ElevatedSlate,
    outline = OutlineSlate,
    outlineVariant = OutlineSubtle
)

private val CloudDroidLightScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = Color(0xFF042B16),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = Color(0xFF04273E),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMutedInk,
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
)

val CloudDroidShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CloudDroidTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> CloudDroidDarkScheme
        else -> CloudDroidLightScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CloudDroidTypography,
        shapes = CloudDroidShapes,
        content = content
    )
}
