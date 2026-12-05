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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.e_money_reader.data.local.CardEntity
import com.example.e_money_reader.data.local.CardIssuer
import com.example.e_money_reader.data.local.CardVariant
import com.example.e_money_reader.ui.theme.LocalTapColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class CardOrientation {
    HORIZONTAL,
    VERTICAL,
    MINI
}

private const val CARD_ASPECT_HORIZONTAL = 1.586f
private const val CARD_ASPECT_VERTICAL = 1f / 1.586f

@Composable
fun CardVisual(
    card: CardEntity,
    orientation: CardOrientation = CardOrientation.HORIZONTAL,
    modifier: Modifier = Modifier
) {
    val cornerRadius = when (orientation) {
        CardOrientation.MINI -> 7.dp
        CardOrientation.HORIZONTAL -> when (card.cardVariant) {
            CardVariant.PASTEL -> 14.dp
            CardVariant.GLOW -> 16.dp
            CardVariant.DEFAULT -> 20.dp
        }
        CardOrientation.VERTICAL -> 20.dp
    }
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = cardBorderColor(card.issuer, card.cardVariant)

    val sizedModifier = when (orientation) {
        CardOrientation.MINI -> modifier.aspectRatio(CARD_ASPECT_HORIZONTAL)
        CardOrientation.HORIZONTAL -> modifier.aspectRatio(CARD_ASPECT_HORIZONTAL)
        CardOrientation.VERTICAL -> modifier.aspectRatio(CARD_ASPECT_VERTICAL)
    }

    val shadowElevation = if (orientation == CardOrientation.MINI) 1.dp else 8.dp

    Box(
        modifier = sizedModifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.25f),
                spotColor = Color.Black.copy(alpha = 0.30f)
            )
            .clip(shape)
            .border(1.dp, borderColor, shape)
    ) {
        CardVariantBackground(
            issuer = card.issuer,
            variant = card.cardVariant,
            orientation = orientation,
            modifier = Modifier.matchParentSize()
        )

        when (orientation) {
            CardOrientation.MINI -> MiniCardContent(card = card)
            CardOrientation.HORIZONTAL -> HorizontalCardContent(card = card)
            CardOrientation.VERTICAL -> VerticalCardContent(card = card)
        }
    }
}

/**
 * Top-docked partial vertical card used in CardDetailsSheet (matching Figma `Card Details (Vertical)`):
 * flush to the sheet's top edge (flat top, rounded bottom corners only, 236dp x 248dp),
 * with the drag-handle pill overlaid inside the card.
 */
@Composable
fun SheetDockedCardVisual(
    card: CardEntity,
    modifier: Modifier = Modifier
) {
    val variant = card.cardVariant
    val cornerRadius = 20.dp
    val shape = RoundedCornerShape(
        topStart = 0.dp,
        topEnd = 0.dp,
        bottomStart = cornerRadius,
        bottomEnd = cornerRadius
    )
    val borderColor = cardBorderColor(card.issuer, variant)
    val handleColor = if (variant == CardVariant.PASTEL) {
        pastelInkColor(card.issuer).copy(alpha = 0.25f)
    } else {
        Color.White.copy(alpha = 0.35f)
    }
    val numberColor = when (variant) {
        CardVariant.DEFAULT -> Color.White.copy(alpha = 0.80f)
        CardVariant.PASTEL -> pastelInkColor(card.issuer)
        CardVariant.GLOW -> Color.White.copy(alpha = 0.92f)
    }

    Box(
        modifier = modifier
            .size(width = 236.dp, height = 248.dp)
            .clip(shape)
            .drawWithContent {
                drawContent()
                val strokePx = 1.dp.toPx()
                val half = strokePx / 2f
                val r = cornerRadius.toPx()
                val borderPath = Path().apply {
                    moveTo(half, 0f)
                    lineTo(half, size.height - r)
                    arcTo(
                        rect = Rect(
                            left = half,
                            top = size.height - 2f * r + half,
                            right = 2f * r - half,
                            bottom = size.height - half
                        ),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = -90f,
                        forceMoveTo = false
                    )
                    lineTo(size.width - r, size.height - half)
                    arcTo(
                        rect = Rect(
                            left = size.width - 2f * r + half,
                            top = size.height - 2f * r + half,
                            right = size.width - half,
                            bottom = size.height - half
                        ),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = -90f,
                        forceMoveTo = false
                    )
                    lineTo(size.width - half, 0f)
                }
                drawPath(
                    path = borderPath,
                    color = borderColor,
                    style = Stroke(width = strokePx)
                )
            }
    ) {
        CardVariantBackground(
            issuer = card.issuer,
            variant = variant,
            orientation = CardOrientation.VERTICAL,
            modifier = Modifier.matchParentSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 21.dp)
                .padding(top = 14.dp, bottom = 21.dp)
        ) {
            // Top drag handle pill overlaid inside card
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = 32.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(handleColor)
            )

            // Top-right contactless waves icon on Pastel & Glow
            if (variant != CardVariant.DEFAULT) {
                ContactlessWavesIcon(
                    tint = if (variant == CardVariant.PASTEL) {
                        pastelInkColor(card.issuer).copy(alpha = 0.85f)
                    } else {
                        Color.White.copy(alpha = 0.90f)
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                )
            }

            // Middle-left: Brand Logo directly above EMV chip
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(y = (-6).dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.Start
            ) {
                IssuerBrandMark(
                    issuer = card.issuer,
                    variant = variant,
                    logoSize = LogoScale.LARGE
                )
                SmoothEmvChip(
                    variant = variant,
                    width = 36.dp,
                    height = 28.dp,
                    cornerRadius = 7.dp
                )
            }

            // Bottom-left: Last 4 digits
            Text(
                text = card.lastFourDigits(),
                color = numberColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }
    }
}

