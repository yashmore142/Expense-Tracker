package org.example.expense_tracker.presentation.screen.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.example.expense_tracker.domain.export.PdfExporter
import org.example.expense_tracker.domain.model.Currency
import org.example.expense_tracker.domain.model.Category
import org.example.expense_tracker.domain.model.Transaction
import org.example.expense_tracker.domain.model.TransactionFilter
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.domain.usecase.DeleteTransactionUseCase
import org.example.expense_tracker.domain.usecase.GetCategoriesUseCase
import org.example.expense_tracker.domain.usecase.GetTransactionsUseCase
import org.example.expense_tracker.domain.usecase.RestoreTransactionUseCase
import org.example.expense_tracker.domain.util.Dates
import org.example.expense_tracker.presentation.export.TransactionsReport
import org.example.expense_tracker.presentation.export.drawTransactionsReport
import org.example.expense_tracker.presentation.export.transactionsPdfFileName
import kotlin.coroutines.cancellation.CancellationException

data class DayGroup(
    val date: LocalDate,
    val transactions: List<Transaction>,
) {
    /** Net amount of the day (income − expense). */
    val net: Long = transactions.sumOf { if (it.type == TransactionType.INCOME) it.amount else -it.amount }
}

data class TransactionsUiState(
    val query: String = "",
    val type: TransactionType? = null,
    val categoryId: Long? = null,
    val categories: List<Category> = emptyList(),
    val groups: List<DayGroup> = emptyList(),
    val isLoading: Boolean = true,
) {
    val hasFilters: Boolean get() = query.isNotBlank() || type != null || categoryId != null
    val visibleCategories: List<Category> get() = if (type == null) categories else categories.filter { it.type == type }
}

sealed interface TransactionsEvent {
    data class QueryChanged(val query: String) : TransactionsEvent
    data class TypeSelected(val type: TransactionType?) : TransactionsEvent
    data class CategorySelected(val categoryId: Long?) : TransactionsEvent
    data class Delete(val transaction: Transaction) : TransactionsEvent
    data object UndoDelete : TransactionsEvent
    data object ClearFilters : TransactionsEvent
    /** Exports the currently filtered list; [currency] is the one the user has selected. */
    data class ExportPdf(val currency: Currency) : TransactionsEvent
}

sealed interface TransactionsEffect {
    data class ShowUndo(val title: String) : TransactionsEffect
    data class ShowMessage(val message: String) : TransactionsEffect
}

private data class FilterInput(val query: String, val type: TransactionType?, val categoryId: Long?)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class TransactionsViewModel(
    getTransactions: GetTransactionsUseCase,
    getCategories: GetCategoriesUseCase,
    private val deleteTransaction: DeleteTransactionUseCase,
    private val restoreTransaction: RestoreTransactionUseCase,
    private val pdfExporter: PdfExporter,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val type = MutableStateFlow<TransactionType?>(null)
    private val categoryId = MutableStateFlow<Long?>(null)

    private var lastDeleted: Transaction? = null
    private val _effects = Channel<TransactionsEffect>(Channel.BUFFERED)
    val effects: Flow<TransactionsEffect> = _effects.receiveAsFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val filtered: Flow<List<Transaction>> =
        combine(query.debounce(250), type, categoryId) { q, t, c -> FilterInput(q, t, c) }
            .distinctUntilChanged()
            .flatMapLatest { getTransactions(TransactionFilter(query = it.query, type = it.type, categoryId = it.categoryId)) }

    val state: StateFlow<TransactionsUiState> = combine(
        query, type, categoryId, getCategories(), filtered,
    ) { q, t, c, categories, transactions ->
        TransactionsUiState(
            query = q,
            type = t,
            categoryId = c,
            categories = categories,
            groups = transactions.groupBy { it.date }.map { (date, items) -> DayGroup(date, items) },
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    fun onEvent(event: TransactionsEvent) {
        when (event) {
            is TransactionsEvent.QueryChanged -> query.value = event.query
            is TransactionsEvent.TypeSelected -> {
                type.value = event.type
                // Drop a category filter that doesn't belong to the chosen type.
                val selected = state.value.categories.firstOrNull { it.id == categoryId.value }
                if (event.type != null && selected != null && selected.type != event.type) categoryId.value = null
            }
            is TransactionsEvent.CategorySelected -> categoryId.update { if (it == event.categoryId) null else event.categoryId }
            is TransactionsEvent.Delete -> viewModelScope.launch {
                lastDeleted = deleteTransaction(event.transaction.id)
                lastDeleted?.let { _effects.send(TransactionsEffect.ShowUndo(it.title)) }
            }
            TransactionsEvent.UndoDelete -> viewModelScope.launch {
                lastDeleted?.let { restoreTransaction(it) }
                lastDeleted = null
            }
            TransactionsEvent.ClearFilters -> {
                query.value = ""; type.value = null; categoryId.value = null
            }
            is TransactionsEvent.ExportPdf -> exportPdf(event.currency)
        }
    }

    private fun exportPdf(currency: Currency) {
        if (_isExporting.value) return
        val current = state.value
        val transactions = current.groups.flatMap { it.transactions }
        if (transactions.isEmpty()) {
            _effects.trySend(TransactionsEffect.ShowMessage("No transactions to export"))
            return
        }
        _isExporting.value = true
        viewModelScope.launch {
            try {
                val today = Dates.today()
                val report = TransactionsReport(transactions, currency, filterLabel(current), today)
                pdfExporter.export(transactionsPdfFileName(today)) { drawTransactionsReport(report) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _effects.send(TransactionsEffect.ShowMessage("Couldn't export PDF"))
            } finally {
                _isExporting.value = false
            }
        }
    }

    private fun filterLabel(state: TransactionsUiState): String? = listOfNotNull(
        state.type?.let { if (it == TransactionType.INCOME) "Income" else "Expense" },
        state.categories.firstOrNull { it.id == state.categoryId }?.name,
        state.query.trim().takeIf { it.isNotEmpty() }?.let { "“$it”" },
    ).joinToString(" · ").ifEmpty { null }
}
