package com.github.gezimos.inkos.ui.phone

import android.view.KeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/** Lets list tabs hand DPAD_UP back to the phone tab bar. */
fun Modifier.phoneContentFocus(
    contentFocused: Boolean,
    onFocusExitUp: () -> Unit,
): Modifier = focusable()
    .onPreviewKeyEvent { event ->
        if (!contentFocused || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (event.nativeKeyEvent.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                onFocusExitUp()
                true
            }
            else -> false
        }
    }