@Composable
private fun HorizontalCardContent(card: CardEntity) {
    val last4 = card.lastFourDigits()

    when (card.cardVariant) {
        CardVariant.DEFAULT -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 15.dp)
            ) {
                Text(
                    text = last4,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier.align(Alignment.TopEnd)
                )

                SmoothEmvChip(
                    variant = CardVariant.DEFAULT,
                    width = 34.dp,
                    height = 25.dp,
                    modifier = Modifier.align(Alignment.CenterStart)
                )

                IssuerBrandMark(
                    issuer = card.issuer,
                    variant = CardVariant.DEFAULT,
                    logoSize = LogoScale.LARGE,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(start = 18.dp)
                )
            }
        }

        CardVariant.PASTEL -> {
            val inkColor = pastelInkColor(card.issuer)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                ContactlessWavesIcon(
                    tint = inkColor.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                )

                Column(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    IssuerBrandMark(
                        issuer = card.issuer,
                        variant = CardVariant.PASTEL,
                        logoSize = LogoScale.MEDIUM
                    )
                    SmoothEmvChip(
                        variant = CardVariant.PASTEL,
                        width = 32.dp,
                        height = 24.dp
                    )
                }

                Text(
                    text = last4,
                    color = inkColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.align(Alignment.BottomStart)
                )
            }
        }

        CardVariant.GLOW -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IssuerBrandMark(
                        issuer = card.issuer,
                        variant = CardVariant.GLOW,
                        logoSize = LogoScale.MEDIUM
                    )
                    ContactlessWavesIcon(
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                SmoothEmvChip(
                    variant = CardVariant.GLOW,
                    width = 32.dp,
                    height = 24.dp,
                    modifier = Modifier.align(Alignment.CenterStart)
                )

                Text(
                    text = last4,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier.align(Alignment.BottomStart)
                )
            }
        }
    }
}

