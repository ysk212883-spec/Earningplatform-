package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CreditPackage
import com.example.data.DeliveryStatus
import com.example.data.OrderStatus
import com.example.data.PackageTier
import com.example.data.PaymentReceipt
import com.example.data.PurchaseOrder
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.ui.components.ComplianceBanner
import com.example.ui.components.EmeraldPrimaryButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.ReceiptFullscreenDialog
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.SageTextMuted
import com.example.util.ImageReceiptEncoder
import com.example.util.formatIndianNumber
import com.example.util.formatInr
import com.example.util.formatTimestamp

@Composable
fun AdminOrderReviewDialog(
    order: PurchaseOrder,
    isBusy: Boolean,
    loadReceipt: suspend (String) -> Result<PaymentReceipt?>,
    onCopied: (String) -> Unit,
    onDismiss: () -> Unit,
    onApprove: (note: String) -> Unit,
    onReject: (reason: String) -> Unit,
    onUpdateDelivery: (status: DeliveryStatus, note: String) -> Unit
) {
    val context = LocalContext.current
    var receiptBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var receiptLoading by remember { mutableStateOf(true) }
    var receiptError by remember { mutableStateOf<String?>(null) }
    var showZoom by remember { mutableStateOf(false) }

    var bankVerifiedChecked by remember { mutableStateOf(false) }
    var adminNote by remember { mutableStateOf(order.adminNote) }
    var selectedDelivery by remember { mutableStateOf(order.deliveryEnum) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(order.id) {
        receiptLoading = true
        loadReceipt(order.id)
            .onSuccess { rec ->
                receiptBitmap = rec?.imageBase64?.let { ImageReceiptEncoder.decodeToImageBitmap(it) }
                if (receiptBitmap == null) receiptError = "Receipt image not found."
            }
            .onFailure {
                receiptError = it.message ?: "Unable to fetch receipt."
            }
        receiptLoading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Verify Order", style = MaterialTheme.typography.titleLarge, color = GoldBright)
                OrderStatusChip(status = order.statusEnum)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${order.packageTitle}  •  ${formatInr(order.priceInr)}  •  ${formatIndianNumber(order.credits)} CR",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldBright,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Customer: ${order.customerName}\nPhone: +91 ${order.customerPhone}\nEmail: ${order.customerEmail}" +
                        if (order.customerUpiId.isNotBlank()) "\nCustomer UPI: ${order.customerUpiId}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = SageTextMuted
                )
                Text(
                    text = "Submitted: ${formatTimestamp(order.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SageTextMuted
                )

                // Copyable UTR Box
                Surface(
                    color = ObsidianCardHigh,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("UTR (Unique Lock Active)", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                            Text(
                                text = order.utrNumber,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                color = IvoryText
                            )
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("UTR", order.utrNumber))
                                onCopied("UTR copied.")
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy UTR", tint = GoldBright)
                        }
                    }
                }

                // Receipt Viewer
                Surface(
                    color = ObsidianCardHigh,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            receiptLoading -> CircularProgressIndicator(color = GoldAccent, modifier = Modifier.size(28.dp))
                            receiptBitmap != null -> {
                                Image(
                                    bitmap = receiptBitmap!!,
                                    contentDescription = "Customer payment receipt",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showZoom = true }
                                )
                                Surface(
                                    color = ObsidianCard.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .clickable { showZoom = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = GoldBright, modifier = Modifier.size(14.dp))
                                        Text("Zoom", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                                    }
                                }
                            }
                            else -> Text(receiptError ?: "No receipt available.", color = SageTextMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                OutlinedTextField(
                    value = adminNote,
                    onValueChange = { adminNote = it.take(300); validationError = null },
                    label = { Text("Verification Note / Rejection Reason") },
                    minLines = 2,
                    maxLines = 3,
                    colors = earningFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (order.statusEnum == OrderStatus.PENDING) {
                    ComplianceBanner(
                        text = "Never approve based solely on the screenshot. Confirm this UTR in your official bank / UPI merchant statement.",
                        isWarning = true
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { bankVerifiedChecked = !bankVerifiedChecked; validationError = null },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = bankVerifiedChecked,
                            onCheckedChange = { bankVerifiedChecked = it; validationError = null },
                            colors = CheckboxDefaults.colors(
                                checkedColor = EmeraldPrimary,
                                checkmarkColor = OnEmerald,
                                uncheckedColor = SageTextMuted
                            ),
                            modifier = Modifier.testTag("admin_verify_checkbox")
                        )
                        Text(
                            text = "I verified this UTR settlement in official bank/UPI records.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryText
                        )
                    }
                } else {
                    Text("Update Delivery Status", style = MaterialTheme.typography.labelMedium, color = SageTextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            DeliveryStatus.VERIFYING,
                            DeliveryStatus.DELIVERED,
                            DeliveryStatus.REJECTED
                        ).forEach { st ->
                            FilterChip(
                                selected = selectedDelivery == st,
                                onClick = { selectedDelivery = st },
                                label = { Text(st.label.split(" ").first(), style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldContainer,
                                    selectedLabelColor = GoldBright,
                                    containerColor = ObsidianCardHigh,
                                    labelColor = SageTextMuted
                                )
                            )
                        }
                    }
                }

                if (validationError != null) {
                    Text(validationError!!, color = ErrorCoral, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            if (order.statusEnum == OrderStatus.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (adminNote.trim().length < 4) {
                                validationError = "Enter a rejection reason (min 4 chars)."
                            } else {
                                onReject(adminNote.trim())
                            }
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ErrorCoral.copy(alpha = 0.2f),
                            contentColor = ErrorCoral
                        ),
                        border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.6f)),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject")
                    }
                    EmeraldPrimaryButton(
                        text = "Approve",
                        icon = Icons.Rounded.CheckCircle,
                        enabled = !isBusy && bankVerifiedChecked,
                        onClick = { onApprove(adminNote.trim()) },
                        modifier = Modifier.testTag("admin_approve_order_button")
                    )
                }
            } else {
                GoldPrimaryButton(
                    text = "Update Status",
                    enabled = !isBusy,
                    onClick = { onUpdateDelivery(selectedDelivery, adminNote.trim()) }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = SageTextMuted) }
        }
    )

    if (showZoom && receiptBitmap != null) {
        ReceiptFullscreenDialog(
            bitmap = receiptBitmap!!,
            title = "UTR ${order.utrNumber}",
            onDismiss = { showZoom = false }
        )
    }
}

