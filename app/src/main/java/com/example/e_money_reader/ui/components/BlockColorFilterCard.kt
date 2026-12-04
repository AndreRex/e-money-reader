package com.example.e_money_reader.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.e_money_reader.ui.theme.BlockColorSwatches
import com.example.e_money_reader.ui.theme.LocalTapColors
import com.example.e_money_reader.ui.theme.parseHexColorOrNull

@Composable
fun BlockColorFilterCard(
    selectedColorHex: String?,
    onSelectColor: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val tapColors = LocalTapColors.current
    var expanded by remember { mutableStateOf(false) }

    val selectedSwatch = remember(selectedColorHex) {
        selectedColorHex?.let { hex ->
            BlockColorSwatches.firstOrNull { it.first.equals(hex, ignoreCase = true) }
        }
    }
    val selectedColor = remember(selectedColorHex) {
        parseHexColorOrNull(selectedColorHex)
    }

    val cardShape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(tapColors.bgSurface)
            .border(1.dp, tapColors.borderSubtle, cardShape)
            .clickable { expanded = true }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(tapColors.bgElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = "Block Color",
                tint = tapColors.accentLavender,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Block Color",
                color = tapColors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Filter transaksi",
                color = tapColors.textSecondary,
                fontSize = 12.sp
            )
        }

        Box {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(tapColors.bgElevated)
                    .border(1.dp, tapColors.borderSubtle, CircleShape)
                    .clickable { expanded = true }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (selectedColor == null) {
                    MultiColorDot(modifier = Modifier.size(12.dp))
                    Text(
                        text = "All",
                        color = tapColors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    SwatchDot(
                        color = selectedColor,
                        borderColor = tapColors.borderSubtle,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = selectedSwatch?.second ?: "Selected",
                        color = tapColors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Pilih warna",
                    tint = tapColors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(tapColors.bgSurface)
            ) {
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MultiColorDot(modifier = Modifier.size(14.dp))
                            Text(
                                text = "All",
                                color = tapColors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (selectedColorHex == null) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            if (selectedColorHex == null) {
                                Spacer(modifier = Modifier.width(8.dp))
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
                        expanded = false
                        onSelectColor(null)
                    }
                )

                BlockColorSwatches.forEach { (hex, label) ->
                    val swatchColor = parseHexColorOrNull(hex) ?: tapColors.textMuted
                    val isSelected = selectedColorHex.equals(hex, ignoreCase = true)
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SwatchDot(
                                    color = swatchColor,
                                    borderColor = tapColors.borderSubtle,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = label,
                                    color = tapColors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(8.dp))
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
                            expanded = false
                            onSelectColor(hex)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SwatchDot(
    color: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color)
            .border(1.dp, borderColor, CircleShape)
    )
}

@Composable
private fun MultiColorDot(modifier: Modifier = Modifier) {
    val segmentColors = listOf(
        Color(0xFF9188F2),
        Color(0xFF22C55E),
        Color(0xFFF59E0B),
        Color(0xFFEF4444),
        Color(0xFF0D9488)
    )
    Canvas(modifier = modifier) {
        val sweep = 360f / segmentColors.size
        segmentColors.forEachIndexed { index, color ->
            drawArc(
                color = color,
                startAngle = index * sweep - 90f,
                sweepAngle = sweep,
                useCenter = true
            )
        }
    }
}
