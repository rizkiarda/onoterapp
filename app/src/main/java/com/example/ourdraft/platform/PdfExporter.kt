package com.example.ourdraft.platform

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.ourdraft.domain.model.BrushType
import com.example.ourdraft.domain.model.Note
import java.io.File
import java.io.FileOutputStream

/**
 * Mengekspor catatan (judul, checklist, isi teks, dan coretan vektor) ke file PDF
 * menggunakan Android PdfDocument bawaan tanpa library eksternal.
 */
object PdfExporter {

    private const val PAGE_WIDTH = 595   // A4 width (72 dpi)
    private const val PAGE_HEIGHT = 842  // A4 height (72 dpi)
    private const val MARGIN = 40f

    fun exportAndShare(context: Context, note: Note) {
        val pdfUri = createPdfFile(context, note)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdfUri)
            putExtra(Intent.EXTRA_SUBJECT, note.title.ifBlank { "Catatan o'Noter" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Catatan (PDF)"))
    }

    private fun createPdfFile(context: Context, note: Note): Uri {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        var cursorY = MARGIN + 10f
        val contentWidth = (PAGE_WIDTH - MARGIN * 2).toInt()

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 20f
            isFakeBoldText = true
        }
        val titleLayout = StaticLayout.Builder.obtain(
            note.title.ifBlank { "Tanpa Judul" },
            0,
            note.title.ifBlank { "Tanpa Judul" }.length,
            titlePaint,
            contentWidth
        ).build()

        canvas.save()
        canvas.translate(MARGIN, cursorY)
        titleLayout.draw(canvas)
        canvas.restore()
        cursorY += titleLayout.height + 16f

        if (note.checklist.isNotEmpty()) {
            val checkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 13f
            }
            note.checklist.forEach { item ->
                val prefix = if (item.isChecked) "[x] " else "[ ] "
                val line = prefix + item.text
                canvas.drawText(line, MARGIN, cursorY, checkPaint)
                cursorY += 20f
            }
            cursorY += 8f
        }

        if (note.content.isNotBlank()) {
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 13f
            }
            val bodyLayout = StaticLayout.Builder.obtain(
                note.content,
                0,
                note.content.length,
                bodyPaint,
                contentWidth
            ).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()

            canvas.save()
            canvas.translate(MARGIN, cursorY)
            bodyLayout.draw(canvas)
            canvas.restore()
            cursorY += bodyLayout.height + 16f
        }

        // Gambar coretan vektor (disesuaikan skala agar muat di halaman PDF)
        if (note.strokes.isNotEmpty()) {
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val scale = 0.55f
            canvas.save()
            canvas.translate(MARGIN, cursorY)
            canvas.scale(scale, scale)

            note.strokes.forEach { stroke ->
                if (stroke.points.isEmpty()) return@forEach
                strokePaint.color = stroke.colorArgb.toInt()
                strokePaint.alpha = if (stroke.brushType == BrushType.HIGHLIGHTER) 90 else 255
                strokePaint.strokeWidth = if (stroke.brushType == BrushType.HIGHLIGHTER) {
                    stroke.strokeWidth * 2.5f
                } else {
                    stroke.strokeWidth
                }
                val path = Path().apply {
                    moveTo(stroke.points.first().x, stroke.points.first().y)
                    stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                canvas.drawPath(path, strokePaint)
            }
            canvas.restore()
        }

        document.finishPage(page)

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = note.title.ifBlank { "ourdraft_note" }
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(32)
        val outFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.pdf")

        FileOutputStream(outFile).use { stream ->
            document.writeTo(stream)
        }
        document.close()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
    }
}
