package me.capcom.smsgateway.modules.messages.providers

import android.content.Context
import android.telephony.TelephonyManager
import me.capcom.smsgateway.helpers.PhoneHelper
import me.capcom.smsgateway.modules.encryption.EncryptionService

class PhoneNormalizer(
    private val context: Context,
    private val encryptionService: EncryptionService,
    private val countryCodeProvider: () -> String? = {
        (context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager).networkCountryIso
    },
) {
    companion object {
        /**
         * Marketak: Egyptian mobile numbers reach the app the way a person
         * dials them, 01025846123, because that is what the order holds. The
         * Egyptian mobile prefixes are 010, 011, 012 and 015 followed by eight
         * digits, which is unambiguous, so a national number is turned into
         * E.164 here, before either path below runs.
         *
         * This matters twice. On the validated path upstream parsed the number
         * against the network's country, and fell back to Russia when the
         * network named none, so an Egyptian national number was refused. On
         * the path the server's sends take, validation is skipped and the
         * number is only stripped of punctuation, so it used to go to the
         * radio as 01025846123.
         */
        private val EGYPTIAN_MOBILE = Regex("^01[0125][0-9]{8}$")

        fun egyptianE164(raw: String): String? {
            val digits = raw.filter { it.isDigit() }
            if (!EGYPTIAN_MOBILE.matches(digits)) return null
            return "+20" + digits.substring(1)
        }
    }

    suspend fun normalize(source: String, isEncrypted: Boolean, skipValidation: Boolean): String {
        val phone = if (isEncrypted) encryptionService.decrypt(source) else source

        egyptianE164(phone)?.let { return it }

        return if (skipValidation) {
            phone.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        } else {
            // Marketak: the handset is Egyptian. Upstream fell back to RU when
            // the network would not name a country, which is most of the time
            // on a phone that sits on wifi.
            PhoneHelper.filterPhoneNumber(phone, countryCodeProvider() ?: "EG")
        }
    }
}
