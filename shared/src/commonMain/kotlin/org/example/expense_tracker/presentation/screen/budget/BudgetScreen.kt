package org.example.expense_tracker.presentation.screen.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.expense_tracker.domain.model.BudgetStatus
import org.example.expense_tracker.presentation.components.AppCard
import org.example.expense_tracker.presentation.components.BudgetProgressBar
import org.example.expense_tracker.presentation.components.CategoryIcon
import org.example.expense_tracker.presentation.theme.AppTheme
import org.example.expense_tracker.presentation.util.LocalCurrency
import org.example.expense_tracker.presentation.util.Money
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

/** What the edit dialog is editing: the overall budget (categoryId == null) or a category's. */
private data class EditTarget(val title: String, val categoryId: Long?, val current: Long?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    onBack: () -> Unit,
    viewModel: BudgetViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currency = LocalCurrency.current
    var editing by remember { mutableStateOf<EditTarget?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Budgets") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OverallCard(state.monthLabel, state.overall) {
                    editing = EditTarget("Monthly budget", null, state.overall?.limit)
                }
            }
            item {
                Text(
                    "Category budgets",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                )
            }
            items(state.rows, key = { it.category.id }) { row ->
                AppCard(
                    Modifier.fillMaxWidth(),
                    contentPadding = 14.dp,
                    onClick = { editing = EditTarget(row.category.name, row.category.id, row.status?.limit) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryIcon(row.category, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(row.category.name, style = MaterialTheme.typography.titleSmall)
                            val status = row.status
                            Text(
                                if (status == null) "No budget · tap to set"
                                else "${Money.format(status.spent, currency)} of ${Money.format(status.limit, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        row.status?.let { PercentBadge(it) }
                    }
                    row.status?.let {
                        Spacer(Modifier.height(10.dp))
                        BudgetProgressBar(it.fraction, height = 8.dp)
                    }
                }
            }
        }
    }

    editing?.let { target ->
        BudgetDialog(
            target = target,
            onDismiss = { editing = null },
            onSave = { limit ->
                viewModel.onEvent(
                    if (target.categoryId == null) BudgetEvent.SetOverall(limit)
                    else BudgetEvent.SetCategory(target.categoryId, limit)
                )
                editing = null
            },
        )
    }
}

@Composable
private fun OverallCard(monthLabel: String, overall: BudgetStatus?, onEdit: () -> Unit) {
    val currency = LocalCurrency.current
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(AppTheme.colors.heroGradient),
    ) {
        Column(Modifier.padding(22.dp)) {
            Text("Monthly budget · $monthLabel", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
            Spacer(Modifier.height(6.dp))
            if (overall == null) {
                Text("Not set", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    "Set a limit to keep your spending in check.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                )
            } else {
                Text(Money.format(overall.limit, currency), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Spacer(Modifier.height(14.dp))
                BudgetProgressBar(overall.fraction)
                Spacer(Modifier.height(10.dp))
                Row {
                    Text(
                        "Spent ${Money.format(overall.spent, currency)}",
                        style = MaterialTheme.typography.bodySmall, color = Color.White, modifier = Modifier.weight(1f),
                    )
                    Text(
                        if (overall.isExceeded) "Over by ${Money.format(-overall.remaining, currency)}"
                        else "${Money.format(overall.remaining, currency)} left",
                        style = MaterialTheme.typography.bodySmall, color = Color.White,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onEdit,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF4F46E5)),
            ) { Text(if (overall == null) "Set budget" else "Edit budget") }
        }
    }
}

@Composable
private fun PercentBadge(status: BudgetStatus) {
    val colors = AppTheme.colors
    val color = when {
        status.fraction >= 1f -> colors.expense
        status.fraction >= 0.75f -> colors.warning
        else -> colors.income
    }
    Text(
        "${(status.fraction * 100).roundToInt()}%",
        style = MaterialTheme.typography.labelLarge,
        color = color,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun BudgetDialog(target: EditTarget, onDismiss: () -> Unit, onSave: (Long?) -> Unit) {
    val currency = LocalCurrency.current
    var text by remember { mutableStateOf(Money.toInput(target.current ?: 0)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(target.title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = Money.sanitizeInput(it) },
                label = { Text("Monthly limit") },
                prefix = { Text(currency.symbol) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(Money.parseToMinor(text).takeIf { it > 0 }) },
                enabled = Money.parseToMinor(text) > 0,
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (target.current != null) {
                    TextButton(onClick = { onSave(null) }) { Text("Remove", color = AppTheme.colors.expense) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
