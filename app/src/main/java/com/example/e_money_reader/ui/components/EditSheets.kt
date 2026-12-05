package com.example.e_money_reader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.e_money_reader.data.local.CardEntity
import com.example.e_money_reader.data.local.TransactionCategory
import com.example.e_money_reader.data.local.TransactionEntity
import com.example.e_money_reader.ui.theme.BlockColorSwatches
import com.example.e_money_reader.ui.theme.LocalTapColors
import com.example.e_money_reader.ui.theme.formatRupiah
import com.example.e_money_reader.ui.theme.formatSignedRupiah
import com.example.e_money_reader.ui.theme.parseHexColorOrNull

private val CardLabelSuggestions = listOf(
    "Primary Commute",
    "Daily Commute",
    "Tol Trans Jawa",
    "Family Backup",
    "Office Transit"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCardLabelSheet(
    card: CardEntity,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val tapColors = LocalTapColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var labelText by remember(card.uid) { mutableStateOf(card.customLabel) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tapColors.bgSurface,
        contentColor = tapColors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cancel",
                    color = tapColors.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(onClick = onDismiss)
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Edit Card Label",
                    color = tapColors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(text = "      ", fontSize = 13.sp)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tapColors.bgPrimary)
                    .border(1.dp, tapColors.borderSubtle, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CardVisual(
                    card = card,
                    orientation = CardOrientation.MINI,
                    modifier = Modifier.size(width = 56.dp, height = 36.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = card.customLabel.ifBlank { card.issuer.displayName },
                        color = tapColors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${card.issuer.displayName} · ${card.maskedCardNumber}",
                        color = tapColors.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = formatRupiah(card.lastBalance),
                    color = tapColors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "Custom Card Label",
                color = tapColors.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = labelText,
                onValueChange = { labelText = it },
                singleLine = true,
                placeholder = { Text("Masukkan nama kartu...", color = tapColors.textMuted) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = tapColors.bgPrimary,
                    unfocusedContainerColor = tapColors.bgPrimary,
                    focusedBorderColor = tapColors.accentLavender,
                    unfocusedBorderColor = tapColors.borderSubtle,
                    focusedTextColor = tapColors.textPrimary,
                    unfocusedTextColor = tapColors.textPrimary,
                    cursorColor = tapColors.accentLavender
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardLabelSuggestions.forEach { suggestion ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(tapColors.bgElevated)
                            .border(1.dp, tapColors.borderSubtle, CircleShape)
                            .clickable { labelText = suggestion }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = suggestion,
                            color = tapColors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Text(
                text = "Nama kartu disimpan secara lokal di perangkatmu saja.",
                color = tapColors.textMuted,
                fontSize = 11.sp
            )

            Button(
                onClick = {
                    val finalLabel = labelText.trim().ifEmpty { card.issuer.displayName }
                    onSave(finalLabel)
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tapColors.primaryButtonBg,
                    contentColor = tapColors.primaryButtonText
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Save Label",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionSheet(
    transaction: TransactionEntity,
    onDismiss: () -> Unit,
    onSave: (customTitle: String?, category: TransactionCategory, blockColorHex: String?) -> Unit
) {
    val tapColors = LocalTapColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var titleInput by remember(transaction.id) { mutableStateOf(transaction.customTitle.orEmpty()) }
    var selectedCategory by remember(transaction.id) { mutableStateOf(transaction.category) }
    var selectedBlockColorHex by remember(transaction.id) { mutableStateOf(transaction.blockColorHex) }
    var showHelpDialog by remember { mutableStateOf(false) }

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Edit Transaction",
                        color = tapColors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Default: Transaksi #${transaction.sequenceNumber} · ${formatSignedRupiah(transaction.amount)}",
                        color = tapColors.textSecondary,
                        fontSize = 12.sp
                    )
                }
                IconButton(
                    onClick = { showHelpDialog = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "Help",
                        tint = tapColors.textSecondary
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Transaction Name",
                        color = tapColors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (titleInput.isNotBlank()) {
                        Text(
                            text = "Reset Default",
                            color = tapColors.accentLavender,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { titleInput = "" }
                        )
                    }
                }

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Transaksi #${transaction.sequenceNumber} (kosongkan untuk default)",
                            color = tapColors.textMuted
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = tapColors.bgPrimary,
                        unfocusedContainerColor = tapColors.bgPrimary,
                        focusedBorderColor = tapColors.accentLavender,
                        unfocusedBorderColor = tapColors.borderSubtle,
                        focusedTextColor = tapColors.textPrimary,
                        unfocusedTextColor = tapColors.textPrimary,
                        cursorColor = tapColors.accentLavender
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    color = tapColors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransactionCategory.entries.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isSelected) tapColors.accentLavenderBg else tapColors.bgElevated)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) tapColors.accentLavender else tapColors.borderSubtle,
                                    shape = CircleShape
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = cat.displayName,
                                color = if (isSelected) tapColors.accentLavender else tapColors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Block Color",
                        color = tapColors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!selectedBlockColorHex.isNullOrBlank()) {
                        Text(
                            text = "Clear",
                            color = tapColors.accentLavender,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { selectedBlockColorHex = null }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BlockColorSwatches.forEach { (hex, label) ->
                        val swatchColor = parseHexColorOrNull(hex) ?: tapColors.textMuted
                        val isSelected = selectedBlockColorHex.equals(hex, ignoreCase = true)
                        val isLightSwatch = hex.equals("#FFFFFF", ignoreCase = true)
                        val ringColor = if (isSelected) tapColors.accentLavender else tapColors.borderSubtle

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = ringColor,
                                    shape = CircleShape
                                )
                                .padding(if (isSelected) 3.dp else 0.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .clickable {
                                    selectedBlockColorHex = if (isSelected) null else hex
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = label,
                                    tint = if (isLightSwatch) Color(0xFF111827) else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        titleInput.trim().ifEmpty { null },
                        selectedCategory,
                        selectedBlockColorHex
                    )
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tapColors.accentLavender,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Save Changes",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = onDismiss,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tapColors.bgElevated,
                    contentColor = tapColors.textPrimary
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Discard Changes",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = tapColors.bgSurface,
            titleContentColor = tapColors.textPrimary,
            textContentColor = tapColors.textSecondary,
            title = {
                Text(
                    text = "Edit Transaction",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "Beri nama khusus agar transaksi mudah dikenali, pilih kategori (Toll, Transit, Top-up, Parking, Other), dan tandai dengan Block Color untuk memfilter transaksi di Home maupun Ringkasan Bulan.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text(
                        text = "Mengerti",
                        color = tapColors.accentLavender,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Deprecated(
    message = "Temporary compatibility overload for MainActivity until Task 6 migrates to ModalBottomSheet stack",
    replaceWith = ReplaceWith(
        "EditTransactionSheet(transaction = tx, onDismiss = onDismiss, onSave = { title, cat, _ -> onSave(title, cat) })"
    )
)
@Composable
fun EditTransactionSheet(
    tx: TransactionEntity,
    onDismiss: () -> Unit,
    onSave: (String?, TransactionCategory) -> Unit
) {
    EditTransactionSheet(
        transaction = tx,
        onDismiss = onDismiss,
        onSave = { customTitle, category, _ -> onSave(customTitle, category) }
    )
}
