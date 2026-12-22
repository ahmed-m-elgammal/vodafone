package me.capcom.smsgateway.data.entities

/**
 * The parts of an outgoing message that live on its recipients rather than on
 * the message row: who it went to, and the first error any of them recorded.
 */
data class OutgoingTransactionDetails(
    val recipients: String?,
    val error: String?,
)
