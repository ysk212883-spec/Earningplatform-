package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_BOOTSTRAP_EMAIL = "ysk212883@gmail.com"
const val DEFAULT_SELLER_UPI = "earningplatform@upi"
const val DEFAULT_MERCHANT_NAME = "Earning Platform Official"
const val DEFAULT_SUPPORT_EMAIL = "support@earningplatform.in"
const val DEFAULT_SUPPORT_HOURS = "10:00 AM – 8:00 PM IST"

enum class PackageTier(val label: String) {
    STANDARD("STANDARD"),
    PRO("PRO"),
    VIP("VIP"),
    SOVEREIGN("SOVEREIGN");

    companion object {
        fun safeFrom(raw: String?): PackageTier =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

enum class OrderStatus(val raw: String, val label: String) {
    PENDING("pending", "Pending"),
    APPROVED("approved", "Approved"),
    REJECTED("rejected", "Rejected");

    companion object {
        fun safeFrom(raw: String?): OrderStatus =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class DeliveryStatus(val raw: String, val label: String) {
    AWAITING_VERIFICATION("awaiting_verification", "Awaiting Verification"),
    VERIFYING("verifying", "Verifying Settlement"),
    DELIVERED("delivered", "Credits Delivered"),
    REJECTED("rejected", "Rejected");

    companion object {
        fun safeFrom(raw: String?): DeliveryStatus =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: AWAITING_VERIFICATION
    }
}

enum class TicketStatus(val raw: String, val label: String) {
    OPEN("open", "Open"),
    IN_PROGRESS("in_progress", "In Progress"),
    RESOLVED("resolved", "Resolved");

    companion object {
        fun safeFrom(raw: String?): TicketStatus =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class SellerConfig(
    @DocumentId val id: String = "seller",
    val upiId: String = DEFAULT_SELLER_UPI,
    val merchantName: String = DEFAULT_MERCHANT_NAME,
    val supportEmail: String = DEFAULT_SUPPORT_EMAIL,
    val supportHours: String = DEFAULT_SUPPORT_HOURS,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreditPackage(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val priceInr: Long = 0L,
    val credits: Long = 0L,
    val bonusCredits: Long = 0L,
    val tier: String = PackageTier.STANDARD.name,
    val sortOrder: Long = 1L,
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalCredits: Long get() = credits + bonusCredits
    val tierEnum: PackageTier get() = PackageTier.safeFrom(tier)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val gamerTag: String = "",
    val defaultUpiId: String = "",
    val role: String = "customer",
    val creditsBalance: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PurchaseOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String = "",
    val customerUpiId: String = "",
    val packageId: String = "",
    val packageTitle: String = "",
    val priceInr: Long = 0L,
    val credits: Long = 0L,
    val utrNumber: String = "",
    val sellerUpiId: String = "",
    val receiptUploaded: Boolean = false,
    val status: String = OrderStatus.PENDING.raw,
    val deliveryStatus: String = DeliveryStatus.AWAITING_VERIFICATION.raw,
    val adminNote: String = "",
    val verifiedBy: String = "",
    @ServerTimestamp val verifiedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: OrderStatus get() = OrderStatus.safeFrom(status)
    val deliveryEnum: DeliveryStatus get() = DeliveryStatus.safeFrom(deliveryStatus)
}

@Keep
@IgnoreExtraProperties
data class PaymentReceipt(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val userId: String = "",
    val imageBase64: String = "",
    val mimeType: String = "image/jpeg",
    val sizeBytes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderId: String = "",
    val utrNumber: String = "",
    val type: String = "CREDIT_PURCHASE",
    val amountInr: Long = 0L,
    val creditsDelta: Long = 0L,
    val verifiedBy: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val subject: String = "",
    val message: String = "",
    val orderId: String = "",
    val status: String = TicketStatus.OPEN.raw,
    val adminReply: String = "",
    val handledBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: TicketStatus get() = TicketStatus.safeFrom(status)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val actorUid: String = "",
    val actorRole: String = "customer",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * The 10 official Gaming Credit catalogue SKUs requested for the storefront.
 * Strictly digital gaming credits only — no guaranteed cash returns advertised.
 */
object DefaultCatalogue {
    val packages: List<CreditPackage> = listOf(
        CreditPackage(
            id = "pkg_100",
            title = "Starter Pack",
            description = "Quick digital gaming credits for entry matches, cosmetic items, and casual play.",
            priceInr = 100L,
            credits = 100L,
            bonusCredits = 0L,
            tier = PackageTier.STANDARD.name,
            sortOrder = 1L,
            active = true
        ),
        CreditPackage(
            id = "pkg_500",
            title = "Scout Pack",
            description = "Balanced credit top-up with 25 bonus gaming credits for regular players.",
            priceInr = 500L,
            credits = 500L,
            bonusCredits = 25L,
            tier = PackageTier.STANDARD.name,
            sortOrder = 2L,
            active = true
        ),
        CreditPackage(
            id = "pkg_1000",
            title = "Striker Pack",
            description = "Popular digital bundle with 80 bonus gaming credits for season passes and gear.",
            priceInr = 1_000L,
            credits = 1_000L,
            bonusCredits = 80L,
            tier = PackageTier.PRO.name,
            sortOrder = 3L,
            active = true
        ),
        CreditPackage(
            id = "pkg_3000",
            title = "Vanguard Pack",
            description = "Mid-tier digital credit bundle including 300 bonus gaming credits for squad upgrades.",
            priceInr = 3_000L,
            credits = 3_000L,
            bonusCredits = 300L,
            tier = PackageTier.PRO.name,
            sortOrder = 4L,
            active = true
        ),
        CreditPackage(
            id = "pkg_5000",
            title = "Elite Pack",
            description = "Expanded gaming credit supply with 600 bonus credits for competitive event entries.",
            priceInr = 5_000L,
            credits = 5_000L,
            bonusCredits = 600L,
            tier = PackageTier.PRO.name,
            sortOrder = 5L,
            active = true
        ),
        CreditPackage(
            id = "pkg_10000",
            title = "Champion Pack",
            description = "High-volume digital credits bundle with 1,500 bonus credits and priority verification.",
            priceInr = 10_000L,
            credits = 10_000L,
            bonusCredits = 1_500L,
            tier = PackageTier.VIP.name,
            sortOrder = 6L,
            active = true
        ),
        CreditPackage(
            id = "pkg_20000",
            title = "Master Vault",
            description = "Creator and clan vault with 3,500 bonus gaming credits for multi-season digital use.",
            priceInr = 20_000L,
            credits = 20_000L,
            bonusCredits = 3_500L,
            tier = PackageTier.VIP.name,
            sortOrder = 7L,
            active = true
        ),
        CreditPackage(
            id = "pkg_30000",
            title = "Grandmaster Vault",
            description = "Esports team vault packing 6,000 bonus gaming credits with dedicated support.",
            priceInr = 30_000L,
            credits = 30_000L,
            bonusCredits = 6_000L,
            tier = PackageTier.VIP.name,
            sortOrder = 8L,
            active = true
        ),
        CreditPackage(
            id = "pkg_50000",
            title = "Mythic Vault",
            description = "Tournament-grade digital credit reserve with 11,500 bonus gaming credits included.",
            priceInr = 50_000L,
            credits = 50_000L,
            bonusCredits = 11_500L,
            tier = PackageTier.SOVEREIGN.name,
            sortOrder = 9L,
            active = true
        ),
        CreditPackage(
            id = "pkg_100000",
            title = "Legend Sovereign",
            description = "Maximum tier gaming credit allocation with 25,000 bonus credits and concierge support.",
            priceInr = 100_000L,
            credits = 100_000L,
            bonusCredits = 25_000L,
            tier = PackageTier.SOVEREIGN.name,
            sortOrder = 10L,
            active = true
        )
    )
}
