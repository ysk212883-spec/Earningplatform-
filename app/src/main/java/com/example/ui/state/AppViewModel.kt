package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuditLog
import com.example.data.CreditPackage
import com.example.data.DefaultCatalogue
import com.example.data.DeliveryStatus
import com.example.data.EarningRepository
import com.example.data.PaymentReceipt
import com.example.data.PurchaseOrder
import com.example.data.SellerConfig
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.data.TransactionRecord
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AppViewModel(
    private val repository: EarningRepository,
    val currentUserId: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiState("profile")

    val sellerConfigState: StateFlow<SellerConfig> =
        repository.observeSellerConfig()
            .catch { error ->
                unwrapOrRethrow(error, "sellerConfig")
                emit(SellerConfig())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SellerConfig())

    val packagesState: StateFlow<UiState<List<CreditPackage>>> =
        repository.observePackages()
            .map<List<CreditPackage>, UiState<List<CreditPackage>>> { UiState.Success(it) }
            .catch { error ->
                val msg = unwrapOrRethrow(error, "packages")
                Log.w(TAG, "Falling back to default catalogue: $msg")
                emit(UiState.Success(DefaultCatalogue.packages))
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                UiState.Success(DefaultCatalogue.packages)
            )

    val myOrdersState: StateFlow<UiState<List<PurchaseOrder>>> =
        repository.observeMyOrders(currentUserId).toUiState("myOrders")

    val myTransactionsState: StateFlow<UiState<List<TransactionRecord>>> =
        repository.observeMyTransactions(currentUserId).toUiState("myTransactions")

    val myTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeMyTickets(currentUserId).toUiState("myTickets")

    // Admin streams gated behind verified isAdmin flag
    val adminOrdersState: StateFlow<UiState<List<PurchaseOrder>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllOrders(currentUserId).toUiStateFlow("adminOrders")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val adminCustomersState: StateFlow<UiState<List<UserProfile>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllCustomers(currentUserId).toUiStateFlow("adminCustomers")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val adminTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllTickets(currentUserId).toUiStateFlow("adminTickets")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val adminTransactionsState: StateFlow<UiState<List<TransactionRecord>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllTransactions(currentUserId).toUiStateFlow("adminTransactions")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val adminAuditLogsState: StateFlow<UiState<List<AuditLog>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAuditLogs(currentUserId).toUiStateFlow("auditLogs")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
                .onFailure { _actionError.value = it.localizedMessage }
            _isAdmin.value = repository.checkIsAdmin(currentUserId)
        }
    }

    fun clearMessages() {
        _actionMessage.value = null
        _actionError.value = null
    }

    fun updateProfile(
        displayName: String,
        phoneNumber: String,
        gamerTag: String,
        defaultUpiId: String,
        onSuccess: () -> Unit = {}
    ) = runBusy("Profile updated successfully.", onSuccess) {
        repository.updateProfile(displayName, phoneNumber, gamerTag, defaultUpiId)
    }

    fun submitOrder(
        pkg: CreditPackage,
        profile: UserProfile?,
        customerPhone: String,
        customerUpiId: String,
        rawUtr: String,
        sellerUpiId: String,
        receiptBase64: String,
        receiptMimeType: String,
        receiptSizeBytes: Long,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _actionError.value = null
            repository.submitOrder(
                pkg = pkg,
                profile = profile,
                customerPhone = customerPhone,
                customerUpiId = customerUpiId,
                rawUtr = rawUtr,
                sellerUpiId = sellerUpiId,
                receiptBase64 = receiptBase64,
                receiptMimeType = receiptMimeType,
                receiptSizeBytes = receiptSizeBytes
            ).onSuccess { orderId ->
                _actionMessage.value = "Payment submitted for independent verification."
                onSuccess(orderId)
            }.onFailure { err ->
                _actionError.value = err.message ?: "Unable to submit order."
            }
            _isBusy.value = false
        }
    }

    fun submitSupportTicket(
        profile: UserProfile?,
        subject: String,
        message: String,
        orderId: String,
        onSuccess: () -> Unit = {}
    ) = runBusy("Support request submitted.", onSuccess) {
        repository.submitSupportTicket(profile, subject, message, orderId)
    }

    suspend fun loadReceipt(orderId: String): Result<PaymentReceipt?> =
        repository.fetchReceipt(orderId)

    // --- Admin Actions ---

    fun approveOrder(order: PurchaseOrder, adminNote: String, onSuccess: () -> Unit = {}) =
        runBusy("Order approved and ${order.credits} credits delivered.", onSuccess) {
            repository.approveOrder(order, adminNote)
        }

    fun rejectOrder(order: PurchaseOrder, reason: String, onSuccess: () -> Unit = {}) =
        runBusy("Order rejected and logged.", onSuccess) {
            repository.rejectOrder(order, reason)
        }

    fun updateDeliveryStatus(
        order: PurchaseOrder,
        deliveryStatus: DeliveryStatus,
        note: String,
        onSuccess: () -> Unit = {}
    ) = runBusy("Delivery status updated to ${deliveryStatus.label}.", onSuccess) {
        repository.updateDeliveryStatus(order, deliveryStatus, note)
    }

    fun seedDefaultPackages() =
        runBusy("All 10 default packages published to catalogue.") {
            repository.seedDefaultPackages()
        }

    fun savePackage(pkg: CreditPackage, onSuccess: () -> Unit = {}) =
        runBusy("Package saved.", onSuccess) {
            repository.savePackage(pkg)
        }

    fun saveSellerConfig(
        upiId: String,
        merchantName: String,
        supportEmail: String,
        supportHours: String,
        onSuccess: () -> Unit = {}
    ) = runBusy("Seller UPI configuration updated.", onSuccess) {
        repository.saveSellerConfig(upiId, merchantName, supportEmail, supportHours)
    }

    fun updateSupportTicket(
        ticket: SupportTicket,
        status: TicketStatus,
        reply: String,
        onSuccess: () -> Unit = {}
    ) = runBusy("Support ticket updated.", onSuccess) {
        repository.updateSupportTicket(ticket, status, reply)
    }

    private fun runBusy(
        successMessage: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _actionError.value = null
            block().onSuccess {
                _actionMessage.value = successMessage
                onSuccess()
            }.onFailure { err ->
                _actionError.value = err.message ?: "Operation failed."
            }
            _isBusy.value = false
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val msg = unwrapOrRethrow(error, label)
                emit(UiState.Error(msg))
            }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.toUiStateFlow(label)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private fun unwrapOrRethrow(error: Throwable, label: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error [$label]", root)
        return root.localizedMessage ?: "Failed to load $label."
    }

    private companion object {
        const val TAG = "AppViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
