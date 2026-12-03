package com.tomessa.miff.ui.premfin

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.tomessa.miff.data.premfin.PremFinLoad
import com.tomessa.miff.data.premfin.PremFinState
import com.tomessa.miff.domain.premfin.AffectedMiff
import com.tomessa.miff.domain.premfin.AffectedPlace
import com.tomessa.miff.domain.premfin.KeptMiff
import com.tomessa.miff.domain.premfin.PremFinExcess
import com.tomessa.miff.domain.premfin.PremFinInfo
import com.tomessa.miff.domain.premfin.PremFinPhase
import com.tomessa.miff.domain.premfin.RemovedMiff
import com.tomessa.miff.domain.subscription.SubscriptionSource
import com.tomessa.miff.domain.subscription.formatLongDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/** The screen "Ce qui sera supprimé", state by state (ticket docs/tickets/prem-fin-v2.md, section 6.2; criteria FA5, FA6, FA7). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w360dp-h800dp-xhdpi", application = android.app.Application::class)
class PremFinScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val end = 1_800_000_000_000L
    private val date = formatLongDate(end, Locale.US)
    private var stores = mutableListOf<SubscriptionSource>()
    private var resumes = 0
    private var retries = 0

    private val excess =
        PremFinExcess(
            "mA",
            listOf(RemovedMiff("mB", false), RemovedMiff("mC", true), RemovedMiff("mD", true)),
            listOf("p1", "p2", "p3"),
            listOf("p4", "z1"),
        )

    private fun info(
        phase: PremFinPhase,
        fromCache: Boolean = false,
    ) = PremFinInfo(
        phase = phase,
        excess = excess,
        kept = KeptMiff("Martin family", createdByMe = true, placeNames = listOf("Home", "School", "Work")),
        affectedMiffs =
            listOf(
                AffectedMiff("Lyon flatmates", createdByMe = false, placeCount = null, otherMembers = null),
                AffectedMiff("The gang", createdByMe = true, placeCount = 2, otherMembers = 5),
                AffectedMiff("The workshop", createdByMe = true, placeCount = 1, otherMembers = 0),
            ),
        affectedPlaces = listOf(AffectedPlace("Gym", danger = false), AffectedPlace("Station bridge", danger = true)),
        fromCache = fromCache,
    )

    private fun PremFinInfo.withMiffs(miffs: List<AffectedMiff>) =
        PremFinInfo(phase, excess, kept, miffs, affectedPlaces, fromCache)

    private fun show(state: PremFinScreenState) {
        rule.setContent {
            PremFinScreen(
                state = state,
                actions =
                    PremFinActions(
                        onBack = {},
                        onOpenStore = { stores += it },
                        onResume = { resumes++ },
                        onRetry = { retries++ },
                    ),
            )
        }
    }

    private fun ready(
        phase: PremFinPhase,
        fromCache: Boolean = false,
    ) = show(PremFinScreenState.Ready(info(phase, fromCache)))

    // The list is longer than the screen of the test: what matters is that the line is there (the list scrolls), not that it is in the first 800 dp.
    private fun see(text: String) = rule.onAllNodesWithText(text, substring = true).onFirst().assertExists()

    private fun absent(text: String) = rule.onAllNodesWithText(text, substring = true).assertCountEquals(0)

    @Test
    fun itListsExactlyWhatTheRuleDesignates() {
        ready(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        see("What will be deleted")
        see("What you keep")
        see("Martin family")
        see("Created by you")
        see("Home · School · Work")
        see("Miffs affected")
        see("Lyon flatmates")
        see("The gang")
        see("The workshop")
        see("Trusted places affected")
        see("Gym")
        see("Station bridge")
    }

    @Test
    fun aCreatedMiff_saysTheTrustedPlacesAndTheOtherMembersWhoLoseAccess() {
        ready(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        see("2 trusted places")
        see("Created by you: deleted, its 5 other members will no longer have access")
    }

    @Test
    fun aCreatedMiffAlone_saysSo() {
        ready(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        rule
            .onNode(
                hasText("The workshop") and hasText("1 trusted place") and hasText("Created by you: deleted"),
            ).assertExists()
    }

    @Test
    fun aCreatedMiffWithOneOtherMember_usesTheSingular() {
        val one = AffectedMiff("Duo", createdByMe = true, placeCount = 0, otherMembers = 1)
        show(
            PremFinScreenState.Ready(
                info(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY)).withMiffs(listOf(one)),
            ),
        )
        see("Created by you: deleted, its other member will no longer have access")
        see("0 trusted places")
    }

    @Test
    fun aJoinedMiff_hasNoNumberOfPlaces_andSaysYouLeaveIt() {
        ready(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        rule
            .onNode(
                hasText("Lyon flatmates") and hasText("Joined: you'll leave it, nothing is deleted for the others"),
            ).assertExists()
        // The line of the joined Miff carries no "N trusted places" (those places are somebody else's): only the two created Miffs do.
        val countOfPlaces =
            SemanticsMatcher("a number of trusted places") { node ->
                node.config
                    .getOrNull(
                        SemanticsProperties.Text,
                    )?.any { Regex("""^\d+ trusted places?$""").matches(it.text) } ==
                    true
            }
        rule.onAllNodes(countOfPlaces).assertCountEquals(2)
        rule.onAllNodes(hasText("Lyon flatmates") and countOfPlaces).assertCountEquals(0)
    }

    @Test
    fun aDangerZone_saysItIsPartOfMiffPlus() {
        ready(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        see("Danger zone: part of Miff+")
    }

    @Test
    fun itOffersNoChoice_noBoxToTick() {
        ready(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        rule.onAllNodes(isToggleable()).assertCountEquals(0)
    }

    @Test
    fun cancelled_introNamesTheDate_andTheButtonOpensTheStorePage_withItsHint() {
        ready(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        see("After $date, whatever goes beyond that will be deleted, starting with the most recent.")
        see("This opens your subscription page, where you can turn renewal back on.")
        rule.onNodeWithText("Stay on Miff+").performClick()
        assertEquals(listOf(SubscriptionSource.GOOGLE_PLAY), stores)
        assertEquals(0, resumes)
    }

    @Test
    fun onHold_buttonUpdatesThePayment_withNoLineOfHelp() {
        ready(PremFinPhase.PaymentHold(SubscriptionSource.GOOGLE_PLAY))
        see("Nothing changes if your payment is settled.")
        absent("This opens your subscription page")
        rule.onNodeWithText("Update my payment").performClick()
        assertEquals(listOf(SubscriptionSource.GOOGLE_PLAY), stores)
    }

    @Test
    fun ended_buttonResumesMiffPlus_throughTheOffer_neverTheStorePage() {
        ready(PremFinPhase.Ended(end, SubscriptionSource.GOOGLE_PLAY))
        see("Your Miff+ subscription has ended. From $date on")
        rule.onNodeWithText("Get Miff+ again").performClick()
        assertEquals(1, resumes)
        assertTrue(stores.isEmpty())
    }

    @Test
    fun endedWithoutDate_saysSoon() {
        ready(PremFinPhase.Ended(null, SubscriptionSource.GOOGLE_PLAY))
        see("will be deleted soon")
        see("Get Miff+ again")
    }

    @Test
    fun manualAccess_hasNoButton_butASentence() {
        ready(PremFinPhase.Ending(end, null))
        see("This access was granted by the Miff team.")
        absent("Stay on Miff+")
        absent("Get Miff+ again")
        absent("Update my payment")
    }

    @Test
    fun aNameWithNothingVisible_isReadAsSansNom_neverAnEmptyLineNorAnInventedName() {
        val unnamed =
            PremFinInfo(
                phase = PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY),
                excess = excess,
                kept = KeptMiff("", createdByMe = true, placeNames = emptyList()),
                affectedMiffs = listOf(AffectedMiff("", createdByMe = false, placeCount = null, otherMembers = null)),
                affectedPlaces = listOf(AffectedPlace("", danger = true)),
                fromCache = false,
            )
        show(PremFinScreenState.Ready(unnamed))
        rule.onAllNodesWithText("No name").assertCountEquals(3)
    }

    @Test
    fun fromTheCopyOfThePhone_saysLastKnownInformation() {
        ready(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY), fromCache = true)
        see("Last known information")
    }

    @Test
    fun fromTheServer_saysNothingAboutACopy() {
        ready(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        absent("Last known information")
    }

    @Test
    fun empty_saysNothingWillBeDeleted_withNoButton() {
        show(PremFinScreenState.Empty)
        see("Nothing will be deleted: what you have fits in the free plan.")
        absent("Stay on Miff+")
    }

    @Test
    fun unavailable_isCalm_andOffersToTryAgain() {
        show(PremFinScreenState.Unavailable)
        see("We can't read this list right now. Please try again in a moment.")
        rule.onNodeWithText("Try again", substring = true).performClick()
        assertEquals(1, retries)
    }

    @Test
    fun loading_showsNoButton_andNoList() {
        show(PremFinScreenState.Loading)
        absent("Stay on Miff+")
        absent("What you keep")
    }

    @Test
    fun theStateOfTheScreen_followsWhatTheControllerKnows() {
        val phase = PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY)
        assertEquals(PremFinScreenState.Loading, premFinScreenStateOf(PremFinState(PremFinLoad.NotLoaded)))
        assertEquals(PremFinScreenState.Loading, premFinScreenStateOf(PremFinState(PremFinLoad.Loading)))
        assertEquals(PremFinScreenState.Unavailable, premFinScreenStateOf(PremFinState(PremFinLoad.Unreadable)))
        assertEquals(PremFinScreenState.Empty, premFinScreenStateOf(PremFinState(PremFinLoad.Nothing)))
        assertTrue(premFinScreenStateOf(PremFinState(PremFinLoad.Ready(info(phase)))) is PremFinScreenState.Ready)
        val emptyList =
            PremFinInfo(
                phase,
                PremFinExcess("mA", emptyList(), emptyList(), emptyList()),
                null,
                emptyList(),
                emptyList(),
                false,
            )
        assertEquals(PremFinScreenState.Empty, premFinScreenStateOf(PremFinState(PremFinLoad.Ready(emptyList))))
    }
}
