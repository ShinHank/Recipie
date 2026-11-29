package com.example.recipie.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = ForestDark,
    onPrimary = CreamDark,
    secondary = OrangeDark,
    tertiary = ForestDark,
    background = CreamDark,
    surface = Color(0xFF25241F)
)

private val LightColorScheme = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    secondary = Orange,
    tertiary = Forest,
    background = Cream,
    surface = Color.White,
    surfaceContainerHigh = Cream,
    onBackground = Ink,
    onSurface = Ink
)

@Composable
fun RecipieTheme(
    darkTheme: Boolean = false, // the app is always cream/white, never follows system dark mode
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false, // never take colours from the wallpaper/system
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