package org.example.expense_tracker.presentation.screen.addedit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.example.expense_tracker.domain.model.Category
import org.example.expense_tracker.domain.model.Transaction
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.domain.usecase.DeleteTransactionUseCase
import org.example.expense_tracker.domain.usecase.GetCategoriesUseCase
import org.example.expense_tracker.domain.usecase.GetTransactionByIdUseCase
import org.example.expense_tracker.domain.usecase.SaveTransactionUseCase
import org.example.expense_tracker.domain.usecase.TransactionError
import org.example.expense_tracker.domain.usecase.TransactionValidationException
import org.example.expense_tracker.domain.util.Dates
import org.example.expense_tracker.presentation.util.Money

data class AddEditUiState(
    val isEdit: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val title: String = "",
    val note: String = "",
    val date: LocalDate = Dates.today(),
    val selectedCategoryId: Long? = null,
    val allCategories: List<Category> = emptyList(),
    val amountError: String? = null,
    val categoryError: String? = null,
    val isSaving: Boolean = false,
    val createdAt: Long = 0,
) {
    val categories: List<Category> get() = allCategories.filter { it.type == type }
    val selectedCategory: Category? get() = allCategories.firstOrNull { it.id == selectedCategoryId }
}

sealed interface AddEditEvent {
    data class TypeChanged(val type: TransactionType) : AddEditEvent
    data class AmountChanged(val value: String) : AddEditEvent
    data class TitleChanged(val value: String) : AddEditEvent
    data class NoteChanged(val value: String) : AddEditEvent
    data class DateChanged(val date: LocalDate) : AddEditEvent
    data class CategorySelected(val id: Long) : AddEditEvent
    data object Save : AddEditEvent
    data object Delete : AddEditEvent
}

sealed interface AddEditEffect {
    data object Saved : AddEditEffect
    data object Deleted : AddEditEffect
    data class Error(val message: String) : AddEditEffect
}

class AddEditViewModel(
    private val transactionId: Long?,
    private val getTransactionById: GetTransactionByIdUseCase,
    private val saveTransaction: SaveTransactionUseCase,
    private val deleteTransaction: DeleteTransactionUseCase,
    getCategories: GetCategoriesUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(AddEditUiState(isEdit = transactionId != null))
    val state: StateFlow<AddEditUiState> = _state.asStateFlow()

    private val _effects = Channel<AddEditEffect>(Channel.BUFFERED)
    val effects: Flow<AddEditEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            getCategories().collect { categories -> _state.update { it.copy(allCategories = categories) } }
        }
        if (transactionId != null) {
            viewModelScope.launch {
                val existing = getTransactionById(transactionId) ?: return@launch
                _state.update {
                    it.copy(
                        type = existing.type,
                        amountText = Money.toInput(existing.amount),
                        title = existing.title,
                        note = existing.note,
                        date = existing.date,
                        selectedCategoryId = existing.category.id,
                        createdAt = existing.createdAt,
                    )
                }
            }
        }
    }

    fun onEvent(event: AddEditEvent) {
        when (event) {
            is AddEditEvent.TypeChanged -> _state.update {
                val keep = it.selectedCategory?.type == event.type
                it.copy(type = event.type, selectedCategoryId = if (keep) it.selectedCategoryId else null)
            }
            is AddEditEvent.AmountChanged -> _state.update {
                it.copy(amountText = Money.sanitizeInput(event.value), amountError = null)
            }
            is AddEditEvent.TitleChanged -> _state.update { it.copy(title = event.value.take(40)) }
            is AddEditEvent.NoteChanged -> _state.update { it.copy(note = event.value.take(120)) }
            is AddEditEvent.DateChanged -> _state.update { it.copy(date = event.date) }
            is AddEditEvent.CategorySelected -> _state.update {
                it.copy(selectedCategoryId = event.id, categoryError = null)
            }
            AddEditEvent.Save -> save()
            AddEditEvent.Delete -> delete()
        }
    }

    private fun save() {
        val s = _state.value
        if (s.isSaving) return
        val category = s.selectedCategory
        val amount = Money.parseToMinor(s.amountText)
        val amountError = if (amount <= 0) "Enter an amount greater than 0" else null
        val categoryError = if (category == null) "Choose a category" else null
        if (amountError != null || categoryError != null || category == null) {
            _state.update { it.copy(amountError = amountError, categoryError = categoryError) }
            return
        }

        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = saveTransaction(
                Transaction(
                    id = transactionId ?: 0,
                    title = s.title,
                    amount = amount,
                    type = s.type,
                    category = category,
                    date = s.date,
                    note = s.note,
                    createdAt = s.createdAt,
                )
            )
            _state.update { it.copy(isSaving = false) }
            result.fold(
                onSuccess = { _effects.send(AddEditEffect.Saved) },
                onFailure = { e ->
                    val message = when ((e as? TransactionValidationException)?.error) {
                        TransactionError.INVALID_AMOUNT -> "Enter an amount greater than 0"
                        TransactionError.MISSING_CATEGORY -> "Choose a category"
                        TransactionError.CATEGORY_TYPE_MISMATCH -> "Category doesn't match the transaction type"
                        null -> e.message ?: "Couldn't save the transaction"
                    }
                    _effects.send(AddEditEffect.Error(message))
                },
            )
        }
    }

    private fun delete() {
        val id = transactionId ?: return
        viewModelScope.launch {
            deleteTransaction(id)
            _effects.send(AddEditEffect.Deleted)
        }
    }
}
