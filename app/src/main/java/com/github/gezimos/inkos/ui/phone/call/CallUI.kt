package com.github.gezimos.inkos.ui.phone.call

import android.view.KeyEvent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.gezimos.inkos.R
import com.github.gezimos.inkos.style.Theme
import com.github.gezimos.inkos.style.rememberScreenScale
import com.github.gezimos.inkos.style.scaled

@Composable
fun CallUI(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val screenScale = rememberScreenScale()
    val textColor = Theme.colors.text
    var model by remember { mutableStateOf(CallManager.model()) }
    val focus = remember { FocusRequester() }

    DisposableEffect(Unit) {
        val listener = {
            model = CallManager.model()
            if (model is CallScreenModel.Idle) onFinished()
        }
        CallManager.addListener(listener)
        focus.requestFocus()
        onDispose { CallManager.removeListener(listener) }
    }

    fun primaryId(): String? = when (val m = model) {
        is CallScreenModel.Incoming -> m.call.id
        is CallScreenModel.Waiting -> m.incoming.id
        is CallScreenModel.InCall -> m.primary.id
        is CallScreenModel.Ended -> m.call.id
        is CallScreenModel.SelectAccount -> m.call.id
        CallScreenModel.Idle -> null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_CALL, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        when (val m = model) {
                            is CallScreenModel.Incoming -> CallManager.answer(m.call.id)
                            is CallScreenModel.Waiting -> CallManager.answer(m.incoming.id)
                            is CallScreenModel.InCall -> {} // keep focus for other keys
                            is CallScreenModel.Ended -> {
                                CallManager.clearEnded()
                                onFinished()
                            }
                            else -> {}
                        }
                        true
                    }
                    KeyEvent.KEYCODE_ENDCALL, KeyEvent.KEYCODE_BACK -> {
                        when (val m = model) {
                            is CallScreenModel.Incoming -> CallManager.reject(m.call.id)
                            is CallScreenModel.Waiting -> CallManager.reject(m.incoming.id)
                            is CallScreenModel.InCall -> CallManager.hangUp(m.primary.id)
                            is CallScreenModel.Ended -> {
                                CallManager.clearEnded()
                                onFinished()
                            }
                            else -> onFinished()
                        }
                        true
                    }
                    else -> false
                }
            }
            .padding(24.dp.scaled(screenScale)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (val m = model) {
            is CallScreenModel.Incoming -> {
                TitleBlock(m.call, stringResource(R.string.phone_incoming_call), screenScale, textColor)
                Box(modifier = Modifier.height(24.dp))
                ActionRow(
                    primary = stringResource(R.string.phone_answer) to { CallManager.answer(m.call.id) },
                    secondary = stringResource(R.string.phone_decline) to { CallManager.reject(m.call.id) },
                    textColor = textColor,
                    screenScale = screenScale,
                )
            }
            is CallScreenModel.Waiting -> {
                TitleBlock(m.incoming, stringResource(R.string.phone_call_waiting), screenScale, textColor)
                Box(modifier = Modifier.height(24.dp))
                ActionRow(
                    primary = stringResource(R.string.phone_answer) to {
                        CallManager.endAndAnswer(m.incoming.id, m.current.id)
                    },
                    secondary = stringResource(R.string.phone_decline) to { CallManager.reject(m.incoming.id) },
                    textColor = textColor,
                    screenScale = screenScale,
                )
            }
            is CallScreenModel.InCall -> {
                val minutes = CallPresenter.elapsedMinutes(m.primary, System.currentTimeMillis())
                val status = when (m.primary.phase) {
                    CallPhase.DIALING, CallPhase.CONNECTING, CallPhase.NEW ->
                        stringResource(R.string.call_status_calling)
                    CallPhase.HOLDING -> stringResource(R.string.phone_on_hold)
                    else -> minutes?.let { stringResource(R.string.phone_minutes_fmt, it) }
                        ?: stringResource(R.string.call_status_ongoing)
                }
                TitleBlock(m.primary, status, screenScale, textColor)
                Box(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CallButton(
                        label = if (m.audio.muted) stringResource(R.string.phone_unmute)
                        else stringResource(R.string.phone_mute),
                        onClick = { CallManager.setMuted(!m.audio.muted) },
                        textColor = textColor,
                        screenScale = screenScale,
                    )
                    CallButton(
                        label = if (m.audio.route == AudioRoute.SPEAKER) {
                            stringResource(R.string.phone_earpiece)
                        } else {
                            stringResource(R.string.phone_speaker)
                        },
                        onClick = {
                            CallManager.setRoute(
                                if (m.audio.route == AudioRoute.SPEAKER) AudioRoute.EARPIECE
                                else AudioRoute.SPEAKER
                            )
                        },
                        textColor = textColor,
                        screenScale = screenScale,
                    )
                    if (m.canHold) {
                        CallButton(
                            label = if (m.primary.phase == CallPhase.HOLDING) {
                                stringResource(R.string.phone_resume)
                            } else {
                                stringResource(R.string.phone_hold)
                            },
                            onClick = { CallManager.toggleHold(m.primary.id) },
                            textColor = textColor,
                            screenScale = screenScale,
                        )
                    }
                    if (m.canSwap && m.held != null) {
                        CallButton(
                            label = stringResource(R.string.phone_swap),
                            onClick = { CallManager.swap(m.held.id) },
                            textColor = textColor,
                            screenScale = screenScale,
                        )
                    }
                    if (m.canMerge && m.held != null) {
                        CallButton(
                            label = stringResource(R.string.phone_merge),
                            onClick = { CallManager.merge(m.primary.id, m.held.id) },
                            textColor = textColor,
                            screenScale = screenScale,
                        )
                    }
                }
                Box(modifier = Modifier.height(24.dp))
                CallButton(
                    label = stringResource(R.string.phone_hang_up),
                    onClick = { CallManager.hangUp(m.primary.id) },
                    textColor = textColor,
                    screenScale = screenScale,
                    large = true,
                )
            }
            is CallScreenModel.Ended -> {
                TitleBlock(m.call, stringResource(R.string.phone_call_ended), screenScale, textColor)
                Box(modifier = Modifier.height(24.dp))
                CallButton(
                    label = stringResource(android.R.string.ok),
                    onClick = {
                        CallManager.clearEnded()
                        onFinished()
                    },
                    textColor = textColor,
                    screenScale = screenScale,
                    large = true,
                )
            }
            is CallScreenModel.SelectAccount -> {
                TitleBlock(m.call, stringResource(R.string.phone_select_sim), screenScale, textColor)
            }
            CallScreenModel.Idle -> {
                Text(
                    text = stringResource(R.string.phone_no_active_call),
                    color = textColor,
                    modifier = Modifier.clickable(onClick = onFinished)
                )
            }
        }
        // silence unused warning for primaryId helper used by future keypad
        @Suppress("UNUSED_VARIABLE")
        val _id = primaryId()
    }
}

@Composable
private fun TitleBlock(
    call: CallSnapshot,
    status: String,
    screenScale: Float,
    textColor: androidx.compose.ui.graphics.Color,
) {
    Text(
        text = call.title ?: stringResource(R.string.phone_unknown),
        color = textColor,
        fontSize = 28.sp.scaled(screenScale),
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
    Text(
        text = status,
        color = textColor,
        fontSize = 16.sp.scaled(screenScale),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun ActionRow(
    primary: Pair<String, () -> Unit>,
    secondary: Pair<String, () -> Unit>,
    textColor: androidx.compose.ui.graphics.Color,
    screenScale: Float,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        CallButton(primary.first, primary.second, textColor, screenScale, large = true)
        CallButton(secondary.first, secondary.second, textColor, screenScale, large = true)
    }
}

@Composable
private fun CallButton(
    label: String,
    onClick: () -> Unit,
    textColor: androidx.compose.ui.graphics.Color,
    screenScale: Float,
    large: Boolean = false,
) {
    Text(
        text = label,
        color = textColor,
        fontWeight = FontWeight.Bold,
        fontSize = if (large) 20.sp.scaled(screenScale) else 14.sp.scaled(screenScale),
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(12.dp.scaled(screenScale))
    )
}
