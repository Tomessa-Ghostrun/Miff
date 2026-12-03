package com.tomessa.miff.domain.subscription

import com.tomessa.miff.testsupport.I18nResources
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The visibility rule of the Miff+ banner of the Settings, state by state (ticket reglages-banniere-miff-plus.md, section 5 table; criteria SB1 to SB7, SB9, SB14, SB21).
 * The rule is a pure function: no platform, no storage, no read.
 */
class MiffPlusBannerRulesTest {
    private fun store(
        state: StoreState,
        source: SubscriptionSource = SubscriptionSource.GOOGLE_PLAY,
    ) = SubscriptionStatus.Store(source, state, SubscriptionPlan.YEARLY, expiresAtMillis = 1_000L, test = false)

    private fun situation(
        premium: Boolean?,
        purchaseOn: Boolean,
        status: SubscriptionStatus? = null,
        fullSettings: Boolean = true,
        watch: Boolean = false,
    ) = MiffPlusBannerSituation(fullSettings, premium, purchaseOn, status, watch)

    private fun variant(s: MiffPlusBannerSituation) = MiffPlusBannerRules.variantFor(s)

    // ---- visible (SB1, SB4) -------------------------------------------------------------------------------------------------------------

    @Test
    fun aFreeAccountWithAConfirmedPlan_seesTheComingSoonVariant_whenThePurchaseIsOff() {
        assertEquals(MiffPlusBannerVariant.COMING_SOON, variant(situation(premium = false, purchaseOn = false)))
    }

    @Test
    fun aFreeAccountWithAConfirmedPlan_seesTheDiscoverVariant_whenThePurchaseIsOnAndTheStatusIsFree() {
        assertEquals(
            MiffPlusBannerVariant.DISCOVER,
            variant(situation(premium = false, purchaseOn = true, status = SubscriptionStatus.Free)),
        )
    }

    @Test
    fun anExpiredSubscription_seesTheBanner() {
        assertEquals(
            MiffPlusBannerVariant.DISCOVER,
            variant(situation(premium = false, purchaseOn = true, status = store(StoreState.EXPIRED))),
        )
    }

    @Test
    fun aManualGrantThatIsOver_isAFreeAccount_andSeesTheBanner() {
        // interpretSubscription turns an over manual access into Free: the same visible case as an account that never had Miff+.
        val over = interpretSubscription(EntitlementDocument(true, 10L, ENTITLEMENT_SOURCE_MANUAL), nowMillis = 20L)
        assertEquals(SubscriptionStatus.Free, over)
        assertEquals(
            MiffPlusBannerVariant.DISCOVER,
            variant(situation(premium = false, purchaseOn = true, status = over)),
        )
        assertEquals(MiffPlusBannerVariant.COMING_SOON, variant(situation(premium = false, purchaseOn = false)))
    }

    @Test
    fun aPendingPurchase_hasNoRight_soTheBannerStaysAndTheOfferSaysItIsBeingChecked() {
        // A deferred payment writes nothing to entitlements: the account reads as free. The offer, not the banner, says "Ton paiement est en cours de validation".
        assertEquals(
            MiffPlusBannerVariant.DISCOVER,
            variant(situation(premium = false, purchaseOn = true, status = SubscriptionStatus.Free)),
        )
    }

    // ---- never (SB2) ---------------------------------------------------------------------------------------------------------------------

    @Test
    fun neverWhenMiffPlusIsOn_whateverTheSource_andWhateverThePurchaseSwitch() {
        // Trial, active, canceled but not expired, grace, manual, other store: the list of Miffs says "premium" for every one of them.
        listOf(false, true).forEach { purchaseOn ->
            assertNull(variant(situation(premium = true, purchaseOn = purchaseOn, status = null)))
            listOf(StoreState.TRIAL, StoreState.ACTIVE, StoreState.CANCELED, StoreState.GRACE).forEach { state ->
                assertNull(variant(situation(premium = true, purchaseOn = purchaseOn, status = store(state))))
            }
            assertNull(
                variant(situation(premium = true, purchaseOn = purchaseOn, status = SubscriptionStatus.Manual(1_000L))),
            )
            assertNull(
                variant(
                    situation(
                        premium = true,
                        purchaseOn = purchaseOn,
                        status = store(StoreState.ACTIVE, SubscriptionSource.APP_STORE),
                    ),
                ),
            )
        }
    }

