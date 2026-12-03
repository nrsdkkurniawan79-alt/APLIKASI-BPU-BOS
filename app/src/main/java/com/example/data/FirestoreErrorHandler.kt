package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

object FirestoreErrorHandler {
    fun logFirestoreError(
        error: Throwable,
        operationType: OperationType,
        path: String?
    ) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        val payload = JSONObject().apply {
            put("error", error.localizedMessage ?: error.toString())
            put("operationType", operationType.value)
            put("path", path ?: JSONObject.NULL)
            put("authInfo", JSONObject().apply {
                put("userId", currentUser?.uid ?: JSONObject.NULL)
                put("email", currentUser?.email ?: JSONObject.NULL)
                put("emailVerified", currentUser?.isEmailVerified ?: false)
            })
        }
        Log.e("FirestoreError", payload.toString())
    }
}
