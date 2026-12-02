package com.tomessa.miff.ui.premfin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.tomessa.miff.R
import com.tomessa.miff.domain.place.PlaceLimits
import com.tomessa.miff.domain.premfin.PremFinPhase
import com.tomessa.miff.domain.premfin.PremFinVariant
import com.tomessa.miff.domain.subscription.formatLongDate

/*
 * The sentences of the banner and of the introduction of the screen, chosen by the wording of the phase (4 wordings, ticket docs/tickets/prem-fin-v2.md section 8). The date is written by the
 * formatter of the system (long format of the language), and the numbers of the free plan are the constants of the rules ([PlaceLimits.FREE_MIFFS], [PlaceLimits.FREE_PLACES]): none of them
 * is written in a translation. No hand-made text, no assembly of pieces.
 */

@Composable
private fun phaseDate(phase: PremFinPhase): String? {
    val locale = LocalConfiguration.current.locales[0]
    val millis = phase.dateMillis
    return remember(millis, locale) { millis?.let { formatLongDate(it, locale) } }
}

@Composable
fun premFinBannerText(phase: PremFinPhase): String {
    val date = phaseDate(phase).orEmpty()
    val miffs = PlaceLimits.FREE_MIFFS
    val places = PlaceLimits.FREE_PLACES
    return when (phase.variant) {
        PremFinVariant.DATE -> stringResource(R.string.prem_fin_banner_date, date, miffs, places)
        PremFinVariant.PAYMENT -> stringResource(R.string.prem_fin_banner_payment, miffs, places)
        PremFinVariant.ENDED -> stringResource(R.string.prem_fin_banner_ended, date, miffs, places)
        PremFinVariant.ENDED_NO_DATE -> stringResource(R.string.prem_fin_banner_ended_nodate, miffs, places)
    }
}

@Composable
fun premFinIntroText(phase: PremFinPhase): String {
    val date = phaseDate(phase).orEmpty()
    val miffs = PlaceLimits.FREE_MIFFS
    val places = PlaceLimits.FREE_PLACES
    return when (phase.variant) {
        PremFinVariant.DATE -> stringResource(R.string.prem_fin_intro_date, date, miffs, places)
        PremFinVariant.PAYMENT -> stringResource(R.string.prem_fin_intro_payment, miffs, places)
        PremFinVariant.ENDED -> stringResource(R.string.prem_fin_intro_ended, date)
        PremFinVariant.ENDED_NO_DATE -> stringResource(R.string.prem_fin_intro_ended_nodate)
    }
}
