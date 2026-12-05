package com.example.e_money_reader.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.e_money_reader.data.local.CardEntity
import com.example.e_money_reader.data.local.TransactionEntity
import com.example.e_money_reader.ui.TapSaldoUiState
import com.example.e_money_reader.ui.components.ActivityBarChart
import com.example.e_money_reader.ui.components.BlockColorFilterCard
import com.example.e_money_reader.ui.components.CardOrientation
import com.example.e_money_reader.ui.components.CardVisual
import com.example.e_money_reader.ui.components.TransactionRow
import com.example.e_money_reader.ui.model.TapSaldoAnalytics
import com.example.e_money_reader.ui.model.TodaySpendSummary
import com.example.e_money_reader.ui.theme.LocalTapColors
import com.example.e_money_reader.ui.theme.formatDayGroupHeader
import com.example.e_money_reader.ui.theme.formatRelativeTime
import com.example.e_money_reader.ui.theme.formatRupiah
import com.example.e_money_reader.ui.theme.formatSignedRupiah
import com.example.e_money_reader.ui.theme.formatTimeOnly
import java.util.Calendar
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    uiState: TapSaldoUiState,
    onOpenCardDetails: (CardEntity) -> Unit,
    onOpenStatements: (CardEntity) -> Unit,
    onEditLabel: (CardEntity) -> Unit,
    onScanNfc: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onSelectBlockColorFilter: (String?) -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tapColors = LocalTapColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tapColors.bgPrimary)
            .statusBarsPadding()
    ) {
        if (!uiState.isCardsLoaded) {
            return@Column
        }
        if (uiState.cards.isEmpty()) {
            EmptyWalletState(
                isDarkTheme = uiState.isDarkTheme,
                onScanNfc = onScanNfc,
                onToggleTheme = onToggleTheme
            )
            return@Column
        }

        val cards = uiState.cards
        val activeIndex = remember(cards) {
            cards.indexOfFirst { it.isActive }.coerceAtLeast(0)
        }
        val pagerState = rememberPagerState(
            initialPage = activeIndex,
            pageCount = { cards.size }
        )
        val coroutineScope = rememberCoroutineScope()
        val activeCardUid = cards.firstOrNull { it.isActive }?.uid

        LaunchedEffect(activeCardUid) {
            val targetIdx = cards.indexOfFirst { it.uid == activeCardUid }
            if (targetIdx >= 0 && targetIdx != pagerState.currentPage) {
                pagerState.animateScrollToPage(targetIdx)
            }
        }

        val currentPage = pagerState.currentPage.coerceIn(0, cards.lastIndex)
        val selectedCard = cards[currentPage]
        val cardTransactions = uiState.transactionsByCard[selectedCard.uid].orEmpty()

        val analyticsSnapshot = remember(cardTransactions) {
            val nowMillis = System.currentTimeMillis()
            HomeCardAnalytics(
                sixDayBars = TapSaldoAnalytics.computeSixDayActivity(cardTransactions, nowMillis),
                lastTopUp = TapSaldoAnalytics.findLastTopUp(cardTransactions),
                todaySpend = TapSaldoAnalytics.computeTodaySpend(cardTransactions, nowMillis),
                latestTodaySpend = findLatestTodaySpend(cardTransactions, nowMillis)
            )
        }

        val filteredTransactions = remember(cardTransactions, uiState.homeBlockColorFilter) {
            TapSaldoAnalytics.filterTransactionsByColor(cardTransactions, uiState.homeBlockColorFilter)
        }
        val groupedTransactions = remember(filteredTransactions) {
            filteredTransactions.groupBy { formatDayGroupHeader(it.timestamp) }
        }

        MinimalistPagerTopBar(
            pageCount = cards.size,
            currentPage = currentPage,
            onDotClick = { index ->
                coroutineScope.launch { pagerState.animateScrollToPage(index) }
            }
        )

        val listState = rememberLazyListState()
        val exposedCardHeight = 136.dp
        val fullCardHeight = 264.dp
        val exposedCardPx = with(LocalDensity.current) { exposedCardHeight.toPx() }

        val cardRevealProgress by remember {
            derivedStateOf {
                if (listState.firstVisibleItemIndex > 0) {
                    1f
                } else {
                    (listState.firstVisibleItemScrollOffset / exposedCardPx).coerceIn(0f, 1f)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            item(key = "vertical_card_pager") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(exposedCardHeight)
                        .zIndex(0f)
                        .wrapContentHeight(align = Alignment.Top, unbounded = true)
                        .graphicsLayer {
                            translationY = cardRevealProgress * (exposedCardPx * 0.45f)
                            alpha = 1f - (cardRevealProgress * 0.95f)
                        }
                ) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 32.dp),
                        pageSpacing = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val card = cards[page]
                        CardVisual(
                            card = card,
                            orientation = CardOrientation.VERTICAL,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(fullCardHeight)
                                .clickable { onOpenCardDetails(card) }
                        )
                    }
                }
            }

            item(key = "foreground_summary_cards") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f)
                        .background(
                            color = tapColors.bgPrimary,
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        )
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BalanceSummaryCard(
                        card = selectedCard,
                        analytics = analyticsSnapshot,
                        onViewDetails = { onOpenCardDetails(selectedCard) },
                        onEditLabel = { onEditLabel(selectedCard) },
                        onScanNfc = onScanNfc
                    )

                    StatementsEntryCard(
                        onClick = { onOpenStatements(selectedCard) }
                    )

                    BlockColorFilterCard(
                        selectedColorHex = uiState.homeBlockColorFilter,
                        onSelectColor = onSelectBlockColorFilter
                    )
                }
            }

            when {
                cardTransactions.isEmpty() -> {
                    item(key = "empty_tx_card") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(1f)
                                .background(tapColors.bgPrimary)
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            EmptyTransactionsCard()
                        }
                    }
                }

                filteredTransactions.isEmpty() && uiState.homeBlockColorFilter != null -> {
                    item(key = "empty_filter_card") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(1f)
                                .background(tapColors.bgPrimary)
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            EmptyFilterMatchCard(
                                onResetFilter = { onSelectBlockColorFilter(null) }
                            )
                        }
                    }
                }

                else -> {
                    groupedTransactions.entries.forEachIndexed { groupIdx, (dayLabel, txsInDay) ->
                        item(key = "tx_group_${selectedCard.uid}_$groupIdx") {
                            val dayNet = txsInDay.sumOf { it.amount }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(1f)
                                    .background(tapColors.bgPrimary)
                                    .padding(horizontal = 20.dp)
                                    .padding(top = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = dayLabel,
                                        color = tapColors.textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatSignedRupiah(dayNet),
                                        color = tapColors.textSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                SurfaceCard(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    verticalSpacing = 0.dp
                                ) {
                                    txsInDay.forEachIndexed { index, tx ->
                                        TransactionRow(
                                            transaction = tx,
                                            showDivider = index < txsInDay.lastIndex,
                                            onClick = { onEditTransaction(tx) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "theme_toggle_footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f)
                        .background(tapColors.bgPrimary)
                        .padding(top = 24.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ThemeToggleButton(
                        isDarkTheme = uiState.isDarkTheme,
                        onToggleTheme = onToggleTheme
                    )
                }
            }
        }
    }
}

@Deprecated("Temporary compatibility overload until MainActivity is updated in Task 6.")
@Composable
fun HomeScreen(
    cards: List<CardEntity>,
    transactionsByCard: Map<String, List<TransactionEntity>>,
    isCardsLoaded: Boolean,
    onOpenDetail: (String) -> Unit,
    onOpenScan: () -> Unit,
    onEditCardLabel: (CardEntity) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    HomeScreen(
        uiState = TapSaldoUiState(
            cards = cards,
            transactionsByCard = transactionsByCard,
            isCardsLoaded = isCardsLoaded
        ),
        onOpenCardDetails = { card -> onOpenDetail(card.uid) },
        onOpenStatements = {},
        onEditLabel = onEditCardLabel,
        onScanNfc = onOpenScan,
        onEditTransaction = onEditTransaction,
        onSelectBlockColorFilter = {},
        onToggleTheme = {},
        modifier = modifier
    )
}

private data class HomeCardAnalytics(
    val sixDayBars: List<Float>,
    val lastTopUp: TransactionEntity?,
    val todaySpend: TodaySpendSummary,
    val latestTodaySpend: TransactionEntity?
)

private fun findLatestTodaySpend(
    transactions: List<TransactionEntity>,
    nowMillis: Long
): TransactionEntity? {
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val targetYear = nowCal.get(Calendar.YEAR)
    val targetDay = nowCal.get(Calendar.DAY_OF_YEAR)
    val txCal = Calendar.getInstance()

    return transactions
        .filter { tx ->
            if (tx.amount >= 0L) return@filter false
            txCal.timeInMillis = tx.timestamp
            txCal.get(Calendar.YEAR) == targetYear && txCal.get(Calendar.DAY_OF_YEAR) == targetDay
        }
        .maxWithOrNull(compareBy<TransactionEntity> { it.timestamp }.thenBy { it.sequenceNumber })
}

@Composable
private fun MinimalistPagerTopBar(
    pageCount: Int,
    currentPage: Int,
    onDotClick: (Int) -> Unit
) {
    val tapColors = LocalTapColors.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pageCount) { index ->
                val isSelected = index == currentPage
                val width by animateDpAsState(
                    targetValue = if (isSelected) 22.dp else 6.dp,
                    label = "pagerDotWidth"
                )
                val color by animateColorAsState(
                    targetValue = if (isSelected) tapColors.textPrimary else tapColors.textMuted.copy(alpha = 0.45f),
                    label = "pagerDotColor"
                )
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(color)
                        .clickable { onDotClick(index) }
                )
            }
        }
    }
}

