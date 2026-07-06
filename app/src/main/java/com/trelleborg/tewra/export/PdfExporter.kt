package com.trelleborg.tewra.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.trelleborg.tewra.R
import com.trelleborg.tewra.model.RiskAssessment
import com.trelleborg.tewra.model.RiskBand
import com.trelleborg.tewra.model.RiskItem
import com.trelleborg.tewra.model.riskBand
import java.io.File

object PdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val LEFT = 23f
    private const val RIGHT = 23f
    private const val CONTENT_WIDTH = PAGE_WIDTH - LEFT - RIGHT
    private const val LIGHT_BLUE = 0xffd9edf2.toInt()
    private const val GRID = 0xff242424.toInt()
    private const val TEXT = 0xff1d1d1d.toInt()

    private val columnWidths = floatArrayOf(57f, 72f, 44f, 78f, 28f, 28f, 28f, 75f, 55f, 28f, 28f, 28f)
    private val headers = listOf(
        "Hazard", "Risk", "Who is\nat risk", "Existing control\nmeasures",
        "Severity", "Likelihood", "Risk Rating", "Additional actions", "By who\nand when",
        "Severity", "Likelihood", "Risk Rating"
    )

    fun write(context: Context, uri: Uri, assessment: RiskAssessment) {
        val document = PdfDocument()
        try {
            var pageNumber = 1
            val cover = document.startPage(newPage(pageNumber++))
            drawCover(context, cover.canvas, assessment)
            document.finishPage(cover)

            val rows = if (assessment.hazards.isEmpty()) listOf(RiskItem(hazard = "No hazards added")) else assessment.hazards
            var rowIndex = 0
            while (rowIndex < rows.size) {
                val page = document.startPage(newPage(pageNumber))
                val canvas = page.canvas
                var y = 30f
                y = drawRiskTableHeader(canvas, y)
                while (rowIndex < rows.size) {
                    val item = rows[rowIndex]
                    val rowHeight = calculateRowHeight(item)
                    if (y + rowHeight > PAGE_HEIGHT - 38f && y > 95f) break
                    drawRiskRow(canvas, item, y, rowHeight)
                    y += rowHeight
                    rowIndex++
                }
                drawPageFooter(canvas, pageNumber)
                document.finishPage(page)
                pageNumber++
            }

            context.contentResolver.openOutputStream(uri)?.use { output -> document.writeTo(output) }
                ?: error("Unable to open destination file")
        } finally {
            document.close()
        }
    }

    private fun newPage(number: Int): PdfDocument.PageInfo =
        PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number).create()

    private fun drawCover(context: Context, canvas: Canvas, assessment: RiskAssessment) {
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GRID; style = Paint.Style.STROKE; strokeWidth = 0.8f }
        val titlePaint = textPaint(21f, bold = false)
        val bold = textPaint(9f, bold = true)
        val normal = textPaint(8.4f)

        // Top header: logo and title
        canvas.drawRect(LEFT, 38f, PAGE_WIDTH - RIGHT, 166f, line)
        canvas.drawLine(150f, 38f, 150f, 166f, line)
        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.trelleborg_logo)
        drawBitmapContain(canvas, logo, 32f, 60f, 108f, 86f)
        val title = "Risk Assessment: ${assessment.raNumber.ifBlank { "TEW_RA_XX_XXX" }}"
        canvas.drawText(title, 158f, 83f, titlePaint)
        canvas.drawLine(150f, 118f, PAGE_WIDTH - RIGHT, 118f, line)
        canvas.drawLine(386f, 118f, 386f, 166f, line)
        canvas.drawLine(498f, 118f, 498f, 166f, line)
        drawLabelValue(canvas, "Activity:", assessment.activity, 155f, 122f, 226f, 40f, bold, normal)
        drawLabelValue(canvas, "Location:", assessment.location, 391f, 122f, 102f, 40f, bold, normal)
        drawLabelValue(canvas, "Date of Assessment:", assessment.assessmentDate, 503f, 122f, 64f, 40f, bold, normal)

        // Guidance notes and signature panel
        canvas.drawRect(LEFT, 166f, 309f, 470f, line)
        val guidance = "This risk assessment must be reviewed after any accident, significant change or if existing controls are no longer considered effective.\n\n" +
            "All actions identified during the assessment must be completed within agreed timescales.\n\n" +
            "Relevant findings and control measures must be communicated to all affected employees and contractors."
        drawWrapped(canvas, guidance, 32f, 222f, 264f, normal, 12f)

        canvas.drawRect(309f, 166f, PAGE_WIDTH - RIGHT, 470f, line)
        drawCentered(canvas, "Signatures", 309f, 183f, PAGE_WIDTH - RIGHT, 200f, textPaint(10f, bold = true))
        drawCentered(canvas, "Confirming the findings and control measures identified in this risk assessment", 315f, 206f, PAGE_WIDTH - RIGHT - 6f, 218f, normal)
        drawCentered(canvas, "have been reviewed and accepted.", 315f, 220f, PAGE_WIDTH - RIGHT - 6f, 232f, normal)
        canvas.drawLine(309f, 238f, PAGE_WIDTH - RIGHT, 238f, line)
        canvas.drawLine(395f, 238f, 395f, 470f, line)
        val signatureRows = listOf(
            "Assessor(s)" to assessment.assessor,
            "Operator(s)" to assessment.operators,
            "Department Manager" to assessment.departmentManager,
            "Plant Manager" to assessment.plantManager,
            "HSE Officer" to assessment.hseOfficer
        )
        val roleHeight = 46.4f
        signatureRows.forEachIndexed { index, (role, name) ->
            val top = 238f + index * roleHeight
            val bottom = top + roleHeight
            canvas.drawLine(309f, bottom, PAGE_WIDTH - RIGHT, bottom, line)
            canvas.drawText(role, 316f, top + 17f, textPaint(8.7f, bold = true))
            if (name.isNotBlank()) canvas.drawText(name, 402f, top + 13f, textPaint(7.2f))
            val signature = loadSignature(assessment.signatures[role])
            if (signature != null) drawBitmapContain(canvas, signature, 402f, top + 16f, 152f, 25f)
        }

        // Review date table
        canvas.drawRect(LEFT, 470f, 309f, 615f, line)
        drawCentered(canvas, "Review dates:", LEFT, 472f, 309f, 491f, textPaint(9f, bold = true))
        canvas.drawLine(LEFT, 495f, 309f, 495f, line)
        val reviews = assessment.reviewDates.toList().let { if (it.size >= 4) it else it + List(4 - it.size) { "" } }
        repeat(4) { index ->
            val top = 495f + index * 30f
            canvas.drawLine(LEFT, top + 30f, 309f, top + 30f, line)
            canvas.drawText("${index + 1}.", 30f, top + 19f, normal)
            canvas.drawText(reviews[index], 56f, top + 19f, normal)
        }

        drawLegend(canvas, 232f, 632f)
        drawRiskMatrix(canvas, 396f, 505f)
        drawPageFooter(canvas, 1)
    }

    private fun drawLabelValue(
        canvas: Canvas,
        label: String,
        value: String,
        x: Float,
        top: Float,
        width: Float,
        height: Float,
        labelPaint: Paint,
        valuePaint: Paint
    ) {
        canvas.drawText(label, x, top + 10f, labelPaint)
        drawWrapped(canvas, value, x, top + 23f, width - 4f, valuePaint, 9f, maxLines = 2)
    }

    private fun drawLegend(canvas: Canvas, x: Float, y: Float) {
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GRID; style = Paint.Style.STROKE; strokeWidth = 0.7f }
        val bands = listOf(
            "1-6" to RiskBand.INSIGNIFICANT,
            "7-12" to RiskBand.LOW,
            "13-29" to RiskBand.MEDIUM,
            "30-35" to RiskBand.HIGH,
            "36" to RiskBand.CRITICAL
        )
        val leftWidth = 74f
        val rightWidth = 72f
        val rowH = 13f
        bands.forEachIndexed { index, (range, band) ->
            val top = y + index * rowH
            canvas.drawRect(x, top, x + leftWidth, top + rowH, line)
            canvas.drawRect(x + leftWidth, top, x + leftWidth + rightWidth, top + rowH, Paint().apply { color = bandColor(band) })
            canvas.drawRect(x + leftWidth, top, x + leftWidth + rightWidth, top + rowH, line)
            canvas.drawText(range, x + 24f, top + 9f, textPaint(6.7f))
            canvas.drawText(band.label, x + leftWidth + 5f, top + 9f, textPaint(6.7f, bold = true))
        }
        val bottom = y + bands.size * rowH
        canvas.drawRect(x, bottom, x + leftWidth, bottom + 14f, line)
        canvas.drawRect(x + leftWidth, bottom, x + leftWidth + rightWidth, bottom + 14f, line)
        canvas.drawText("If greater than 12", x + 4f, bottom + 10f, textPaint(6.3f))
        canvas.drawText("Action Needed", x + leftWidth + 5f, bottom + 10f, textPaint(6.3f))
    }

    private fun drawRiskMatrix(canvas: Canvas, x: Float, y: Float) {
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GRID; style = Paint.Style.STROKE; strokeWidth = 0.6f }
        val firstCol = 56f
        val cell = 26f
        val headerH = 104f
        val rowH = 22f
        canvas.drawRect(x, y, x + firstCol + cell * 6, y + headerH + rowH * 6, line)
        drawVerticalCentered(canvas, "Risk Assessment = Level of Risk", x + 5f, y + 5f, firstCol - 10f, headerH - 10f, textPaint(6.3f))
        (1..6).forEach { severity ->
            val cellX = x + firstCol + (severity - 1) * cell
            canvas.drawRect(cellX, y, cellX + cell, y + headerH, line)
            val label = when (severity) {
                1 -> "1. No injury or damage"
                2 -> "2. First aid or minor property damage"
                3 -> "3. <3 days absence or moderate property damage"
                4 -> "4. >3 days absence or major property damage"
                5 -> "5. Long term injury or major property damage"
                else -> "6. Death or disabling injury"
            }
            drawVerticalCentered(canvas, label, cellX + 2f, y + 3f, cell - 4f, headerH - 6f, textPaint(5.2f))
        }
        val likelihoodLabels = listOf("1. Almost\nimpossible", "2. Very unlikely", "3. Unlikely\n<50/50 chance", "4. Likely\n>50/50 chance", "5. Very likely", "6. Virtually\ncertain")
        (1..6).forEach { likelihood ->
            val rowY = y + headerH + (likelihood - 1) * rowH
            canvas.drawRect(x, rowY, x + firstCol, rowY + rowH, line)
            drawWrapped(canvas, likelihoodLabels[likelihood - 1], x + 3f, rowY + 7f, firstCol - 5f, textPaint(5.4f), 6f, maxLines = 2)
            (1..6).forEach { severity ->
                val cellX = x + firstCol + (severity - 1) * cell
                val score = severity * likelihood
                canvas.drawRect(cellX, rowY, cellX + cell, rowY + rowH, Paint().apply { color = bandColor(riskBand(score)) })
                canvas.drawRect(cellX, rowY, cellX + cell, rowY + rowH, line)
                drawCentered(canvas, score.toString(), cellX, rowY + 2f, cellX + cell, rowY + rowH, textPaint(6.2f, bold = true))
            }
        }
    }

    private fun drawRiskTableHeader(canvas: Canvas, top: Float): Float {
        var x = LEFT
        val height = 58f
        headers.forEachIndexed { index, header ->
            val width = columnWidths[index]
            canvas.drawRect(x, top, x + width, top + height, Paint().apply { color = LIGHT_BLUE })
            canvas.drawRect(x, top, x + width, top + height, borderPaint())
            if (index in listOf(4, 5, 6, 9, 10, 11)) {
                drawVerticalCentered(canvas, header, x + 1f, top + 1f, width - 2f, height - 2f, textPaint(6.2f, bold = true))
            } else {
                drawCenteredWrapped(canvas, header, x + 2f, top + 6f, width - 4f, height - 6f, textPaint(7.5f, bold = true), 8.2f)
            }
            x += width
        }
        return top + height
    }

    private fun calculateRowHeight(item: RiskItem): Float {
        val textValues = listOf(item.hazard, item.risk, item.whoAtRisk, item.existingControls, item.additionalActions, item.actionOwnerAndDue)
        val widths = listOf(columnWidths[0], columnWidths[1], columnWidths[2], columnWidths[3], columnWidths[7], columnWidths[8])
        var maxLines = 1
        textValues.forEachIndexed { index, value ->
            maxLines = maxOf(maxLines, wrapLines(value, textPaint(6.7f), widths[index] - 5f).size)
        }
        return maxOf(26f, maxLines * 8f + 7f)
    }

    private fun drawRiskRow(canvas: Canvas, item: RiskItem, top: Float, height: Float) {
        val values = listOf(
            item.hazard,
            item.risk,
            item.whoAtRisk,
            item.existingControls,
            item.severity.toString(),
            item.likelihood.toString(),
            item.initialRating.toString(),
            item.additionalActions,
            item.actionOwnerAndDue,
            item.residualSeverity.toString(),
            item.residualLikelihood.toString(),
            item.residualRating.toString()
        )
        var x = LEFT
        values.forEachIndexed { index, value ->
            val width = columnWidths[index]
            val fill = when (index) {
                6 -> bandColor(riskBand(item.initialRating))
                11 -> bandColor(riskBand(item.residualRating))
                else -> Color.WHITE
            }
            canvas.drawRect(x, top, x + width, top + height, Paint().apply { color = fill })
            canvas.drawRect(x, top, x + width, top + height, borderPaint())
            if (index in listOf(4, 5, 6, 9, 10, 11)) {
                drawCentered(canvas, value, x, top, x + width, top + height, textPaint(7.1f, bold = true))
            } else {
                drawWrapped(canvas, value, x + 2.5f, top + 8f, width - 5f, textPaint(6.7f), 8f, maxLines = 100)
            }
            x += width
        }
    }

    private fun drawPageFooter(canvas: Canvas, pageNumber: Int) {
        canvas.drawText("HE-301-F4", LEFT, PAGE_HEIGHT - 16f, textPaint(7.2f))
        canvas.drawText("Issue 4", PAGE_WIDTH / 2f - 14f, PAGE_HEIGHT - 16f, textPaint(7.2f))
        canvas.drawText("May 2026", PAGE_WIDTH - 87f, PAGE_HEIGHT - 16f, textPaint(7.2f))
        canvas.drawText("Page $pageNumber", PAGE_WIDTH - 47f, 24f, textPaint(6.7f))
    }

    private fun textPaint(size: Float, bold: Boolean = false): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TEXT
        textSize = size
        typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
    }

    private fun borderPaint(): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = GRID
        style = Paint.Style.STROKE
        strokeWidth = 0.65f
    }

    private fun drawWrapped(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Float,
        paint: Paint,
        lineHeight: Float,
        maxLines: Int = Int.MAX_VALUE
    ): Int {
        val lines = wrapLines(text, paint, width).take(maxLines)
        lines.forEachIndexed { index, line -> canvas.drawText(line, x, y + index * lineHeight, paint) }
        return lines.size
    }

    private fun drawCenteredWrapped(canvas: Canvas, text: String, x: Float, y: Float, width: Float, height: Float, paint: Paint, lineHeight: Float) {
        val lines = wrapLines(text, paint, width)
        val total = lines.size * lineHeight
        var baseline = y + (height - total) / 2f + lineHeight - 2f
        lines.forEach { line ->
            val tx = x + (width - paint.measureText(line)) / 2f
            canvas.drawText(line, tx, baseline, paint)
            baseline += lineHeight
        }
    }

    private fun drawCentered(canvas: Canvas, text: String, left: Float, top: Float, right: Float, bottom: Float, paint: Paint) {
        val x = left + (right - left - paint.measureText(text)) / 2f
        val y = top + (bottom - top - paint.descent() - paint.ascent()) / 2f
        canvas.drawText(text, x, y, paint)
    }

    private fun drawVerticalCentered(canvas: Canvas, text: String, x: Float, y: Float, width: Float, height: Float, paint: Paint) {
        canvas.save()
        canvas.rotate(-90f, x + width / 2f, y + height / 2f)
        val rotatedWidth = height
        val rotatedHeight = width
        val lines = wrapLines(text, paint, rotatedWidth - 4f)
        val lineH = paint.textSize + 1.5f
        val total = lines.size * lineH
        var baseline = y + height / 2f - rotatedHeight / 2f + (rotatedHeight - total) / 2f + lineH - 2f
        lines.forEach { line ->
            val tx = x + width / 2f - rotatedWidth / 2f + (rotatedWidth - paint.measureText(line)) / 2f
            canvas.drawText(line, tx, baseline, paint)
            baseline += lineH
        }
        canvas.restore()
    }

    private fun wrapLines(text: String, paint: Paint, width: Float): List<String> {
        if (text.isBlank()) return listOf("")
        val output = mutableListOf<String>()
        text.replace("\r", "").split("\n").forEach { sourceLine ->
            if (sourceLine.isBlank()) {
                output += ""
            } else {
                var current = ""
                sourceLine.trim().split(Regex("\\s+")).forEach { word ->
                    val candidate = if (current.isBlank()) word else "$current $word"
                    if (paint.measureText(candidate) <= width || current.isBlank()) {
                        current = candidate
                    } else {
                        output += current
                        current = word
                    }
                }
                output += current
            }
        }
        return output
    }

    private fun bandColor(band: RiskBand): Int = when (band) {
        RiskBand.INSIGNIFICANT -> 0xffa9d66f.toInt()
        RiskBand.LOW -> 0xff8bc34a.toInt()
        RiskBand.MEDIUM -> 0xffffb82e.toInt()
        RiskBand.HIGH -> 0xffff3d24.toInt()
        RiskBand.CRITICAL -> 0xffe00000.toInt()
    }

    private fun drawBitmapContain(canvas: Canvas, bitmap: Bitmap, x: Float, y: Float, width: Float, height: Float) {
        val scale = minOf(width / bitmap.width, height / bitmap.height)
        val w = bitmap.width * scale
        val h = bitmap.height * scale
        val left = x + (width - w) / 2f
        val top = y + (height - h) / 2f
        canvas.drawBitmap(bitmap, null, android.graphics.RectF(left, top, left + w, top + h), null)
    }

    private fun loadSignature(path: String?): Bitmap? = path?.let { candidate ->
        runCatching {
            val file = File(candidate)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }.getOrNull()
    }
}
