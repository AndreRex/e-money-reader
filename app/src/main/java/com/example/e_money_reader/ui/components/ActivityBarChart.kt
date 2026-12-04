package com.example.e_money_reader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.e_money_reader.ui.theme.LocalTapColors

private const val BAR_COUNT = 6
private const val MIN_BAR_FRACTION = 0.14f

@Composable
fun ActivityBarChart(
    bars: List<Float>,
    modifier: Modifier = Modifier
) {
    val tapColors = LocalTapColors.current
    val normalizedBars = normalizeToSixBars(bars)
    val mutedBarColor = if (tapColors.isDark) {
        tapColors.bgElevated
    } else {
        tapColors.borderSubtle
    }

    Row(
        modifier = modifier.height(52.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        normalizedBars.forEachIndexed { index, fraction ->
            val isLast = index == BAR_COUNT - 1
            val barColor = if (isLast) tapColors.accentGreen else mutedBarColor
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight(fraction)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                    .background(barColor)
            )
        }
    }
}

private fun normalizeToSixBars(bars: List<Float>): List<Float> {
    val padded = when {
        bars.size >= BAR_COUNT -> bars.takeLast(BAR_COUNT)
        else -> List(BAR_COUNT - bars.size) { 0f } + bars
    }
    return padded.map { value ->
        value.coerceIn(0f, 1f).coerceAtLeast(MIN_BAR_FRACTION)
    }
}
