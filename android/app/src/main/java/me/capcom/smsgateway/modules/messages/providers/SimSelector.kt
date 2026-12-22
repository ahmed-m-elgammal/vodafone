package me.capcom.smsgateway.modules.messages.providers

import android.content.Context
import me.capcom.smsgateway.helpers.SubscriptionsHelper
import me.capcom.smsgateway.modules.messages.MessagesSettings
import me.capcom.smsgateway.modules.messages.data.SendParams

class SimSelector(
    private val context: Context,
    private val settings: MessagesSettings,
    private val slotsProvider: () -> Set<Int>? = {
        SubscriptionsHelper.selectAvailableSimSlots(context)
    },
) {
    /**
     * Marketak: every send names its SIM.
     *
     * This handset carries two Vodafone Cash wallets, one per SIM, and a text
     * that goes out on a line nobody chose is a customer told the wrong wallet
     * paid. Upstream picked a SIM whenever the request did not name one (OS
     * default, round robin, random), which is exactly the split this build must
     * not allow, so that choice is gone from this path: a send with no
     * simNumber now fails with a message the queue shows instead of leaving
     * quietly on one of the two lines.
     *
     * The SIM selection setting is still in the Settings screen and still
     * imports and exports; it no longer decides anything here.
     */
    fun select(id: Long, params: SendParams): Int? {
        val simNumber = params.simNumber
            ?: throw RuntimeException(
                "simNumber is required: every send must name the SIM slot (1-3)"
            )

        return simNumber - 1
    }
}
