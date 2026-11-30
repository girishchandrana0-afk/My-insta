package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CreatorPromotion
import com.example.data.model.FeaturedListing
import com.example.data.model.RewardTask
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCoins
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnContainer
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintSuccess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    users: List<UserProfile>,
    promotions: List<CreatorPromotion>,
    featuredListings: List<FeaturedListing>,
    tickets: List<SupportTicket>,
    rewardTasks: List<RewardTask>,
    isBusy: Boolean,
    onAdjustUserCoins: (UserProfile, Long, String) -> Unit,
    onToggleUserStatus: (UserProfile) -> Unit,
    onUpdatePromotionStatus: (String, String) -> Unit,
    onUpdateFeaturedStatus: (String, String) -> Unit,
    onReplyTicket: (SupportTicket, String, String) -> Unit,
    onCreateRewardTask: (String, String, Long, String) -> Unit,
    onToggleRewardTask: (RewardTask) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Creators", "Campaigns", "Tickets", "Tasks")
    var adjustTargetUser by remember { mutableStateOf<UserProfile?>(null) }
    var replyTargetTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var showCreateTaskDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Console") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 3) {
                FloatingActionButton(
                    onClick = { showCreateTaskDialog = true },
                    modifier = Modifier.testTag("admin_create_task_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create reward task")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                // Admin Overview KPIs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminKpiPill("Creators", users.size.toString(), Modifier.weight(1f))
                    AdminKpiPill("Promos", promotions.count { it.status == "ACTIVE" }.toString(), Modifier.weight(1f))
                    AdminKpiPill("Featured", featuredListings.count { it.status == "FEATURED" }.toString(), Modifier.weight(1f))
                    AdminKpiPill("Open Tickets", tickets.count { it.status != "RESOLVED" }.toString(), Modifier.weight(1f))
                }

                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title) }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(users, key = { it.userId }) { user ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${user.username} (@${user.instagramHandle})", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${user.niche} • ${formatCoins(user.coinsBalance)} coins",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusPill(
                                            text = user.accountStatus,
                                            containerColor = if (user.accountStatus == "ACTIVE") MintContainer else ErrorContainerLight,
                                            contentColor = if (user.accountStatus == "ACTIVE") MintSuccess else ErrorRed
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { adjustTargetUser = user },
                                            enabled = !isBusy
                                        ) {
                                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Adjust Coins")
                                        }
                                        OutlinedButton(
                                            onClick = { onToggleUserStatus(user) },
                                            enabled = !isBusy
                                        ) {
                                            Icon(
                                                if (user.accountStatus == "ACTIVE") Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (user.accountStatus == "ACTIVE") "Suspend" else "Activate")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text("Creator Promotions (${promotions.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(promotions, key = { "ap_${it.id}" }) { promo ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("@${promo.instagramHandle} — ${promo.packageName}", style = MaterialTheme.typography.titleSmall)
                                            Text("${promo.currentReach}/${promo.targetReach} reach • ${promo.goal}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        StatusPill(promo.status, GoldContainer, GoldOnContainer)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (promo.status != "ACTIVE") {
                                            TextButton(onClick = { onUpdatePromotionStatus(promo.id, "ACTIVE") }) { Text("Activate") }
                                        }
                                        if (promo.status == "ACTIVE") {
                                            TextButton(onClick = { onUpdatePromotionStatus(promo.id, "PAUSED") }) { Text("Pause") }
                                        }
                                        if (promo.status != "REMOVED") {
                                            TextButton(onClick = { onUpdatePromotionStatus(promo.id, "REMOVED") }) { Text("Remove") }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(8.dp))
                            Text("Featured Listings (${featuredListings.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(featuredListings, key = { "af_${it.id}" }) { listing ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("@${listing.instagramHandle} (${listing.tier})", style = MaterialTheme.typography.titleSmall)
                                            Text("${listing.profileClicks} clicks • ${listing.bio}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        StatusPill(listing.status, MintContainer, MintSuccess)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (listing.status != "FEATURED") {
                                            TextButton(onClick = { onUpdateFeaturedStatus(listing.id, "FEATURED") }) { Text("Feature") }
                                        }
                                        if (listing.status == "FEATURED") {
                                            TextButton(onClick = { onUpdateFeaturedStatus(listing.id, "EXPIRED") }) { Text("Expire") }
                                        }
                                        if (listing.status != "REMOVED") {
                                            TextButton(onClick = { onUpdateFeaturedStatus(listing.id, "REMOVED") }) { Text("Remove") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (tickets.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.SupportAgent,
                                    title = "No Support Tickets",
                                    message = "User support inquiries will appear here."
                                )
                            }
                        } else {
                            items(tickets, key = { it.id }) { ticket ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${ticket.subject} (@${ticket.username})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            StatusPill(
                                                ticket.status,
                                                if (ticket.status == "RESOLVED") MintContainer else GoldContainer,
                                                if (ticket.status == "RESOLVED") MintSuccess else GoldOnContainer
                                            )
                                        }
                                        Text(ticket.message, style = MaterialTheme.typography.bodySmall)
                                        if (ticket.adminReply.isNotBlank()) {
                                            Text("Reply: ${ticket.adminReply}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Button(
                                            onClick = { replyTargetTicket = ticket },
                                            enabled = !isBusy
                                        ) {
                                            Text("Respond / Update Status")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(rewardTasks, key = { it.id }) { task ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${task.title} (+${task.coinReward})", style = MaterialTheme.typography.titleSmall)
                                        Text(task.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                    OutlinedButton(onClick = { onToggleRewardTask(task) }) {
                                        Text(if (task.status == "ACTIVE") "Pause" else "Activate")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    adjustTargetUser?.let { target ->
        var deltaText by remember { mutableStateOf("100") }
        var reasonText by remember { mutableStateOf("Creator milestone bonus") }
        AlertDialog(
            onDismissRequest = { adjustTargetUser = null },
            title = { Text("Adjust Coins: @${target.username}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Current Balance: ${formatCoins(target.coinsBalance)}")
                    OutlinedTextField(
                        value = deltaText,
                        onValueChange = { deltaText = it.filter { ch -> ch.isDigit() || ch == '-' }.take(7) },
                        label = { Text("Coin Delta (e.g. 100 or -50)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it.take(200) },
                        label = { Text("Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val delta = deltaText.toLongOrNull() ?: 0L
                        if (delta != 0L) onAdjustUserCoins(target, delta, reasonText)
                        adjustTargetUser = null
                    },
                    enabled = (deltaText.toLongOrNull() ?: 0L) != 0L && !isBusy
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { adjustTargetUser = null }) { Text("Cancel") }
            }
        )
    }

    replyTargetTicket?.let { ticket ->
        var replyText by remember { mutableStateOf(ticket.adminReply) }
        var status by remember { mutableStateOf("RESOLVED") }
        AlertDialog(
            onDismissRequest = { replyTargetTicket = null },
            title = { Text("Update Ticket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("OPEN", "IN_PROGRESS", "RESOLVED").forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it.take(1000) },
                        label = { Text("Admin Reply") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReplyTicket(ticket, status, replyText)
                        replyTargetTicket = null
                    },
                    enabled = !isBusy
                ) { Text("Save Reply") }
            },
            dismissButton = {
                TextButton(onClick = { replyTargetTicket = null }) { Text("Cancel") }
            }
        )
    }

    if (showCreateTaskDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var rewardText by remember { mutableStateOf("50") }
        var category by remember { mutableStateOf("Community") }
        AlertDialog(
            onDismissRequest = { showCreateTaskDialog = false },
            title = { Text("New Reward Activity") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(80) },
                        label = { Text("Task Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it.take(200) },
                        label = { Text("Instructions") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rewardText,
                        onValueChange = { rewardText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Coins Reward (5-5000)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it.take(30) },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateRewardTask(title, desc, rewardText.toLongOrNull() ?: 50L, category)
                        showCreateTaskDialog = false
                    },
                    enabled = title.trim().length >= 2 && desc.trim().length >= 2 && !isBusy
                ) { Text("Publish Task") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateTaskDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminKpiPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
