package com.example.e_money_reader.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.e_money_reader.BuildConfig
import com.example.e_money_reader.data.local.CardEntity
import com.example.e_money_reader.data.local.CardIssuer
import com.example.e_money_reader.ui.ScanUiState
import com.example.e_money_reader.ui.components.CardOrientation
import com.example.e_money_reader.ui.components.CardVisual
import com.example.e_money_reader.ui.theme.LocalTapColors
import com.example.e_money_reader.ui.theme.formatRupiah

@Composable
fun ScanNfcScreen(
    scanState: ScanUiState,
    isNfcSupported: Boolean,
    isNfcEnabled: Boolean,
    onRetry: () -> Unit,
    onConfirmSetActive: () -> Unit,
    onKeepCurrentActive: () -> Unit,
    onCancel: () -> Unit,
    onSimulateDebugScan: (CardIssuer) -> Unit,
    modifier: Modifier = Modifier
) {
    val tapColors = LocalTapColors.current
    val context = LocalContext.current

    BackHandler {
        if (scanState is ScanUiState.Success) {
            onKeepCurrentActive()
        } else {
            onCancel()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tapColors.bgPrimary)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Centered Task Flow Header (matching Figma: no back icon button)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = when (scanState) {
                    is ScanUiState.Success -> "Card Detected"
                    is ScanUiState.Error -> "Scan Failed"
                    else -> "Scan NFC Card"
                },
                color = tapColors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        when (scanState) {
            is ScanUiState.Success -> {
                ScanSuccessContent(
                    card = scanState.card,
                    requiresActiveConfirmation = scanState.requiresActiveConfirmation,
                    onConfirmSetActive = onConfirmSetActive,
                    onKeepCurrentActive = onKeepCurrentActive,
                    modifier = Modifier.weight(1f)
                )
            }

            is ScanUiState.Error -> {
                ScanErrorContent(
                    message = scanState.message,
                    onRetry = onRetry,
                    onBackToHome = onCancel,
                    modifier = Modifier.weight(1f)
                )
            }

            else -> {
                ScanWaitingContent(
                    isNfcSupported = isNfcSupported,
                    isNfcEnabled = isNfcEnabled,
                    onOpenNfcSettings = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
                        }
                    },
                    onCancel = onCancel,
                    onSimulateDebugScan = onSimulateDebugScan,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScanWaitingContent(
    isNfcSupported: Boolean,
    isNfcEnabled: Boolean,
    onOpenNfcSettings: () -> Unit,
    onCancel: () -> Unit,
    onSimulateDebugScan: (CardIssuer) -> Unit,
    modifier: Modifier = Modifier
) {
    val tapColors = LocalTapColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "nfcAura")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )
    val progressAnim by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "progressAnim"
    )

    val greenText = if (tapColors.isDark) Color(0xFF4AE176) else Color(0xFF166534)
    val greenDot = if (tapColors.isDark) Color(0xFF22C55E) else Color(0xFF16A34A)
    val cancelBorder = if (tapColors.isDark) Color(0xFF2C2C35) else Color(0xFFD4D7DF)
    val percentInt = (progressAnim * 100f).toInt()

    ScrollableCenteredContent(modifier = modifier) {
        Spacer(modifier = Modifier.weight(1f))

        // 256dp Atmospheric Multi-Color NFC Sensor Centerpiece
        Box(
            modifier = Modifier.size(240.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = glowPulse
                        scaleY = glowPulse
                    }
            ) {
                val w = size.width
                val h = size.height
                val r = size.minDimension * 0.46f

                // Top warm gold glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFEAB308).copy(alpha = if (tapColors.isDark) 0.26f else 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.30f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(w * 0.50f, h * 0.30f)
                )

                // Bottom-left lavender glow
                val lavenderGlow = if (tapColors.isDark) Color(0xFF9188F2) else Color(0xFF5B4FE9)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            lavenderGlow.copy(alpha = if (tapColors.isDark) 0.30f else 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.30f, h * 0.62f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(w * 0.30f, h * 0.62f)
                )

                // Bottom-right teal glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF0F766E).copy(alpha = if (tapColors.isDark) 0.42f else 0.28f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.70f, h * 0.64f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(w * 0.70f, h * 0.64f)
                )

                // Center emerald glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            greenDot.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.50f),
                        radius = size.minDimension * 0.34f
                    ),
                    radius = size.minDimension * 0.34f,
                    center = Offset(w * 0.50f, h * 0.50f)
                )
            }

            // Center translucent disc (96dp) + Crisp Contactless Circle Emblem (52dp)
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(
                        if (tapColors.isDark) Color(0xFF0B0B0E).copy(alpha = 0.26f)
                        else Color(0xFFF4F5F7).copy(alpha = 0.32f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                ContactlessEmblem(
                    color = tapColors.textPrimary,
                    modifier = Modifier.size(52.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Prompt Copy
        Text(
            text = "Hold card against\nphone back",
            color = tapColors.textPrimary,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.3).sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Keep your Mandiri e-Money, BCA Flazz, BNI TapCash, or BRI Brizzi card steady until the read completes.",
            color = tapColors.textSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Status Card / Warning
        when {
            !isNfcSupported -> {
                StatusPill(
                    text = "• NFC hardware unavailable on this device",
                    bg = tapColors.accentRedBg,
                    fg = tapColors.accentRed,
                    border = tapColors.accentRed
                )
            }

            !isNfcEnabled -> {
                StatusPill(
                    text = "• NFC Disabled · Tap to Open Settings",
                    bg = tapColors.accentRedBg,
                    fg = tapColors.accentRed,
                    border = tapColors.accentRed,
                    onClick = onOpenNfcSettings
                )
            }

            else -> {
                val cardShape = RoundedCornerShape(20.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(tapColors.bgSurface)
                        .border(1.dp, tapColors.borderSubtle, cardShape)
                        .padding(17.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header: Antenna Active pill + percentage
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tapColors.accentGreenBg)
                                .border(
                                    width = 1.dp,
                                    color = Color(0xFF22C55E).copy(alpha = 0.40f),
                                    shape = CircleShape
                                )
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(greenDot)
                            )
                            Text(
                                text = "Antenna Active · 13.56 MHz",
                                color = greenText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = "$percentInt%",
                            color = tapColors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // 8dp rounded progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(tapColors.bgElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressAnim)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(greenDot)
                        )
                    }

                    // Footer: Reading status + Step 2 / 3
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Reading stored balance & history...",
                            color = tapColors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Step 2 / 3",
                            color = greenText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.4.sp
                        )
                    }
                }
            }
        }

        if (BuildConfig.DEBUG || !isNfcSupported) {
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Debug Simulator (Emulator):",
                color = tapColors.textSecondary,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    "Mandiri" to CardIssuer.MANDIRI,
                    "BRI Brizzi" to CardIssuer.BRI_BRIZZI,
                    "BCA Flazz" to CardIssuer.BCA_FLAZZ,
                    "TapCash" to CardIssuer.BNI_TAPCASH,
                    "e-money" to CardIssuer.UNKNOWN
                ).forEach { (label, issuer) ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(tapColors.bgElevated)
                            .border(1.dp, tapColors.borderSubtle, CircleShape)
                            .clickable { onSimulateDebugScan(issuer) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "+ $label",
                            color = tapColors.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(16.dp))

        // Bottom Secondary Cancel Button
        OutlinedButton(
            onClick = onCancel,
            shape = CircleShape,
            border = BorderStroke(1.dp, cancelBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = tapColors.bgElevated,
                contentColor = tapColors.textPrimary
            ),
            contentPadding = PaddingValues(vertical = 13.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Cancel",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ScanSuccessContent(
    card: CardEntity,
    requiresActiveConfirmation: Boolean,
    onConfirmSetActive: () -> Unit,
    onKeepCurrentActive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tapColors = LocalTapColors.current
    val displayLabel = card.customLabel.ifBlank { card.issuer.displayName }
    val greenText = if (tapColors.isDark) Color(0xFF4AE176) else Color(0xFF166534)
    val secondaryBorder = if (tapColors.isDark) Color(0xFF2C2C35) else Color(0xFFD4D7DF)

    val ringTransition = rememberInfiniteTransition(label = "successRing")
    val ringRotation by ringTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringRotation"
    )

    val ringLavender = if (tapColors.isDark) Color(0xFF9188F2) else Color(0xFF5B4FE9)
    val ringGold = Color(0xFFEAB308)
    val ringGreen = if (tapColors.isDark) Color(0xFF22C55E) else Color(0xFF16A34A)

    ScrollableCenteredContent(modifier = modifier) {
        Spacer(modifier = Modifier.weight(1f))

        // Multi-color Neon Outline & Outward Glow Success Badge (matching Figma 26:9380)
        Box(
            modifier = Modifier.size(136.dp),
            contentAlignment = Alignment.Center
        ) {
            // Soft 3-color outward glow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val r = size.minDimension * 0.44f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ringGold.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.38f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(w * 0.50f, h * 0.38f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ringLavender.copy(alpha = 0.38f), Color.Transparent),
                        center = Offset(w * 0.38f, h * 0.58f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(w * 0.38f, h * 0.58f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ringGreen.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(w * 0.62f, h * 0.58f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(w * 0.62f, h * 0.58f)
                )
            }

            // Rotating 80dp Multi-color Gradient Outline Ring + Steady 76dp Inner Circle
            Box(
                modifier = Modifier.size(80.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { rotationZ = ringRotation }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ringLavender, ringGold, ringGreen)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(tapColors.bgPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Verified",
                        tint = tapColors.textPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Read successfully",
            color = tapColors.textPrimary,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.3).sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "$displayLabel balance verified",
            color = tapColors.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Masked Card & Balance Pill
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(tapColors.accentGreenBg)
                .border(1.dp, Color(0xFF22C55E).copy(alpha = 0.40f), CircleShape)
                .padding(horizontal = 15.dp, vertical = 7.dp)
        ) {
            Text(
                text = "• ${card.maskedCardNumber} · ${formatRupiah(card.lastBalance)}",
                color = greenText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        CardVisual(
            card = card,
            orientation = CardOrientation.HORIZONTAL,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(24.dp))

        // Footer Verification Actions
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onConfirmSetActive,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tapColors.primaryButtonBg,
                    contentColor = tapColors.primaryButtonText
                ),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Confirm & Set as Active",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (requiresActiveConfirmation) {
                OutlinedButton(
                    onClick = onKeepCurrentActive,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, secondaryBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = tapColors.bgElevated,
                        contentColor = tapColors.textPrimary
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Done (Keep Current Active)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ScanErrorContent(
    message: String,
    onRetry: () -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tapColors = LocalTapColors.current
    val cardShape = RoundedCornerShape(20.dp)
    val secondaryBorder = if (tapColors.isDark) Color(0xFF2C2C35) else Color(0xFFD4D7DF)

    ScrollableCenteredContent(modifier = modifier) {
        Spacer(modifier = Modifier.weight(1f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(tapColors.bgSurface)
                .border(1.dp, tapColors.borderSubtle, cardShape)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(tapColors.accentRedBg)
                    .border(1.5.dp, tapColors.accentRed.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = tapColors.accentRed,
                    modifier = Modifier.size(38.dp)
                )
            }

            Text(
                text = "Card Read Failed",
                color = tapColors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = message,
                color = tapColors.textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(20.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onRetry,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tapColors.primaryButtonBg,
                    contentColor = tapColors.primaryButtonText
                ),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Try Again",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onBackToHome,
                shape = CircleShape,
                border = BorderStroke(1.dp, secondaryBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = tapColors.bgElevated,
                    contentColor = tapColors.textPrimary
                ),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Back to Home",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Crisp contactless ring emblem matching Figma `Scan NFC Card` (circle outline + 3 wave arcs).
 */
@Composable
private fun ContactlessEmblem(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = 3.2.dp.toPx()
        val halfStroke = stroke / 2f
        val diameter = size.minDimension - stroke
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(halfStroke, halfStroke),
            size = Size(diameter, diameter),
            style = Stroke(width = stroke)
        )

        val originX = size.width * 0.28f
        val centerY = size.height * 0.50f
        val waveStroke = 2.8.dp.toPx()
        val radii = listOf(size.width * 0.14f, size.width * 0.25f, size.width * 0.36f)
        radii.forEach { radius ->
            drawArc(
                color = color,
                startAngle = -42f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(originX - radius, centerY - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = waveStroke, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun ScrollableCenteredContent(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

@Composable
private fun StatusPill(
    text: String,
    bg: Color,
    fg: Color,
    border: Color,
    onClick: (() -> Unit)? = null
) {
    val base = Modifier
        .clip(CircleShape)
        .background(bg)
        .border(1.dp, border.copy(alpha = 0.65f), CircleShape)
    val mod = if (onClick != null) base.clickable(onClick = onClick) else base
    Box(modifier = mod.padding(horizontal = 14.dp, vertical = 7.dp)) {
        Text(
            text = text,
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
