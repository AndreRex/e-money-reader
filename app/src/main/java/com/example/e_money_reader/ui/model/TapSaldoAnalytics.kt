package com.example.e_money_reader.ui.model

import com.example.e_money_reader.data.local.TransactionEntity
import java.util.Calendar
import kotlin.math.abs

data class TodaySpendSummary(
    val totalSpend: Long,
    val transactionCount: Int
)

data class StatementMonthSummary(
    val year: Int,
    val month: Int,
    val totalSpend: Long,
    val totalTopUp: Long,
    val transactionCount: Int
)

data class MonthDetailSummary(
    val year: Int,
    val month: Int,
    val totalSpend: Long,
    val totalTopUp: Long,
    val netDifference: Long,
    val topUpCount: Int,
    val transactions: List<TransactionEntity>
)

object TapSaldoAnalytics {

    private const val SIX_DAYS_COUNT = 6

    fun computeSixDayActivity(
        transactions: List<TransactionEntity>,
        nowMillis: Long
    ): List<Float> {
        if (transactions.isEmpty()) return List(SIX_DAYS_COUNT) { 0f }

        val dayBuckets = LongArray(SIX_DAYS_COUNT)
        val todayStart = startOfDay(nowMillis)
        val bucketStarts = LongArray(SIX_DAYS_COUNT) { index ->
            val daysAgo = (SIX_DAYS_COUNT - 1) - index
            Calendar.getInstance().apply {
                timeInMillis = todayStart
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }.timeInMillis
        }
        val windowEnd = Calendar.getInstance().apply {
            timeInMillis = todayStart
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis

        for (tx in transactions) {
            val ts = tx.timestamp
            if (ts < bucketStarts[0] || ts >= windowEnd) continue
            for (i in SIX_DAYS_COUNT - 1 downTo 0) {
                if (ts >= bucketStarts[i]) {
                    dayBuckets[i] += abs(tx.amount)
                    break
                }
            }
        }

        val maxTotal = dayBuckets.maxOrNull() ?: 0L
        if (maxTotal <= 0L) return List(SIX_DAYS_COUNT) { 0f }
        return dayBuckets.map { (it.toFloat() / maxTotal.toFloat()).coerceIn(0f, 1f) }
    }

    fun findLastTopUp(transactions: List<TransactionEntity>): TransactionEntity? {
        return transactions
            .filter { it.amount > 0L }
            .maxWithOrNull(compareBy<TransactionEntity> { it.timestamp }.thenBy { it.sequenceNumber })
    }

    fun computeTodaySpend(
        transactions: List<TransactionEntity>,
        nowMillis: Long
    ): TodaySpendSummary {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val targetYear = nowCal.get(Calendar.YEAR)
        val targetDay = nowCal.get(Calendar.DAY_OF_YEAR)

        val cal = Calendar.getInstance()
        val todaySpends = transactions.filter { tx ->
            if (tx.amount >= 0L) return@filter false
            cal.timeInMillis = tx.timestamp
            cal.get(Calendar.YEAR) == targetYear && cal.get(Calendar.DAY_OF_YEAR) == targetDay
        }
        return TodaySpendSummary(
            totalSpend = todaySpends.sumOf { -it.amount },
            transactionCount = todaySpends.size
        )
    }

    fun groupTransactionsByMonth(transactions: List<TransactionEntity>): List<StatementMonthSummary> {
        if (transactions.isEmpty()) return emptyList()

        val cal = Calendar.getInstance()
        return transactions
            .groupBy { tx ->
                cal.timeInMillis = tx.timestamp
                cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
            }
            .entries
            .sortedWith(compareByDescending<Map.Entry<Pair<Int, Int>, List<TransactionEntity>>> { it.key.first }.thenByDescending { it.key.second })
            .map { (yearMonth, monthTxs) ->
                StatementMonthSummary(
                    year = yearMonth.first,
                    month = yearMonth.second,
                    totalSpend = monthTxs.filter { it.amount < 0L }.sumOf { -it.amount },
                    totalTopUp = monthTxs.filter { it.amount > 0L }.sumOf { it.amount },
                    transactionCount = monthTxs.size
                )
            }
    }

    fun computeMonthDetail(
        transactions: List<TransactionEntity>,
        year: Int,
        month: Int,
        selectedBlockColorHex: String?
    ): MonthDetailSummary {
        val cal = Calendar.getInstance()
        val monthTxs = transactions.filter { tx ->
            cal.timeInMillis = tx.timestamp
            cal.get(Calendar.YEAR) == year && (cal.get(Calendar.MONTH) + 1) == month
        }
        val filtered = filterTransactionsByColor(monthTxs, selectedBlockColorHex)
            .sortedWith(compareByDescending<TransactionEntity> { it.timestamp }.thenByDescending { it.sequenceNumber })

        val totalSpend = filtered.filter { it.amount < 0L }.sumOf { -it.amount }
        val totalTopUp = filtered.filter { it.amount > 0L }.sumOf { it.amount }
        val topUpCount = filtered.count { it.amount > 0L }

        return MonthDetailSummary(
            year = year,
            month = month,
            totalSpend = totalSpend,
            totalTopUp = totalTopUp,
            netDifference = totalTopUp - totalSpend,
            topUpCount = topUpCount,
            transactions = filtered
        )
    }

    fun filterTransactionsByColor(
        transactions: List<TransactionEntity>,
        blockColorHex: String?
    ): List<TransactionEntity> {
        if (blockColorHex.isNullOrBlank()) return transactions
        return transactions.filter { it.blockColorHex.equals(blockColorHex, ignoreCase = true) }
    }

    private fun startOfDay(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
