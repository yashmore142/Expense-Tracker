package org.example.expense_tracker.domain.model

import kotlinx.datetime.LocalDate

enum class TransactionType { INCOME, EXPENSE }

data class Category(
    val id: Long,
    val name: String,
    /** Emoji shown as the category icon. */
    val icon: String,
    /** 0xRRGGBB */
    val color: Long,
    val type: TransactionType,
    val isDefault: Boolean,
)

data class Transaction(
    val id: Long = 0,
    val title: String,
    /** Amount in minor units (paise / cents). Always positive; [type] decides the sign. */
    val amount: Long,
    val type: TransactionType,
    val category: Category,
    val date: LocalDate,
    val note: String = "",
    val createdAt: Long = 0,
)

data class TransactionFilter(
    val query: String = "",
    val type: TransactionType? = null,
    val categoryId: Long? = null,
    val start: LocalDate = LocalDate.fromEpochDays(0),
    val end: LocalDate = LocalDate.fromEpochDays(2_932_896), // 9999-12-31
)

data class Budget(
    val categoryId: Long,
    /** Monthly limit in minor units. */
    val limit: Long,
)

enum class Currency(val symbol: String, val code: String, val label: String) {
    INR("₹", "INR", "Indian Rupee"),
    USD("$", "USD", "US Dollar"),
    EUR("€", "EUR", "Euro"),
    GBP("£", "GBP", "British Pound"),
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val currency: Currency = Currency.INR,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Overall monthly budget in minor units, or null when not set. */
    val monthlyBudget: Long? = null,
)

// ───────────── Derived / summary models ─────────────

data class MonthlySummary(
    val income: Long = 0,
    val expense: Long = 0,
) {
    val balance: Long get() = income - expense
}

data class CategorySpending(
    val category: Category,
    val amount: Long,
    /** 0f..1f share of the total. */
    val fraction: Float,
)

data class BudgetStatus(
    /** null = overall monthly budget. */
    val category: Category?,
    val limit: Long,
    val spent: Long,
) {
    val fraction: Float get() = if (limit <= 0) 0f else spent.toFloat() / limit
    val remaining: Long get() = limit - spent
    val isExceeded: Boolean get() = spent > limit
}

data class BudgetOverview(
    val overall: BudgetStatus?,
    val categories: List<BudgetStatus>,
) {
    val exceeded: List<BudgetStatus>
        get() = listOfNotNull(overall?.takeIf { it.isExceeded }) + categories.filter { it.isExceeded }
}

enum class StatsPeriod { WEEK, MONTH, YEAR }

data class BarEntry(val label: String, val amount: Long)

data class Statistics(
    val periodLabel: String,
    val totalExpense: Long,
    val totalIncome: Long,
    val bars: List<BarEntry>,
    val breakdown: List<CategorySpending>,
    val averageDaily: Long,
) {
    val topCategory: CategorySpending? get() = breakdown.firstOrNull()
}
