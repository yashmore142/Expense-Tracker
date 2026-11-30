package org.example.expense_tracker.presentation.screen.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.expense_tracker.domain.model.Category
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.domain.usecase.AddCategoryUseCase
import org.example.expense_tracker.domain.usecase.DeleteCategoryUseCase
import org.example.expense_tracker.domain.usecase.GetCategoriesUseCase

data class CategoriesUiState(
    val tab: TransactionType = TransactionType.EXPENSE,
    val categories: List<Category> = emptyList(),
) {
    val visible: List<Category> get() = categories.filter { it.type == tab }
}

sealed interface CategoriesEvent {
    data class TabSelected(val type: TransactionType) : CategoriesEvent
    data class Add(val name: String, val icon: String, val color: Long, val type: TransactionType) : CategoriesEvent
    data class Delete(val category: Category) : CategoriesEvent
}

sealed interface CategoriesEffect {
    data class Message(val text: String) : CategoriesEffect
    data object Added : CategoriesEffect
}

class CategoriesViewModel(
    getCategories: GetCategoriesUseCase,
    private val addCategory: AddCategoryUseCase,
    private val deleteCategory: DeleteCategoryUseCase,
) : ViewModel() {

    private val tab = MutableStateFlow(TransactionType.EXPENSE)

    val state: StateFlow<CategoriesUiState> = combine(tab, getCategories()) { t, c -> CategoriesUiState(t, c) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoriesUiState())

    private val _effects = Channel<CategoriesEffect>(Channel.BUFFERED)
    val effects: Flow<CategoriesEffect> = _effects.receiveAsFlow()

    fun onEvent(event: CategoriesEvent) {
        when (event) {
            is CategoriesEvent.TabSelected -> tab.value = event.type
            is CategoriesEvent.Add -> viewModelScope.launch {
                addCategory(event.name, event.icon, event.color, event.type).fold(
                    onSuccess = {
                        tab.value = event.type
                        _effects.send(CategoriesEffect.Added)
                        _effects.send(CategoriesEffect.Message("“${event.name.trim()}” added"))
                    },
                    onFailure = { _effects.send(CategoriesEffect.Message(it.message ?: "Couldn't add category")) },
                )
            }
            is CategoriesEvent.Delete -> viewModelScope.launch {
                deleteCategory(event.category).fold(
                    onSuccess = { _effects.send(CategoriesEffect.Message("“${event.category.name}” deleted")) },
                    onFailure = { _effects.send(CategoriesEffect.Message(it.message ?: "Couldn't delete category")) },
                )
            }
        }
    }
}
