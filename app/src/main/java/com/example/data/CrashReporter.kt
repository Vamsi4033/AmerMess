package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics
import kotlinx.coroutines.CancellationException

/**
 * Safe wrapper around Firebase Crashlytics.
 *
 * Uses only non-PII identifiers (Firebase UID, mess ID, role, Firestore operation/path)
 * so thousands of messes and users can be diagnosed without leaking emails, names, or phones.
 * All calls guard against uninitialized Firebase in local JVM/Robolectric unit tests.
 */
object CrashReporter {
  fun setUserContext(
    uid: String,
    messId: String = "",
    role: String = "",
  ) {
    runCatching {
      val crashlytics = Firebase.crashlytics
      crashlytics.setUserId(uid.trim())
      crashlytics.setCustomKey("mess_id", messId.trim())
      crashlytics.setCustomKey("user_role", role.trim())
    }
  }

  fun clearUserContext() {
    runCatching {
      val crashlytics = Firebase.crashlytics
      crashlytics.setUserId("")
      crashlytics.setCustomKey("mess_id", "")
      crashlytics.setCustomKey("user_role", "")
    }
  }

  fun log(message: String) {
    if (message.isBlank()) return
    runCatching {
      Firebase.crashlytics.log(message.take(500))
    }
  }

  fun recordFirestoreError(
    error: Throwable,
    operationType: String,
    path: String?,
  ) {
    if (error is CancellationException) return
    runCatching {
      val crashlytics = Firebase.crashlytics
      val safePath = path?.trim().orEmpty()
      crashlytics.setCustomKey("firestore_op", operationType)
      crashlytics.setCustomKey("firestore_path", safePath.take(200))
      crashlytics.log("Firestore $operationType failed at $safePath: ${error::class.java.simpleName}")
      crashlytics.recordException(error)
    }
  }
}
