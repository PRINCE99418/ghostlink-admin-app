package com.example.data.model

import androidx.annotation.Keep
import com.example.util.FormatUtils
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties

enum class AdminTab(val label: String) {
    OVERVIEW("Overview"),
    PAYMENTS("Payments"),
    USERS("Users"),
    CONFIG("Config"),
}

@Keep
@IgnoreExtraProperties
data class GhostUser(
    val userId: String = "",
    val email: String = "",
    val phoneMasked: String = "",
    val deviceIdHash: String = "",
    val lastIp: String = "",
    val plan: String = "free",
    val status: String = "ACTIVE",
    val locked: Boolean = false,
    val maxNumbers: Long = 1L,
    val expiresAtMs: Long = 0L,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
) {
    val isBanned: Boolean
        get() = status.equals("BANNED", ignoreCase = true)

    val isPro: Boolean
        get() = plan.contains("pro", ignoreCase = true) || plan.contains("999", ignoreCase = true)

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): GhostUser {
            val data = doc.data.orEmpty()
            return GhostUser(
                userId = (data["userId"] as? String).takeUnless { it.isNullOrBlank() } ?: doc.id,
                email = data["email"] as? String ?: "",
                phoneMasked = data["phoneMasked"] as? String ?: "",
                deviceIdHash = data["deviceIdHash"] as? String ?: "",
                lastIp = data["lastIp"] as? String ?: "",
                plan = (data["plan"] as? String).takeUnless { it.isNullOrBlank() } ?: "free",
                status = (data["status"] as? String).takeUnless { it.isNullOrBlank() } ?: "ACTIVE",
                locked = (data["locked"] as? Boolean) ?: false,
                maxNumbers = (data["maxNumbers"] as? Number)?.toLong() ?: 1L,
                expiresAtMs = (data["expiresAtMs"] as? Number)?.toLong() ?: 0L,
                createdAtMs = FormatUtils.extractEpochMs(data["createdAt"]),
                updatedAtMs = FormatUtils.extractEpochMs(data["updatedAt"]),
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    val docId: String = "",
    val userId: String = "",
    val email: String = "",
    val userNumberMasked: String = "",
    val deviceIdHash: String = "",
    val ipAddress: String = "",
    val method: String = "",
    val planId: String = "",
    val planLabel: String = "",
    val amountPkr: Long = 0L,
    val planDays: Long = 30L,
    val tid: String = "",
    val senderName: String = "",
    val status: String = "PENDING",
    val adminNote: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
) {
    val isPending: Boolean
        get() = status.equals("PENDING", ignoreCase = true)

    val isApproved: Boolean
        get() = status.equals("APPROVED", ignoreCase = true)

    val isRejected: Boolean
        get() = status.equals("REJECTED", ignoreCase = true)

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): PaymentRequest {
            val data = doc.data.orEmpty()
            val tidVal = (data["tid"] as? String).takeUnless { it.isNullOrBlank() } ?: doc.id
            return PaymentRequest(
                docId = doc.id,
                userId = data["userId"] as? String ?: "",
                email = data["email"] as? String ?: "",
                userNumberMasked = data["userNumberMasked"] as? String
                    ?: (data["phoneMasked"] as? String ?: ""),
                deviceIdHash = data["deviceIdHash"] as? String ?: "",
                ipAddress = data["ipAddress"] as? String ?: "",
                method = data["method"] as? String ?: "",
                planId = data["planId"] as? String ?: "",
                planLabel = (data["planLabel"] as? String).takeUnless { it.isNullOrBlank() }
                    ?: (data["planId"] as? String ?: "Plan"),
                amountPkr = (data["amountPkr"] as? Number)?.toLong() ?: 0L,
                planDays = ((data["planDays"] as? Number)?.toLong() ?: 30L).coerceAtLeast(1L),
                tid = tidVal,
                senderName = data["senderName"] as? String ?: "",
                status = (data["status"] as? String).takeUnless { it.isNullOrBlank() }?.uppercase()
                    ?: "PENDING",
                adminNote = data["adminNote"] as? String ?: "",
                createdAtMs = FormatUtils.extractEpochMs(data["createdAt"]),
                updatedAtMs = FormatUtils.extractEpochMs(data["updatedAt"]),
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class TrialRegistryEntry(
    val phoneHash: String = "",
    val userId: String = "",
    val deviceIdHash: String = "",
    val lastIp: String = "",
    val status: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
) {
    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): TrialRegistryEntry {
            val data = doc.data.orEmpty()
            return TrialRegistryEntry(
                phoneHash = (data["phoneHash"] as? String).takeUnless { it.isNullOrBlank() } ?: doc.id,
                userId = data["userId"] as? String ?: "",
                deviceIdHash = data["deviceIdHash"] as? String ?: "",
                lastIp = data["lastIp"] as? String ?: "",
                status = (data["status"] as? String).takeUnless { it.isNullOrBlank() } ?: "LOCKED",
                createdAtMs = FormatUtils.extractEpochMs(data["createdAt"]),
                updatedAtMs = FormatUtils.extractEpochMs(data["updatedAt"]),
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentConfig(
    val nayaPayHandle: String = "",
    val nayaPayTitle: String = DEFAULT_TITLE,
    val jazzCashNumber: String = "",
    val supportWhatsApp: String = "",
    val githubRepoUrl: String = "",
    val updatedAtMs: Long = 0L,
) {
    companion object {
        const val DEFAULT_TITLE = "GhostLink Official"

        fun fromSnapshot(doc: DocumentSnapshot): PaymentConfig {
            if (!doc.exists()) return PaymentConfig()
            val data = doc.data.orEmpty()
            return PaymentConfig(
                nayaPayHandle = data["nayaPayHandle"] as? String ?: "",
                nayaPayTitle = (data["nayaPayTitle"] as? String).takeUnless { it.isNullOrBlank() }
                    ?: DEFAULT_TITLE,
                jazzCashNumber = data["jazzCashNumber"] as? String ?: "",
                supportWhatsApp = data["supportWhatsApp"] as? String ?: "",
                githubRepoUrl = data["githubRepoUrl"] as? String ?: "",
                updatedAtMs = FormatUtils.extractEpochMs(data["updatedAt"]),
            )
        }
    }
}

data class OverviewStats(
    val totalUsers: Int = 0,
    val lockedOrBannedCount: Int = 0,
    val pendingPaymentsCount: Int = 0,
    val approvedRevenuePkr: Long = 0L,
    val cloudTrialLocksCount: Int = 0,
    val proUsersCount: Int = 0,
    val activeUsersCount: Int = 0,
)