@Composable
private fun BalanceSummaryCard(
    card: CardEntity,
    analytics: HomeCardAnalytics,
    onViewDetails: () -> Unit,
    onEditLabel: () -> Unit,
    onScanNfc: () -> Unit
) {
    val tapColors = LocalTapColors.current

    SurfaceCard(verticalSpacing = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = formatRupiah(card.lastBalance),
                    color = tapColors.textPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Card Balance",
                    color = tapColors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tapColors.bgElevated)
                        .border(1.dp, tapColors.borderSubtle, CircleShape)
                        .clickable(onClick = onViewDetails)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "View",
                        color = tapColors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            ActivityBarChart(bars = analytics.sixDayBars)
        }

        HorizontalDivider(color = tapColors.borderSubtle, thickness = 1.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Last Top-up",
                    color = tapColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val lastTopUpSubtitle = analytics.lastTopUp?.let {
                    formatRelativeTime(it.timestamp)
                } ?: "Belum ada top-up"
                Text(
                    text = lastTopUpSubtitle,
                    color = tapColors.textSecondary,
                    fontSize = 11.sp
                )
            }

            val topUpAmountText = analytics.lastTopUp?.let { formatSignedRupiah(it.amount) } ?: "—"
            Text(
                text = topUpAmountText,
                color = if (analytics.lastTopUp != null) tapColors.accentGreen else tapColors.textSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        HorizontalDivider(color = tapColors.borderSubtle, thickness = 1.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Today's Spend",
                    color = tapColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val spendTimeSubtitle = analytics.latestTodaySpend?.let {
                    formatTimeOnly(it.timestamp)
                } ?: "Hari ini"
                Text(
                    text = spendTimeSubtitle,
                    color = tapColors.textSecondary,
                    fontSize = 11.sp
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = formatRupiah(analytics.todaySpend.totalSpend),
                    color = tapColors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = analytics.latestTodaySpend?.displayTitle ?: "Belum ada transaksi",
                    color = tapColors.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onEditLabel,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = tapColors.bgElevated,
                    contentColor = tapColors.textPrimary
                ),
                border = BorderStroke(1.dp, tapColors.borderSubtle),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Edit Label",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Button(
                onClick = onScanNfc,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tapColors.primaryButtonBg,
                    contentColor = tapColors.primaryButtonText
                ),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Nfc,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Scan NFC",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun StatementsEntryCard(
    onClick: () -> Unit
) {
    val tapColors = LocalTapColors.current
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tapColors.bgSurface)
            .border(1.dp, tapColors.borderSubtle, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(tapColors.accentGreenBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = "Statements",
                tint = tapColors.accentGreen,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Statements",
                color = tapColors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Monthly reports",
                color = tapColors.textSecondary,
                fontSize = 12.sp
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = tapColors.textSecondary
        )
    }
}

