package com.github.gezimos.inkos.ui.phone

import android.view.KeyEvent

/** Pure DPAD policy for phone list tabs (contacts / recents). */
object PhoneListFocus {
    sealed class Result {
        data class Index(val value: Int) : Result()
        data object ExitUp : Result()
        data object Activate : Result()
        data object Ignored : Result()
    }

    fun onKey(keyCode: Int, selectedIndex: Int, itemCount: Int): Result {
        if (itemCount <= 0) {
            return if (keyCode == KeyEvent.KEYCODE_DPAD_UP) Result.ExitUp else Result.Ignored
        }
        val index = selectedIndex.coerceIn(0, itemCount - 1)
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_DOWN -> Result.Index((index + 1).coerceAtMost(itemCount - 1))
            KeyEvent.KEYCODE_DPAD_UP -> if (index <= 0) Result.ExitUp else Result.Index(index - 1)
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_CALL -> Result.Activate
            else -> Result.Ignored
        }
    }

    /**
     * Common list nav: move the highlight in-place while the row stays fully on screen;
     * only scroll when selection leaves the fully-visible window.
     * Pass first/last = -1 when nothing is measured yet.
     */
    fun shouldScrollToIndex(index: Int, firstFullyVisible: Int, lastFullyVisible: Int): Boolean {
        if (firstFullyVisible < 0 || lastFullyVisible < 0) return true
        return index < firstFullyVisible || index > lastFullyVisible
    }
}
