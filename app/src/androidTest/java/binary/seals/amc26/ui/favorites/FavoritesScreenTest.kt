package binary.seals.amc26.ui.favorites

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.EventType
import binary.seals.amc26.ui.discover.EventCategory
import binary.seals.amc26.ui.theme.AMC26Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The Favoris empty states. They animate forever, so the clock is driven by hand. */
@RunWith(AndroidJUnit4::class)
class FavoritesScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private var discoverOpened = false
    private var filterPicked: EventCategory? = null

    private fun restaurant(id: String) = Event(
        id = id, title = "Resto $id", description = "", type = EventType.RESTAURANT, imageUrl = "",
        price = 0.0, startsAt = null, endsAt = null, address = "", hotmeter = null,
    )

    private fun show(state: FavoritesUiState) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            AMC26Theme {
                FavoritesScreen(
                    state = state,
                    onFilter = { filterPicked = it },
                    onRemove = {},
                    onOpen = {},
                    onClose = {},
                    onDiscover = { discoverOpened = true },
                )
            }
        }
        rule.mainClock.advanceTimeBy(1_500)
    }

    @Test
    fun noFavouritesInvitesToDiscover() {
        show(FavoritesUiState(isLoading = false))

        rule.onNodeWithText("Pas encore de coups de cœur").assertIsDisplayed()
        rule.onNodeWithText("Découvrir des événements").performClick()
        rule.mainClock.advanceTimeBy(100)
        assertTrue(discoverOpened)
    }

    @Test
    fun aFilterWithNothingInItOffersAllFavourites() {
        show(FavoritesUiState(isLoading = false, events = listOf(restaurant("a")), filter = EventCategory.MUSIQUE))

        rule.onNodeWithText("Rien dans cette catégorie").assertIsDisplayed()
        rule.onNodeWithText("Voir tous mes favoris").performClick()
        rule.mainClock.advanceTimeBy(100)
        assertEquals(EventCategory.TOUS, filterPicked)
    }

    @Test
    fun favouritesAreListed() {
        show(FavoritesUiState(isLoading = false, events = listOf(restaurant("a"), restaurant("b"))))

        rule.onNodeWithText("Resto a").assertIsDisplayed()
        rule.onNodeWithText("Resto b").assertIsDisplayed()
        rule.onNodeWithText("Pas encore de coups de cœur").assertDoesNotExist()
    }
}
