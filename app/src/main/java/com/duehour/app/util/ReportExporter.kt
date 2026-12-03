package com.duehour.app.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.duehour.app.data.model.InstallmentStatus
import com.duehour.app.data.model.PurchasePlan
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    fun exportCsvToDownloads(context: Context, plans: List<PurchasePlan>): Result<String> = runCatching {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val fileName = "DueHour_Report_$timestamp.csv"
        val sb = StringBuilder()
        sb.appendLine("Item,Provider,Purchase Date,Total Amount (LKR),Paid Amount (LKR),Remaining (LKR),Status")
        plans.forEach { plan ->
            val paid = plan.installments.sumOf { it.amountPaid }
            val remaining = (plan.totalPrice - paid).coerceAtLeast(0.0)
            val status = when {
                remaining <= 0.01 -> "Completed"
                plan.installments.any { it.status() == InstallmentStatus.OVERDUE || it.status() == InstallmentStatus.DUE_SOON } -> "Due"
                else -> "Active"
            }
            val safeItem = "\"${plan.itemName.replace("\"", "\"\"")}\""
            val safeProvider = "\"${plan.providerName.replace("\"", "\"\"")}\""
            val dateStr = DateUtils.formatShortDate(plan.purchaseDateMillis)
            sb.appendLine("$safeItem,$safeProvider,$dateStr,${"%.2f".format(plan.totalPrice)},${"%.2f".format(paid)},${"%.2f".format(remaining)},$status")
        }

        writeBytesToDownloads(context, fileName, "text/csv", sb.toString().toByteArray(Charsets.UTF_8))
        fileName
    }

    fun exportPdfToDownloads(context: Context, plans: List<PurchasePlan>): Result<String> = runCatching {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val generatedStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val fileName = "DueHour_Statement_$timestamp.pdf"

        val pageWidth = 595
        val pageHeight = 842
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        drawFinancialStatement(page.canvas, pageWidth, pageHeight, plans, generatedStr)
        document.finishPage(page)

        val bytes = java.io.ByteArrayOutputStream().use { out ->
            document.writeTo(out)
            document.close()
            out.toByteArray()
        }

        writeBytesToDownloads(context, fileName, "application/pdf", bytes)
        fileName
    }

    private fun drawFinancialStatement(
        canvas: Canvas,
        width: Int,
        height: Int,
        plans: List<PurchasePlan>,
        generatedStr: String
    ) {
        val bgPaint = Paint().apply { color = Color.parseColor("#F5F7F6") }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Header Banner (Dark Obsidian -> Deep Emerald)
        val headerHeight = 168f
        val headerPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), headerHeight,
                Color.parseColor("#0B0E11"),
                Color.parseColor("#102819"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), headerHeight, headerPaint)

        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8B939C")
            textSize = 9f
        }

        // Brand badge
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#29E366") }
        canvas.drawRoundRect(RectF(28f, 24f, 52f, 48f), 6f, 6f, badgePaint)
        val brandText = whiteBold.apply { textSize = 15f }
        canvas.drawText("DueHour", 62f, 39f, brandText)
        canvas.drawText("PERSONAL BNPL & PAYMENT TRACKER", 62f, 50f, mutedLight)

        // Period & Generated
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E242B") }
        canvas.drawRoundRect(RectF(width - 130f, 24f, width - 28f, 42f), 9f, 9f, pillPaint)
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Period: All Time", width - 79f, 36f, pillText)
        mutedLight.textAlign = Paint.Align.RIGHT
        canvas.drawText("Generated $generatedStr", width - 28f, 56f, mutedLight)
        mutedLight.textAlign = Paint.Align.LEFT

        // Title
        val summaryLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#29E366")
            textSize = 9f
            letterSpacing = 0.15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("OFFICIAL SUMMARY", 28f, 84f, summaryLabel)
        whiteBold.textSize = 24f
        canvas.drawText("Financial Statement", 28f, 112f, whiteBold)

        // Totals
        val committed = plans.sumOf { it.totalPrice }
        val settled = plans.sumOf { p -> p.installments.sumOf { it.amountPaid } }
        val outstanding = (committed - settled).coerceAtLeast(0.0)
        val activeCount = plans.count { p -> p.installments.any { it.status() != InstallmentStatus.PAID } }
        val completedCount = plans.size - activeCount
        val dueCount = plans.sumOf { p ->
            p.installments.count { it.status() == InstallmentStatus.DUE_SOON || it.status() == InstallmentStatus.OVERDUE }
        }
        val progressPct = if (committed > 0) ((settled / committed) * 100).toInt().coerceIn(0, 100) else 0

        // 3 KPI Cards
        val cardTop = 136f
        val cardBottom = 216f
        val cardGap = 12f
        val cardWidth = (width - 56f - cardGap * 2) / 3f

        drawKpiCard(
            canvas, 28f, cardTop, 28f + cardWidth, cardBottom,
            Color.parseColor("#29E366"), "COMMITTED",
            CurrencyFormatter.formatLkr(committed), "$activeCount Active purchases"
        )
        drawKpiCard(
            canvas, 28f + cardWidth + cardGap, cardTop, 28f + cardWidth * 2 + cardGap, cardBottom,
            Color.parseColor("#16A34A"), "TOTAL SETTLED",
            CurrencyFormatter.formatLkr(settled), "$completedCount Completed"
        )
        drawKpiCard(
            canvas, 28f + (cardWidth + cardGap) * 2, cardTop, width - 28f, cardBottom,
            Color.parseColor("#F5C451"), "OUTSTANDING",
            CurrencyFormatter.formatLkr(outstanding), "$dueCount Due installments"
        )

        // Settlement Progress Bar Card
        val progTop = 230f
        val progBottom = 276f
        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DDE2DF")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val progRect = RectF(28f, progTop, width - 28f, progBottom)
        canvas.drawRoundRect(progRect, 10f, 10f, cardBg)
        canvas.drawRoundRect(progRect, 10f, 10f, borderPaint)

        val darkText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0E11")
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("SETTLEMENT PROGRESS", 42f, progTop + 18f, darkText)

        val trackRect = RectF(42f, progTop + 26f, width - 100f, progTop + 33f)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EBEEEC") }
        canvas.drawRoundRect(trackRect, 4f, 4f, trackPaint)

        val fillWidth = (trackRect.width() * (progressPct / 100f)).coerceAtLeast(if (progressPct > 0) 6f else 0f)
        if (fillWidth > 0f) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#29E366") }
            canvas.drawRoundRect(RectF(trackRect.left, trackRect.top, trackRect.left + fillWidth, trackRect.bottom), 4f, 4f, fillPaint)
        }

        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0E11")
            textSize = 14f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("$progressPct%", width - 42f, progTop + 31f, pctPaint)

        // Table Header
        val tableTop = 298f
        darkText.textSize = 13f
        canvas.drawText("Recent Purchases & Installments", 28f, tableTop, darkText)

        val listTop = tableTop + 14f
        val headerBar = RectF(28f, listTop, width - 28f, listTop + 26f)
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B0E11") }
        canvas.drawRoundRect(headerBar, 6f, 6f, tableHeaderPaint)

        val colText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("ITEM", 40f, listTop + 16f, colText)
        canvas.drawText("PROVIDER", 210f, listTop + 16f, colText)
        canvas.drawText("DATE", 300f, listTop + 16f, colText)
        canvas.drawText("TOTAL", 375f, listTop + 16f, colText)
        canvas.drawText("REMAINING", 445f, listTop + 16f, colText)
        canvas.drawText("STATUS", 518f, listTop + 16f, colText)

        var rowY = listTop + 26f
        val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0E11")
            textSize = 9.5f
        }
        val subRowText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C646D")
            textSize = 9f
        }

        plans.take(12).forEachIndexed { idx, plan ->
            val rowH = 34f
            val rowRect = RectF(28f, rowY, width - 28f, rowY + rowH)
            val rowBg = Paint().apply {
                color = if (idx % 2 == 0) Color.WHITE else Color.parseColor("#F9FAF9")
            }
            canvas.drawRect(rowRect, rowBg)

            val paid = plan.installments.sumOf { it.amountPaid }
            val rem = (plan.totalPrice - paid).coerceAtLeast(0.0)
            val status = when {
                rem <= 0.01 -> "Completed"
                plan.installments.any { it.status() == InstallmentStatus.OVERDUE || it.status() == InstallmentStatus.DUE_SOON } -> "Due"
                else -> "Active"
            }

            val itemClipped = if (plan.itemName.length > 22) plan.itemName.take(20) + ".." else plan.itemName
            canvas.drawText(itemClipped, 40f, rowY + 21f, rowText)
            canvas.drawText(plan.providerName.take(12), 210f, rowY + 21f, subRowText)
            canvas.drawText(DateUtils.formatShortDate(plan.purchaseDateMillis), 300f, rowY + 21f, subRowText)
            canvas.drawText("%.0f".format(plan.totalPrice), 375f, rowY + 21f, subRowText)
            canvas.drawText("%.0f".format(rem), 445f, rowY + 21f, rowText)
            canvas.drawText(status, 518f, rowY + 21f, subRowText)

            rowY += rowH
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C646D")
            textSize = 8.5f
        }
        canvas.drawText("Generated securely by DueHour Android App", 28f, height - 24f, footerPaint)
        footerPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Page 1 of 1", width - 28f, height - 24f, footerPaint)
    }

    private fun drawKpiCard(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        accentColor: Int,
        label: String,
        value: String,
        subLabel: String
    ) {
        val rect = RectF(left, top, right, bottom)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DDE2DF")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(rect, 10f, 10f, bg)
        canvas.drawRoundRect(rect, 10f, 10f, border)

        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRoundRect(RectF(left + 12f, top + 2f, right - 12f, top + 5f), 2f, 2f, accent)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C646D")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0E11")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C646D")
            textSize = 8.5f
        }

        canvas.drawText(label, left + 12f, top + 24f, labelPaint)
        canvas.drawText(value, left + 12f, top + 46f, valuePaint)
        canvas.drawText(subLabel, left + 12f, top + 66f, subPaint)
    }

    private fun writeBytesToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Failed to create download entry")
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { it.write(bytes) }
        }
    }
}
