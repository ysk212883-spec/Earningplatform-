package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AuditLog
import com.example.data.CreditPackage
import com.example.data.DeliveryStatus
import com.example.data.OrderStatus
import com.example.data.PaymentReceipt
import com.example.data.PurchaseOrder
import com.example.data.SellerConfig
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.data.TransactionRecord
import com.example.data.UserProfile
import com.example.ui.components.DeliveryStatusChip
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.StatTile
import com.example.ui.components.TicketStatusChip
import com.example.ui.components.TierBadge
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.OnGold
import com.example.ui.theme.SageTextMuted
import com.example.ui.theme.StatusApprovedFg
import com.example.ui.theme.StatusPendingFg
import com.example.util.formatIndianNumber
import com.example.util.formatInr
import com.example.util.formatTimestamp

private enum class AdminSection(val label: String) {
    ORDERS("Orders"),
    CUSTOMERS("Customers"),
    PACKAGES("Packages"),
    SUPPORT("Support"),
    CONFIG("UPI Config"),
    LOGS("Audit Logs")
}

@Composable
fun AdminScreen(
    orders: List<PurchaseOrder>,
    customers: List<UserProfile>,
    packages: List<CreditPackage>,
    tickets: List<SupportTicket>,
    transactions: List<TransactionRecord>,
    auditLogs: List<AuditLog>,
    sellerConfig: SellerConfig,
    isBusy: Boolean,
    loadReceipt: suspend (String) -> Result<PaymentReceipt?>,
    onCopied: (String) -> Unit,
    onApproveOrder: (PurchaseOrder, String, () -> Unit) -> Unit,
    onRejectOrder: (PurchaseOrder, String, () -> Unit) -> Unit,
    onUpdateDelivery: (PurchaseOrder, DeliveryStatus, String, () -> Unit) -> Unit,
    onSeedPackages: () -> Unit,
    onSavePackage: (CreditPackage, () -> Unit) -> Unit,
    onSaveSellerConfig: (upiId: String, merchant: String, email: String, hours: String) -> Unit,
    onUpdateTicket: (SupportTicket, TicketStatus, String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var section by remember { mutableStateOf(AdminSection.ORDERS) }
    var reviewingOrder by remember { mutableStateOf<PurchaseOrder?>(null) }
    var editingPackage by remember { mutableStateOf<CreditPackage?>(null) }
    var replyingTicket by remember { mutableStateOf<SupportTicket?>(null) }

    val pendingCount = orders.count { it.statusEnum == OrderStatus.PENDING }
    val approvedRevenue = orders.filter { it.statusEnum == OrderStatus.APPROVED }.sumOf { it.priceInr }
    val openTickets = tickets.count { it.statusEnum != TicketStatus.RESOLVED }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Badge
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(34.dp)
                    )
                    Column {
                        Text(
                            text = "ADMIN COMMAND CENTER",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldBright
                        )
                        Text(
                            text = "Role-verified access • Independent settlement audit active",
                            style = MaterialTheme.typography.bodySmall,
                            color = SageTextMuted
                        )
                    }
                }
            }
        }

        // Overview Metrics
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Pending", "$pendingCount", StatusPendingFg, Icons.Rounded.HourglassTop, Modifier.weight(1f))
                StatTile("Verified ₹", formatInr(approvedRevenue), StatusApprovedFg, Icons.Rounded.CheckCircle, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Customers", "${customers.size}", EmeraldBright, Icons.Rounded.Group, Modifier.weight(1f))
                StatTile("Open Tickets", "$openTickets", GoldBright, Icons.Rounded.SupportAgent, Modifier.weight(1f))
            }
        }

        // Navigation Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdminSection.entries) { item ->
                    FilterChip(
                        selected = section == item,
                        onClick = { section = item },
                        label = { Text(item.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldAccent,
                            selectedLabelColor = OnGold,
                            containerColor = ObsidianCard,
                            labelColor = SageTextMuted
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = section == item,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = GoldAccent
                        ),
                        modifier = Modifier.testTag("admin_section_${item.name.lowercase()}")
                    )
                }
            }
        }

        when (section) {
            AdminSection.ORDERS -> {
                if (orders.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "No purchase orders yet",
                            subtitle = "Submitted customer orders with receipt screenshots and UTR locks appear here."
                        )
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        AdminOrderCard(order = order, onClick = { reviewingOrder = order })
                    }
                }
            }

            AdminSection.CUSTOMERS -> {
                if (customers.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Group,
                            title = "No registered customers",
                            subtitle = "Verified customer accounts will populate this directory."
                        )
                    }
                } else {
                    items(customers, key = { it.id }) { customer ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(customer.displayName, style = MaterialTheme.typography.titleSmall, color = IvoryText)
                                    Text(customer.email, style = MaterialTheme.typography.bodySmall, color = SageTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = if (customer.phoneNumber.isNotBlank()) "+91 ${customer.phoneNumber}" else "Mobile not added",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldBright
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${formatIndianNumber(customer.creditsBalance)} CR",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = GoldBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(customer.role.uppercase(), style = MaterialTheme.typography.labelSmall, color = SageTextMuted)
                                }
                            }
                        }
                    }
                }
            }

            AdminSection.PACKAGES -> {
                item {
                    OutlinedButton(
                        onClick = onSeedPackages,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("seed_packages_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Publish / Reset 10 Default Packages", color = EmeraldBright)
                    }
                }
                items(packages.sortedBy { it.sortOrder }, key = { it.id }) { pkg ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (pkg.active) ObsidianBorder else GoldAccent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(pkg.title, style = MaterialTheme.typography.titleSmall, color = IvoryText)
                                    TierBadge(pkg.tierEnum)
                                }
                                Text(
                                    text = "${formatInr(pkg.priceInr)}  •  ${formatIndianNumber(pkg.totalCredits)} CR" + if (!pkg.active) " (Hidden)" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldBright
                                )
                            }
                            IconButton(onClick = { editingPackage = pkg }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit package", tint = EmeraldBright)
                            }
                        }
                    }
                }
            }

            AdminSection.SUPPORT -> {
                if (tickets.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.SupportAgent,
                            title = "No support tickets",
                            subtitle = "Customer inquiries will appear here for response."
                        )
                    }
                } else {
                    items(tickets, key = { it.id }) { ticket ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { replyingTicket = ticket },
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(ticket.subject, style = MaterialTheme.typography.titleSmall, color = IvoryText, modifier = Modifier.weight(1f))
                                    TicketStatusChip(ticket.statusEnum)
                                }
                                Text("${ticket.customerName}  •  ${ticket.message}", style = MaterialTheme.typography.bodySmall, color = SageTextMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(formatTimestamp(ticket.createdAt), style = MaterialTheme.typography.labelSmall, color = SageTextMuted)
                            }
                        }
                    }
                }
            }

            AdminSection.CONFIG -> {
                item {
                    SellerConfigCard(
                        config = sellerConfig,
                        isBusy = isBusy,
                        onSave = onSaveSellerConfig
                    )
                }
            }

            AdminSection.LOGS -> {
                item {
                    Text(
                        text = "Verified Credit Ledger (${transactions.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldBright
                    )
                }
                if (transactions.isEmpty()) {
                    item {
                        Text(
                            text = "No approved ledger transactions yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SageTextMuted
                        )
                    }
                } else {
                    items(transactions, key = { "tx_${it.id}" }) { tx ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${tx.type}  •  +${formatIndianNumber(tx.creditsDelta)} CR",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = EmeraldBright
                                    )
                                    Text(
                                        text = "UTR: ${tx.utrNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IvoryText
                                    )
                                    Text(formatTimestamp(tx.createdAt), style = MaterialTheme.typography.labelSmall, color = SageTextMuted)
                                }
                                Text(
                                    text = formatInr(tx.amountInr),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Immutable Audit Trail (${auditLogs.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldBright
                    )
                }
                if (auditLogs.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.History,
                            title = "No audit entries yet",
                            subtitle = "Every order, approval, rejection, and config edit is immutably logged here."
                        )
                    }
                } else {
                    items(auditLogs, key = { it.id }) { log ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = log.action.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = if (log.actorRole == "admin") GoldBright else EmeraldBright
                                    )
                                    Text(log.actorRole, style = MaterialTheme.typography.labelSmall, color = SageTextMuted)
                                }
                                Text(log.summary, style = MaterialTheme.typography.bodySmall, color = IvoryText)
                                Text(formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = SageTextMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    reviewingOrder?.let { order ->
        AdminOrderReviewDialog(
            order = order,
            isBusy = isBusy,
            loadReceipt = loadReceipt,
            onCopied = onCopied,
            onDismiss = { reviewingOrder = null },
            onApprove = { note -> onApproveOrder(order, note) { reviewingOrder = null } },
            onReject = { reason -> onRejectOrder(order, reason) { reviewingOrder = null } },
            onUpdateDelivery = { status, note -> onUpdateDelivery(order, status, note) { reviewingOrder = null } }
        )
    }

    editingPackage?.let { pkg ->
        AdminEditPackageDialog(
            pkg = pkg,
            isBusy = isBusy,
            onDismiss = { editingPackage = null },
            onSave = { updated -> onSavePackage(updated) { editingPackage = null } }
        )
    }

    replyingTicket?.let { ticket ->
        AdminTicketReplyDialog(
            ticket = ticket,
            isBusy = isBusy,
            onDismiss = { replyingTicket = null },
            onSave = { status, reply -> onUpdateTicket(ticket, status, reply) { replyingTicket = null } }
        )
    }
}

