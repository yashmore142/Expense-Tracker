package org.example.expense_tracker.presentation.screen.stats

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.expense_tracker.domain.model.CategorySpending
import org.example.expense_tracker.domain.model.Statistics
import org.example.expense_tracker.domain.model.StatsPeriod
import org.example.expense_tracker.presentation.components.AnimatedAmount
import org.example.expense_tracker.presentation.components.AppCard
import org.example.expense_tracker.presentation.components.BarChart
import org.example.expense_tracker.presentation.components.CategoryIcon
import org.example.expense_tracker.presentation.components.DonutChart
import org.example.expense_tracker.presentation.components.EmptyState
import org.example.expense_tracker.presentation.theme.AppTheme
import org.example.expense_tracker.presentation.theme.categoryColor
import org.example.expense_tracker.presentation.util.LocalCurrency
import org.example.expense_tracker.presentation.util.Money
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

@Composable
fun StatsScreen(viewModel: StatsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StatsContent(state, viewModel::onEvent)
}

@Composable
private fun StatsContent(state: StatsUiState, onEvent: (StatsEvent) -> Unit) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { Text("Statistics", style = MaterialTheme.typography.headlineMedium) }
            item { PeriodSelector(state.period) { onEvent(StatsEvent.PeriodChanged(it)) } }
            item { PeriodNavigator(state, onEvent) }

            val stats = state.stats
            if (stats != null) {
                item { SummaryGrid(stats) }
                item {
                    AppCard(Modifier.fillMaxWidth()) {
                        Text("Spending trend", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(16.dp))
                        BarChart(stats.bars)
                    }
                }
                if (stats.breakdown.isEmpty()) {
                    item {
                        EmptyState("📊", "No expenses in this period", "Add some expenses to see where your money goes.")
                    }
                } else {
                    item {
                        AppCard(Modifier.fillMaxWidth()) {
                            Text("Category breakdown", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(16.dp))
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                DonutChart(stats.breakdown, size = 190.dp, thickness = 24.dp)
                            }
                            Spacer(Modifier.height(20.dp))
                            stats.breakdown.forEach { BreakdownRow(it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodSelector(selected: StatsPeriod, onSelect: (StatsPeriod) -> Unit) {
    val options = StatsPeriod.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, period ->
            SegmentedButton(
                selected = period == selected,
                onClick = { onSelect(period) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                label = { Text(period.name.lowercase().replaceFirstChar { it.uppercase() }) },
            )
        }
    }
}

@Composable
private fun PeriodNavigator(state: StatsUiState, onEvent: (StatsEvent) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onEvent(StatsEvent.Previous) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous")
        }
        AnimatedContent(
            targetState = state.stats?.periodLabel.orEmpty(),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
            label = "periodLabel",
        ) { label ->
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        IconButton(onClick = { onEvent(StatsEvent.Next) }, enabled = state.canGoNext) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next")
        }
    }
}

@Composable
private fun SummaryGrid(stats: Statistics) {
    val colors = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Total spent", Modifier.weight(1f), accent = colors.expense) {
                AnimatedAmount(stats.totalExpense, MaterialTheme.typography.titleLarge, color = colors.expense)
            }
            StatTile("Total income", Modifier.weight(1f), accent = colors.income) {
                AnimatedAmount(stats.totalIncome, MaterialTheme.typography.titleLarge, color = colors.income)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Avg. per day", Modifier.weight(1f), accent = MaterialTheme.colorScheme.primary) {
                AnimatedAmount(stats.averageDaily, MaterialTheme.typography.titleLarge)
            }
            StatTile("Top category", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary) {
                val top = stats.topCategory
                Text(
                    if (top == null) "—" else "${top.category.icon} ${top.category.name}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StatTile(label: String, modifier: Modifier, accent: Color, value: @Composable () -> Unit) {
    AppCard(modifier, contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        value()
    }
}

@Composable
private fun BreakdownRow(item: CategorySpending) {
    val currency = LocalCurrency.current
    val color = categoryColor(item.category.color)
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        CategoryIcon(item.category, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.category.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(Money.format(item.amount, currency), style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.weight(1f).height(8.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(Modifier.fillMaxWidth(item.fraction).height(8.dp).clip(CircleShape).background(color))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    "${(item.fraction * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
        }
    }
}
