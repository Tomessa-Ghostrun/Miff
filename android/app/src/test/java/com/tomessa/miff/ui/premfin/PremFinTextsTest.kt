package com.tomessa.miff.ui.premfin

import com.tomessa.miff.domain.place.PlaceLimits
import com.tomessa.miff.testsupport.I18nResources
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The texts of PREM-FIN, in every language the app has (ticket docs/tickets/prem-fin-v2.md, section 8; criterion FA8): the same keys everywhere, the numbers and the date only as parameters
 * (never written in a translation), no exclamation mark, none of the words the ticket forbids, a calm tone. Read from the resource files themselves.
 */
class PremFinTextsTest {
    private val keyPattern = Regex("prem_fin_[a-z0-9_]+")

    /** `key -> list of texts` (one text for a string, one per quantity for a plural), as written in the file (apostrophes escaped). */
    private fun textsOf(language: I18nResources.Language): Map<String, List<String>> {
        val xml = language.text()
        val simple =
            Regex("""<string name="(prem_fin_[a-z0-9_]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
                .findAll(xml)
                .associate { it.groupValues[1] to listOf(it.groupValues[2]) }
        val plurals =
            Regex("""<plurals name="(prem_fin_[a-z0-9_]+)"[^>]*>(.*?)</plurals>""", RegexOption.DOT_MATCHES_ALL)
                .findAll(xml)
                .associate { match ->
                    match.groupValues[1] to
                        Regex(
                            """<item quantity="[a-z]+">(.*?)</item>""",
                        ).findAll(match.groupValues[2]).map { it.groupValues[1] }.toList()
                }
        return simple + plurals
    }

    private fun placeholders(text: String) = Regex("""%\d\$[sd]""").findAll(text).map { it.value }.toSet()

    private val languages get() = I18nResources.present

    private val french get() = textsOf(I18nResources.language("fr"))

    @Test
    fun everyLanguageHasTheSameKeysAsFrench() {
        assertTrue(french.size >= 25)
        languages.forEach { language ->
            assertEquals("keys of ${language.code}", french.keys, textsOf(language).keys)
        }
    }

    @Test
    fun noKeyIsWrittenInTheFrenchSourceWithoutBeingInTheContractPrefix() {
        assertTrue(french.keys.all { keyPattern.matches(it) })
    }

    @Test
    fun everyLanguageUsesTheSameParametersAsFrench() {
        languages.forEach { language ->
            val texts = textsOf(language)
            french.forEach { (key, frenchTexts) ->
                val expected = frenchTexts.flatMap { placeholders(it) }.toSet()
                val actual = texts.getValue(key).flatMap { placeholders(it) }.toSet()
                assertEquals("${language.code}: parameters of $key", expected, actual)
            }
        }
    }

    @Test
    fun noNumberAndNoDateIsWrittenInATranslation() {
        languages.forEach { language ->
            textsOf(language).forEach { (key, texts) ->
                texts.forEach { text ->
                    val withoutParameters = text.replace(Regex("""%\d\$[sd]"""), "")
                    assertFalse(
                        "${language.code}: a digit is written in $key: $text",
                        withoutParameters.any { it.isDigit() },
                    )
                }
            }
        }
    }

    @Test
    fun noExclamationMark() {
        languages.forEach { language ->
            textsOf(language).forEach { (key, texts) ->
                texts.forEach { assertFalse("${language.code}: $key", '!' in it) }
            }
        }
    }

    @Test
    fun noForbiddenWord_andNoCountdown() {
        val forbidden =
            mapOf(
                "fr" to
                    listOf(
                        "perdre",
                        "perdu",
                        "urgent",
                        "attention",
                        "dernier jour",
                        "irrévocable",
                        "expulsé",
                        "compte à rebours",
                    ),
                "en" to
                    listOf(
                        "lose",
                        "lost",
                        "urgent",
                        "attention",
                        "last day",
                        "irrevocable",
                        "expelled",
                        "countdown",
                        "only .* left",
                    ),
                "es" to
                    listOf(
                        "perder",
                        "perdi",
                        "urgente",
                        "atención",
                        "último día",
                        "irrevocable",
                        "expulsad",
                        "cuenta atrás",
                    ),
                "it" to
                    listOf(
                        "perdere",
                        "\\bperso\\b",
                        "urgente",
                        "attenzione",
                        "ultimo giorno",
                        "irrevocabile",
                        "espuls",
                        "conto alla rovescia",
                    ),
                "pt" to
                    listOf(
                        "perder",
                        "perdi",
                        "urgente",
                        "atenção",
                        "último dia",
                        "irrevogável",
                        "expuls",
                        "contagem decrescente",
                    ),
                "de" to
                    listOf(
                        "verlier",
                        "verlust",
                        "dringend",
                        "achtung",
                        "letzter tag",
                        "unwiderruflich",
                        "ausgewiesen",
                        "countdown",
                    ),
            )
        languages.forEach { language ->
            val words = forbidden.getValue(language.code)
            textsOf(language).forEach { (key, texts) ->
                texts.forEach { text ->
                    words.forEach { word ->
                        assertFalse(
                            "${language.code}: «$word» in $key: $text",
                            Regex("\\b$word", RegexOption.IGNORE_CASE).containsMatchIn(text),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun everyPluralHasOneAndOther() {
        languages.forEach { language ->
            val xml = language.text()
            Regex(
                """<plurals name="(prem_fin_[a-z0-9_]+)"[^>]*>(.*?)</plurals>""",
                RegexOption.DOT_MATCHES_ALL,
            ).findAll(xml).forEach { match ->
                assertTrue("${language.code}: ${match.groupValues[1]} one", "quantity=\"one\"" in match.groupValues[2])
                assertTrue(
                    "${language.code}: ${match.groupValues[1]} other",
                    "quantity=\"other\"" in match.groupValues[2],
                )
            }
        }
    }

    @Test
    fun theFreePlanOfTheSentences_isTheOneOfTheRules() {
        // The sentences are written for "1 Miff et 3 lieux de confiance" (a plain number in the sentence): the day a limit changes, this test says the grammar must be looked at.
        assertEquals(1, PlaceLimits.FREE_MIFFS)
        assertEquals(3, PlaceLimits.FREE_PLACES)
        val banner = french.getValue("prem_fin_banner_date").single()
        assertEquals("Après le %1\$s, ta formule gratuite garde %2\$d Miff et %3\$d lieux de confiance", banner)
    }

    @Test
    fun theTicketSentences_areWordedAsTheTicketSays() {
        val fr = french
        assertEquals("Voir ce qui change", fr.getValue("prem_fin_banner_action").single())
        assertEquals("Ce qui sera supprimé", fr.getValue("prem_fin_screen_title").single())
        assertEquals("Rester sur Miff+", fr.getValue("prem_fin_cta_stay").single())
        assertEquals("Mettre à jour mon paiement", fr.getValue("prem_fin_cta_payment").single())
        // The singular decided by the PM (defaults of 2026-12-01).
        val created = fr.getValue("prem_fin_row_created")
        assertTrue(created.first().contains("son autre membre n\\'y aura plus accès"))
    }

    @Test
    fun theLanguagesNotReviewedByANativeSpeakerAreMarkedAsSuch_neverAsReviewed() {
        listOf("es", "it", "pt", "de").filter { code -> languages.any { it.code == code } }.forEach { code ->
            val xml = I18nResources.language(code).text()
            val block = xml.substringAfter("<!-- PREM-FIN", "").substringBefore("-->")
            val notReviewed = listOf("no revisada", "non rivista", "não revista", "nicht von")
            assertTrue(
                "$code: the block of PREM-FIN says it is not reviewed by a native speaker",
                notReviewed.any {
                    it in
                        block
                },
            )
        }
    }
}
