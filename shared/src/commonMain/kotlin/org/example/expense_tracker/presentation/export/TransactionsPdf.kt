package org.example.expense_tracker.presentation.export

import kotlinx.datetime.LocalDate
import org.example.expense_tracker.domain.export.PdfCanvas
import org.example.expense_tracker.domain.model.Currency
import org.example.expense_tracker.domain.model.Transaction
import org.example.expense_tracker.domain.model.TransactionType
import org.example.expense_tracker.domain.util.Dates
import org.example.expense_tracker.presentation.util.Money

data class TransactionsReport(
    val transactions: List<Transaction>,
    val currency: Currency,
    /** Active filters, e.g. "Expense · Food · “coffee”", or null when none. */
    val filterLabel: String?,
    val generatedOn: LocalDate,
)

private const val MARGIN = 40f
private const val ROW = 20f
private const val BODY = 9f
private const val LINE = 11f
private const val CELL_PADDING = 9f
private const val MAX_TITLE_LINES = 2
private const val MAX_DESCRIPTION_LINES = 3

private const val INK = 0x1F2937L
private const val MUTED = 0x6B7280L
private const val RULE = 0xE5E7EBL
private const val PANEL = 0xF3F4F6L
private const val INCOME = 0x16A34AL
private const val EXPENSE = 0xDC2626L

fun transactionsPdfFileName(date: LocalDate) = "transactions-$date.pdf"

/** Lays out [report] as a title, a totals summary and a table that continues over as many pages as needed. */
fun PdfCanvas.drawTransactionsReport(report: TransactionsReport) {
    val left = MARGIN
    val right = pageWidth - MARGIN
    val lastRowBottom = pageHeight - MARGIN - 12f

    val dateX = left + 6f
    val titleX = left + 72f
    val descriptionX = left + 188f
    val categoryX = left + 344f
    val amountRight = right - 6f
    val titleWidth = descriptionX - titleX - 8f
    val descriptionWidth = categoryX - descriptionX - 8f
    val categoryWidth = 72f

    var page = 0
    var y = 0f

    fun startPage() {
        newPage()
        page++
        y = MARGIN
        val label = "Page $page"
        text(label, right - textWidth(label, 8f), pageHeight - MARGIN / 2, 8f, color = MUTED)
    }

    fun tableHeader() {
        rect(left, y, right - left, ROW, PANEL)
        val base = y + 13.5f
        text("DATE", dateX, base, 8f, bold = true, color = MUTED)
        text("TITLE", titleX, base, 8f, bold = true, color = MUTED)
        text("DESCRIPTION", descriptionX, base, 8f, bold = true, color = MUTED)
        text("CATEGORY", categoryX, base, 8f, bold = true, color = MUTED)
        text("AMOUNT", amountRight - textWidth("AMOUNT", 8f, bold = true), base, 8f, bold = true, color = MUTED)
        y += ROW
    }

    // ── Title ──
    startPage()
    text("Transactions", left, y + 20f, 20f, bold = true, color = INK)
    y += 34f
    val count = report.transactions.size
    text(
        "Expense Tracker · $count ${if (count == 1) "transaction" else "transactions"} · Generated ${Dates.format(report.generatedOn)}",
        left, y, BODY, color = MUTED,
    )
    report.filterLabel?.let {
        y += 14f
        text(fit("Filters: $it", right - left, BODY), left, y, BODY, color = MUTED)
    }
    y += 16f

    // ── Summary ──
    val income = report.transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val expense = report.transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val net = income - expense
    val gap = 10f
    val boxWidth = (right - left - 2 * gap) / 3
    listOf(
        Triple("INCOME", Money.format(income, report.currency), INCOME),
        Triple("EXPENSE", Money.format(expense, report.currency), EXPENSE),
        Triple("NET", Money.format(net, report.currency, showSign = true), if (net >= 0) INCOME else EXPENSE),
    ).forEachIndexed { i, (label, value, color) ->
        val x = left + i * (boxWidth + gap)
        rect(x, y, boxWidth, 46f, PANEL)
        text(label, x + 10f, y + 16f, 8f, bold = true, color = MUTED)
        text(fit(value, boxWidth - 20f, 14f, bold = true), x + 10f, y + 36f, 14f, bold = true, color = color)
    }
    y += 46f + 18f

    // ── Table ──
    tableHeader()
    report.transactions.forEach { tx ->
        val titleLines = wrap(tx.title, titleWidth, BODY, MAX_TITLE_LINES)
        val descriptionLines = wrap(tx.note, descriptionWidth, BODY, MAX_DESCRIPTION_LINES)
        val rowHeight = maxOf(1, titleLines.size, descriptionLines.size) * LINE + CELL_PADDING
        if (y + rowHeight > lastRowBottom) {
            startPage()
            tableHeader()
        }
        // Cells are top-aligned; multi-line cells continue downwards from the first baseline.
        val base = y + 13.5f
        val signed = if (tx.type == TransactionType.INCOME) tx.amount else -tx.amount
        val amount = Money.format(signed, report.currency, showSign = true)
        text(Dates.format(tx.date), dateX, base, BODY, color = INK)
        titleLines.forEachIndexed { i, l -> text(l, titleX, base + i * LINE, BODY, color = INK) }
        descriptionLines.forEachIndexed { i, l -> text(l, descriptionX, base + i * LINE, BODY, color = MUTED) }
        text(fit(tx.category.name, categoryWidth, BODY), categoryX, base, BODY, color = MUTED)
        text(
            amount, amountRight - textWidth(amount, BODY, bold = true), base, BODY, bold = true,
            color = if (tx.type == TransactionType.INCOME) INCOME else EXPENSE,
        )
        y += rowHeight
        line(left, y, right, y, RULE)
    }
}

/**
 * Splits [text] into lines no wider than [maxWidth], breaking at spaces (or inside a word that is too
 * long on its own). Anything beyond [maxLines] is folded into the last line and cut with an ellipsis.
 */
private fun PdfCanvas.wrap(text: String, maxWidth: Float, size: Float, maxLines: Int): List<String> {
    val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()
    val lines = mutableListOf<String>()
    var current = ""
    for (word in words) {
        val candidate = if (current.isEmpty()) word else "$current $word"
        if (textWidth(candidate, size) <= maxWidth) {
            current = candidate
            continue
        }
        if (current.isNotEmpty()) lines += current
        var rest = word
        while (rest.length > 1 && textWidth(rest, size) > maxWidth) {
            var end = rest.length - 1
            while (end > 1 && textWidth(rest.take(end), size) > maxWidth) end--
            lines += rest.take(end)
            rest = rest.drop(end)
        }
        current = rest
    }
    if (current.isNotEmpty()) lines += current
    if (lines.size <= maxLines) return lines
    return lines.take(maxLines - 1) + fit(lines.drop(maxLines - 1).joinToString(" "), maxWidth, size)
}

/** Shortens [text] with an ellipsis so it fits in [maxWidth]. */
private fun PdfCanvas.fit(text: String, maxWidth: Float, size: Float, bold: Boolean = false): String {
    if (textWidth(text, size, bold) <= maxWidth) return text
    var end = text.length
    while (end > 0 && textWidth(text.take(end).trimEnd() + "…", size, bold) > maxWidth) end--
    return text.take(end).trimEnd() + "…"
}
