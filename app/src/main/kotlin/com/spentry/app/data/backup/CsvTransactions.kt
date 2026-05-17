package com.spentry.app.data.backup

import com.spentry.app.core.money.Money
import com.spentry.app.core.money.toMajorString
import com.spentry.app.data.db.AppDatabase
import com.spentry.app.data.db.entity.TransactionEntity
import com.spentry.app.domain.model.TransactionType
import com.spentry.app.domain.usecase.AddTransactionUseCase
import com.spentry.app.domain.usecase.TransactionDraft
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CsvExporter @Inject constructor(
    private val db: AppDatabase,
) {
    suspend fun exportTransactionsCsv(): String {
        val accounts = db.accountDao().observeAll().first().associateBy { it.id }
        val categories = db.categoryDao().observeAll().first().associateBy { it.id }
        val txs = db.transactionDao().observeRecent(Int.MAX_VALUE).first()

        val sb = StringBuilder()
        sb.appendLine("date,type,amount,currency,account,toAccount,category,notes")
        txs.forEach { t ->
            sb.append(t.date.toString()).append(',')
            sb.append(t.type.name).append(',')
            sb.append(majorDecimal(t)).append(',')
            sb.append(t.currencyCode).append(',')
            sb.append(csvField(accounts[t.accountId]?.name)).append(',')
            sb.append(csvField(t.transferToAccountId?.let { accounts[it]?.name })).append(',')
            sb.append(csvField(t.categoryId?.let { categories[it]?.name })).append(',')
            sb.append(csvField(t.notes))
            sb.append('\n')
        }
        return sb.toString()
    }

    private fun majorDecimal(t: TransactionEntity): String =
        Money(t.amountMinor, t.currencyCode).toMajorString()

    private fun csvField(v: String?): String {
        if (v.isNullOrEmpty()) return ""
        val needsQuote = v.contains(',') || v.contains('"') || v.contains('\n') || v.contains('\r')
        val escaped = v.replace("\"", "\"\"")
        return if (needsQuote) "\"$escaped\"" else escaped
    }
}

@Singleton
class CsvImporter @Inject constructor(
    private val db: AppDatabase,
    private val addTransaction: AddTransactionUseCase,
) {
    data class Result(val imported: Int, val skipped: Int, val errors: List<String>)

    suspend fun importTransactionsCsv(text: String): Result {
        val accounts = db.accountDao().observeAll().first().associateBy { it.name.trim().lowercase() }
        val categories = db.categoryDao().observeAll().first().associateBy { it.name.trim().lowercase() }

        val rows = parseCsv(text)
        if (rows.isEmpty()) return Result(0, 0, listOf("Empty file"))
        val header = rows.first().map { it.trim().lowercase() }
        val idx = mapOf(
            "date" to header.indexOf("date"),
            "type" to header.indexOf("type"),
            "amount" to header.indexOf("amount"),
            "currency" to header.indexOf("currency"),
            "account" to header.indexOf("account"),
            "toAccount" to header.indexOf("toaccount"),
            "category" to header.indexOf("category"),
            "notes" to header.indexOf("notes"),
        )
        if (idx["date"]!! < 0 || idx["type"]!! < 0 || idx["amount"]!! < 0 || idx["account"]!! < 0) {
            return Result(0, 0, listOf("Missing required columns: date, type, amount, account"))
        }

        var imported = 0
        var skipped = 0
        val errors = mutableListOf<String>()

        rows.drop(1).forEachIndexed { i, row ->
            val lineNo = i + 2
            try {
                val date = LocalDate.parse(row[idx["date"]!!].trim())
                val type = TransactionType.valueOf(row[idx["type"]!!].trim().uppercase())
                val amountStr = row[idx["amount"]!!].trim()
                val currency = idx["currency"]!!.let { if (it >= 0 && it < row.size) row[it].trim() else "USD" }
                    .ifEmpty { "USD" }
                val amount = Money.fromMajorString(amountStr, currency)?.amountMinor
                    ?: run { errors += "L$lineNo: invalid amount"; skipped++; return@forEachIndexed }
                val accountName = row[idx["account"]!!].trim().lowercase()
                val accountId = accounts[accountName]?.id
                    ?: run { errors += "L$lineNo: unknown account '$accountName'"; skipped++; return@forEachIndexed }
                val toAccountId = idx["toAccount"]!!.takeIf { it >= 0 }?.let { row.getOrNull(it)?.trim()?.lowercase() }
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { accounts[it]?.id ?: run { errors += "L$lineNo: unknown to-account '$it'"; null } }
                val categoryId = idx["category"]!!.takeIf { it >= 0 }?.let { row.getOrNull(it)?.trim()?.lowercase() }
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { categories[it]?.id ?: run { errors += "L$lineNo: unknown category '$it'"; null } }
                val notes = idx["notes"]!!.takeIf { it >= 0 }?.let { row.getOrNull(it)?.trim() }?.ifEmpty { null }

                addTransaction(
                    TransactionDraft(
                        type = type,
                        amountMinor = amount,
                        currencyCode = currency,
                        accountId = accountId,
                        categoryId = categoryId,
                        transferToAccountId = toAccountId,
                        date = date,
                        notes = notes,
                    )
                )
                imported++
            } catch (e: Exception) {
                errors += "L$lineNo: ${e.message ?: "parse error"}"
                skipped++
            }
        }
        return Result(imported, skipped, errors)
    }

    private fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var cur = StringBuilder()
        var row = mutableListOf<String>()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes -> when {
                    c == '"' && i + 1 < text.length && text[i + 1] == '"' -> { cur.append('"'); i++ }
                    c == '"' -> inQuotes = false
                    else -> cur.append(c)
                }
                c == '"' -> inQuotes = true
                c == ',' -> { row.add(cur.toString()); cur = StringBuilder() }
                c == '\n' -> {
                    row.add(cur.toString()); cur = StringBuilder()
                    if (row.any { it.isNotEmpty() }) rows.add(row)
                    row = mutableListOf()
                }
                c == '\r' -> { /* skip */ }
                else -> cur.append(c)
            }
            i++
        }
        if (cur.isNotEmpty() || row.isNotEmpty()) {
            row.add(cur.toString())
            if (row.any { it.isNotEmpty() }) rows.add(row)
        }
        return rows
    }
}
