package me.capcom.smsgateway.modules.transactions.vm

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import me.capcom.smsgateway.modules.transactions.TransactionEntry
import me.capcom.smsgateway.modules.transactions.TransactionsRepository

class TransactionsViewModel(
    repository: TransactionsRepository,
) : ViewModel() {
    private val all = repository.transactions()

    /** Everything the app knows it did not deliver. */
    val notDelivered: LiveData<Int> = repository.notDelivered

    private val _onlyUndelivered = MutableLiveData(false)
    val onlyUndelivered: LiveData<Boolean> = _onlyUndelivered

    /**
     * What the list shows. Newest first, both directions together, and the
     * filter only narrows: it never reorders, so a row does not jump around
     * while someone is reading it.
     */
    val visible: LiveData<List<TransactionEntry>> =
        MediatorLiveData<List<TransactionEntry>>().apply {
            var rows: List<TransactionEntry> = emptyList()
            var only: Boolean = false

            fun emit() {
                value = if (only) rows.filter { it.isNotDelivered } else rows
            }

            addSource(all) {
                rows = it
                emit()
            }
            addSource(_onlyUndelivered) {
                only = it == true
                emit()
            }
        }

    fun setOnlyUndelivered(only: Boolean) {
        if (_onlyUndelivered.value != only) _onlyUndelivered.value = only
    }

    fun toggleOnlyUndelivered() {
        setOnlyUndelivered(_onlyUndelivered.value != true)
    }
}
