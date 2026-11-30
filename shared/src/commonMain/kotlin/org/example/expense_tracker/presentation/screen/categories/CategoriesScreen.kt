package org.example.expense_tracker.presentation.screen.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.expense_tracker.domain.model.Category
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.presentation.components.AppCard
import org.example.expense_tracker.presentation.components.CategoryIcon
import org.example.expense_tracker.presentation.components.PillChip
import org.example.expense_tracker.presentation.theme.AppTheme
import org.example.expense_tracker.presentation.theme.categoryColor
import org.koin.compose.viewmodel.koinViewModel

private val EmojiChoices = listOf(
    "🍔", "☕", "🍕", "🛒", "🚕", "⛽", "✈️", "🚆", "🏠", "💡", "📱", "🌐",
    "🛍️", "👕", "💄", "🎮", "🎬", "🎵", "🏋️", "⚽", "💊", "🏥", "🐶", "👶",
    "📚", "🎓", "💼", "💻", "💰", "🎁", "📈", "🏦", "🧾", "🔧", "🎉", "❤️",
)

private val ColorChoices = listOf(
    0xEF4444L, 0xF97316L, 0xF59E0BL, 0x84CC16L, 0x22C55EL, 0x14B8A6L,
    0x06B6D4L, 0x3B82F6L, 0x6366F1L, 0x8B5CF6L, 0xD946EFL, 0xEC4899L,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    onBack: () -> Unit,
    viewModel: CategoriesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showAdd by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Category?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                CategoriesEffect.Added -> showAdd = false
                is CategoriesEffect.Message -> snackbar.showSnackbar(effect.text)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Categories") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(18.dp),
            ) { Icon(Icons.Rounded.Add, "Add category") }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip("Expense", state.tab == TransactionType.EXPENSE, { viewModel.onEvent(CategoriesEvent.TabSelected(TransactionType.EXPENSE)) })
                PillChip("Income", state.tab == TransactionType.INCOME, { viewModel.onEvent(CategoriesEvent.TabSelected(TransactionType.INCOME)) })
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.visible, key = { it.id }) { category ->
                    AppCard(Modifier.fillMaxWidth().animateItem(), contentPadding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryIcon(category)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(category.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (category.isDefault) "Default" else "Custom",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!category.isDefault) {
                                IconButton(onClick = { toDelete = category }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete", tint = AppTheme.colors.expense)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        ModalBottomSheet(
            onDismissRequest = { showAdd = false },
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        ) {
            AddCategorySheet(initialType = state.tab) { name, icon, color, type ->
                viewModel.onEvent(CategoriesEvent.Add(name, icon, color, type))
            }
        }
    }

    toDelete?.let { category ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete “${category.name}”?") },
            text = { Text("Categories that are used by transactions can't be deleted.") },
            confirmButton = {
                TextButton(onClick = { viewModel.onEvent(CategoriesEvent.Delete(category)); toDelete = null }) {
                    Text("Delete", color = AppTheme.colors.expense)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCategorySheet(
    initialType: TransactionType,
    onSave: (name: String, icon: String, color: Long, type: TransactionType) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf(EmojiChoices.first()) }
    var color by remember { mutableStateOf(ColorChoices[8]) }
    var type by remember { mutableStateOf(initialType) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("New category", style = MaterialTheme.typography.titleLarge)

        // Live preview
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryIcon(icon, categoryColor(color), size = 56.dp)
            Spacer(Modifier.width(14.dp))
            Text(name.ifBlank { "Category name" }, style = MaterialTheme.typography.titleMedium)
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(24) },
            label = { Text("Name") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillChip("Expense", type == TransactionType.EXPENSE, { type = TransactionType.EXPENSE })
            PillChip("Income", type == TransactionType.INCOME, { type = TransactionType.INCOME })
        }

        Text("Icon", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EmojiChoices.forEach { emoji ->
                val selected = emoji == icon
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) categoryColor(color).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(2.dp, if (selected) categoryColor(color) else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable { icon = emoji },
                    contentAlignment = Alignment.Center,
                ) { Text(emoji, fontSize = 22.sp) }
            }
        }

        Text("Color", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ColorChoices.forEach { c ->
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(categoryColor(c)).clickable { color = c },
                    contentAlignment = Alignment.Center,
                ) {
                    if (c == color) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }

        Button(
            onClick = { onSave(name, icon, color, type) },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Text("Add category", style = MaterialTheme.typography.titleSmall) }
    }
}
