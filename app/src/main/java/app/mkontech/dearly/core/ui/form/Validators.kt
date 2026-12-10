package app.mkontech.dearly.core.ui.form

import android.util.Patterns

/**
 * Field checks shared by every form. Each returns an error message to show
 * under the field, or null when the value is fine.
 */
object Validators {

    /** Country code used for numbers typed in local form (07xx…). Dearly bills in KSh. */
    const val DEFAULT_COUNTRY_CODE = "254"

    fun required(value: String, field: String, minLength: Int = 1): String? = when {
        value.isBlank() -> "$field is required"
        value.trim().length < minLength -> "$field must be at least $minLength characters"
        else -> null
    }

    fun email(value: String): String? =
        if (value.isBlank() || Patterns.EMAIL_ADDRESS.matcher(value.trim()).matches()) null
        else "Enter a valid email, like name@example.com"

    fun phone(value: String): String? {
        if (value.isBlank()) return null
        val digits = value.filter { it.isDigit() }
        val allowed = value.all { it.isDigit() || it in " +-()" }
        return when {
            !allowed -> "Use digits only (spaces, + and - are fine)"
            digits.length < 9 -> "Phone number is too short"
            digits.length > 15 -> "Phone number is too long"
            else -> null
        }
    }

    /** Optional money amount: blank is fine, otherwise a positive number. */
    fun amount(value: String, field: String = "Amount", required: Boolean = false): String? {
        if (value.isBlank()) return if (required) "$field is required" else null
        val n = parseAmount(value) ?: return "Enter a number, like 2500 or 2,500.50"
        return if (n <= 0) "$field must be more than 0" else null
    }

    /** Accepts "2,500.50" and "2500". */
    fun parseAmount(value: String): Double? = value.replace(",", "").trim().toDoubleOrNull()

    /**
     * International form without the "+", for tel:/WhatsApp links:
     * "0712 345 678" → "254712345678", "+1 (555) 010-2000" → "15550102000".
     */
    fun toInternationalDigits(phone: String): String {
        val trimmed = phone.trim()
        val digits = trimmed.filter { it.isDigit() }
        return when {
            trimmed.startsWith("+") -> digits
            trimmed.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") -> DEFAULT_COUNTRY_CODE + digits.drop(1)
            digits.length == 9 -> DEFAULT_COUNTRY_CODE + digits // 712345678
            else -> digits
        }
    }

    /** Tidy display/storage form: "+254712345678". */
    fun normalizePhone(phone: String): String =
        if (phone.isBlank()) "" else "+" + toInternationalDigits(phone)
}
