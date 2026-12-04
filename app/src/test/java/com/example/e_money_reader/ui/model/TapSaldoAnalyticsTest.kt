package com.example.e_money_reader.ui.model

import com.example.e_money_reader.data.local.CardEntity
import com.example.e_money_reader.data.local.CardIssuer
import com.example.e_money_reader.data.local.CardVariant
import com.example.e_money_reader.data.local.TapSaldoConverters
import com.example.e_money_reader.data.local.TransactionCategory
import com.example.e_money_reader.data.local.TransactionEntity
import com.example.e_money_reader.data.local.TransactionSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class TapSaldoAnalyticsTest {

    private fun millisFor(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun tx(
        id: Long = 1L,
        amount: Long,
        timestamp: Long,
        sequenceNumber: Int = id.toInt(),
        category: TransactionCategory = if (amount > 0L) TransactionCategory.TOPUP else TransactionCategory.OTHER,
        blockColorHex: String? = null
    ): TransactionEntity = TransactionEntity(
        id = id,
        cardUid = "UID_1",
        dedupKey = "K$id",
        sequenceNumber = sequenceNumber,
        customTitle = null,
        amount = amount,
        balanceAfter = 100_000L,
        category = category,
        timestamp = timestamp,
        source = TransactionSource.CHIP_LOG,
        blockColorHex = blockColorHex
    )

    @Test
    fun computeSixDayActivityReturnsSixZerosWhenEmpty() {
        val now = millisFor(2026, 5, 10)
        val result = TapSaldoAnalytics.computeSixDayActivity(emptyList(), now)
        assertEquals(listOf(0f, 0f, 0f, 0f, 0f, 0f), result)
    }

    @Test
    fun computeSixDayActivityNormalizesRelativeToMaxOldestToToday() {
        val now = millisFor(2026, 5, 10, hour = 15)
        val txs = listOf(
            tx(id = 1, amount = -10_000L, timestamp = millisFor(2026, 5, 5)), // 5 days ago (index 0)
            tx(id = 2, amount = -20_000L, timestamp = millisFor(2026, 5, 8)), // 2 days ago (index 3)
            tx(id = 3, amount = -5_000L, timestamp = millisFor(2026, 5, 10, hour = 9)), // today (index 5)
            tx(id = 4, amount = -50_000L, timestamp = millisFor(2026, 5, 1)) // outside 6-day window
        )

        val result = TapSaldoAnalytics.computeSixDayActivity(txs, now)
        assertEquals(6, result.size)
        assertEquals(0.5f, result[0], 0.001f)
        assertEquals(0f, result[1], 0.001f)
        assertEquals(0f, result[2], 0.001f)
        assertEquals(1.0f, result[3], 0.001f)
        assertEquals(0f, result[4], 0.001f)
        assertEquals(0.25f, result[5], 0.001f)
    }

    @Test
    fun findLastTopUpReturnsNullWhenNoneAndLatestPositiveOtherwise() {
        assertNull(TapSaldoAnalytics.findLastTopUp(emptyList()))

        val onlySpend = listOf(tx(id = 1, amount = -5_000L, timestamp = 1_000L))
        assertNull(TapSaldoAnalytics.findLastTopUp(onlySpend))

        val olderTopUp = tx(id = 2, amount = 50_000L, timestamp = 2_000L)
        val newerTopUp = tx(id = 3, amount = 100_000L, timestamp = 5_000L)
        val newerSpend = tx(id = 4, amount = -7_500L, timestamp = 6_000L)
        val result = TapSaldoAnalytics.findLastTopUp(listOf(olderTopUp, newerTopUp, newerSpend))
        assertEquals(newerTopUp.id, result?.id)
    }

    @Test
    fun computeTodaySpendSumsNegativeTransactionsForTodayOnly() {
        val now = millisFor(2026, 5, 10, hour = 18)
        assertEquals(0L, TapSaldoAnalytics.computeTodaySpend(emptyList(), now).totalSpend)

        val txs = listOf(
            tx(id = 1, amount = -7_500L, timestamp = millisFor(2026, 5, 10, hour = 8)),
            tx(id = 2, amount = -12_500L, timestamp = millisFor(2026, 5, 10, hour = 14)),
            tx(id = 3, amount = 100_000L, timestamp = millisFor(2026, 5, 10, hour = 10)), // top-up excluded
            tx(id = 4, amount = -20_000L, timestamp = millisFor(2026, 5, 9, hour = 23)) // yesterday excluded
        )

        val summary = TapSaldoAnalytics.computeTodaySpend(txs, now)
        assertEquals(20_000L, summary.totalSpend)
        assertEquals(2, summary.transactionCount)
    }

    @Test
    fun groupTransactionsByMonthOrdersDescendingByYearAndMonth() {
        assertEquals(emptyList<StatementMonthSummary>(), TapSaldoAnalytics.groupTransactionsByMonth(emptyList()))

        val txs = listOf(
            tx(id = 1, amount = -10_000L, timestamp = millisFor(2025, 12, 15)),
            tx(id = 2, amount = 50_000L, timestamp = millisFor(2026, 2, 1)),
            tx(id = 3, amount = -15_000L, timestamp = millisFor(2026, 2, 20)),
            tx(id = 4, amount = -5_000L, timestamp = millisFor(2026, 1, 10))
        )

        val grouped = TapSaldoAnalytics.groupTransactionsByMonth(txs)
        assertEquals(3, grouped.size)
        assertEquals(2026, grouped[0].year)
        assertEquals(2, grouped[0].month)
        assertEquals(15_000L, grouped[0].totalSpend)
        assertEquals(50_000L, grouped[0].totalTopUp)
        assertEquals(2, grouped[0].transactionCount)

        assertEquals(2026, grouped[1].year)
        assertEquals(1, grouped[1].month)

        assertEquals(2025, grouped[2].year)
        assertEquals(12, grouped[2].month)
    }

    @Test
    fun computeMonthDetailComputesTotalsAndFiltersByBlockColorHex() {
        val txs = listOf(
            tx(id = 1, amount = -10_000L, timestamp = millisFor(2026, 4, 5), blockColorHex = "#FF6B6B"),
            tx(id = 2, amount = -25_000L, timestamp = millisFor(2026, 4, 8), blockColorHex = "#4ECDC4"),
            tx(id = 3, amount = 100_000L, timestamp = millisFor(2026, 4, 10), blockColorHex = "#FF6B6B"),
            tx(id = 4, amount = -5_000L, timestamp = millisFor(2026, 3, 28), blockColorHex = "#FF6B6B")
        )

        val unfiltered = TapSaldoAnalytics.computeMonthDetail(txs, year = 2026, month = 4, selectedBlockColorHex = null)
        assertEquals(35_000L, unfiltered.totalSpend)
        assertEquals(100_000L, unfiltered.totalTopUp)
        assertEquals(65_000L, unfiltered.netDifference)
        assertEquals(1, unfiltered.topUpCount)
        assertEquals(3, unfiltered.transactions.size)

        val filtered = TapSaldoAnalytics.computeMonthDetail(txs, year = 2026, month = 4, selectedBlockColorHex = "#FF6B6B")
        assertEquals(10_000L, filtered.totalSpend)
        assertEquals(100_000L, filtered.totalTopUp)
        assertEquals(90_000L, filtered.netDifference)
        assertEquals(1, filtered.topUpCount)
        assertEquals(2, filtered.transactions.size)
    }

    @Test
    fun entityDefaultsAndConvertersRoundTrip() {
        val card = CardEntity(
            uid = "UID_1",
            cardNumber = "6032000011112222",
            issuer = CardIssuer.MANDIRI,
            customLabel = "Kartu Utama",
            lastBalance = 50_000L,
            lastScannedAt = 1_000L,
            isActive = true
        )
        assertEquals(CardVariant.DEFAULT, card.cardVariant)

        val transaction = TransactionEntity(
            cardUid = "UID_1",
            dedupKey = "K1",
            sequenceNumber = 1,
            customTitle = null,
            amount = -5_000L,
            balanceAfter = 45_000L,
            category = TransactionCategory.PARKING,
            timestamp = 1_000L,
            source = TransactionSource.CHIP_LOG
        )
        assertNull(transaction.blockColorHex)

        val converters = TapSaldoConverters()
        for (variant in CardVariant.entries) {
            val serialized = converters.fromCardVariant(variant)
            assertEquals(variant, converters.toCardVariant(serialized))
        }
        assertEquals(CardVariant.DEFAULT, converters.toCardVariant("UNKNOWN_VARIANT"))

        val serializedParking = converters.fromCategory(TransactionCategory.PARKING)
        assertEquals("PARKING", serializedParking)
        assertEquals(TransactionCategory.PARKING, converters.toCategory(serializedParking))
    }
}
