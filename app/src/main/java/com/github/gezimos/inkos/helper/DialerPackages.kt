package com.github.gezimos.inkos.helper

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telecom.TelecomManager

/**
 * Packages that act as phone/dialer apps. Used to hide third-party dialers from the
 * Bink OS app list so only the embedded Phone shortcut remains.
 */
object DialerPackages {
    @Volatile
    private var cached: Set<String>? = null

    fun invalidate() {
        cached = null
    }

    fun packages(context: Context): Set<String> {
        cached?.let { return it }
        val pm = context.packageManager
        val self = context.packageName
        val found = linkedSetOf(
            "com.android.dialer",
            "com.google.android.dialer",
            "com.android.incallui",
            "com.android.phone",
            "com.samsung.android.dialer",
            "com.samsung.android.incallui",
        )
        try {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            telecom?.defaultDialerPackage?.let { found.add(it) }
        } catch (_: Exception) {}
        try {
            val dial = Intent(Intent.ACTION_DIAL).apply { data = Uri.fromParts("tel", "", null) }
            @Suppress("DEPRECATION")
            val matches = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(dial, PackageManager.ResolveInfoFlags.of(0))
            } else {
                pm.queryIntentActivities(dial, 0)
            }
            matches.forEach { found.add(it.activityInfo.packageName) }
        } catch (_: Exception) {}
        try {
            val callButton = Intent(Intent.ACTION_CALL_BUTTON)
            @Suppress("DEPRECATION")
            val matches = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(callButton, PackageManager.ResolveInfoFlags.of(0))
            } else {
                pm.queryIntentActivities(callButton, 0)
            }
            matches.forEach { found.add(it.activityInfo.packageName) }
        } catch (_: Exception) {}
        found.remove(self)
        cached = found
        return found
    }

    fun isExternalDialer(context: Context, packageName: String): Boolean {
        if (packageName == context.packageName) return false
        return packageName in packages(context)
    }
}
