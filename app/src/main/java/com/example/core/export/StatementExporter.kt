package com.example.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountWithBalance
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StatementFormat(val label: String, val mimeType: String, val extension: String) {
    PDF("PDF Statement", "application/pdf", "pdf"),
    CSV("CSV Spreadsheet", "text/csv", "csv")
}

object StatementExporter {

    fun filterTransactions(
        transactions: List<TransactionItem>,
        startEpochMs: Long?,
        endEpochMs: Long?,
        accountId: Long?
    ): List<TransactionItem> = transactions.filter { item ->
        val tx = item.transaction
        if (tx.voidedAtEpochMs != null) return@filter false
        val matchesStart = startEpochMs == null || tx.dateEpochMs >= startEpochMs
        val matchesEnd = endEpochMs == null || tx.dateEpochMs <= endEpochMs
        val matchesAccount = accountId == null ||
            tx.fromAccountId == accountId ||
            tx.toAccountId == accountId
        matchesStart && matchesEnd && matchesAccount
    }

    fun scopeAccounts(
        accounts: List<AccountWithBalance>,
        accountId: Long?
    ): List<AccountWithBalance> = if (accountId == null) {
        accounts
    } else {
        accounts.filter { it.account.id == accountId }
    }

    fun buildPeriodLabel(basePeriodLabel: String, accountName: String?): String =
        if (accountName.isNullOrBlank()) basePeriodLabel else "$basePeriodLabel · $accountName"

    suspend fun exportCsv(
        context: Context,
        periodLabel: String,
        transactions: List<TransactionItem>,
        accounts: List<AccountWithBalance>
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val safeName = periodLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val outFile = File(dir, "hisaab_statement_${safeName}_${System.currentTimeMillis()}.csv")
        val activeTransactions = transactions.filter { it.transaction.voidedAtEpochMs == null }

        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val totalIncome = activeTransactions
            .filter { it.transaction.type == TransactionType.INCOME }
            .sumOf { it.transaction.amountPaisa }
        val totalExpense = activeTransactions
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .sumOf { it.transaction.amountPaisa }

        outFile.bufferedWriter(Charsets.UTF_8).use { writer ->
            CsvWriter.writeBom(writer)
            CsvWriter.writeRow(writer, listOf("Statement Period", CsvWriter.safeText(periodLabel)))
            CsvWriter.writeRow(writer, listOf("Total Income (PKR)", CsvWriter.amount(totalIncome)))
            CsvWriter.writeRow(writer, listOf("Total Expense (PKR)", CsvWriter.amount(totalExpense)))
            CsvWriter.writeRow(writer, listOf("Net Flow (PKR)", CsvWriter.amount(totalIncome - totalExpense)))
            CsvWriter.writeRow(writer, emptyList())
            CsvWriter.writeRow(writer, listOf("Account Balances"))
            CsvWriter.writeRow(writer, listOf("Account Name", "Type", "Currency", "FX Rate", "Current Balance (PKR)"))
            accounts.forEach { acc ->
                CsvWriter.writeRow(
                    writer,
                    listOf(
                        CsvWriter.safeText(acc.account.name),
                        CsvWriter.safeText(acc.account.type.name),
                        CsvWriter.safeText(acc.account.currencyCode),
                        com.example.core.money.CurrencyConverter.formatRate(acc.account.fxRateMicros),
                        CsvWriter.amount(acc.balancePaisa)
                    )
                )
            }
            CsvWriter.writeRow(writer, emptyList())
            CsvWriter.writeRow(
                writer,
                listOf("Date", "Type", "Category", "From Account", "To Account", "Amount (PKR)", "Currency", "FX Rate", "Note")
            )
            val currencyByAccountId = accounts.associate { it.account.id to it.account.currencyCode }
            activeTransactions.forEach { item ->
                val tx = item.transaction
                val txCurrency = currencyByAccountId[tx.fromAccountId ?: tx.toAccountId] ?: "PKR"
                val fxRate = tx.fxRateMicrosSnapshot ?: com.example.core.money.CurrencyConverter.RATE_SCALE
                CsvWriter.writeRow(
                    writer,
                    listOf(
                        dateFmt.format(Date(tx.dateEpochMs)),
                        tx.type.name,
                        CsvWriter.safeText(item.categoryName ?: "-"),
                        CsvWriter.safeText(item.fromAccountName ?: "-"),
                        CsvWriter.safeText(item.toAccountName ?: "-"),
                        CsvWriter.amount(tx.amountPaisa),
                        CsvWriter.safeText(txCurrency),
                        com.example.core.money.CurrencyConverter.formatRate(fxRate),
                        CsvWriter.safeText(tx.note.replace('\r', ' ').replace('\n', ' '))
                    )
                )
            }
        }
        outFile
    }

