package org.example.expense_tracker.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.plus
import org.example.expense_tracker.domain.model.BarEntry
import org.example.expense_tracker.domain.model.BudgetOverview
import org.example.expense_tracker.domain.model.BudgetStatus
import org.example.expense_tracker.domain.model.CategorySpending
import org.example.expense_tracker.domain.model.Statistics
import org.example.expense_tracker.domain.model.StatsPeriod
import org.example.expense_tracker.domain.model.Transaction
import org.example.expense_tracker.domain.model.TransactionFilter
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.domain.repository.BudgetRepository
import org.example.expense_tracker.domain.repository.CategoryRepository
import org.example.expense_tracker.domain.repository.SettingsRepository
import org.example.expense_tracker.domain.repository.TransactionRepository
import org.example.expense_tracker.domain.util.DateRange
import org.example.expense_tracker.domain.util.Dates

/** Groups transactions of one [TransactionType] by category, largest first. */
fun List<Transaction>.breakdown(type: TransactionType = TransactionType.EXPENSE): List<CategorySpending> {
    val relevant = filter { it.type == type }
    val total = relevant.sumOf { it.amount }
    if (total == 0L) return emptyList()
    return relevant.groupBy { it.category.id }
        .map { (_, items) ->
            val sum = items.sumOf { it.amount }
            CategorySpending(items.first().category, sum, sum.toFloat() / total)
        }
        .sortedByDescending { it.amount }
}

class GetCategoryBreakdownUseCase(private val repository: TransactionRepository) {
    operator fun invoke(
        range: DateRange,
        type: TransactionType = TransactionType.EXPENSE,
    ): Flow<List<CategorySpending>> =
        repository.observeTransactions(TransactionFilter(type = type, start = range.start, end = range.end))
            .map { it.breakdown(type) }
}

class GetStatisticsUseCase(private val repository: TransactionRepository) {

    fun rangeFor(period: StatsPeriod, anchor: LocalDate): DateRange = when (period) {
        StatsPeriod.WEEK -> Dates.weekRange(anchor)
        StatsPeriod.MONTH -> Dates.monthRange(anchor)
        StatsPeriod.YEAR -> Dates.yearRange(anchor)
    }

    fun shift(period: StatsPeriod, anchor: LocalDate, steps: Int): LocalDate = when (period) {
        StatsPeriod.WEEK -> anchor.plus(steps * 7, DateTimeUnit.DAY)
        StatsPeriod.MONTH -> Dates.startOfMonth(anchor).plus(steps, DateTimeUnit.MONTH)
        StatsPeriod.YEAR -> LocalDate(anchor.year + steps, 1, 1)
    }

    operator fun invoke(period: StatsPeriod, anchor: LocalDate): Flow<Statistics> {
        val range = rangeFor(period, anchor)
        return repository.observeTransactions(TransactionFilter(start = range.start, end = range.end))
            .map { compute(period, range, it, Dates.today()) }
    }

    internal fun compute(
        period: StatsPeriod,
        range: DateRange,
        transactions: List<Transaction>,
        today: LocalDate,
    ): Statistics {
        val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
        val totalExpense = expenses.sumOf { it.amount }
        val totalIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }

        val bars: List<BarEntry> = when (period) {
            StatsPeriod.WEEK -> (0 until 7).map { offset ->
                val day = range.start.plus(offset, DateTimeUnit.DAY)
                BarEntry(Dates.dayName(day.dayOfWeek), expenses.filter { it.date == day }.sumOf { it.amount })
            }
            StatsPeriod.MONTH -> {
                // Buckets of 7 days: 1-7, 8-14, 15-21, 22-28, 29-end
                val buckets = (range.days + 6) / 7
                (0 until buckets).map { bucket ->
                    val from = bucket * 7 + 1
                    val to = minOf(from + 6, range.days)
                    BarEntry("$from-$to", expenses.filter { it.date.day in from..to }.sumOf { it.amount })
                }
            }
            StatsPeriod.YEAR -> Month.entries.map { month ->
                BarEntry(Dates.monthName(month, short = true), expenses.filter { it.date.month == month }.sumOf { it.amount })
            }
        }

        // Days elapsed in the period (only count up to today for the current period).
        val effectiveEnd = if (today in range.start..range.end) today else range.end
        val elapsedDays = if (today < range.start) 1
        else (effectiveEnd.toEpochDays() - range.start.toEpochDays()).toInt() + 1

        val label = when (period) {
            StatsPeriod.WEEK -> "${Dates.format(range.start)} – ${Dates.format(range.end)}"
            StatsPeriod.MONTH -> "${Dates.monthName(range.start.month)} ${range.start.year}"
            StatsPeriod.YEAR -> "${range.start.year}"
        }

        return Statistics(
            periodLabel = label,
            totalExpense = totalExpense,
            totalIncome = totalIncome,
            bars = bars,
            breakdown = transactions.breakdown(TransactionType.EXPENSE),
            averageDaily = totalExpense / elapsedDays.coerceAtLeast(1),
        )
    }
}

/** Combines budgets, settings, categories and this month's expenses into budget progress. */
class GetBudgetOverviewUseCase(
    private val transactionRepository: TransactionRepository,
    private val budgetRepository: BudgetRepository,
    private val categoryRepository: CategoryRepository,
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(month: LocalDate): Flow<BudgetOverview> {
        val range = Dates.monthRange(month)
        return combine(
            transactionRepository.observeTransactions(
                TransactionFilter(type = TransactionType.EXPENSE, start = range.start, end = range.end)
            ),
            budgetRepository.observeBudgets(),
            categoryRepository.observeCategories(),
            settingsRepository.observeSettings(),
        ) { expenses, budgets, categories, settings ->
            val spentByCategory = expenses.groupBy { it.category.id }.mapValues { (_, v) -> v.sumOf { it.amount } }
            val categoryById = categories.associateBy { it.id }
            BudgetOverview(
                overall = settings.monthlyBudget?.let { BudgetStatus(null, it, expenses.sumOf { t -> t.amount }) },
                categories = budgets.mapNotNull { budget ->
                    val category = categoryById[budget.categoryId] ?: return@mapNotNull null
                    BudgetStatus(category, budget.limit, spentByCategory[budget.categoryId] ?: 0)
                }.sortedByDescending { it.fraction },
            )
        }
    }
}
