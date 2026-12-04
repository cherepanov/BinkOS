package com.github.gezimos.inkos

import androidx.appcompat.app.AppCompatActivity
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * PinShortcutActivity is declared with @android:style/Theme.Translucent.NoTitleBar.
 * AppCompatActivity.setContentView requires a Theme.AppCompat descendant and crashes
 * the launcher process when Yandex (or any app) requests CONFIRM_PIN_SHORTCUT.
 */
class PinShortcutActivityBaseTest {

    @Test
    fun pinShortcutActivityDoesNotExtendAppCompatActivity() {
        assertFalse(
            "PinShortcutActivity must not extend AppCompatActivity while using a platform translucent theme",
            AppCompatActivity::class.java.isAssignableFrom(PinShortcutActivity::class.java)
        )
    }
}
