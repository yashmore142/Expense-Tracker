package org.example.expense_tracker.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.example.expense_tracker.data.mapper.toDomain
import org.example.expense_tracker.db.ExpenseDatabase
import org.example.expense_tracker.domain.model.AppSettings
import org.example.expense_tracker.domain.model.Budget
import org.example.expense_tracker.domain.model.Category
import org.example.expense_tracker.domain.model.Currency
import org.example.expense_tracker.domain.model.ThemeMode
import org.example.expense_tracker.domain.model.Transaction
import org.example.expense_tracker.domain.model.TransactionFilter
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.domain.repository.BudgetRepository
import org.example.expense_tracker.domain.repository.CategoryRepository
import org.example.expense_tracker.domain.repository.SettingsRepository
import org.example.expense_tracker.domain.repository.TransactionRepository

class SqlTransactionRepository(
    db: ExpenseDatabase,
    private val io: CoroutineDispatcher,
) : TransactionRepository {
    private val queries = db.expenseQueries

    override fun observeTransactions(filter: TransactionFilter): Flow<List<Transaction>> =
        queries.selectTransactions(
            startDay = filter.start.toEpochDays(),
            endDay = filter.end.toEpochDays(),
            type = filter.type?.name,
            categoryId = filter.categoryId,
            query = filter.query,
        ).asFlow().mapToList(io).map { rows -> rows.map { it.toDomain() } }

    override fun observeRecent(limit: Int): Flow<List<Transaction>> =
        queries.selectRecentTransactions(limit.toLong())
            .asFlow().mapToList(io).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getById(id: Long): Transaction? = withContext(io) {
        queries.selectTransactionById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun upsert(transaction: Transaction): Long = withContext(io) {
        queries.transactionWithResult {
            with(transaction) {
                if (id == 0L) {
                    queries.insertTransaction(title, amount, type.name, category.id, date.toEpochDays(), note, createdAt)
                    queries.lastInsertRowId().executeAsOne()
                } else {
                    queries.upsertTransactionWithId(id, title, amount, type.name, category.id, date.toEpochDays(), note, createdAt)
                    id
                }
            }
        }
    }

    override suspend fun delete(id: Long) = withContext(io) {
        queries.deleteTransaction(id)
        Unit
    }

    override suspend fun deleteAll() = withContext(io) {
        queries.deleteAllTransactions()
        Unit
    }
}

class SqlCategoryRepository(
    db: ExpenseDatabase,
    private val io: CoroutineDispatcher,
) : CategoryRepository {
    private val queries = db.expenseQueries

    override fun observeCategories(): Flow<List<Category>> =
        queries.selectAllCategories().asFlow().mapToList(io).map { rows -> rows.map { it.toDomain() } }

    override suspend fun add(name: String, icon: String, color: Long, type: TransactionType) = withContext(io) {
        queries.insertCategory(name, icon, color, type.name)
        Unit
    }

    override suspend fun countUsages(categoryId: Long): Long = withContext(io) {
        queries.countTransactionsForCategory(categoryId).executeAsOne()
    }

    override suspend fun delete(categoryId: Long) = withContext(io) {
        queries.transaction {
            queries.deleteBudget(categoryId)
            queries.deleteCategory(categoryId)
        }
    }

    override suspend fun deleteCustom() = withContext(io) {
        queries.deleteCustomCategories()
        Unit
    }
}

class SqlBudgetRepository(
    db: ExpenseDatabase,
    private val io: CoroutineDispatcher,
) : BudgetRepository {
    private val queries = db.expenseQueries

    override fun observeBudgets(): Flow<List<Budget>> =
        queries.selectAllBudgets().asFlow().mapToList(io).map { rows -> rows.map { Budget(it.categoryId, it.amount) } }

    override suspend fun setBudget(categoryId: Long, limit: Long) = withContext(io) {
        queries.upsertBudget(categoryId, limit)
        Unit
    }

    override suspend fun removeBudget(categoryId: Long) = withContext(io) {
        queries.deleteBudget(categoryId)
        Unit
    }

    override suspend fun deleteAll() = withContext(io) {
        queries.deleteAllBudgets()
        Unit
    }
}

/** Key/value settings persisted in the same SQLite database. */
class SqlSettingsRepository(
    db: ExpenseDatabase,
    private val io: CoroutineDispatcher,
) : SettingsRepository {
    private val queries = db.expenseQueries

    override fun observeSettings(): Flow<AppSettings> =
        queries.selectAllSettings().asFlow().mapToList(io).map { rows ->
            val map = rows.associate { it.key to it.value_ }
            AppSettings(
                currency = map[KEY_CURRENCY]?.let { runCatching { Currency.valueOf(it) }.getOrNull() } ?: Currency.INR,
                themeMode = map[KEY_THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
                monthlyBudget = map[KEY_MONTHLY_BUDGET]?.toLongOrNull(),
            )
        }

    override suspend fun setCurrency(currency: Currency) = put(KEY_CURRENCY, currency.name)

    override suspend fun setThemeMode(mode: ThemeMode) = put(KEY_THEME, mode.name)

    override suspend fun setMonthlyBudget(amount: Long?) = withContext(io) {
        if (amount == null) queries.deleteSetting(KEY_MONTHLY_BUDGET)
        else queries.upsertSetting(KEY_MONTHLY_BUDGET, amount.toString())
        Unit
    }

    private suspend fun put(key: String, value: String) = withContext(io) {
        queries.upsertSetting(key, value)
        Unit
    }

    private companion object {
        const val KEY_CURRENCY = "currency"
        const val KEY_THEME = "theme"
        const val KEY_MONTHLY_BUDGET = "monthly_budget"
    }
}
