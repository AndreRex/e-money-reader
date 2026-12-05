package com.example.e_money_reader.ui.components

import android.widget.Toast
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.e_money_reader.data.local.CardEntity
import com.example.e_money_reader.data.local.CardVariant
import com.example.e_money_reader.ui.theme.LocalTapColors
import com.example.e_money_reader.ui.theme.formatRupiah

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailsSheet(
    card: CardEntity,
    onDismiss: () -> Unit,
    onOpenVariantPicker: () -> Unit,
    onOpenRemoveConfirm: () -> Unit,
    onSetActiveCard: () -> Unit,
    onEditLabel: () -> Unit
) {
    val tapColors = LocalTapColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val displayLabel = card.customLabel.ifBlank { card.issuer.displayName }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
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
            verticalArrangement = Arrangement.spacedBy(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SheetDockedCardVisual(card = card)

            Row(
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleActionButton(
                    icon = Icons.Rounded.Palette,
                    label = "Custom",
                    iconTint = tapColors.accentLavender,
                    containerColor = tapColors.bgElevated,
                    onClick = onOpenVariantPicker
                )
                CircleActionButton(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Delete",
                    iconTint = tapColors.accentRed,
                    containerColor = tapColors.bgElevated,
                    onClick = onOpenRemoveConfirm
                )
            }

            if (card.isActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(tapColors.accentGreenBg)
                        .border(1.dp, tapColors.accentGreen.copy(alpha = 0.35f), CircleShape)
                        .padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = tapColors.accentGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Active Card",
                        color = tapColors.accentGreen,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onSetActiveCard,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tapColors.primaryButtonBg,
                        contentColor = tapColors.primaryButtonText
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Set as Active Card",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Card Details",
                    color = tapColors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Offline contactless card snapshot stored on your device. Tap the copy icon to copy your card number for top-ups.",
                    color = tapColors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tapColors.bgPrimary)
                    .border(1.dp, tapColors.borderSubtle, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                DetailInfoRow(
                    label = "Card Label",
                    value = displayLabel,
                    trailing = {
                        IconButton(
                            onClick = onEditLabel,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit Card Label",
                                tint = tapColors.accentLavender,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
                HorizontalDivider(color = tapColors.borderSubtle, thickness = 1.dp)

                DetailInfoRow(
                    label = "Card Number",
                    value = card.maskedCardNumber,
                    trailing = {
                        IconButton(
                            onClick = {
                                val textToCopy = card.cardNumber.ifBlank { card.uid }
                                clipboard.setText(AnnotatedString(textToCopy))
                                Toast.makeText(context, "Card number copied", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy Card Number",
                                tint = tapColors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
                HorizontalDivider(color = tapColors.borderSubtle, thickness = 1.dp)

                DetailInfoRow(
                    label = "Offline Stored Value",
                    value = formatRupiah(card.lastBalance),
                    trailing = {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tapColors.accentGreenBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Saved",
                                color = tapColors.accentGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                )
                HorizontalDivider(color = tapColors.borderSubtle, thickness = 1.dp)

                DetailInfoRow(
                    label = "Issuer Network",
                    value = "${card.issuer.displayName} · 13.56 MHz",
                    trailing = {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(tapColors.bgElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Nfc,
                                contentDescription = "13.56 MHz NFC",
                                tint = tapColors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardVariantPickerSheet(
    card: CardEntity,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onSelectVariant: (CardVariant) -> Unit
) {
    val tapColors = LocalTapColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "CARD DESIGN VARIANT",
                    color = tapColors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tapColors.bgElevated)
                        .border(1.dp, tapColors.borderSubtle, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isDarkTheme) "Dark Theme" else "Light Theme",
                        color = tapColors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            CardVariant.entries.forEach { variant ->
                val isSelected = card.cardVariant == variant
                val itemShape = RoundedCornerShape(18.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(itemShape)
                        .background(if (isSelected) tapColors.accentLavenderBg else tapColors.bgPrimary)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) tapColors.accentLavender else tapColors.borderSubtle,
                            shape = itemShape
                        )
                        .clickable { onSelectVariant(variant) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CardVisual(
                        card = card.copy(cardVariant = variant),
                        orientation = CardOrientation.MINI,
                        modifier = Modifier.size(width = 60.dp, height = 38.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = variant.displayName,
                            color = tapColors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = variant.subtitle,
                            color = tapColors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(tapColors.accentLavender),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoveCardConfirmSheet(
    card: CardEntity,
    onDismiss: () -> Unit,
    onConfirmRemove: () -> Unit
) {
    val tapColors = LocalTapColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val displayLabel = card.customLabel.ifBlank { card.issuer.displayName }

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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(tapColors.accentRedBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = tapColors.accentRed,
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = "Remove Card?",
                color = tapColors.textPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "This card and its offline transaction history will be removed from your device. Your physical card balance is unaffected.",
                color = tapColors.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center
            )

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
                        text = displayLabel,
                        color = tapColors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = card.maskedCardNumber,
                        color = tapColors.textSecondary,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = formatRupiah(card.lastBalance),
                    color = tapColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onConfirmRemove,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tapColors.accentRed,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Remove Card",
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
                    text = "Cancel",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CircleActionButton(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    containerColor: Color,
    onClick: () -> Unit
) {
    val tapColors = LocalTapColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(containerColor)
                .border(1.dp, tapColors.borderSubtle, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            color = tapColors.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    trailing: @Composable () -> Unit
) {
    val tapColors = LocalTapColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                color = tapColors.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = value,
                color = tapColors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailing()
    }
}
