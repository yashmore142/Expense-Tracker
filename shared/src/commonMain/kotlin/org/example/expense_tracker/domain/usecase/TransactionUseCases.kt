package org.example.expense_tracker.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.example.expense_tracker.domain.model.MonthlySummary
import org.example.expense_tracker.domain.model.Transaction
import org.example.expense_tracker.domain.model.TransactionFilter
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.domain.repository.TransactionRepository
import org.example.expense_tracker.domain.util.DateRange
import org.example.expense_tracker.domain.util.Dates

class GetTransactionsUseCase(private val repository: TransactionRepository) {
    operator fun invoke(filter: TransactionFilter): Flow<List<Transaction>> =
        repository.observeTransactions(filter.copy(query = filter.query.trim()))
}

class GetRecentTransactionsUseCase(private val repository: TransactionRepository) {
    operator fun invoke(limit: Int = 5): Flow<List<Transaction>> = repository.observeRecent(limit)
}

class GetTransactionByIdUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(id: Long): Transaction? = repository.getById(id)
}

class GetSummaryUseCase(private val repository: TransactionRepository) {
    operator fun invoke(range: DateRange): Flow<MonthlySummary> =
        repository.observeTransactions(TransactionFilter(start = range.start, end = range.end))
            .map { it.toSummary() }
}

fun List<Transaction>.toSummary() = MonthlySummary(
    income = filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
    expense = filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
)

enum class TransactionError { INVALID_AMOUNT, MISSING_CATEGORY, CATEGORY_TYPE_MISMATCH }

class TransactionValidationException(val error: TransactionError) : IllegalArgumentException(error.name)

/** Validates and saves (insert or update) a transaction. */
class SaveTransactionUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(transaction: Transaction): Result<Long> {
        validate(transaction)?.let { return Result.failure(TransactionValidationException(it)) }
        val toSave = transaction.copy(
            title = transaction.title.trim().ifEmpty { transaction.category.name },
            note = transaction.note.trim(),
            createdAt = transaction.createdAt.takeIf { it > 0 } ?: Dates.nowMillis(),
        )
        return runCatching { repository.upsert(toSave) }
    }

    fun validate(transaction: Transaction): TransactionError? = when {
        transaction.amount <= 0 -> TransactionError.INVALID_AMOUNT
        transaction.category.id <= 0 -> TransactionError.MISSING_CATEGORY
        transaction.category.type != transaction.type -> TransactionError.CATEGORY_TYPE_MISMATCH
        else -> null
    }
}

class DeleteTransactionUseCase(private val repository: TransactionRepository) {
    /** Deletes and returns the deleted transaction so the UI can offer "Undo". */
    suspend operator fun invoke(id: Long): Transaction? {
        val existing = repository.getById(id) ?: return null
        repository.delete(id)
        return existing
    }
}

class RestoreTransactionUseCase(private val repository: TransactionRepository) {
    suspend operator fun invoke(transaction: Transaction) {
        repository.upsert(transaction)
    }
}
