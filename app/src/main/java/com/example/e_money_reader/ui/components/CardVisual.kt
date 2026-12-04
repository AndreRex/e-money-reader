package com.example.e_money_reader.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.e_money_reader.data.local.CardEntity
import com.example.e_money_reader.data.local.CardIssuer
import com.example.e_money_reader.data.local.CardVariant
import com.example.e_money_reader.ui.theme.LocalTapColors
import com.example.e_money_reader.ui.theme.TapGoldChip
import com.example.e_money_reader.ui.theme.formatRupiah
import com.example.e_money_reader.ui.theme.issuerCardGradient
import com.example.e_money_reader.ui.theme.issuerDotColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class CardOrientation {
    HORIZONTAL,
    VERTICAL,
    MINI
}

private data class CardPaletteSpec(
    val primaryText: Color,
    val secondaryText: Color,
    val borderColor: Color,
    val chipFill: Color,
    val chipBorder: Color,
    val chipLines: Color,
    val contactlessTint: Color,
    val isGlassChip: Boolean = false
)

@Composable
fun CardVisual(
    card: CardEntity,
    orientation: CardOrientation = CardOrientation.HORIZONTAL,
    modifier: Modifier = Modifier
) {
    val palette = paletteForVariant(card.cardVariant)
    val cornerRadius = when (orientation) {
        CardOrientation.MINI -> 8.dp
        CardOrientation.HORIZONTAL, CardOrientation.VERTICAL -> 22.dp
    }
    val shape = RoundedCornerShape(cornerRadius)

    val sizeModifier = when (orientation) {
        CardOrientation.HORIZONTAL -> modifier.defaultMinSize(minHeight = 188.dp)
        CardOrientation.VERTICAL -> modifier.defaultMinSize(minHeight = 256.dp)
        CardOrientation.MINI -> modifier.defaultMinSize(minWidth = 56.dp, minHeight = 36.dp)
    }

    Box(
        modifier = sizeModifier
            .clip(shape)
            .border(1.dp, palette.borderColor, shape)
    ) {
        CardVariantBackground(
            issuer = card.issuer,
            variant = card.cardVariant,
            modifier = Modifier.matchParentSize()
        )

        when (orientation) {
            CardOrientation.MINI -> MiniCardContent(card = card, palette = palette)
            CardOrientation.HORIZONTAL -> HorizontalCardContent(card = card, palette = palette)
            CardOrientation.VERTICAL -> VerticalCardContent(card = card, palette = palette)
        }
    }
}

