package org.example.expense_tracker.presentation.screen.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.expense_tracker.domain.model.BudgetStatus
import org.example.expense_tracker.domain.model.Category
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.domain.usecase.GetBudgetOverviewUseCase
import org.example.expense_tracker.domain.usecase.GetCategoriesUseCase
import org.example.expense_tracker.domain.usecase.SetCategoryBudgetUseCase
import org.example.expense_tracker.domain.usecase.SetMonthlyBudgetUseCase
import org.example.expense_tracker.domain.util.Dates

/** One row per expense category; [status] is null when no budget is set. */
data class CategoryBudgetRow(val category: Category, val status: BudgetStatus?)

data class BudgetUiState(
    val monthLabel: String = "",
    val overall: BudgetStatus? = null,
    val rows: List<CategoryBudgetRow> = emptyList(),
)

sealed interface BudgetEvent {
    /** [limit] in minor units; null removes it. */
    data class SetOverall(val limit: Long?) : BudgetEvent
    data class SetCategory(val categoryId: Long, val limit: Long?) : BudgetEvent
}

class BudgetViewModel(
    getBudgetOverview: GetBudgetOverviewUseCase,
    getCategories: GetCategoriesUseCase,
    private val setCategoryBudget: SetCategoryBudgetUseCase,
    private val setMonthlyBudget: SetMonthlyBudgetUseCase,
) : ViewModel() {

    private val month = Dates.startOfMonth(Dates.today())

    val state: StateFlow<BudgetUiState> = combine(getBudgetOverview(month), getCategories()) { overview, categories ->
        val byCategory = overview.categories.associateBy { it.category?.id }
        BudgetUiState(
            monthLabel = "${Dates.monthName(month.month)} ${month.year}",
            overall = overview.overall,
            rows = categories.filter { it.type == TransactionType.EXPENSE }
                .map { CategoryBudgetRow(it, byCategory[it.id]) }
                .sortedWith(compareByDescending<CategoryBudgetRow> { it.status != null }.thenByDescending { it.status?.fraction ?: 0f }),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetUiState())

    fun onEvent(event: BudgetEvent) {
        viewModelScope.launch {
            when (event) {
                is BudgetEvent.SetOverall -> setMonthlyBudget(event.limit)
                is BudgetEvent.SetCategory -> setCategoryBudget(event.categoryId, event.limit)
            }
        }
    }
}
