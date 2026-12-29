package com.example.data.remote

import android.util.Log
import com.example.data.model.AppLanguage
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

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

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

fun friendlyFirestoreMessage(error: Throwable, language: AppLanguage): String {
    val raw = error.message.orEmpty()
    val low = raw.lowercase()
    return when {
        "quota exceeded" in low -> when (language) {
            AppLanguage.ARABIC -> "تم تجاوز الحصة اليومية لـ Firestore. سيتم تجديدها غداً."
            AppLanguage.FRENCH -> "Quota quotidien Firestore dépassé. Il sera réinitialisé demain."
            AppLanguage.ENGLISH -> "Firestore daily quota exceeded. Quota resets tomorrow."
        }
        "permission_denied" in low || "missing or insufficient permissions" in low -> when (language) {
            AppLanguage.ARABIC -> "ليس لديك صلاحية تنفيذ هذا الإجراء في هذه الغرفة."
            AppLanguage.FRENCH -> "Autorisation refusée pour cette action dans la salle."
            AppLanguage.ENGLISH -> "Permission denied for this room action."
        }
        "offline" in low || "unavailable" in low -> when (language) {
            AppLanguage.ARABIC -> "تعذّر الاتصال بالخادم. تحقّق من اتصال الإنترنت."
            AppLanguage.FRENCH -> "Réseau indisponible. Vérifiez votre connexion Internet."
            AppLanguage.ENGLISH -> "Network unavailable. Please check your connection."
        }
        "unauthenticated" in low -> when (language) {
            AppLanguage.ARABIC -> "انتهت جلسة الدخول. يرجى تسجيل الدخول بحساب Google مجدداً."
            AppLanguage.FRENCH -> "Session expirée. Veuillez vous reconnecter avec Google."
            AppLanguage.ENGLISH -> "Session expired. Please sign in with Google again."
        }
        else -> error.localizedMessage ?: when (language) {
            AppLanguage.ARABIC -> "حدث خطأ أثناء الاتصال."
            AppLanguage.FRENCH -> "Une erreur s'est produite."
            AppLanguage.ENGLISH -> "Something went wrong."
        }
    }
}

fun friendlyFirestoreMessage(error: Throwable, isArabic: Boolean): String =
    friendlyFirestoreMessage(error, if (isArabic) AppLanguage.ARABIC else AppLanguage.ENGLISH)
