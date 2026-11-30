package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CreatorPromotion
import com.example.data.model.InstaGrowCatalog
import com.example.data.model.RewardTask
import com.example.data.model.UserProfile
import com.example.data.repository.InstaGrowRepository
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCoins
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnContainer
import com.example.ui.theme.MidnightHero
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintSuccess

@Composable
fun DashboardScreen(
    profile: UserProfile,
    tasks: List<RewardTask>,
    myPromotions: List<CreatorPromotion>,
    isBusy: Boolean,
    onClaimDailyReward: () -> Unit,
    onCompleteActivity: (RewardTask) -> Unit,
    onApplyReferralCode: (String) -> Unit,
    onNavigateToPromote: () -> Unit,
    onNavigateToTracker: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val today = remember { InstaGrowRepository.todayKey() }
    val alreadyClaimedToday = profile.lastDailyClaimDay == today
    val activePromoCount = myPromotions.count { it.status == "ACTIVE" }
    var showReferralDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Hero Growth Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_growth),
                            contentDescription = stringResource(R.string.cd_hero_banner),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MidnightHero.copy(alpha = 0.92f),
                                            MidnightHero.copy(alpha = 0.60f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Hey, @${profile.instagramHandle}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${profile.niche} Creator",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                                StatusPill(
                                    text = "${profile.dailyStreak}-Day Streak",
                                    containerColor = GoldBright.copy(alpha = 0.24f),
                                    contentColor = Color.White
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HeroMetricBox(
                                    label = "Coin Balance",
                                    value = formatCoins(profile.coinsBalance),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(onClick = onNavigateToWallet)
                                )
                                HeroMetricBox(
                                    label = "Followers",
                                    value = InstaGrowRepository.formatCompactNumber(profile.followersCount),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(onClick = onNavigateToTracker)
                                )
                                HeroMetricBox(
                                    label = "Active Boosts",
                                    value = activePromoCount.toString(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(onClick = onNavigateToPromote)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Daily Rewards 7-Day Streak Card
            item {
                DailyRewardsCard(
                    streak = profile.dailyStreak,
                    alreadyClaimedToday = alreadyClaimedToday,
                    isBusy = isBusy,
                    onClaimClick = onClaimDailyReward
                )
            }

            // 3. Quick Actions
            item {
                SectionHeader(title = "Quick Creator Actions")
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.Campaign,
                        title = "Promote",
                        subtitle = "Boost Reach",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconColor = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateToPromote,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_promote")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Stars,
                        title = "Featured",
                        subtitle = "Get Pinned",
                        containerColor = GoldContainer,
                        iconColor = GoldOnContainer,
                        onClick = onNavigateToPromote,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_featured")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.AutoGraph,
                        title = "Tracker",
                        subtitle = "IG Stats",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        iconColor = MaterialTheme.colorScheme.tertiary,
                        onClick = onNavigateToTracker,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_tracker")
                    )
                }
            }

            // 4. Earn Free Coins Activities
            item {
                SectionHeader(
                    title = "Earn Free Coins",
                    subtitle = "Complete simple creator activities to grow your balance"
                )
            }

            items(tasks, key = { it.id }) { task ->
                val isCompleted = profile.completedTaskIds.contains(task.id)
                ActivityTaskCard(
                    task = task,
                    completed = isCompleted,
                    isBusy = isBusy,
                    onComplete = { onCompleteActivity(task) }
                )
            }

            // 5. Refer & Earn Program Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_referral_gift),
                                contentDescription = stringResource(R.string.cd_referral_gift),
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(MaterialTheme.shapes.medium),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Refer & Earn +150 Coins",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Share your creator invite code with friends. They start with bonus coins too!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "YOUR REFERRAL CODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = profile.referralCode,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(profile.referralCode))
                                            onShowToast("Copied referral code ${profile.referralCode}")
                                        },
                                        modifier = Modifier.testTag("copy_referral_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy code",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy")
                                    }
                                    Button(
                                        onClick = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Join InstaGrow Coins to grow your Instagram organically! Use my invite code ${profile.referralCode} for 150 free bonus coins."
                                                )
                                            }
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, "Share Referral Code")
                                            )
                                        },
                                        modifier = Modifier.testTag("share_referral_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Share,
                                            contentDescription = "Share code",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Share")
                                    }
                                }
                            }
                        }

                        if (profile.referredBy.isBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            TextButton(
                                onClick = { showReferralDialog = true },
                                modifier = Modifier.testTag("open_redeem_referral_button")
                            ) {
                                Icon(
                                    Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Have a friend's invite code? Redeem +150 Coins")
                            }
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Redeemed invite code: ${profile.referredBy}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MintSuccess
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showReferralDialog) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReferralDialog = false },
            title = { Text("Redeem Invite Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter a fellow creator's referral code to receive +150 bonus coins.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.uppercase().take(20) },
                        label = { Text("Referral Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onApplyReferralCode(codeInput)
                        showReferralDialog = false
                    },
                    enabled = codeInput.trim().length >= 4 && !isBusy
                ) {
                    Text("Claim +150 Coins")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReferralDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun HeroMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clip(MaterialTheme.shapes.medium),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
        }
    }
}

