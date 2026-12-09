package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject

enum class OperationType {
  CREATE,
  UPDATE,
  DELETE,
  LIST,
  GET,
  WRITE,
}

data class FirestoreErrorInfo(
  val error: String,
  val operationType: OperationType,
  val path: String?,
  val uid: String?,
  val providerIds: List<String>,
)

fun handleFirestoreError(
  error: Throwable,
  operationType: OperationType,
  path: String?,
): Nothing {
  val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
  val providerIds = currentUser?.providerData
    ?.map { it.providerId }
    ?.filter { it.isNotBlank() }
    ?: emptyList()

  val json = JSONObject().apply {
    put("error", error.message ?: error.javaClass.simpleName)
    put("operationType", operationType.name.lowercase())
    put("path", path ?: JSONObject.NULL)
    put(
      "authInfo",
      JSONObject().apply {
        put("userId", currentUser?.uid ?: JSONObject.NULL)
        put("email", currentUser?.email ?: JSONObject.NULL)
        put("emailVerified", currentUser?.isEmailVerified ?: false)
        put("providerIds", providerIds)
      },
    )
  }.toString()

  Log.e("FirestoreError", json)
  throw IllegalStateException("Firestore Error: $json", error)
}
