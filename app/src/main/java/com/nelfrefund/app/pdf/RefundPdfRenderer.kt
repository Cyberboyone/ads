package com.nelfrefund.app.pdf

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

class RefundPdfRenderer {
    fun render(context: Context, requestId: String, content: RefundPdfDocument): File {
        val exportDirectory = File(context.filesDir, "exports").apply { mkdirs() }
        val output = File(exportDirectory, "$requestId.pdf")
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 42f
        val bottom = pageHeight - margin
        val lineHeight = if (content.isTable) 17f else 16f
        // Letters use a Times-compatible serif at 12 pt (Liberation Serif, metric-compatible with
        // Times New Roman, bundled because Times New Roman is not available on Android).
        // Tables keep the sans-serif layout.
        val letter = !content.isTable
        val regularFace = if (letter) {
            Typeface.createFromAsset(context.assets, "fonts/LiberationSerif-Regular.ttf")
        } else {
            Typeface.create("sans-serif", Typeface.NORMAL)
        }
        val boldFace = if (letter) {
            Typeface.createFromAsset(context.assets, "fonts/LiberationSerif-Bold.ttf")
        } else {
            Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF000000.toInt()
            textSize = if (letter) 12f else 11f
            typeface = regularFace
        }
        val strongPaint = Paint(bodyPaint).apply {
            textSize = 12f
            typeface = boldFace
        }
        val separatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD7DFDB.toInt()
            strokeWidth = 0.7f
        }
        var pageNumber = 0
        var page = newPage(document, pageNumber++, pageWidth, pageHeight)
        var canvas = page.canvas
        var y = margin + 10f

        fun nextPage() {
            document.finishPage(page)
            page = newPage(document, pageNumber++, pageWidth, pageHeight)
            canvas = page.canvas
            y = margin + 10f
        }

        for (line in content.lines) {
            y += line.gapBefore
            if (content.isTable && line.tableLabel != null && line.tableValue != null) {
                val labelLines = wrap(line.tableLabel, strongPaint, 160)
                val valueLines = wrap(line.tableValue, bodyPaint, (pageWidth - 2 * margin - 185).toInt())
                val rowCount = maxOf(labelLines.size, valueLines.size)
                for (index in 0 until rowCount) {
                    if (y + lineHeight > bottom) nextPage()
                    labelLines.getOrNull(index)?.let { canvas.drawText(it, margin, y, strongPaint) }
                    valueLines.getOrNull(index)?.let { canvas.drawText(it, margin + 185f, y, bodyPaint) }
                    y += lineHeight
                }
                if (y + 4f > bottom) nextPage()
                canvas.drawLine(margin, y - 4f, pageWidth - margin, y - 4f, separatorPaint)
                y += 4f
            } else {
                val paint = if (line.emphasis) strongPaint else bodyPaint
                wrap(line.text, paint, (pageWidth - 2 * margin).toInt()).forEach { text ->
                    if (y + lineHeight > bottom) nextPage()
                    canvas.drawText(text, margin, y, paint)
                    y += lineHeight
                }
            }
        }
        document.finishPage(page)
        try {
            FileOutputStream(output).use { stream -> document.writeTo(stream) }
        } finally {
            document.close()
        }
        return output
    }

    private fun newPage(document: PdfDocument, number: Int, width: Int, height: Int) =
        document.startPage(PdfDocument.PageInfo.Builder(width, height, number + 1).create())

    private fun wrap(text: String, paint: Paint, maxWidth: Int): List<String> {
        if (text.isBlank()) return listOf("")
        val result = mutableListOf<String>()
        var line = ""
        for (word in text.split(Regex("\\s+"))) {
            if (paint.measureText(word) > maxWidth) {
                if (line.isNotEmpty()) {
                    result += line
                    line = ""
                }
                var chunk = ""
                for (character in word) {
                    val candidate = chunk + character
                    if (chunk.isNotEmpty() && paint.measureText(candidate) > maxWidth) {
                        result += chunk
                        chunk = character.toString()
                    } else {
                        chunk = candidate
                    }
                }
                line = chunk
                continue
            }
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (line.isNotEmpty() && paint.measureText(candidate) > maxWidth) {
                result += line
                line = word
            } else {
                line = candidate
            }
        }
        if (line.isNotEmpty()) result += line
        return result
    }
}
