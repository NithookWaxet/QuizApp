package com.example

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.quizapp.data.repository.QuizRepository
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TutorVisibilityTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun hideAndRestoreTutor() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = QuizRepository(context)
        compose.setContent { QuizAppNavHost(repository) }
        val banner = compose.onNodeWithTag("home_ai_tutor_banner")
        val toggle = compose.onNodeWithTag("settings_show_tutor")
        banner.assertExists()
        compose.onNodeWithTag("settings_button").performClick()
        toggle.assertIsOn().performClick()
        toggle.assertIsOff()
        compose.onNodeWithTag("settings_back_button").performClick()
        banner.assertDoesNotExist()
        assertFalse(QuizRepository(context).showTutor.value)
        compose.onNodeWithTag("settings_button").performClick()
        toggle.performClick()
        compose.onNodeWithTag("settings_back_button").performClick()
        banner.assertExists()
    }
}
