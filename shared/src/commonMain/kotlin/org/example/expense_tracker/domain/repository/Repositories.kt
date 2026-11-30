package org.example.expense_tracker.domain.repository

import kotlinx.coroutines.flow.Flow
import org.example.expense_tracker.domain.model.AppSettings
import org.example.expense_tracker.domain.model.Budget
import org.example.expense_tracker.domain.model.Category
import org.example.expense_tracker.domain.model.Currency
import org.example.expense_tracker.domain.model.ThemeMode
import org.example.expense_tracker.domain.model.Transaction
import org.example.expense_tracker.domain.model.TransactionFilter
import org.example.expense_tracker.domain.model.TransactionType

interface TransactionRepository {
    fun observeTransactions(filter: TransactionFilter): Flow<List<Transaction>>
    fun observeRecent(limit: Int): Flow<List<Transaction>>
    suspend fun getById(id: Long): Transaction?
    /** Inserts when id == 0, otherwise replaces. Returns the row id. */
    suspend fun upsert(transaction: Transaction): Long
    suspend fun delete(id: Long)
    suspend fun deleteAll()
}

interface CategoryRepository {
    fun observeCategories(): Flow<List<Category>>
    suspend fun add(name: String, icon: String, color: Long, type: TransactionType)
    suspend fun countUsages(categoryId: Long): Long
    suspend fun delete(categoryId: Long)
    suspend fun deleteCustom()
}

interface BudgetRepository {
    fun observeBudgets(): Flow<List<Budget>>
    suspend fun setBudget(categoryId: Long, limit: Long)
    suspend fun removeBudget(categoryId: Long)
    suspend fun deleteAll()
}

interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun setCurrency(currency: Currency)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setMonthlyBudget(amount: Long?)
}
