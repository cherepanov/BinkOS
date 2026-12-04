package com.github.gezimos.inkos.ui.phone.call

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

object ContactLookup {
    data class Result(val name: String)

    fun find(context: Context, number: String): Result? {
        if (number.isBlank()) return null
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(number)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.takeIf { it.isNotBlank() }?.let { Result(it) }
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
