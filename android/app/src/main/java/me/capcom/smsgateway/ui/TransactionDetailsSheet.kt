package me.capcom.smsgateway.ui

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import me.capcom.smsgateway.R
import me.capcom.smsgateway.data.entities.OutgoingTransactionDetails
import me.capcom.smsgateway.databinding.DialogTransactionDetailsBinding
import me.capcom.smsgateway.modules.transactions.TransactionDirection
import me.capcom.smsgateway.modules.transactions.TransactionEntry
import me.capcom.smsgateway.modules.transactions.TransactionStateLabels
import me.capcom.smsgateway.modules.transactions.vm.TransactionDetailsViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import java.util.Date

/**
 * One transaction, opened from its row: the message whole and selectable,
 * exactly as it arrived or left, with the state and, if it failed, why.
 */
class TransactionDetailsSheet : BottomSheetDialogFragment() {

    private val viewModel: TransactionDetailsViewModel by viewModel()

    private var _binding: DialogTransactionDetailsBinding? = null
    private val binding get() = _binding!!

    private var entry: TransactionEntry? = null
    private var outgoing: OutgoingTransactionDetails? = null

    private val direction: TransactionDirection
        get() = TransactionDirection.valueOf(
            requireNotNull(requireArguments().getString(ARG_DIRECTION))
        )

    private val transactionId: String
        get() = requireNotNull(requireArguments().getString(ARG_ID))

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = DialogTransactionDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.buttonClose.setOnClickListener { dismiss() }

        viewModel.entry.observe(viewLifecycleOwner) {
            entry = it
            render()
        }
        viewModel.outgoing.observe(viewLifecycleOwner) {
            outgoing = it
            render()
        }

        viewModel.load(direction, transactionId)
    }

    private fun render() {
        val entry = entry ?: return
        val context = requireContext()

        val moneyIn = entry.direction == TransactionDirection.MoneyIn
        binding.textTitle.text = context.getString(
            if (moneyIn) R.string.transactions_money_in else R.string.transactions_text_out
        )

        val state = entry.deliveryState
        binding.textState.text = context.getString(
            TransactionStateLabels.label(entry.direction, state)
        )
        binding.textState.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(context, TransactionStateLabels.softColor(state))
        )
        binding.textState.setTextColor(
            ContextCompat.getColor(context, TransactionStateLabels.onSoftColor(state))
        )

        val timeFormat = android.text.format.DateFormat.getTimeFormat(context)
        val dateFormat = android.text.format.DateFormat.getMediumDateFormat(context)
        val at = Date(entry.occurredAt)
        binding.textSubtitle.text = dateFormat.format(at) + ", " + timeFormat.format(at)

        binding.textAmount.text = entry.amount
            ?: context.getString(R.string.transactions_no_amount)

        binding.rowCode.isVisible = entry.code != null
        binding.textCode.text = entry.code

        val party = if (moneyIn) {
            entry.counterparty
        } else {
            outgoing?.recipients ?: entry.counterparty
        }
        binding.rowParty.isVisible = !party.isNullOrBlank()
        binding.textPartyLabel.setText(
            if (moneyIn) R.string.transactions_detail_from else R.string.transactions_detail_to
        )
        binding.textPartyValue.text = party

        binding.rowAttempts.isVisible = entry.failedAttempts > 0
        binding.textAttempts.text = entry.failedAttempts.toString()

        val error = if (moneyIn) entry.error else outgoing?.error ?: entry.error
        binding.rowError.isVisible = !error.isNullOrBlank()
        binding.textError.text = error

        binding.textMessage.text = entry.text

        binding.textNote.setText(
            if (moneyIn) {
                R.string.transactions_detail_arrived_note
            } else {
                R.string.transactions_detail_left_note
            }
        )
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val TAG = "transaction_details"

        private const val ARG_DIRECTION = "direction"
        private const val ARG_ID = "id"

        fun newInstance(direction: TransactionDirection, id: String) =
            TransactionDetailsSheet().apply {
                arguments = Bundle().apply {
                    putString(ARG_DIRECTION, direction.name)
                    putString(ARG_ID, id)
                }
            }
    }
}
