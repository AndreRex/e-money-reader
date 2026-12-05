package com.example.e_money_reader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.e_money_reader.data.local.CardEntity
import com.example.e_money_reader.data.local.TransactionEntity
import com.example.e_money_reader.ui.model.StatementMonthSummary
import com.example.e_money_reader.ui.model.TapSaldoAnalytics
import com.example.e_money_reader.ui.theme.LocalTapColors
import com.example.e_money_reader.ui.theme.formatDayGroupHeader
import com.example.e_money_reader.ui.theme.formatRupiah
import com.example.e_money_reader.ui.theme.formatSignedRupiah
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatementsSheet(
    card: CardEntity,
    transactions: List<TransactionEntity>,
    onDismiss: () -> Unit,
    onSelectMonth: (year: Int, month: Int) -> Unit
) {
    val tapColors = LocalTapColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val months = remember(transactions) { TapSaldoAnalytics.groupTransactionsByMonth(transactions) }
    val monthsByYear = remember(months) { months.groupBy { it.year } }
    val cardSuffix = card.cardNumber.filter { it.isLetterOrDigit() }.takeLast(4)
        .ifEmpty { card.uid.takeLast(4).uppercase() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tapColors.bgSurface,
        contentColor = tapColors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Statements",
                    color = tapColors.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(tapColors.accentLavenderBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Statements",
                        tint = tapColors.accentLavender,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(tapColors.bgPrimary)
                    .border(1.dp, tapColors.borderSubtle, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${card.issuer.displayName} · $cardSuffix",
                    color = tapColors.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatRupiah(card.lastBalance),
                    color = tapColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (monthsByYear.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(tapColors.bgPrimary)
                        .border(1.dp, tapColors.borderSubtle, RoundedCornerShape(18.dp))
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Belum ada riwayat transaksi",
                        color = tapColors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Tap kartu e-Money kamu untuk mulai mencatat statement bulanan secara offline.",
                        color = tapColors.textSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                monthsByYear.forEach { (year, yearMonths) ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = year.toString(),
                            color = tapColors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(tapColors.bgPrimary)
                                .border(1.dp, tapColors.borderSubtle, RoundedCornerShape(18.dp))
                        ) {
                            yearMonths.forEachIndexed { index, summary ->
                                StatementMonthRow(
                                    summary = summary,
                                    onClick = { onSelectMonth(summary.year, summary.month) }
                                )
                                if (index < yearMonths.lastIndex) {
                                    HorizontalDivider(
                                        color = tapColors.borderSubtle,
                                        thickness = 1.dp,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatementMonthRow(
    summary: StatementMonthSummary,
    onClick: () -> Unit
) {
    val tapColors = LocalTapColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = formatMonthYearLabel(summary.year, summary.month),
                color = tapColors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = formatMonthDateRange(summary.year, summary.month),
                color = tapColors.textSecondary,
                fontSize = 12.sp
            )
        }
        Text(
            text = "${summary.transactionCount} tx",
            color = tapColors.textMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Open Month",
            tint = tapColors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatementMonthDetailSheet(
    card: CardEntity,
    transactions: List<TransactionEntity>,
    year: Int,
    month: Int,
    selectedBlockColorHex: String?,
    onDismiss: () -> Unit,
    onSelectMonth: (year: Int, month: Int) -> Unit,
    onSelectBlockColorFilter: (String?) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit
) {
    val tapColors = LocalTapColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var monthMenuExpanded by remember { mutableStateOf(false) }

    val availableMonths = remember(transactions, year, month) {
        TapSaldoAnalytics.groupTransactionsByMonth(transactions).ifEmpty {
            listOf(
                StatementMonthSummary(
                    year = year,
                    month = month,
                    totalSpend = 0L,
                    totalTopUp = 0L,
                    transactionCount = 0
                )
            )
        }
    }

    val detail = remember(transactions, year, month, selectedBlockColorHex) {
        TapSaldoAnalytics.computeMonthDetail(
            transactions = transactions,
            year = year,
            month = month,
            selectedBlockColorHex = selectedBlockColorHex
        )
    }

    val monthBars = remember(detail.transactions, year, month) {
        computeMonthSixBucketActivity(detail.transactions, year, month)
    }

    val categorySummary = remember(detail.transactions) {
        buildCategorySummary(detail.transactions)
    }

    val groupedByDay = remember(detail.transactions) {
        detail.transactions.groupBy { formatDayGroupHeader(it.timestamp) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tapColors.bgSurface,
        contentColor = tapColors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = tapColors.textPrimary
                    )
                }
                Text(
                    text = "Ringkasan Bulan",
                    color = tapColors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = card.customLabel.ifBlank { card.issuer.displayName },
                    color = tapColors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tapColors.bgPrimary)
                        .border(1.dp, tapColors.borderSubtle, RoundedCornerShape(16.dp))
                        .clickable { monthMenuExpanded = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = formatMonthYearLabel(year, month),
                            color = tapColors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatMonthDateRange(year, month),
                            color = tapColors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Select Month",
                        tint = tapColors.textSecondary
                    )
                }

                DropdownMenu(
                    expanded = monthMenuExpanded,
                    onDismissRequest = { monthMenuExpanded = false },
                    modifier = Modifier.background(tapColors.bgSurface)
                ) {
                    availableMonths.forEach { item ->
                        val isCurrent = item.year == year && item.month == month
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatMonthYearLabel(item.year, item.month),
                                            color = tapColors.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                        )
                                        Text(
                                            text = formatMonthDateRange(item.year, item.month),
                                            color = tapColors.textSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = tapColors.accentGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                monthMenuExpanded = false
                                onSelectMonth(item.year, item.month)
                            }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(tapColors.bgPrimary)
                    .border(1.dp, tapColors.borderSubtle, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Total Pengeluaran",
                            color = tapColors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (detail.totalSpend > 0L) "-${formatRupiah(detail.totalSpend)}" else "Rp 0",
                            color = tapColors.textPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tapColors.bgElevated)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${detail.transactions.size} transaksi",
                                color = tapColors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    ActivityBarChart(bars = monthBars)
                }

                HorizontalDivider(color = tapColors.borderSubtle, thickness = 1.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Total Top-up",
                            color = tapColors.textSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = if (detail.totalTopUp > 0L) "+${formatRupiah(detail.totalTopUp)}" else "Rp 0",
                            color = tapColors.accentGreen,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Selisih Bulan Ini",
                            color = tapColors.textSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = formatSignedRupiah(detail.netDifference),
                            color = if (detail.netDifference >= 0L) tapColors.accentGreen else tapColors.accentRed,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${detail.topUpCount} kali top-up",
                        color = tapColors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = categorySummary,
                        color = tapColors.textMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            BlockColorFilterCard(
                selectedColorHex = selectedBlockColorHex,
                onSelectColor = onSelectBlockColorFilter
            )

            if (detail.transactions.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(tapColors.bgPrimary)
                        .border(1.dp, tapColors.borderSubtle, RoundedCornerShape(18.dp))
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val hasColorFilter = !selectedBlockColorHex.isNullOrBlank()
                    Text(
                        text = if (hasColorFilter) {
                            "Tidak ada transaksi dengan warna ini"
                        } else {
                            "Belum ada transaksi di bulan ini"
                        },
                        color = tapColors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    if (hasColorFilter) {
                        Button(
                            onClick = { onSelectBlockColorFilter(null) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tapColors.accentLavenderBg,
                                contentColor = tapColors.accentLavender
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Reset Filter",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                groupedByDay.forEach { (dayLabel, dayTxs) ->
                    val dayNet = dayTxs.sumOf { it.amount }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dayLabel,
                                color = tapColors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatSignedRupiah(dayNet),
                                color = if (dayNet > 0L) tapColors.accentGreen else tapColors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(tapColors.bgPrimary)
                                .border(1.dp, tapColors.borderSubtle, RoundedCornerShape(18.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            dayTxs.forEachIndexed { idx, tx ->
                                TransactionRow(
                                    transaction = tx,
                                    showDivider = idx < dayTxs.lastIndex,
                                    onClick = { onEditTransaction(tx) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMonthYearLabel(year: Int, month: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
}

private fun formatMonthDateRange(year: Int, month: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val shortMonth = SimpleDateFormat("MMM", Locale.US).format(cal.time)
    val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val lastDayPadded = lastDay.toString().padStart(2, '0')
    return "$shortMonth 01 – $shortMonth $lastDayPadded, $year"
}

private fun computeMonthSixBucketActivity(
    transactions: List<TransactionEntity>,
    year: Int,
    month: Int
): List<Float> {
    if (transactions.isEmpty()) return List(6) { 0f }
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(6)
    val buckets = LongArray(6)
    val txCal = Calendar.getInstance()
    for (tx in transactions) {
        txCal.timeInMillis = tx.timestamp
        val day = txCal.get(Calendar.DAY_OF_MONTH) - 1
        val bucketIndex = ((day * 6) / daysInMonth).coerceIn(0, 5)
        buckets[bucketIndex] += abs(tx.amount)
    }
    val maxVal = buckets.maxOrNull() ?: 0L
    if (maxVal <= 0L) return List(6) { 0f }
    return buckets.map { (it.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) }
}

private fun buildCategorySummary(transactions: List<TransactionEntity>): String {
    if (transactions.isEmpty()) return "No activity"
    val counts = transactions.groupingBy { it.category }.eachCount()
    return counts.entries
        .sortedByDescending { it.value }
        .take(2)
        .joinToString(" · ") { "${it.key.displayName} (${it.value})" }
}
