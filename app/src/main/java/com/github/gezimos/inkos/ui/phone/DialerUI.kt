package com.github.gezimos.inkos.ui.phone

import android.app.Activity
import android.media.AudioManager
import android.media.ToneGenerator
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.gezimos.inkos.R
import com.github.gezimos.inkos.data.Prefs
import com.github.gezimos.inkos.helper.utils.VibrationHelper
import com.github.gezimos.inkos.style.Theme
import com.github.gezimos.inkos.style.rememberScreenScale
import com.github.gezimos.inkos.style.scaled
import com.github.gezimos.inkos.ui.compose.SettingsComposable.pillHighlight
import com.github.gezimos.inkos.ui.compose.SettingsComposable.rowFocusIsland
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class DialerFocusZone { SUGGESTIONS, NUMBER_ROW, KEYPAD, CALL }

@Composable
fun DialerUI(
    activity: Activity,
    onRequestCallPermission: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    initialNumber: String? = null,
    contentFocused: Boolean = true,
    onFocusExitUp: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val screenScale = rememberScreenScale()
    val textColor = Theme.colors.text
    val bgColor = Theme.colors.background

    var number by remember { mutableStateOf(initialNumber.orEmpty()) }
    var contacts by remember { mutableStateOf<List<PhoneContact>>(emptyList()) }
    var focusZone by remember { mutableStateOf(DialerFocusZone.KEYPAD) }
    var padIndex by remember { mutableIntStateOf(KeypadFocus.DEFAULT_INDEX) }
    var suggestionIndex by remember { mutableIntStateOf(0) }
    val rootFocus = remember { FocusRequester() }
    val suggestionsListState = rememberLazyListState()
    val speedDial = remember { SpeedDialPrefs(prefs.sharedPrefs) }
    var tones by remember { mutableStateOf<ToneGenerator?>(null) }
    // Soft rounded rects for pad keys — not stadium/half-circle pills.
    val dialerBtnShape = remember(screenScale) { RoundedCornerShape(8.dp.scaled(screenScale)) }

    val suggestions = remember(number, contacts) {
        T9.suggest(number, contacts)
    }

    val isDefault = remember { CallLauncher.isDefaultDialer(context) }

    LaunchedEffect(Unit) {
        contacts = withContext(Dispatchers.IO) { PhoneContactsLoader.loadWithPhones(context) }
    }

    LaunchedEffect(contentFocused) {
        if (contentFocused) rootFocus.requestFocus()
    }

    // Don't leave focus parked on a blank suggestions area after T9 clears.
    LaunchedEffect(suggestions.size, focusZone) {
        if (focusZone == DialerFocusZone.SUGGESTIONS && suggestions.isEmpty()) {
            focusZone = DialerFocusZone.NUMBER_ROW
        } else if (suggestionIndex >= suggestions.size && suggestions.isNotEmpty()) {
            suggestionIndex = suggestions.lastIndex
        }
    }

    LaunchedEffect(suggestionIndex, focusZone, suggestions.size) {
        if (focusZone == DialerFocusZone.SUGGESTIONS && suggestions.isNotEmpty()) {
            suggestionsListState.scrollToIndexIfNeeded(
                suggestionIndex.coerceIn(0, suggestions.lastIndex)
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            tones?.release()
            tones = null
        }
    }

    fun playTone(key: Char) {
        if (Settings.System.getInt(context.contentResolver, Settings.System.DTMF_TONE_WHEN_DIALING, 1) == 0) return
        val tone = TONES[key] ?: return
        val gen = tones ?: runCatching {
            ToneGenerator(AudioManager.STREAM_DTMF, 80)
        }.getOrNull()?.also { tones = it }
        gen?.startTone(tone, 150)
    }

    fun stopTone() {
        tones?.stopTone()
    }

    fun appendKey(key: Char) {
        playTone(key)
        number += key
        try { VibrationHelper.trigger(VibrationHelper.Effect.CLICK) } catch (_: Exception) {}
    }

    fun deleteLast() {
        if (number.isNotEmpty()) number = number.dropLast(1)
    }

    fun clearNumber() {
        number = ""
    }

    fun placeCall(n: String = number) {
        if (n.isEmpty()) return
        CallLauncher.call(activity, n, onRequestCallPermission)
    }

    fun longPress(key: Char): Boolean {
        return when (key) {
            '*' -> {
                number = DialerLongPress.insertPlus(number)
                true
            }
            '1' -> {
                if (number == "1" || number.isEmpty()) {
                    number = ""
                    CallLauncher.callVoicemail(activity, onRequestCallPermission)
                }
                true
            }
            in SpeedDialPrefs.KEYS -> {
                if (number == key.toString() || number.isEmpty()) {
                    val assigned = speedDial.numberFor(key)
                    number = ""
                    if (assigned != null) {
                        placeCall(assigned)
                    }
                }
                true
            }
            else -> false
        }
    }

    fun activatePadKey() {
        val key = KeypadFocus.keyAt(padIndex)
        appendKey(key)
    }

    fun firstVisibleSuggestionIndex(): Int {
        val layout = suggestionsListState.layoutInfo
        val visible = layout.visibleItemsInfo
        if (visible.isEmpty()) return 0
        val start = layout.viewportStartOffset
        val end = layout.viewportEndOffset
        val firstFull = visible.firstOrNull { it.offset >= start && it.offset + it.size <= end }
        return firstFull?.index ?: visible.first().index
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (!contentFocused) return@onPreviewKeyEvent false
                if (event.type != KeyEventType.KeyDown) {
                    if (event.type == KeyEventType.KeyUp) {
                        val digit = KeypadFocus.isDigitKey(event.nativeKeyEvent.keyCode)
                        if (digit != null) {
                            stopTone()
                            return@onPreviewKeyEvent true
                        }
                    }
                    return@onPreviewKeyEvent false
                }
                val code = event.nativeKeyEvent.keyCode
                val native = event.nativeKeyEvent
                val digit = KeypadFocus.isDigitKey(code)
                val longPressKey = native.isLongPress || native.repeatCount > 8
                if (digit != null) {
                    when {
                        longPressKey -> longPress(digit)
                        native.repeatCount == 0 -> appendKey(digit)
                    }
                    return@onPreviewKeyEvent true
                }
                when (code) {
                    KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_BACK -> {
                        if (event.nativeKeyEvent.isLongPress ||
                            (code == KeyEvent.KEYCODE_DEL && event.nativeKeyEvent.repeatCount > 8)
                        ) {
                            clearNumber()
                        } else if (number.isNotEmpty()) {
                            deleteLast()
                        } else if (code == KeyEvent.KEYCODE_BACK) {
                            return@onPreviewKeyEvent false
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        when (focusZone) {
                            DialerFocusZone.KEYPAD -> padIndex = KeypadFocus.moveLeft(padIndex)
                            DialerFocusZone.NUMBER_ROW -> {} // number row focus is always backspace
                            DialerFocusZone.SUGGESTIONS -> {}
                            DialerFocusZone.CALL -> {}
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        when (focusZone) {
                            DialerFocusZone.KEYPAD -> padIndex = KeypadFocus.moveRight(padIndex)
                            DialerFocusZone.NUMBER_ROW -> {}
                            DialerFocusZone.SUGGESTIONS -> {}
                            DialerFocusZone.CALL -> {}
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        when (
                            val nav = DialerFocusNav.moveUp(
                                zone = when (focusZone) {
                                    DialerFocusZone.CALL -> DialerZone.CALL
                                    DialerFocusZone.KEYPAD -> DialerZone.KEYPAD
                                    DialerFocusZone.NUMBER_ROW -> DialerZone.NUMBER_ROW
                                    DialerFocusZone.SUGGESTIONS -> DialerZone.SUGGESTIONS
                                },
                                suggestionCount = suggestions.size,
                                suggestionIndex = suggestionIndex,
                                padIndex = padIndex,
                                firstVisibleSuggestionIndex = firstVisibleSuggestionIndex(),
                            )
                        ) {
                            DialerNav.ExitUp -> onFocusExitUp()
                            DialerNav.ExitSuggestionsDown -> focusZone = DialerFocusZone.NUMBER_ROW
                            is DialerNav.Zone -> {
                                focusZone = when (nav.zone) {
                                    DialerZone.CALL -> DialerFocusZone.CALL
                                    DialerZone.KEYPAD -> DialerFocusZone.KEYPAD
                                    DialerZone.NUMBER_ROW -> DialerFocusZone.NUMBER_ROW
                                    DialerZone.SUGGESTIONS -> DialerFocusZone.SUGGESTIONS
                                }
                                if (nav.zone == DialerZone.KEYPAD) padIndex = nav.padIndex
                                if (nav.zone == DialerZone.SUGGESTIONS) suggestionIndex = nav.suggestionIndex
                            }
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        when (focusZone) {
                            DialerFocusZone.SUGGESTIONS -> {
                                when (
                                    val nav = DialerFocusNav.moveSuggestionsDown(
                                        suggestions.size,
                                        suggestionIndex,
                                    )
                                ) {
                                    DialerNav.ExitSuggestionsDown -> focusZone = DialerFocusZone.NUMBER_ROW
                                    is DialerNav.Zone -> suggestionIndex = nav.suggestionIndex
                                    else -> {}
                                }
                            }
                            DialerFocusZone.NUMBER_ROW -> focusZone = DialerFocusZone.KEYPAD
                            DialerFocusZone.KEYPAD -> {
                                val next = KeypadFocus.moveDown(padIndex)
                                if (next / KeypadFocus.COLS == 0 &&
                                    padIndex / KeypadFocus.COLS == KeypadFocus.ROWS - 1
                                ) {
                                    focusZone = DialerFocusZone.CALL
                                } else {
                                    padIndex = next
                                }
                            }
                            DialerFocusZone.CALL -> {}
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        when (focusZone) {
                            DialerFocusZone.KEYPAD -> {
                                when {
                                    longPressKey -> longPress(KeypadFocus.keyAt(padIndex))
                                    native.repeatCount == 0 -> activatePadKey()
                                }
                            }
                            DialerFocusZone.NUMBER_ROW -> {
                                if (native.repeatCount == 0 && !longPressKey) deleteLast()
                            }
                            DialerFocusZone.CALL -> {
                                if (native.repeatCount == 0 && !longPressKey) placeCall()
                            }
                            DialerFocusZone.SUGGESTIONS -> {
                                if (native.repeatCount == 0 && !longPressKey) {
                                    suggestions.getOrNull(suggestionIndex)?.let {
                                        number = it.number
                                        placeCall(it.number)
                                    }
                                }
                            }
                        }
                        true
                    }
                    KeyEvent.KEYCODE_CALL -> {
                        placeCall()
                        true
                    }
                    else -> false
                }
            }
            .padding(12.dp.scaled(screenScale)),
        verticalArrangement = Arrangement.spacedBy(8.dp.scaled(screenScale))
    ) {
        if (!isDefault) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.4f, fill = false)
                    .clickable { onRequestDefaultDialer() }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.phone_default_dialer_hint),
                    color = textColor,
                    fontSize = 14.sp.scaled(screenScale),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.phone_make_default),
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp.scaled(screenScale),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        LazyColumn(
            state = suggestionsListState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            itemsIndexed(
                suggestions,
                key = { _, s -> "${s.contact.id}:${s.number}" },
            ) { index, suggestion ->
                val active = contentFocused && focusZone == DialerFocusZone.SUGGESTIONS && suggestionIndex == index
                Text(
                    text = suggestion.contact.displayName,
                    color = if (active) bgColor else textColor,
                    fontSize = 16.sp.scaled(screenScale),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(with(com.github.gezimos.inkos.ui.compose.SettingsComposable) {
                            Modifier.rowFocusIsland(active, textIslandsShape = 1)
                        })
                        .clickable {
                            number = suggestion.number
                            focusZone = DialerFocusZone.SUGGESTIONS
                            suggestionIndex = index
                            placeCall(suggestion.number)
                        }
                        .padding(vertical = 6.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(40.dp))
            Text(
                text = number.ifEmpty { " " },
                color = textColor,
                fontSize = 28.sp.scaled(screenScale),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            val backActive = contentFocused && focusZone == DialerFocusZone.NUMBER_ROW
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = stringResource(R.string.phone_backspace),
                tint = if (backActive) bgColor else textColor,
                modifier = Modifier
                    .size(40.dp.scaled(screenScale))
                    .then(with(com.github.gezimos.inkos.ui.compose.SettingsComposable) {
                        Modifier.pillHighlight(
                            backActive,
                            inset = 4.dp,
                            color = textColor,
                            outerHorizontal = 4.dp,
                            outerVertical = 4.dp,
                            textIslandsShape = 1,
                        )
                    })
                    .clickable(enabled = number.isNotEmpty()) {
                        deleteLast()
                    }
                    .padding(8.dp)
            )
        }

        // Keypad 3×4 — rounded rect keys (fixed radius), not stadium pills.
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp.scaled(screenScale))
        ) {
            for (row in 0 until KeypadFocus.ROWS) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp.scaled(screenScale))
                ) {
                    for (col in 0 until KeypadFocus.COLS) {
                        val index = row * KeypadFocus.COLS + col
                        val key = KeypadFocus.keyAt(index)
                        val active = contentFocused && focusZone == DialerFocusZone.KEYPAD && padIndex == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp.scaled(screenScale))
                                .border(1.5.dp, textColor, dialerBtnShape)
                                .background(if (active) textColor else Color.Transparent, dialerBtnShape)
                                .combinedClickable(
                                    onClick = {
                                        focusZone = DialerFocusZone.KEYPAD
                                        padIndex = index
                                        appendKey(key)
                                    },
                                    onLongClick = {
                                        focusZone = DialerFocusZone.KEYPAD
                                        padIndex = index
                                        longPress(key)
                                    }
                                )
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (key == '*') {
                                    stringResource(R.string.phone_star_plus_label)
                                } else {
                                    key.toString()
                                },
                                color = if (active) bgColor else textColor,
                                fontSize = 22.sp.scaled(screenScale),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        val callActive = contentFocused && focusZone == DialerFocusZone.CALL
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp.scaled(screenScale))
                .border(1.5.dp, textColor, dialerBtnShape)
                .background(if (callActive) textColor else Color.Transparent, dialerBtnShape)
                .clickable {
                    focusZone = DialerFocusZone.CALL
                    placeCall()
                }
                .padding(12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Phone,
                contentDescription = stringResource(R.string.phone_call),
                tint = if (callActive) bgColor else textColor,
                modifier = Modifier.size(28.dp.scaled(screenScale))
            )
        }
    }
}

private val TONES = mapOf(
    '0' to ToneGenerator.TONE_DTMF_0, '1' to ToneGenerator.TONE_DTMF_1, '2' to ToneGenerator.TONE_DTMF_2,
    '3' to ToneGenerator.TONE_DTMF_3, '4' to ToneGenerator.TONE_DTMF_4, '5' to ToneGenerator.TONE_DTMF_5,
    '6' to ToneGenerator.TONE_DTMF_6, '7' to ToneGenerator.TONE_DTMF_7, '8' to ToneGenerator.TONE_DTMF_8,
    '9' to ToneGenerator.TONE_DTMF_9, '*' to ToneGenerator.TONE_DTMF_S, '#' to ToneGenerator.TONE_DTMF_P,
)
