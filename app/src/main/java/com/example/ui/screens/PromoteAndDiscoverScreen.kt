package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CreatorPromotion
import com.example.data.model.FeaturedListing
import com.example.data.model.InstaGrowCatalog
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCoins
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnContainer
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.VioletTertiary

@Composable
fun PromoteAndDiscoverScreen(
    profile: UserProfile,
    featuredListings: List<FeaturedListing>,
    communityPromotions: List<CreatorPromotion>,
    myPromotions: List<CreatorPromotion>,
    isBusy: Boolean,
    onLaunchPromotion: (pkgName: String, goal: String, coinsCost: Long, targetReach: Long) -> Unit,
    onTogglePromotionStatus: (CreatorPromotion) -> Unit,
    onSupportPromotion: (String) -> Unit,
    onLaunchFeaturedListing: (tierKey: String, bio: String, coinsCost: Long) -> Unit,
    onVisitFeaturedProfile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Featured", "Campaigns", "Launch")

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        modifier = Modifier.testTag("promote_tab_${label.lowercase()}")
                    ) {
                        Text(label)
                    }
                }
            }

            when (selectedTab) {
                0 -> FeaturedCreatorsTab(
                    featuredListings = featuredListings,
                    onVisitProfile = onVisitFeaturedProfile,
                    onGoToLaunch = { selectedTab = 2 }
                )
                1 -> CampaignsTab(
                    myPromotions = myPromotions,
                    communityPromotions = communityPromotions,
                    currentUid = profile.userId,
                    isBusy = isBusy,
                    onToggleStatus = onTogglePromotionStatus,
                    onSupportPromotion = onSupportPromotion,
                    onGoToLaunch = { selectedTab = 2 }
                )
                else -> LaunchCampaignTab(
                    profile = profile,
                    isBusy = isBusy,
                    onLaunchPromotion = { name, goal, cost, reach ->
                        onLaunchPromotion(name, goal, cost, reach)
                        selectedTab = 1
                    },
                    onLaunchFeatured = { tierKey, bio, cost ->
                        onLaunchFeaturedListing(tierKey, bio, cost)
                        selectedTab = 0
                    }
                )
            }
        }
    }
}

