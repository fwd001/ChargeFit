package com.chargefit.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Blue80,
    onPrimary = Gray10,
    primaryContainer = Blue20,
    onPrimaryContainer = Blue80,
    secondary = Green80,
    onSecondary = Gray10,
    secondaryContainer = Green20,
    onSecondaryContainer = Green80,
    tertiary = Orange80,
    onTertiary = Gray10,
    error = Red80,
    onError = Gray10,
    background = Gray10,
    onBackground = Gray90,
    surface = Gray20,
    onSurface = Gray90
)

private val LightColorScheme = lightColorScheme(
    primary = Blue40,
    onPrimary = Gray90,
    primaryContainer = Blue80,
    onPrimaryContainer = Blue20,
    secondary = Green40,
    onSecondary = Gray90,
    secondaryContainer = Green80,
    onSecondaryContainer = Green20,
    tertiary = Orange40,
    onTertiary = Gray90,
    error = Red40,
    onError = Gray90,
    background = Gray90,
    onBackground = Gray10,
    surface = Gray80,
    onSurface = Gray10
)

@Composable
fun ChargeFitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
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
        content = content
    )
}
