package com.github.gezimos.inkos.helper

import com.github.gezimos.inkos.data.AppListItem
import java.security.MessageDigest
import java.security.SecureRandom

/** Salted SHA-256 PIN for drawer allowlist / settings gate. */
object AllowlistPin {
    const val MIN_LEN = 4
    const val MAX_LEN = 8

    fun isValidFormat(pin: String): Boolean =
        pin.length in MIN_LEN..MAX_LEN && pin.all { it.isDigit() }

    fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hash(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun matches(pin: String, salt: String, expectedHash: String): Boolean {
        if (salt.isEmpty() || expectedHash.isEmpty()) return false
        return hash(pin, salt) == expectedHash
    }

    fun appKey(app: AppListItem): String =
        if (app.shortcutId != null) {
            "${app.activityPackage}|${app.shortcutId}|${app.user}"
        } else {
            "${app.activityPackage}|${app.user}"
        }

    fun matchesAllowlist(app: AppListItem, allowlist: Set<String>): Boolean {
        if (allowlist.isEmpty()) return false
        val key = appKey(app)
        val regular = "${app.activityPackage}|${app.user}"
        return allowlist.contains(key) ||
            allowlist.contains(regular) ||
            allowlist.contains(app.activityPackage)
    }
}