    suspend fun exportPdf(
        context: Context,
        periodLabel: String,
        transactions: List<TransactionItem>,
        accounts: List<AccountWithBalance>
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val safeName = periodLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val outFile = File(dir, "hisaab_statement_${safeName}_${System.currentTimeMillis()}.pdf")
        val activeTransactions = transactions.filter { it.transaction.voidedAtEpochMs == null }

        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentRight = pageWidth - margin

        val headerBgPaint = Paint().apply { color = Color.rgb(22, 91, 64) }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(212, 238, 219)
            textSize = 10.5f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(30, 26, 23)
            textSize = 12f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.rgb(94, 84, 72)
            textSize = 9.5f
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 26, 23)
            textSize = 9.5f
            isAntiAlias = true
        }
        val incomePaint = Paint().apply {
            color = Color.rgb(27, 128, 84)
            textSize = 9.5f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val expensePaint = Paint().apply {
            color = Color.rgb(200, 70, 48)
            textSize = 9.5f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val amountRightPaint = Paint().apply {
            color = Color.rgb(30, 26, 23)
            textSize = 9.5f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.rgb(224, 213, 195)
            strokeWidth = 1f
        }
        val boxBgPaint = Paint().apply {
            color = Color.rgb(247, 243, 236)
        }

        val totalIncome = activeTransactions.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amountPaisa }
        val totalExpense = activeTransactions.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amountPaisa }
        val netFlow = totalIncome - totalExpense
        val totalNetWorth = accounts.sumOf { it.balancePaisa }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdf.startPage(pageInfo)
        var canvas: Canvas = page.canvas

        fun drawBanner(c: Canvas) {
            c.drawRect(0f, 0f, pageWidth.toFloat(), 76f, headerBgPaint)
            c.drawText("Hisaab Do Bhai — Financial Statement", margin, 34f, titlePaint)
            val generatedAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
            c.drawText("Period: $periodLabel  |  Generated: $generatedAt  |  100% Offline", margin, 54f, subtitlePaint)
        }

        fun drawFooter(c: Canvas, pNum: Int) {
            c.drawLine(margin, pageHeight - 36f, contentRight, pageHeight - 36f, dividerPaint)
            c.drawText("Hisaab Do Bhai Offline Ledger", margin, pageHeight - 20f, labelPaint)
            val pageStr = "Page $pNum"
            c.drawText(pageStr, contentRight - labelPaint.measureText(pageStr), pageHeight - 20f, labelPaint)
        }

        drawBanner(canvas)
        var y = 100f

        // Summary KPI Block
        canvas.drawRoundRect(margin, y, contentRight, y + 66f, 8f, 8f, boxBgPaint)
        canvas.drawText("STATEMENT SUMMARY", margin + 12f, y + 18f, labelPaint)
        canvas.drawText("Income: ${PkrFormatter.formatPaisa(totalIncome)}", margin + 12f, y + 36f, bodyPaint)
        canvas.drawText("Expenses: ${PkrFormatter.formatPaisa(totalExpense)}", margin + 205f, y + 36f, bodyPaint)
        canvas.drawText("Net Flow: ${PkrFormatter.formatPaisa(netFlow)}", margin + 390f, y + 36f, bodyPaint)
        canvas.drawText(
            "Total Wallet Balances: ${PkrFormatter.formatPaisa(totalNetWorth)}  (${activeTransactions.size} entries)",
            margin + 12f,
            y + 54f,
            labelPaint
        )
        y += 84f

        // Accounts table
        if (accounts.isNotEmpty()) {
            canvas.drawText("Accounts Snapshot", margin, y, sectionPaint)
            y += 14f
            accounts.take(6).forEach { acc ->
                canvas.drawText("${acc.account.name} (${acc.account.type.name})", margin, y + 4f, bodyPaint)
                canvas.drawText(PkrFormatter.formatPaisa(acc.balancePaisa), contentRight, y + 4f, amountRightPaint)
                y += 16f
            }
            y += 8f
            canvas.drawLine(margin, y, contentRight, y, dividerPaint)
            y += 18f
        }

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            c.drawText("DATE", margin, topY, labelPaint)
            c.drawText("DETAILS & CATEGORY", margin + 88f, topY, labelPaint)
            c.drawText("ACCOUNT", margin + 330f, topY, labelPaint)
            val amtHdr = "AMOUNT"
            c.drawText(amtHdr, contentRight - labelPaint.measureText(amtHdr), topY, labelPaint)
            c.drawLine(margin, topY + 6f, contentRight, topY + 6f, dividerPaint)
            return topY + 20f
        }

        canvas.drawText("Itemized Transactions", margin, y, sectionPaint)
        y += 16f
        y = drawTableHeader(canvas, y)

        val rowDateFmt = SimpleDateFormat("dd MMM yy", Locale.US)

        if (activeTransactions.isEmpty()) {
            canvas.drawText("No transactions recorded for this period.", margin, y + 8f, labelPaint)
        } else {
            activeTransactions.forEach { item ->
                if (y > pageHeight - 62f) {
                    drawFooter(canvas, pageNumber)
                    pdf.finishPage(page)
                    pageNumber += 1
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = pdf.startPage(pageInfo)
                    canvas = page.canvas
                    drawBanner(canvas)
                    y = 98f
                    y = drawTableHeader(canvas, y)
                }

                val tx = item.transaction
                val dateStr = rowDateFmt.format(Date(tx.dateEpochMs))
                val title = tx.note.ifBlank { item.categoryName ?: tx.type.name.replace('_', ' ') }
                val sub = item.categoryName?.takeIf { tx.note.isNotBlank() }?.let { " ($it)" }.orEmpty()
                val detailText = (title + sub).take(42)
                val accText = when {
                    tx.type == TransactionType.TRANSFER -> "${item.fromAccountName ?: "?"} -> ${item.toAccountName ?: "?"}"
                    tx.type == TransactionType.INCOME -> item.toAccountName ?: "-"
                    else -> item.fromAccountName ?: "-"
                }.take(20)

                val sign = when (tx.type) {
                    TransactionType.INCOME, TransactionType.DEBT_REPAYMENT_IN, TransactionType.DEBT_BORROWED -> "+"
                    TransactionType.EXPENSE, TransactionType.DEBT_REPAYMENT_OUT, TransactionType.DEBT_LENT -> "-"
                    else -> ""
                }
                val paintToUse = when (tx.type) {
                    TransactionType.INCOME, TransactionType.DEBT_REPAYMENT_IN -> incomePaint
                    TransactionType.EXPENSE, TransactionType.DEBT_REPAYMENT_OUT -> expensePaint
                    else -> amountRightPaint
                }

                canvas.drawText(dateStr, margin, y, bodyPaint)
                canvas.drawText(detailText, margin + 88f, y, bodyPaint)
                canvas.drawText(accText, margin + 330f, y, labelPaint)
                canvas.drawText("$sign${PkrFormatter.formatPaisa(tx.amountPaisa)}", contentRight, y, paintToUse)

                y += 18f
                canvas.drawLine(margin, y - 6f, contentRight, y - 6f, dividerPaint)
            }
        }

        drawFooter(canvas, pageNumber)
        pdf.finishPage(page)

        FileOutputStream(outFile).use { stream ->
            pdf.writeTo(stream)
        }
        pdf.close()
        outFile
    }

    fun pruneOldStatements(context: Context, maxAgeDays: Long = 7L): Int {
        val dir = File(context.cacheDir, "statements")
        if (!dir.exists() || !dir.isDirectory) return 0
        val cutoffMs = System.currentTimeMillis() - (maxAgeDays.coerceAtLeast(1L) * 24L * 60L * 60L * 1000L)
        var deletedCount = 0
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoffMs) {
                if (file.delete()) deletedCount++
            }
        }
        return deletedCount
    }

    fun shareFile(context: Context, file: File, format: StatementFormat): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Hisaab Do Bhai — ${format.label}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        com.example.ui.util.startActivitySafelyCompat(context, intent, "Share ${format.label}")
    }.getOrDefault(false)
}
