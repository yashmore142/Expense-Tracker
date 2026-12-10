package org.example.expense_tracker.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.expense_tracker.domain.export.PdfCanvas
import org.example.expense_tracker.domain.export.PdfExporter
import java.io.File

private const val A4_WIDTH = 595
private const val A4_HEIGHT = 842

class AndroidPdfExporter(private val context: Context) : PdfExporter {

    override suspend fun export(fileName: String, draw: PdfCanvas.() -> Unit) {
        val file = withContext(Dispatchers.IO) {
            // Must match res/xml/export_paths.xml. Old exports are removed so the cache doesn't grow.
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, fileName)
            val document = PdfDocument()
            try {
                AndroidPdfCanvas(document).apply(draw).finish()
                file.outputStream().use(document::writeTo)
            } finally {
                document.close()
            }
            file
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.exports", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        withContext(Dispatchers.Main) {
            context.startActivity(
                Intent.createChooser(send, "Share PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

private class AndroidPdfCanvas(private val document: PdfDocument) : PdfCanvas {
    override val pageWidth = A4_WIDTH.toFloat()
    override val pageHeight = A4_HEIGHT.toFloat()

    private var page: PdfDocument.Page? = null
    private var pageNumber = 0
    private val paint = Paint()

    private val canvas get() = checkNotNull(page) { "newPage() must be called before drawing" }.canvas

    override fun newPage() {
        page?.let(document::finishPage)
        pageNumber++
        page = document.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNumber).create())
    }

    fun finish() {
        page?.let(document::finishPage)
        page = null
    }

    override fun text(text: String, x: Float, y: Float, size: Float, bold: Boolean, color: Long) {
        canvas.drawText(text, x, y, textPaint(size, bold, color))
    }

    override fun textWidth(text: String, size: Float, bold: Boolean): Float =
        textPaint(size, bold, 0).measureText(text)

    override fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Long, width: Float) {
        canvas.drawLine(x1, y1, x2, y2, paint(color).apply {
            style = Paint.Style.STROKE
            strokeWidth = width
        })
    }

    override fun rect(x: Float, y: Float, width: Float, height: Float, color: Long) {
        canvas.drawRect(x, y, x + width, y + height, paint(color))
    }

    private fun paint(color: Long) = paint.apply {
        reset()
        isAntiAlias = true
        this.color = (0xFF000000 or color).toInt()
    }

    private fun textPaint(size: Float, bold: Boolean, color: Long) = paint(color).apply {
        textSize = size
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }
}
