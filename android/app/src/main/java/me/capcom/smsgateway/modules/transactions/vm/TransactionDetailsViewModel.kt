package me.capcom.smsgateway.modules.transactions.vm

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.ViewModel
import me.capcom.smsgateway.data.entities.OutgoingTransactionDetails
import me.capcom.smsgateway.modules.transactions.TransactionDirection
import me.capcom.smsgateway.modules.transactions.TransactionEntry
import me.capcom.smsgateway.modules.transactions.TransactionsRepository

class TransactionDetailsViewModel(
    private val repository: TransactionsRepository,
) : ViewModel() {
    private val _entry = MediatorLiveData<TransactionEntry?>()
    val entry: LiveData<TransactionEntry?> = _entry

    private val _outgoing = MediatorLiveData<OutgoingTransactionDetails?>()
    val outgoing: LiveData<OutgoingTransactionDetails?> = _outgoing

    private var loaded = false

    fun load(direction: TransactionDirection, id: String) {
        if (loaded) return
        loaded = true

        _entry.addSource(repository.entry(direction, id)) { row ->
            _entry.value = row
        }

        if (direction == TransactionDirection.TextOut) {
            _outgoing.addSource(repository.outgoingDetails(id)) { details ->
                _outgoing.value = details
            }
        }
    }
}
