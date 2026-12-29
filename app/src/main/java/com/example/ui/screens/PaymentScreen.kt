package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CreditPackage
import com.example.data.SellerConfig
import com.example.data.UserProfile
import com.example.ui.components.ComplianceBanner
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.TierBadge
import com.example.ui.components.UpiQrCodeCard
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardHigh
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SageTextMuted
import com.example.util.EncodedReceipt
import com.example.util.ImageReceiptEncoder
import com.example.util.formatIndianNumber
import com.example.util.formatInr
import com.example.util.isValidIndianPhone
import com.example.util.isValidOptionalUpi
import com.example.util.isValidUtrNumber
import com.example.util.normalizeUtr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    pkg: CreditPackage,
    profile: UserProfile?,
    sellerConfig: SellerConfig,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    onSubmitPayment: (
        customerPhone: String,
        customerUpiId: String,
        utrNumber: String,
        receiptBase64: String,
        receiptMimeType: String,
        receiptSizeBytes: Long
    ) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var phoneInput by remember(profile?.phoneNumber) { mutableStateOf(profile?.phoneNumber.orEmpty()) }
    var utrInput by remember { mutableStateOf("") }
    var customerUpiInput by remember(profile?.defaultUpiId) { mutableStateOf(profile?.defaultUpiId.orEmpty()) }
    var receipt by remember { mutableStateOf<EncodedReceipt?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }

    val upiDeepLink = remember(sellerConfig, pkg) {
        val safeName = Uri.encode(sellerConfig.merchantName)
        val safeNote = Uri.encode("Order ${pkg.id}")
        "upi://pay?pa=${sellerConfig.upiId}&pn=$safeName&am=${pkg.priceInr}&cu=INR&tn=$safeNote"
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            ImageReceiptEncoder.encodeUri(context, uri)
                .onSuccess {
                    receipt = it
                    formError = null
                }
                .onFailure {
                    formError = it.message ?: "Unable to load selected screenshot."
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "UPI PAYMENT",
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldBright
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("payment_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to catalogue",
                        tint = IvoryText
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianSurface)
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Selected package summary
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            TierBadge(tier = pkg.tierEnum)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = pkg.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = IvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatIndianNumber(pkg.totalCredits)} Gaming Credits",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldBright
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "PAYABLE",
                                style = MaterialTheme.typography.labelSmall,
                                color = SageTextMuted
                            )
                            Text(
                                text = formatInr(pkg.priceInr),
                                style = MaterialTheme.typography.displayMedium,
                                color = GoldBright
                            )
                        }
                    }
                }

                // Compliance reminder
                ComplianceBanner(
                    text = "Screenshots alone do NOT approve orders. Our admin team independently verifies every UTR number through official bank/UPI settlement channels before delivering gaming credits.",
                    isWarning = true
                )

                // Official Seller UPI ID + QR code
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UpiQrCodeCard(
                        upiPayload = upiDeepLink,
                        merchantName = sellerConfig.merchantName
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "OFFICIAL SELLER UPI ID",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SageTextMuted
                                )
                                Text(
                                    text = sellerConfig.upiId,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = EmeraldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Official UPI ID", sellerConfig.upiId))
                                    onCopiedMessage("Official UPI ID copied.")
                                },
                                modifier = Modifier.testTag("copy_seller_upi_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy seller UPI ID",
                                    tint = GoldBright
                                )
                            }
                        }
                    }
                }

                // Receipt upload card (zero-permission Android Photo Picker)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (receipt != null) EmeraldPrimary.copy(alpha = 0.6f) else ObsidianBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (receipt != null) Icons.Rounded.CheckCircle else Icons.Rounded.UploadFile,
                                contentDescription = null,
                                tint = if (receipt != null) EmeraldBright else GoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "1. Payment Receipt Screenshot *",
                                style = MaterialTheme.typography.titleSmall,
                                color = IvoryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (receipt != null) {
                            Image(
                                bitmap = receipt!!.previewBitmap,
                                contentDescription = "Selected payment receipt preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, EmeraldPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            )
                            Text(
                                text = "Compressed receipt ready (${receipt!!.sizeBytes / 1024} KB JPEG)",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBright
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("upload_receipt_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (receipt == null) "Upload Receipt Screenshot" else "Replace Screenshot",
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldBright
                            )
                        }
                    }
                }

                // Transaction Inputs
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "2. Transaction Verification Details",
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryText,
                            fontWeight = FontWeight.SemiBold
                        )

                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { value ->
                                phoneInput = value.filter { it.isDigit() }.take(10)
                                formError = null
                            },
                            label = { Text("Indian Mobile Number *") },
                            prefix = { Text("+91 ", color = EmeraldBright) },
                            placeholder = { Text("9876543210") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = earningFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_phone_input")
                        )

                        OutlinedTextField(
                            value = utrInput,
                            onValueChange = { value ->
                                utrInput = value.uppercase().filter { it.isLetterOrDigit() }.take(22)
                                formError = null
                            },
                            label = { Text("UTR / Reference Number *") },
                            placeholder = { Text("12-digit UPI Ref No.") },
                            supportingText = {
                                Text("Duplicate UTR numbers are automatically blocked by the server.")
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                keyboardType = KeyboardType.Ascii
                            ),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily),
                            colors = earningFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("utr_input")
                        )

                        OutlinedTextField(
                            value = customerUpiInput,
                            onValueChange = {
                                customerUpiInput = it.take(80)
                                formError = null
                            },
                            label = { Text("Your UPI ID (Optional)") },
                            placeholder = { Text("yourname@okaxis") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = earningFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_upi_input")
                        )
                    }
                }

                if (formError != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = ErrorCoral.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = formError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (isBusy) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = GoldAccent,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Submitting order securely...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GoldBright
                        )
                    }
                } else {
                    GoldPrimaryButton(
                        text = "SUBMIT PAYMENT",
                        icon = Icons.Rounded.Send,
                        onClick = {
                            val cleanUtr = normalizeUtr(utrInput)
                            when {
                                receipt == null -> formError = "Please upload your payment receipt screenshot first."
                                !isValidIndianPhone(phoneInput) -> formError = "Enter a valid 10-digit Indian mobile number starting with 6–9."
                                !isValidUtrNumber(cleanUtr) -> formError = "Enter a valid UTR / reference number (10–22 letters or digits)."
                                !isValidOptionalUpi(customerUpiInput) -> formError = "Customer UPI ID format is invalid (example: name@bank)."
                                else -> {
                                    formError = null
                                    val r = receipt!!
                                    onSubmitPayment(
                                        phoneInput.trim(),
                                        customerUpiInput.trim(),
                                        cleanUtr,
                                        r.base64,
                                        r.mimeType,
                                        r.sizeBytes
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_payment_button")
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun earningFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EmeraldPrimary,
    unfocusedBorderColor = ObsidianBorder,
    focusedLabelColor = EmeraldBright,
    unfocusedLabelColor = SageTextMuted,
    cursorColor = GoldAccent,
    focusedTextColor = IvoryText,
    unfocusedTextColor = IvoryText,
    focusedContainerColor = ObsidianCardHigh,
    unfocusedContainerColor = ObsidianCardHigh,
    focusedSupportingTextColor = SageTextMuted,
    unfocusedSupportingTextColor = SageTextMuted
)
