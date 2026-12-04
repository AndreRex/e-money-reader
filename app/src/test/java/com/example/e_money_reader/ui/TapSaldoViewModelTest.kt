package com.example.e_money_reader.ui

import com.example.e_money_reader.data.local.CardEntity
import com.example.e_money_reader.data.local.CardIssuer
import com.example.e_money_reader.data.local.CardVariant
import com.example.e_money_reader.data.local.TapSaldoDao
import com.example.e_money_reader.data.local.TransactionCategory
import com.example.e_money_reader.data.local.TransactionEntity
import com.example.e_money_reader.data.local.TransactionSource
import com.example.e_money_reader.data.repository.CardRepository
import com.example.e_money_reader.nfc.EmoneyReaderManager
import com.example.e_money_reader.nfc.ParsedCardData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TapSaldoViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun nestedSheetPushAndPopKeepsIsModalSheetOpenTrueContinuously() = runTest {
        val dao = FakeTapSaldoDao()
        val vm = TapSaldoViewModel(
            repository = CardRepository(dao),
            readerManager = EmoneyReaderManager(emptyList()),
            ioDispatcher = testDispatcher
        )

        assertFalse(vm.uiState.value.isModalSheetOpen)
        assertTrue(vm.uiState.value.sheetStack.isEmpty())

        vm.pushSheet(ActiveModalSheet.CardDetails("UID_1"))
        assertTrue(vm.uiState.value.isModalSheetOpen)
        assertEquals(listOf(ActiveModalSheet.CardDetails("UID_1")), vm.uiState.value.sheetStack)

        vm.pushSheet(ActiveModalSheet.CardVariantPicker("UID_1"))
        assertTrue(vm.uiState.value.isModalSheetOpen)
        assertEquals(
            listOf(
                ActiveModalSheet.CardDetails("UID_1"),
                ActiveModalSheet.CardVariantPicker("UID_1")
            ),
            vm.uiState.value.sheetStack
        )

        vm.popSheet()
        assertTrue(vm.uiState.value.isModalSheetOpen)
        assertEquals(listOf(ActiveModalSheet.CardDetails("UID_1")), vm.uiState.value.sheetStack)

        vm.popSheet()
        assertFalse(vm.uiState.value.isModalSheetOpen)
        assertTrue(vm.uiState.value.sheetStack.isEmpty())

        // Extra pop on empty stack is a safe no-op
        vm.popSheet()
        assertFalse(vm.uiState.value.isModalSheetOpen)
    }

    @Test
    fun toggleThemeFlipsIsDarkThemeAndPersistsViaThemeStore() = runTest {
        val dao = FakeTapSaldoDao()
        val themeStore = FakeThemeStore(initialDark = false)
        val vm = TapSaldoViewModel(
            repository = CardRepository(dao),
            readerManager = EmoneyReaderManager(emptyList()),
            ioDispatcher = testDispatcher,
            themeStore = themeStore
        )

        assertFalse(vm.uiState.value.isDarkTheme)
        assertFalse(themeStore.isDarkTheme())

        vm.toggleTheme()
        assertTrue(vm.uiState.value.isDarkTheme)
        assertTrue(themeStore.isDarkTheme())

        vm.toggleTheme()
        assertFalse(vm.uiState.value.isDarkTheme)
        assertFalse(themeStore.isDarkTheme())
    }

    @Test
    fun setHomeBlockColorFilterUpdatesAndResetsState() = runTest {
        val vm = TapSaldoViewModel(
            repository = CardRepository(FakeTapSaldoDao()),
            readerManager = EmoneyReaderManager(emptyList()),
            ioDispatcher = testDispatcher
        )

        assertNull(vm.uiState.value.homeBlockColorFilter)

        vm.setHomeBlockColorFilter("#9188F2")
        assertEquals("#9188F2", vm.uiState.value.homeBlockColorFilter)

        vm.setHomeBlockColorFilter(null)
        assertNull(vm.uiState.value.homeBlockColorFilter)
    }

    @Test
    fun setMonthBlockColorFilterUpdatesAndResetsState() = runTest {
        val vm = TapSaldoViewModel(
            repository = CardRepository(FakeTapSaldoDao()),
            readerManager = EmoneyReaderManager(emptyList()),
            ioDispatcher = testDispatcher
        )

        assertNull(vm.uiState.value.monthBlockColorFilter)

        vm.setMonthBlockColorFilter("#22C55E")
        assertEquals("#22C55E", vm.uiState.value.monthBlockColorFilter)

        vm.setMonthBlockColorFilter(null)
        assertNull(vm.uiState.value.monthBlockColorFilter)
    }

    @Test
    fun updateCardVariantAndUpdateTransactionPersistDetails() = runTest {
        val dao = FakeTapSaldoDao()
        val repo = CardRepository(dao)
        repo.saveScannedCard(
            ParsedCardData("UID_1", "603211114821", CardIssuer.MANDIRI, 100_000L, emptyList()),
            nowMillis = 1_000L
        )
        val txIds = dao.insertTransactionsIgnore(
            listOf(
                TransactionEntity(
                    cardUid = "UID_1",
                    dedupKey = "TX_1",
                    sequenceNumber = 1,
                    customTitle = null,
                    amount = -5_000L,
                    balanceAfter = 95_000L,
                    category = TransactionCategory.OTHER,
                    timestamp = 2_000L,
                    source = TransactionSource.CHIP_LOG
                )
            )
        )
        val vm = TapSaldoViewModel(
            repository = repo,
            readerManager = EmoneyReaderManager(emptyList()),
            ioDispatcher = testDispatcher
        )

        vm.updateCardVariant("UID_1", CardVariant.GLOW)
        assertEquals(CardVariant.GLOW, vm.uiState.value.cards.first().cardVariant)

        vm.updateTransaction(
            id = txIds.first(),
            customTitle = "Parkir Mall",
            category = TransactionCategory.PARKING,
            blockColorHex = "#9188F2"
        )
        val updatedTx = vm.uiState.value.transactionsByCard["UID_1"]!!.first()
        assertEquals("Parkir Mall", updatedTx.customTitle)
        assertEquals(TransactionCategory.PARKING, updatedTx.category)
        assertEquals("#9188F2", updatedTx.blockColorHex)
    }

    @Test
    fun deleteCardClearsOpenSheetsReferencingDeletedCard() = runTest {
        val dao = FakeTapSaldoDao()
        val repo = CardRepository(dao)
        repo.saveScannedCard(
            ParsedCardData("UID_1", "603211114821", CardIssuer.MANDIRI, 100_000L, emptyList()),
            nowMillis = 1_000L
        )
        val vm = TapSaldoViewModel(
            repository = repo,
            readerManager = EmoneyReaderManager(emptyList()),
            ioDispatcher = testDispatcher
        )

        vm.pushSheet(ActiveModalSheet.CardDetails("UID_1"))
        vm.pushSheet(ActiveModalSheet.RemoveCardConfirm("UID_1"))
        assertTrue(vm.uiState.value.isModalSheetOpen)

        vm.deleteCard("UID_1")
        assertFalse(vm.uiState.value.isModalSheetOpen)
        assertTrue(vm.uiState.value.sheetStack.isEmpty())
    }

    private class FakeThemeStore(initialDark: Boolean) : ThemeStore {
        private var dark: Boolean = initialDark
        override fun isDarkTheme(): Boolean = dark
        override fun setDarkTheme(isDark: Boolean) {
            dark = isDark
        }
    }

    private class FakeTapSaldoDao : TapSaldoDao {
        private val cards = MutableStateFlow<List<CardEntity>>(emptyList())
        private val txs = MutableStateFlow<List<TransactionEntity>>(emptyList())
        private var idSeq = 1L

        override fun observeCards(): Flow<List<CardEntity>> =
            cards.map { it.sortedWith(compareByDescending<CardEntity> { c -> c.isActive }.thenByDescending { c -> c.lastScannedAt }) }

        override suspend fun getAllCards(): List<CardEntity> = cards.value
        override suspend fun getCardByUid(uid: String): CardEntity? = cards.value.firstOrNull { it.uid == uid }
        override fun observeTransactionsForCard(cardUid: String): Flow<List<TransactionEntity>> =
            txs.map { list -> list.filter { it.cardUid == cardUid } }

        override suspend fun getTransactionsForCard(cardUid: String): List<TransactionEntity> =
            txs.value.filter { it.cardUid == cardUid }

        override suspend fun upsertCard(card: CardEntity) {
            cards.value = cards.value.filterNot { it.uid == card.uid } + card
        }

        override suspend fun clearActiveFlags() {
            cards.value = cards.value.map { it.copy(isActive = false) }
        }

        override suspend fun setActiveCardFlag(uid: String) {
            cards.value = cards.value.map { if (it.uid == uid) it.copy(isActive = true) else it }
        }

        override suspend fun updateCardLabel(uid: String, label: String) {
            cards.value = cards.value.map { if (it.uid == uid) it.copy(customLabel = label) else it }
        }

        override suspend fun updateCardVariant(uid: String, variant: CardVariant) {
            cards.value = cards.value.map { if (it.uid == uid) it.copy(cardVariant = variant) else it }
        }

        override suspend fun deleteCardByUid(uid: String) {
            cards.value = cards.value.filterNot { it.uid == uid }
            txs.value = txs.value.filterNot { it.cardUid == uid }
        }

        override suspend fun insertTransactionsIgnore(transactions: List<TransactionEntity>): List<Long> {
            val cur = txs.value.toMutableList()
            return transactions.map { tx ->
                if (cur.any { it.cardUid == tx.cardUid && it.dedupKey == tx.dedupKey }) -1L
                else {
                    val assigned = idSeq++
                    cur += tx.copy(id = assigned)
                    txs.value = cur
                    assigned
                }
            }
        }

        override suspend fun updateTransactionDetails(
            id: Long,
            customTitle: String?,
            category: TransactionCategory,
            blockColorHex: String?
        ) {
            txs.value = txs.value.map {
                if (it.id == id) it.copy(customTitle = customTitle, category = category, blockColorHex = blockColorHex) else it
            }
        }

        override suspend fun getMaxSequenceNumber(cardUid: String): Int =
            txs.value.filter { it.cardUid == cardUid }.maxOfOrNull { it.sequenceNumber } ?: 0
    }
}
