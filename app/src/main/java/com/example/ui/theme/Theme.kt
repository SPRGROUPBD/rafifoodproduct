package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val Win98ColorScheme =
  lightColorScheme(
    primary = Win98Navy,
    onPrimary = Win98White,
    primaryContainer = Win98ActiveBlue,
    onPrimaryContainer = Win98White,
    secondary = Win98Teal,
    onSecondary = Win98White,
    secondaryContainer = Win98Light,
    onSecondaryContainer = Win98Black,
    tertiary = Win98DarkGray,
    onTertiary = Win98White,
    background = Win98Teal,
    onBackground = Win98Black,
    surface = Win98Silver,
    onSurface = Win98Black,
    surfaceVariant = Win98Light,
    onSurfaceVariant = Win98Black,
    outline = Win98DarkGray,
    outlineVariant = Win98Black,
    error = Win98Danger,
    onError = Win98White,
  )

private val Win98Shapes =
  Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp),
  )

@Composable
fun RafiFoodWin98Theme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = Win98ColorScheme,
    typography = Typography,
    shapes = Win98Shapes,
    content = content,
  )
}
