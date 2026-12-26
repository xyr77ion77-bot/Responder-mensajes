package com.universal.autoreply.adapters.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.universal.autoreply.core.model.ContactInfo
import com.universal.autoreply.core.ports.ContactsPort

class PhoneContactsAdapter(private val context: Context) : ContactsPort {

    override fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

    override fun getAllContacts(): List<ContactInfo> {
        if (!hasPermission()) return emptyList()
        val result = linkedMapOf<String, ContactInfo>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val phoneIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val id = cursor.getString(idIdx).orEmpty()
                    val name = cursor.getString(nameIdx)?.trim().orEmpty()
                    val phone = cursor.getString(phoneIdx)?.trim().orEmpty()
                    val key = name.lowercase()
                    if (name.isNotBlank() && !result.containsKey(key)) {
                        result[key] = ContactInfo(id = id, displayName = name, phoneNumber = phone)
                    }
                }
            }
        }
        return result.values.toList()
    }

    override fun isSavedContact(senderName: String): Boolean {
        if (!hasPermission()) return false
        val target = senderName.trim()
        if (target.isBlank()) return false
        val digitsOnly = target.filter(Char::isDigit)

        return runCatching {
            val foundByName = context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(ContactsContract.Contacts.DISPLAY_NAME),
                "${ContactsContract.Contacts.DISPLAY_NAME} = ?",
                arrayOf(target),
                null
            )?.use { it.moveToFirst() } ?: false

            if (foundByName) return@runCatching true

            if (digitsOnly.length >= 7) {
                val tail = digitsOnly.takeLast(8)
                return@runCatching context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    val idx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    var match = false
                    while (cursor.moveToNext()) {
                        val numberDigits = cursor.getString(idx).orEmpty().filter(Char::isDigit)
                        if (numberDigits.endsWith(tail)) {
                            match = true
                            break
                        }
                    }
                    match
                } ?: false
            }
            false
        }.getOrDefault(false)
    }
}
