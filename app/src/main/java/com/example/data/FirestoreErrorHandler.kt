package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun unwrapFirestoreError(error: Throwable): Throwable {
    val causes = generateSequence(error) { it.cause }
    return causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: error
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val rootError = unwrapFirestoreError(exception)
    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun formatSyncErrorBanner(label: String, error: Throwable): String {
    val root = unwrapFirestoreError(error)
    val detail = if (root is FirebaseFirestoreException) {
        when (root.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Permission denied (${root.code.name}). Verify owner rules & verified email."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Network unavailable. Check connection and retry."
            FirebaseFirestoreException.Code.NOT_FOUND ->
                "Database or document not found."
            else -> root.localizedMessage ?: root.code.name
        }
    } else {
        root.localizedMessage ?: root.javaClass.simpleName
    }
    return "$label: $detail"
}
