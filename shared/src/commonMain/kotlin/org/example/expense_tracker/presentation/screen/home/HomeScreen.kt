package org.example.expense_tracker.presentation.screen.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.expense_tracker.domain.model.BudgetOverview
import org.example.expense_tracker.domain.model.Transaction
import org.example.expense_tracker.presentation.components.AnimatedAmount
import org.example.expense_tracker.presentation.components.AppCard
import org.example.expense_tracker.presentation.components.ChartLegend
import org.example.expense_tracker.presentation.components.DonutChart
import org.example.expense_tracker.presentation.components.EmptyState
import org.example.expense_tracker.presentation.components.SectionHeader
import org.example.expense_tracker.presentation.components.TransactionItem
import org.example.expense_tracker.presentation.theme.AppTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onAddTransaction: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onSeeAll: () -> Unit,
    onOpenBudget: () -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(state, viewModel::onEvent, onAddTransaction, onOpenTransaction, onSeeAll, onOpenBudget)
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    onAddTransaction: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onSeeAll: () -> Unit,
    onOpenBudget: () -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddTransaction,
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Add") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(20.dp),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item { Header() }
            item { BalanceCard(state, onEvent) }

            item {
                BudgetWarning(state.budget, onOpenBudget)
            }

            if (!state.isLoading && state.recent.isEmpty()) {
                item {
                    EmptyState(
                        emoji = "💸",
                        title = "No transactions yet",
                        message = "Tap the Add button to record your first expense or income.",
                    )
                }
            } else {
                if (state.breakdown.isNotEmpty()) {
                    item {
                        AppCard(Modifier.fillMaxWidth()) {
                            Text("Spending by category", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(16.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                DonutChart(state.breakdown, size = 140.dp, thickness = 18.dp)
                                Spacer(Modifier.width(20.dp))
                                ChartLegend(state.breakdown, Modifier.weight(1f), maxItems = 4)
                            }
                        }
                    }
                }
                item { SectionHeader("Recent transactions", action = "See all", onAction = onSeeAll) }
                item { RecentList(state.recent, onOpenTransaction) }
            }
        }
    }
}

@Composable
private fun Header() {
    Column(Modifier.padding(top = 8.dp)) {
        Text(
            "Welcome back 👋",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text("Your Wallet", style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun BalanceCard(state: HomeUiState, onEvent: (HomeEvent) -> Unit) {
    val colors = AppTheme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(colors.heroGradient),
    ) {
        // Decorative circles
        Box(
            Modifier.size(180.dp).align(Alignment.TopEnd).padding(start = 60.dp, bottom = 60.dp)
                .clip(CircleShape).background(Color.White.copy(alpha = 0.08f))
        )
        Box(
            Modifier.size(120.dp).align(Alignment.BottomStart).padding(end = 40.dp, top = 40.dp)
                .clip(CircleShape).background(Color.White.copy(alpha = 0.06f))
        )

        Column(Modifier.padding(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Total balance", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                Spacer(Modifier.weight(1f))
                MonthSwitcher(state, onEvent)
            }
            Spacer(Modifier.height(6.dp))
            AnimatedAmount(
                amount = state.summary.balance,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatPill("Income", state.summary.income, Icons.AutoMirrored.Rounded.TrendingUp, colors.income, Modifier.weight(1f))
                StatPill("Expense", state.summary.expense, Icons.AutoMirrored.Rounded.TrendingDown, colors.expense, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MonthSwitcher(state: HomeUiState, onEvent: (HomeEvent) -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.15f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onEvent(HomeEvent.PreviousMonth) }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month", tint = Color.White)
        }
        Text(state.monthLabel, style = MaterialTheme.typography.labelMedium, color = Color.White)
        IconButton(
            onClick = { onEvent(HomeEvent.NextMonth) },
            modifier = Modifier.size(32.dp),
            enabled = !state.isCurrentMonth,
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month",
                tint = Color.White.copy(alpha = if (state.isCurrentMonth) 0.3f else 1f),
            )
        }
    }
}

@Composable
private fun StatPill(label: String, amount: Long, icon: ImageVector, accent: Color, modifier: Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(Color.White),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
            AnimatedAmount(amount, MaterialTheme.typography.titleSmall, color = Color.White)
        }
    }
}

@Composable
private fun BudgetWarning(budget: BudgetOverview, onClick: () -> Unit) {
    val exceeded = budget.exceeded
    AnimatedVisibility(
        visible = exceeded.isNotEmpty(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        val colors = AppTheme.colors
        val names = exceeded.joinToString { it.category?.name ?: "Monthly budget" }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.expenseContainer)
                .clickable(onClick = onClick)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Warning, null, tint = colors.expense)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Budget exceeded", style = MaterialTheme.typography.titleSmall, color = colors.expense)
                Text(names, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.expense)
        }
    }
}

@Composable
private fun RecentList(recent: List<Transaction>, onOpen: (Long) -> Unit) {
    AppCard(Modifier.fillMaxWidth(), contentPadding = 4.dp) {
        recent.forEach { transaction ->
            TransactionItem(transaction, onClick = { onOpen(transaction.id) })
        }
    }
}

