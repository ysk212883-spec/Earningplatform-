package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.DeliveryStatus
import com.example.data.OrderStatus
import com.example.data.PackageTier
import com.example.data.TicketStatus
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldBurnished
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.OnGold
import com.example.ui.theme.SageTextMuted
import com.example.ui.theme.StatusApprovedBg
import com.example.ui.theme.StatusApprovedFg
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StatusRejectedBg
import com.example.ui.theme.StatusRejectedFg
import com.example.ui.theme.StatusVerifyingBg
import com.example.ui.theme.StatusVerifyingFg
import com.example.util.QrCodeGenerator

@Composable
fun TierBadge(tier: PackageTier, modifier: Modifier = Modifier) {
    val (bg, border, fg) = when (tier) {
        PackageTier.STANDARD -> Triple(ObsidianCardHigh, ObsidianBorder, SageTextMuted)
        PackageTier.PRO -> Triple(EmeraldContainer, EmeraldPrimary.copy(alpha = 0.5f), EmeraldBright)
        PackageTier.VIP -> Triple(GoldContainer, GoldAccent.copy(alpha = 0.6f), GoldBright)
        PackageTier.SOVEREIGN -> Triple(GoldContainer, GoldBright, GoldBright)
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = tier.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OrderStatusChip(status: OrderStatus, modifier: Modifier = Modifier) {
    val (bg, fg, icon) = when (status) {
        OrderStatus.PENDING -> Triple(StatusPendingBg, StatusPendingFg, Icons.Rounded.HourglassTop)
        OrderStatus.APPROVED -> Triple(StatusApprovedBg, StatusApprovedFg, Icons.Rounded.CheckCircle)
        OrderStatus.REJECTED -> Triple(StatusRejectedBg, StatusRejectedFg, Icons.Rounded.WarningAmber)
    }
    StatusPill(label = status.label, bg = bg, fg = fg, icon = icon, modifier = modifier)
}

@Composable
fun DeliveryStatusChip(status: DeliveryStatus, modifier: Modifier = Modifier) {
    val (bg, fg, icon) = when (status) {
        DeliveryStatus.AWAITING_VERIFICATION -> Triple(StatusPendingBg, StatusPendingFg, Icons.Rounded.HourglassTop)
        DeliveryStatus.VERIFYING -> Triple(StatusVerifyingBg, StatusVerifyingFg, Icons.Rounded.Shield)
        DeliveryStatus.DELIVERED -> Triple(StatusApprovedBg, StatusApprovedFg, Icons.Rounded.VerifiedUser)
        DeliveryStatus.REJECTED -> Triple(StatusRejectedBg, StatusRejectedFg, Icons.Rounded.WarningAmber)
    }
    StatusPill(label = status.label, bg = bg, fg = fg, icon = icon, modifier = modifier)
}

@Composable
fun TicketStatusChip(status: TicketStatus, modifier: Modifier = Modifier) {
    val (bg, fg, icon) = when (status) {
        TicketStatus.OPEN -> Triple(StatusPendingBg, StatusPendingFg, Icons.Rounded.HourglassTop)
        TicketStatus.IN_PROGRESS -> Triple(StatusVerifyingBg, StatusVerifyingFg, Icons.Rounded.Shield)
        TicketStatus.RESOLVED -> Triple(StatusApprovedBg, StatusApprovedFg, Icons.Rounded.CheckCircle)
    }
    StatusPill(label = status.label, bg = bg, fg = fg, icon = icon, modifier = modifier)
}

@Composable
private fun StatusPill(
    label: String,
    bg: Color,
    fg: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ComplianceBanner(
    text: String,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false
) {
    val border = if (isWarning) GoldAccent.copy(alpha = 0.55f) else EmeraldPrimary.copy(alpha = 0.35f)
    val bg = if (isWarning) GoldContainer.copy(alpha = 0.72f) else EmeraldContainer.copy(alpha = 0.55f)
    val iconColor = if (isWarning) GoldBright else EmeraldBright
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = bg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isWarning) Icons.Rounded.WarningAmber else Icons.Rounded.Shield,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = IvoryText.copy(alpha = 0.92f)
            )
        }
    }
}

@Composable
fun GoldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = OnGold,
            disabledContainerColor = ObsidianCardHigh,
            disabledContentColor = SageTextMuted
        ),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun EmeraldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldPrimary,
            contentColor = OnEmerald,
            disabledContainerColor = ObsidianCardHigh,
            disabledContentColor = SageTextMuted
        ),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = SageTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun UpiQrCodeCard(
    upiPayload: String,
    merchantName: String,
    modifier: Modifier = Modifier,
    qrSize: Dp = 216.dp
) {
    val matrix = remember(upiPayload) { QrCodeGenerator.encode(upiPayload) }
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(
            width = 1.5.dp,
            brush = Brush.linearGradient(listOf(GoldAccent, EmeraldPrimary, GoldBurnished))
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(qrSize)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(12.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val moduleCount = matrix.size
                    val cellW = size.width / moduleCount.toFloat()
                    val cellH = size.height / moduleCount.toFloat()
                    for (r in 0 until moduleCount) {
                        for (c in 0 until moduleCount) {
                            if (matrix[r][c]) {
                                drawRect(
                                    color = Color(0xFF04140D),
                                    topLeft = Offset(c * cellW, r * cellH),
                                    size = Size(cellW + 0.5f, cellH + 0.5f)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = merchantName,
                style = MaterialTheme.typography.titleSmall,
                color = GoldBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Scan with GPay, PhonePe, Paytm, or BHIM",
                style = MaterialTheme.typography.bodySmall,
                color = SageTextMuted
            )
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ObsidianCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(EmeraldContainer)
                    .border(1.dp, EmeraldPrimary.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EmeraldBright,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = IvoryText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SageTextMuted
            )
        }
    }
}

@Composable
fun ReceiptFullscreenDialog(
    bitmap: ImageBitmap,
    title: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_receipt_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close receipt preview",
                            tint = IvoryText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Image(
                    bitmap = bitmap,
                    contentDescription = "Uploaded payment receipt screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.72f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black)
                )
            }
        }
    }
}