@Composable
private fun VerticalCardContent(card: CardEntity) {
    val last4 = card.lastFourDigits()
    val variant = card.cardVariant
    val numberColor = when (variant) {
        CardVariant.DEFAULT -> Color.White.copy(alpha = 0.82f)
        CardVariant.PASTEL -> pastelInkColor(card.issuer)
        CardVariant.GLOW -> Color.White.copy(alpha = 0.92f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        if (variant != CardVariant.DEFAULT) {
            ContactlessWavesIcon(
                tint = if (variant == CardVariant.PASTEL) {
                    pastelInkColor(card.issuer).copy(alpha = 0.85f)
                } else {
                    Color.White.copy(alpha = 0.90f)
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(y = (-6).dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
            horizontalAlignment = Alignment.Start
        ) {
            IssuerBrandMark(
                issuer = card.issuer,
                variant = variant,
                logoSize = LogoScale.MEDIUM
            )
            SmoothEmvChip(
                variant = variant,
                width = 34.dp,
                height = 25.dp
            )
        }

        Text(
            text = last4,
            color = numberColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.7.sp,
            modifier = Modifier.align(Alignment.BottomStart)
        )
    }
}

@Composable
private fun MiniCardContent(card: CardEntity) {
    val variant = card.cardVariant
    val textColor = if (variant == CardVariant.PASTEL) {
        pastelInkColor(card.issuer)
    } else {
        Color.White
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SmoothEmvChip(
            variant = variant,
            width = 10.dp,
            height = 7.dp,
            cornerRadius = 2.dp
        )
        Text(
            text = card.issuer.miniLabel(),
            color = textColor,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

private enum class LogoScale { MEDIUM, LARGE }

@Composable
private fun IssuerBrandMark(
    issuer: CardIssuer,
    variant: CardVariant,
    logoSize: LogoScale,
    modifier: Modifier = Modifier
) {
    val isLarge = logoSize == LogoScale.LARGE
    val isPastel = variant == CardVariant.PASTEL
    val isGlow = variant == CardVariant.GLOW

    when (issuer) {
        CardIssuer.MANDIRI -> {
            val textColor = if (isPastel) Color(0xFF0F1463) else Color.White
            val waveColor = if (isPastel) Color(0xFFF59E0B) else Color(0xFFFACC15)
            val fontSize: TextUnit = if (isLarge) 24.sp else 20.sp
            val boxWidth = if (isLarge) 122.dp else 102.dp
            val boxHeight = if (isLarge) 40.dp else 33.dp

            Box(modifier = modifier.size(width = boxWidth, height = boxHeight)) {
                // Iconic Mandiri twin-peak golden wave above "ndırı"
                Canvas(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(
                            width = if (isLarge) 76.dp else 64.dp,
                            height = if (isLarge) 16.dp else 14.dp
                        )
                        .offset(y = 2.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val path = Path().apply {
                        moveTo(w * 0.03f, h * 0.85f)
                        cubicTo(
                            w * 0.16f, h * 0.15f,
                            w * 0.30f, h * 0.12f,
                            w * 0.43f, h * 0.56f
                        )
                        cubicTo(
                            w * 0.55f, h * 0.92f,
                            w * 0.67f, h * 0.08f,
                            w * 0.82f, h * 0.36f
                        )
                        cubicTo(
                            w * 0.90f, h * 0.52f,
                            w * 0.95f, h * 0.42f,
                            w * 0.98f, h * 0.25f
                        )
                    }
                    drawPath(
                        path = path,
                        color = waveColor,
                        style = Stroke(
                            width = (if (isLarge) 4.2.dp else 3.5.dp).toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                Text(
                    text = "mandırı",
                    color = textColor,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomStart)
                )
            }
        }

        CardIssuer.BRI_BRIZZI -> {
            val textColor = if (isPastel) Color(0xFF0F1463) else Color.White
            Text(
                text = "BRIZZI",
                color = textColor,
                fontSize = if (isLarge) 25.sp else 21.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.6.sp,
                maxLines = 1,
                modifier = modifier
            )
        }

        CardIssuer.BNI_TAPCASH -> {
            val streakColor = when {
                isGlow -> Color.White.copy(alpha = 0.92f)
                else -> Color(0xFFF15A22)
            }
            val fontSize = if (isLarge) 22.sp else 19.sp
            val streakWidth = if (isLarge) 32.dp else 26.dp
            val streakHeight = if (isLarge) 22.dp else 18.dp

            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // 3 tapered speed streaks
                Canvas(modifier = Modifier.size(width = streakWidth, height = streakHeight)) {
                    val w = size.width
                    val h = size.height
                    val bars = listOf(
                        Triple(0.00f, 0.20f, 0.96f),
                        Triple(0.18f, 0.50f, 0.90f),
                        Triple(0.36f, 0.80f, 0.84f)
                    )
                    bars.forEach { (startFrac, yFrac, endFrac) ->
                        val topY = h * yFrac
                        val thickness = h * 0.13f
                        val p = Path().apply {
                            moveTo(w * startFrac, topY)
                            lineTo(w * endFrac, topY - thickness * 0.25f)
                            lineTo(w * (endFrac - 0.08f), topY + thickness)
                            lineTo(w * (startFrac + 0.10f), topY + thickness * 0.7f)
                            close()
                        }
                        drawPath(path = p, color = streakColor)
                    }
                }

                if (variant == CardVariant.DEFAULT) {
                    Box {
                        Text(
                            text = "TapCash",
                            color = Color.Black.copy(alpha = 0.45f),
                            fontSize = fontSize,
                            fontWeight = FontWeight.ExtraBold,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = (-0.3).sp,
                            maxLines = 1,
                            modifier = Modifier.offset(x = 1.dp, y = 1.dp)
                        )
                        Text(
                            text = "TapCash",
                            style = TextStyle(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFFFB923C), Color(0xFFF15A22))
                                ),
                                fontSize = fontSize,
                                fontWeight = FontWeight.ExtraBold,
                                fontStyle = FontStyle.Italic,
                                letterSpacing = (-0.3).sp
                            ),
                            maxLines = 1
                        )
                    }
                } else {
                    Text(
                        text = "TapCash",
                        color = if (isPastel) Color(0xFF4A2105) else Color.White,
                        fontSize = fontSize,
                        fontWeight = FontWeight.ExtraBold,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1
                    )
                }
            }
        }

        CardIssuer.BCA_FLAZZ -> {
            val textColor = if (isPastel) Color(0xFF0C4A6E) else Color.White
            val accentColor = when {
                isGlow -> Color.White.copy(alpha = 0.90f)
                isPastel -> Color(0xFF0284C7)
                else -> Color(0xFF38BDF8)
            }
            val fontSize = if (isLarge) 25.sp else 21.sp

            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Flazz",
                    color = textColor,
                    fontSize = fontSize,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1
                )
                // Signature Flazz speed dot/arc accent
                Canvas(
                    modifier = Modifier.size(
                        width = if (isLarge) 14.dp else 12.dp,
                        height = if (isLarge) 18.dp else 15.dp
                    )
                ) {
                    val w = size.width
                    val h = size.height
                    val stroke = (if (isLarge) 2.6.dp else 2.2.dp).toPx()
                    drawArc(
                        color = accentColor,
                        startAngle = -55f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(-w * 0.45f, h * 0.14f),
                        size = Size(w * 1.15f, h * 0.72f),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accentColor.copy(alpha = 0.65f),
                        startAngle = -45f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(-w * 0.15f, h * 0.04f),
                        size = Size(w * 1.10f, h * 0.92f),
                        style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round)
                    )
                }
            }
        }

        CardIssuer.UNKNOWN -> {
            val textColor = if (isPastel) Color(0xFF1E293B) else Color.White
            Text(
                text = "e-money",
                color = textColor,
                fontSize = if (isLarge) 25.sp else 22.sp,
                fontWeight = if (isGlow) FontWeight.ExtraBold else FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                maxLines = 1,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun SmoothEmvChip(
    variant: CardVariant,
    width: Dp,
    height: Dp,
    cornerRadius: Dp = 5.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    val brush = when (variant) {
        CardVariant.DEFAULT -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFFDE047),
                Color(0xFFEAB308),
                Color(0xFFCA8A04)
            )
        )
        CardVariant.PASTEL -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFECEEF2),
                Color(0xFFD1D5DB),
                Color(0xFF9CA3AF)
            )
        )
        CardVariant.GLOW -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.56f),
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.14f)
            )
        )
    }

    val chipModifier = modifier
        .size(width = width, height = height)
        .clip(shape)
        .background(brush)
        .let { base ->
            if (variant == CardVariant.GLOW) {
                base.border(1.dp, Color.White.copy(alpha = 0.45f), shape)
            } else {
                base
            }
        }

    Box(modifier = chipModifier)
}

