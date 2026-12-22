package me.capcom.smsgateway.modules.messages.providers

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneNormalizerTest {

    private fun normalizer(countryCode: String = "RU") =
        PhoneNormalizer(fakeContext(), fakeEncryptionService()) { countryCode }

    @Test
    fun e164Passthrough() = runTest {
        assertEquals(
            "+79001234567",
            normalizer().normalize("+79001234567", isEncrypted = false, skipValidation = false),
        )
    }

    @Test
    fun nationalNumberFormatsToE164() = runTest {
        assertEquals(
            "+79001234567",
            normalizer().normalize("89001234567", isEncrypted = false, skipValidation = false),
        )
    }

    @Test
    fun countryCodeProviderSeamIsUsed() = runTest {
        assertEquals(
            "+12312322334",
            normalizer("US").normalize("+1 231-232-2334", isEncrypted = false, skipValidation = false),
        )
    }

    @Test
    fun skipValidationKeepsDigitsAndSymbols() = runTest {
        assertEquals(
            "+7*123#",
            normalizer().normalize("+7*123#abc", isEncrypted = false, skipValidation = true),
        )
    }

    // Marketak: the order's phone number is the way a person dials it, and the
    // server's sends skip validation, so the national form is converted before
    // either path runs.
    @Test
    fun egyptianNationalNumberBecomesE164() = runTest {
        listOf("01025846123", "010 2584 6123").forEach { input ->
            assertEquals(
                "+201025846123",
                normalizer().normalize(input, isEncrypted = false, skipValidation = true),
            )
            assertEquals(
                "+201025846123",
                normalizer().normalize(input, isEncrypted = false, skipValidation = false),
            )
        }

        assertEquals(
            "+201112345678",
            normalizer().normalize("01112345678", isEncrypted = false, skipValidation = true),
        )
        assertEquals(
            "+201512345678",
            normalizer().normalize("01512345678", isEncrypted = false, skipValidation = true),
        )
    }

    @Test
    fun egyptianConversionLeavesOtherNumbersForTheOtherPaths() = runTest {
        assertEquals(
            "+201025846123",
            normalizer().normalize("+201025846123", isEncrypted = false, skipValidation = true),
        )
        assertEquals(
            "12345",
            normalizer().normalize("12345", isEncrypted = false, skipValidation = true),
        )
        assertEquals(
            "*123#",
            normalizer().normalize("*123#", isEncrypted = false, skipValidation = true),
        )
    }

    @Test
    fun invalidNumberThrows() = runTest {
        runCatching {
            normalizer().normalize("123456789", isEncrypted = false, skipValidation = false)
        }.exceptionOrNull()?.let { return@runTest }

        throw AssertionError("expected invalid number to throw")
    }
}
