package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.OrderStatus
import com.example.data.PurchaseOrder
import com.example.data.SellerConfig
import com.example.data.SupportTicket
import com.example.data.TransactionRecord
import com.example.data.UserProfile
import com.example.ui.components.DeliveryStatusChip
import com.example.ui.components.EmeraldPrimaryButton
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.StatTile
import com.example.ui.components.TicketStatusChip
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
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
import com.example.ui.theme.StatusApprovedFg
import com.example.ui.theme.StatusPendingFg
import com.example.ui.theme.StatusRejectedFg
import com.example.util.formatCredits
import com.example.util.formatIndianNumber
import com.example.util.formatInr
import com.example.util.formatTimestamp
import com.example.util.isValidIndianPhone
import com.example.util.isValidOptionalUpi
import com.example.util.maskPhone

private enum class OrderFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected")
}

private enum class DashboardTab(val label: String) {
    ORDERS("Orders"),
    LEDGER("Credits Ledger"),
    SUPPORT("Support")
}

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    userEmail: String,
    orders: List<PurchaseOrder>,
    transactions: List<TransactionRecord>,
    tickets: List<SupportTicket>,
    sellerConfig: SellerConfig,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSaveProfile: (name: String, phone: String, gamerTag: String, upiId: String, onDone: () -> Unit) -> Unit,
    onSubmitTicket: (subject: String, message: String, orderId: String, onDone: () -> Unit) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(DashboardTab.ORDERS) }
    var orderFilter by remember { mutableStateOf(OrderFilter.ALL) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showNewTicket by remember { mutableStateOf(false) }

    val pendingOrders = orders.filter { it.statusEnum == OrderStatus.PENDING }
    val approvedOrders = orders.filter { it.statusEnum == OrderStatus.APPROVED }
    val rejectedOrders = orders.filter { it.statusEnum == OrderStatus.REJECTED }

    val filteredOrders = when (orderFilter) {
        OrderFilter.ALL -> orders
        OrderFilter.PENDING -> pendingOrders
        OrderFilter.APPROVED -> approvedOrders
        OrderFilter.REJECTED -> rejectedOrders
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Card
        item {
            ProfileHeaderCard(
                profile = profile,
                fallbackEmail = userEmail,
                isAdmin = isAdmin,
                onEditProfile = { showEditProfile = true },
                onSignOut = onSignOut
            )
        }

        // Balance Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = ObsidianCard,
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(listOf(GoldAccent, EmeraldPrimary))
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(EmeraldContainer.copy(alpha = 0.6f), GoldContainer.copy(alpha = 0.45f))
                            )
                        )
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "AVAILABLE GAMING CREDITS",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldBright
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatCredits(profile?.creditsBalance ?: 0L),
                            style = MaterialTheme.typography.displayMedium,
                            color = GoldBright
                        )
                        Text(
                            text = "Credited only after bank settlement check",
                            style = MaterialTheme.typography.bodySmall,
                            color = SageTextMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(GoldContainer)
                            .border(1.dp, GoldAccent.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }

        // Status Metric Tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    label = "Pending",
                    value = pendingOrders.size.toString(),
                    accent = StatusPendingFg,
                    icon = Icons.Rounded.HourglassTop,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            activeTab = DashboardTab.ORDERS
                            orderFilter = OrderFilter.PENDING
                        }
                )
                StatTile(
                    label = "Approved",
                    value = approvedOrders.size.toString(),
                    accent = StatusApprovedFg,
                    icon = Icons.Rounded.CheckCircle,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            activeTab = DashboardTab.ORDERS
                            orderFilter = OrderFilter.APPROVED
                        }
                )
                StatTile(
                    label = "Rejected",
                    value = rejectedOrders.size.toString(),
                    accent = StatusRejectedFg,
                    icon = Icons.Rounded.WarningAmber,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            activeTab = DashboardTab.ORDERS
                            orderFilter = OrderFilter.REJECTED
                        }
                )
            }
        }

        // Section Switcher
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DashboardTab.entries) { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                text = when (tab) {
                                    DashboardTab.ORDERS -> "Orders (${orders.size})"
                                    DashboardTab.LEDGER -> "Ledger (${transactions.size})"
                                    DashboardTab.SUPPORT -> "Support (${tickets.size})"
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = OnEmerald,
                            containerColor = ObsidianCard,
                            labelColor = SageTextMuted
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = activeTab == tab,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = EmeraldPrimary
                        ),
                        modifier = Modifier.testTag("dashboard_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (activeTab) {
            DashboardTab.ORDERS -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(OrderFilter.entries) { filter ->
                            FilterChip(
                                selected = orderFilter == filter,
                                onClick = { orderFilter = filter },
                                label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldContainer,
                                    selectedLabelColor = GoldBright,
                                    containerColor = ObsidianCard,
                                    labelColor = SageTextMuted
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = orderFilter == filter,
                                    borderColor = ObsidianBorder,
                                    selectedBorderColor = GoldAccent
                                )
                            )
                        }
                    }
                }

                if (filteredOrders.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "No ${orderFilter.label.lowercase()} orders",
                            subtitle = "Select a gaming credit pack from the Store to submit a verified UPI order."
                        )
                    }
                } else {
                    items(filteredOrders, key = { it.id }) { order ->
                        CustomerOrderCard(order = order)
                    }
                }
            }

            DashboardTab.LEDGER -> {
                if (transactions.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "No verified credit entries yet",
                            subtitle = "Approved orders appear here as immutable credit ledger records."
                        )
                    }
                } else {
                    items(transactions, key = { it.id }) { tx ->
                        TransactionCard(tx = tx)
                    }
                }
            }

            DashboardTab.SUPPORT -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = ObsidianCard,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SupportAgent,
                                    contentDescription = null,
                                    tint = EmeraldBright
                                )
                                Column {
                                    Text(
                                        text = "Customer Support",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IvoryText
                                    )
                                    Text(
                                        text = "${sellerConfig.supportEmail} • ${sellerConfig.supportHours}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SageTextMuted
                                    )
                                }
                            }
                            GoldPrimaryButton(
                                text = "Raise Support Ticket",
                                icon = Icons.Rounded.SupportAgent,
                                onClick = { showNewTicket = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("new_support_ticket_button")
                            )
                        }
                    }
                }

                if (tickets.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.SupportAgent,
                            title = "No support requests",
                            subtitle = "Need help with a UTR verification or order? Raise a ticket above."
                        )
                    }
                } else {
                    items(tickets, key = { it.id }) { ticket ->
                        SupportTicketCard(ticket = ticket)
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        EditProfileDialog(
            profile = profile,
            isBusy = isBusy,
            onDismiss = { showEditProfile = false },
            onSave = { name, phone, gamerTag, upi ->
                onSaveProfile(name, phone, gamerTag, upi) {
                    showEditProfile = false
                }
            }
        )
    }

    if (showNewTicket) {
        NewTicketDialog(
            orders = orders,
            isBusy = isBusy,
            onDismiss = { showNewTicket = false },
            onSubmit = { subject, message, orderId ->
                onSubmitTicket(subject, message, orderId) {
                    showNewTicket = false
                }
            }
        )
    }
}

