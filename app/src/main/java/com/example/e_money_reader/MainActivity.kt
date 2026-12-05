package com.example.e_money_reader

import android.content.Intent
import android.graphics.Color
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.e_money_reader.ui.ActiveModalSheet
import com.example.e_money_reader.ui.ScanUiState
import com.example.e_money_reader.ui.TapSaldoViewModel
import com.example.e_money_reader.ui.components.CardDetailsSheet
import com.example.e_money_reader.ui.components.CardVariantPickerSheet
import com.example.e_money_reader.ui.components.EditCardLabelSheet
import com.example.e_money_reader.ui.components.EditTransactionSheet
import com.example.e_money_reader.ui.components.RemoveCardConfirmSheet
import com.example.e_money_reader.ui.components.StatementMonthDetailSheet
import com.example.e_money_reader.ui.components.StatementsSheet
import com.example.e_money_reader.ui.screens.HomeScreen
import com.example.e_money_reader.ui.screens.ScanNfcScreen
import com.example.e_money_reader.ui.theme.TapSaldoTheme

class MainActivity : AppCompatActivity() {

    private val viewModel: TapSaldoViewModel by viewModels {
        TapSaldoViewModel.Factory(applicationContext)
    }

    private var nfcAdapter: NfcAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyEdgeToEdge(isDarkTheme = viewModel.uiState.value.isDarkTheme)

        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        syncNfcStatus()
        extractTagFromIntent(intent)?.let(viewModel::onNfcTagDiscovered)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.isDarkTheme) {
                applyEdgeToEdge(isDarkTheme = uiState.isDarkTheme)
            }

            TapSaldoTheme(darkTheme = uiState.isDarkTheme) {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val lifecycleOwner = LocalLifecycleOwner.current

                // Enable NFC Reader Mode when Activity is RESUMED and no modal sheet is open
                DisposableEffect(lifecycleOwner, uiState.isModalSheetOpen) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> {
                                syncNfcStatus()
                                if (!uiState.isModalSheetOpen) {
                                    enableNfcReader()
                                } else {
                                    disableNfcReader()
                                }
                            }
                            Lifecycle.Event.ON_PAUSE -> disableNfcReader()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        if (uiState.isModalSheetOpen) disableNfcReader() else enableNfcReader()
                    }
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        disableNfcReader()
                    }
                }

                // Auto-navigate to Scan confirmation/error screen when an auto-scan finishes
                LaunchedEffect(uiState.scanState) {
                    val state = uiState.scanState
                    if ((state is ScanUiState.Success || state is ScanUiState.Error) && currentRoute != ROUTE_SCAN) {
                        navController.navigate(ROUTE_SCAN) {
                            launchSingleTop = true
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            uiState = uiState,
                            onOpenCardDetails = { card ->
                                viewModel.pushSheet(ActiveModalSheet.CardDetails(card.uid))
                            },
                            onOpenStatements = { card ->
                                viewModel.pushSheet(ActiveModalSheet.Statements(card.uid))
                            },
                            onEditLabel = { card ->
                                viewModel.pushSheet(ActiveModalSheet.EditCardLabel(card.uid))
                            },
                            onScanNfc = {
                                viewModel.startManualScan()
                                navController.navigate(ROUTE_SCAN) {
                                    launchSingleTop = true
                                }
                            },
                            onEditTransaction = { tx ->
                                viewModel.pushSheet(ActiveModalSheet.EditTransaction(tx))
                            },
                            onSelectBlockColorFilter = viewModel::setHomeBlockColorFilter,
                            onToggleTheme = viewModel::toggleTheme
                        )
                    }

                    composable(ROUTE_SCAN) {
                        ScanNfcScreen(
                            scanState = uiState.scanState,
                            isNfcSupported = uiState.isNfcSupported,
                            isNfcEnabled = uiState.isNfcEnabled,
                            onRetry = viewModel::startManualScan,
                            onConfirmSetActive = {
                                viewModel.confirmScannedCardAsActive()
                                navController.popBackStack(ROUTE_HOME, inclusive = false)
                            },
                            onKeepCurrentActive = {
                                viewModel.acknowledgeScanKeepCurrentActive()
                                navController.popBackStack(ROUTE_HOME, inclusive = false)
                            },
                            onCancel = {
                                viewModel.cancelScan()
                                navController.popBackStack()
                            },
                            onSimulateDebugScan = viewModel::simulateDebugScan
                        )
                    }
                }

                BackHandler(enabled = uiState.isModalSheetOpen) {
                    if (uiState.sheetStack.isNotEmpty()) {
                        viewModel.popSheet()
                    } else {
                        viewModel.dismissSheets()
                    }
                }

                uiState.sheetStack.lastOrNull()?.let { activeSheet ->
                    when (activeSheet) {
                        is ActiveModalSheet.CardDetails -> {
                            val card = uiState.cards.firstOrNull { it.uid == activeSheet.uid }
                            if (card != null) {
                                CardDetailsSheet(
                                    card = card,
                                    onDismiss = viewModel::popSheet,
                                    onOpenVariantPicker = {
                                        viewModel.pushSheet(ActiveModalSheet.CardVariantPicker(card.uid))
                                    },
                                    onOpenRemoveConfirm = {
                                        viewModel.pushSheet(ActiveModalSheet.RemoveCardConfirm(card.uid))
                                    },
                                    onSetActiveCard = {
                                        viewModel.setActiveCard(card.uid)
                                    },
                                    onEditLabel = {
                                        viewModel.pushSheet(ActiveModalSheet.EditCardLabel(card.uid))
                                    }
                                )
                            }
                        }

                        is ActiveModalSheet.CardVariantPicker -> {
                            val card = uiState.cards.firstOrNull { it.uid == activeSheet.uid }
                            if (card != null) {
                                CardVariantPickerSheet(
                                    card = card,
                                    isDarkTheme = uiState.isDarkTheme,
                                    onDismiss = viewModel::popSheet,
                                    onSelectVariant = { variant ->
                                        viewModel.updateCardVariant(card.uid, variant)
                                        viewModel.popSheet()
                                    }
                                )
                            }
                        }

                        is ActiveModalSheet.RemoveCardConfirm -> {
                            val card = uiState.cards.firstOrNull { it.uid == activeSheet.uid }
                            if (card != null) {
                                RemoveCardConfirmSheet(
                                    card = card,
                                    onDismiss = viewModel::popSheet,
                                    onConfirmRemove = {
                                        viewModel.deleteCard(card.uid)
                                    }
                                )
                            }
                        }

                        is ActiveModalSheet.EditCardLabel -> {
                            val card = uiState.cards.firstOrNull { it.uid == activeSheet.uid }
                            if (card != null) {
                                EditCardLabelSheet(
                                    card = card,
                                    onDismiss = viewModel::popSheet,
                                    onSave = { newLabel ->
                                        viewModel.saveCardLabel(card.uid, newLabel)
                                        viewModel.popSheet()
                                    }
                                )
                            }
                        }

                        is ActiveModalSheet.Statements -> {
                            val card = uiState.cards.firstOrNull { it.uid == activeSheet.uid }
                            if (card != null) {
                                StatementsSheet(
                                    card = card,
                                    transactions = uiState.transactionsByCard[card.uid].orEmpty(),
                                    onDismiss = viewModel::popSheet,
                                    onSelectMonth = { year, month ->
                                        viewModel.setMonthBlockColorFilter(null)
                                        viewModel.pushSheet(
                                            ActiveModalSheet.StatementMonthDetail(
                                                uid = card.uid,
                                                year = year,
                                                month = month
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        is ActiveModalSheet.StatementMonthDetail -> {
                            val card = uiState.cards.firstOrNull { it.uid == activeSheet.uid }
                            if (card != null) {
                                StatementMonthDetailSheet(
                                    card = card,
                                    transactions = uiState.transactionsByCard[card.uid].orEmpty(),
                                    year = activeSheet.year,
                                    month = activeSheet.month,
                                    selectedBlockColorHex = uiState.monthBlockColorFilter,
                                    onDismiss = viewModel::popSheet,
                                    onSelectMonth = { year, month ->
                                        viewModel.popSheet()
                                        viewModel.pushSheet(
                                            ActiveModalSheet.StatementMonthDetail(
                                                uid = card.uid,
                                                year = year,
                                                month = month
                                            )
                                        )
                                    },
                                    onSelectBlockColorFilter = viewModel::setMonthBlockColorFilter,
                                    onEditTransaction = { tx ->
                                        viewModel.pushSheet(ActiveModalSheet.EditTransaction(tx))
                                    }
                                )
                            }
                        }

                        is ActiveModalSheet.EditTransaction -> {
                            val latestTx = uiState.transactionsByCard[activeSheet.transaction.cardUid]
                                ?.firstOrNull { it.id == activeSheet.transaction.id }
                                ?: activeSheet.transaction
                            EditTransactionSheet(
                                transaction = latestTx,
                                onDismiss = viewModel::popSheet,
                                onSave = { customTitle, category, blockColorHex ->
                                    viewModel.updateTransaction(
                                        id = latestTx.id,
                                        customTitle = customTitle,
                                        category = category,
                                        blockColorHex = blockColorHex
                                    )
                                    viewModel.popSheet()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractTagFromIntent(intent)?.let(viewModel::onNfcTagDiscovered)
    }

    private fun applyEdgeToEdge(isDarkTheme: Boolean) {
        val barStyle = if (isDarkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle
        )
    }

    private fun syncNfcStatus() {
        val adapter = nfcAdapter
        viewModel.updateNfcAvailability(
            supported = adapter != null,
            enabled = adapter?.isEnabled == true
        )
    }

    private fun enableNfcReader() {
        val adapter = nfcAdapter ?: return
        if (!adapter.isEnabled) return
        adapter.enableReaderMode(
            this,
            { tag -> viewModel.onNfcTagDiscovered(tag) },
            NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
            null
        )
    }

    private fun disableNfcReader() {
        val adapter = nfcAdapter ?: return
        runCatching { adapter.disableReaderMode(this) }
    }

    private fun extractTagFromIntent(intent: Intent?): Tag? {
        if (intent == null) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }
    }

    companion object {
        private const val ROUTE_HOME = "home"
        private const val ROUTE_SCAN = "scan"
    }
}
