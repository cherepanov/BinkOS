package com.github.gezimos.inkos.ui.phone

import android.content.Context
import android.provider.ContactsContract
import com.github.gezimos.inkos.BuildConfig
import com.github.gezimos.inkos.helper.ContactsHelper

object PhoneContactsLoader {
    fun loadWithPhones(context: Context): List<PhoneContact> {
        val system = loadSystem(context)
        return mergeWithTestSeeds(system, BuildConfig.SEED_TEST_CONTACTS)
    }

    /** Pure merge so seed-on/off stays unit-testable without Android. */
    internal fun mergeWithTestSeeds(
        system: List<PhoneContact>,
        seedEnabled: Boolean,
    ): List<PhoneContact> =
        if (seedEnabled) TestContacts.all + system else system

    private fun loadSystem(context: Context): List<PhoneContact> {
        if (!ContactsHelper.hasContactsPermission(context)) return emptyList()
        val byId = linkedMapOf<String, MutablePhone>()
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol).toString()
                    val name = cursor.getString(nameCol).orEmpty().ifBlank { "?" }
                    val number = cursor.getString(numCol)?.trim().orEmpty()
                    if (number.isEmpty()) continue
                    val entry = byId.getOrPut(id) { MutablePhone(id, name) }
                    if (number !in entry.numbers) entry.numbers += number
                }
            }
        } catch (_: Exception) {}
        return byId.values.map { PhoneContact(it.id, it.name, it.numbers.toList()) }
    }

    private class MutablePhone(val id: String, val name: String) {
        val numbers = mutableListOf<String>()
    }
}
