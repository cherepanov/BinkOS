package com.github.gezimos.inkos.ui.phone

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * Focus host for phone list tabs. Takes hardware focus when [contentFocused],
 * routes DPAD through [PhoneListFocus], and returns UP-from-top to the tab bar.
 */
fun Modifier.phoneListContentFocus(
    contentFocused: Boolean,
    itemCount: Int,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    onFocusExitUp: () -> Unit,
    onActivate: () -> Unit,
): Modifier = composed {
    val focus = remember { FocusRequester() }
    LaunchedEffect(contentFocused) {
        if (contentFocused) focus.requestFocus()
    }
    focusRequester(focus)
        .focusable()
        .onPreviewKeyEvent { event ->
            if (!contentFocused || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (val result = PhoneListFocus.onKey(event.nativeKeyEvent.keyCode, selectedIndex, itemCount)) {
                is PhoneListFocus.Result.Index -> {
                    onSelectedIndexChange(result.value)
                    true
                }
                PhoneListFocus.Result.ExitUp -> {
                    onFocusExitUp()
                    true
                }
                PhoneListFocus.Result.Activate -> {
                    if (itemCount > 0) onActivate()
                    true
                }
                PhoneListFocus.Result.Ignored -> false
            }
        }
}

/** Touch/click only — rows must not steal DPAD from the list focus host. */
fun Modifier.phoneListRowClick(onClick: () -> Unit): Modifier =
    focusProperties { canFocus = false }
        .clickable(onClick = onClick)

/** Scroll only when [index] is outside the fully-visible window (highlight moves in place otherwise). */
suspend fun LazyListState.scrollToIndexIfNeeded(index: Int) {
    val layout = layoutInfo
    val visible = layout.visibleItemsInfo
    if (visible.isEmpty()) {
        scrollToItem(index)
        return
    }
    val start = layout.viewportStartOffset
    val end = layout.viewportEndOffset
    var firstFull = -1
    var lastFull = -1
    for (item in visible) {
        val fully = item.offset >= start && item.offset + item.size <= end
        if (fully) {
            if (firstFull < 0) firstFull = item.index
            lastFull = item.index
        }
    }
    if (PhoneListFocus.shouldScrollToIndex(index, firstFull, lastFull)) {
        scrollToItem(index)
    }
}
