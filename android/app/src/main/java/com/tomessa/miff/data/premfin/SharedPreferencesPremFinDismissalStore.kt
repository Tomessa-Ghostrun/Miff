package com.tomessa.miff.data.premfin

import android.content.Context
import androidx.core.content.edit
import com.tomessa.miff.domain.premfin.PremFinDismissal
import com.tomessa.miff.domain.premfin.PremFinDismissalStore
import com.tomessa.miff.domain.premfin.PremFinVariant

/**
 * What the phone remembers about a CLOSED banner of the end of a subscription (ticket docs/tickets/prem-fin-v2.md, section 6.1): four values, nothing else: the moment, the wording (one of
 * four fixed names), the date the banner showed, and a fingerprint of the identifiers of the list. No name of a Miff or of a place, no position, no e-mail. The file is private to the app and part of no
 * backup (backup_rules.xml and data_extraction_rules.xml exclude every shared-preferences file). Never sent anywhere, never logged, erased at the sign-out and with the account.
 */
class SharedPreferencesPremFinDismissalStore(
    context: Context,
) : PremFinDismissalStore {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    // A damaged or incomplete record reads as "never closed": the banner shows (it is never hidden by a guess).
    override fun read(): PremFinDismissal? =
        runCatching {
            val at = prefs.getLong(KEY_AT, -1L).takeIf { it >= 0L } ?: return null
            val variant =
                PremFinVariant.entries.firstOrNull { it.name == prefs.getString(KEY_VARIANT, null) } ?: return null
            val signature = prefs.getString(KEY_SIGNATURE, null)?.takeIf { SIGNATURE.matches(it) } ?: return null
            val date = if (prefs.contains(KEY_DATE)) prefs.getLong(KEY_DATE, 0L) else null
            PremFinDismissal(at, variant, date, signature)
        }.getOrNull()

    // commit(): a process killed right after the cross must not bring the banner back at once.
    override fun write(dismissal: PremFinDismissal) {
        prefs.edit(commit = true) {
            clear()
            putLong(KEY_AT, dismissal.atMillis)
            putString(KEY_VARIANT, dismissal.variant.name)
            dismissal.dateMillis?.let { putLong(KEY_DATE, it) }
            putString(KEY_SIGNATURE, dismissal.signature)
        }
    }

    override fun clear() {
        prefs.edit(commit = true) { clear() }
    }

    companion object {
        const val FILE = "miff_prem_fin_banner"
        const val KEY_AT = "closed_at"
        const val KEY_VARIANT = "variant"
        const val KEY_DATE = "date"
        const val KEY_SIGNATURE = "signature"
        private val SIGNATURE = Regex("^[0-9a-f]{16}$")
    }
}
