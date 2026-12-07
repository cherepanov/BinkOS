package com.github.gezimos.inkos.ui.phone

/**
 * Vertical focus hops for the dialer. Pure so empty-suggestions edge cases stay tested.
 * Zones top→bottom: SUGGESTIONS → NUMBER_ROW → KEYPAD → CALL.
 */
internal enum class DialerZone { SUGGESTIONS, NUMBER_ROW, KEYPAD, CALL }

internal sealed class DialerNav {
    data class Zone(val zone: DialerZone, val suggestionIndex: Int = 0, val padIndex: Int = 0) : DialerNav()
    data object ExitUp : DialerNav()
    /** Leave suggestions downward into the number row. */
    data object ExitSuggestionsDown : DialerNav()
}

internal object DialerFocusNav {
    fun moveUp(
        zone: DialerZone,
        suggestionCount: Int,
        suggestionIndex: Int,
        padIndex: Int,
        /** First fully-visible suggestion in the LazyColumn viewport (0 if unknown). */
        firstVisibleSuggestionIndex: Int = 0,
    ): DialerNav = when (zone) {
        DialerZone.CALL -> DialerNav.Zone(DialerZone.KEYPAD, padIndex = padIndex)
        DialerZone.KEYPAD -> {
            val next = KeypadFocus.moveUp(padIndex)
            val wrappedFromTop =
                next / KeypadFocus.COLS == KeypadFocus.ROWS - 1 &&
                    padIndex / KeypadFocus.COLS == 0
            if (!wrappedFromTop) {
                DialerNav.Zone(DialerZone.KEYPAD, padIndex = next)
            } else if (suggestionCount > 0) {
                DialerNav.Zone(DialerZone.NUMBER_ROW, padIndex = padIndex)
            } else {
                // No T9 hits — don't park on blank suggestions / unhighlighted number row.
                DialerNav.ExitUp
            }
        }
        DialerZone.NUMBER_ROW -> {
            if (suggestionCount > 0) {
                val idx = firstVisibleSuggestionIndex.coerceIn(0, suggestionCount - 1)
                DialerNav.Zone(DialerZone.SUGGESTIONS, suggestionIndex = idx)
            } else {
                DialerNav.ExitUp
            }
        }
        DialerZone.SUGGESTIONS -> {
            // Empty / stale index must not trap focus in a blank suggestions area.
            if (suggestionCount <= 0 || suggestionIndex <= 0) DialerNav.ExitUp
            else DialerNav.Zone(DialerZone.SUGGESTIONS, suggestionIndex = suggestionIndex - 1)
        }
    }

    /** Suggestion-list DPAD down: step until last, then leave the list. */
    fun moveSuggestionsDown(suggestionCount: Int, suggestionIndex: Int): DialerNav {
        if (suggestionCount <= 0) return DialerNav.ExitSuggestionsDown
        if (suggestionIndex < suggestionCount - 1) {
            return DialerNav.Zone(DialerZone.SUGGESTIONS, suggestionIndex = suggestionIndex + 1)
        }
        return DialerNav.ExitSuggestionsDown
    }
}
