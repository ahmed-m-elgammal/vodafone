package me.capcom.smsgateway.modules.transactions

import me.capcom.smsgateway.modules.transactions.vm.TransactionDetailsViewModel
import me.capcom.smsgateway.modules.transactions.vm.TransactionsViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val transactionsModule = module {
    singleOf(::TransactionsRepository)
    viewModel { TransactionsViewModel(get()) }
    viewModel { TransactionDetailsViewModel(get()) }
}
