package org.example.expense_tracker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import org.example.expense_tracker.domain.model.AppSettings
import org.example.expense_tracker.domain.usecase.GetSettingsUseCase
import org.example.expense_tracker.presentation.navigation.AppNavigation
import org.example.expense_tracker.presentation.theme.ExpenseTrackerTheme
import org.example.expense_tracker.presentation.util.LocalCurrency
import org.koin.compose.viewmodel.koinViewModel

/** App-wide settings (theme + currency) observed at the root. */
class AppViewModel(getSettings: GetSettingsUseCase) : ViewModel() {
    val settings: StateFlow<AppSettings> =
        getSettings().stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
}

/** Entry point shared by Android and iOS. Koin must be started before this is called. */
@Composable
fun App() {
    val appViewModel: AppViewModel = koinViewModel()
    val settings by appViewModel.settings.collectAsStateWithLifecycle()

    ExpenseTrackerTheme(themeMode = settings.themeMode) {
        CompositionLocalProvider(LocalCurrency provides settings.currency) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                AppNavigation()
            }
        }
    }
}