@Composable
private fun ContactlessWavesIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = 1.6.dp.toPx()
        val originX = size.width * 0.18f
        val centerY = size.height * 0.50f
        val radii = listOf(size.width * 0.26f, size.width * 0.48f, size.width * 0.70f)
        radii.forEach { radius ->
            drawArc(
                color = tint,
                startAngle = -40f,
                sweepAngle = 80f,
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
    orientation: CardOrientation,
    modifier: Modifier = Modifier
) {
    when (variant) {
        CardVariant.DEFAULT -> {
            val (c0, c1, c2, glowColor) = defaultColorsForIssuer(issuer)
            Canvas(modifier = modifier) {
                // Exact angled 3-stop linear gradient matching Figma
                drawRect(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to c0,
                            0.5f to c1,
                            1.0f to c2
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.85f, size.height)
                    )
                )
                // Soft warm specular glow at top-right (85%, 15%)
                val glowCenter = Offset(size.width * 0.85f, size.height * 0.15f)
                val glowRadius = size.maxDimension * 0.78f
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to glowColor,
                            0.55f to Color.Transparent
                        ),
                        center = glowCenter,
                        radius = glowRadius
                    )
                )
            }
        }

        CardVariant.PASTEL -> {
            val (baseColor, rayColor) = pastelColorsForIssuer(issuer)
            Canvas(modifier = modifier) {
                drawRect(color = baseColor)

                // Sunburst focal point around middle-left (22%, 52%) matching Figma
                val center = Offset(size.width * 0.22f, size.height * 0.52f)
                val maxRadius = hypot(size.width, size.height) * 1.15f
                val rayCount = if (orientation == CardOrientation.MINI) 36 else 72
                val stepRad = (2.0 * PI / rayCount).toFloat()
                val rayHalfSweep = stepRad * 0.40f

                for (i in 0 until rayCount) {
                    val startAngle = i * stepRad
                    val endAngle = startAngle + rayHalfSweep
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

                // Clean circular pastel sun disc masking the rays behind the logo & chip
                val discRadius = when (orientation) {
                    CardOrientation.VERTICAL -> size.width * 0.48f
                    CardOrientation.MINI -> size.height * 0.42f
                    CardOrientation.HORIZONTAL -> size.height * 0.48f
                }
                drawCircle(
                    color = baseColor,
                    radius = discRadius,
                    center = center
                )
            }
        }

        CardVariant.GLOW -> {
            val stops = glowStopsForIssuer(issuer)
            Canvas(modifier = modifier) {
                val cx = size.width * 0.50f
                val cy = size.height * 0.54f
                // Elliptical radial gradient matching Figma (dark saturated core -> bright glowing edges)
                val rx = size.width * 0.72f
                val ry = size.height * 0.78f
                drawRect(color = stops.last().second)
                scale(
                    scaleX = 1f,
                    scaleY = if (rx > 0f) ry / rx else 1f,
                    pivot = Offset(cx, cy)
                ) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colorStops = stops,
                            center = Offset(cx, cy),
                            radius = rx.coerceAtLeast(1f)
                        ),
                        topLeft = Offset(-size.width, -size.height),
                        size = Size(size.width * 3f, size.height * 3f)
                    )
                }
            }
        }
    }
}

