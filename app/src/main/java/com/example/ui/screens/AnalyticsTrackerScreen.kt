package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AddChart
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.UserProfile
import com.example.data.repository.InstaGrowRepository
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.VioletTertiary
import java.util.Locale

@Composable
fun AnalyticsTrackerScreen(
    profile: UserProfile,
    snapshots: List<AnalyticsSnapshot>,
    isBusy: Boolean,
    onLogSnapshot: (followers: Long, avgLikes: Long, avgViews: Long, dateLabel: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showLogDialog by remember { mutableStateOf(false) }
    val latest = snapshots.lastOrNull()
    val previous = if (snapshots.size >= 2) snapshots[snapshots.size - 2] else null
    val followerDelta = if (latest != null && previous != null) latest.followers - previous.followers else 0L

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "@${profile.instagramHandle} Tracker",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Track followers, likes & reel views without IG passwords",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showLogDialog = true },
                        modifier = Modifier.testTag("open_log_analytics_button")
                    ) {
                        Icon(
                            Icons.Rounded.AddChart,
                            contentDescription = "Log stats",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Log Stats")
                    }
                }
            }

            // KPI Summary Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnalyticsKpiCard(
                        icon = Icons.Rounded.Group,
                        label = "Followers",
                        value = InstaGrowRepository.formatCompactNumber(latest?.followers ?: profile.followersCount),
                        badgeText = if (followerDelta >= 0) "+$followerDelta" else "$followerDelta",
                        tint = CoralPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsKpiCard(
                        icon = Icons.Rounded.Favorite,
                        label = "Avg Likes",
                        value = InstaGrowRepository.formatCompactNumber(latest?.avgLikes ?: 0L),
                        badgeText = "${String.format(Locale.US, "%.1f", latest?.engagementRate ?: 0.0)}% Eng",
                        tint = VioletTertiary,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsKpiCard(
                        icon = Icons.Rounded.Visibility,
                        label = "Avg Views",
                        value = InstaGrowRepository.formatCompactNumber(latest?.avgViews ?: 0L),
                        badgeText = "${snapshots.size} logs",
                        tint = GoldBright,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (snapshots.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.AddChart,
                        title = "Start Your Profile Tracker",
                        message = "Tap \"Log Stats\" to record your current Instagram followers, average likes, and reel views to unlock visual growth charts."
                    )
                }
            } else {
                // Followers Growth Chart
                item {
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
                                Text("Followers Growth Curve", style = MaterialTheme.typography.titleMedium)
                                StatusPill(
                                    text = "${snapshots.size} Snapshots",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            FollowersLineChart(
                                snapshots = snapshots.takeLast(10),
                                lineColor = CoralPrimary,
                                gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = snapshots.takeLast(10).first().dateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = snapshots.takeLast(10).last().dateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Likes & Views Comparison Bar Chart
                item {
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
                                Text("Likes vs Views Trend", style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(
                                        text = "Likes",
                                        containerColor = VioletTertiary.copy(alpha = 0.16f),
                                        contentColor = VioletTertiary
                                    )
                                    StatusPill(
                                        text = "Views",
                                        containerColor = GoldBright.copy(alpha = 0.2f),
                                        contentColor = Color(0xFF92400E)
                                    )
                                }
                            }
                            LikesViewsBarChart(
                                snapshots = snapshots.takeLast(6),
                                likesColor = VioletTertiary,
                                viewsColor = GoldBright
                            )
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Snapshot History",
                        subtitle = "Most recent tracked Instagram metrics"
                    )
                }

                items(snapshots.reversed(), key = { it.id }) { snap ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(snap.dateLabel, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${InstaGrowRepository.formatCompactNumber(snap.followers)} followers • ${snap.avgLikes} likes • ${snap.avgViews} views",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = "${String.format(Locale.US, "%.1f", snap.engagementRate)}%",
                                containerColor = MintContainer,
                                contentColor = MintSuccess
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        var followersText by remember { mutableStateOf((latest?.followers ?: profile.followersCount).toString()) }
        var likesText by remember { mutableStateOf((latest?.avgLikes ?: 120L).toString()) }
        var viewsText by remember { mutableStateOf((latest?.avgViews ?: 850L).toString()) }
        var labelText by remember { mutableStateOf(InstaGrowRepository.todayShortLabel()) }

        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text("Log Public IG Metrics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it.take(20) },
                        label = { Text("Date Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = followersText,
                        onValueChange = { followersText = it.filter(Char::isDigit).take(9) },
                        label = { Text("Followers Count") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = likesText,
                        onValueChange = { likesText = it.filter(Char::isDigit).take(9) },
                        label = { Text("Average Post Likes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = viewsText,
                        onValueChange = { viewsText = it.filter(Char::isDigit).take(9) },
                        label = { Text("Average Reel / Story Views") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onLogSnapshot(
                            followersText.toLongOrNull() ?: 0L,
                            likesText.toLongOrNull() ?: 0L,
                            viewsText.toLongOrNull() ?: 0L,
                            labelText
                        )
                        showLogDialog = false
                    },
                    enabled = !isBusy
                ) {
                    Text("Save Snapshot")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AnalyticsKpiCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    badgeText: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            StatusPill(
                text = badgeText,
                containerColor = tint.copy(alpha = 0.14f),
                contentColor = tint
            )
        }
    }
}

@Composable
private fun FollowersLineChart(
    snapshots: List<AnalyticsSnapshot>,
    lineColor: Color,
    gridColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
    ) {
        val values = snapshots.map { it.followers.toFloat() }
        val minVal = (values.minOrNull() ?: 0f) * 0.92f
        val maxVal = (values.maxOrNull() ?: 100f).coerceAtLeast(minVal + 10f)
        val range = (maxVal - minVal).coerceAtLeast(1f)

        // Subtle horizontal grid lines
        repeat(4) { i ->
            val y = size.height * (i / 3f)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val points = if (values.size == 1) {
            listOf(
                Offset(0f, size.height * 0.5f),
                Offset(size.width, size.height * 0.5f)
            )
        } else {
            values.mapIndexed { idx, v ->
                val x = (idx.toFloat() / (values.size - 1).toFloat()) * size.width
                val y = size.height - ((v - minVal) / range) * (size.height * 0.84f) - (size.height * 0.08f)
                Offset(x, y)
            }
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val midX = (prev.x + curr.x) / 2f
                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.01f))
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        points.forEach { pt ->
            drawCircle(color = Color.White, radius = 5.dp.toPx(), center = pt)
            drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun LikesViewsBarChart(
    snapshots: List<AnalyticsSnapshot>,
    likesColor: Color,
    viewsColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
    ) {
        val maxVal = snapshots.maxOfOrNull { maxOf(it.avgLikes, it.avgViews) }?.toFloat()?.coerceAtLeast(1f) ?: 1f
        val groupWidth = size.width / snapshots.size.coerceAtLeast(1)
        val barWidth = (groupWidth * 0.28f).coerceAtMost(24.dp.toPx())
        val gap = 4.dp.toPx()

        snapshots.forEachIndexed { index, snap ->
            val centerX = groupWidth * index + groupWidth / 2f
            val likesHeight = (snap.avgLikes.toFloat() / maxVal) * (size.height * 0.9f)
            val viewsHeight = (snap.avgViews.toFloat() / maxVal) * (size.height * 0.9f)

            drawRoundRect(
                color = likesColor,
                topLeft = Offset(centerX - barWidth - gap / 2f, size.height - likesHeight),
                size = Size(barWidth, likesHeight.coerceAtLeast(4f)),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawRoundRect(
                color = viewsColor,
                topLeft = Offset(centerX + gap / 2f, size.height - viewsHeight),
                size = Size(barWidth, viewsHeight.coerceAtLeast(4f)),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
        }
    }
}
