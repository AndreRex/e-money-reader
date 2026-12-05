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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Nfc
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tapColors.bgSurface)
                    .border(1.dp, tapColors.borderSubtle, CircleShape)
                    .clickable(
                        onClick = {
                            if (scanState is ScanUiState.Success) {
                                onKeepCurrentActive()
                            } else {
                                onCancel()
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = tapColors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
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
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.size(38.dp))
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
    val infiniteTransition = rememberInfiniteTransition(label = "nfcPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val sweepFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sweepFraction"
    )

    ScrollableCenteredContent(modifier = modifier) {
        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(184.dp)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            tapColors.accentGreen.copy(alpha = 0.22f),
                            tapColors.accentGreen.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
                .border(1.dp, tapColors.accentGreen.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(126.dp)
                    .clip(CircleShape)
                    .background(tapColors.accentGreen.copy(alpha = 0.16f))
                    .border(1.5.dp, tapColors.accentGreen.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(tapColors.accentGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Nfc,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.size(24.dp))

        Text(
            text = "Hold card against phone back",
            color = tapColors.textPrimary,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.size(8.dp))

        Text(
            text = "Keep your Mandiri e-Money, BCA Flazz, BNI TapCash, or BRI Brizzi card steady until the read completes.",
            color = tapColors.textSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.size(22.dp))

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
                val cardShape = RoundedCornerShape(18.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(tapColors.bgSurface)
                        .border(1.dp, tapColors.borderSubtle, cardShape)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "• Antenna Active · 13.56 MHz",
                            color = tapColors.accentGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Step 1 of 2",
                            color = tapColors.textMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(tapColors.bgElevated)
                    ) {
                        val indicatorWidth = maxWidth * 0.36f
                        val travel = maxWidth - indicatorWidth
                        Box(
                            modifier = Modifier
                                .offset(x = travel * sweepFraction)
                                .width(indicatorWidth)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(tapColors.accentGreen)
                        )
                    }

                    Text(
                        text = "Ready for ISO-DEP contactless tap",
                        color = tapColors.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (BuildConfig.DEBUG || !isNfcSupported) {
            Spacer(modifier = Modifier.size(20.dp))
            Text(
                text = "Debug Simulator (Emulator):",
                color = tapColors.textSecondary,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.size(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Mandiri" to CardIssuer.MANDIRI,
                    "BCA Flazz" to CardIssuer.BCA_FLAZZ,
                    "TapCash" to CardIssuer.BNI_TAPCASH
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
        Spacer(modifier = Modifier.size(16.dp))

        OutlinedButton(
            onClick = onCancel,
            shape = CircleShape,
            border = BorderStroke(1.dp, tapColors.borderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = tapColors.bgSurface,
                contentColor = tapColors.textPrimary
            ),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Cancel",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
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

    ScrollableCenteredContent(modifier = modifier) {
        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(tapColors.accentGreen.copy(alpha = 0.12f))
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(tapColors.accentGreen, tapColors.accentLavender)
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(tapColors.accentGreen),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Spacer(modifier = Modifier.size(18.dp))

        Text(
            text = "Read successfully",
            color = tapColors.textPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.size(6.dp))

        Text(
            text = "$displayLabel balance verified",
            color = tapColors.textSecondary,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.size(12.dp))

        StatusPill(
            text = "• ${card.maskedCardNumber} · ${formatRupiah(card.lastBalance)}",
            bg = tapColors.accentGreenBg,
            fg = tapColors.accentGreen,
            border = tapColors.accentGreen
        )

        Spacer(modifier = Modifier.size(20.dp))

        CardVisual(
            card = card,
            orientation = CardOrientation.HORIZONTAL,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.size(20.dp))

        if (requiresActiveConfirmation) {
            Button(
                onClick = onConfirmSetActive,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tapColors.primaryButtonBg,
                    contentColor = tapColors.primaryButtonText
                ),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Confirm & Set as Active",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.size(10.dp))

            OutlinedButton(
                onClick = onKeepCurrentActive,
                shape = CircleShape,
                border = BorderStroke(1.dp, tapColors.borderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = tapColors.bgSurface,
                    contentColor = tapColors.textPrimary
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Done (Keep Current Active)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Button(
                onClick = onConfirmSetActive,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tapColors.primaryButtonBg,
                    contentColor = tapColors.primaryButtonText
                ),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Confirm & Set as Active",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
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
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(tapColors.accentRedBg)
                    .border(1.5.dp, tapColors.accentRed.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = tapColors.accentRed,
                    modifier = Modifier.size(40.dp)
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
        Spacer(modifier = Modifier.size(20.dp))

        Button(
            onClick = onRetry,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = tapColors.primaryButtonBg,
                contentColor = tapColors.primaryButtonText
            ),
            contentPadding = PaddingValues(vertical = 15.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Try Again",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.size(10.dp))

        OutlinedButton(
            onClick = onBackToHome,
            shape = CircleShape,
            border = BorderStroke(1.dp, tapColors.borderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = tapColors.bgSurface,
                contentColor = tapColors.textPrimary
            ),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Back to Home",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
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
