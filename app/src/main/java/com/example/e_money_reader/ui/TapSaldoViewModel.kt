package com.example.e_money_reader.ui

import android.content.Context
import android.nfc.Tag
import android.nfc.tech.IsoDep
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.e_money_reader.data.local.CardEntity
import com.example.e_money_reader.data.local.CardIssuer
import com.example.e_money_reader.data.local.CardVariant
import com.example.e_money_reader.data.local.TapSaldoDatabase
import com.example.e_money_reader.data.local.ThemePreferences
import com.example.e_money_reader.data.local.TransactionCategory
import com.example.e_money_reader.data.local.TransactionEntity
import com.example.e_money_reader.data.repository.CardRepository
import com.example.e_money_reader.nfc.ApduTransceiver
import com.example.e_money_reader.nfc.ChipTransaction
import com.example.e_money_reader.nfc.EmoneyReaderManager
import com.example.e_money_reader.nfc.IsoDepApduTransceiver
import com.example.e_money_reader.nfc.ParsedCardData
import com.example.e_money_reader.nfc.ReadResult
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object WaitingForTap : ScanUiState
    data class Success(
        val card: CardEntity,
        val requiresActiveConfirmation: Boolean,
        val eventId: Long = nextScanEventId()
    ) : ScanUiState
    data class Error(
        val message: String,
        val eventId: Long = nextScanEventId()
    ) : ScanUiState

    companion object {
        private val eventCounter = AtomicLong(1L)
        fun nextScanEventId(): Long = eventCounter.getAndIncrement()
    }
}

interface ThemeStore {
    fun isDarkTheme(): Boolean
    fun setDarkTheme(isDark: Boolean)
}

private class InMemoryThemeStore(initialDark: Boolean = true) : ThemeStore {
    private var dark: Boolean = initialDark
    override fun isDarkTheme(): Boolean = dark
    override fun setDarkTheme(isDark: Boolean) {
        dark = isDark
    }
}

sealed interface ActiveModalSheet {
    data class CardDetails(val uid: String) : ActiveModalSheet
    data class CardVariantPicker(val uid: String) : ActiveModalSheet
    data class RemoveCardConfirm(val uid: String) : ActiveModalSheet
    data class EditCardLabel(val uid: String) : ActiveModalSheet
    data class Statements(val uid: String) : ActiveModalSheet
    data class StatementMonthDetail(val uid: String, val year: Int, val month: Int) : ActiveModalSheet
    data class EditTransaction(val transaction: TransactionEntity) : ActiveModalSheet
}

private fun ActiveModalSheet.referencesCard(uid: String): Boolean = when (this) {
    is ActiveModalSheet.CardDetails -> this.uid == uid
    is ActiveModalSheet.CardVariantPicker -> this.uid == uid
    is ActiveModalSheet.RemoveCardConfirm -> this.uid == uid
    is ActiveModalSheet.EditCardLabel -> this.uid == uid
    is ActiveModalSheet.Statements -> this.uid == uid
    is ActiveModalSheet.StatementMonthDetail -> this.uid == uid
    is ActiveModalSheet.EditTransaction -> this.transaction.cardUid == uid
}

data class TapSaldoUiState(
    val cards: List<CardEntity> = emptyList(),
    val transactionsByCard: Map<String, List<TransactionEntity>> = emptyMap(),
    val isCardsLoaded: Boolean = false,
    val scanState: ScanUiState = ScanUiState.Idle,
    val isDarkTheme: Boolean = true,
    val sheetStack: List<ActiveModalSheet> = emptyList(),
    val homeBlockColorFilter: String? = null,
    val monthBlockColorFilter: String? = null,
    val editingCardForLabel: CardEntity? = null,
    val editingTransaction: TransactionEntity? = null,
    val isNfcSupported: Boolean = true,
    val isNfcEnabled: Boolean = true
) {
    val isModalSheetOpen: Boolean
        get() = editingCardForLabel != null || editingTransaction != null || sheetStack.isNotEmpty()
}

