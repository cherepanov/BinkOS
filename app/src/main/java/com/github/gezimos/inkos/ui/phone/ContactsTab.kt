package com.github.gezimos.inkos.ui.phone

import android.app.Activity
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.github.gezimos.inkos.ui.compose.SettingsComposable.rowFocusIsland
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
    var selectedIndex by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        contacts = withContext(Dispatchers.IO) { PhoneContactsLoader.loadWithPhones(context) }
    }

    LaunchedEffect(contacts.size) {
        if (selectedIndex >= contacts.size) {
            selectedIndex = (contacts.size - 1).coerceAtLeast(0)
        }
    }

    LaunchedEffect(selectedIndex, contacts.size, contentFocused) {
        if (contacts.isNotEmpty() && contentFocused) {
            listState.scrollToIndexIfNeeded(selectedIndex.coerceIn(0, contacts.lastIndex))
        }
    }

    fun callSelected() {
        val contact = contacts.getOrNull(selectedIndex) ?: return
        val number = contact.numbers.firstOrNull() ?: return
        CallLauncher.call(activity, number, onRequestCallPermission)
    }

    val focusMod = modifier.phoneListContentFocus(
        contentFocused = contentFocused,
        itemCount = contacts.size,
        selectedIndex = selectedIndex,
        onSelectedIndexChange = { selectedIndex = it },
        onFocusExitUp = onFocusExitUp,
        onActivate = { callSelected() },
    )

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
        itemsIndexed(contacts, key = { _, c -> c.id }) { index, contact ->
            val active = contentFocused && index == selectedIndex
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(Modifier.rowFocusIsland(active, textIslandsShape = 1))
                    .phoneListRowClick {
                        selectedIndex = index
                        val number = contact.numbers.firstOrNull() ?: return@phoneListRowClick
                        CallLauncher.call(activity, number, onRequestCallPermission)
                    }
                    .padding(vertical = 10.dp.scaled(screenScale))
            ) {
                Text(
                    text = contact.displayName,
                    color = if (active) Theme.colors.background else textColor,
                    fontSize = 18.sp.scaled(screenScale)
                )
                contact.numbers.firstOrNull()?.let { num ->
                    Text(
                        text = num,
                        color = if (active) Theme.colors.background else textColor,
                        fontSize = 14.sp.scaled(screenScale)
                    )
                }
            }
        }
    }
}
