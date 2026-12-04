package com.github.gezimos.inkos.ui.phone

import android.content.ContentResolver
import android.provider.CallLog.Calls

enum class PhoneCallType { INCOMING, OUTGOING, MISSED, REJECTED, OTHER }

data class CallLogEntry(
    val id: Long,
    val number: String,
    val name: String?,
    val type: PhoneCallType,
    val dateMillis: Long,
    val durationSeconds: Long,
)

class CallLogRepository(private val resolver: ContentResolver) {
    fun load(limit: Int = 200): List<CallLogEntry> {
        val entries = ArrayList<CallLogEntry>()
        try {
            val uri = Calls.CONTENT_URI.buildUpon()
                .appendQueryParameter(Calls.LIMIT_PARAM_KEY, limit.toString())
                .build()
            resolver.query(
                uri,
                arrayOf(Calls._ID, Calls.NUMBER, Calls.CACHED_NAME, Calls.TYPE, Calls.DATE, Calls.DURATION),
                null,
                null,
                "${Calls.DATE} DESC"
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    entries += CallLogEntry(
                        id = cursor.getLong(0),
                        number = cursor.getString(1).orEmpty(),
                        name = cursor.getString(2)?.takeIf { it.isNotBlank() },
                        type = typeOf(cursor.getInt(3)),
                        dateMillis = cursor.getLong(4),
                        durationSeconds = cursor.getLong(5),
                    )
                }
            }
        } catch (_: SecurityException) {
            // missing READ_CALL_LOG
        } catch (_: Exception) {}
        return entries
    }

    private fun typeOf(type: Int) = when (type) {
        Calls.INCOMING_TYPE, Calls.ANSWERED_EXTERNALLY_TYPE -> PhoneCallType.INCOMING
        Calls.OUTGOING_TYPE -> PhoneCallType.OUTGOING
        Calls.MISSED_TYPE -> PhoneCallType.MISSED
        Calls.REJECTED_TYPE -> PhoneCallType.REJECTED
        else -> PhoneCallType.OTHER
    }
}
