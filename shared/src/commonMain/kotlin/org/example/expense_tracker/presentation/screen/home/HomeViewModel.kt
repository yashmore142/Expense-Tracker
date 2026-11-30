package org.example.expense_tracker.presentation.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.example.expense_tracker.domain.model.BudgetOverview
import org.example.expense_tracker.domain.model.CategorySpending
import org.example.expense_tracker.domain.model.MonthlySummary
import org.example.expense_tracker.domain.model.Transaction
import org.example.expense_tracker.domain.usecase.GetBudgetOverviewUseCase
import org.example.expense_tracker.domain.usecase.GetCategoryBreakdownUseCase
import org.example.expense_tracker.domain.usecase.GetRecentTransactionsUseCase
import org.example.expense_tracker.domain.usecase.GetSummaryUseCase
import org.example.expense_tracker.domain.util.Dates

data class HomeUiState(
    val month: LocalDate = Dates.startOfMonth(Dates.today()),
    val summary: MonthlySummary = MonthlySummary(),
    val breakdown: List<CategorySpending> = emptyList(),
    val recent: List<Transaction> = emptyList(),
    val budget: BudgetOverview = BudgetOverview(null, emptyList()),
    val isLoading: Boolean = true,
) {
    val monthLabel: String get() = "${Dates.monthName(month.month)} ${month.year}"
    val isCurrentMonth: Boolean get() = month == Dates.startOfMonth(Dates.today())
}

sealed interface HomeEvent {
    data object PreviousMonth : HomeEvent
    data object NextMonth : HomeEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    getSummary: GetSummaryUseCase,
    getBreakdown: GetCategoryBreakdownUseCase,
    getRecent: GetRecentTransactionsUseCase,
    getBudgetOverview: GetBudgetOverviewUseCase,
) : ViewModel() {

    private val month = MutableStateFlow(Dates.startOfMonth(Dates.today()))

    val state: StateFlow<HomeUiState> = month.flatMapLatest { m ->
        val range = Dates.monthRange(m)
        combine(
            getSummary(range),
            getBreakdown(range),
            getRecent(5),
            getBudgetOverview(m),
        ) { summary, breakdown, recent, budget ->
            HomeUiState(m, summary, breakdown, recent, budget, isLoading = false)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.PreviousMonth -> month.update { it.plus(-1, DateTimeUnit.MONTH) }
            HomeEvent.NextMonth -> month.update { it.plus(1, DateTimeUnit.MONTH) }
        }
    }
}
