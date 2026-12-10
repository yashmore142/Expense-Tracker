package org.example.expense_tracker.export

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.expense_tracker.domain.export.PdfCanvas
import org.example.expense_tracker.domain.export.PdfExporter
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSAttributedString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToURL
import platform.UIKit.NSFontAttributeName
import platform.UIKit.NSForegroundColorAttributeName
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIBezierPath
import platform.UIKit.UIColor
import platform.UIKit.UIFont
import platform.UIKit.UIGraphicsPDFRenderer
import platform.UIKit.UIGraphicsPDFRendererContext
import platform.UIKit.UIGraphicsPDFRendererFormat
import platform.UIKit.UIRectFill
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.drawAtPoint
import platform.UIKit.popoverPresentationController
import platform.UIKit.size

private const val A4_WIDTH = 595.0
private const val A4_HEIGHT = 842.0

@OptIn(ExperimentalForeignApi::class)
class IosPdfExporter : PdfExporter {

    // UIKit drawing and presentation both run on the main thread.
    override suspend fun export(fileName: String, draw: PdfCanvas.() -> Unit) = withContext(Dispatchers.Main) {
        presentShareSheet(writePdf(fileName, draw))
    }

    private fun presentShareSheet(url: NSURL) {
        val window = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .flatMap { it.windows.filterIsInstance<UIWindow>() }
            .let { windows -> windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull() }
        var top: UIViewController = checkNotNull(window?.rootViewController) { "No window to present from" }
        while (true) top = top.presentedViewController ?: break

        val sheet = UIActivityViewController(activityItems = listOf(url), applicationActivities = null)
        // Required on iPad, where the sheet is a popover.
        sheet.popoverPresentationController?.let { popover ->
            popover.sourceView = top.view
            top.view.bounds.useContents {
                popover.sourceRect = CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0)
            }
            popover.permittedArrowDirections = 0u
        }
        top.presentViewController(sheet, animated = true, completion = null)
    }
}

/** Renders [draw] into an A4 PDF in the temporary directory and returns its URL. */
@OptIn(ExperimentalForeignApi::class)
internal fun writePdf(fileName: String, draw: PdfCanvas.() -> Unit): NSURL {
    val renderer = UIGraphicsPDFRenderer(
        bounds = CGRectMake(0.0, 0.0, A4_WIDTH, A4_HEIGHT),
        format = UIGraphicsPDFRendererFormat(),
    )
    val data = renderer.PDFDataWithActions { context -> IosPdfCanvas(checkNotNull(context)).draw() }
    val url = checkNotNull(NSURL.fileURLWithPath(NSTemporaryDirectory()).URLByAppendingPathComponent(fileName))
    check(data.writeToURL(url, atomically = true)) { "Could not write $fileName" }
    return url
}

@OptIn(ExperimentalForeignApi::class)
private class IosPdfCanvas(private val context: UIGraphicsPDFRendererContext) : PdfCanvas {
    override val pageWidth = A4_WIDTH.toFloat()
    override val pageHeight = A4_HEIGHT.toFloat()

    override fun newPage() = context.beginPage()

    override fun text(text: String, x: Float, y: Float, size: Float, bold: Boolean, color: Long) {
        val font = font(size, bold)
        // drawAtPoint takes the top-left corner; convert from baseline.
        attributed(text, font, color).drawAtPoint(CGPointMake(x.toDouble(), y.toDouble() - font.ascender))
    }

    override fun textWidth(text: String, size: Float, bold: Boolean): Float =
        attributed(text, font(size, bold), 0).size().useContents { width }.toFloat()

    override fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Long, width: Float) {
        uiColor(color).setStroke()
        UIBezierPath().apply {
            moveToPoint(CGPointMake(x1.toDouble(), y1.toDouble()))
            addLineToPoint(CGPointMake(x2.toDouble(), y2.toDouble()))
            lineWidth = width.toDouble()
            stroke()
        }
    }

    override fun rect(x: Float, y: Float, width: Float, height: Float, color: Long) {
        uiColor(color).setFill()
        UIRectFill(CGRectMake(x.toDouble(), y.toDouble(), width.toDouble(), height.toDouble()))
    }

    private fun font(size: Float, bold: Boolean): UIFont =
        if (bold) UIFont.boldSystemFontOfSize(size.toDouble()) else UIFont.systemFontOfSize(size.toDouble())

    private fun attributed(text: String, font: UIFont, color: Long) = NSAttributedString.create(
        string = text,
        attributes = mapOf<Any?, Any?>(
            NSFontAttributeName to font,
            NSForegroundColorAttributeName to uiColor(color),
        ),
    )

    private fun uiColor(rgb: Long) = UIColor.colorWithRed(
        red = ((rgb shr 16) and 0xFF) / 255.0,
        green = ((rgb shr 8) and 0xFF) / 255.0,
        blue = (rgb and 0xFF) / 255.0,
        alpha = 1.0,
    )
}
