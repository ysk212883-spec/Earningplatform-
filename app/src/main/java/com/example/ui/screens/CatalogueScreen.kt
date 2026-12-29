package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CreditPackage
import com.example.data.PackageTier
import com.example.data.UserProfile
import com.example.ui.components.ComplianceBanner
import com.example.ui.components.TierBadge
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
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.OnGold
import com.example.ui.theme.SageTextMuted
import com.example.util.formatCredits
import com.example.util.formatIndianNumber
import com.example.util.formatInr

@Composable
fun CatalogueScreen(
    packages: List<CreditPackage>,
    profile: UserProfile?,
    pendingCount: Int,
    onBuyPackage: (CreditPackage) -> Unit,
    onOpenDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePackages = packages.filter { it.active }.sortedBy { it.sortOrder }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 640.dp) 2 else 1

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                HeroVaultCard(
                    creditsBalance = profile?.creditsBalance ?: 0L,
                    pendingCount = pendingCount,
                    onOpenDashboard = onOpenDashboard
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                ComplianceBanner(
                    text = "Digital gaming credits only for in-platform entertainment. Prices are in INR. Credits are non-refundable and do not represent deposits, investments, or guaranteed cash returns."
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "GAMING CREDIT PACKS",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IvoryText
                        )
                        Text(
                            text = "${activePackages.size} official tiers from ₹100 to ₹1,00,000",
                            style = MaterialTheme.typography.bodySmall,
                            color = SageTextMuted
                        )
                    }
                    Surface(
                        color = GoldContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "UPI VERIFIED",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            items(activePackages, key = { it.id }) { pkg ->
                AnimatedVisibility(visible = true, enter = fadeIn(spring())) {
                    CreditPackageCard(
                        pkg = pkg,
                        onBuy = { onBuyPackage(pkg) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroVaultCard(
    creditsBalance: Long,
    pendingCount: Int,
    onOpenDashboard: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_vault)
    } else null
    val heroRequest = androidx.compose.runtime.remember(context) {
        coil.request.ImageRequest.Builder(context)
            .data(R.drawable.img_hero_vault)
            .size(1080, 603)
            .crossfade(true)
            .build()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(
            1.2.dp,
            Brush.linearGradient(listOf(EmeraldPrimary.copy(alpha = 0.8f), GoldAccent.copy(alpha = 0.7f)))
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            AsyncImage(
                model = heroRequest,
                contentDescription = "Gaming credit vault banner",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                ObsidianVoid.copy(alpha = 0.94f),
                                ObsidianVoid.copy(alpha = 0.76f),
                                ObsidianVoid.copy(alpha = 0.18f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = EmeraldContainer.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "AVAILABLE CREDITS",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBright
                            )
                        }
                    }
                    if (pendingCount > 0) {
                        Surface(
                            color = GoldContainer.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "$pendingCount Pending",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = formatCredits(creditsBalance),
                        style = MaterialTheme.typography.displayLarge,
                        color = GoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Instant bank-verified balance",
                        style = MaterialTheme.typography.bodySmall,
                        color = SageTextMuted
                    )
                }

                Surface(
                    onClick = onOpenDashboard,
                    color = ObsidianCardHigh.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("hero_view_orders_button")
                ) {
                    Text(
                        text = "View Dashboard & Orders →",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldBright,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CreditPackageCard(
    pkg: CreditPackage,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tier = pkg.tierEnum
    val isHighTier = tier == PackageTier.VIP || tier == PackageTier.SOVEREIGN
    val borderBrush = when (tier) {
        PackageTier.SOVEREIGN -> Brush.linearGradient(listOf(GoldBright, EmeraldBright, GoldAccent))
        PackageTier.VIP -> Brush.linearGradient(listOf(GoldAccent, GoldBurnished))
        PackageTier.PRO -> Brush.linearGradient(listOf(EmeraldPrimary, ObsidianBorder))
        PackageTier.STANDARD -> Brush.linearGradient(listOf(ObsidianBorder, ObsidianBorder))
    }
    val iconVec = when (tier) {
        PackageTier.SOVEREIGN -> Icons.Rounded.WorkspacePremium
        PackageTier.VIP -> Icons.Rounded.Diamond
        PackageTier.PRO -> Icons.Rounded.Stars
        PackageTier.STANDARD -> Icons.Rounded.Bolt
    }
    val accent = if (isHighTier) GoldBright else EmeraldBright

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(if (tier == PackageTier.SOVEREIGN) 1.6.dp else 1.dp, borderBrush)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(accent.copy(alpha = 0.22f), Color.Transparent)
                                )
                            )
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconVec,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = pkg.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Package #${pkg.sortOrder}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SageTextMuted
                        )
                    }
                }
                TierBadge(tier = tier)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = pkg.description,
                style = MaterialTheme.typography.bodyMedium,
                color = SageTextMuted
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ObsidianCardHigh,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "GAMING CREDITS",
                            style = MaterialTheme.typography.labelSmall,
                            color = SageTextMuted
                        )
                        Text(
                            text = "${formatIndianNumber(pkg.totalCredits)} Credits",
                            style = MaterialTheme.typography.titleLarge,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (pkg.bonusCredits > 0L) {
                        Surface(
                            color = EmeraldContainer,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "+${formatIndianNumber(pkg.bonusCredits)} Bonus",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PRICE (INR)",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageTextMuted
                    )
                    Text(
                        text = formatInr(pkg.priceInr),
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryText
                    )
                }

                Button(
                    onClick = onBuy,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("buy_${pkg.id}"),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isHighTier) GoldAccent else EmeraldPrimary,
                        contentColor = if (isHighTier) OnGold else OnEmerald
                    ),
                    contentPadding = PaddingValues(horizontal = 22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "BUY", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
