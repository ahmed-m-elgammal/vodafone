package me.capcom.smsgateway.modules.messages.providers

import me.capcom.smsgateway.modules.messages.MessagesSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimSelectorTest {

    private fun selector(
        mode: MessagesSettings.SimSelectionMode,
        slots: Set<Int>?,
    ) = SimSelector(fakeContext(), fakeMessagesSettings(mode)) { slots }

    @Test
    fun explicitSimNumberReturnsZeroBasedSlot() {
        assertEquals(
            2,
            selector(MessagesSettings.SimSelectionMode.OSDefault, null)
                .select(123L, fakeSendParams(simNumber = 3)),
        )
    }

    @Test
    fun explicitSimNumberShortCircuitsEmptySlots() {
        assertEquals(
            0,
            selector(MessagesSettings.SimSelectionMode.RoundRobin, emptySet())
                .select(123L, fakeSendParams(simNumber = 1)),
        )
    }

    /**
     * Marketak: a send that names no SIM is refused, whatever the SIM selection
     * setting says. Two wallets live on this handset, and a text that goes out on
     * a line nobody chose cannot be taken back.
     */
    @Test
    fun missingSimNumberIsRefusedInEverySelectionMode() {
        MessagesSettings.SimSelectionMode.values().forEach { mode ->
            val ex = runCatching {
                selector(mode, setOf(0, 1)).select(1L, fakeSendParams())
            }.exceptionOrNull()

            assertTrue("expected RuntimeException for $mode but was: $ex", ex is RuntimeException)
            assertEquals(
                "simNumber is required: every send must name the SIM slot (1-3)",
                ex!!.message,
            )
        }
    }
}
