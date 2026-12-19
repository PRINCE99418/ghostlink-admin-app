package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRepository
import com.example.data.formatSyncErrorBanner
import com.example.data.model.AdminTab
import com.example.data.model.GhostUser
import com.example.data.model.OverviewStats
import com.example.data.model.PaymentConfig
import com.example.data.model.PaymentRequest
import com.example.data.model.TrialRegistryEntry
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PaymentFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
}

enum class UserFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    LOCKED("Locked"),
    BANNED("Banned"),
    PRO("Pro"),
}

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val repository: AdminRepository,
) : ViewModel() {

    private val _activeTab = MutableStateFlow(AdminTab.OVERVIEW)
    val activeTab: StateFlow<AdminTab> = _activeTab.asStateFlow()

    private val _retryTrigger = MutableStateFlow(0)

    private val _syncErrors = MutableStateFlow<Map<String, String>>(emptyMap())
    val syncErrorBanner: StateFlow<String?> = _syncErrors
        .map { errors ->
            if (errors.isEmpty()) null
            else errors.values.joinToString(separator = "\n")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _busyKeys = MutableStateFlow<Set<String>>(emptySet())
    val busyKeys: StateFlow<Set<String>> = _busyKeys.asStateFlow()

    private val _isSavingConfig = MutableStateFlow(false)
    val isSavingConfig: StateFlow<Boolean> = _isSavingConfig.asStateFlow()

    private val _paymentFilter = MutableStateFlow(PaymentFilter.PENDING)
    val paymentFilter: StateFlow<PaymentFilter> = _paymentFilter.asStateFlow()

    private val _paymentSearch = MutableStateFlow("")
    val paymentSearch: StateFlow<String> = _paymentSearch.asStateFlow()

    private val _userFilter = MutableStateFlow(UserFilter.ALL)
    val userFilter: StateFlow<UserFilter> = _userFilter.asStateFlow()

    private val _userSearch = MutableStateFlow("")
    val userSearch: StateFlow<String> = _userSearch.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private fun clearError(source: String) {
        _syncErrors.update { current -> if (source in current) current - source else current }
    }

    private fun reportError(source: String, label: String, error: Throwable) {
        _syncErrors.update { current -> current + (source to formatSyncErrorBanner(label, error)) }
    }

    private fun handleStreamError(source: String, label: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        reportError(source, label, firestoreError ?: error)
    }

    val users: StateFlow<List<GhostUser>> = _retryTrigger
        .flatMapLatest {
            clearError(ERR_USERS)
            repository.observeUsers()
                .catch { error ->
                    handleStreamError(ERR_USERS, "Users", error)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val paymentRequests: StateFlow<List<PaymentRequest>> = _retryTrigger
        .flatMapLatest {
            clearError(ERR_PAYMENTS)
            repository.observePaymentRequests()
                .catch { error ->
                    handleStreamError(ERR_PAYMENTS, "Payments", error)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val trialRegistry: StateFlow<List<TrialRegistryEntry>> = _retryTrigger
        .flatMapLatest {
            clearError(ERR_TRIALS)
            repository.observeTrialRegistry()
                .catch { error ->
                    handleStreamError(ERR_TRIALS, "Trial Registry", error)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val paymentConfig: StateFlow<PaymentConfig> = _retryTrigger
        .flatMapLatest {
            clearError(ERR_CONFIG)
            repository.observePaymentConfig()
                .catch { error ->
                    handleStreamError(ERR_CONFIG, "Config", error)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PaymentConfig())

    val overviewStats: StateFlow<OverviewStats> = combine(
        users,
        paymentRequests,
        trialRegistry,
    ) { usersList, paymentsList, trialsList ->
        val lockedOrBanned = usersList.count { it.locked || it.isBanned }
        val proUsers = usersList.count { it.isPro && !it.isBanned }
        val activeUsers = usersList.count { !it.locked && !it.isBanned }
        val pendingCount = paymentsList.count { it.isPending }
        val approvedRevenue = paymentsList
            .filter { it.isApproved }
            .sumOf { it.amountPkr }
        OverviewStats(
            totalUsers = usersList.size,
            lockedOrBannedCount = lockedOrBanned,
            pendingPaymentsCount = pendingCount,
            approvedRevenuePkr = approvedRevenue,
            cloudTrialLocksCount = trialsList.size,
            proUsersCount = proUsers,
            activeUsersCount = activeUsers,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), OverviewStats())

    val filteredPayments: StateFlow<List<PaymentRequest>> = combine(
        paymentRequests,
        _paymentFilter,
        _paymentSearch,
    ) { list, filter, query ->
        val q = query.trim().lowercase()
        list.filter { req ->
            val statusMatches = when (filter) {
                PaymentFilter.ALL -> true
                PaymentFilter.PENDING -> req.isPending
                PaymentFilter.APPROVED -> req.isApproved
                PaymentFilter.REJECTED -> req.isRejected
            }
            if (!statusMatches) return@filter false
            if (q.isEmpty()) return@filter true
            req.tid.lowercase().contains(q) ||
                req.email.lowercase().contains(q) ||
                req.senderName.lowercase().contains(q) ||
                req.userNumberMasked.lowercase().contains(q) ||
                req.planLabel.lowercase().contains(q) ||
                req.deviceIdHash.lowercase().contains(q) ||
                req.ipAddress.lowercase().contains(q)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val filteredUsers: StateFlow<List<GhostUser>> = combine(
        users,
        _userFilter,
        _userSearch,
    ) { list, filter, query ->
        val q = query.trim().lowercase()
        list.filter { user ->
            val filterMatches = when (filter) {
                UserFilter.ALL -> true
                UserFilter.ACTIVE -> !user.locked && !user.isBanned
                UserFilter.LOCKED -> user.locked && !user.isBanned
                UserFilter.BANNED -> user.isBanned
                UserFilter.PRO -> user.isPro
            }
            if (!filterMatches) return@filter false
            if (q.isEmpty()) return@filter true
            user.email.lowercase().contains(q) ||
                user.phoneMasked.lowercase().contains(q) ||
                user.plan.lowercase().contains(q) ||
                user.deviceIdHash.lowercase().contains(q) ||
                user.lastIp.lowercase().contains(q) ||
                user.userId.lowercase().contains(q)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun selectTab(tab: AdminTab) {
        _activeTab.value = tab
    }

    fun setPaymentFilter(filter: PaymentFilter) {
        _paymentFilter.value = filter
    }

    fun setPaymentSearch(query: String) {
        _paymentSearch.value = query
    }

    fun setUserFilter(filter: UserFilter) {
        _userFilter.value = filter
    }

    fun setUserSearch(query: String) {
        _userSearch.value = query
    }

    fun retrySync() {
        _syncErrors.value = emptyMap()
        _retryTrigger.update { it + 1 }
    }

    fun dismissSyncErrors() {
        _syncErrors.value = emptyMap()
    }

    fun notifyMessage(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun runAction(
        busyKey: String,
        errorSource: String,
        errorLabel: String,
        successMessage: String,
        block: suspend () -> Result<Unit>,
    ) {
        if (busyKey in _busyKeys.value) return
        viewModelScope.launch {
            _busyKeys.update { it + busyKey }
            try {
                val result = block()
                result
                    .onSuccess {
                        clearError(errorSource)
                        _toastEvents.tryEmit(successMessage)
                    }
                    .onFailure { error ->
                        reportError(errorSource, errorLabel, error)
                        _toastEvents.tryEmit(formatSyncErrorBanner(errorLabel, error))
                    }
            } finally {
                _busyKeys.update { it - busyKey }
            }
        }
    }

    fun approvePayment(request: PaymentRequest) {
        val key = "pay_${request.docId.ifBlank { request.tid }}"
        runAction(
            busyKey = key,
            errorSource = ERR_WRITE,
            errorLabel = "Approve ${request.tid}",
            successMessage = "Approved ${request.tid} & activated ${request.planId.ifBlank { "pro_999" }}",
        ) {
            repository.approvePayment(request)
        }
    }

    fun rejectPayment(request: PaymentRequest, adminNote: String) {
        val key = "pay_${request.docId.ifBlank { request.tid }}"
        runAction(
            busyKey = key,
            errorSource = ERR_WRITE,
            errorLabel = "Reject ${request.tid}",
            successMessage = "Rejected ${request.tid}",
        ) {
            repository.rejectPayment(request, adminNote)
        }
    }

    fun toggleUserLock(user: GhostUser) {
        val key = "usr_${user.userId}"
        val verb = if (user.locked) "Unlocked" else "Locked"
        runAction(
            busyKey = key,
            errorSource = ERR_WRITE,
            errorLabel = "Lock update",
            successMessage = "$verb ${user.email.ifBlank { user.userId }}",
        ) {
            repository.toggleUserLock(user)
        }
    }

    fun extendUser7Days(user: GhostUser) {
        val key = "usr_${user.userId}"
        runAction(
            busyKey = key,
            errorSource = ERR_WRITE,
            errorLabel = "Extend +7d",
            successMessage = "Added +7 days to ${user.email.ifBlank { user.userId }}",
        ) {
            repository.extendUserDays(user, 7L)
        }
    }

    fun grantPro(user: GhostUser) {
        val key = "usr_${user.userId}"
        runAction(
            busyKey = key,
            errorSource = ERR_WRITE,
            errorLabel = "Grant Pro",
            successMessage = "Granted Pro (pro_999, 2 slots, +30d)",
        ) {
            repository.grantProPlan(user)
        }
    }

    fun toggleBanUser(user: GhostUser) {
        val key = "usr_${user.userId}"
        val verb = if (user.isBanned) "Unbanned" else "Banned"
        runAction(
            busyKey = key,
            errorSource = ERR_WRITE,
            errorLabel = "Ban update",
            successMessage = "$verb ${user.email.ifBlank { user.userId }}",
        ) {
            repository.toggleBanUser(user)
        }
    }

    fun savePaymentConfig(config: PaymentConfig, onSaved: () -> Unit = {}) {
        if (_isSavingConfig.value) return
        viewModelScope.launch {
            _isSavingConfig.value = true
            try {
                repository.pushPaymentConfig(config)
                    .onSuccess {
                        clearError(ERR_CONFIG)
                        clearError(ERR_WRITE)
                        _toastEvents.tryEmit("Live payment config updated")
                        onSaved()
                    }
                    .onFailure { error ->
                        reportError(ERR_WRITE, "Save Config", error)
                        _toastEvents.tryEmit(formatSyncErrorBanner("Save Config", error))
                    }
            } finally {
                _isSavingConfig.value = false
            }
        }
    }

    companion object {
        private const val ERR_USERS = "users"
        private const val ERR_PAYMENTS = "payments"
        private const val ERR_TRIALS = "trials"
        private const val ERR_CONFIG = "config"
        private const val ERR_WRITE = "write"
    }
}
