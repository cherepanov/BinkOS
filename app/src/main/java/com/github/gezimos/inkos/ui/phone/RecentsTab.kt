package com.github.gezimos.inkos.ui.phone

import android.app.Activity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.gezimos.inkos.R
import com.github.gezimos.inkos.style.Theme
import com.github.gezimos.inkos.style.rememberScreenScale
import com.github.gezimos.inkos.style.scaled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun RecentsTab(
    activity: Activity,
    onRequestCallPermission: () -> Unit,
    onRequestCallLogPermission: () -> Unit,
    contentFocused: Boolean = true,
    onFocusExitUp: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val screenScale = rememberScreenScale()
    val textColor = Theme.colors.text
    var entries by remember { mutableStateOf<List<CallLogEntry>?>(null) }
    var missedOnly by remember { mutableStateOf(false) }
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    val focusMod = modifier.phoneContentFocus(contentFocused, onFocusExitUp)

    LaunchedEffect(Unit) {
        entries = withContext(Dispatchers.IO) {
            CallLogRepository(context.contentResolver).load()
        }
    }

    val list = entries
    if (list == null) {
        Text(
            text = stringResource(R.string.phone_loading),
            color = textColor,
            modifier = focusMod.padding(16.dp)
        )
        return
    }

    if (list.isEmpty()) {
        Column(modifier = focusMod.fillMaxSize().padding(16.dp)) {
            Text(text = stringResource(R.string.phone_no_recents), color = textColor, fontSize = 16.sp.scaled(screenScale))
            Text(
                text = stringResource(R.string.phone_grant_call_log),
                color = textColor,
                fontSize = 14.sp.scaled(screenScale),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clickable { onRequestCallLogPermission() }
            )
        }
        return
    }

    val filtered = if (missedOnly) list.filter { it.type == PhoneCallType.MISSED } else list

    Column(modifier = focusMod.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { missedOnly = !missedOnly }
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (missedOnly) {
                    stringResource(R.string.phone_show_all_calls)
                } else {
                    stringResource(R.string.phone_show_missed)
                },
                color = textColor,
                fontSize = 14.sp.scaled(screenScale)
            )
        }
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
            items(filtered, key = { it.id }) { entry ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (entry.number.isNotEmpty()) {
                                CallLauncher.call(activity, entry.number, onRequestCallPermission)
                            }
                        }
                        .padding(vertical = 10.dp.scaled(screenScale))
                ) {
                    Text(
                        text = entry.name ?: entry.number.ifEmpty { stringResource(R.string.phone_unknown) },
                        color = textColor,
                        fontSize = 18.sp.scaled(screenScale)
                    )
                    Text(
                        text = "${typeLabel(entry.type)} · ${dateFormat.format(Date(entry.dateMillis))}",
                        color = textColor,
                        fontSize = 13.sp.scaled(screenScale)
                    )
                }
            }
        }
    }
}

@Composable
private fun typeLabel(type: PhoneCallType): String = when (type) {
    PhoneCallType.INCOMING -> stringResource(R.string.phone_call_incoming)
    PhoneCallType.OUTGOING -> stringResource(R.string.phone_call_outgoing)
    PhoneCallType.MISSED -> stringResource(R.string.phone_call_missed)
    PhoneCallType.REJECTED -> stringResource(R.string.phone_call_rejected)
    PhoneCallType.OTHER -> stringResource(R.string.phone_call_other)
}