@Composable
private fun FeaturedCreatorsTab(
    featuredListings: List<FeaturedListing>,
    onVisitProfile: (String) -> Unit,
    onGoToLaunch: () -> Unit
) {
    val context = LocalContext.current
    var selectedNiche by remember { mutableStateOf("All") }
    val niches = remember { listOf("All") + InstaGrowCatalog.niches }
    val filtered = remember(featuredListings, selectedNiche) {
        if (selectedNiche == "All") featuredListings
        else featuredListings.filter { it.niche == selectedNiche }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Featured Creators",
                subtitle = "Discover genuine creators and spotlight your own handle",
                actionText = "Get Featured",
                onActionClick = onGoToLaunch
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(niches) { niche ->
                    FilterChip(
                        selected = selectedNiche == niche,
                        onClick = { selectedNiche = niche },
                        label = { Text(niche) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Stars,
                    title = "No Featured Creators Yet",
                    message = "Be the first creator in this category to pin your profile using your earned coins!"
                )
            }
        } else {
            items(filtered, key = { it.id }) { listing ->
                val isTopTier = listing.tier == "TOP_CREATOR_72H"
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isTopTier) 3.dp else 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            if (isTopTier) listOf(GoldBright, CoralPrimary)
                                            else listOf(CoralPrimary, VioletTertiary)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = listing.displayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "@${listing.instagramHandle}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isTopTier) {
                                        Icon(
                                            Icons.Rounded.Verified,
                                            contentDescription = "Top Creator",
                                            tint = GoldBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${listing.niche} • ${listing.followersLabel} followers",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = if (isTopTier) "Top Pin" else "Featured",
                                containerColor = if (isTopTier) GoldContainer else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (isTopTier) GoldOnContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Text(
                            text = listing.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${listing.profileClicks} organic visits",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilledTonalButton(
                                onClick = {
                                    onVisitProfile(listing.id)
                                    val igUrl = "https://www.instagram.com/${listing.instagramHandle}/"
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(igUrl)))
                                    }
                                },
                                modifier = Modifier.testTag("visit_featured_${listing.id}")
                            ) {
                                Text("Visit IG")
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Open Instagram profile",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampaignsTab(
    myPromotions: List<CreatorPromotion>,
    communityPromotions: List<CreatorPromotion>,
    currentUid: String,
    isBusy: Boolean,
    onToggleStatus: (CreatorPromotion) -> Unit,
    onSupportPromotion: (String) -> Unit,
    onGoToLaunch: () -> Unit
) {
    val otherPromos = remember(communityPromotions, currentUid) {
        communityPromotions.filter { it.userId != currentUid }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "My Creator Promotions",
                subtitle = "Track reach and pause or resume campaigns anytime",
                actionText = "New Boost",
                onActionClick = onGoToLaunch
            )
        }

        if (myPromotions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Campaign,
                    title = "No Active Promotions",
                    message = "Launch a Creator Promotion in the Launch tab using your earned coins!"
                )
            }
        } else {
            items(myPromotions, key = { "mine_${it.id}" }) { promo ->
                val progress = if (promo.targetReach > 0L) {
                    (promo.currentReach.toFloat() / promo.targetReach.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(promo.packageName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "@${promo.instagramHandle} • ${promo.goal}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = promo.status,
                                containerColor = if (promo.status == "ACTIVE") MintContainer else GoldContainer,
                                contentColor = if (promo.status == "ACTIVE") MintSuccess else GoldOnContainer
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${promo.currentReach} / ${promo.targetReach} reach",
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (promo.status == "ACTIVE" || promo.status == "PAUSED") {
                                OutlinedButton(
                                    onClick = { onToggleStatus(promo) },
                                    enabled = !isBusy
                                ) {
                                    Icon(
                                        imageVector = if (promo.status == "ACTIVE") Icons.Rounded.PauseCircle else Icons.Rounded.PlayCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (promo.status == "ACTIVE") "Pause" else "Resume")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            SectionHeader(
                title = "Community Promotions",
                subtitle = "Support fellow creators growing organically"
            )
        }

        if (otherPromos.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.RocketLaunch,
                    title = "Community Feed Quiet",
                    message = "Active promotions from other creators will appear here."
                )
            }
        } else {
            items(otherPromos, key = { "comm_${it.id}" }) { promo ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "@${promo.instagramHandle}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${promo.niche} • ${promo.goal}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { onSupportPromotion(promo.id) },
                            enabled = !isBusy
                        ) {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = "Support creator",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Boost (${promo.currentReach})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LaunchCampaignTab(
    profile: UserProfile,
    isBusy: Boolean,
    onLaunchPromotion: (pkgName: String, goal: String, coinsCost: Long, targetReach: Long) -> Unit,
    onLaunchFeatured: (tierKey: String, bio: String, coinsCost: Long) -> Unit
) {
    var selectedPkgIndex by remember { mutableIntStateOf(0) }
    var promoGoal by remember { mutableStateOf("Check out my daily ${profile.niche} Reels!") }
    var selectedTierIndex by remember { mutableIntStateOf(0) }
    var featuredBio by remember { mutableStateOf("Sharing authentic ${profile.niche} inspiration daily.") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Spend Coins on Creator Promotion",
                subtitle = "Available Balance: ${formatCoins(profile.coinsBalance)} coins"
            )
        }

        items(InstaGrowCatalog.promotionPackages.size) { index ->
            val pkg = InstaGrowCatalog.promotionPackages[index]
            val selected = selectedPkgIndex == index
            Card(
                onClick = { selectedPkgIndex = index },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pkg.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${pkg.subtitle} • Target ${pkg.targetReach} reach",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = "${pkg.coinsCost} Coins",
                        containerColor = GoldContainer,
                        contentColor = GoldOnContainer
                    )
                }
            }
        }

        item {
            val activePkg = InstaGrowCatalog.promotionPackages[selectedPkgIndex]
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = promoGoal,
                    onValueChange = { promoGoal = it.take(100) },
                    label = { Text("Campaign Headline / Goal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onLaunchPromotion(
                            activePkg.name,
                            promoGoal,
                            activePkg.coinsCost,
                            activePkg.targetReach
                        )
                    },
                    enabled = !isBusy && profile.coinsBalance >= activePkg.coinsCost && promoGoal.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("launch_promotion_button")
                ) {
                    Text(
                        if (profile.coinsBalance >= activePkg.coinsCost)
                            "Launch ${activePkg.name} (${activePkg.coinsCost} Coins)"
                        else
                            "Need ${activePkg.coinsCost - profile.coinsBalance} more coins"
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            SectionHeader(
                title = "Pin a Featured Profile Listing",
                subtitle = "Appear at the top of the Discover Featured Creators directory"
            )
        }

        items(InstaGrowCatalog.featuredTiers.size) { index ->
            val tier = InstaGrowCatalog.featuredTiers[index]
            val selected = selectedTierIndex == index
            Card(
                onClick = { selectedTierIndex = index },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) GoldContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tier.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${tier.durationLabel} • ${tier.highlight}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = "${tier.coinsCost} Coins",
                        containerColor = GoldContainer,
                        contentColor = GoldOnContainer
                    )
                }
            }
        }

        item {
            val activeTier = InstaGrowCatalog.featuredTiers[selectedTierIndex]
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = featuredBio,
                    onValueChange = { featuredBio = it.take(160) },
                    label = { Text("Creator Spotlight Pitch") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onLaunchFeatured(activeTier.tierKey, featuredBio, activeTier.coinsCost)
                    },
                    enabled = !isBusy && profile.coinsBalance >= activeTier.coinsCost && featuredBio.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("launch_featured_button")
                ) {
                    Text(
                        if (profile.coinsBalance >= activeTier.coinsCost)
                            "Pin Featured Listing (${activeTier.coinsCost} Coins)"
                        else
                            "Need ${activeTier.coinsCost - profile.coinsBalance} more coins"
                    )
                }
            }
        }
    }
}