@Composable
private fun AdminOrderCard(order: PurchaseOrder, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (order.statusEnum == OrderStatus.PENDING) GoldAccent.copy(alpha = 0.55f) else ObsidianBorder
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${order.customerName}  •  ${order.packageTitle}", style = MaterialTheme.typography.titleSmall, color = IvoryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("+91 ${order.customerPhone}", style = MaterialTheme.typography.labelSmall, color = SageTextMuted)
                }
                OrderStatusChip(order.statusEnum)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${formatInr(order.priceInr)} (${formatIndianNumber(order.credits)} CR)", style = MaterialTheme.typography.titleSmall, color = GoldBright, fontWeight = FontWeight.Bold)
                DeliveryStatusChip(order.deliveryEnum)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianCardHigh, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "UTR: ${order.utrNumber}  •  Tap to inspect receipt & verify",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = EmeraldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SellerConfigCard(
    config: SellerConfig,
    isBusy: Boolean,
    onSave: (upiId: String, merchant: String, email: String, hours: String) -> Unit
) {
    var upiId by remember(config.upiId) { mutableStateOf(config.upiId) }
    var merchant by remember(config.merchantName) { mutableStateOf(config.merchantName) }
    var email by remember(config.supportEmail) { mutableStateOf(config.supportEmail) }
    var hours by remember(config.supportHours) { mutableStateOf(config.supportHours) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ObsidianCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = GoldBright)
                Text("Official Seller UPI & Support Settings", style = MaterialTheme.typography.titleMedium, color = IvoryText)
            }
            OutlinedTextField(value = upiId, onValueChange = { upiId = it.take(80) }, label = { Text("Official UPI ID") }, singleLine = true, colors = earningFieldColors(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = merchant, onValueChange = { merchant = it.take(80) }, label = { Text("Merchant Display Name") }, singleLine = true, colors = earningFieldColors(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it.take(120) }, label = { Text("Support Email") }, singleLine = true, colors = earningFieldColors(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = hours, onValueChange = { hours = it.take(120) }, label = { Text("Support Hours") }, singleLine = true, colors = earningFieldColors(), modifier = Modifier.fillMaxWidth())
            GoldPrimaryButton(
                text = "Save Official UPI Config",
                enabled = !isBusy,
                onClick = { onSave(upiId, merchant, email, hours) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_seller_config_button")
            )
        }
    }
}
