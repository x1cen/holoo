package ir.holoonext.app.core.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import ir.holoonext.app.R
import java.io.ByteArrayOutputStream

/**
 * Native Android PdfDocument RTL Persian report generator using open-source Vazirmatn font.
 * Zero iText dependency or glyph-reshaping hacks needed!
 */
object PdfReportExporter {

    private const val PAGE_W = 595 // A4 points
    private const val PAGE_H = 842
    private const val MARGIN = 32f
    private const val ROW_H = 24f

    fun export(
        context: Context,
        title: String,
        subtitle: String,
        kpiPairs: List<Pair<String, String>>,
        headers: List<String>,
        rows: List<List<String>>,
    ): ByteArray {
        val regularTf = ResourcesCompat.getFont(context, R.font.vazirmatn_regular)
        val boldTf = ResourcesCompat.getFont(context, R.font.vazirmatn_bold)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = boldTf
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCFBF1")
            textSize = 11f
            typeface = regularTf
        }
        val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#042F2E")
            textSize = 9.5f
            typeface = boldTf
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F1716")
            textSize = 8.5f
            typeface = regularTf
        }
        val kpiLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475553")
            textSize = 8.5f
            typeface = regularTf
        }
        val kpiValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F766E")
            textSize = 11f
            typeface = boldTf
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val linePaint = Paint().apply {
            color = Color.parseColor("#DCE5E2")
            strokeWidth = 0.7f
        }

        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN

        // Header banner
        bgPaint.color = Color.parseColor("#0F766E")
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + 66f), 10f, 10f, bgPaint)
        drawRtlText(canvas, title, titlePaint, MARGIN + 16f, y + 14f, PAGE_W - 2 * MARGIN - 32f)
        drawRtlText(canvas, subtitle, subtitlePaint, MARGIN + 16f, y + 40f, PAGE_W - 2 * MARGIN - 32f)
        y += 80f

        // KPI boxes
        if (kpiPairs.isNotEmpty()) {
            val gap = 8f
            val boxW = (PAGE_W - 2 * MARGIN - gap * (kpiPairs.size - 1)) / kpiPairs.size
            kpiPairs.forEachIndexed { idx, (label, value) ->
                val left = PAGE_W - MARGIN - (idx + 1) * boxW - idx * gap
                bgPaint.color = Color.parseColor("#F0F4F2")
                canvas.drawRoundRect(RectF(left, y, left + boxW, y + 44f), 8f, 8f, bgPaint)
                drawRtlText(canvas, label, kpiLabelPaint, left + 8f, y + 8f, boxW - 16f)
                drawRtlText(canvas, value, kpiValuePaint, left + 8f, y + 23f, boxW - 16f)
            }
            y += 58f
        }

        val tableW = PAGE_W - 2 * MARGIN
        val colCount = headers.size.coerceAtLeast(1)
        val colW = tableW / colCount

        fun drawTableHeader() {
            bgPaint.color = Color.parseColor("#CCFBF1")
            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + ROW_H, bgPaint)
            headers.forEachIndexed { i, h ->
                val rightEdge = PAGE_W - MARGIN - i * colW
                drawRtlText(canvas, h, headerTextPaint, rightEdge - colW + 4f, y + 6f, colW - 8f)
            }
            y += ROW_H
        }

        drawTableHeader()

        rows.forEachIndexed { rIdx, row ->
            if (y + ROW_H > PAGE_H - MARGIN - 20f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                canvas = page.canvas
                y = MARGIN
                drawTableHeader()
            }
            if (rIdx % 2 == 1) {
                bgPaint.color = Color.parseColor("#F7F9F8")
                canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + ROW_H, bgPaint)
            }
            row.take(colCount).forEachIndexed { i, cell ->
                val rightEdge = PAGE_W - MARGIN - i * colW
                drawRtlText(canvas, cell.take(36), bodyPaint, rightEdge - colW + 4f, y + 6f, colW - 8f)
            }
            canvas.drawLine(MARGIN, y + ROW_H, PAGE_W - MARGIN, y + ROW_H, linePaint)
            y += ROW_H
        }

        doc.finishPage(page)
        val baos = ByteArrayOutputStream()
        doc.writeTo(baos)
        doc.close()
        return baos.toByteArray()
    }

    private fun drawRtlText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        left: Float,
        top: Float,
        width: Float,
    ) {
        val w = width.toInt().coerceAtLeast(1)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, w)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .setMaxLines(1)
            .build()
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
    }
}