@OptIn(ExperimentalCoroutinesApi::class)
class TapSaldoViewModel(
    private val repository: CardRepository,
    private val readerManager: EmoneyReaderManager = EmoneyReaderManager.default(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val themeStore: ThemeStore = InMemoryThemeStore()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TapSaldoUiState(isDarkTheme = themeStore.isDarkTheme())
    )
    val uiState: StateFlow<TapSaldoUiState> = _uiState.asStateFlow()
    private val scanMutex = Mutex()

    init {
        viewModelScope.launch {
            repository.observeCards()
                .flatMapLatest { cards ->
                    if (cards.isEmpty()) {
                        flowOf(cards to emptyMap())
                    } else {
                        val txFlows = cards.map { card ->
                            repository.observeTransactions(card.uid)
                        }
                        combine(txFlows) { txArrays ->
                            val map = cards.indices.associate { idx ->
                                cards[idx].uid to txArrays[idx]
                            }
                            cards to map
                        }
                    }
                }
                .collect { (cards, txMap) ->
                    _uiState.update {
                        it.copy(
                            cards = cards,
                            transactionsByCard = txMap,
                            isCardsLoaded = true
                        )
                    }
                }
        }
    }

    fun updateNfcAvailability(supported: Boolean, enabled: Boolean) {
        _uiState.update { it.copy(isNfcSupported = supported, isNfcEnabled = enabled) }
    }

    fun startManualScan() {
        _uiState.update { it.copy(scanState = ScanUiState.WaitingForTap) }
    }

    fun cancelScan() {
        _uiState.update { it.copy(scanState = ScanUiState.Idle) }
    }

    fun acknowledgeScanKeepCurrentActive() {
        _uiState.update { it.copy(scanState = ScanUiState.Idle) }
    }

    fun confirmScannedCardAsActive() {
        val current = _uiState.value.scanState
        if (current is ScanUiState.Success) {
            viewModelScope.launch(ioDispatcher) {
                repository.setActiveCard(current.card.uid)
                _uiState.update { it.copy(scanState = ScanUiState.Idle) }
            }
        } else {
            _uiState.update { it.copy(scanState = ScanUiState.Idle) }
        }
    }

    fun onNfcTagDiscovered(tag: Tag) {
        if (_uiState.value.isModalSheetOpen) return
        val isoDep = IsoDep.get(tag)
        if (isoDep == null) {
            _uiState.update {
                it.copy(
                    scanState = ScanUiState.Error(
                        "Tag NFC ini tidak mendukung protokol ISO-DEP (bukan kartu e-money yang kompatibel)."
                    )
                )
            }
            return
        }
        processTransceiver(IsoDepApduTransceiver(isoDep)) {
            runCatching { isoDep.close() }
        }
    }

    fun processTransceiver(
        transceiver: ApduTransceiver,
        onFinally: () -> Unit = {}
    ) {
        if (_uiState.value.isModalSheetOpen) {
            onFinally()
            return
        }
        if (!scanMutex.tryLock()) {
            onFinally()
            return
        }
        viewModelScope.launch {
            try {
                val result = withContext(ioDispatcher) {
                    try {
                        readerManager.readCard(transceiver)
                    } finally {
                        onFinally()
                    }
                }
                when (result) {
                    is ReadResult.Success -> {
                        val savedCard = withContext(ioDispatcher) {
                            repository.saveScannedCard(result.data)
                        }
                        _uiState.update {
                            it.copy(
                                scanState = ScanUiState.Success(
                                    card = savedCard,
                                    requiresActiveConfirmation = !savedCard.isActive
                                )
                            )
                        }
                    }
                    is ReadResult.Error -> {
                        _uiState.update { it.copy(scanState = ScanUiState.Error(result.message)) }
                    }
                }
            } finally {
                scanMutex.unlock()
            }
        }
    }

    fun simulateDebugScan(issuer: CardIssuer = CardIssuer.MANDIRI) {
        if (_uiState.value.isModalSheetOpen || !scanMutex.tryLock()) return
        val now = System.currentTimeMillis()
        val sample = when (issuer) {
            CardIssuer.MANDIRI -> ParsedCardData(
                uid = "04A1B2C34821",
                cardNumber = "6032982012344821",
                issuer = CardIssuer.MANDIRI,
                balance = 148_500L,
                chipTransactions = listOf(
                    ChipTransaction("SIM-M1", -3_500L, 56_000L, now - 86_400_000L),
                    ChipTransaction("SIM-M2", 100_000L, 156_000L, now - 43_200_000L),
                    ChipTransaction("SIM-M3", -7_500L, 148_500L, now - 300_000L)
                )
            )
            CardIssuer.BCA_FLAZZ -> ParsedCardData(
                uid = "049988777734",
                cardNumber = "1098000012347734",
                issuer = CardIssuer.BCA_FLAZZ,
                balance = 72_000L,
                chipTransactions = listOf(
                    ChipTransaction("SIM-F1", 100_000L, 100_000L, now - 172_800_000L),
                    ChipTransaction("SIM-F2", -13_000L, 87_000L, now - 90_000_000L),
                    ChipTransaction("SIM-F3", -15_000L, 72_000L, now - 600_000L)
                )
            )
            CardIssuer.BRI_BRIZZI -> ParsedCardData(
                uid = "045566779104",
                cardNumber = "6013500012349104",
                issuer = CardIssuer.BRI_BRIZZI,
                balance = 95_000L,
                chipTransactions = listOf(
                    ChipTransaction("SIM-R1", 100_000L, 100_000L, now - 129_600_000L),
                    ChipTransaction("SIM-R2", -5_000L, 95_000L, now - 1_800_000L)
                )
            )
            CardIssuer.BNI_TAPCASH -> ParsedCardData(
                uid = "041122333562",
                cardNumber = "7546120000003562",
                issuer = CardIssuer.BNI_TAPCASH,
                balance = 24_500L,
                chipTransactions = listOf(
                    ChipTransaction("SIM-B1", -3_000L, 24_500L, now - 7_200_000L)
                )
            )
            CardIssuer.UNKNOWN -> ParsedCardData(
                uid = "048877667190",
                cardNumber = "8800120000007190",
                issuer = CardIssuer.UNKNOWN,
                balance = 50_000L,
                chipTransactions = listOf(
                    ChipTransaction("SIM-U1", -6_500L, 50_000L, now - 3_600_000L)
                )
            )
        }
        viewModelScope.launch {
            try {
                val saved = withContext(ioDispatcher) { repository.saveScannedCard(sample, now) }
                _uiState.update {
                    it.copy(scanState = ScanUiState.Success(saved, !saved.isActive))
                }
            } finally {
                scanMutex.unlock()
            }
        }
    }

    fun setActiveCard(uid: String) {
        viewModelScope.launch(ioDispatcher) {
            repository.setActiveCard(uid)
        }
    }

    fun openEditCardLabel(card: CardEntity) {
        _uiState.update { it.copy(editingCardForLabel = card, editingTransaction = null) }
    }

    fun saveCardLabel(uid: String, newLabel: String) {
        viewModelScope.launch(ioDispatcher) {
            repository.updateCardLabel(uid, newLabel)
            _uiState.update { it.copy(editingCardForLabel = null) }
        }
    }

    fun openEditTransaction(tx: TransactionEntity) {
        _uiState.update { it.copy(editingTransaction = tx, editingCardForLabel = null) }
    }

    fun saveTransactionEdits(id: Long, customTitle: String?, category: TransactionCategory) {
        viewModelScope.launch(ioDispatcher) {
            repository.updateTransaction(id, customTitle, category)
            _uiState.update { it.copy(editingTransaction = null) }
        }
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        themeStore.setDarkTheme(next)
        _uiState.update { it.copy(isDarkTheme = next) }
    }

    fun pushSheet(sheet: ActiveModalSheet) {
        _uiState.update { it.copy(sheetStack = it.sheetStack + sheet) }
    }

    fun popSheet() {
        _uiState.update { state ->
            if (state.sheetStack.isEmpty()) state
            else state.copy(sheetStack = state.sheetStack.dropLast(1))
        }
    }

    fun replaceTopSheet(sheet: ActiveModalSheet) {
        _uiState.update { state ->
            val updatedStack = if (state.sheetStack.isEmpty()) {
                listOf(sheet)
            } else {
                state.sheetStack.dropLast(1) + sheet
            }
            state.copy(sheetStack = updatedStack)
        }
    }

    fun clearSheets() {
        _uiState.update {
            it.copy(
                sheetStack = emptyList(),
                editingCardForLabel = null,
                editingTransaction = null
            )
        }
    }

    fun updateCardVariant(uid: String, variant: CardVariant) {
        viewModelScope.launch(ioDispatcher) {
            repository.updateCardVariant(uid, variant)
        }
    }

    fun updateTransaction(
        id: Long,
        customTitle: String?,
        category: TransactionCategory,
        blockColorHex: String?
    ) {
        viewModelScope.launch(ioDispatcher) {
            repository.updateTransactionDetails(id, customTitle, category, blockColorHex)
        }
    }

    fun setHomeBlockColorFilter(hex: String?) {
        _uiState.update { it.copy(homeBlockColorFilter = hex) }
    }

    fun setMonthBlockColorFilter(hex: String?) {
        _uiState.update { it.copy(monthBlockColorFilter = hex) }
    }

    fun dismissSheets() {
        clearSheets()
    }

    fun deleteCard(uid: String) {
        viewModelScope.launch(ioDispatcher) {
            repository.deleteCard(uid)
            _uiState.update { state ->
                state.copy(
                    sheetStack = state.sheetStack.filterNot { it.referencesCard(uid) },
                    editingCardForLabel = state.editingCardForLabel?.takeUnless { it.uid == uid },
                    editingTransaction = state.editingTransaction?.takeUnless { it.cardUid == uid }
                )
            }
        }
    }

    class Factory(private val appContext: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val dao = TapSaldoDatabase.getInstance(appContext).dao()
            val themePrefs = ThemePreferences(appContext)
            val themeStore = object : ThemeStore {
                override fun isDarkTheme(): Boolean = themePrefs.isDarkTheme()
                override fun setDarkTheme(isDark: Boolean) = themePrefs.setDarkTheme(isDark)
            }
            return TapSaldoViewModel(
                repository = CardRepository(dao),
                themeStore = themeStore
            ) as T
        }
    }
}
