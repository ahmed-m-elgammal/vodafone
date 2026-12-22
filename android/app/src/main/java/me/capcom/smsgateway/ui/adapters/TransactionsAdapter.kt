package me.capcom.smsgateway.ui.adapters

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import me.capcom.smsgateway.R
import me.capcom.smsgateway.databinding.ItemTransactionBinding
import me.capcom.smsgateway.modules.transactions.TransactionDirection
import me.capcom.smsgateway.modules.transactions.TransactionEntry
import me.capcom.smsgateway.modules.transactions.TransactionStateLabels
import java.util.Calendar
import java.util.Date

class TransactionsAdapter(
    private val listener: OnItemClickListener<TransactionEntry>,
) : ListAdapter<TransactionEntry, TransactionsAdapter.TransactionViewHolder>(DiffCallback()) {

    interface OnItemClickListener<T> {
        fun onItemClick(item: T)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        return TransactionViewHolder(
            ItemTransactionBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            ),
            listener
        )
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class TransactionViewHolder(
        private val binding: ItemTransactionBinding,
        private val listener: OnItemClickListener<TransactionEntry>,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: TransactionEntry) {
            val context = binding.root.context

            binding.textDirection.text = context.getString(
                when (item.direction) {
                    TransactionDirection.MoneyIn -> R.string.transactions_money_in
                    TransactionDirection.TextOut -> R.string.transactions_text_out
                }
            )

            binding.imageDirection.setImageResource(
                when (item.direction) {
                    TransactionDirection.MoneyIn -> R.drawable.ic_arrow_in
                    TransactionDirection.TextOut -> R.drawable.ic_arrow_out
                }
            )
            binding.imageDirection.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.brand_text_primary)
            )

            // An amount the text did not carry is said, not left blank, so an
            // empty slot never reads as a zero.
            val amount = item.amount
            if (amount != null) {
                binding.textAmount.text = amount
                binding.textAmount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                binding.textAmount.setTypeface(null, Typeface.BOLD)
                binding.textAmount.setTextColor(
                    ContextCompat.getColor(context, R.color.brand_text_primary)
                )
            } else {
                binding.textAmount.text = context.getString(R.string.transactions_no_amount)
                binding.textAmount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                binding.textAmount.setTypeface(null, Typeface.NORMAL)
                binding.textAmount.setTextColor(
                    ContextCompat.getColor(context, R.color.brand_text_secondary)
                )
            }

            binding.textCode.isVisible = item.code != null
            binding.textCode.text = item.code?.let {
                context.getString(R.string.transactions_code, it)
            }

            val state = item.deliveryState
            binding.textState.text = context.getString(
                TransactionStateLabels.label(item.direction, state)
            )
            binding.textState.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, TransactionStateLabels.softColor(state))
            )
            binding.textState.setTextColor(
                ContextCompat.getColor(context, TransactionStateLabels.onSoftColor(state))
            )
            binding.viewStateRail.setBackgroundColor(
                ContextCompat.getColor(context, TransactionStateLabels.railColor(state))
            )

            binding.textPreview.text = item.text.replace('\n', ' ').trim()

            val timeFormat = android.text.format.DateFormat.getTimeFormat(context)
            binding.textTime.text = timeFormat.format(Date(item.occurredAt))

            val today = isToday(item.occurredAt)
            binding.textDate.isVisible = !today
            if (!today) {
                binding.textDate.text = android.text.format.DateFormat
                    .getMediumDateFormat(context)
                    .format(Date(item.occurredAt))
            }

            binding.root.setOnClickListener { listener.onItemClick(item) }
        }

        private fun isToday(timestamp: Long): Boolean {
            val then = Calendar.getInstance().apply { timeInMillis = timestamp }
            val now = Calendar.getInstance()
            return then.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                    then.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
        }
    }

    private class DiffCallback : DiffUtil.ItemCallback<TransactionEntry>() {
        override fun areItemsTheSame(oldItem: TransactionEntry, newItem: TransactionEntry): Boolean {
            return oldItem.id == newItem.id && oldItem.direction == newItem.direction
        }

        override fun areContentsTheSame(
            oldItem: TransactionEntry,
            newItem: TransactionEntry,
        ): Boolean {
            return oldItem == newItem
        }
    }
}
