package me.capcom.smsgateway.ui

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.DividerItemDecoration
import me.capcom.smsgateway.R
import me.capcom.smsgateway.databinding.FragmentTransactionsBinding
import me.capcom.smsgateway.modules.transactions.TransactionEntry
import me.capcom.smsgateway.modules.transactions.vm.TransactionsViewModel
import me.capcom.smsgateway.ui.adapters.TransactionsAdapter
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * Every payment text in and every confirmation text out, newest first.
 *
 * This is the only place a person can see a message that arrived and did not
 * reach the server, so the count of those sits at the top and does not scroll,
 * and one tap narrows the list to just them.
 */
class TransactionsFragment : Fragment(), TransactionsAdapter.OnItemClickListener<TransactionEntry> {

    private val viewModel: TransactionsViewModel by viewModel()
    private val adapter = TransactionsAdapter(this)

    private var _binding: FragmentTransactionsBinding? = null
    private val binding get() = _binding!!

    private var notDelivered: Int = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentTransactionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerView.adapter = adapter
        binding.recyclerView.addItemDecoration(
            DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL)
        )

        binding.cardDelivery.setOnClickListener { viewModel.toggleOnlyUndelivered() }

        binding.filterAll.isChecked = true
        binding.filterChipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            when (checkedIds.firstOrNull()) {
                R.id.filterUndelivered -> viewModel.setOnlyUndelivered(true)
                else -> viewModel.setOnlyUndelivered(false)
            }
        }

        viewModel.notDelivered.observe(viewLifecycleOwner) { count ->
            notDelivered = count
            binding.filterUndelivered.text =
                getString(R.string.transactions_filter_undelivered, count)
            bindDelivery()
        }

        viewModel.onlyUndelivered.observe(viewLifecycleOwner) { only ->
            if (binding.filterAll.isChecked == only) {
                if (only) binding.filterUndelivered.isChecked = true
                else binding.filterAll.isChecked = true
            }
            bindDelivery()
        }

        viewModel.visible.observe(viewLifecycleOwner) { rows ->
            adapter.submitList(rows)

            binding.recyclerView.isVisible = rows.isNotEmpty()
            binding.textEmpty.isVisible = rows.isEmpty()
            binding.textEmpty.setText(
                if (viewModel.onlyUndelivered.value == true) {
                    R.string.transactions_empty_undelivered
                } else {
                    R.string.transactions_empty
                }
            )
        }
    }

    /**
     * The banner: green and quiet when everything got through, red and loud
     * when something did not, with the count always spelled out.
     */
    private fun bindDelivery() {
        val context = requireContext()
        val undelivered = notDelivered > 0
        val onlyUndelivered = viewModel.onlyUndelivered.value == true

        val soft = if (undelivered) R.color.state_error_soft else R.color.state_success_soft
        val onSoft = if (undelivered) R.color.state_on_error_soft else R.color.state_on_success_soft
        val strong = if (undelivered) R.color.state_error else R.color.state_success

        binding.cardDelivery.setCardBackgroundColor(ContextCompat.getColor(context, soft))
        binding.imageDelivery.setImageResource(
            if (undelivered) R.drawable.ic_alert else R.drawable.ic_check_circle
        )
        binding.imageDelivery.imageTintList =
            ColorStateList.valueOf(ContextCompat.getColor(context, strong))

        binding.textDeliveryTitle.setTextColor(ContextCompat.getColor(context, onSoft))
        binding.textDeliveryHint.setTextColor(ContextCompat.getColor(context, onSoft))
        binding.textDeliveryAction.setTextColor(ContextCompat.getColor(context, onSoft))

        binding.textDeliveryTitle.text = if (undelivered) {
            getString(R.string.transactions_not_delivered, notDelivered)
        } else {
            getString(R.string.transactions_all_delivered)
        }
        binding.textDeliveryHint.text = if (undelivered) {
            getString(R.string.transactions_not_delivered_hint)
        } else {
            getString(R.string.transactions_all_delivered_hint)
        }

        binding.textDeliveryAction.isVisible = undelivered
        binding.textDeliveryAction.text = if (onlyUndelivered) {
            getString(R.string.transactions_show_all)
        } else {
            getString(R.string.transactions_show_undelivered)
        }

        binding.cardDelivery.isClickable = undelivered
    }

    override fun onItemClick(item: TransactionEntry) {
        TransactionDetailsSheet.newInstance(item.direction, item.id)
            .show(childFragmentManager, TransactionDetailsSheet.TAG)
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        fun newInstance() = TransactionsFragment()
    }
}
