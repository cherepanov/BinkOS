package com.github.gezimos.inkos.ui.phone.call

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.github.gezimos.inkos.data.Prefs
import com.github.gezimos.inkos.helper.utils.EinkRefreshHelper
import com.github.gezimos.inkos.style.InkOSTheme
import com.github.gezimos.inkos.style.Theme
import com.github.gezimos.inkos.ui.compose.inkOsSafeDrawingPadding

class CallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            InkOSTheme {
                CallUI(
                    onFinished = { finish() },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Theme.colors.background)
                        .inkOsSafeDrawingPadding()
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            val prefs = Prefs(this)
            EinkRefreshHelper.refreshEink(this, prefs, null, prefs.einkRefreshDelay, useActivityRoot = true)
        } catch (_: Exception) {}
    }

    companion object {
        fun intent(context: Context): Intent =
            Intent(context, CallActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
