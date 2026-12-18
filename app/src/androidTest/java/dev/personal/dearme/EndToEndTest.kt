package dev.personal.dearme

import android.Manifest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import dev.personal.dearme.data.FocusState
import dev.personal.dearme.data.Settings
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Walks through the whole app like a user: onboarding → habits → journal → focus → explore → stats → settings. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class EndToEndTest {
    @get:Rule val permission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
    @get:Rule val rule = createEmptyComposeRule()

    @Before fun resetApp() {
        val g = ApplicationProvider.getApplicationContext<DearMeApp>().graph
        runBlocking { g.repository.eraseAll() }
        g.prefs.update { Settings() }
        g.prefs.setFocus(FocusState())
    }

    private fun ComposeTestRule.waitFor(matcher: androidx.compose.ui.test.SemanticsMatcher, timeout: Long = 8_000) =
        waitUntilAtLeastOneExists(matcher, timeout)

    private fun ComposeTestRule.todayItem(desc: String): SemanticsNodeInteraction {
        onNodeWithTag("todayList").performScrollToNode(hasContentDescription(desc))
        return onNodeWithContentDescription(desc)
    }

    private fun ComposeTestRule.todayText(text: String): SemanticsNodeInteraction {
        onNodeWithTag("todayList").performScrollToNode(hasText(text, substring = true))
        return onNodeWithText(text, substring = true)
    }

    @Test fun fullJourney() {
        ActivityScenario.launch(MainActivity::class.java).use {
            with(rule) {
                // --- Onboarding ---
                waitFor(hasTestTag("onboardNext"))
                onNodeWithText("Dear Me").assertExists()
                onNodeWithTag("onboardNext").performClick()
                onNodeWithTag("onboardName").performTextInput("Alex")
                onNodeWithTag("onboardNext").performClick()
                waitFor(hasTestTag("quiz_home")); onNodeWithTag("quiz_home").performClick(); onNodeWithTag("onboardNext").performClick()
                waitFor(hasTestTag("quiz_morning")); onNodeWithTag("quiz_morning").performClick(); onNodeWithTag("onboardNext").performClick()
                waitFor(hasTestTag("quiz_few")); onNodeWithTag("quiz_few").performClick(); onNodeWithTag("onboardNext").performClick()
                waitFor(hasTestTag("rec_perfect-morning"))
                waitFor(hasText("Add 1 routine"))
                onNodeWithTag("onboardNext").performClick()
                waitFor(hasText("Allow notifications"))
                onNodeWithTag("onboardNext").performClick()

                // --- Today with routine habits ---
                waitFor(hasTestTag("todayList"))
                waitFor(hasContentDescription("Complete Make bed"))
                onNodeWithText("Alex", substring = true).assertExists()
                todayText("0 of 5 completed").assertExists()
                todayItem("Complete Make bed").performClick()
                waitFor(hasContentDescription("Mark Make bed not done"))
                todayText("1 of 5 completed").assertExists()

                // --- Validation: empty name ---
                onNodeWithTag("addHabitFab").performClick()
                waitFor(hasTestTag("customHabit")); onNodeWithTag("customHabit").performClick()
                waitFor(hasTestTag("saveHabit")); onNodeWithTag("saveHabit").performClick()
                waitFor(hasText("Give your habit a name"))
                onNodeWithContentDescription("Back").performClick()
                onNodeWithContentDescription("Back").performClick()

                // --- Custom habit with time of day + subtask ---
                waitFor(hasTestTag("addHabitFab")); onNodeWithTag("addHabitFab").performClick()
                waitFor(hasTestTag("ideaSearch")); onNodeWithTag("ideaSearch").performTextInput("Evening walk")
                onNodeWithTag("customHabit").performClick()
                waitFor(hasTestTag("habitName"))
                onNodeWithText("🌙 Evening").performScrollTo().performClick()
                onNodeWithTag("subtaskField").performScrollTo().performTextInput("Shoes on")
                onNodeWithContentDescription("Add subtask").performScrollTo().performClick()
                waitFor(hasText("•  Shoes on"))
                onNodeWithTag("saveHabit").performClick()
                waitFor(hasTestTag("todayList"))
                todayItem("Complete Evening walk").assertExists()

                // --- Habit from the idea list with a count goal ---
                onNodeWithTag("addHabitFab").performClick()
                waitFor(hasTestTag("ideaSearch")); onNodeWithTag("ideaSearch").performTextInput("Drink water")
                onNodeWithText("💧 Drink water").performClick()
                waitFor(hasTestTag("saveHabit")); onNodeWithTag("saveHabit").performClick()
                waitFor(hasTestTag("todayList"))
                todayItem("Complete Drink water").performClick()
                waitFor(hasText("1/8 glasses", substring = true))

                // --- Edit via menu ---
                todayItem("More options for Make bed").performClick()
                onNodeWithText("Edit").performClick()
                waitFor(hasTestTag("habitName"))
                waitFor(hasText("Make bed"))
                onNodeWithTag("habitName").performTextReplacement("Make bed neatly")
                onNodeWithTag("saveHabit").performClick()
                waitFor(hasContentDescription("Mark Make bed neatly not done"))

                // --- Skip ---
                todayItem("More options for Plan my day").performClick()
                onNodeWithText("Skip today").performClick()
                waitFor(hasText("Skipped", substring = true))

                // --- Habit stats ---
                todayItem("More options for Make bed neatly").performClick()
                onNodeWithText("Progress & streak").performClick()
                waitFor(hasTestTag("currentStreak"))
                onNodeWithTag("currentStreak").assert(hasAnyDescendant(hasText("1")))
                onNodeWithTag("totalCompleted").assert(hasAnyDescendant(hasText("1")))
                onNodeWithContentDescription("Back").performClick()

                // --- Mood from Today + journal ---
                waitFor(hasTestTag("todayList"))
                todayItem("Mood Great").performClick()
                waitFor(hasTestTag("journalText"))
                onNodeWithText("😊 Happy").performScrollTo().performClick()
                onNodeWithText("🏃 Exercise").performScrollTo().performClick()
                onNodeWithTag("journalText").performScrollTo().performTextInput("A really good day")
                onNodeWithTag("saveJournal").performClick()
                waitFor(hasTestTag("todayList"))
                todayText("Today's mood: Great").assertExists()
                onNodeWithTag("tab_journal").performClick()
                waitFor(hasTestTag("journalList"))
                waitFor(hasText("A really good day", substring = true))

                // --- Focus timer ---
                onNodeWithTag("tab_focus").performClick()
                waitFor(hasTestTag("focusStart"))
                onNodeWithTag("focusTime").assert(hasText("25:00"))
                // The tick loop uses delay(); the test clock would spin it forever, so drive it by hand.
                mainClock.autoAdvance = false
                onNodeWithTag("focusStart").performClick()
                Thread.sleep(2200)
                mainClock.advanceTimeBy(300)
                onNodeWithTag("focusTime").assert(!hasText("25:00"))
                onNodeWithTag("focusStart").performClick() // pause
                mainClock.advanceTimeBy(300)
                mainClock.autoAdvance = true
                waitFor(hasText("Paused"))
                onNodeWithContentDescription("Reset timer").performClick()
                waitFor(hasText("25:00"))

                // --- Explore: add a routine ---
                onNodeWithTag("tab_explore").performClick()
                waitFor(hasTestTag("exploreGrid"))
                onNodeWithTag("exploreGrid").performScrollToNode(hasTestTag("routine_hydration"))
                onNodeWithTag("routine_hydration").performClick()
                waitFor(hasTestTag("addRoutine")); onNodeWithTag("addRoutine").performClick()
                waitFor(hasTestTag("todayList"))
                todayItem("Complete Water before coffee").assertExists()

                // --- Progress ---
                onNodeWithTag("tab_stats").performClick()
                waitFor(hasTestTag("statsScreen"))
                onNodeWithText("Achievements").performScrollTo().assertExists()
                onNodeWithText("First step").performScrollTo().assertExists()

                // --- Settings: rename ---
                onNodeWithTag("tab_today").performClick()
                waitFor(hasTestTag("todayList"))
                todayItem("Settings").performClick()
                waitFor(hasTestTag("settingsName"))
                onNodeWithTag("settingsName").performTextReplacement("Sam")
                onNodeWithContentDescription("Back").performClick()
                waitFor(hasText("Sam", substring = true))
            }
        }
    }
}
