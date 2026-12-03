package com.example.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract

data class PickedContact(
    val displayName: String,
    val phoneNumber: String
)

object ContactPickerHelper {

    fun createPhonePickerIntent(): Intent {
        return Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
    }

    fun resolvePickedPhoneContact(context: Context, contactUri: Uri): PickedContact? {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        return runCatching {
            context.contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return null
                val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val rawName = if (nameIndex >= 0) cursor.getString(nameIndex).orEmpty() else ""
                val rawNumber = if (numberIndex >= 0) cursor.getString(numberIndex).orEmpty() else ""
                val cleanedNumber = rawNumber.trim()
                if (cleanedNumber.isBlank()) return null
                PickedContact(
                    displayName = rawName.trim().ifBlank { cleanedNumber },
                    phoneNumber = cleanedNumber
                )
            }
        }.getOrNull()
    }
}
