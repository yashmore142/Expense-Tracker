package org.example.expense_tracker.domain.usecase

import kotlinx.coroutines.flow.Flow
import org.example.expense_tracker.domain.model.AppSettings
import org.example.expense_tracker.domain.model.Category
import org.example.expense_tracker.domain.model.Currency
import org.example.expense_tracker.domain.model.ThemeMode
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.domain.repository.BudgetRepository
import org.example.expense_tracker.domain.repository.CategoryRepository
import org.example.expense_tracker.domain.repository.SettingsRepository
import org.example.expense_tracker.domain.repository.TransactionRepository

// ───────────── Categories ─────────────

class GetCategoriesUseCase(private val repository: CategoryRepository) {
    operator fun invoke(): Flow<List<Category>> = repository.observeCategories()
}

class AddCategoryUseCase(private val repository: CategoryRepository) {
    suspend operator fun invoke(name: String, icon: String, color: Long, type: TransactionType): Result<Unit> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Name can't be empty"))
        if (trimmed.length > 24) return Result.failure(IllegalArgumentException("Name is too long"))
        if (icon.isBlank()) return Result.failure(IllegalArgumentException("Pick an icon"))
        return runCatching { repository.add(trimmed, icon, color, type) }
    }
}

class DeleteCategoryUseCase(private val repository: CategoryRepository) {
    suspend operator fun invoke(category: Category): Result<Unit> {
        if (category.isDefault) return Result.failure(IllegalStateException("Default categories can't be deleted"))
        val usages = repository.countUsages(category.id)
        if (usages > 0) {
            return Result.failure(IllegalStateException("“${category.name}” is used by $usages transaction(s)"))
        }
        return runCatching { repository.delete(category.id) }
    }
}

// ───────────── Budgets ─────────────

class SetCategoryBudgetUseCase(private val repository: BudgetRepository) {
    /** A null or non-positive [limit] removes the budget. */
    suspend operator fun invoke(categoryId: Long, limit: Long?) {
        if (limit == null || limit <= 0) repository.removeBudget(categoryId)
        else repository.setBudget(categoryId, limit)
    }
}

class SetMonthlyBudgetUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(limit: Long?) {
        repository.setMonthlyBudget(limit?.takeIf { it > 0 })
    }
}

// ───────────── Settings ─────────────

class GetSettingsUseCase(private val repository: SettingsRepository) {
    operator fun invoke(): Flow<AppSettings> = repository.observeSettings()
}

class UpdateSettingsUseCase(private val repository: SettingsRepository) {
    suspend fun currency(currency: Currency) = repository.setCurrency(currency)
    suspend fun themeMode(mode: ThemeMode) = repository.setThemeMode(mode)
}

class ClearAllDataUseCase(
    private val transactionRepository: TransactionRepository,
    private val budgetRepository: BudgetRepository,
    private val categoryRepository: CategoryRepository,
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke() {
        transactionRepository.deleteAll()
        budgetRepository.deleteAll()
        categoryRepository.deleteCustom()
        settingsRepository.setMonthlyBudget(null)
    }
}
