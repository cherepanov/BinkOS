package com.github.gezimos.inkos.ui.phone

import org.junit.Assert.assertEquals
import org.junit.Test

class DialerFocusNavTest {

    @Test
    fun numberRowUpWithNoSuggestionsExitsToTabs() {
        assertEquals(
            DialerNav.ExitUp,
            DialerFocusNav.moveUp(DialerZone.NUMBER_ROW, suggestionCount = 0, suggestionIndex = 0, padIndex = 4),
        )
    }

    @Test
    fun emptySuggestionsZoneExitsEvenIfIndexStale() {
        assertEquals(
            DialerNav.ExitUp,
            DialerFocusNav.moveUp(DialerZone.SUGGESTIONS, suggestionCount = 0, suggestionIndex = 3, padIndex = 4),
        )
    }

    @Test
    fun suggestionsUpFromFirstExits() {
        assertEquals(
            DialerNav.ExitUp,
            DialerFocusNav.moveUp(DialerZone.SUGGESTIONS, suggestionCount = 3, suggestionIndex = 0, padIndex = 4),
        )
    }

    @Test
    fun suggestionsUpMovesWithinList() {
        assertEquals(
            DialerNav.Zone(DialerZone.SUGGESTIONS, suggestionIndex = 1),
            DialerFocusNav.moveUp(DialerZone.SUGGESTIONS, suggestionCount = 3, suggestionIndex = 2, padIndex = 4),
        )
    }

    @Test
    fun numberRowUpWithHitsGoesToFirstVisibleSuggestion() {
        assertEquals(
            DialerNav.Zone(DialerZone.SUGGESTIONS, suggestionIndex = 1),
            DialerFocusNav.moveUp(
                DialerZone.NUMBER_ROW,
                suggestionCount = 5,
                suggestionIndex = 0,
                padIndex = 4,
                firstVisibleSuggestionIndex = 1,
            ),
        )
    }

    @Test
    fun keypadTopUpWithNoSuggestionsExitsToTabs() {
        // padIndex 1 = top row; moveUp wraps → leave pad
        assertEquals(
            DialerNav.ExitUp,
            DialerFocusNav.moveUp(DialerZone.KEYPAD, suggestionCount = 0, suggestionIndex = 0, padIndex = 1),
        )
    }

    @Test
    fun keypadTopUpWithHitsGoesToNumberRow() {
        assertEquals(
            DialerNav.Zone(DialerZone.NUMBER_ROW, padIndex = 1),
            DialerFocusNav.moveUp(DialerZone.KEYPAD, suggestionCount = 2, suggestionIndex = 0, padIndex = 1),
        )
    }

    @Test
    fun suggestionsDownMovesWithinList() {
        assertEquals(
            DialerNav.Zone(DialerZone.SUGGESTIONS, suggestionIndex = 2),
            DialerFocusNav.moveSuggestionsDown(suggestionCount = 5, suggestionIndex = 1),
        )
    }

    @Test
    fun suggestionsDownPastLastExits() {
        assertEquals(
            DialerNav.ExitSuggestionsDown,
            DialerFocusNav.moveSuggestionsDown(suggestionCount = 5, suggestionIndex = 4),
        )
    }
}