@Composable
private fun ProfileHeaderCard(
    profile: UserProfile?,
    fallbackEmail: String,
    isAdmin: Boolean,
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit
) {
    val displayName = profile?.displayName?.ifBlank { null } ?: "Player"
    val initial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "P"
    val phoneText = maskPhone(profile?.phoneNumber.orEmpty())

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(EmeraldPrimary, GoldAccent))
                        )
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(ObsidianCardHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldBright
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isAdmin) {
                            Surface(
                                color = GoldContainer,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, GoldAccent)
                            ) {
                                Text(
                                    text = "ADMIN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldBright,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = profile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = SageTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Mobile: $phoneText" +
                            if (!profile?.gamerTag.isNullOrBlank()) "  •  ID: ${profile?.gamerTag}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (profile?.phoneNumber.isNullOrBlank()) GoldBright else EmeraldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onEditProfile,
                    modifier = Modifier.testTag("edit_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit profile",
                        tint = EmeraldBright
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onEditProfile,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Profile & Mobile", color = EmeraldBright, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("logout_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign out",
                        tint = ErrorCoral,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerOrderCard(order: PurchaseOrder) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.packageTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatTimestamp(order.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = SageTextMuted
                    )
                }
                OrderStatusChip(status = order.statusEnum)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${formatInr(order.priceInr)}  •  ${formatIndianNumber(order.credits)} CR",
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldBright,
                    fontWeight = FontWeight.Bold
                )
                DeliveryStatusChip(status = order.deliveryEnum)
            }

            Surface(
                color = ObsidianCardHigh,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "UTR", style = MaterialTheme.typography.labelSmall, color = SageTextMuted)
                    Text(
                        text = order.utrNumber,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = EmeraldBright
                    )
                }
            }

            if (order.adminNote.isNotBlank()) {
                Text(
                    text = "Admin Note: ${order.adminNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SageTextMuted
                )
            }
        }
    }
}

