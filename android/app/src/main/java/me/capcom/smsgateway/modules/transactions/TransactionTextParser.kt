package me.capcom.smsgateway.modules.transactions

import java.text.NumberFormat
import java.util.Locale

/**
 * Finds the amount and the code in a message so a row can show them.
 *
 * This is not a parser for money. The app never decides that a message is a
 * payment, whether a code is valid, or whether an amount matches an order: the
 * server does that, and the phone only carries the text. Everything here is for
 * the screen, and every function returns null rather than a guess, because a
 * wrong number on a row is worse than a blank one.
 */
object TransactionTextParser {

    private const val NUMBER = "([0-9][0-9,]*(?:\\.[0-9]{1,2})?)"

    /** Vodafone writes in Arabic or English, and in either digit set. */
    private fun normalizeDigits(value: String): String {
        val builder = StringBuilder(value.length)
        for (character in value) {
            val mapped = when (character) {
                in '\u0660'..'\u0669' -> '0' + (character - '\u0660')
                in '\u06F0'..'\u06F9' -> '0' + (character - '\u06F0')
                '\u066B' -> '.'
                '\u066C' -> ','
                else -> character
            }
            builder.append(mapped)
        }
        return builder.toString()
    }

    /** "EGP 250" and "250 جنيه" both count. */
    private val currencyAfter = Regex("""(?i)\b(?:EGP|LE|L\.E\.?)\s*$NUMBER""")
    private val currencyBefore = Regex("""$NUMBER\s*(?:\b(?:EGP|LE|L\.E\.?)\b|جنيه|ج\.م)""")
    private val amountOf = Regex("""(?:مبلغ|بمبلغ|amount\s+of)\s*$NUMBER""", RegexOption.IGNORE_CASE)

    /** A balance is also a number next to a currency. It is not the amount. */
    private val balanceWord = Regex("""(?i)(رصيد|balance)""")

    private val codeAfterKeyword = Regex(
        """(?i)(?:""" +
                """رقم\s+العملية|رقم\s+الطلب|رقم\s+المرجع|كود\s+العملية|""" +
                """طلبك\s*رقم|طلب\s*رقم|""" +
                """transaction(?:\s+(?:id|no\.?|number))?|trx|ref(?:erence)?|""" +
                """order(?:\s+(?:id|no\.?|number|code))?|code""" +
                """)\s*[:#]?\s*([0-9A-Za-z][0-9A-Za-z-]{3,})"""
    )

    private val codeAfterHash = Regex("""#\s*([0-9A-Za-z][0-9A-Za-z-]{3,})""")

    /**
     * The amount the message is about, as "EGP 250.00", or null.
     *
     * A number that follows a balance word is skipped: the balance in a
     * Vodafone text is not what the customer paid.
     */
    fun amount(text: String): String? {
        val normalized = normalizeDigits(text)

        val candidates = buildList {
            currencyBefore.findAll(normalized).forEach {
                add(it.range.first to it.groupValues[1])
            }
            currencyAfter.findAll(normalized).forEach {
                add(it.range.first to it.groupValues[1])
            }
        }

        val fromCurrency = candidates
            .filterNot { (index, _) -> isBalance(normalized, index) }
            .minByOrNull { (index, _) -> index }
            ?.second

        val raw = fromCurrency
            ?: amountOf.find(normalized)?.groupValues?.getOrNull(1)
            ?: return null

        return formatAmount(raw)
    }

    /** The transaction or order number the message carries, or null. */
    fun code(text: String): String? {
        val normalized = normalizeDigits(text)

        codeAfterKeyword.find(normalized)?.groupValues?.getOrNull(1)
            ?.let { if (isPlausibleCode(it)) return it }

        codeAfterHash.find(normalized)?.groupValues?.getOrNull(1)
            ?.let { if (isPlausibleCode(it)) return it }

        return null
    }

    private fun isBalance(text: String, index: Int): Boolean {
        val from = (index - 24).coerceAtLeast(0)
        return balanceWord.containsMatchIn(text.substring(from, index))
    }

    private fun isPlausibleCode(value: String): Boolean =
        value.length in 4..32 && value.any { it.isDigit() }

    private fun formatAmount(raw: String): String {
        val cleaned = raw.trim().trimEnd(',').replace(",", "")
        val number = cleaned.toDoubleOrNull() ?: return cleaned

        val hasFraction = cleaned.substringAfter('.', "").isNotEmpty()
        val format = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (hasFraction) 2 else 0
            maximumFractionDigits = 2
        }
        return "EGP " + format.format(number)
    }
}