@Composable
private fun HorizontalCardContent(
    card: CardEntity,
    palette: CardPaletteSpec
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 188.dp)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IssuerBadge(
                issuer = card.issuer,
                textColor = palette.secondaryText,
                modifier = Modifier.weight(1f)
            )
            ContactlessWavesIcon(
                tint = palette.contactlessTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EmvChip(
                palette = palette,
                width = 38.dp,
                height = 28.dp
            )
            Text(
                text = card.customLabel,
                color = palette.primaryText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = card.maskedCardNumber,
                color = palette.secondaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.8.sp
            )
            Text(
                text = card.cardVariant.displayName.uppercase(),
                color = palette.secondaryText.copy(alpha = 0.72f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun VerticalCardContent(
    card: CardEntity,
    palette: CardPaletteSpec
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 256.dp)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IssuerBadge(
                issuer = card.issuer,
                textColor = palette.secondaryText,
                modifier = Modifier.weight(1f)
            )
            ContactlessWavesIcon(
                tint = palette.contactlessTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EmvChip(
                palette = palette,
                width = 40.dp,
                height = 29.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = card.customLabel,
                    color = palette.primaryText,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = card.maskedCardNumber,
                    color = palette.secondaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.8.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "SALDO TERSIMPAN",
                    color = palette.secondaryText.copy(alpha = 0.75f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = formatRupiah(card.lastBalance),
                    color = palette.primaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = card.issuer.shortTag(),
                color = palette.secondaryText.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
private fun MiniCardContent(
    card: CardEntity,
    palette: CardPaletteSpec
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 7.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(issuerDotColor(card.issuer))
            )
            Box(
                modifier = Modifier
                    .size(width = 10.dp, height = 7.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.chipFill)
                    .border(0.5.dp, palette.chipBorder, RoundedCornerShape(2.dp))
            )
        }
        Text(
            text = card.issuer.shortTag(),
            color = palette.primaryText,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
private fun IssuerBadge(
    issuer: CardIssuer,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(issuerDotColor(issuer))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = issuer.displayName,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmvChip(
    palette: CardPaletteSpec,
    width: Dp,
    height: Dp
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(shape)
            .background(palette.chipFill)
            .border(1.dp, palette.chipBorder, shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val stroke = 1.dp.toPx()
            drawLine(
                color = palette.chipLines,
                start = Offset(w * 0.35f, 0f),
                end = Offset(w * 0.35f, h),
                strokeWidth = stroke
            )
            drawLine(
                color = palette.chipLines,
                start = Offset(w * 0.65f, 0f),
                end = Offset(w * 0.65f, h),
                strokeWidth = stroke
            )
            drawLine(
                color = palette.chipLines,
                start = Offset(0f, h * 0.5f),
                end = Offset(w * 0.35f, h * 0.5f),
                strokeWidth = stroke
            )
            drawLine(
                color = palette.chipLines,
                start = Offset(w * 0.65f, h * 0.5f),
                end = Offset(w, h * 0.5f),
                strokeWidth = stroke
            )
            drawRoundRect(
                color = palette.chipLines,
                topLeft = Offset(w * 0.35f, h * 0.25f),
                size = Size(w * 0.30f, h * 0.50f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                style = Stroke(width = stroke)
            )
        }
    }
}

@Composable
private fun ContactlessWavesIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = 1.8.dp.toPx()
        val originX = size.width * 0.18f
        val centerY = size.height * 0.5f
        val radii = listOf(size.width * 0.26f, size.width * 0.48f, size.width * 0.70f)
        radii.forEach { radius ->
            drawArc(
                color = tint,
                startAngle = -42f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(originX - radius, centerY - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun CardVariantBackground(
    issuer: CardIssuer,
    variant: CardVariant,
    modifier: Modifier = Modifier
) {
    when (variant) {
        CardVariant.DEFAULT -> {
            Box(modifier = modifier.background(issuerCardGradient(issuer)))
        }

        CardVariant.PASTEL -> {
            val (baseLight, baseTint, rayColor) = pastelColorsForIssuer(issuer)
            BoxWithConstraints(modifier = modifier) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(baseLight, baseTint),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                    // Soft matte sunburst radial rays from upper-right focal point
                    val center = Offset(size.width * 0.85f, size.height * 0.15f)
                    val rayCount = 14
                    val maxRadius = size.width * 1.4f
                    val sweepRad = (PI / rayCount).toFloat()
                    for (i in 0 until rayCount) {
                        val startAngle = (i * 2f * PI / rayCount).toFloat()
                        val endAngle = startAngle + sweepRad * 0.45f
                        val path = Path().apply {
                            moveTo(center.x, center.y)
                            lineTo(
                                center.x + maxRadius * cos(startAngle),
                                center.y + maxRadius * sin(startAngle)
                            )
                            lineTo(
                                center.x + maxRadius * cos(endAngle),
                                center.y + maxRadius * sin(endAngle)
                            )
                            close()
                        }
                        drawPath(path = path, color = rayColor)
                    }
                }
            }
        }

        CardVariant.GLOW -> {
            val (glowCore, glowMid, glowEdge) = glowColorsForIssuer(issuer)
            Canvas(modifier = modifier) {
                drawRect(color = glowEdge)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(glowCore, glowMid, glowEdge),
                        center = Offset(size.width * 0.82f, size.height * 0.22f),
                        radius = size.maxDimension * 0.95f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(glowMid.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.88f),
                        radius = size.maxDimension * 0.7f
                    )
                )
            }
        }
    }
}

private fun paletteForVariant(variant: CardVariant): CardPaletteSpec = when (variant) {
    CardVariant.DEFAULT -> CardPaletteSpec(
        primaryText = Color.White,
        secondaryText = Color(0xFFCBD5E1),
        borderColor = Color.White.copy(alpha = 0.16f),
        chipFill = TapGoldChip,
        chipBorder = Color.Black.copy(alpha = 0.28f),
        chipLines = Color.Black.copy(alpha = 0.25f),
        contactlessTint = Color.White.copy(alpha = 0.75f)
    )

    CardVariant.PASTEL -> CardPaletteSpec(
        primaryText = Color(0xFF111827),
        secondaryText = Color(0xFF374151),
        borderColor = Color.Black.copy(alpha = 0.08f),
        chipFill = Color(0xFFE5E7EB),
        chipBorder = Color(0xFF9CA3AF),
        chipLines = Color(0xFF6B7280).copy(alpha = 0.5f),
        contactlessTint = Color(0xFF374151).copy(alpha = 0.7f)
    )

    CardVariant.GLOW -> CardPaletteSpec(
        primaryText = Color.White,
        secondaryText = Color.White.copy(alpha = 0.82f),
        borderColor = Color.White.copy(alpha = 0.24f),
        chipFill = Color.White.copy(alpha = 0.22f),
        chipBorder = Color.White.copy(alpha = 0.45f),
        chipLines = Color.White.copy(alpha = 0.35f),
        contactlessTint = Color.White.copy(alpha = 0.88f),
        isGlassChip = true
    )
}

private fun pastelColorsForIssuer(issuer: CardIssuer): Triple<Color, Color, Color> = when (issuer) {
    CardIssuer.MANDIRI -> Triple(Color(0xFFFEF9C3), Color(0xFFFDE68A), Color.White.copy(alpha = 0.28f))
    CardIssuer.BCA_FLAZZ -> Triple(Color(0xFFCCFBF1), Color(0xFF99F6E4), Color.White.copy(alpha = 0.28f))
    CardIssuer.BNI_TAPCASH -> Triple(Color(0xFFFFEDD5), Color(0xFFFED7AA), Color.White.copy(alpha = 0.28f))
    CardIssuer.BRI_BRIZZI -> Triple(Color(0xFFDBEAFE), Color(0xFFBFDBFE), Color.White.copy(alpha = 0.28f))
    CardIssuer.UNKNOWN -> Triple(Color(0xFFEDE9FE), Color(0xFFDDD6FE), Color.White.copy(alpha = 0.28f))
}

private fun glowColorsForIssuer(issuer: CardIssuer): Triple<Color, Color, Color> = when (issuer) {
    CardIssuer.MANDIRI -> Triple(Color(0xFFFBBF24), Color(0xFFD97706), Color(0xFF1F1608))
    CardIssuer.BRI_BRIZZI -> Triple(Color(0xFF60A5FA), Color(0xFF1D4ED8), Color(0xFF0A142D))
    CardIssuer.BNI_TAPCASH -> Triple(Color(0xFFFB923C), Color(0xFFEA580C), Color(0xFF210E07))
    CardIssuer.BCA_FLAZZ -> Triple(Color(0xFF2DD4BF), Color(0xFF0F766E), Color(0xFF061E1D))
    CardIssuer.UNKNOWN -> Triple(Color(0xFFA78BFA), Color(0xFF6D28D9), Color(0xFF170D2E))
}

private fun CardIssuer.shortTag(): String = when (this) {
    CardIssuer.MANDIRI -> "MANDIRI"
    CardIssuer.BCA_FLAZZ -> "FLAZZ"
    CardIssuer.BNI_TAPCASH -> "TAPCASH"
    CardIssuer.BRI_BRIZZI -> "BRIZZI"
    CardIssuer.UNKNOWN -> "E-MONEY"
}

/**
 * Backward-compatible wrapper for legacy callers until Tasks 4-6 migrate to [CardVisual].
 */
@Composable
fun EmoneyCardVisual(
    card: CardEntity,
    showDetailPill: Boolean,
    showBottomBalance: Boolean,
    onDetailClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tapColors = LocalTapColors.current
    Box(modifier = modifier) {
        CardVisual(
            card = card,
            orientation = if (showBottomBalance) CardOrientation.VERTICAL else CardOrientation.HORIZONTAL,
            modifier = Modifier.fillMaxWidth()
        )
        if (showDetailPill) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 14.dp)
                    .clip(CircleShape)
                    .background(tapColors.bgPrimary.copy(alpha = 0.72f))
                    .clickable(onClick = onDetailClick)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "Detail",
                    color = tapColors.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
