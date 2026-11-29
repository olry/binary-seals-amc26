package binary.seals.amc26.ui.discover

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import binary.seals.amc26.ui.theme.AMC26Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Drives the real Discover card stack with real touch gestures. Only the front card is reachable by text. */
@RunWith(AndroidJUnit4::class)
class CardStackTest {
    @get:Rule
    val rule = createComposeRule()

    /** Every swipe the screen reported: event id to liked. */
    private val swiped = mutableListOf<Pair<String, Boolean>>()
    private var openedTab: MainTab? = null
    private var pickedCategory: EventCategory? = null

    private fun card(i: Int) = EventCardUi(
        id = "e$i", title = "Event $i", tags = emptyList(),
        dayNumber = "21", monthShort = "NOV.", dateLabel = "Toujours ouvert", locationLabel = "Adresse $i",
    )

    /** Shows [count] cards, behaving like the real ViewModel: a swipe removes the card, undo puts it back on top. */
    private fun show(count: Int = 5, category: EventCategory = EventCategory.TOUS) {
        rule.setContent {
            var events by remember { mutableStateOf((1..count).map(::card)) }
            val history = remember { mutableStateListOf<EventCardUi>() }
            AMC26Theme {
                DiscoverScreen(
                    uiState = DiscoverUiState(
                        events = events, canGoBack = history.isNotEmpty(), playDealIn = false, selectedCategory = category,
                    ),
                    onSelectCategory = { pickedCategory = it },
                    onSwipeLeft = { e -> swiped += e.id to false; history += e; events = events - e },
                    onSwipeRight = { e -> swiped += e.id to true; history += e; events = events - e },
                    onPreviousCard = { history.removeLastOrNull()?.let { events = listOf(it) + events } },
                    onSelectTab = { openedTab = it },
                )
            }
        }
    }

    private fun front(i: Int) = rule.onNodeWithText("Event $i")

    @Test
    fun fastSwipeRightRemovesOnlyTheFrontCard() {
        show()
        front(1).performTouchInput { swipeRight() }
        rule.waitForIdle()

        assertEquals(listOf("e1" to true), swiped)
        front(1).assertDoesNotExist()
        front(2).assertIsDisplayed()
    }

    @Test
    fun fastSwipeLeftPasses() {
        show()
        front(1).performTouchInput { swipeLeft() }
        rule.waitForIdle()

        assertEquals(listOf("e1" to false), swiped)
        front(2).assertIsDisplayed()
    }

    @Test
    fun shortSlowDragBouncesBackAndSwipesNothing() {
        show()
        front(1).performTouchInput { swipe(center, center + Offset(80f, 0f), durationMillis = 800) }
        rule.waitForIdle()

        assertEquals(emptyList<Pair<String, Boolean>>(), swiped)
        front(1).assertIsDisplayed()
    }

    @Test
    fun threeSwipesInARowRemoveExactlyThreeCardsInOrder() {
        show()
        front(1).performTouchInput { swipeRight(durationMillis = 120) }
        front(2).performTouchInput { swipeLeft(durationMillis = 120) }
        front(3).performTouchInput { swipeRight(durationMillis = 120) }
        rule.waitForIdle()

        assertEquals(listOf("e1" to true, "e2" to false, "e3" to true), swiped)
        front(4).assertIsDisplayed()
    }

    @Test
    fun nextCardIsSwipeableRightAfterARelease() {
        show()
        rule.mainClock.autoAdvance = false

        front(1).performTouchInput { swipeRight(durationMillis = 100) }
        rule.mainClock.advanceTimeBy(100) // card 1 is still flying off (its flight takes 220 ms)
        front(2).assertExists() // ...but card 2 is already the live front card
        front(2).performTouchInput { swipeLeft(durationMillis = 100) }
        rule.mainClock.advanceTimeBy(100)
        front(3).assertExists()

        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(listOf("e1" to true, "e2" to false), swiped)
    }

    @Test
    fun undoBringsTheCardBackToTheFront() {
        show()
        front(1).performTouchInput { swipeLeft() }
        rule.waitForIdle()

        rule.onAllNodesWithContentDescription("Carte précédente").onFirst().performClick()
        rule.waitForIdle()

        front(1).assertIsDisplayed()
        front(2).assertDoesNotExist() // back behind the front card again: not reachable
    }

    @Test
    fun openingAndClosingDetailsRepeatedlyDoesNotCrash() {
        show()
        repeat(4) {
            front(1).performClick() // open
            rule.waitForIdle()
            front(1).performClick() // close: the spring overshoots below 0 here
            rule.waitForIdle()
        }

        front(1).assertIsDisplayed()
        assertEquals(emptyList<Pair<String, Boolean>>(), swiped)
    }

    // The empty state animates forever, so these tests drive the clock by hand instead of waiting for idle.

    @Test
    fun emptyStateAppearsAfterTheLastSwipeAndOpensFavorites() {
        show(count = 1)
        rule.mainClock.autoAdvance = false
        front(1).performTouchInput { swipeRight(durationMillis = 100) }
        rule.mainClock.advanceTimeBy(1_500)

        rule.onNodeWithText("Tu as tout vu !").assertIsDisplayed()
        rule.onNodeWithText("Voir mes favoris").performClick()
        rule.mainClock.advanceTimeBy(100)
        assertEquals(MainTab.FAVORIS, openedTab)
    }

    @Test
    fun anEmptyCategoryOffersToShowAllEvents() {
        show(count = 0, category = EventCategory.SPORT)
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(1_500)

        rule.onNodeWithText("Rien de plus ici").assertIsDisplayed()
        rule.onNodeWithText("Voir tous les événements").performClick()
        rule.mainClock.advanceTimeBy(100)
        assertEquals(EventCategory.TOUS, pickedCategory)
    }

    @Test
    fun noEmptyStateWhileCardsRemain() {
        show(count = 2)
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(1_500)

        rule.onNodeWithText("Tu as tout vu !").assertDoesNotExist()
    }

    @Test
    fun theStackRunsOutCleanly() {
        show(count = 2)
        rule.mainClock.autoAdvance = false
        front(1).performTouchInput { swipeRight(durationMillis = 100) }
        rule.mainClock.advanceTimeBy(300)
        front(2).performTouchInput { swipeRight(durationMillis = 100) }
        rule.mainClock.advanceTimeBy(1_000)

        assertEquals(listOf("e1" to true, "e2" to true), swiped)
        front(1).assertDoesNotExist()
        front(2).assertDoesNotExist()
    }
}
