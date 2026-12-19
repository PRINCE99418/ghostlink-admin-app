package com.example.data

import android.content.Context
import com.example.R
import com.example.auth.OwnerAuthManager
import com.example.data.model.GhostUser
import com.example.data.model.PaymentConfig
import com.example.data.model.PaymentRequest
import com.example.data.model.TrialRegistryEntry
import com.example.util.FormatUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireAuthorizedOwnerUid(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Owner sign-in required before accessing Firestore.")
        if (!OwnerAuthManager.isAuthorizedOwner(user)) {
            throw SecurityException("Access denied: verified owner account required.")
        }
        return user.uid
    }

    private fun <T> observeCollection(
        collectionName: String,
        mapper: (DocumentSnapshot) -> T,
    ): Flow<List<T>> = flow {
        val uid = requireAuthorizedOwnerUid()
        emitAll(
            db.collection(collectionName)
                .snapshots()
                .map { snapshot -> snapshot.documents.map(mapper) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, collectionName)
                    }
                    throw error
                }
        )
    }

    fun observeUsers(): Flow<List<GhostUser>> =
        observeCollection(COLLECTION_USERS, GhostUser::fromSnapshot)
            .map { list ->
                list.sortedWith(
                    compareByDescending<GhostUser> { it.updatedAtMs }
                        .thenByDescending { it.createdAtMs }
                        .thenBy { it.email }
                )
            }

    fun observePaymentRequests(): Flow<List<PaymentRequest>> =
        observeCollection(COLLECTION_PAYMENT_REQUESTS, PaymentRequest::fromSnapshot)
            .map { list ->
                list.sortedWith(
                    compareBy<PaymentRequest> {
                        when {
                            it.isPending -> 0
                            it.isApproved -> 1
                            else -> 2
                        }
                    }.thenByDescending { it.createdAtMs }
                        .thenByDescending { it.updatedAtMs }
                )
            }

    fun observeTrialRegistry(): Flow<List<TrialRegistryEntry>> =
        observeCollection(COLLECTION_TRIAL_REGISTRY, TrialRegistryEntry::fromSnapshot)
            .map { list ->
                list.sortedWith(
                    compareByDescending<TrialRegistryEntry> { it.updatedAtMs }
                        .thenByDescending { it.createdAtMs }
                )
            }

    fun observePaymentConfig(): Flow<PaymentConfig> = flow {
        val uid = requireAuthorizedOwnerUid()
        val path = "$COLLECTION_APP_CONFIG/$DOC_PAYMENTS"
        emitAll(
            db.collection(COLLECTION_APP_CONFIG)
                .document(DOC_PAYMENTS)
                .snapshots()
                .map(PaymentConfig::fromSnapshot)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun approvePayment(
        request: PaymentRequest,
        adminNote: String = "Approved by GhostLink Admin",
    ): Result<Unit> {
        val docPath = "$COLLECTION_PAYMENT_REQUESTS/${request.docId.ifBlank { request.tid }}"
        return runCatching<Unit> {
            requireAuthorizedOwnerUid()
            val paymentDocId = request.docId.ifBlank { request.tid }
            require(paymentDocId.isNotBlank()) { "Payment TID is blank." }
            require(request.userId.isNotBlank()) { "Payment request is missing userId." }

            val paymentRef = db.collection(COLLECTION_PAYMENT_REQUESTS).document(paymentDocId)
            val userRef = db.collection(COLLECTION_USERS).document(request.userId)
            val nowMs = System.currentTimeMillis()
            val safeDays = request.planDays.coerceAtLeast(1L)
            val targetPlan = request.planId.ifBlank { "pro_999" }

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val currentExpiresMs = userSnap.getLong("expiresAtMs") ?: 0L
                val currentMax = userSnap.getLong("maxNumbers") ?: 1L
                val baseMs = maxOf(currentExpiresMs, nowMs)
                val newExpiresMs = baseMs + safeDays * FormatUtils.MS_PER_DAY
                val newMaxNumbers = FormatUtils.resolveMaxNumbersForPlan(targetPlan, currentMax)

                tx.set(
                    paymentRef,
                    mapOf(
                        "status" to "APPROVED",
                        "adminNote" to adminNote.trim(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                )

                val userUpdates = mutableMapOf<String, Any>(
                    "userId" to request.userId,
                    "plan" to targetPlan,
                    "status" to "ACTIVE",
                    "locked" to false,
                    "maxNumbers" to newMaxNumbers,
                    "expiresAtMs" to newExpiresMs,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (!userSnap.exists()) {
                    if (request.email.isNotBlank()) userUpdates["email"] = request.email
                    if (request.userNumberMasked.isNotBlank()) userUpdates["phoneMasked"] = request.userNumberMasked
                    if (request.deviceIdHash.isNotBlank()) userUpdates["deviceIdHash"] = request.deviceIdHash
                    if (request.ipAddress.isNotBlank()) userUpdates["lastIp"] = request.ipAddress
                    userUpdates["createdAt"] = FieldValue.serverTimestamp()
                }
                tx.set(userRef, userUpdates, SetOptions.merge())
                Unit
            }.await()
            Unit
        }.onFailure { error ->
            if (error is CancellationException) throw error
            handleFirestoreError(error, OperationType.WRITE, docPath)
        }
    }

    suspend fun rejectPayment(
        request: PaymentRequest,
        adminNote: String,
    ): Result<Unit> {
        val docId = request.docId.ifBlank { request.tid }
        val docPath = "$COLLECTION_PAYMENT_REQUESTS/$docId"
        return runCatching<Unit> {
            requireAuthorizedOwnerUid()
            require(docId.isNotBlank()) { "Payment TID is blank." }

            db.collection(COLLECTION_PAYMENT_REQUESTS)
                .document(docId)
                .set(
                    mapOf(
                        "status" to "REJECTED",
                        "adminNote" to adminNote.trim().ifBlank { "Rejected by admin" },
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                )
                .await()
            Unit
        }.onFailure { error ->
            if (error is CancellationException) throw error
            handleFirestoreError(error, OperationType.UPDATE, docPath)
        }
    }

    suspend fun toggleUserLock(user: GhostUser): Result<Unit> {
        val docPath = "$COLLECTION_USERS/${user.userId}"
        return runCatching<Unit> {
            requireAuthorizedOwnerUid()
            require(user.userId.isNotBlank()) { "User ID is blank." }
            val nextLocked = !user.locked
            val nextStatus = when {
                user.isBanned && nextLocked -> "BANNED"
                nextLocked -> "LOCKED"
                else -> "ACTIVE"
            }

            db.collection(COLLECTION_USERS)
                .document(user.userId)
                .set(
                    mapOf(
                        "locked" to nextLocked,
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                )
                .await()
            Unit
        }.onFailure { error ->
            if (error is CancellationException) throw error
            handleFirestoreError(error, OperationType.UPDATE, docPath)
        }
    }

    suspend fun extendUserDays(user: GhostUser, days: Long = 7L): Result<Unit> {
        val docPath = "$COLLECTION_USERS/${user.userId}"
        return runCatching<Unit> {
            requireAuthorizedOwnerUid()
            require(user.userId.isNotBlank()) { "User ID is blank." }
            val nowMs = System.currentTimeMillis()
            val baseMs = maxOf(user.expiresAtMs, nowMs)
            val newExpiresMs = baseMs + days * FormatUtils.MS_PER_DAY

            db.collection(COLLECTION_USERS)
                .document(user.userId)
                .set(
                    mapOf(
                        "expiresAtMs" to newExpiresMs,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                )
                .await()
            Unit
        }.onFailure { error ->
            if (error is CancellationException) throw error
            handleFirestoreError(error, OperationType.UPDATE, docPath)
        }
    }

    suspend fun grantProPlan(user: GhostUser): Result<Unit> {
        val docPath = "$COLLECTION_USERS/${user.userId}"
        return runCatching<Unit> {
            requireAuthorizedOwnerUid()
            require(user.userId.isNotBlank()) { "User ID is blank." }
            val nowMs = System.currentTimeMillis()
            val baseMs = maxOf(user.expiresAtMs, nowMs)
            val newExpiresMs = baseMs + 30L * FormatUtils.MS_PER_DAY

            db.collection(COLLECTION_USERS)
                .document(user.userId)
                .set(
                    mapOf(
                        "plan" to PRO_PLAN_ID,
                        "maxNumbers" to PRO_MAX_NUMBERS,
                        "status" to "ACTIVE",
                        "locked" to false,
                        "expiresAtMs" to newExpiresMs,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                )
                .await()
            Unit
        }.onFailure { error ->
            if (error is CancellationException) throw error
            handleFirestoreError(error, OperationType.UPDATE, docPath)
        }
    }

    suspend fun toggleBanUser(user: GhostUser): Result<Unit> {
        val docPath = "$COLLECTION_USERS/${user.userId}"
        return runCatching<Unit> {
            requireAuthorizedOwnerUid()
            require(user.userId.isNotBlank()) { "User ID is blank." }
            val nextBanned = !user.isBanned

            db.collection(COLLECTION_USERS)
                .document(user.userId)
                .set(
                    mapOf(
                        "status" to if (nextBanned) "BANNED" else "ACTIVE",
                        "locked" to nextBanned,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                )
                .await()
            Unit
        }.onFailure { error ->
            if (error is CancellationException) throw error
            handleFirestoreError(error, OperationType.UPDATE, docPath)
        }
    }

    suspend fun pushPaymentConfig(config: PaymentConfig): Result<Unit> {
        val docPath = "$COLLECTION_APP_CONFIG/$DOC_PAYMENTS"
        return runCatching<Unit> {
            requireAuthorizedOwnerUid()
            val cleanTitle = config.nayaPayTitle.trim().ifBlank { PaymentConfig.DEFAULT_TITLE }
            val cleanRepo = config.githubRepoUrl.trim()
            if (cleanRepo.isNotBlank() && !cleanRepo.startsWith("https://")) {
                throw IllegalArgumentException("GitHub Repo URL must start with https://")
            }

            db.collection(COLLECTION_APP_CONFIG)
                .document(DOC_PAYMENTS)
                .set(
                    mapOf(
                        "nayaPayHandle" to config.nayaPayHandle.trim(),
                        "nayaPayTitle" to cleanTitle,
                        "jazzCashNumber" to config.jazzCashNumber.trim(),
                        "supportWhatsApp" to config.supportWhatsApp.trim(),
                        "githubRepoUrl" to cleanRepo,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                )
                .await()
            Unit
        }.onFailure { error ->
            if (error is CancellationException) throw error
            handleFirestoreError(error, OperationType.WRITE, docPath)
        }
    }

    companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_PAYMENT_REQUESTS = "paymentRequests"
        const val COLLECTION_TRIAL_REGISTRY = "trialRegistry"
        const val COLLECTION_APP_CONFIG = "appConfig"
        const val DOC_PAYMENTS = "payments"
        const val PRO_PLAN_ID = "pro_999"
        const val PRO_MAX_NUMBERS = 2L
    }
}
