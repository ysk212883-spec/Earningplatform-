package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.CreditPackage
import com.example.data.DefaultCatalogue
import com.example.data.EarningRepository
import com.example.data.OrderStatus
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CatalogueScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PaymentScreen
import com.example.ui.state.AppViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.EarningPlatformTheme
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SageTextMuted
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class AppTab(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    STORE("store", "Store", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
    DASHBOARD("dashboard", "Dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    ADMIN("admin", "Admin", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EarningPlatformTheme {
                EarningPlatformRoot()
            }
        }
    }
}

@Composable
private fun EarningPlatformRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedShell(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: AppViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                AppViewModel(EarningRepository(db), currentUserId)
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val sellerConfig by viewModel.sellerConfigState.collectAsStateWithLifecycle()
    val packagesState by viewModel.packagesState.collectAsStateWithLifecycle()
    val myOrdersState by viewModel.myOrdersState.collectAsStateWithLifecycle()
    val myTxState by viewModel.myTransactionsState.collectAsStateWithLifecycle()
    val myTicketsState by viewModel.myTicketsState.collectAsStateWithLifecycle()

    val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val adminCustomersState by viewModel.adminCustomersState.collectAsStateWithLifecycle()
    val adminTicketsState by viewModel.adminTicketsState.collectAsStateWithLifecycle()
    val adminTxState by viewModel.adminTransactionsState.collectAsStateWithLifecycle()
    val adminLogsState by viewModel.adminAuditLogsState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val packages = (packagesState as? UiState.Success)?.data ?: DefaultCatalogue.packages
    val myOrders = (myOrdersState as? UiState.Success)?.data ?: emptyList()
    val myTransactions = (myTxState as? UiState.Success)?.data ?: emptyList()
    val myTickets = (myTicketsState as? UiState.Success)?.data ?: emptyList()

    val adminOrders = (adminOrdersState as? UiState.Success)?.data ?: emptyList()
    val adminCustomers = (adminCustomersState as? UiState.Success)?.data ?: emptyList()
    val adminTickets = (adminTicketsState as? UiState.Success)?.data ?: emptyList()
    val adminTransactions = (adminTxState as? UiState.Success)?.data ?: emptyList()
    val adminLogs = (adminLogsState as? UiState.Success)?.data ?: emptyList()

    var currentTab by remember { mutableStateOf(AppTab.STORE) }
    var selectedPackageForPayment by remember { mutableStateOf<CreditPackage?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage, actionError) {
        val msg = actionError ?: actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    val tabs = remember(isAdmin) {
        if (isAdmin) AppTab.entries else listOf(AppTab.STORE, AppTab.DASHBOARD)
    }

    val pendingMyOrdersCount = remember(myOrders) {
        myOrders.count { it.statusEnum == OrderStatus.PENDING }
    }

    val checkoutPkg = selectedPackageForPayment
    if (checkoutPkg != null) {
        Scaffold(
            containerColor = ObsidianVoid,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianCard,
                        contentColor = IvoryText
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                PaymentScreen(
                    pkg = checkoutPkg,
                    profile = profile,
                    sellerConfig = sellerConfig,
                    isBusy = isBusy,
                    onBack = { selectedPackageForPayment = null },
                    onCopiedMessage = { msg ->
                        snackbarHostState.currentSnackbarData?.dismiss()
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onSubmitPayment = { phone, customerUpi, utr, b64, mime, size ->
                        viewModel.submitOrder(
                            pkg = checkoutPkg,
                            profile = profile,
                            customerPhone = phone,
                            customerUpiId = customerUpi,
                            rawUtr = utr,
                            sellerUpiId = sellerConfig.upiId,
                            receiptBase64 = b64,
                            receiptMimeType = mime,
                            receiptSizeBytes = size,
                            onSuccess = {
                                selectedPackageForPayment = null
                                currentTab = AppTab.DASHBOARD
                            }
                        )
                    }
                )
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "EARNING PLATFORM",
                                style = MaterialTheme.typography.titleLarge,
                                color = GoldBright
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "PRO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldBright,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianSurface,
                        titleContentColor = IvoryText
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GoldBright,
                                    selectedTextColor = GoldBright,
                                    unselectedIconColor = SageTextMuted,
                                    unselectedTextColor = SageTextMuted,
                                    indicatorColor = EmeraldContainer
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            },
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianCard,
                        contentColor = IvoryText,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        tabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = GoldBright,
                                    selectedTextColor = GoldBright,
                                    unselectedIconColor = SageTextMuted,
                                    unselectedTextColor = SageTextMuted,
                                    indicatorColor = EmeraldContainer
                                )
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                    when (currentTab) {
                        AppTab.STORE -> CatalogueScreen(
                            packages = packages,
                            profile = profile,
                            pendingCount = pendingMyOrdersCount,
                            onBuyPackage = { pkg -> selectedPackageForPayment = pkg },
                            onOpenDashboard = { currentTab = AppTab.DASHBOARD }
                        )

                        AppTab.DASHBOARD -> DashboardScreen(
                            profile = profile,
                            userEmail = userEmail,
                            orders = myOrders,
                            transactions = myTransactions,
                            tickets = myTickets,
                            sellerConfig = sellerConfig,
                            isAdmin = isAdmin,
                            isBusy = isBusy,
                            onSaveProfile = { name, phone, gamerTag, upi, onDone ->
                                viewModel.updateProfile(name, phone, gamerTag, upi, onDone)
                            },
                            onSubmitTicket = { subject, message, orderId, onDone ->
                                viewModel.submitSupportTicket(profile, subject, message, orderId, onDone)
                            },
                            onSignOut = {
                                signOut(CredentialManager.create(context), scope)
                            }
                        )

                        AppTab.ADMIN -> if (isAdmin) {
                            AdminScreen(
                                orders = adminOrders,
                                customers = adminCustomers,
                                packages = packages,
                                tickets = adminTickets,
                                transactions = adminTransactions,
                                auditLogs = adminLogs,
                                sellerConfig = sellerConfig,
                                isBusy = isBusy,
                                loadReceipt = { orderId -> viewModel.loadReceipt(orderId) },
                                onCopied = { msg ->
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onApproveOrder = { order, note, onDone ->
                                    viewModel.approveOrder(order, note, onDone)
                                },
                                onRejectOrder = { order, reason, onDone ->
                                    viewModel.rejectOrder(order, reason, onDone)
                                },
                                onUpdateDelivery = { order, status, note, onDone ->
                                    viewModel.updateDeliveryStatus(order, status, note, onDone)
                                },
                                onSeedPackages = { viewModel.seedDefaultPackages() },
                                onSavePackage = { pkg, onDone -> viewModel.savePackage(pkg, onDone) },
                                onSaveSellerConfig = { upi, merchant, email, hours ->
                                    viewModel.saveSellerConfig(upi, merchant, email, hours)
                                },
                                onUpdateTicket = { ticket, status, reply, onDone ->
                                    viewModel.updateSupportTicket(ticket, status, reply, onDone)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
