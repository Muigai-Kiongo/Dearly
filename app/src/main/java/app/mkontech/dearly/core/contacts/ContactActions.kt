package app.mkontech.dearly.core.contacts

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.content.ContextCompat
import app.mkontech.dearly.core.ui.form.Validators

/** A person picked from the phone's contacts. */
data class PickedContact(val name: String, val phone: String?, val email: String?)

/**
 * Opens the system contact picker filtered to entries with a phone number.
 * The picker grants read access to the chosen row only, so Dearly needs no
 * contacts permission.
 */
class PickPhoneContact : ActivityResultContract<Unit, Uri?>() {
    override fun createIntent(context: Context, input: Unit) =
        Intent(Intent.ACTION_PICK).setType(ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = intent?.data
}

object ContactActions {

    /** Reads name + number from a picked row; email too if contacts permission was already given. */
    fun readPickedContact(context: Context, uri: Uri): PickedContact? {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID
        )
        return try {
            context.contentResolver.query(uri, projection, null, null, null)?.use { c ->
                if (!c.moveToFirst()) return null
                val name = c.getString(0).orEmpty()
                val phone = c.getString(1)
                val contactId = c.getLong(2)
                PickedContact(name = name, phone = phone, email = lookupEmail(context, contactId))
            }
        } catch (e: SecurityException) {
            null
        }
    }

    private fun lookupEmail(context: Context, contactId: Long): String? {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        return try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS),
                "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?",
                arrayOf(contactId.toString()),
                null
            )?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (e: SecurityException) {
            null
        }
    }

    /**
     * Opens the phone's "new contact" screen pre-filled, so the user confirms
     * and saves it there. Needs no write-contacts permission.
     */
    fun saveToPhonebook(context: Context, name: String, phone: String?, email: String?, notes: String? = null) {
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.NAME, name)
            phone?.takeIf { it.isNotBlank() }?.let {
                putExtra(ContactsContract.Intents.Insert.PHONE, it)
                putExtra(ContactsContract.Intents.Insert.PHONE_TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_WORK)
            }
            email?.takeIf { it.isNotBlank() }?.let {
                putExtra(ContactsContract.Intents.Insert.EMAIL, it)
                putExtra(ContactsContract.Intents.Insert.EMAIL_TYPE, ContactsContract.CommonDataKinds.Email.TYPE_WORK)
            }
            notes?.takeIf { it.isNotBlank() }?.let { putExtra(ContactsContract.Intents.Insert.NOTES, it) }
            putExtra("finishActivityOnSaveCompleted", true) // return to Dearly after saving
        }
        launch(context, intent, "No contacts app found")
    }

    fun call(context: Context, phone: String) =
        launch(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Validators.normalizePhone(phone))), "No phone app found")

    fun sms(context: Context, phone: String) =
        launch(context, Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Validators.normalizePhone(phone))), "No messaging app found")

    /** wa.me works whether WhatsApp (or WhatsApp Business) is installed or only the browser. */
    fun whatsApp(context: Context, phone: String, message: String? = null) {
        val base = "https://wa.me/" + Validators.toInternationalDigits(phone)
        val url = if (message.isNullOrBlank()) base else base + "?text=" + Uri.encode(message)
        launch(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)), "WhatsApp isn't available")
    }

    fun email(context: Context, address: String, subject: String? = null) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(address))
            subject?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
        }
        launch(context, intent, "No email app found")
    }

    private fun launch(context: Context, intent: Intent, failure: String) {
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, failure, Toast.LENGTH_SHORT).show()
        }
    }
}
