package com.universal.autoreply.adapters.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.universal.autoreply.core.model.ContactInfo
import com.universal.autoreply.core.ports.ContactsPort

class PhoneContactsAdapter(private val context: Context) : ContactsPort {

    @Volatile private var cachedContacts: List<ContactInfo> = emptyList()
    @Volatile private var cachedNormalizedNames: Set<String> = emptySet()
    @Volatile private var cachedPhoneTails: Set<String> = emptySet()

    override fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

    private fun normalizeName(raw: String): String =
        raw.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    override fun getAllContacts(): List<ContactInfo> {
        if (!hasPermission()) return emptyList()
        val result = linkedMapOf<String, ContactInfo>()
        val normNames = mutableSetOf<String>()
        val tails = mutableSetOf<String>()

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
                    val norm = normalizeName(name)
                    val digits = phone.filter(Char::isDigit)
                    if (digits.length >= 7) tails.add(digits.takeLast(8))
                    if (name.isNotBlank() && !result.containsKey(norm)) {
                        result[norm] = ContactInfo(id = id, displayName = name, phoneNumber = phone)
                        if (norm.isNotBlank()) normNames.add(norm)
                    }
                }
            }
        }
        val list = result.values.toList()
        cachedContacts = list
        cachedNormalizedNames = normNames
        cachedPhoneTails = tails
        return list
    }

    override fun isSavedContact(senderName: String): Boolean {
        if (!hasPermission()) return false
        if (cachedContacts.isEmpty()) getAllContacts()

        val norm = normalizeName(senderName)
        if (norm.isNotBlank() && norm in cachedNormalizedNames) return true

        val digits = senderName.filter(Char::isDigit)
        if (digits.length >= 7 && digits.takeLast(8) in cachedPhoneTails) return true

        return false
    }
}
