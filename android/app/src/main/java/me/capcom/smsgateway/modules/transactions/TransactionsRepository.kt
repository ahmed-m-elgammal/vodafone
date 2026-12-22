package me.capcom.smsgateway.modules.transactions

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import me.capcom.smsgateway.data.dao.MessagesDao
import me.capcom.smsgateway.data.entities.Message
import me.capcom.smsgateway.modules.incoming.db.IncomingMessage
import me.capcom.smsgateway.modules.incoming.db.IncomingMessagesDao

/**
 * The ledger, read straight from the two tables the app already keeps.
 *
 * Received texts come from `incoming_messages` and sent texts from `message`.
 * Nothing is copied into a third place, nothing is polled, and no new work runs
 * in the background: the screen shows what the database already holds, and
 * updates when those rows change.
 */
class TransactionsRepository(
    private val messagesDao: MessagesDao,
    private val incomingMessagesDao: IncomingMessagesDao,
) {
    /** Newest first, both directions in one list. */
    fun transactions(limit: Int = LEDGER_LIMIT): LiveData<List<TransactionEntry>> {
        val result = MediatorLiveData<List<TransactionEntry>>()

        var incoming: List<TransactionEntry> = emptyList()
        var outgoing: List<TransactionEntry> = emptyList()
        var incomingLoaded = false
        var outgoingLoaded = false

        fun emit() {
            if (!incomingLoaded || !outgoingLoaded) return
            result.value = (incoming + outgoing).sortedByDescending { it.occurredAt }
        }

        result.addSource(incomingMessagesDao.selectRecentTransactions(limit)) { rows ->
            incoming = rows.map(::fromIncoming)
            incomingLoaded = true
            emit()
        }
        result.addSource(messagesDao.selectRecentTransactions(limit)) { rows ->
            outgoing = rows.map(::fromOutgoing)
            outgoingLoaded = true
            emit()
        }

        return result
    }

    /** Everything the app knows it did not deliver, in both directions. */
    val notDelivered: LiveData<Int> = MediatorLiveData<Int>().apply {
        var incoming: Int? = null
        var outgoing: Int? = null

        fun emit() {
            val received = incoming ?: return
            val sent = outgoing ?: return
            value = received + sent
        }

        addSource(incomingMessagesDao.countNotDeliveredTransactions()) {
            incoming = it
            emit()
        }
        addSource(messagesDao.countNotDeliveredTransactions()) {
            outgoing = it
            emit()
        }
    }

    fun entry(direction: TransactionDirection, id: String): LiveData<TransactionEntry?> =
        MediatorLiveData<TransactionEntry?>().apply {
            when (direction) {
                TransactionDirection.MoneyIn -> addSource(
                    incomingMessagesDao.selectTransaction(id)
                ) { row -> value = row?.let(::fromIncoming) }

                TransactionDirection.TextOut -> addSource(
                    messagesDao.selectTransaction(id)
                ) { row -> value = row?.let(::fromOutgoing) }
            }
        }

    /** Who a sent text went to, and why it failed if it did. */
    fun outgoingDetails(id: String) = messagesDao.selectOutgoingDetails(id)

    private fun fromIncoming(row: IncomingMessage): TransactionEntry {
        val text = row.contentPreview
        return TransactionEntry(
            id = row.id,
            direction = TransactionDirection.MoneyIn,
            occurredAt = row.createdAt,
            text = text,
            amount = TransactionTextParser.amount(text),
            code = TransactionTextParser.code(text),
            deliveryState = TransactionStateLabels.fromUploadState(row.uploadState),
            counterparty = row.sender,
            error = row.uploadError,
            failedAttempts = row.uploadAttempts,
        )
    }

    private fun fromOutgoing(row: Message): TransactionEntry {
        val text = row.textContent?.text ?: row.content
        return TransactionEntry(
            id = row.id,
            direction = TransactionDirection.TextOut,
            occurredAt = row.createdAt,
            text = text,
            amount = TransactionTextParser.amount(text),
            code = TransactionTextParser.code(text),
            deliveryState = TransactionStateLabels.fromMessageState(row.state),
            counterparty = null,
            error = null,
            failedAttempts = 0,
        )
    }

    companion object {
        /** How much history one screen holds. The list is a window, not an export. */
        const val LEDGER_LIMIT = 300
    }
}
