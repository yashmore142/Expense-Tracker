package org.example.expense_tracker.data.mapper

import kotlinx.datetime.LocalDate
import org.example.expense_tracker.db.CategoryEntity
import org.example.expense_tracker.db.SelectRecentTransactions
import org.example.expense_tracker.db.SelectTransactionById
import org.example.expense_tracker.db.SelectTransactions
import org.example.expense_tracker.domain.model.Category
import org.example.expense_tracker.domain.model.Transaction
import org.example.expense_tracker.domain.model.TransactionType

private fun String.toType(): TransactionType =
    runCatching { TransactionType.valueOf(this) }.getOrDefault(TransactionType.EXPENSE)

fun CategoryEntity.toDomain() = Category(
    id = id,
    name = name,
    icon = icon,
    color = color,
    type = type.toType(),
    isDefault = isDefault == 1L,
)

/** The three joined row types share one shape; map them through a single function. */
private fun transaction(
    id: Long, title: String, amount: Long, type: String, categoryId: Long, epochDay: Long,
    note: String, createdAt: Long, categoryName: String, categoryIcon: String,
    categoryColor: Long, categoryType: String, categoryIsDefault: Long,
) = Transaction(
    id = id,
    title = title,
    amount = amount,
    type = type.toType(),
    category = Category(categoryId, categoryName, categoryIcon, categoryColor, categoryType.toType(), categoryIsDefault == 1L),
    date = LocalDate.fromEpochDays(epochDay),
    note = note,
    createdAt = createdAt,
)

fun SelectTransactions.toDomain() = transaction(
    id, title, amount, type, categoryId, epochDay, note, createdAt,
    categoryName, categoryIcon, categoryColor, categoryType, categoryIsDefault,
)

fun SelectRecentTransactions.toDomain() = transaction(
    id, title, amount, type, categoryId, epochDay, note, createdAt,
    categoryName, categoryIcon, categoryColor, categoryType, categoryIsDefault,
)

fun SelectTransactionById.toDomain() = transaction(
    id, title, amount, type, categoryId, epochDay, note, createdAt,
    categoryName, categoryIcon, categoryColor, categoryType, categoryIsDefault,
)