    @Test
    fun neverWhenTheStatusSaysThereIsARight_evenIfTheListStillSaysFree() {
        // A race right after a purchase: the list is put right at once, but the status read before it may be stale in the other direction; a right always wins.
        listOf(StoreState.TRIAL, StoreState.ACTIVE, StoreState.CANCELED, StoreState.GRACE).forEach { state ->
            assertNull(variant(situation(premium = false, purchaseOn = true, status = store(state))))
        }
        assertNull(variant(situation(premium = false, purchaseOn = true, status = SubscriptionStatus.Manual(1_000L))))
    }

    // ---- never while unknown (SB3) -------------------------------------------------------------------------------------------------------

    @Test
    fun neverWhileThePlanIsNotConfirmed_loadingFailedOrOnlyFromTheCache() {
        // premium == null covers: the list is loading, unavailable, or the plan comes from the cache of the phone only (premiumKnown = false).
        assertNull(variant(situation(premium = null, purchaseOn = false)))
        assertNull(variant(situation(premium = null, purchaseOn = true, status = SubscriptionStatus.Free)))
    }

    @Test
    fun withThePurchaseOn_neverBeforeTheStatusIsRead_orWhenItsReadFailed() {
        // No placeholder either: a null variant draws nothing and keeps no room.
        assertNull(variant(situation(premium = false, purchaseOn = true, status = null)))
    }

    // ---- never (SB4) ---------------------------------------------------------------------------------------------------------------------

    @Test
    fun neverForASuspendedOrRefundedSubscription() {
        assertNull(variant(situation(premium = false, purchaseOn = true, status = store(StoreState.ON_HOLD))))
        assertNull(variant(situation(premium = false, purchaseOn = true, status = store(StoreState.REVOKED))))
        assertNull(
            variant(
                situation(
                    premium = false,
                    purchaseOn = true,
                    status = store(StoreState.ON_HOLD, SubscriptionSource.APP_STORE),
                ),
            ),
        )
    }

    @Test
    fun withThePurchaseOff_theStatusIsIgnored_nothingIsReadSoNothingCanBeSuspended() {
        // The view model reads nothing when the purchase is off (SB21); even if a status were given, only the plan of the list decides.
        assertEquals(
            MiffPlusBannerVariant.COMING_SOON,
            variant(situation(premium = false, purchaseOn = false, status = store(StoreState.ON_HOLD))),
        )
    }

    // ---- never (SB5, SB6) ----------------------------------------------------------------------------------------------------------------

    @Test
    fun neverInTheRestrictedSettings() {
        listOf(false, true).forEach { purchaseOn ->
            assertNull(
                variant(
                    situation(
                        premium = false,
                        purchaseOn = purchaseOn,
                        status = SubscriptionStatus.Free,
                        fullSettings = false,
                    ),
                ),
            )
        }
    }

    @Test
    fun neverDuringAPremFinWatch_andBackAfterIt() {
        val free = situation(premium = false, purchaseOn = true, status = SubscriptionStatus.Free)
        assertNull(variant(free.copy(watchInProgress = true)))
        assertNull(variant(situation(premium = false, purchaseOn = false, watch = true)))
        // After the watch ("done"): visible again for an account with no Miff+.
        assertEquals(MiffPlusBannerVariant.DISCOVER, variant(free.copy(watchInProgress = false)))
    }

    @Test
    fun theWatchIsFalseByDefault_untilPremFinProvidesIt() {
        assertFalse(MiffPlusBannerSituation(true, false, false, null).watchInProgress)
    }

    // ---- the switch (D16) ----------------------------------------------------------------------------------------------------------------

    @Test
    fun theSwitchIsOn_andOffRemovesTheBannerEverywhere() {
        assertTrue(MiffPlusBannerDefaults.ENABLED)
        assertNull(MiffPlusBannerRules.variantFor(situation(premium = false, purchaseOn = false), enabled = false))
        assertNull(
            MiffPlusBannerRules.variantFor(
                situation(premium = false, purchaseOn = true, status = SubscriptionStatus.Free),
                enabled = false,
            ),
        )
    }

