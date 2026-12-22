package me.capcom.smsgateway.modules.transactions

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import me.capcom.smsgateway.R
import me.capcom.smsgateway.domain.ProcessingState
import me.capcom.smsgateway.modules.incoming.db.IncomingMessageUploadState

/**
 * One place that turns a state into the three things the screen needs: the
 * words, the soft fill behind them, and the colour of the rail down the row.
 *
 * Money in and text out say different things because they mean different
 * things: a received text "reached the server", a sent text was "sent".
 */
object TransactionStateLabels {

    fun fromUploadState(state: IncomingMessageUploadState): TransactionDeliveryState =
        when (state) {
            IncomingMessageUploadState.Sent -> TransactionDeliveryState.Delivered
            IncomingMessageUploadState.Queued -> TransactionDeliveryState.Queued
            IncomingMessageUploadState.Failed -> TransactionDeliveryState.Failed
            IncomingMessageUploadState.Unknown -> TransactionDeliveryState.Unknown
        }

    fun fromMessageState(state: ProcessingState): TransactionDeliveryState =
        when (state) {
            ProcessingState.Pending -> TransactionDeliveryState.Queued
            ProcessingState.Sent,
            ProcessingState.Delivered,
            ProcessingState.Processed -> TransactionDeliveryState.Delivered
            ProcessingState.Failed -> TransactionDeliveryState.Failed
            ProcessingState.Cancelled -> TransactionDeliveryState.Cancelled
        }

    @StringRes
    fun label(direction: TransactionDirection, state: TransactionDeliveryState): Int =
        when (state) {
            TransactionDeliveryState.Delivered ->
                if (direction == TransactionDirection.MoneyIn) {
                    R.string.transactions_state_reached
                } else {
                    R.string.transactions_state_sent
                }

            TransactionDeliveryState.Queued -> R.string.transactions_state_queued
            TransactionDeliveryState.Failed -> R.string.transactions_state_failed
            TransactionDeliveryState.Cancelled -> R.string.transactions_state_cancelled
            TransactionDeliveryState.Unknown -> R.string.transactions_state_unknown
        }

    @ColorRes
    fun softColor(state: TransactionDeliveryState): Int = when (state) {
        TransactionDeliveryState.Delivered -> R.color.state_success_soft
        TransactionDeliveryState.Queued -> R.color.state_warning_soft
        TransactionDeliveryState.Failed -> R.color.state_error_soft
        TransactionDeliveryState.Cancelled -> R.color.state_neutral_soft
        TransactionDeliveryState.Unknown -> R.color.state_neutral_soft
    }

    @ColorRes
    fun onSoftColor(state: TransactionDeliveryState): Int = when (state) {
        TransactionDeliveryState.Delivered -> R.color.state_on_success_soft
        TransactionDeliveryState.Queued -> R.color.state_on_warning_soft
        TransactionDeliveryState.Failed -> R.color.state_on_error_soft
        TransactionDeliveryState.Cancelled -> R.color.state_on_neutral_soft
        TransactionDeliveryState.Unknown -> R.color.state_on_neutral_soft
    }

    @ColorRes
    fun railColor(state: TransactionDeliveryState): Int = when (state) {
        TransactionDeliveryState.Delivered -> R.color.state_success
        TransactionDeliveryState.Queued -> R.color.state_warning
        TransactionDeliveryState.Failed -> R.color.state_error
        TransactionDeliveryState.Cancelled -> R.color.state_on_neutral_soft
        TransactionDeliveryState.Unknown -> R.color.state_on_neutral_soft
    }
}
