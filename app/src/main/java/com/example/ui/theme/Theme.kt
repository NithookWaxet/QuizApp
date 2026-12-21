package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.quizapp.data.model.AppColorTheme

private val TurquoiseScheme = darkColorScheme(
    primary = AppPrimaryTurquoise,
    surfaceTint = AppPrimaryTurquoise,
    inversePrimary = AppPrimaryContainerTurquoise,
    inverseSurface = AppTextPrimary,
    inverseOnSurface = AppSurfaceDark,
    onPrimary = AppOnPrimaryTurquoise,
    primaryContainer = AppPrimaryContainerTurquoise,
    onPrimaryContainer = AppOnPrimaryContainerTurquoise,
    secondary = AppSecondaryTurquoise,
    onSecondary = AppOnPrimaryTurquoise,
    secondaryContainer = AppSecondaryContainerTurquoise,
    onSecondaryContainer = AppOnSecondaryContainerTurquoise,
    tertiary = Color(0xFFA1EAE0),
    onTertiary = AppOnPrimaryTurquoise,
    tertiaryContainer = AppPrimaryContainerTurquoise,
    onTertiaryContainer = AppOnPrimaryContainerTurquoise,
    background = AppBackgroundDark,
    onBackground = AppTextPrimary,
    surface = AppSurfaceDark,
    onSurface = AppTextPrimary,
    surfaceVariant = AppSurfaceContainerHighDark,
    onSurfaceVariant = AppTextSecondary,
    surfaceContainerLowest = AppBackgroundDark,
    surfaceContainerLow = AppSurfaceContainerLowDark,
    surfaceContainer = AppSurfaceContainerDark,
    surfaceContainerHigh = AppSurfaceContainerHighDark,
    surfaceContainerHighest = AppSurfaceContainerHighestDark,
    outline = AppOutlineDark,
    outlineVariant = AppOutlineVariantDark
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    colorTheme: AppColorTheme = AppColorTheme.SYSTEM,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TurquoiseScheme,
        typography = Typography,
        content = content
    )
}
