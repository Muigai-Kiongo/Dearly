package app.mkontech.dearly.core.billing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

private val Context.brandingStore by preferencesDataStore(name = "invoice_branding")

/** How invoices look and what business details they carry. */
data class InvoiceBranding(
    val businessName: String = "",
    val tagline: String = "",
    val logoPath: String? = null,
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    /** e.g. KRA PIN or VAT number. */
    val taxId: String = "",
    /** How to pay: M-Pesa till/paybill, bank details… */
    val paymentDetails: String = "",
    val footerNote: String = "Thank you for your business!",
    val accentColor: Long = DEFAULT_ACCENT,
    val numberPrefix: String = "INV-",
    val dueDays: Int = 7,
    val showTaskDescriptions: Boolean = true
) {
    val displayName: String get() = businessName.ifBlank { "Your business" }
    fun number(id: Int): String = numberPrefix + id.toString().padStart(4, '0')

    companion object {
        const val DEFAULT_ACCENT = 0xFF00BCD4
        /** Accent colours offered in Settings. */
        val ACCENTS = listOf(
            0xFF00BCD4, 0xFF1E88E5, 0xFF3949AB, 0xFF7C4DFF, 0xFF8E24AA,
            0xFFE91E63, 0xFFF4511E, 0xFFFFB300, 0xFF43A047, 0xFF00897B, 0xFF263238
        )
        val DUE_DAY_OPTIONS = listOf(0, 7, 14, 30, 60)
    }
}

@Singleton
class InvoiceBrandingRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object K {
        val NAME = stringPreferencesKey("business_name")
        val TAGLINE = stringPreferencesKey("tagline")
        val LOGO = stringPreferencesKey("logo_path")
        val ADDRESS = stringPreferencesKey("address")
        val PHONE = stringPreferencesKey("phone")
        val EMAIL = stringPreferencesKey("email")
        val TAX = stringPreferencesKey("tax_id")
        val PAYMENT = stringPreferencesKey("payment_details")
        val FOOTER = stringPreferencesKey("footer_note")
        val ACCENT = longPreferencesKey("accent")
        val PREFIX = stringPreferencesKey("number_prefix")
        val DUE = intPreferencesKey("due_days")
        val DESCRIPTIONS = booleanPreferencesKey("show_descriptions")
    }

    val branding: Flow<InvoiceBranding> = context.brandingStore.data.map { p -> p.toBranding() }

    suspend fun current(): InvoiceBranding = branding.first()

    private fun Preferences.toBranding() = InvoiceBranding(
        businessName = this[K.NAME].orEmpty(),
        tagline = this[K.TAGLINE].orEmpty(),
        logoPath = this[K.LOGO]?.takeIf { File(it).exists() },
        address = this[K.ADDRESS].orEmpty(),
        phone = this[K.PHONE].orEmpty(),
        email = this[K.EMAIL].orEmpty(),
        taxId = this[K.TAX].orEmpty(),
        paymentDetails = this[K.PAYMENT].orEmpty(),
        footerNote = this[K.FOOTER] ?: InvoiceBranding().footerNote,
        accentColor = this[K.ACCENT] ?: InvoiceBranding.DEFAULT_ACCENT,
        numberPrefix = this[K.PREFIX] ?: InvoiceBranding().numberPrefix,
        dueDays = this[K.DUE] ?: 7,
        showTaskDescriptions = this[K.DESCRIPTIONS] ?: true
    )

    suspend fun save(b: InvoiceBranding) {
        context.brandingStore.edit { p ->
            p[K.NAME] = b.businessName.trim()
            p[K.TAGLINE] = b.tagline.trim()
            if (b.logoPath != null) p[K.LOGO] = b.logoPath else p.remove(K.LOGO)
            p[K.ADDRESS] = b.address.trim()
            p[K.PHONE] = b.phone.trim()
            p[K.EMAIL] = b.email.trim()
            p[K.TAX] = b.taxId.trim()
            p[K.PAYMENT] = b.paymentDetails.trim()
            p[K.FOOTER] = b.footerNote.trim()
            p[K.ACCENT] = b.accentColor
            p[K.PREFIX] = b.numberPrefix.trim()
            p[K.DUE] = b.dueDays
            p[K.DESCRIPTIONS] = b.showTaskDescriptions
        }
    }

    /**
     * Copies a picked image into app storage, scaled down to at most 600px,
     * and returns its path. A new file name each time so previews refresh.
     */
    suspend fun importLogo(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1200) sample *= 2
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@withContext null
            val scale = minOf(1f, 600f / maxOf(bitmap.width, bitmap.height))
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true) else bitmap

            val dir = File(context.filesDir, "branding").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "logo_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    fun deleteLogoFiles() {
        File(context.filesDir, "branding").listFiles()?.forEach { it.delete() }
    }
}
