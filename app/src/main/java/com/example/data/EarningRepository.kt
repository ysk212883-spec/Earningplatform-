package com.example.data

import com.example.util.isValidIndianPhone
import com.example.util.isValidOptionalUpi
import com.example.util.isValidUtrNumber
import com.example.util.normalizeUtr
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class EarningRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun newSafeId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    suspend fun checkIsAdmin(uid: String): Boolean {
        val current = auth.currentUser ?: return false
        if (current.email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true) && current.isEmailVerified) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = (user.displayName ?: user.email?.substringBefore("@") ?: "Player")
                    .trim().take(80).ifEmpty { "Player" }
                val safeEmail = (user.email ?: "user@example.com").trim().take(120)
                val payload = mapOf(
                    "userId" to user.uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "phoneNumber" to "",
                    "gamerTag" to "",
                    "defaultUpiId" to "",
                    "role" to "customer",
                    "creditsBalance" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, est) }
            .catch { error ->
                logStreamError(error, OperationType.GET, "users/$uid", uid)
                throw error
            }

    fun observeSellerConfig(): Flow<SellerConfig> =
        db.collection("config").document("seller")
            .snapshots()
            .map { snap -> snap.toObject(SellerConfig::class.java, est) ?: SellerConfig() }
            .catch { error ->
                logStreamError(error, OperationType.GET, "config/seller", auth.currentUser?.uid)
                throw error
            }

    fun observePackages(): Flow<List<CreditPackage>> =
        db.collection("packages")
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(CreditPackage::class.java, est)
                if (remote.isEmpty()) DefaultCatalogue.packages
                else remote.sortedBy { it.sortOrder }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "packages", auth.currentUser?.uid)
                throw error
            }

    fun observeMyOrders(uid: String): Flow<List<PurchaseOrder>> =
        db.collection("orders")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PurchaseOrder::class.java, est)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "orders", uid)
                throw error
            }

    fun observeMyTransactions(uid: String): Flow<List<TransactionRecord>> =
        db.collection("transactions")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TransactionRecord::class.java, est)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "transactions", uid)
                throw error
            }

    fun observeMyTickets(uid: String): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SupportTicket::class.java, est)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "support_tickets", uid)
                throw error
            }

    // --- Admin Streams ---

    fun observeAllCustomers(adminUid: String): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, est)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "users", adminUid)
                throw error
            }

    fun observeAllOrders(adminUid: String): Flow<List<PurchaseOrder>> =
        db.collection("orders")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PurchaseOrder::class.java, est)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "orders", adminUid)
                throw error
            }

    fun observeAllTickets(adminUid: String): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SupportTicket::class.java, est)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "support_tickets", adminUid)
                throw error
            }

    fun observeAllTransactions(adminUid: String): Flow<List<TransactionRecord>> =
        db.collection("transactions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TransactionRecord::class.java, est)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "transactions", adminUid)
                throw error
            }

    fun observeAuditLogs(adminUid: String): Flow<List<AuditLog>> =
        db.collection("audit_logs")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AuditLog::class.java, est)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "audit_logs", adminUid)
                throw error
            }

    // --- Customer Mutations ---

    suspend fun updateProfile(
        displayName: String,
        phoneNumber: String,
        gamerTag: String,
        defaultUpiId: String
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim()
            val cleanPhone = phoneNumber.trim()
            val cleanGamer = gamerTag.trim()
            val cleanUpi = defaultUpiId.trim()
            require(cleanName.length in 1..80) { "Display name must be between 1 and 80 characters." }
            require(cleanPhone.isEmpty() || isValidIndianPhone(cleanPhone)) {
                "Enter a valid 10-digit Indian mobile number (starting with 6–9)."
            }
            require(cleanGamer.length <= 40) { "Gamer tag must be 40 characters or fewer." }
            require(isValidOptionalUpi(cleanUpi)) { "Enter a valid UPI ID (e.g. name@okaxis)." }

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "phoneNumber" to cleanPhone,
                    "gamerTag" to cleanGamer,
                    "defaultUpiId" to cleanUpi,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Submits a purchase order atomically alongside:
     * 1. Immutable UTR uniqueness lock (`/utr_locks/{utr}`)
     * 2. Private receipt evidence (`/receipts/{orderId}`)
     * 3. Append-only audit log (`/audit_logs/{logId}`)
     *
     * Any duplicate UTR is atomically rejected by Firestore Security Rules.
     */
    suspend fun submitOrder(
        pkg: CreditPackage,
        profile: UserProfile?,
        customerPhone: String,
        customerUpiId: String,
        rawUtr: String,
        sellerUpiId: String,
        receiptBase64: String,
        receiptMimeType: String,
        receiptSizeBytes: Long
    ): Result<String> {
        val orderId = newSafeId("ord")
        val path = "orders/$orderId"
        return try {
            val uid = requireUserId()
            val cleanUtr = normalizeUtr(rawUtr)
            val cleanPhone = customerPhone.trim()
            val cleanCustomerUpi = customerUpiId.trim()
            val user = auth.currentUser ?: error("Not signed in.")

            require(isValidIndianPhone(cleanPhone)) {
                "Please enter a valid 10-digit Indian mobile number before buying."
            }
            require(isValidUtrNumber(cleanUtr)) {
                "Enter a valid UTR / reference number (10–22 letters or digits)."
            }
            require(isValidOptionalUpi(cleanCustomerUpi)) {
                "Customer UPI ID format is invalid (example: name@bank)."
            }
            require(receiptBase64.length in 20..350_000 && receiptSizeBytes in 1..260_000) {
                "Please attach a valid payment receipt screenshot."
            }

            val customerName = (profile?.displayName?.ifBlank { null }
                ?: user.displayName?.ifBlank { null }
                ?: user.email?.substringBefore("@")
                ?: "Customer").trim().take(80)
            val customerEmail = (profile?.email?.ifBlank { null } ?: user.email ?: "user@example.com")
                .trim().take(120)

            val orderPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "customerName" to customerName,
                "customerEmail" to customerEmail,
                "customerPhone" to cleanPhone,
                "packageId" to pkg.id,
                "packageTitle" to pkg.title,
                "priceInr" to pkg.priceInr,
                "credits" to pkg.totalCredits,
                "utrNumber" to cleanUtr,
                "sellerUpiId" to sellerUpiId,
                "receiptUploaded" to true,
                "status" to OrderStatus.PENDING.raw,
                "deliveryStatus" to DeliveryStatus.AWAITING_VERIFICATION.raw,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanCustomerUpi.isNotEmpty()) {
                orderPayload["customerUpiId"] = cleanCustomerUpi
            }

            val utrLockPayload = mapOf(
                "orderId" to orderId,
                "userId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val receiptPayload = mapOf(
                "orderId" to orderId,
                "userId" to uid,
                "imageBase64" to receiptBase64,
                "mimeType" to receiptMimeType,
                "sizeBytes" to receiptSizeBytes,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val logId = newSafeId("log")
            val logPayload = mapOf(
                "action" to "order_created",
                "actorUid" to uid,
                "actorRole" to "customer",
                "targetId" to orderId,
                "summary" to "Submitted ${pkg.title} (UTR $cleanUtr, ₹${pkg.priceInr})",
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(db.collection("orders").document(orderId), orderPayload)
            batch.set(db.collection("utr_locks").document(cleanUtr), utrLockPayload)
            batch.set(db.collection("receipts").document(orderId), receiptPayload)
            batch.set(db.collection("audit_logs").document(logId), logPayload)
            batch.commit().await()

            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.CREATE, path)
            val friendly = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                e.code == FirebaseFirestoreException.Code.ALREADY_EXISTS
            ) {
                IllegalStateException("This UTR / reference number has already been submitted or rejected by server rules. Duplicate UTRs are blocked.")
            } else {
                e
            }
            Result.failure(friendly)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchReceipt(orderId: String): Result<PaymentReceipt?> {
        val path = "receipts/$orderId"
        return try {
            requireUserId()
            val snap = db.collection("receipts").document(orderId).get().await()
            Result.success(snap.toObject(PaymentReceipt::class.java, est))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportTicket(
        profile: UserProfile?,
        subject: String,
        message: String,
        orderId: String
    ): Result<Unit> {
        val ticketId = newSafeId("tkt")
        val path = "support_tickets/$ticketId"
        return try {
            val uid = requireUserId()
            val cleanSubject = subject.trim()
            val cleanMessage = message.trim()
            val cleanOrderId = orderId.trim()
            require(cleanSubject.length in 3..100) { "Subject must be 3–100 characters." }
            require(cleanMessage.length in 5..1000) { "Message must be 5–1000 characters." }

            val name = (profile?.displayName?.ifBlank { null }
                ?: auth.currentUser?.displayName?.ifBlank { null }
                ?: "Customer").trim().take(80)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "customerName" to name,
                "subject" to cleanSubject,
                "message" to cleanMessage,
                "status" to TicketStatus.OPEN.raw,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!profile?.phoneNumber.isNullOrBlank()) {
                payload["customerPhone"] = profile!!.phoneNumber.take(15)
            }
            if (cleanOrderId.isNotEmpty()) {
                payload["orderId"] = cleanOrderId.take(128)
            }

            db.collection("support_tickets").document(ticketId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Mutations ---

    suspend fun approveOrder(order: PurchaseOrder, adminNote: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val adminUid = requireUserId()
            require(order.statusEnum == OrderStatus.PENDING) { "Only pending orders can be approved." }
            val note = adminNote.trim().ifEmpty { "Verified via official bank/UPI settlement." }.take(300)

            val txId = newSafeId("tx")
            val logId = newSafeId("log")

            val batch = db.batch()
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "status" to OrderStatus.APPROVED.raw,
                    "deliveryStatus" to DeliveryStatus.DELIVERED.raw,
                    "adminNote" to note,
                    "verifiedBy" to adminUid,
                    "verifiedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(order.userId),
                mapOf(
                    "creditsBalance" to FieldValue.increment(order.credits),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("transactions").document(txId),
                mapOf(
                    "userId" to order.userId,
                    "orderId" to order.id,
                    "utrNumber" to order.utrNumber,
                    "type" to "CREDIT_PURCHASE",
                    "amountInr" to order.priceInr,
                    "creditsDelta" to order.credits,
                    "verifiedBy" to adminUid,
                    "note" to note,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(logId),
                mapOf(
                    "action" to "order_approved",
                    "actorUid" to adminUid,
                    "actorRole" to "admin",
                    "targetId" to order.id,
                    "summary" to "Approved ${order.utrNumber}; credited ${order.credits} CR to ${order.customerName}".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectOrder(order: PurchaseOrder, reason: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val adminUid = requireUserId()
            require(order.statusEnum == OrderStatus.PENDING) { "Only pending orders can be rejected." }
            val cleanReason = reason.trim()
            require(cleanReason.length >= 4) { "Please provide a clear rejection reason." }

            val logId = newSafeId("log")
            val batch = db.batch()
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "status" to OrderStatus.REJECTED.raw,
                    "deliveryStatus" to DeliveryStatus.REJECTED.raw,
                    "adminNote" to cleanReason.take(300),
                    "verifiedBy" to adminUid,
                    "verifiedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(logId),
                mapOf(
                    "action" to "order_rejected",
                    "actorUid" to adminUid,
                    "actorRole" to "admin",
                    "targetId" to order.id,
                    "summary" to "Rejected ${order.utrNumber}: $cleanReason".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDeliveryStatus(
        order: PurchaseOrder,
        deliveryStatus: DeliveryStatus,
        note: String
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val adminUid = requireUserId()
            val cleanNote = note.trim().take(300)
            val logId = newSafeId("log")
            val updateMap = mutableMapOf<String, Any>(
                "deliveryStatus" to deliveryStatus.raw,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote.isNotEmpty()) updateMap["adminNote"] = cleanNote

            val batch = db.batch()
            batch.update(db.collection("orders").document(order.id), updateMap)
            batch.set(
                db.collection("audit_logs").document(logId),
                mapOf(
                    "action" to "delivery_updated",
                    "actorUid" to adminUid,
                    "actorRole" to "admin",
                    "targetId" to order.id,
                    "summary" to "Delivery status -> ${deliveryStatus.label}".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultPackages(): Result<Unit> {
        return try {
            val adminUid = requireUserId()
            val batch = db.batch()
            for (pkg in DefaultCatalogue.packages) {
                batch.set(
                    db.collection("packages").document(pkg.id),
                    mapOf(
                        "title" to pkg.title,
                        "description" to pkg.description,
                        "priceInr" to pkg.priceInr,
                        "credits" to pkg.credits,
                        "bonusCredits" to pkg.bonusCredits,
                        "tier" to pkg.tier,
                        "sortOrder" to pkg.sortOrder,
                        "active" to pkg.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val logId = newSafeId("log")
            batch.set(
                db.collection("audit_logs").document(logId),
                mapOf(
                    "action" to "packages_seeded",
                    "actorUid" to adminUid,
                    "actorRole" to "admin",
                    "targetId" to "catalogue",
                    "summary" to "Seeded 10 default gaming credit packages",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "packages")
            Result.failure(e)
        }
    }

    suspend fun savePackage(pkg: CreditPackage): Result<Unit> {
        val path = "packages/${pkg.id}"
        return try {
            val adminUid = requireUserId()
            require(pkg.title.trim().length in 2..60) { "Title must be 2–60 characters." }
            require(pkg.description.trim().length in 4..240) { "Description must be 4–240 characters." }
            require(pkg.priceInr in 100..500_000) { "Price must be between ₹100 and ₹5,00,000." }
            require(pkg.credits in 1..10_000_000) { "Credits must be positive." }
            require(pkg.bonusCredits in 0..5_000_000) { "Bonus credits must be 0 or greater." }

            val batch = db.batch()
            batch.set(
                db.collection("packages").document(pkg.id),
                mapOf(
                    "title" to pkg.title.trim(),
                    "description" to pkg.description.trim(),
                    "priceInr" to pkg.priceInr,
                    "credits" to pkg.credits,
                    "bonusCredits" to pkg.bonusCredits,
                    "tier" to pkg.tier,
                    "sortOrder" to pkg.sortOrder,
                    "active" to pkg.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logId = newSafeId("log")
            batch.set(
                db.collection("audit_logs").document(logId),
                mapOf(
                    "action" to "package_updated",
                    "actorUid" to adminUid,
                    "actorRole" to "admin",
                    "targetId" to pkg.id,
                    "summary" to "Updated ${pkg.title} (₹${pkg.priceInr}, ${pkg.totalCredits} CR)".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSellerConfig(
        upiId: String,
        merchantName: String,
        supportEmail: String,
        supportHours: String
    ): Result<Unit> {
        val path = "config/seller"
        return try {
            val adminUid = requireUserId()
            val cleanUpi = upiId.trim()
            val cleanMerchant = merchantName.trim()
            require(cleanUpi.length in 5..80 && cleanUpi.contains("@")) {
                "Enter a valid official merchant UPI ID (e.g. merchant@upi)."
            }
            require(cleanMerchant.length in 2..80) { "Merchant name must be 2–80 characters." }

            val batch = db.batch()
            batch.set(
                db.collection("config").document("seller"),
                mapOf(
                    "upiId" to cleanUpi,
                    "merchantName" to cleanMerchant,
                    "supportEmail" to supportEmail.trim().take(120),
                    "supportHours" to supportHours.trim().take(120),
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logId = newSafeId("log")
            batch.set(
                db.collection("audit_logs").document(logId),
                mapOf(
                    "action" to "seller_config_updated",
                    "actorUid" to adminUid,
                    "actorRole" to "admin",
                    "targetId" to "seller",
                    "summary" to "Updated official UPI ID to $cleanUpi".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSupportTicket(
        ticket: SupportTicket,
        status: TicketStatus,
        adminReply: String
    ): Result<Unit> {
        val path = "support_tickets/${ticket.id}"
        return try {
            val adminUid = requireUserId()
            val cleanReply = adminReply.trim().take(1000)
            val map = mutableMapOf<String, Any>(
                "status" to status.raw,
                "handledBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanReply.isNotEmpty()) map["adminReply"] = cleanReply

            val logId = newSafeId("log")
            val batch = db.batch()
            batch.update(db.collection("support_tickets").document(ticket.id), map)
            batch.set(
                db.collection("audit_logs").document(logId),
                mapOf(
                    "action" to "ticket_updated",
                    "actorUid" to adminUid,
                    "actorRole" to "admin",
                    "targetId" to ticket.id,
                    "summary" to "Support ticket -> ${status.label}".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String?
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val ex = firestoreError ?: (error as? Exception) ?: return
        if (expectedUid != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, op, path)
        }
    }
}
