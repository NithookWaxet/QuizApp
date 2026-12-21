package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.quizapp.data.model.AppColorTheme
import com.example.quizapp.data.repository.QuizRepository
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.studyColorScheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ColorThemeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun selectColorImmediatelyAndRememberAcrossRestarts() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = QuizRepository(context)
        var accent = Color.Unspecified
        compose.setContent {
            MyApplicationTheme(colorTheme = repository.colorTheme.collectAsState().value) {
                val current = MaterialTheme.colorScheme.primary
                SideEffect { accent = current }
                QuizAppNavHost(repository)
            }
        }
        compose.onNodeWithTag("settings_button").performClick()
        compose.onNodeWithTag("settings_color_theme").performScrollTo().performClick()
        compose.onNodeWithTag("theme_turquoise").assertIsSelected()
        for (theme in AppColorTheme.entries) {
            val row = compose.onNodeWithTag("theme_${theme.key}")
            row.performScrollTo().performClick()
            row.assertIsSelected()
            compose.runOnIdle { assertEquals(Color(theme.previewHex), accent) }
        }
        compose.onNodeWithTag("theme_done").performClick()
        assertEquals(AppColorTheme.PINK, QuizRepository(context).colorTheme.value)
    }

    @Test
    fun swatchesAndContrast() {
        assertEquals(AppColorTheme.TURQUOISE, AppColorTheme.fromKey("system"))
        assertEquals(AppColorTheme.TURQUOISE, AppColorTheme.fromKey("unknown"))
        for (theme in AppColorTheme.entries) {
            assertEquals(theme, AppColorTheme.fromKey(theme.key))
            val colors = studyColorScheme(theme)
            fun contrast(a: Color, b: Color): Float {
                val x = a.luminance()
                val y = b.luminance()
                return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
            }
            assertTrue(theme.name, contrast(colors.primary, colors.onPrimary) >= 4.5f)
            assertTrue(theme.name, contrast(colors.primary, colors.background) >= 4.5f)
            assertTrue(theme.name, contrast(colors.surfaceContainerHigh, colors.onSurfaceVariant) >= 4.5f)
            assertTrue(theme.name, contrast(colors.primaryContainer, colors.onPrimaryContainer) >= 4.5f)
        }
    }
}
