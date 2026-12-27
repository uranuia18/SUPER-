package com.example.data.remote

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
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

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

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

fun friendlyFirestoreMessage(error: Throwable, isArabic: Boolean): String {
    val raw = error.message.orEmpty()
    val low = raw.lowercase()
    return when {
        "quota exceeded" in low -> if (isArabic) {
            "تم تجاوز الحصة اليومية لـ Firestore. سيتم تجديدها غداً."
        } else {
            "Firestore daily quota exceeded. Quota resets tomorrow."
        }
        "permission_denied" in low || "missing or insufficient permissions" in low -> if (isArabic) {
            "ليس لديك صلاحية تنفيذ هذا الإجراء في هذه الغرفة."
        } else {
            "Permission denied for this room action."
        }
        "offline" in low || "unavailable" in low -> if (isArabic) {
            "تعذّر الاتصال بالخادم. تحقّق من اتصال الإنترنت."
        } else {
            "Network unavailable. Please check your connection."
        }
        else -> error.localizedMessage ?: if (isArabic) "حدث خطأ أثناء الاتصال." else "Something went wrong."
    }
}
