package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val instagramHandle: String = "",
    val niche: String = "Lifestyle",
    val coinsBalance: Long = 0L,
    val totalCoinsEarned: Long = 0L,
    val totalCoinsSpent: Long = 0L,
    val dailyStreak: Long = 0L,
    val lastDailyClaimDay: String = "",
    val referralCode: String = "",
    val referredBy: String = "",
    val completedTaskIds: List<String> = emptyList(),
    val followersCount: Long = 0L,
    val accountStatus: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class TransactionType(val label: String) {
    WELCOME_BONUS("Welcome Bonus"),
    DAILY_REWARD("Daily Reward"),
    TASK_REWARD("Activity Reward"),
    REFERRAL_BONUS("Referral Bonus"),
    PROMOTION_SPEND("Creator Promotion"),
    FEATURED_SPEND("Featured Listing"),
    ADMIN_ADJUSTMENT("Admin Adjustment");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: TASK_REWARD
    }
}

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TransactionType.TASK_REWARD.name,
    val amount: Long = 0L,
    val title: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnalyticsSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateLabel: String = "",
    val followers: Long = 0L,
    val avgLikes: Long = 0L,
    val avgViews: Long = 0L,
    val engagementRate: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class NotificationCategory(val label: String) {
    REWARD("Reward"),
    PROMOTION("Promotion"),
    SYSTEM("System"),
    SUPPORT("Support");

    companion object {
        fun fromRaw(raw: String): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = NotificationCategory.REWARD.name,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorPromotion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val instagramHandle: String = "",
    val displayName: String = "",
    val niche: String = "Lifestyle",
    val packageName: String = "",
    val goal: String = "",
    val coinsSpent: Long = 0L,
    val targetReach: Long = 0L,
    val currentReach: Long = 0L,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeaturedListing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val instagramHandle: String = "",
    val displayName: String = "",
    val niche: String = "Lifestyle",
    val bio: String = "",
    val followersLabel: String = "1K",
    val tier: String = "SPOTLIGHT_24H",
    val coinsSpent: Long = 0L,
    val profileClicks: Long = 0L,
    val status: String = "FEATURED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val subject: String = "",
    val category: String = "General",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RewardTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val coinReward: Long = 25L,
    val category: String = "Community",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PromotionPackage(
    val id: String,
    val name: String,
    val subtitle: String,
    val coinsCost: Long,
    val targetReach: Long
)

data class FeaturedTierOption(
    val tierKey: String,
    val name: String,
    val durationLabel: String,
    val coinsCost: Long,
    val highlight: String
)

object InstaGrowCatalog {
    val niches = listOf(
        "Lifestyle", "Tech & AI", "Fitness", "Art & Design",
        "Food & Travel", "Fashion", "Gaming", "Education"
    )

    val dailyStreakRewards = listOf(25L, 40L, 60L, 80L, 100L, 125L, 200L)

    val promotionPackages = listOf(
        PromotionPackage(
            id = "reel_spotlight",
            name = "Reel Spotlight Boost",
            subtitle = "Boost your latest Reel across niche creator feeds",
            coinsCost = 100L,
            targetReach = 500L
        ),
        PromotionPackage(
            id = "story_shoutout",
            name = "Story Shoutout Pack",
            subtitle = "Organic story discovery with interested creators",
            coinsCost = 150L,
            targetReach = 850L
        ),
        PromotionPackage(
            id = "niche_discovery",
            name = "Niche Discovery Campaign",
            subtitle = "Targeted exposure in your exact content category",
            coinsCost = 250L,
            targetReach = 1600L
        ),
        PromotionPackage(
            id = "viral_reach_48h",
            name = "48h Creator Reach Max",
            subtitle = "High-priority organic visibility across all feeds",
            coinsCost = 400L,
            targetReach = 3000L
        )
    )

    val featuredTiers = listOf(
        FeaturedTierOption(
            tierKey = "SPOTLIGHT_24H",
            name = "24h Featured Spotlight",
            durationLabel = "24 Hours",
            coinsCost = 200L,
            highlight = "Pinned in Discover Featured Creators"
        ),
        FeaturedTierOption(
            tierKey = "TOP_CREATOR_72H",
            name = "72h Top Creator Pin",
            durationLabel = "72 Hours",
            coinsCost = 500L,
            highlight = "Gold badge & top placement for 3 days"
        )
    )

    val starterActivities = listOf(
        RewardTask(
            id = "builtin_profile_verify",
            title = "Complete Creator Bio & Niche",
            description = "Keep your public Instagram handle & niche updated",
            coinReward = 40L,
            category = "Profile",
            status = "ACTIVE"
        ),
        RewardTask(
            id = "builtin_analytics_checkin",
            title = "Log Your First IG Stats Snapshot",
            description = "Record followers, likes & views in the Tracker tab",
            coinReward = 50L,
            category = "Analytics",
            status = "ACTIVE"
        ),
        RewardTask(
            id = "builtin_community_support",
            title = "Support 3 Creators in Discover",
            description = "Explore featured profiles and boost fellow creators",
            coinReward = 60L,
            category = "Community",
            status = "ACTIVE"
        ),
        RewardTask(
            id = "builtin_organic_checklist",
            title = "Read Organic Growth Safety Guide",
            description = "Learn how hashtag & reel consistency drives real reach",
            coinReward = 35L,
            category = "Learning",
            status = "ACTIVE"
        )
    )
}
