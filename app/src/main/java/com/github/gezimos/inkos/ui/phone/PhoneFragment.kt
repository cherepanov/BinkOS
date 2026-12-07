package com.github.gezimos.inkos.ui.phone

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.github.gezimos.inkos.R
import com.github.gezimos.inkos.data.Prefs
import com.github.gezimos.inkos.helper.utils.EinkRefreshHelper
import com.github.gezimos.inkos.style.InkOSTheme
import com.github.gezimos.inkos.style.Theme
import com.github.gezimos.inkos.style.rememberScreenScale
import com.github.gezimos.inkos.style.scaled
import com.github.gezimos.inkos.ui.compose.SettingsComposable.pillHighlight
import com.github.gezimos.inkos.ui.compose.closeOnReverseLongSwipe
import com.github.gezimos.inkos.ui.compose.inkOsSafeDrawingPadding

class PhoneFragment : Fragment() {
    private val callPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) CallLauncher.consumePending(requireActivity())
    }

    private val callLogPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* reload happens on next composition / tab focus */ }

    private val contactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* DialerUI reloads contacts on next open */ }

    private val dialerRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* role may have been granted */ }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        ensureContactsPermission()
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                InkOSTheme {
                    val prefs = remember { Prefs(requireContext()) }
                    val screenScale = rememberScreenScale()
                    val textColor = Theme.colors.text
                    val bg = Theme.colors.background
                    var tab by remember { mutableIntStateOf(0) }
                    var tabsFocused by remember { mutableStateOf(false) }
                    val rootFocus = remember { FocusRequester() }
                    val tabs = listOf(
                        Icons.Rounded.Dialpad to R.string.phone_tab_dialer,
                        Icons.Rounded.People to R.string.phone_tab_contacts,
                        Icons.Rounded.History to R.string.phone_tab_recents,
                    )
                    LaunchedEffect(Unit) { rootFocus.requestFocus() }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bg)
                            .inkOsSafeDrawingPadding()
                            .focusRequester(rootFocus)
                            .focusable()
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                if (!tabsFocused) return@onPreviewKeyEvent false
                                when (event.nativeKeyEvent.keyCode) {
                                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                                        tab = (tab + tabs.lastIndex) % tabs.size
                                        true
                                    }
                                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                        tab = (tab + 1) % tabs.size
                                        true
                                    }
                                    KeyEvent.KEYCODE_DPAD_DOWN,
                                    KeyEvent.KEYCODE_DPAD_CENTER,
                                    KeyEvent.KEYCODE_ENTER -> {
                                        tabsFocused = false
                                        true
                                    }
                                    else -> false
                                }
                            }
                            .closeOnReverseLongSwipe(
                                action = com.github.gezimos.inkos.data.Constants.Action.OpenPhone,
                                prefs = prefs,
                                onClose = { findNavController().popBackStack() }
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp.scaled(screenScale)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            tabs.forEachIndexed { index, (icon, labelRes) ->
                                val selected = tab == index
                                val focused = tabsFocused && selected
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .pillHighlight(
                                            focused,
                                            inset = 2.dp,
                                            color = textColor,
                                            outerHorizontal = 4.dp,
                                            outerVertical = 4.dp,
                                        )
                                        .clickable {
                                            tab = index
                                            tabsFocused = false
                                        }
                                        .padding(vertical = 10.dp.scaled(screenScale)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = stringResource(labelRes),
                                        tint = when {
                                            focused -> bg
                                            selected -> textColor
                                            else -> textColor.copy(alpha = 0.45f)
                                        },
                                        modifier = Modifier.size(26.dp.scaled(screenScale)),
                                    )
                                }
                            }
                        }
                        val initialNumber = remember {
                            arguments?.getString("number")?.takeIf { it.isNotBlank() }
                        }
                        val onFocusExitUp = { tabsFocused = true }
                        // Keep all tabs composed so dialer number / list scroll survive tab switches.
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            PhoneTabPane(visible = tab == 0) {
                                DialerUI(
                                    activity = requireActivity(),
                                    onRequestCallPermission = {
                                        callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                                    },
                                    onRequestDefaultDialer = {
                                        CallLauncher.requestDefaultDialerIntent(requireContext())
                                            ?.let { dialerRoleLauncher.launch(it) }
                                    },
                                    initialNumber = initialNumber,
                                    contentFocused = !tabsFocused && tab == 0,
                                    onFocusExitUp = onFocusExitUp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            PhoneTabPane(visible = tab == 1) {
                                ContactsTab(
                                    activity = requireActivity(),
                                    onRequestCallPermission = {
                                        callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                                    },
                                    contentFocused = !tabsFocused && tab == 1,
                                    onFocusExitUp = onFocusExitUp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            PhoneTabPane(visible = tab == 2) {
                                RecentsTab(
                                    activity = requireActivity(),
                                    onRequestCallPermission = {
                                        callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                                    },
                                    onRequestCallLogPermission = {
                                        callLogPermissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
                                    },
                                    contentFocused = !tabsFocused && tab == 2,
                                    onFocusExitUp = onFocusExitUp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            val prefs = Prefs(requireContext())
            EinkRefreshHelper.refreshEink(
                requireContext(),
                prefs,
                null,
                prefs.einkRefreshDelay,
                useActivityRoot = true
            )
        } catch (_: Exception) {}
    }

    private fun ensureContactsPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }
}

/** Keep tab in composition; invisible tabs stay fully sized but undrawn / unfocusable / under z-order. */
@Composable
private fun PhoneTabPane(visible: Boolean, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (visible) 1f else 0f)
            .graphicsLayer {
                alpha = if (visible) 1f else 0f
                clip = true
            }
            .focusProperties { canFocus = visible }
    ) {
        content()
    }
}
