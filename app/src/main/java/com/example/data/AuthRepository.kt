package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.amarmess.app.R
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class RegistrationOutcome(
  val user: FirebaseUser,
  val photoSaveFailed: Boolean = false,
)

class AuthRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
  private val appContext: Context? = null,
) {
  constructor(context: Context) : this(
    db = FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    ),
    auth = Firebase.auth,
    appContext = context.applicationContext,
  )

  val currentUser: FirebaseUser?
    get() = auth.currentUser

  fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    awaitClose { auth.removeAuthStateListener(listener) }
  }

  fun observeUserProfile(uid: String): Flow<UserProfile> {
    val docRef = db.collection(USERS_COLLECTION).document(uid)
    return docRef.snapshots()
      .map { snapshot ->
        val firebaseUser = auth.currentUser
        val fallbackName = firebaseUser?.displayName?.trim().takeIf { !it.isNullOrEmpty() }
          ?: firebaseUser?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
          ?: ""
        val fallbackEmail = firebaseUser?.email?.trim().orEmpty()
        val fallbackPhone = firebaseUser?.phoneNumber?.trim().orEmpty()
        val fallbackPhotoUrl = shortHttpsUrlOrEmpty(firebaseUser?.photoUrl?.toString())

        if (snapshot.exists()) {
          val storedPhotoUrl = shortHttpsUrlOrEmpty(snapshot.getString("photoUrl"))
            .ifEmpty { fallbackPhotoUrl }
          val storedPhotoData = snapshot.getString("photoData")?.trim().orEmpty()
          UserProfile(
            uid = uid,
            name = snapshot.getString("name")?.trim().takeIf { !it.isNullOrEmpty() } ?: fallbackName,
            phone = snapshot.getString("phone")?.trim() ?: fallbackPhone,
            email = snapshot.getString("email")?.trim().takeIf { !it.isNullOrEmpty() } ?: fallbackEmail,
            photoUrl = storedPhotoUrl,
            photoData = storedPhotoData,
            activeMessId = snapshot.getString("activeMessId")?.trim().orEmpty(),
          )
        } else {
          UserProfile(
            uid = uid,
            name = fallbackName,
            phone = fallbackPhone,
            email = fallbackEmail,
            photoUrl = fallbackPhotoUrl,
            photoData = "",
            activeMessId = "",
          )
        }
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        handleFirestoreError(rootError, OperationType.GET, docRef.path)
        val firebaseUser = auth.currentUser
        emit(
          UserProfile(
            uid = uid,
            name = firebaseUser?.displayName?.trim().takeIf { !it.isNullOrEmpty() }
              ?: firebaseUser?.email?.substringBefore("@").orEmpty(),
            phone = firebaseUser?.phoneNumber?.trim().orEmpty(),
            email = firebaseUser?.email?.trim().orEmpty(),
            photoUrl = shortHttpsUrlOrEmpty(firebaseUser?.photoUrl?.toString()),
            photoData = "",
          )
        )
      }
  }

  suspend fun registerWithEmail(
    name: String,
    phone: String,
    email: String,
    password: String,
    photoUri: Uri? = null,
  ): Result<RegistrationOutcome> {
    val cleanName = name.trim()
    val cleanPhone = phone.trim()
    val cleanEmail = email.trim()

    return try {
      val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
      val user = result.user ?: error("Registration succeeded without user")

      var photoSaveFailed = false
      val compressedPhotoData = if (photoUri != null) {
        val compressed = try {
          compressPhotoUriToDataUri(appContext, photoUri)
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.w(TAG, "Profile photo compression failed during registration; continuing without photo", e)
          null
        }
        if (compressed == null) {
          photoSaveFailed = true
          ""
        } else {
          compressed
        }
      } else {
        ""
      }

      try {
        user.updateProfile(
          userProfileChangeRequest {
            displayName = cleanName
          }
        ).await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Firebase profile update failed after registration", e)
      }

      try {
        saveUserProfile(
          uid = user.uid,
          name = cleanName,
          phone = cleanPhone,
          email = user.email ?: cleanEmail,
          photoUrl = "",
          photoData = compressedPhotoData,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        if (compressedPhotoData.isNotEmpty()) {
          Log.w(TAG, "Saving profile with photoData failed; retrying without photoData", e)
          photoSaveFailed = true
          saveUserProfile(
            uid = user.uid,
            name = cleanName,
            phone = cleanPhone,
            email = user.email ?: cleanEmail,
            photoUrl = "",
            photoData = "",
          )
        } else {
          throw e
        }
      }
      Result.success(RegistrationOutcome(user = user, photoSaveFailed = photoSaveFailed))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Email registration failed", e)
      Result.failure(e)
    }
  }

  data class UpdatedOwnProfileResult(
    val name: String,
    val phone: String,
    val photoData: String?,
  )

  suspend fun updateOwnProfile(
    name: String,
    phone: String,
    newPhotoUri: Uri?,
  ): Result<UpdatedOwnProfileResult> {
    val user = auth.currentUser ?: return Result.failure(NotSignedInException())
    val uid = user.uid
    val cleanName = name.trim().take(100)
    val cleanPhone = phone.trim().take(30)

    if (cleanName.isEmpty()) {
      return Result.failure(IllegalArgumentException("Name cannot be empty"))
    }

    return try {
      val newPhotoData: String? = if (newPhotoUri != null) {
        compressPhotoUriToDataUri(appContext, newPhotoUri)
          ?: return Result.failure(IllegalStateException("Failed to compress selected profile photo"))
      } else {
        null
      }

      val userRef = db.collection(USERS_COLLECTION).document(uid)
      val userSnap = userRef.get().await()

      if (userSnap.exists()) {
        val updates = mutableMapOf<String, Any>(
          "name" to cleanName,
          "phone" to cleanPhone,
        )
        if (newPhotoData != null) {
          updates["photoData"] = newPhotoData
        }
        userRef.update(updates).await()
      } else {
        saveUserProfile(
          uid = uid,
          name = cleanName,
          phone = cleanPhone,
          email = user.email?.trim().orEmpty(),
          photoUrl = shortHttpsUrlOrEmpty(user.photoUrl?.toString()),
          photoData = newPhotoData ?: "",
        )
      }

      try {
        user.updateProfile(
          userProfileChangeRequest {
            displayName = cleanName
          }
        ).await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Non-fatal FirebaseAuth displayName update failed", e)
      }

      Result.success(
        UpdatedOwnProfileResult(
          name = cleanName,
          phone = cleanPhone,
          photoData = newPhotoData,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "$USERS_COLLECTION/$uid")
      Result.failure(e)
    }
  }

  suspend fun loginWithEmail(
    email: String,
    password: String,
  ): Result<FirebaseUser> {
    val cleanEmail = email.trim()
    return try {
      val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
      val user = result.user ?: error("Login succeeded without user")
      Result.success(user)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Email login failed", e)
      Result.failure(e)
    }
  }

  suspend fun signInWithGoogleIdToken(idToken: String): Result<FirebaseUser> {
    return try {
      val credential = GoogleAuthProvider.getCredential(idToken, null)
      val result = auth.signInWithCredential(credential).await()
      val user = result.user ?: error("Google sign-in succeeded without user")

      ensureUserProfileExists(user)
      Result.success(user)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Google sign-in failed", e)
      Result.failure(e)
    }
  }

  suspend fun sendPasswordReset(email: String): Result<Unit> {
    return try {
      auth.sendPasswordResetEmail(email.trim()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Password reset failed", e)
      Result.failure(e)
    }
  }

  suspend fun signOut(context: Context) {
    withContext(NonCancellable) {
      try {
        CredentialManager.create(context.applicationContext)
          .clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(TAG, "Failed to clear credential manager state", e)
      }
      auth.signOut()
    }
  }

  private suspend fun ensureUserProfileExists(user: FirebaseUser) {
    val docRef = db.collection(USERS_COLLECTION).document(user.uid)
    val snapshot = try {
      docRef.get().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docRef.path)
      throw e
    }

    val googlePhotoUrl = shortHttpsUrlOrEmpty(user.photoUrl?.toString())
    if (!snapshot.exists()) {
      val email = user.email?.trim().orEmpty()
      val fallbackName = user.displayName?.trim().takeIf { !it.isNullOrEmpty() }
        ?: email.substringBefore("@").takeIf { it.isNotBlank() }
        ?: "AmarMess User"
      val phone = user.phoneNumber?.trim().orEmpty()
      saveUserProfile(
        uid = user.uid,
        name = fallbackName,
        phone = phone,
        email = email,
        photoUrl = googlePhotoUrl,
        photoData = "",
      )
    } else if (snapshot.getString("photoUrl") == null && googlePhotoUrl.isNotEmpty()) {
      try {
        docRef.update("photoUrl", googlePhotoUrl).await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Non-fatal backfill of Google photoUrl failed", e)
      }
    }
  }

  private suspend fun saveUserProfile(
    uid: String,
    name: String,
    phone: String,
    email: String,
    photoUrl: String = "",
    photoData: String = "",
  ) {
    val docRef = db.collection(USERS_COLLECTION).document(uid)
    val payload = mapOf(
      "name" to name,
      "phone" to phone,
      "email" to email,
      "photoUrl" to shortHttpsUrlOrEmpty(photoUrl),
      "photoData" to photoData,
      "activeMessId" to "",
      "createdAt" to FieldValue.serverTimestamp(),
    )
    try {
      docRef.set(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      throw e
    }
  }

  companion object {
    private const val TAG = "AuthRepository"
    private const val USERS_COLLECTION = "users"

    fun isNetworkFailure(error: Throwable): Boolean {
      if (error is FirebaseNetworkException) return true
      val message = error.message?.lowercase().orEmpty()
      return "network" in message || "timeout" in message || "unavailable" in message
    }

    fun isWrongPassword(error: Throwable): Boolean {
      if (error !is FirebaseAuthInvalidCredentialsException) return false
      return error.errorCode != "ERROR_INVALID_EMAIL"
    }

    fun isUserNotFound(error: Throwable): Boolean {
      return error is FirebaseAuthInvalidUserException
    }

    fun isInvalidEmail(error: Throwable): Boolean {
      return error is FirebaseAuthInvalidCredentialsException &&
        error.errorCode == "ERROR_INVALID_EMAIL"
    }

    fun isEmailAlreadyInUse(error: Throwable): Boolean {
      return error is FirebaseAuthUserCollisionException
    }

    fun isWeakPassword(error: Throwable): Boolean {
      return error is FirebaseAuthWeakPasswordException
    }
  }
}
