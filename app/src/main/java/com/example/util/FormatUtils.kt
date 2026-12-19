package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object FormatUtils {
    private const val MS_PER_HOUR = 3_600_000L
    const val MS_PER_DAY = 86_400_000L

    fun formatPkr(amount: Long): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return "PKR ${formatter.format(amount)}"
    }

    fun formatNumber(value: Long): String = NumberFormat.getIntegerInstance(Locale.US).format(value)

    fun formatDateTime(epochMs: Long): String {
        if (epochMs <= 0L) return "Not set"
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun formatShortDate(epochMs: Long): String {
        if (epochMs <= 0L) return "—"
        val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun extractEpochMs(raw: Any?): Long {
        return when (raw) {
            is Timestamp -> raw.toDate().time
            is Number -> raw.toLong()
            is Date -> raw.time
            is String -> raw.toLongOrNull() ?: 0L
            else -> 0L
        }
    }

    fun formatRelativeExpiry(expiresAtMs: Long, nowMs: Long = System.currentTimeMillis()): Pair<String, Boolean> {
        if (expiresAtMs <= 0L) return "No expiry" to false
        val diff = expiresAtMs - nowMs
        if (diff <= 0L) {
            val agoDays = TimeUnit.MILLISECONDS.toDays(-diff)
            val label = if (agoDays >= 1L) "Expired ${agoDays}d ago" else "Expired"
            return label to true
        }
        val days = TimeUnit.MILLISECONDS.toDays(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff - days * MS_PER_DAY)
        return when {
            days >= 1L -> "${days}d ${hours}h left" to false
            diff >= MS_PER_HOUR -> "${TimeUnit.MILLISECONDS.toHours(diff)}h left" to false
            else -> "${TimeUnit.MILLISECONDS.toMinutes(diff).coerceAtLeast(1L)}m left" to false
        }
    }

    fun shortHash(value: String, head: Int = 8, tail: Int = 6): String {
        if (value.isBlank()) return "—"
        if (value.length <= head + tail + 2) return value
        return "${value.take(head)}…${value.takeLast(tail)}"
    }

    fun resolveMaxNumbersForPlan(planId: String, currentMax: Long): Long {
        val normalized = planId.trim().lowercase(Locale.US)
        val inferred = when {
            normalized.contains("ultra") || normalized.contains("team") || normalized.contains("5") -> 5L
            normalized.contains("pro") || normalized.contains("999") || normalized.contains("2") -> 2L
            normalized.contains("starter") || normalized.contains("basic") || normalized.contains("trial") -> 1L
            else -> currentMax.coerceAtLeast(1L)
        }
        return maxOf(inferred, currentMax.coerceAtLeast(1L))
    }

    fun copyToClipboard(context: Context, label: String, value: String) {
        if (value.isBlank()) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
    }
}
