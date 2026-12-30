package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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

fun handleFirestoreError(
  error: Throwable,
  operationType: OperationType,
  path: String?,
) {
  val currentUser = Firebase.auth.currentUser
  val providerArray = JSONArray().apply {
    currentUser?.providerData?.forEach { info ->
      put(
        JSONObject().apply {
          put("providerId", info.providerId)
          put("displayName", info.displayName)
          put("email", info.email)
          put("photoUrl", info.photoUrl?.toString())
        }
      )
    }
  }

  val authInfo = JSONObject().apply {
    put("userId", currentUser?.uid)
    put("email", currentUser?.email)
    put("emailVerified", currentUser?.isEmailVerified)
    put("isAnonymous", currentUser?.isAnonymous)
    put("providerInfo", providerArray)
  }

  val payload = JSONObject().apply {
    put("error", error.message ?: error.toString())
    put("operationType", operationType.value)
    put("path", path)
    put("authInfo", authInfo)
  }

  Log.e("FirestoreError", payload.toString(), error)
  CrashReporter.recordFirestoreError(
    error = error,
    operationType = operationType.value,
    path = path,
  )
}
