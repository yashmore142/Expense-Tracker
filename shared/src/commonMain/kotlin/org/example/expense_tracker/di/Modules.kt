package org.example.expense_tracker.di

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import org.example.expense_tracker.AppViewModel
import org.example.expense_tracker.data.local.createDatabase
import org.example.expense_tracker.data.repository.SqlBudgetRepository
import org.example.expense_tracker.data.repository.SqlCategoryRepository
import org.example.expense_tracker.data.repository.SqlSettingsRepository
import org.example.expense_tracker.data.repository.SqlTransactionRepository
import org.example.expense_tracker.domain.repository.BudgetRepository
import org.example.expense_tracker.domain.repository.CategoryRepository
import org.example.expense_tracker.domain.repository.SettingsRepository
import org.example.expense_tracker.domain.repository.TransactionRepository
import org.example.expense_tracker.domain.usecase.AddCategoryUseCase
import org.example.expense_tracker.domain.usecase.ClearAllDataUseCase
import org.example.expense_tracker.domain.usecase.DeleteCategoryUseCase
import org.example.expense_tracker.domain.usecase.DeleteTransactionUseCase
import org.example.expense_tracker.domain.usecase.GetBudgetOverviewUseCase
import org.example.expense_tracker.domain.usecase.GetCategoriesUseCase
import org.example.expense_tracker.domain.usecase.GetCategoryBreakdownUseCase
import org.example.expense_tracker.domain.usecase.GetRecentTransactionsUseCase
import org.example.expense_tracker.domain.usecase.GetSettingsUseCase
import org.example.expense_tracker.domain.usecase.GetStatisticsUseCase
import org.example.expense_tracker.domain.usecase.GetSummaryUseCase
import org.example.expense_tracker.domain.usecase.GetTransactionByIdUseCase
import org.example.expense_tracker.domain.usecase.GetTransactionsUseCase
import org.example.expense_tracker.domain.usecase.RestoreTransactionUseCase
import org.example.expense_tracker.domain.usecase.SaveTransactionUseCase
import org.example.expense_tracker.domain.usecase.SetCategoryBudgetUseCase
import org.example.expense_tracker.domain.usecase.SetMonthlyBudgetUseCase
import org.example.expense_tracker.domain.usecase.UpdateSettingsUseCase
import org.example.expense_tracker.presentation.screen.addedit.AddEditViewModel
import org.example.expense_tracker.presentation.screen.budget.BudgetViewModel
import org.example.expense_tracker.presentation.screen.categories.CategoriesViewModel
import org.example.expense_tracker.presentation.screen.home.HomeViewModel
import org.example.expense_tracker.presentation.screen.settings.SettingsViewModel
import org.example.expense_tracker.presentation.screen.stats.StatsViewModel
import org.example.expense_tracker.presentation.screen.transactions.TransactionsViewModel
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

val dataModule = module {
    single<CoroutineDispatcher> { Dispatchers.IO }
    single { createDatabase(get()) }
    singleOf(::SqlTransactionRepository) bind TransactionRepository::class
    singleOf(::SqlCategoryRepository) bind CategoryRepository::class
    singleOf(::SqlBudgetRepository) bind BudgetRepository::class
    singleOf(::SqlSettingsRepository) bind SettingsRepository::class
}

val domainModule = module {
    factoryOf(::GetTransactionsUseCase)
    factoryOf(::GetRecentTransactionsUseCase)
    factoryOf(::GetTransactionByIdUseCase)
    factoryOf(::GetSummaryUseCase)
    factoryOf(::SaveTransactionUseCase)
    factoryOf(::DeleteTransactionUseCase)
    factoryOf(::RestoreTransactionUseCase)
    factoryOf(::GetCategoryBreakdownUseCase)
    factoryOf(::GetStatisticsUseCase)
    factoryOf(::GetBudgetOverviewUseCase)
    factoryOf(::GetCategoriesUseCase)
    factoryOf(::AddCategoryUseCase)
    factoryOf(::DeleteCategoryUseCase)
    factoryOf(::SetCategoryBudgetUseCase)
    factoryOf(::SetMonthlyBudgetUseCase)
    factoryOf(::GetSettingsUseCase)
    factoryOf(::UpdateSettingsUseCase)
    factoryOf(::ClearAllDataUseCase)
}

val presentationModule = module {
    viewModelOf(::AppViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::TransactionsViewModel)
    viewModelOf(::StatsViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::CategoriesViewModel)
    viewModelOf(::BudgetViewModel)
    viewModel { (transactionId: Long?) -> AddEditViewModel(transactionId, get(), get(), get(), get()) }
}

/**
 * Starts Koin once. [platformModule] must provide a
 * [org.example.expense_tracker.data.local.DriverFactory] and a
 * [org.example.expense_tracker.domain.export.PdfExporter].
 */
fun initKoin(platformModule: Module) {
    if (KoinPlatformTools.defaultContext().getOrNull() != null) return
    startKoin {
        modules(platformModule, dataModule, domainModule, presentationModule)
    }
}
