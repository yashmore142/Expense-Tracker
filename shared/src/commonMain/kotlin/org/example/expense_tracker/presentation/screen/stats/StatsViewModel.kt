package org.example.expense_tracker.presentation.screen.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import org.example.expense_tracker.domain.model.Statistics
import org.example.expense_tracker.domain.model.StatsPeriod
import org.example.expense_tracker.domain.usecase.GetStatisticsUseCase
import org.example.expense_tracker.domain.util.Dates

data class StatsUiState(
    val period: StatsPeriod = StatsPeriod.MONTH,
    val anchor: LocalDate = Dates.today(),
    val stats: Statistics? = null,
    val canGoNext: Boolean = false,
)

sealed interface StatsEvent {
    data class PeriodChanged(val period: StatsPeriod) : StatsEvent
    data object Previous : StatsEvent
    data object Next : StatsEvent
}

private data class Selection(val period: StatsPeriod, val anchor: LocalDate)

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(
    private val getStatistics: GetStatisticsUseCase,
) : ViewModel() {

    private val selection = MutableStateFlow(Selection(StatsPeriod.MONTH, Dates.today()))

    val state: StateFlow<StatsUiState> = selection.flatMapLatest { sel ->
        getStatistics(sel.period, sel.anchor).map { stats ->
            val nextRange = getStatistics.rangeFor(sel.period, getStatistics.shift(sel.period, sel.anchor, 1))
            StatsUiState(sel.period, sel.anchor, stats, canGoNext = nextRange.start <= Dates.today())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun onEvent(event: StatsEvent) {
        when (event) {
            is StatsEvent.PeriodChanged -> selection.value = Selection(event.period, Dates.today())
            StatsEvent.Previous -> selection.update { it.copy(anchor = getStatistics.shift(it.period, it.anchor, -1)) }
            StatsEvent.Next -> selection.update { it.copy(anchor = getStatistics.shift(it.period, it.anchor, 1)) }
        }
    }
}
