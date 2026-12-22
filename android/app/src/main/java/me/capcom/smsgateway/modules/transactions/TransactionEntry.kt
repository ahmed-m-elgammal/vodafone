package me.capcom.smsgateway.modules.transactions

/** Which way a row of the ledger went. */
enum class TransactionDirection {
    /** A text that arrived on the phone: money into the wallet. */
    MoneyIn,

    /** A text the app sent: a confirmation to a customer or a shop. */
    TextOut,
}

/** Whether a row got where it was going. Three answers, and one for old rows. */
enum class TransactionDeliveryState {
    /** It reached the server (money in), or it left the phone (text out). */
    Delivered,

    /** Still waiting: for the network, for a retry, or for the app to try. */
    Queued,

    /** It stopped trying, or it was refused. Someone has to look at this. */
    Failed,

    /** A send that was cancelled before it went. */
    Cancelled,

    /** Written before the app recorded this, so the app will not claim either. */
    Unknown,
}

/**
 * One row of the Transactions screen.
 *
 * [amount] and [code] are found in the message text for display only. The app
 * does not decide that a message is a payment, that a code is valid or that an
 * amount matches an order; that stays on the server. A null here means the text
 * did not carry one, and the row shows nothing rather than a guess.
 */
data class TransactionEntry(
    val id: String,
    val direction: TransactionDirection,
    val occurredAt: Long,
    val text: String,
    val amount: String?,
    val code: String?,
    val deliveryState: TransactionDeliveryState,
    val counterparty: String?,
    val error: String?,
    val failedAttempts: Int,
) {
    /** The count at the top of the screen counts these. */
    val isNotDelivered: Boolean
        get() = deliveryState == TransactionDeliveryState.Queued ||
                deliveryState == TransactionDeliveryState.Failed ||
                deliveryState == TransactionDeliveryState.Cancelled
}
