package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.quizapp.data.model.AppColorTheme

// Use the original swatch on controls. Tint surfaces more subtly for legible text.
internal fun studyColorScheme(theme: AppColorTheme): ColorScheme {
    val accent = Color(theme.previewHex)
    val ink = Color(0xFF06090D)
    val paper = Color(0xFFF4F5F1) // Bright White 11-0601 TCX
    fun shade(weight: Float) = lerp(ink, accent, weight)
    fun tint(weight: Float) = lerp(accent, paper, weight)

    return darkColorScheme(
        primary = accent,
        surfaceTint = accent,
        onPrimary = ink,
        primaryContainer = shade(0.30f),
        onPrimaryContainer = tint(0.80f),
        secondary = tint(0.42f),
        onSecondary = ink,
        secondaryContainer = shade(0.40f),
        onSecondaryContainer = paper,
        tertiary = tint(0.62f),
        onTertiary = ink,
        tertiaryContainer = shade(0.28f),
        onTertiaryContainer = tint(0.85f),
        background = shade(0.065f),
        onBackground = paper,
        surface = shade(0.11f),
        onSurface = paper,
        surfaceVariant = shade(0.205f),
        onSurfaceVariant = lerp(shade(0.40f), paper, 0.72f),
        surfaceContainerLowest = ink,
        surfaceContainerLow = shade(0.135f),
        surfaceContainer = shade(0.17f),
        surfaceContainerHigh = shade(0.205f),
        surfaceContainerHighest = shade(0.25f),
        outline = lerp(shade(0.40f), paper, 0.40f),
        outlineVariant = shade(0.34f),
        inversePrimary = shade(0.30f),
        inverseSurface = paper,
        inverseOnSurface = ink,
        error = StatusReviewDark,
        onError = ink,
        errorContainer = lerp(ink, StatusReviewDark, 0.30f),
        onErrorContainer = lerp(StatusReviewDark, paper, 0.78f)
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    colorTheme: AppColorTheme = AppColorTheme.TURQUOISE,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = remember(colorTheme) { studyColorScheme(colorTheme) },
        typography = Typography,
        content = content
    )
}
