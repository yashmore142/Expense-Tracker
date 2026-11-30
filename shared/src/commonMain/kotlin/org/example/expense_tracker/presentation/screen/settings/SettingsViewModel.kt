package org.example.expense_tracker.presentation.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.example.expense_tracker.domain.model.AppSettings
import org.example.expense_tracker.domain.model.Currency
import org.example.expense_tracker.domain.model.ThemeMode
import org.example.expense_tracker.domain.usecase.ClearAllDataUseCase
import org.example.expense_tracker.domain.usecase.GetSettingsUseCase
import org.example.expense_tracker.domain.usecase.UpdateSettingsUseCase

sealed interface SettingsEvent {
    data class CurrencySelected(val currency: Currency) : SettingsEvent
    data class ThemeSelected(val mode: ThemeMode) : SettingsEvent
    data object ClearAllData : SettingsEvent
}

class SettingsViewModel(
    getSettings: GetSettingsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val clearAllData: ClearAllDataUseCase,
) : ViewModel() {

    val state: StateFlow<AppSettings> =
        getSettings().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    fun onEvent(event: SettingsEvent) {
        viewModelScope.launch {
            when (event) {
                is SettingsEvent.CurrencySelected -> updateSettings.currency(event.currency)
                is SettingsEvent.ThemeSelected -> updateSettings.themeMode(event.mode)
                SettingsEvent.ClearAllData -> {
                    clearAllData()
                    _messages.send("All data cleared")
                }
            }
        }
    }
}