private data class DefaultCardColors(
    val stop0: Color,
    val stop50: Color,
    val stop100: Color,
    val radialHighlight: Color
)

private fun defaultColorsForIssuer(issuer: CardIssuer): DefaultCardColors = when (issuer) {
    CardIssuer.MANDIRI -> DefaultCardColors(
        stop0 = Color(0xFF0055A5),
        stop50 = Color(0xFF003B78),
        stop100 = Color(0xFF00214A),
        radialHighlight = Color(0xFFFBBF24).copy(alpha = 0.26f)
    )
    CardIssuer.BRI_BRIZZI -> DefaultCardColors(
        stop0 = Color(0xFF0073E6),
        stop50 = Color(0xFF0052B4),
        stop100 = Color(0xFF002F73),
        radialHighlight = Color(0xFFFB923C).copy(alpha = 0.24f)
    )
    CardIssuer.BNI_TAPCASH -> DefaultCardColors(
        stop0 = Color(0xFF008C99),
        stop50 = Color(0xFF00616D),
        stop100 = Color(0xFF003740),
        radialHighlight = Color(0xFFFB923C).copy(alpha = 0.26f)
    )
    CardIssuer.BCA_FLAZZ -> DefaultCardColors(
        stop0 = Color(0xFF0060AF),
        stop50 = Color(0xFF004282),
        stop100 = Color(0xFF00224A),
        radialHighlight = Color(0xFF38BDF8).copy(alpha = 0.30f)
    )
    CardIssuer.UNKNOWN -> DefaultCardColors(
        stop0 = Color(0xFF2E3244),
        stop50 = Color(0xFF1E2130),
        stop100 = Color(0xFF12141E),
        radialHighlight = Color(0xFF94A3B8).copy(alpha = 0.22f)
    )
}

private fun pastelColorsForIssuer(issuer: CardIssuer): Pair<Color, Color> = when (issuer) {
    CardIssuer.MANDIRI -> Color(0xFFFEF3C7) to Color(0xFFFDE494)
    CardIssuer.BRI_BRIZZI -> Color(0xFFEAE8FF) to Color(0xFFDAD5FC)
    CardIssuer.BNI_TAPCASH -> Color(0xFFFFE7C2) to Color(0xFFFAD59D)
    CardIssuer.BCA_FLAZZ -> Color(0xFFDCF8F7) to Color(0xFFBDECEB)
    CardIssuer.UNKNOWN -> Color(0xFFE9EEF4) to Color(0xFFD8E0EA)
}

