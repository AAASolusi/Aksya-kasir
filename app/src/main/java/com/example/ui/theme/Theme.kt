package com.example.ui.theme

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

private val DarkColorScheme =
  darkColorScheme(
    primary = PurpleDark80,
    secondary = PurpleGrey80,
    tertiary = Pink80,
    background = PurpleOnBackground,
    surface = Color(0xFF25232A),
    onBackground = PurpleBackground,
    onSurface = PurpleBackground
  )

private val LightColorScheme =
  lightColorScheme(
    primary = PurplePrimary,
    secondary = PurpleSecondary,
    tertiary = PurpleTertiary,
    background = PurpleBackground,
    surface = PurpleSurface,
    onPrimary = Color.White,
    onSecondary = PurplePrimary,
    onBackground = PurpleOnBackground,
    onSurface = PurpleOnBackground
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = false,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = LightColorScheme
  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