@Composable
private fun DailyRewardsCard(
    streak: Long,
    alreadyClaimedToday: Boolean,
    isBusy: Boolean,
    onClaimClick: () -> Unit
) {
    val activeDayIndex = (streak % 7L).toInt()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = "Daily streak",
                        tint = CoralPrimary
                    )
                    Column {
                        Text("Daily Login Rewards", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (alreadyClaimedToday) "Today's reward collected!" else "Check in now to grow your streak",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    text = "Day ${streak.coerceAtLeast(1L)}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(InstaGrowCatalog.dailyStreakRewards.size) { index ->
                    val reward = InstaGrowCatalog.dailyStreakRewards[index]
                    val completedCount = (streak % 7L).toInt()
                    val isDone = if (alreadyClaimedToday) {
                        index < (if (completedCount == 0 && streak > 0) 7 else completedCount)
                    } else {
                        index < completedCount
                    }
                    val isTodayTarget = !alreadyClaimedToday && index == activeDayIndex
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(
                                when {
                                    isDone -> MintContainer
                                    isTodayTarget -> GoldContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                }
                            )
                            .then(
                                if (isTodayTarget) {
                                    Modifier.border(
                                        1.5.dp,
                                        GoldBright,
                                        MaterialTheme.shapes.medium
                                    )
                                } else Modifier
                            )
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "D${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Icon(
                            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = if (isDone) MintSuccess else GoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "+$reward",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Button(
                onClick = onClaimClick,
                enabled = !alreadyClaimedToday && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("claim_daily_reward_button"),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (alreadyClaimedToday) MintSuccess else CoralPrimary
                )
            ) {
                Text(
                    if (alreadyClaimedToday) "Claimed Today — Come Back Tomorrow"
                    else "Claim +${InstaGrowCatalog.dailyStreakRewards[activeDayIndex]} Free Coins"
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = iconColor)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ActivityTaskCard(
    task: RewardTask,
    completed: Boolean,
    isBusy: Boolean,
    onComplete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (completed) MintContainer else GoldContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (completed) Icons.Rounded.TaskAlt else Icons.Rounded.MonetizationOn,
                    contentDescription = task.title,
                    tint = if (completed) MintSuccess else GoldOnContainer
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (completed) {
                StatusPill(
                    text = "Done",
                    containerColor = MintContainer,
                    contentColor = MintSuccess
                )
            } else {
                FilledTonalButton(
                    onClick = onComplete,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("complete_task_${task.id}")
                ) {
                    Text("+${task.coinReward}")
                }
            }
        }
    }
}