@Composable
private fun TransactionCard(tx: TransactionRecord) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ObsidianCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (tx.creditsDelta >= 0) "+${formatIndianNumber(tx.creditsDelta)} Gaming Credits"
                    else "${formatIndianNumber(tx.creditsDelta)} Gaming Credits",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldBright,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "UTR: ${tx.utrNumber}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = SageTextMuted
                )
                Text(
                    text = formatTimestamp(tx.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = SageTextMuted
                )
            }
            Text(
                text = formatInr(tx.amountInr),
                style = MaterialTheme.typography.titleMedium,
                color = GoldBright
            )
        }
    }
}

@Composable
private fun SupportTicketCard(ticket: SupportTicket) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ticket.subject,
                    style = MaterialTheme.typography.titleSmall,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                TicketStatusChip(status = ticket.statusEnum)
            }
            Text(
                text = ticket.message,
                style = MaterialTheme.typography.bodySmall,
                color = SageTextMuted
            )
            if (ticket.adminReply.isNotBlank()) {
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Support Reply: ${ticket.adminReply}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldBright,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            Text(
                text = formatTimestamp(ticket.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = SageTextMuted
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, gamerTag: String, upi: String) -> Unit
) {
    var name by remember { mutableStateOf(profile?.displayName.orEmpty()) }
    var phone by remember { mutableStateOf(profile?.phoneNumber.orEmpty()) }
    var gamerTag by remember { mutableStateOf(profile?.gamerTag.orEmpty()) }
    var upi by remember { mutableStateOf(profile?.defaultUpiId.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text("Customer Profile", color = GoldBright, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80); error = null },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    colors = earningFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10); error = null },
                    label = { Text("Indian Mobile Number") },
                    prefix = { Text("+91 ", color = EmeraldBright) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = earningFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("profile_phone_input")
                )
                OutlinedTextField(
                    value = gamerTag,
                    onValueChange = { gamerTag = it.take(40); error = null },
                    label = { Text("Gamer Tag / Player ID") },
                    singleLine = true,
                    colors = earningFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = upi,
                    onValueChange = { upi = it.take(80); error = null },
                    label = { Text("Default UPI ID (Optional)") },
                    singleLine = true,
                    colors = earningFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(text = error!!, color = ErrorCoral, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            EmeraldPrimaryButton(
                text = "Save",
                enabled = !isBusy,
                onClick = {
                    when {
                        name.trim().isEmpty() -> error = "Enter your full name."
                        phone.isNotEmpty() && !isValidIndianPhone(phone) -> error = "Enter a valid 10-digit Indian number (starts with 6–9)."
                        !isValidOptionalUpi(upi) -> error = "Enter a valid UPI ID (e.g. name@bank)."
                        else -> onSave(name.trim(), phone.trim(), gamerTag.trim(), upi.trim())
                    }
                },
                modifier = Modifier.testTag("save_profile_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SageTextMuted)
            }
        }
    )
}

@Composable
private fun NewTicketDialog(
    orders: List<PurchaseOrder>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (subject: String, message: String, orderId: String) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var orderId by remember { mutableStateOf(orders.firstOrNull()?.id.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = { Text("Raise Support Ticket", color = GoldBright, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(100); error = null },
                    label = { Text("Subject *") },
                    placeholder = { Text("e.g. Payment verification check") },
                    singleLine = true,
                    colors = earningFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = orderId,
                    onValueChange = { orderId = it.take(128) },
                    label = { Text("Order ID (Optional)") },
                    singleLine = true,
                    colors = earningFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(1000); error = null },
                    label = { Text("Message *") },
                    minLines = 3,
                    maxLines = 5,
                    colors = earningFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(text = error!!, color = ErrorCoral, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Submit",
                enabled = !isBusy,
                onClick = {
                    when {
                        subject.trim().length < 3 -> error = "Subject must be at least 3 characters."
                        message.trim().length < 5 -> error = "Please describe your issue (min 5 characters)."
                        else -> onSubmit(subject.trim(), message.trim(), orderId.trim())
                    }
                },
                modifier = Modifier.testTag("submit_ticket_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SageTextMuted)
            }
        }
    )
}
