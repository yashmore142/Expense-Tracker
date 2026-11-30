package org.example.expense_tracker.presentation.screen.addedit

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDate
import org.example.expense_tracker.domain.model.Category
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.domain.util.Dates
import org.example.expense_tracker.presentation.components.AppCard
import org.example.expense_tracker.presentation.components.CategoryIcon
import org.example.expense_tracker.presentation.theme.AmountTextStyle
import org.example.expense_tracker.presentation.theme.AppTheme
import org.example.expense_tracker.presentation.theme.categoryColor
import org.example.expense_tracker.presentation.theme.forType
import org.example.expense_tracker.presentation.util.LocalCurrency
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val MILLIS_PER_DAY = 86_400_000L

@Composable
fun AddEditScreen(
    transactionId: Long?,
    onBack: () -> Unit,
    onManageCategories: () -> Unit,
    viewModel: AddEditViewModel = koinViewModel(key = "addedit-$transactionId") { parametersOf(transactionId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                AddEditEffect.Saved, AddEditEffect.Deleted -> onBack()
                is AddEditEffect.Error -> snackbar.showSnackbar(effect.message)
            }
        }
    }

    AddEditContent(state, snackbar, viewModel::onEvent, onBack, onManageCategories)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddEditContent(
    state: AddEditUiState,
    snackbar: SnackbarHostState,
    onEvent: (AddEditEvent) -> Unit,
    onBack: () -> Unit,
    onManageCategories: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val accent = AppTheme.colors.forType(state.type)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (state.isEdit) "Edit Transaction" else "Add Transaction") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                },
                actions = {
                    if (state.isEdit) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = AppTheme.colors.expense)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        bottomBar = {
            Box(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(20.dp, 12.dp)) {
                Button(
                    onClick = { onEvent(AddEditEvent.Save) },
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(
                            if (state.isEdit) "Update" else "Save ${if (state.type == TransactionType.EXPENSE) "Expense" else "Income"}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            TypeToggle(state.type) { onEvent(AddEditEvent.TypeChanged(it)) }

            AmountInput(state.amountText, accent, state.amountError) { onEvent(AddEditEvent.AmountChanged(it)) }

            // Category grid
            AppCard(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Category", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = onManageCategories) { Text("Manage") }
                }
                state.categoryError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))
                BoxWithConstraints {
                    val columns = 4
                    val spacing = 8.dp
                    val itemWidth = (maxWidth - spacing * (columns - 1)) / columns
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                        verticalArrangement = Arrangement.spacedBy(spacing),
                    ) {
                        state.categories.forEach { category ->
                            CategoryTile(
                                category = category,
                                selected = category.id == state.selectedCategoryId,
                                modifier = Modifier.width(itemWidth),
                            ) { onEvent(AddEditEvent.CategorySelected(category.id)) }
                        }
                    }
                }
            }

            // Details
            AppCard(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Text("Details", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(12.dp))
                DateRow(state.date) { showDatePicker = true }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.title,
                    onValueChange = { onEvent(AddEditEvent.TitleChanged(it)) },
                    label = { Text("Title") },
                    placeholder = { Text(state.selectedCategory?.name ?: "e.g. Lunch with friends") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                    colors = fieldColors(),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.note,
                    onValueChange = { onEvent(AddEditEvent.NoteChanged(it)) },
                    label = { Text("Note (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                    colors = fieldColors(),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.date.toEpochDays() * MILLIS_PER_DAY,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    utcTimeMillis <= Dates.today().toEpochDays() * MILLIS_PER_DAY
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        onEvent(AddEditEvent.DateChanged(LocalDate.fromEpochDays(it / MILLIS_PER_DAY)))
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(pickerState) }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete transaction?") },
            text = { Text("This transaction will be permanently removed.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onEvent(AddEditEvent.Delete) }) {
                    Text("Delete", color = AppTheme.colors.expense)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
)

/** Animated pill toggle: Expense | Income */
@Composable
private fun TypeToggle(selected: TransactionType, onSelect: (TransactionType) -> Unit) {
    val colors = AppTheme.colors
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp),
    ) {
        val half = maxWidth / 2
        val offset by animateDpAsState(if (selected == TransactionType.EXPENSE) 0.dp else half, label = "toggle")
        val indicatorColor by animateColorAsState(colors.forType(selected), label = "toggleColor")
        Box(
            Modifier.offset(x = offset).width(half).fillMaxHeight()
                .clip(CircleShape).background(indicatorColor)
        )
        Row(Modifier.fillMaxSize()) {
            listOf(TransactionType.EXPENSE to "Expense", TransactionType.INCOME to "Income").forEach { (type, label) ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape).clickable { onSelect(type) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (type == selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AmountInput(value: String, accent: Color, error: String?, onChange: (String) -> Unit) {
    val currency = LocalCurrency.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Amount", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(currency.symbol, style = AmountTextStyle, color = accent.copy(alpha = 0.7f))
            Spacer(Modifier.width(4.dp))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = AmountTextStyle.copy(color = accent, textAlign = TextAlign.Start),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                modifier = Modifier.widthIn(min = 60.dp, max = 260.dp).width(amountFieldWidth(value)),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) {
                            Text("0", style = AmountTextStyle, color = accent.copy(alpha = 0.35f))
                        }
                        inner()
                    }
                },
            )
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Rough width so the amount stays centered while typing. */
private fun amountFieldWidth(text: String) = (maxOf(text.length, 1) * 28 + 8).dp

@Composable
private fun CategoryTile(category: Category, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color = categoryColor(category.color)
    val border by animateColorAsState(if (selected) color else Color.Transparent, label = "tileBorder")
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .border(BorderStroke(2.dp, border), RoundedCornerShape(16.dp))
            .background(if (selected) color.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CategoryIcon(category, size = 42.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            category.name,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DateRow(date: LocalDate, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "${Dates.relative(date)}${if (date == Dates.today()) " · ${Dates.format(date)}" else ""}",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
