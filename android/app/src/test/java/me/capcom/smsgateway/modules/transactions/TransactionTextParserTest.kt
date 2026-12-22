package me.capcom.smsgateway.modules.transactions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The amount and the code are read for the screen only, so what matters is that
 * they are right when they are shown and absent when they are not known.
 *
 * The samples are the shape Vodafone Cash uses, in both languages and both
 * digit sets, with the balance in them because that is the number a careless
 * pattern picks up instead of the amount.
 */
class TransactionTextParserTest {

    @Test
    fun `reads the amount from an English message`() {
        val text = "You have received EGP 250.00 from 01025846123. " +
                "Transaction ID: 884213. Your new balance is EGP 1,250.00."

        assertEquals("EGP 250.00", TransactionTextParser.amount(text))
    }

    @Test
    fun `reads the amount from an Arabic message`() {
        val text = "تم تحويل مبلغ 250.00 جنيه من 01025846123. " +
                "رقم العملية 884213. رصيدك الجديد 1,250.00 جنيه."

        assertEquals("EGP 250.00", TransactionTextParser.amount(text))
    }

    @Test
    fun `reads Arabic-Indic digits`() {
        val text = "تم استلام مبلغ ٧٥ جنيه من ٠١٠٢٥٨٤٦١٢٣. رقم العملية ١٢٣٤٥٦."

        assertEquals("EGP 75", TransactionTextParser.amount(text))
        assertEquals("123456", TransactionTextParser.code(text))
    }

    @Test
    fun `skips the balance and keeps the amount`() {
        val text = "تم تحويل مبلغ 300 جنيه. رصيدك الجديد 1,550 جنيه."

        assertEquals("EGP 300", TransactionTextParser.amount(text))
    }

    @Test
    fun `reads a transaction number and an order number`() {
        assertEquals(
            "884213",
            TransactionTextParser.code("تم تحويل مبلغ 250 جنيه. رقم العملية 884213."),
        )
        assertEquals(
            "1042",
            TransactionTextParser.code("طلبك رقم 1042 تم تأكيده."),
        )
        assertEquals(
            "552211",
            TransactionTextParser.code("Order #552211 is confirmed."),
        )
    }

    @Test
    fun `says nothing when the text carries no amount or code`() {
        val text = "شكراً لاستخدامك ماركتك."

        assertNull(TransactionTextParser.amount(text))
        assertNull(TransactionTextParser.code(text))
    }
}
