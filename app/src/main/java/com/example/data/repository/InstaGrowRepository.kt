package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.AppNotification
import com.example.data.model.CoinTransaction
import com.example.data.model.CreatorPromotion
import com.example.data.model.FeaturedListing
import com.example.data.model.InstaGrowCatalog
import com.example.data.model.NotificationCategory
import com.example.data.model.RewardTask
import com.example.data.model.SupportTicket
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

sealed interface UserProfileLookup {
    data object Loading : UserProfileLookup
    data object NotCreated : UserProfileLookup
    data class Found(val profile: UserProfile) : UserProfileLookup
}

class InstaGrowRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeUserProfile(userId: String): Flow<UserProfileLookup> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        UserProfileLookup.NotCreated
                    } else {
                        val profile = snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        if (profile != null) UserProfileLookup.Found(profile) else UserProfileLookup.NotCreated
                    }
                }
                .logFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    fun observeIsAdmin(userId: String): Flow<Boolean> = flow {
        val user = auth.currentUser
        val bootstrapped = user != null &&
            user.isEmailVerified &&
            user.email.equals(ADMIN_EMAIL, ignoreCase = true)
        if (bootstrapped) {
            emit(true)
            return@flow
        }
        val path = "admins/$userId"
        emitAll(
            db.collection("admins").document(userId)
                .snapshots()
                .map { it.exists() }
                .catch { emit(false) }
        )
    }

    fun observeTransactions(userId: String): Flow<List<CoinTransaction>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CoinTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeAnalyticsSnapshots(userId: String): Flow<List<AnalyticsSnapshot>> = flow {
        val path = "users/$userId/analytics_snapshots"
        emitAll(
            db.collection("users").document(userId).collection("analytics_snapshots")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AnalyticsSnapshot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeMyPromotions(userId: String): Flow<List<CreatorPromotion>> = flow {
        val path = "promotions"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CreatorPromotion::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeCommunityPromotions(userId: String): Flow<List<CreatorPromotion>> = flow {
        val path = "promotions"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CreatorPromotion::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeFeaturedListings(userId: String): Flow<List<FeaturedListing>> = flow {
        val path = "featured_listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "FEATURED")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FeaturedListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeMySupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val path = "support_tickets"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeActiveRewardTasks(userId: String): Flow<List<RewardTask>> = flow {
        val path = "reward_tasks"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RewardTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun createUserProfile(
        usernameRaw: String,
        instagramHandleRaw: String,
        niche: String,
        followersCount: Long,
        referralCodeInputRaw: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val username = usernameRaw.trim().take(30)
            val igHandle = instagramHandleRaw.trim().removePrefix("@").take(30)
            val cleanNiche = niche.trim().ifBlank { "Lifestyle" }.take(30)
            require(username.length in 3..30) { "Username must be 3 to 30 characters" }
            require(igHandle.length in 1..30) { "Instagram handle must be 1 to 30 characters" }

            val ownReferralCode = ("IG" + uid.take(6).uppercase(Locale.US)).take(20)
            val refInput = referralCodeInputRaw.trim().uppercase(Locale.US).take(20)
            val hasReferralBonus = refInput.length >= 4 && refInput != ownReferralCode
            val initialCoins = if (hasReferralBonus) 150L else 50L
            val safeFollowers = followersCount.coerceIn(0L, 2_000_000_000L)

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val batch = db.batch()

            batch.set(
                userRef,
                mapOf(
                    "userId" to uid,
                    "username" to username,
                    "instagramHandle" to igHandle,
                    "niche" to cleanNiche,
                    "coinsBalance" to initialCoins,
                    "totalCoinsEarned" to initialCoins,
                    "totalCoinsSpent" to 0L,
                    "dailyStreak" to 0L,
                    "lastDailyClaimDay" to "",
                    "referralCode" to ownReferralCode,
                    "referredBy" to if (hasReferralBonus) refInput else "",
                    "completedTaskIds" to emptyList<String>(),
                    "followersCount" to safeFollowers,
                    "accountStatus" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val txRef = userRef.collection("transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to TransactionType.WELCOME_BONUS.name,
                    "amount" to 50L,
                    "title" to "Creator Welcome Bonus",
                    "description" to "Starter coins for joining InstaGrow Coins",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            if (hasReferralBonus) {
                val refTx = userRef.collection("transactions").document()
                batch.set(
                    refTx,
                    mapOf(
                        "userId" to uid,
                        "type" to TransactionType.REFERRAL_BONUS.name,
                        "amount" to 100L,
                        "title" to "Referral Signup Bonus",
                        "description" to "Joined with friend code $refInput",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val notifRef = userRef.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Welcome to InstaGrow Coins!",
                    "message" to "You started with $initialCoins free coins. Claim your Day 1 reward now!",
                    "category" to NotificationCategory.REWARD.name,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (safeFollowers > 0L) {
                val snapRef = userRef.collection("analytics_snapshots").document()
                batch.set(
                    snapRef,
                    mapOf(
                        "userId" to uid,
                        "dateLabel" to todayShortLabel(),
                        "followers" to safeFollowers,
                        "avgLikes" to (safeFollowers * 0.06).toLong().coerceAtLeast(1L),
                        "avgViews" to (safeFollowers * 0.35).toLong().coerceAtLeast(1L),
                        "engagementRate" to 6.0,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCreatorProfile(
        usernameRaw: String,
        instagramHandleRaw: String,
        niche: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val username = usernameRaw.trim().take(30)
            val igHandle = instagramHandleRaw.trim().removePrefix("@").take(30)
            require(username.length in 3..30) { "Username must be 3 to 30 characters" }
            require(igHandle.length in 1..30) { "Instagram handle must be 1 to 30 characters" }

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf(
                    "username" to username,
                    "instagramHandle" to igHandle,
                    "niche" to niche.trim().ifBlank { "Lifestyle" }.take(30),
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

    suspend fun claimDailyReward(profile: UserProfile): Result<Long> {
        var path = "users"
        return try {
            val uid = requireUserId()
            check(profile.accountStatus == "ACTIVE") { "Account is currently suspended." }
            val today = todayKey()
            check(profile.lastDailyClaimDay != today) { "Today's daily reward has already been claimed!" }

            val nextStreak = if (profile.lastDailyClaimDay == yesterdayKey()) {
                profile.dailyStreak + 1L
            } else {
                1L
            }
            val rewardIndex = ((nextStreak - 1L) % InstaGrowCatalog.dailyStreakRewards.size).toInt()
            val reward = InstaGrowCatalog.dailyStreakRewards[rewardIndex]

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coinsBalance" to FieldValue.increment(reward),
                    "totalCoinsEarned" to FieldValue.increment(reward),
                    "dailyStreak" to nextStreak,
                    "lastDailyClaimDay" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("transactions").document(),
                mapOf(
                    "userId" to uid,
                    "type" to TransactionType.DAILY_REWARD.name,
                    "amount" to reward,
                    "title" to "Day $nextStreak Daily Check-In",
                    "description" to "Claimed daily login streak reward",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("notifications").document(),
                mapOf(
                    "userId" to uid,
                    "title" to "+$reward Daily Coins Claimed!",
                    "message" to "You're on a $nextStreak-day streak. Come back tomorrow for even more coins!",
                    "category" to NotificationCategory.REWARD.name,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeActivity(
        profile: UserProfile,
        taskId: String,
        title: String,
        rewardCoins: Long
    ): Result<Long> {
        var path = "users"
        return try {
            val uid = requireUserId()
            check(profile.accountStatus == "ACTIVE") { "Account is currently suspended." }
            check(!profile.completedTaskIds.contains(taskId)) { "Activity already completed." }
            check(profile.completedTaskIds.size < 50) { "Maximum tracked activities reached." }

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coinsBalance" to FieldValue.increment(rewardCoins),
                    "totalCoinsEarned" to FieldValue.increment(rewardCoins),
                    "completedTaskIds" to FieldValue.arrayUnion(taskId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("transactions").document(),
                mapOf(
                    "userId" to uid,
                    "type" to TransactionType.TASK_REWARD.name,
                    "amount" to rewardCoins,
                    "title" to title.take(100),
                    "description" to "Completed creator growth activity",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("notifications").document(),
                mapOf(
                    "userId" to uid,
                    "title" to "+$rewardCoins Coins Earned",
                    "message" to "Reward credited for \"$title\".",
                    "category" to NotificationCategory.REWARD.name,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(rewardCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(profile: UserProfile, codeRaw: String): Result<Long> {
        var path = "users"
        return try {
            val uid = requireUserId()
            check(profile.accountStatus == "ACTIVE") { "Account is currently suspended." }
            check(profile.referredBy.isBlank()) { "You have already redeemed a referral code." }
            val code = codeRaw.trim().uppercase(Locale.US).take(20)
            require(code.length in 4..20) { "Referral code must be 4 to 20 characters" }
            require(code != profile.referralCode) { "You cannot redeem your own referral code" }

            val bonus = 150L
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coinsBalance" to FieldValue.increment(bonus),
                    "totalCoinsEarned" to FieldValue.increment(bonus),
                    "referredBy" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("transactions").document(),
                mapOf(
                    "userId" to uid,
                    "type" to TransactionType.REFERRAL_BONUS.name,
                    "amount" to bonus,
                    "title" to "Referral Bonus ($code)",
                    "description" to "Redeemed creator invite code",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("notifications").document(),
                mapOf(
                    "userId" to uid,
                    "title" to "+$bonus Referral Bonus!",
                    "message" to "Code $code applied. Coins added to your wallet!",
                    "category" to NotificationCategory.REWARD.name,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(bonus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logAnalyticsSnapshot(
        followers: Long,
        avgLikes: Long,
        avgViews: Long,
        dateLabelRaw: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(followers in 0L..2_000_000_000L) { "Invalid followers count" }
            require(avgLikes in 0L..2_000_000_000L) { "Invalid likes count" }
            require(avgViews in 0L..2_000_000_000L) { "Invalid views count" }

            val label = dateLabelRaw.trim().ifBlank { todayShortLabel() }.take(20)
            val rate = if (followers > 0L) {
                (((avgLikes.toDouble() / followers.toDouble()) * 100.0) * 100.0).roundToInt() / 100.0
            } else {
                0.0
            }.coerceIn(0.0, 100.0)

            val userRef = db.collection("users").document(uid)
            val snapRef = userRef.collection("analytics_snapshots").document()
            path = snapRef.path
            val batch = db.batch()
            batch.set(
                snapRef,
                mapOf(
                    "userId" to uid,
                    "dateLabel" to label,
                    "followers" to followers,
                    "avgLikes" to avgLikes,
                    "avgViews" to avgViews,
                    "engagementRate" to rate,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "followersCount" to followers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun launchPromotion(
        profile: UserProfile,
        pkgName: String,
        goalRaw: String,
        coinsCost: Long,
        targetReach: Long
    ): Result<Unit> {
        var path = "promotions"
        return try {
            val uid = requireUserId()
            check(profile.accountStatus == "ACTIVE") { "Account is currently suspended." }
            check(profile.coinsBalance >= coinsCost) { "Not enough coins for this promotion." }
            val goal = goalRaw.trim().take(100)
            require(goal.isNotBlank()) { "Please enter a promotion goal or tagline." }

            val userRef = db.collection("users").document(uid)
            val promoRef = db.collection("promotions").document()
            path = promoRef.path
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coinsBalance" to FieldValue.increment(-coinsCost),
                    "totalCoinsSpent" to FieldValue.increment(coinsCost),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                promoRef,
                mapOf(
                    "userId" to uid,
                    "instagramHandle" to profile.instagramHandle,
                    "displayName" to profile.username,
                    "niche" to profile.niche,
                    "packageName" to pkgName.take(50),
                    "goal" to goal,
                    "coinsSpent" to coinsCost,
                    "targetReach" to targetReach,
                    "currentReach" to 0L,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("transactions").document(),
                mapOf(
                    "userId" to uid,
                    "type" to TransactionType.PROMOTION_SPEND.name,
                    "amount" to -coinsCost,
                    "title" to pkgName.take(100),
                    "description" to "Launched promotion for @${profile.instagramHandle}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("notifications").document(),
                mapOf(
                    "userId" to uid,
                    "title" to "Promotion Live!",
                    "message" to "Your $pkgName campaign for @${profile.instagramHandle} is now active.",
                    "category" to NotificationCategory.PROMOTION.name,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePromotionStatus(promotion: CreatorPromotion): Result<Unit> {
        val path = "promotions/${promotion.id}"
        return try {
            requireUserId()
            val nextStatus = if (promotion.status == "ACTIVE") "PAUSED" else "ACTIVE"
            db.document(path).update(
                mapOf(
                    "status" to nextStatus,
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

    suspend fun supportCommunityPromotion(promotionId: String): Result<Unit> {
        val path = "promotions/$promotionId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "currentReach" to FieldValue.increment(1L),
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

    suspend fun launchFeaturedListing(
        profile: UserProfile,
        tierKey: String,
        bioRaw: String,
        coinsCost: Long
    ): Result<Unit> {
        var path = "featured_listings"
        return try {
            val uid = requireUserId()
            check(profile.accountStatus == "ACTIVE") { "Account is currently suspended." }
            check(profile.coinsBalance >= coinsCost) { "Not enough coins for this featured listing." }
            val bio = bioRaw.trim().take(160)
            require(bio.isNotBlank()) { "Please write a short spotlight bio." }

            val userRef = db.collection("users").document(uid)
            val listingRef = db.collection("featured_listings").document()
            path = listingRef.path
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coinsBalance" to FieldValue.increment(-coinsCost),
                    "totalCoinsSpent" to FieldValue.increment(coinsCost),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                listingRef,
                mapOf(
                    "userId" to uid,
                    "instagramHandle" to profile.instagramHandle,
                    "displayName" to profile.username,
                    "niche" to profile.niche,
                    "bio" to bio,
                    "followersLabel" to formatCompactNumber(profile.followersCount),
                    "tier" to tierKey,
                    "coinsSpent" to coinsCost,
                    "profileClicks" to 0L,
                    "status" to "FEATURED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("transactions").document(),
                mapOf(
                    "userId" to uid,
                    "type" to TransactionType.FEATURED_SPEND.name,
                    "amount" to -coinsCost,
                    "title" to "Featured Creator Listing",
                    "description" to "Pinned @${profile.instagramHandle} in Discover",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("notifications").document(),
                mapOf(
                    "userId" to uid,
                    "title" to "You're Featured!",
                    "message" to "@${profile.instagramHandle} is now live in Featured Creators.",
                    "category" to NotificationCategory.PROMOTION.name,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordFeaturedProfileVisit(listingId: String): Result<Unit> {
        val path = "featured_listings/$listingId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "profileClicks" to FieldValue.increment(1L),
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

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "notifications"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
            path = ref.path
            ref.update(
                mapOf(
                    "read" to true,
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

    suspend fun markAllNotificationsRead(unreadIds: List<String>): Result<Unit> {
        if (unreadIds.isEmpty()) return Result.success(Unit)
        var path = "notifications"
        return try {
            val uid = requireUserId()
            path = "users/$uid/notifications"
            val batch = db.batch()
            unreadIds.take(50).forEach { id ->
                val ref = db.collection("users").document(uid)
                    .collection("notifications").document(id)
                batch.update(
                    ref,
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportTicket(
        username: String,
        subjectRaw: String,
        category: String,
        messageRaw: String
    ): Result<Unit> {
        var path = "support_tickets"
        return try {
            val uid = requireUserId()
            val subject = subjectRaw.trim().take(100)
            val message = messageRaw.trim().take(1000)
            require(subject.length >= 3) { "Subject must be at least 3 characters" }
            require(message.length >= 5) { "Message must be at least 5 characters" }

            val ref = db.collection("support_tickets").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "username" to username.take(30).ifBlank { "creator" },
                    "subject" to subject,
                    "category" to category.take(40).ifBlank { "General" },
                    "message" to message,
                    "status" to "OPEN",
                    "adminReply" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val ADMIN_EMAIL = "sujitkumarrout46@gmail.com"

        fun todayKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun yesterdayKey(): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -1)
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }

        fun todayShortLabel(): String =
            SimpleDateFormat("MMM d", Locale.US).format(Date())

        fun formatCompactNumber(value: Long): String = when {
            value >= 1_000_000L -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
            value >= 1_000L -> String.format(Locale.US, "%.1fK", value / 1_000.0)
            else -> value.toString()
        }
    }
}
