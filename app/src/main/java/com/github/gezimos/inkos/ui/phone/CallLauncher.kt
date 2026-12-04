package com.github.gezimos.inkos.ui.phone

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.PhoneAccount
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat

/**
 * Place calls / request dialer role. Behavior adapted from Ink Phone CallLauncher (GPL-3).
 */
object CallLauncher {
    private var pendingNumber: String? = null

    fun hasCallPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
            PackageManager.PERMISSION_GRANTED

    fun call(activity: Activity, number: String, onNeedPermission: () -> Unit) {
        if (!hasCallPermission(activity)) {
            pendingNumber = number
            onNeedPermission()
            return
        }
        place(activity, Uri.fromParts(PhoneAccount.SCHEME_TEL, number, null))
    }

    fun callVoicemail(activity: Activity, onNeedPermission: () -> Unit) {
        if (!hasCallPermission(activity)) {
            onNeedPermission()
            return
        }
        place(activity, Uri.fromParts(PhoneAccount.SCHEME_VOICEMAIL, "", null))
    }

    fun consumePending(activity: Activity) {
        val number = pendingNumber ?: return
        pendingNumber = null
        if (hasCallPermission(activity)) {
            place(activity, Uri.fromParts(PhoneAccount.SCHEME_TEL, number, null))
        }
    }

    fun isDefaultDialer(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            context.getSystemService(RoleManager::class.java)
                ?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } catch (_: Exception) {
            false
        }
    }

    fun requestDefaultDialerIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val roles = context.getSystemService(RoleManager::class.java) ?: return null
        if (!roles.isRoleAvailable(RoleManager.ROLE_DIALER) || roles.isRoleHeld(RoleManager.ROLE_DIALER)) {
            return null
        }
        return roles.createRequestRoleIntent(RoleManager.ROLE_DIALER)
    }

    @Suppress("MissingPermission")
    private fun place(context: Context, uri: Uri) {
        try {
            if (hasCallPermission(context)) {
                context.getSystemService(TelecomManager::class.java)
                    ?.placeCall(uri, Bundle())
                    ?: dialFallback(context, uri)
            } else {
                dialFallback(context, uri)
            }
        } catch (_: Exception) {
            dialFallback(context, uri)
        }
    }

    private fun dialFallback(context: Context, uri: Uri) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {}
    }
}
