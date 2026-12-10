package org.example.expense_tracker.export

import kotlinx.datetime.LocalDate
import org.example.expense_tracker.domain.model.Category
import org.example.expense_tracker.domain.model.Currency
import org.example.expense_tracker.domain.model.Transaction
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.presentation.export.TransactionsReport
import org.example.expense_tracker.presentation.export.drawTransactionsReport
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfURL
import kotlin.test.Test
import kotlin.test.assertTrue

class IosPdfRenderTest {

    private val food = Category(1, "Food & Dining", "🍔", 0xFF9800, TransactionType.EXPENSE, true)
    private val salary = Category(2, "Salary", "💼", 0x4CAF50, TransactionType.INCOME, true)

    @Test
    fun rendersMultiPageReportWithUIKit() {
        val transactions = List(45) { i ->
            Transaction(
                id = i.toLong(),
                title = if (i == 3) "A very long title that will not fit in the title column of the table" else "Item $i",
                amount = (i + 1) * 12_345L,
                type = if (i % 10 == 0) TransactionType.INCOME else TransactionType.EXPENSE,
                category = if (i % 10 == 0) salary else food,
                date = LocalDate(2026, 12, 10 - i % 9),
                note = when (i % 5) {
                    0 -> ""
                    1 -> "Lunch with team"
                    2 -> "Split with Rahul and Priya after the movie, they will pay back their share on Friday evening, plus snacks and parking at the mall and the cab ride home"
                    3 -> "Line one\nline two of the note"
                    else -> "Reference INV-2026-000123456789-ABCDEFGHIJKLMNOP"
                },
            )
        }
        val report = TransactionsReport(transactions, Currency.INR, "Expense · Food & Dining · “item”", LocalDate(2026, 12, 10))

        val url = writePdf("ios-render-test.pdf") { drawTransactionsReport(report) }
        println("IOS_PDF_PATH=${url.path}")

        val data = checkNotNull(NSData.dataWithContentsOfURL(url))
        assertTrue(data.length > 1_000u, "PDF unexpectedly small: ${data.length} bytes")
    }
}
