package org.example.expense_tracker.presentation.screen.transactions

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.domain.util.Dates
import org.example.expense_tracker.presentation.components.EmptyState
import org.example.expense_tracker.presentation.components.PillChip
import org.example.expense_tracker.presentation.components.TransactionItem
import org.example.expense_tracker.presentation.theme.AppTheme
import org.example.expense_tracker.presentation.util.LocalCurrency
import org.example.expense_tracker.presentation.util.Money
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TransactionsScreen(
    onOpenTransaction: (Long) -> Unit,
    viewModel: TransactionsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val currency = LocalCurrency.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is TransactionsEffect.ShowUndo -> {
                    snackbar.currentSnackbarData?.dismiss()
                    val result = snackbar.showSnackbar(
                        message = "“${effect.title}” deleted",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.onEvent(TransactionsEvent.UndoDelete)
                }
                is TransactionsEffect.ShowMessage -> {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(effect.message)
                }
            }
        }
    }

    TransactionsContent(
        state = state,
        isExporting = isExporting,
        snackbar = snackbar,
        onEvent = viewModel::onEvent,
        onExport = { viewModel.onEvent(TransactionsEvent.ExportPdf(currency)) },
        onOpenTransaction = onOpenTransaction,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TransactionsContent(
    state: TransactionsUiState,
    isExporting: Boolean,
    snackbar: SnackbarHostState,
    onEvent: (TransactionsEvent) -> Unit,
    onExport: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Transactions",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f),
                )
                if (isExporting) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                } else {
                    IconButton(onClick = onExport, enabled = state.groups.isNotEmpty()) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export as PDF")
                    }
                }
            }
            SearchField(state.query) { onEvent(TransactionsEvent.QueryChanged(it)) }
            Spacer(Modifier.height(12.dp))
            Filters(state, onEvent)
            Spacer(Modifier.height(8.dp))

            when {
                state.isLoading -> Unit
                state.groups.isEmpty() -> EmptyState(
                    emoji = if (state.hasFilters) "🔍" else "🧾",
                    title = if (state.hasFilters) "No matches" else "Nothing here yet",
                    message = if (state.hasFilters) "Try a different search or clear the filters."
                    else "Your transactions will show up here.",
                    action = if (state.hasFilters) {
                        { OutlinedButton(onClick = { onEvent(TransactionsEvent.ClearFilters) }) { Text("Clear filters") } }
                    } else null,
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    state.groups.forEach { group ->
                        stickyHeader(key = "header-${group.date}") {
                            DayHeader(group)
                        }
                        items(group.transactions, key = { it.id }) { transaction ->
                            SwipeToDelete(
                                onDelete = { onEvent(TransactionsEvent.Delete(transaction)) },
                                modifier = Modifier.animateItem(),
                            ) {
                                TransactionItem(
                                    transaction,
                                    onClick = { onOpenTransaction(transaction.id) },
                                    showDate = false,
                                    modifier = Modifier.background(MaterialTheme.colorScheme.background),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = onChange,
        placeholder = { Text("Search transactions") },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = {
            if (query.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Rounded.Close, "Clear") }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = AppTheme.colors.card,
            unfocusedContainerColor = AppTheme.colors.card,
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
    )
}

@Composable
private fun Filters(state: TransactionsUiState, onEvent: (TransactionsEvent) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { PillChip("All", state.type == null, { onEvent(TransactionsEvent.TypeSelected(null)) }) }
        item { PillChip("Expense", state.type == TransactionType.EXPENSE, { onEvent(TransactionsEvent.TypeSelected(TransactionType.EXPENSE)) }) }
        item { PillChip("Income", state.type == TransactionType.INCOME, { onEvent(TransactionsEvent.TypeSelected(TransactionType.INCOME)) }) }
    }
    Spacer(Modifier.height(8.dp))
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(state.visibleCategories, key = { it.id }) { category ->
            PillChip(
                text = category.name,
                selected = state.categoryId == category.id,
                onClick = { onEvent(TransactionsEvent.CategorySelected(category.id)) },
                leading = category.icon,
            )
        }
    }
}

@Composable
private fun DayHeader(group: DayGroup) {
    val currency = LocalCurrency.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            Dates.relative(group.date),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            Money.format(group.net, currency, showSign = true),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (group.net >= 0) AppTheme.colors.income else AppTheme.colors.expense,
        )
    }
}

@Composable
private fun SwipeToDelete(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = rememberSwipeToDismissBoxState()
    val expense = AppTheme.colors.expense
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { value -> if (value == SwipeToDismissBoxValue.EndToStart) onDelete() },
        backgroundContent = {
            val color by animateColorAsState(
                if (state.targetValue == SwipeToDismissBoxValue.EndToStart) expense else expense.copy(alpha = 0.6f),
                label = "swipeBg",
            )
            Box(
                Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp)).background(color).padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Delete", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.padding(4.dp))
                    Icon(Icons.Rounded.DeleteOutline, null, tint = Color.White)
                }
            }
        },
    ) { content() }
}
