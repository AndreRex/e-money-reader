package com.example.e_money_reader.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.e_money_reader.data.local.TransactionCategory
import com.example.e_money_reader.data.local.TransactionEntity
import com.example.e_money_reader.ui.theme.LocalTapColors
import com.example.e_money_reader.ui.theme.formatSignedRupiah
import com.example.e_money_reader.ui.theme.formatTimeOnly
import com.example.e_money_reader.ui.theme.parseHexColorOrNull

@Composable
fun TransactionRow(
    transaction: TransactionEntity,
    showDivider: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tapColors = LocalTapColors.current
    val isPositive = transaction.amount > 0L
    val isTopup = isPositive || transaction.category == TransactionCategory.TOPUP
    val ribbonColor = parseHexColorOrNull(transaction.blockColorHex)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
        ) {
            if (ribbonColor != null) {
                LeftEdgeBookmarkRibbon(
                    color = ribbonColor,
                    borderColor = tapColors.borderSubtle,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(8.dp)
                        .height(34.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (ribbonColor != null) 14.dp else 6.dp,
                        end = 6.dp,
                        top = 10.dp,
                        bottom = 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategoryBadge(
                    category = transaction.category,
                    isPositive = isTopup
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = transaction.displayTitle,
                        color = tapColors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = transaction.category.displayName,
                        color = tapColors.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = formatSignedRupiah(transaction.amount),
                        color = if (isPositive) tapColors.accentGreen else tapColors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatTimeOnly(transaction.timestamp),
                        color = tapColors.textMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        if (showDivider) {
            HorizontalDivider(
                color = tapColors.borderSubtle,
                thickness = 1.dp,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
fun TransactionRow(
    tx: TransactionEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TransactionRow(
        transaction = tx,
        showDivider = false,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun CategoryBadge(
    category: TransactionCategory,
    isPositive: Boolean
) {
    val tapColors = LocalTapColors.current
    val bgColor = when {
        isPositive -> tapColors.accentGreenBg
        category == TransactionCategory.PARKING -> tapColors.accentLavenderBg
        else -> tapColors.bgElevated
    }
    val tintColor = when {
        isPositive -> tapColors.accentGreen
        category == TransactionCategory.PARKING -> tapColors.accentLavender
        else -> tapColors.textSecondary
    }

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        if (!isPositive && category == TransactionCategory.PARKING) {
            Text(
                text = "P",
                color = tintColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
        } else {
            val icon = when {
                isPositive -> Icons.Rounded.Add
                category == TransactionCategory.TRANSIT -> Icons.Rounded.DirectionsBus
                category == TransactionCategory.TOLL -> Icons.Rounded.DirectionsCar
                else -> Icons.AutoMirrored.Rounded.ReceiptLong
            }
            Icon(
                imageVector = icon,
                contentDescription = category.displayName,
                tint = tintColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LeftEdgeBookmarkRibbon(
    color: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val notchDepth = w * 0.45f
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w - notchDepth, h * 0.5f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = path, color = color)
        if (color == Color.White) {
            drawPath(
                path = path,
                color = borderColor,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}
