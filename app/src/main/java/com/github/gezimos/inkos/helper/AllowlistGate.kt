package com.github.gezimos.inkos.helper

import android.widget.Toast
import androidx.fragment.app.Fragment
import com.github.gezimos.inkos.MainViewModel
import com.github.gezimos.inkos.R
import com.github.gezimos.inkos.data.Prefs
import com.github.gezimos.inkos.ui.dialogs.ComposeDialogManager

/**
 * PIN gate for Settings / Quick Menu while app allowlist mode is on.
 * Session stays unlocked until [MainViewModel.clearAllowlistSession].
 */
object AllowlistGate {

    fun runWithUnlock(
        fragment: Fragment,
        prefs: Prefs,
        viewModel: MainViewModel,
        dialogManager: ComposeDialogManager,
        onUnlocked: () -> Unit,
    ) {
        if (!prefs.appAllowlistEnabled) {
            onUnlocked()
            return
        }
        if (viewModel.allowlistSessionUnlocked) {
            onUnlocked()
            return
        }
        if (!prefs.hasAppAllowlistPin) {
            onUnlocked()
            return
        }
        dialogManager.showPinDialog(fragment.getString(R.string.protected_enter_pin)) { pin ->
            if (!AllowlistPin.isValidFormat(pin) ||
                !AllowlistPin.matches(pin, prefs.appAllowlistPinSalt, prefs.appAllowlistPinHash)
            ) {
                Toast.makeText(fragment.requireContext(), R.string.protected_pin_wrong, Toast.LENGTH_SHORT).show()
                return@showPinDialog
            }
            viewModel.unlockAllowlistSession()
            // Already posted by showPinDialog; safe to open settings / next sheet here.
            onUnlocked()
        }
    }
}