    // ---- the whole table, as one grid ---------------------------------------------------------------------------------------------------

    @Test
    fun theWholeTableOfTheTicket() {
        data class Row(
            val name: String,
            val situation: MiffPlusBannerSituation,
            val expected: MiffPlusBannerVariant?,
        )
        val on = MiffPlusBannerVariant.DISCOVER
        val soon = MiffPlusBannerVariant.COMING_SOON
        val rows =
            listOf(
                Row("free, confirmed, purchase on", situation(false, true, SubscriptionStatus.Free), on),
                Row("free, confirmed, purchase off", situation(false, false), soon),
                Row("trial", situation(true, true, store(StoreState.TRIAL)), null),
                Row("active", situation(true, true, store(StoreState.ACTIVE)), null),
                Row("canceled, not expired", situation(true, true, store(StoreState.CANCELED)), null),
                Row("grace", situation(true, true, store(StoreState.GRACE)), null),
                Row("manual, valid", situation(true, true, SubscriptionStatus.Manual(9L)), null),
                Row("manual, over", situation(false, true, SubscriptionStatus.Free), on),
                Row(
                    "other store, valid",
                    situation(true, true, store(StoreState.ACTIVE, SubscriptionSource.APP_STORE)),
                    null,
                ),
                Row("on_hold", situation(false, true, store(StoreState.ON_HOLD)), null),
                Row("revoked", situation(false, true, store(StoreState.REVOKED)), null),
                Row("expired, no watch", situation(false, true, store(StoreState.EXPIRED)), on),
                Row("expired, watch", situation(false, true, store(StoreState.EXPIRED), watch = true), null),
                Row("restricted Settings", situation(false, true, SubscriptionStatus.Free, fullSettings = false), null),
                Row("offline, cache only", situation(null, true, SubscriptionStatus.Free), null),
                Row("read failed", situation(false, true, null), null),
            )
        rows.forEach { row -> assertEquals(row.name, row.expected, variant(row.situation)) }
    }

    // ---- SB14: nothing is kept; SB9: no number, no price in the texts -----------------------------------------------------------------

    @Test
    fun theRuleAndItsViewModelKeepNothingOnThePhone() {
        val files =
            listOf(
                "src/main/java/com/tomessa/miff/domain/subscription/MiffPlusBanner.kt",
                "src/main/java/com/tomessa/miff/ui/settings/MiffPlusBannerViewModel.kt",
                "src/main/java/com/tomessa/miff/ui/settings/MiffPlusBanner.kt",
            )
        val forbidden =
            Regex(
                """SharedPreferences|DataStore|EncryptedSharedPreferences|openFileOutput|File\(|FirebaseFirestore|\.set\(|\.update\(|Analytics|tracker""",
            )
        files.forEach { path ->
            val code =
                File(path)
                    .readText()
                    .replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
                    .lines()
                    .joinToString("\n") { it.substringBefore("//") }
            assertFalse("$path must not store, write or track anything", forbidden.containsMatchIn(code))
        }
    }

    @Test
    fun theTextsOfTheBanner_haveNoNumberNoCurrencyNoPrice_andNoForbiddenWord_inEveryLanguage() {
        val keys =
            listOf(
                "settings_banner_title",
                "settings_banner_body",
                "settings_banner_soon_title",
                "settings_banner_soon_body",
                "settings_banner_action_a11y",
            )
        val forbidden =
            Regex(
                """[0-9]|[€$£]|%|!|urgent|dernière chance|n'attends plus|tu rates|last chance|don't miss|hurry|dringend|letzte Chance|urgente|última oportunidad|ultima possibilità|última hipótese""",
                RegexOption.IGNORE_CASE,
            )
        val languages = I18nResources.present
        assertTrue("the six languages are present", languages.size >= 6)
        languages.forEach { language ->
            val texts = I18nResources.strings(language, Regex("settings_banner_.*"))
            assertEquals("${language.code}: the five keys", keys.toSet(), texts.keys)
            texts.forEach { (key, value) ->
                assertFalse(
                    "${language.code}/$key must have no number, price or alarm word: $value",
                    forbidden.containsMatchIn(value),
                )
                assertTrue("${language.code}/$key is not empty", value.isNotBlank())
            }
        }
    }
}