private fun pastelInkColor(issuer: CardIssuer): Color = when (issuer) {
    CardIssuer.MANDIRI -> Color(0xFF0F1463)
    CardIssuer.BRI_BRIZZI -> Color(0xFF0F1463)
    CardIssuer.BNI_TAPCASH -> Color(0xFF4A2105)
    CardIssuer.BCA_FLAZZ -> Color(0xFF0C4A6E)
    CardIssuer.UNKNOWN -> Color(0xFF1E293B)
}

private fun glowStopsForIssuer(issuer: CardIssuer): Array<Pair<Float, Color>> = when (issuer) {
    CardIssuer.MANDIRI -> arrayOf(
        0.00f to Color(0xFFB45309),
        0.54f to Color(0xFFD97706),
        0.77f to Color(0xFFEBA52A),
        1.00f to Color(0xFFFCD34D)
    )
    CardIssuer.BRI_BRIZZI -> arrayOf(
        0.00f to Color(0xFF0044B8),
        0.28f to Color(0xFF1354D2),
        0.56f to Color(0xFF2563EB),
        0.78f to Color(0xFF5C94F4),
        1.00f to Color(0xFF93C5FD)
    )
    CardIssuer.BNI_TAPCASH -> arrayOf(
        0.00f to Color(0xFFC2410C),
        0.28f to Color(0xFFDE5A11),
        0.56f to Color(0xFFF97316),
        0.78f to Color(0xFFFB9745),
        1.00f to Color(0xFFFDBA74)
    )
    CardIssuer.BCA_FLAZZ -> arrayOf(
        0.00f to Color(0xFF0369A1),
        0.28f to Color(0xFF0284C7),
        0.56f to Color(0xFF06B6D4),
        0.78f to Color(0xFF38BDF8),
        1.00f to Color(0xFFA5F3FC)
    )
    CardIssuer.UNKNOWN -> arrayOf(
        0.00f to Color(0xFF7E00FF),
        0.28f to Color(0xFF8E27EE),
        0.56f to Color(0xFF9D4EDD),
        0.78f to Color(0xFFBB81EE),
        1.00f to Color(0xFFD8B4FE)
    )
}

private fun cardBorderColor(issuer: CardIssuer, variant: CardVariant): Color = when (variant) {
    CardVariant.DEFAULT -> when (issuer) {
        CardIssuer.MANDIRI -> Color(0xFF38BDF8).copy(alpha = 0.35f)
        CardIssuer.BRI_BRIZZI -> Color(0xFF60A5FA).copy(alpha = 0.40f)
        CardIssuer.BNI_TAPCASH -> Color(0xFF2DD4BF).copy(alpha = 0.35f)
        CardIssuer.BCA_FLAZZ -> Color(0xFF22D3EE).copy(alpha = 0.40f)
        CardIssuer.UNKNOWN -> Color(0xFF64748B).copy(alpha = 0.40f)
    }
    CardVariant.PASTEL -> when (issuer) {
        CardIssuer.MANDIRI -> Color(0xFFF3DF9E)
        CardIssuer.BRI_BRIZZI -> Color(0xFFD4D0FA)
        CardIssuer.BNI_TAPCASH -> Color(0xFFF5CE93)
        CardIssuer.BCA_FLAZZ -> Color(0xFF9DE0DE)
        CardIssuer.UNKNOWN -> Color(0xFFCFD8E3)
    }
    CardVariant.GLOW -> Color.White.copy(alpha = 0.25f)
}

private fun CardEntity.lastFourDigits(): String {
    val clean = cardNumber.filter { it.isLetterOrDigit() }
    return when {
        clean.length >= 4 -> clean.takeLast(4)
        clean.isNotEmpty() -> clean
        else -> uid.takeLast(4).uppercase()
    }
}

private fun CardIssuer.miniLabel(): String = when (this) {
    CardIssuer.MANDIRI -> "mandırı"
    CardIssuer.BRI_BRIZZI -> "BRIZZI"
    CardIssuer.BNI_TAPCASH -> "TapCash"
    CardIssuer.BCA_FLAZZ -> "Flazz"
    CardIssuer.UNKNOWN -> "e-money"
}

/**
 * Backward-compatible wrapper retained only if referenced by previews/tests.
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
