package org.example.expense_tracker.domain.export

/**
 * Drawing surface for one PDF document, implemented per platform.
 *
 * Units are PDF points (1/72 inch) with the origin at the top-left of the page.
 * For [text], `y` is the text baseline. Colors are `0xRRGGBB`.
 */
interface PdfCanvas {
    val pageWidth: Float
    val pageHeight: Float

    /** Starts a new page; must be called before drawing anything. */
    fun newPage()

    fun text(text: String, x: Float, y: Float, size: Float, bold: Boolean = false, color: Long = 0x000000)

    fun textWidth(text: String, size: Float, bold: Boolean = false): Float

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Long, width: Float = 0.5f)

    fun rect(x: Float, y: Float, width: Float, height: Float, color: Long)
}

/** Writes a PDF document and hands it to the platform share sheet. */
interface PdfExporter {
    /** Renders [draw] into a new A4 document saved as [fileName], then opens the share sheet for it. */
    suspend fun export(fileName: String, draw: PdfCanvas.() -> Unit)
}