@Composable
fun AdminEditPackageDialog(
    pkg: CreditPackage,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (CreditPackage) -> Unit
) {
    var title by remember { mutableStateOf(pkg.title) }
    var description by remember { mutableStateOf(pkg.description) }
    var price by remember { mutableStateOf(pkg.priceInr.toString()) }
    var credits by remember { mutableStateOf(pkg.credits.toString()) }
    var bonus by remember { mutableStateOf(pkg.bonusCredits.toString()) }
    var tier by remember { mutableStateOf(pkg.tierEnum) }
    var active by remember { mutableStateOf(pkg.active) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text("Edit Package #${pkg.sortOrder}", color = GoldBright, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it.take(60) }, label = { Text("Title") }, singleLine = true, colors = earningFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it.take(240) }, label = { Text("Description") }, minLines = 2, colors = earningFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = price, onValueChange = { price = it.filter { c -> c.isDigit() } }, label = { Text("Price (INR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = earningFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = credits, onValueChange = { credits = it.filter { c -> c.isDigit() } }, label = { Text("Base Credits") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = earningFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bonus, onValueChange = { bonus = it.filter { c -> c.isDigit() } }, label = { Text("Bonus Credits") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = earningFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PackageTier.entries.forEach { t ->
                        FilterChip(
                            selected = tier == t,
                            onClick = { tier = t },
                            label = { Text(t.label.take(4), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Visible in Store", color = IvoryText, style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = active,
                        onCheckedChange = { active = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = OnEmerald, checkedTrackColor = EmeraldPrimary)
                    )
                }
                if (error != null) Text(error!!, color = ErrorCoral, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            EmeraldPrimaryButton(
                text = "Save",
                enabled = !isBusy,
                onClick = {
                    val p = price.toLongOrNull() ?: 0L
                    val c = credits.toLongOrNull() ?: 0L
                    val b = bonus.toLongOrNull() ?: 0L
                    when {
                        title.trim().length < 2 -> error = "Title is too short."
                        description.trim().length < 4 -> error = "Description is too short."
                        p !in 100..500_000 -> error = "Price must be ₹100–₹5,00,000."
                        c < 1 -> error = "Credits must be at least 1."
                        else -> onSave(pkg.copy(title = title.trim(), description = description.trim(), priceInr = p, credits = c, bonusCredits = b, tier = tier.name, active = active))
                    }
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SageTextMuted) } }
    )
}

@Composable
fun AdminTicketReplyDialog(
    ticket: SupportTicket,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (status: TicketStatus, reply: String) -> Unit
) {
    var status by remember { mutableStateOf(ticket.statusEnum) }
    var reply by remember { mutableStateOf(ticket.adminReply) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text("Respond to Ticket", color = GoldBright, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(ticket.subject, style = MaterialTheme.typography.titleSmall, color = IvoryText)
                Text(ticket.message, style = MaterialTheme.typography.bodySmall, color = SageTextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TicketStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it.take(1000) },
                    label = { Text("Admin Reply") },
                    minLines = 3,
                    colors = earningFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            GoldPrimaryButton(text = "Save Reply", enabled = !isBusy, onClick = { onSave(status, reply.trim()) })
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = SageTextMuted) } }
    )
}
