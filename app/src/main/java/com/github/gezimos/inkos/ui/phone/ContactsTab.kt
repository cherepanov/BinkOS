package com.github.gezimos.inkos.ui.phone

import android.app.Activity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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

@Composable
fun ContactsTab(
    activity: Activity,
    onRequestCallPermission: () -> Unit,
    contentFocused: Boolean = true,
    onFocusExitUp: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val screenScale = rememberScreenScale()
    val textColor = Theme.colors.text
    var contacts by remember { mutableStateOf<List<PhoneContact>>(emptyList()) }
    val listState = rememberLazyListState()
    val focusMod = modifier.phoneContentFocus(contentFocused, onFocusExitUp)

    LaunchedEffect(Unit) {
        contacts = withContext(Dispatchers.IO) { PhoneContactsLoader.loadWithPhones(context) }
    }

    if (contacts.isEmpty()) {
        Text(
            text = stringResource(R.string.phone_no_contacts),
            color = textColor,
            fontSize = 16.sp.scaled(screenScale),
            modifier = focusMod
                .fillMaxSize()
                .padding(16.dp)
        )
        return
    }

    LazyColumn(
        state = listState,
        modifier = focusMod.fillMaxSize().padding(horizontal = 12.dp.scaled(screenScale))
    ) {
        itemsIndexed(contacts, key = { _, c -> c.id }) { _, contact ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val number = contact.numbers.firstOrNull() ?: return@clickable
                        CallLauncher.call(activity, number, onRequestCallPermission)
                    }
                    .padding(vertical = 10.dp.scaled(screenScale))
            ) {
                Text(
                    text = contact.displayName,
                    color = textColor,
                    fontSize = 18.sp.scaled(screenScale)
                )
                contact.numbers.firstOrNull()?.let { num ->
                    Text(
                        text = num,
                        color = textColor,
                        fontSize = 14.sp.scaled(screenScale)
                    )
                }
            }
        }
    }
}
