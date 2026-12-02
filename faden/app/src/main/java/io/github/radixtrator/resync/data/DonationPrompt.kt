package io.github.radixtrator.resync.data

import android.content.SharedPreferences
import androidx.core.content.edit

const val DONATE_URL = "https://ko-fi.com/radixtrator"

/**
 * The occasional "Support Faden" ask: every [OPENS_BETWEEN_ASKS]th launch, until the user ticks "Don't show this
 * again" or taps Donate. A launch that's due but has another notice up (an update's notes) keeps the ask for the
 * next launch instead of losing it. Device-local, so it isn't in backups (Backup only copies its allowlist).
 */
class DonationPrompt(private val prefs: SharedPreferences) {

    /** Counts one launch; true once [OPENS_BETWEEN_ASKS] launches have gone by since the last ask. */
    fun countLaunch(): Boolean {
        if (prefs.getBoolean(NEVER_KEY, false)) return false
        val opens = prefs.getLong(OPENS_KEY, 0) + 1
        prefs.edit { putLong(OPENS_KEY, opens) }
        return opens >= OPENS_BETWEEN_ASKS
    }

    /** The ask was shown: start counting again, or stop for good if [never]. */
    fun shown(never: Boolean) = prefs.edit {
        putLong(OPENS_KEY, 0)
        if (never) putBoolean(NEVER_KEY, true)
    }

    companion object {
        const val OPENS_BETWEEN_ASKS = 10L
        private const val OPENS_KEY = "donation.opens_since_ask"
        private const val NEVER_KEY = "donation.never_ask"
    }
}
