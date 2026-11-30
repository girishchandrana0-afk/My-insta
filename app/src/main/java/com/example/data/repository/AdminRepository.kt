package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CreatorPromotion
import com.example.data.model.FeaturedListing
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

class AdminRepository(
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
            ?: throw IllegalStateException("Admin must be signed in before accessing Firestore.")

    private fun <T> Flow<T>.logAdminErrors(path: String, uid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
        }

    fun observeAllUsers(adminUid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection(path).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.coinsBalance }
                }
                .logAdminErrors(path, adminUid)
        )
    }

    fun observeAllPromotions(adminUid: String): Flow<List<CreatorPromotion>> = flow {
        val path = "promotions"
        emitAll(
            db.collection(path).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CreatorPromotion::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logAdminErrors(path, adminUid)
        )
    }

    fun observeAllFeaturedListings(adminUid: String): Flow<List<FeaturedListing>> = flow {
        val path = "featured_listings"
        emitAll(
            db.collection(path).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FeaturedListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logAdminErrors(path, adminUid)
        )
    }

    fun observeAllSupportTickets(adminUid: String): Flow<List<SupportTicket>> = flow {
        val path = "support_tickets"
        emitAll(
            db.collection(path).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logAdminErrors(path, adminUid)
        )
    }

    fun observeAllRewardTasks(adminUid: String): Flow<List<RewardTask>> = flow {
        val path = "reward_tasks"
        emitAll(
            db.collection(path).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RewardTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logAdminErrors(path, adminUid)
        )
    }

    suspend fun adjustUserCoins(
        targetUser: UserProfile,
        deltaCoins: Long,
        reasonRaw: String
    ): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            requireUserId()
            require(deltaCoins != 0L) { "Coin adjustment cannot be 0" }
            val safeDelta = if (targetUser.coinsBalance + deltaCoins < 0L) {
                -targetUser.coinsBalance
            } else {
                deltaCoins
            }
            require(safeDelta != 0L) { "User balance is already 0" }
            val reason = reasonRaw.trim().ifBlank { "Admin adjustment" }.take(200)

            val userRef = db.document(path)
            val batch = db.batch()
            val updateMap = mutableMapOf<String, Any>(
                "coinsBalance" to FieldValue.increment(safeDelta),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (safeDelta > 0L) {
                updateMap["totalCoinsEarned"] = FieldValue.increment(safeDelta)
            }
            batch.update(userRef, updateMap)
            batch.set(
                userRef.collection("transactions").document(),
                mapOf(
                    "userId" to targetUser.userId,
                    "type" to TransactionType.ADMIN_ADJUSTMENT.name,
                    "amount" to safeDelta,
                    "title" to if (safeDelta > 0) "Admin Bonus (+$safeDelta)" else "Admin Deduction ($safeDelta)",
                    "description" to reason,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("notifications").document(),
                mapOf(
                    "userId" to targetUser.userId,
                    "title" to "Wallet Updated by Admin",
                    "message" to "$reason (${if (safeDelta > 0) "+$safeDelta" else "$safeDelta"} coins)",
                    "category" to NotificationCategory.SYSTEM.name,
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
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleUserAccountStatus(targetUser: UserProfile): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            requireUserId()
            val nextStatus = if (targetUser.accountStatus == "ACTIVE") "SUSPENDED" else "ACTIVE"
            db.document(path).update(
                mapOf(
                    "accountStatus" to nextStatus,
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

    suspend fun updatePromotionStatus(promotionId: String, newStatus: String): Result<Unit> {
        val path = "promotions/$promotionId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to newStatus,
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

    suspend fun updateFeaturedStatus(listingId: String, newStatus: String): Result<Unit> {
        val path = "featured_listings/$listingId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to newStatus,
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

    suspend fun replySupportTicket(
        ticket: SupportTicket,
        newStatus: String,
        replyRaw: String
    ): Result<Unit> {
        val path = "support_tickets/${ticket.id}"
        return try {
            requireUserId()
            val reply = replyRaw.trim().take(1000)
            val batch = db.batch()
            batch.update(
                db.document(path),
                mapOf(
                    "status" to newStatus,
                    "adminReply" to reply,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("users").document(ticket.userId)
                    .collection("notifications").document(),
                mapOf(
                    "userId" to ticket.userId,
                    "title" to "Support Ticket Updated",
                    "message" to "Your ticket \"${ticket.subject.take(40)}\" is now $newStatus.",
                    "category" to NotificationCategory.SUPPORT.name,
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
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createRewardTask(
        titleRaw: String,
        descriptionRaw: String,
        coinReward: Long,
        category: String
    ): Result<Unit> {
        var path = "reward_tasks"
        return try {
            requireUserId()
            val title = titleRaw.trim().take(80)
            val desc = descriptionRaw.trim().take(200)
            require(title.length >= 2) { "Title must be at least 2 characters" }
            require(desc.length >= 2) { "Description must be at least 2 characters" }
            require(coinReward in 5L..5000L) { "Coin reward must be between 5 and 5000" }

            val ref = db.collection("reward_tasks").document()
            path = ref.path
            ref.set(
                mapOf(
                    "title" to title,
                    "description" to desc,
                    "coinReward" to coinReward,
                    "category" to category.take(30).ifBlank { "Community" },
                    "status" to "ACTIVE",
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

    suspend fun toggleRewardTaskStatus(task: RewardTask): Result<Unit> {
        val path = "reward_tasks/${task.id}"
        return try {
            requireUserId()
            val next = if (task.status == "ACTIVE") "PAUSED" else "ACTIVE"
            db.document(path).update(
                mapOf(
                    "status" to next,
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
}
