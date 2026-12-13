package com.simflow.sms.engine

import android.Manifest
import android.content.ContentProviderOperation
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.simflow.sms.model.ContactItem

object ContactsSyncManager {

    private const val SIMFLOW_NOTE_TAG = "[SIMFlow-Sync]"

    fun hasPermissions(context: Context): Boolean {
        val read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val write = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED
        return read && write
    }

    /**
     * Syncs a batch (up to 50 contacts) into Android Contacts tagged with [SIMFlow-Sync]
     * so they can be cleanly removed later without touching user's personal contacts.
     */
    fun syncBatch(context: Context, contacts: List<ContactItem>): Int {
        if (!hasPermissions(context)) return -1
        var added = 0
        for (item in contacts.take(50)) {
            val ops = ArrayList<ContentProviderOperation>()
            val rawIndex = ops.size
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build()
            )
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawIndex)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, item.name)
                    .build()
            )
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawIndex)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, item.normalizedPhone)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                    .build()
            )
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawIndex)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Note.NOTE, SIMFLOW_NOTE_TAG)
                    .build()
            )
            try {
                context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
                added++
            } catch (_: Throwable) {
            }
        }
        return added
    }

    fun countSyncedContacts(context: Context): Int {
        if (!hasPermissions(context)) return 0
        val cursor = context.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data.RAW_CONTACT_ID),
            "${ContactsContract.Data.MIMETYPE}=? AND ${ContactsContract.CommonDataKinds.Note.NOTE}=?",
            arrayOf(ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE, SIMFLOW_NOTE_TAG),
            null
        )
        return cursor?.use { it.count } ?: 0
    }

    fun deleteAllSyncedContacts(context: Context): Int {
        if (!hasPermissions(context)) return -1
        val rawIds = mutableListOf<String>()
        context.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data.RAW_CONTACT_ID),
            "${ContactsContract.Data.MIMETYPE}=? AND ${ContactsContract.CommonDataKinds.Note.NOTE}=?",
            arrayOf(ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE, SIMFLOW_NOTE_TAG),
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                rawIds.add(cursor.getLong(0).toString())
            }
        }
        var deleted = 0
        for (rawId in rawIds) {
            deleted += context.contentResolver.delete(
                ContactsContract.RawContacts.CONTENT_URI,
                "${ContactsContract.RawContacts._ID}=?",
                arrayOf(rawId)
            )
        }
        return deleted
    }
}
