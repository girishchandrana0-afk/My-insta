package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.AppNotification
import com.example.data.model.CoinTransaction
import com.example.data.model.CreatorPromotion
import com.example.data.model.FeaturedListing
import com.example.data.model.InstaGrowCatalog
import com.example.data.model.RewardTask
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.repository.AdminRepository
import com.example.data.repository.InstaGrowRepository
import com.example.data.repository.UserProfileLookup
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class InstaGrowViewModel(
    private val repository: InstaGrowRepository,
    private val adminRepository: AdminRepository,
    private val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(tag, fallbackError, root)
                emit(UiState.Error(root.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfileLookup>> =
        repository.observeUserProfile(currentUserId)
            .toUiState("ProfileVM", "Failed to load creator profile")

    val isAdmin: StateFlow<Boolean> =
        repository.observeIsAdmin(currentUserId)
            .catch { emit(false) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val transactionsState: StateFlow<UiState<List<CoinTransaction>>> =
        repository.observeTransactions(currentUserId)
            .toUiState("WalletVM", "Failed to load transaction history")

    val analyticsState: StateFlow<UiState<List<AnalyticsSnapshot>>> =
        repository.observeAnalyticsSnapshots(currentUserId)
            .toUiState("AnalyticsVM", "Failed to load analytics snapshots")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId)
            .toUiState("NotifVM", "Failed to load notifications")

    val myPromotionsState: StateFlow<UiState<List<CreatorPromotion>>> =
        repository.observeMyPromotions(currentUserId)
            .toUiState("MyPromoVM", "Failed to load your promotions")

    val communityPromotionsState: StateFlow<UiState<List<CreatorPromotion>>> =
        repository.observeCommunityPromotions(currentUserId)
            .toUiState("CommPromoVM", "Failed to load community promotions")

    val featuredListingsState: StateFlow<UiState<List<FeaturedListing>>> =
        repository.observeFeaturedListings(currentUserId)
            .toUiState("FeaturedVM", "Failed to load featured profiles")

    val myTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeMySupportTickets(currentUserId)
            .toUiState("TicketsVM", "Failed to load support tickets")

    val rewardTasksState: StateFlow<UiState<List<RewardTask>>> =
        repository.observeActiveRewardTasks(currentUserId)
            .map { remoteTasks -> InstaGrowCatalog.starterActivities + remoteTasks }
            .toUiState("TasksVM", "Failed to load reward activities")

    // Admin streams (only subscribe when isAdmin == true)
    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else adminRepository.observeAllUsers(currentUserId)
        }.toUiState("AdminUsersVM", "Failed to load creators")

    val adminPromotionsState: StateFlow<UiState<List<CreatorPromotion>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else adminRepository.observeAllPromotions(currentUserId)
        }.toUiState("AdminPromosVM", "Failed to load all promotions")

    val adminFeaturedState: StateFlow<UiState<List<FeaturedListing>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else adminRepository.observeAllFeaturedListings(currentUserId)
        }.toUiState("AdminFeatVM", "Failed to load all featured listings")

    val adminTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else adminRepository.observeAllSupportTickets(currentUserId)
        }.toUiState("AdminTicketsVM", "Failed to load all tickets")

    val adminRewardTasksState: StateFlow<UiState<List<RewardTask>>> =
        isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else adminRepository.observeAllRewardTasks(currentUserId)
        }.toUiState("AdminTasksVM", "Failed to load admin tasks")

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private fun runAction(successMessage: String? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                if (successMessage != null) _feedbackMessage.value = successMessage
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Action could not be completed"
            }
        }
    }

    fun createProfile(
        username: String,
        instagramHandle: String,
        niche: String,
        followersCount: Long,
        referralCodeInput: String
    ) = runAction("Welcome! Your InstaGrow Coins account is ready.") {
        repository.createUserProfile(username, instagramHandle, niche, followersCount, referralCodeInput)
    }

    fun updateProfile(username: String, instagramHandle: String, niche: String) =
        runAction("Creator profile updated") {
            repository.updateCreatorProfile(username, instagramHandle, niche)
        }

    fun claimDailyReward(profile: UserProfile) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.claimDailyReward(profile)
            _isBusy.value = false
            res.onSuccess { coins ->
                _feedbackMessage.value = "+$coins daily reward coins added!"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not claim daily reward"
            }
        }
    }

    fun completeActivity(profile: UserProfile, task: RewardTask) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.completeActivity(profile, task.id, task.title, task.coinReward)
            _isBusy.value = false
            res.onSuccess { coins ->
                _feedbackMessage.value = "+$coins coins earned for \"${task.title}\"!"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Activity could not be completed"
            }
        }
    }

    fun applyReferralCode(profile: UserProfile, code: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.applyReferralCode(profile, code)
            _isBusy.value = false
            res.onSuccess { bonus ->
                _feedbackMessage.value = "+$bonus referral bonus coins credited!"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not apply referral code"
            }
        }
    }

    fun logAnalyticsSnapshot(followers: Long, avgLikes: Long, avgViews: Long, dateLabel: String) =
        runAction("Instagram analytics snapshot logged") {
            repository.logAnalyticsSnapshot(followers, avgLikes, avgViews, dateLabel)
        }

    fun launchPromotion(
        profile: UserProfile,
        packageName: String,
        goal: String,
        coinsCost: Long,
        targetReach: Long
    ) = runAction("Promotion campaign launched!") {
        repository.launchPromotion(profile, packageName, goal, coinsCost, targetReach)
    }

    fun togglePromotionStatus(promotion: CreatorPromotion) = runAction("Campaign status updated") {
        repository.togglePromotionStatus(promotion)
    }

    fun supportCommunityPromotion(promotionId: String) = runAction("Supported creator promotion (+1 reach)") {
        repository.supportCommunityPromotion(promotionId)
    }

    fun launchFeaturedListing(profile: UserProfile, tierKey: String, bio: String, coinsCost: Long) =
        runAction("Your profile is now featured in Discover!") {
            repository.launchFeaturedListing(profile, tierKey, bio, coinsCost)
        }

    fun recordFeaturedVisit(listingId: String) = runAction {
        repository.recordFeaturedProfileVisit(listingId)
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch { repository.markNotificationRead(notificationId) }
    }

    fun markAllNotificationsRead(notifications: List<AppNotification>) {
        val unread = notifications.filter { !it.read }.map { it.id }
        if (unread.isNotEmpty()) {
            viewModelScope.launch { repository.markAllNotificationsRead(unread) }
        }
    }

    fun submitSupportTicket(username: String, subject: String, category: String, message: String) =
        runAction("Support ticket submitted! Our team will respond soon.") {
            repository.submitSupportTicket(username, subject, category, message)
        }

    // Admin actions
    fun adminAdjustCoins(user: UserProfile, delta: Long, reason: String) =
        runAction("Updated coins for @${user.username}") {
            adminRepository.adjustUserCoins(user, delta, reason)
        }

    fun adminToggleUserStatus(user: UserProfile) =
        runAction("Updated account status for @${user.username}") {
            adminRepository.toggleUserAccountStatus(user)
        }

    fun adminUpdatePromotionStatus(promotionId: String, status: String) =
        runAction("Promotion marked $status") {
            adminRepository.updatePromotionStatus(promotionId, status)
        }

    fun adminUpdateFeaturedStatus(listingId: String, status: String) =
        runAction("Featured listing marked $status") {
            adminRepository.updateFeaturedStatus(listingId, status)
        }

    fun adminReplySupportTicket(ticket: SupportTicket, status: String, reply: String) =
        runAction("Ticket updated and user notified") {
            adminRepository.replySupportTicket(ticket, status, reply)
        }

    fun adminCreateRewardTask(title: String, description: String, coinReward: Long, category: String) =
        runAction("New reward task published") {
            adminRepository.createRewardTask(title, description, coinReward, category)
        }

    fun adminToggleRewardTask(task: RewardTask) =
        runAction("Reward task status updated") {
            adminRepository.toggleRewardTaskStatus(task)
        }

    companion object {
        fun factory(currentUserId: String) = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                InstaGrowViewModel(
                    repository = InstaGrowRepository(db),
                    adminRepository = AdminRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    }
}
