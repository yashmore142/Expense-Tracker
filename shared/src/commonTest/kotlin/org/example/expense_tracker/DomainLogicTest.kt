package org.example.expense_tracker

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.example.expense_tracker.domain.model.Category
import org.example.expense_tracker.domain.model.Currency
import org.example.expense_tracker.domain.model.StatsPeriod
import org.example.expense_tracker.domain.model.Transaction
import org.example.expense_tracker.domain.model.TransactionFilter
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.domain.repository.TransactionRepository
import org.example.expense_tracker.domain.usecase.GetStatisticsUseCase
import org.example.expense_tracker.domain.usecase.SaveTransactionUseCase
import org.example.expense_tracker.domain.usecase.TransactionError
import org.example.expense_tracker.domain.usecase.breakdown
import org.example.expense_tracker.domain.usecase.toSummary
import org.example.expense_tracker.domain.util.Dates
import org.example.expense_tracker.presentation.util.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val food = Category(1, "Food", "🍔", 0xFF7043, TransactionType.EXPENSE, true)
private val travel = Category(2, "Transport", "🚕", 0x42A5F5, TransactionType.EXPENSE, true)
private val salary = Category(9, "Salary", "💼", 0x66BB6A, TransactionType.INCOME, true)

private fun tx(amount: Long, category: Category, date: LocalDate, id: Long = 0) =
    Transaction(id, category.name, amount, category.type, category, date)

private class FakeRepo : TransactionRepository {
    val saved = mutableListOf<Transaction>()
    override fun observeTransactions(filter: TransactionFilter): Flow<List<Transaction>> = flowOf(saved)
    override fun observeRecent(limit: Int): Flow<List<Transaction>> = flowOf(saved.take(limit))
    override suspend fun getById(id: Long) = saved.firstOrNull { it.id == id }
    override suspend fun upsert(transaction: Transaction): Long { saved += transaction; return saved.size.toLong() }
    override suspend fun delete(id: Long) { saved.removeAll { it.id == id } }
    override suspend fun deleteAll() = saved.clear()
}

class MoneyTest {
    @Test fun formatsIndianGrouping() = assertEquals("₹1,23,456.50", Money.format(12_345_650, Currency.INR))
    @Test fun formatsWesternGrouping() = assertEquals("$123,456", Money.format(12_345_600, Currency.USD))
    @Test fun formatsSign() = assertEquals("-€5.05", Money.format(-505, Currency.EUR, showSign = true))
    @Test fun parsesInput() {
        assertEquals(1250, Money.parseToMinor("12.5"))
        assertEquals(1205, Money.parseToMinor("12.05"))
        assertEquals(0, Money.parseToMinor(""))
    }
    @Test fun sanitizesInput() {
        assertEquals("12.34", Money.sanitizeInput("12.345"))
        assertEquals("5", Money.sanitizeInput("005"))
        assertEquals("0.5", Money.sanitizeInput(".5"))
        assertEquals("1.23", Money.sanitizeInput("1.2.3"))
    }
    @Test fun roundTripsInput() = assertEquals("12.5", Money.toInput(Money.parseToMinor("12.50")))
}

class DomainLogicTest {
    private val day = LocalDate(2026, 11, 15)

    @Test fun summaryAndBreakdown() {
        val list = listOf(tx(300_00, food, day), tx(100_00, travel, day), tx(5000_00, salary, day))
        val summary = list.toSummary()
        assertEquals(5000_00, summary.income)
        assertEquals(400_00, summary.expense)
        assertEquals(4600_00, summary.balance)

        val breakdown = list.breakdown()
        assertEquals(listOf("Food", "Transport"), breakdown.map { it.category.name })
        assertEquals(0.75f, breakdown.first().fraction)
    }

    @Test fun rejectsInvalidTransactions() = runTest {
        val useCase = SaveTransactionUseCase(FakeRepo())
        assertEquals(TransactionError.INVALID_AMOUNT, useCase.validate(tx(0, food, day)))
        assertEquals(
            TransactionError.CATEGORY_TYPE_MISMATCH,
            useCase.validate(tx(100, food, day).copy(type = TransactionType.INCOME)),
        )
        assertNull(useCase.validate(tx(100, food, day)))
        assertTrue(useCase(tx(-5, food, day)).isFailure)
    }

    @Test fun saveFillsDefaultTitle() = runTest {
        val repo = FakeRepo()
        SaveTransactionUseCase(repo)(tx(100, food, day).copy(title = "  "))
        assertEquals("Food", repo.saved.single().title)
    }

    @Test fun weeklyStatistics() {
        val useCase = GetStatisticsUseCase(FakeRepo())
        val range = Dates.weekRange(day) // Mon 9 Nov – Sun 15 Nov 2026
        assertEquals(LocalDate(2026, 11, 9), range.start)
        val stats = useCase.compute(
            StatsPeriod.WEEK, range,
            listOf(tx(700_00, food, LocalDate(2026, 11, 9)), tx(70_00, travel, day), tx(1_000_00, salary, day)),
            today = day,
        )
        assertEquals(7, stats.bars.size)
        assertEquals(700_00, stats.bars.first().amount)
        assertEquals(770_00, stats.totalExpense)
        assertEquals(110_00, stats.averageDaily)
        assertEquals("Food", stats.topCategory?.category?.name)
    }

    @Test fun monthlyStatisticsBuckets() {
        val useCase = GetStatisticsUseCase(FakeRepo())
        val stats = useCase.compute(StatsPeriod.MONTH, Dates.monthRange(day), emptyList(), today = day)
        assertEquals(listOf("1-7", "8-14", "15-21", "22-28", "29-30"), stats.bars.map { it.label })
    }
}