@Composable
private fun EmptyTransactionsCard() {
    val tapColors = LocalTapColors.current

    SurfaceCard(verticalSpacing = 6.dp) {
        Text(
            text = "Belum ada riwayat transaksi tercatat",
            color = tapColors.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Transaksi dari chip kartu atau perubahan saldo akan otomatis tersimpan setiap kali kamu melakukan scan NFC.",
            color = tapColors.textSecondary,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun EmptyFilterMatchCard(
    onResetFilter: () -> Unit
) {
    val tapColors = LocalTapColors.current

    SurfaceCard(verticalSpacing = 12.dp) {
        Text(
            text = "Tidak ada transaksi dengan warna blok ini",
            color = tapColors.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Pilih warna blok lain atau reset filter untuk melihat semua transaksi pada kartu ini.",
            color = tapColors.textSecondary,
            fontSize = 12.sp
        )
        Button(
            onClick = onResetFilter,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = tapColors.bgElevated,
                contentColor = tapColors.textPrimary
            ),
            border = BorderStroke(1.dp, tapColors.borderSubtle),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Reset Filter",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ThemeToggleButton(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val tapColors = LocalTapColors.current

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(tapColors.bgSurface)
            .border(1.dp, tapColors.borderSubtle, CircleShape)
            .clickable(onClick = onToggleTheme),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
            tint = tapColors.textPrimary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SurfaceCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    verticalSpacing: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val tapColors = LocalTapColors.current
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tapColors.bgSurface)
            .border(1.dp, tapColors.borderSubtle, shape)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing)
    ) {
        content()
    }
}

@Composable
private fun EmptyWalletState(
    isDarkTheme: Boolean,
    onScanNfc: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val tapColors = LocalTapColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SurfaceCard(verticalSpacing = 16.dp) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(tapColors.accentGreenBg)
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Nfc,
                    contentDescription = null,
                    tint = tapColors.accentGreen,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = "TapSaldo Siap Membaca Kartu",
                color = tapColors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Tempelkan kartu e-money ke belakang HP kapan saja, atau tekan tombol di bawah untuk menyimpan kartu pertamamu.",
                color = tapColors.textMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = onScanNfc,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tapColors.primaryButtonBg,
                    contentColor = tapColors.primaryButtonText
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Nfc,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Scan NFC",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        ThemeToggleButton(
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme
        )
    }
}
