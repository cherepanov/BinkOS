package com.github.gezimos.inkos.ui.compose

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeAppsTopClearanceTest {

    @Test
    fun emptyHeaderKeepsUserInset() {
        assertEquals(
            24,
            homeAppsEffectiveTopInsetDp(
                userTopInsetDp = 24,
                topOffsetDp = 40f,
                headerHeightDp = 0f,
            ),
        )
    }

    @Test
    fun tallHeaderRaisesTopInsetPastUser() {
        // topOffset 40 + header 120 + gap 8 = 168
        assertEquals(
            168,
            homeAppsEffectiveTopInsetDp(
                userTopInsetDp = 20,
                topOffsetDp = 40f,
                headerHeightDp = 120f,
            ),
        )
    }

    @Test
    fun largerUserInsetWins() {
        assertEquals(
            200,
            homeAppsEffectiveTopInsetDp(
                userTopInsetDp = 200,
                topOffsetDp = 40f,
                headerHeightDp = 120f,
            ),
        )
    }
}
