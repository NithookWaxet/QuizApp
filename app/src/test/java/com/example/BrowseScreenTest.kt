package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.quizapp.data.model.Flashcard
import com.example.quizapp.data.model.StudyModule
import com.example.quizapp.ui.screens.BrowseScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BrowseScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun revealResumeAndRestart() {
        val module = StudyModule(
            id = "browse_test", title = "Test", description = "", category = "",
            cards = (1..10).map { Flashcard("$it", "browse_test", "Word $it", "Answer $it") }
        )
        val visible = mutableStateOf(true)
        compose.setContent {
            if (visible.value) BrowseScreen(module) { visible.value = false }
        }
        compose.onNodeWithText("Word 1").assertExists()
        compose.onNodeWithTag("flashcard_container").performClick()
        compose.onNodeWithText("Answer 1").assertExists()
        compose.onNodeWithText("Далее").performClick()
        compose.onNodeWithText("Word 2").assertExists()
        fun reopen() {
            compose.runOnIdle { visible.value = false }
            compose.runOnIdle { visible.value = true }
        }
        reopen()
        compose.onNodeWithText("Продолжить").performClick()
        compose.onNodeWithText("Word 2").assertExists()
        reopen()
        compose.onNodeWithText("Начать заново").performClick()
        compose.onNodeWithText("Word 1").assertExists()
    }
}
