package com.github.gezimos.inkos.ui.phone

/** Pure long-press dialer actions (D-pad OK and touch share this). */
internal object DialerLongPress {
    /** Long-press `*` → `+`. Replaces a trailing `*` from the short press. */
    fun insertPlus(number: String): String =
        if (number.isNotEmpty() && number.last() == '*') number.dropLast(1) + "+"
        else number + "+"
}
