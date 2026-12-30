package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.amarmess.app.R
import com.example.model.AppUpdateConfig
import com.example.model.BazarEntry
import com.example.model.BazarSaveResult
import com.example.model.DepositEntry
import com.example.model.DepositLedgerCalculator
import com.example.model.DepositTypes
import com.example.model.ExtraExpense
import com.example.model.ExtraExpenseSplitTypes
import com.example.model.MealRecord
import com.example.model.MemberFullProfile
import com.example.model.MessMember
import com.example.model.MonthlyReport
import com.example.model.MonthlyReportMember
import com.example.model.NoticeItem
import com.example.model.NotificationItem
import com.example.model.NotificationTypes
import com.example.model.PendingJoinRequest
import com.example.model.RealMessInfo
import com.example.model.RecordDepositResult
import com.example.model.SettlementEntry
import com.example.model.SettlementMemberDraft
import com.example.model.SettlementStatuses
import com.example.model.UserJoinRequestStatus
import com.example.ui.strings.bengaliToAsciiDigits
import com.example.ui.strings.formatBengaliDateTime
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatIsoDateFromMillis
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UserPhotoSnapshot(
  val photoData: String = "",
  val photoUrl: String = "",
  val name: String = "",
  val phone: String = "",
  val userExists: Boolean = false,
) {
  fun resolved(): String = resolvePhotoSource(photoData, photoUrl)
}

sealed interface ActiveMessResolution {
  data object NoMess : ActiveMessResolution
  data class ActiveMess(val messId: String, val isManager: Boolean) : ActiveMessResolution
}

data class CreatedMessResult(
  val messId: String,
  val inviteCode: String,
  val name: String,
  val area: String,
)

class InvalidInviteCodeException : Exception()
class AlreadyInMessException : Exception()
class DuplicatePendingRequestException : Exception()
class TargetUserAlreadyInMessException : Exception()
class ManagerMustTransferBeforeLeaveException : Exception()
class NotSignedInException : Exception()
class CannotKickManagerException : Exception()
class CannotKickSelfException : Exception()
class TargetMemberNotActiveException : Exception()
class SettlementDiagnosticException(
  val step: String,
  override val message: String,
  cause: Throwable? = null,
) : Exception(message, cause)

class MessRepository(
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

  private val random = SecureRandom()

  suspend fun resolveActiveMessOnce(uid: String): Result<ActiveMessResolution> {
    return try {
      val userSnap = db.collection(USERS).document(uid).get().await()
      val activeMessId = userSnap.getString("activeMessId")?.trim().orEmpty()
      if (activeMessId.isEmpty()) {
        return Result.success(ActiveMessResolution.NoMess)
      }
      val memberSnap = db.collection(MESS_MEMBERS)
        .document("${activeMessId}_${uid}")
        .get()
        .await()
      if (!memberSnap.exists() || memberSnap.getString("status") != "active") {
        return Result.success(ActiveMessResolution.NoMess)
      }
      val role = memberSnap.getString("role") ?: "member"
      Result.success(
        ActiveMessResolution.ActiveMess(
          messId = activeMessId,
          isManager = role == "manager",
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, "$USERS/$uid")
      Result.failure(e)
    }
  }

  fun observeMess(messId: String): Flow<RealMessInfo?> {
    val docRef = db.collection(MESSES).document(messId)
    return docRef.snapshots()
      .map { snap ->
        if (!snap.exists()) null
        else RealMessInfo(
          id = snap.id,
          name = snap.getString("name").orEmpty(),
          area = snap.getString("area").orEmpty(),
          createdBy = snap.getString("createdBy").orEmpty(),
          inviteCode = snap.getString("inviteCode").orEmpty(),
          inviteCodeActive = snap.getBoolean("inviteCodeActive") ?: true,
        )
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.GET, docRef.path)
        emit(null)
      }
  }

  fun observeMessSettings(messId: String): Flow<com.example.model.MessSettings> {
    val docRef = db.collection(MESS_SETTINGS).document(messId)
    return docRef.snapshots()
      .map { snap ->
        com.example.model.MessSettings(
          minimumMeal = parseMinimumMealValue(snap.get("minimumMeal")),
          rulesText = snap.getString("rulesText")?.trim().orEmpty(),
          breakfastCutoff = snap.getString("breakfastCutoff")?.trim().orEmpty(),
          lunchCutoff = snap.getString("lunchCutoff")?.trim().orEmpty(),
          dinnerCutoff = snap.getString("dinnerCutoff")?.trim().orEmpty(),
        )
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.GET, docRef.path)
        emit(com.example.model.MessSettings())
      }
  }

  fun observeActiveMembers(messId: String): Flow<List<MessMember>> {
    val queryRef = db.collection(MESS_MEMBERS)
      .whereEqualTo("messId", messId)
      .whereEqualTo("status", "active")
    return queryRef.snapshots()
      .map { snap ->
        snap.documents.map { doc ->
          val userId = doc.getString("userId").orEmpty()
          val name = doc.getString("userName")?.trim().takeIf { !it.isNullOrEmpty() }
            ?: "সদস্য"
          val phone = doc.getString("userPhone").orEmpty()
          val photoUrl = shortHttpsUrlOrEmpty(doc.getString("userPhotoUrl"))
          val role = doc.getString("role") ?: "member"
          val joinedAtMillis = doc.getTimestamp("joinedAt")?.toDate()?.time
          val permanentMealOff = com.example.model.MealOffHelper.normalizeSlots(
            (doc.get("permanentMealOff") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
          )
          MessMember(
            id = userId,
            nameBn = name,
            nameEn = name,
            initials = computeInitials(name),
            roomNumber = "",
            phone = phone,
            photoUrl = photoUrl,
            photoData = "",
            isManager = role == "manager",
            joinedAtMillis = joinedAtMillis,
            totalMeals = 0.0,
            totalDeposit = 0,
            mealBill = 0,
            otherCost = 0,
            permanentMealOff = permanentMealOff,
          )
        }.sortedWith(compareByDescending<MessMember> { it.isManager }.thenBy { it.nameBn })
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.LIST, "$MESS_MEMBERS?messId=$messId")
        emit(emptyList())
      }
  }

  fun observeMemberFullProfile(
    messId: String,
    memberUserId: String,
  ): Flow<Result<MemberFullProfile>> = callbackFlow {
    val cleanMessId = messId.trim()
    val cleanUid = memberUserId.trim()
    if (cleanMessId.isEmpty() || cleanUid.isEmpty()) {
      trySend(Result.failure(IllegalArgumentException("Missing messId or userId")))
      awaitClose { }
      return@callbackFlow
    }

    var userLoaded = false
    var memberLoaded = false
    var userSnapData: DocumentSnapshot? = null
    var memberSnapData: DocumentSnapshot? = null
    var failed = false

    fun emitCombined() {
      if (failed || !userLoaded || !memberLoaded) return
      val u = userSnapData
      val m = memberSnapData
      if (m == null || !m.exists() || m.getString("status") != "active") {
        trySend(Result.failure(IllegalStateException("Active member not found")))
        return
      }
      val userExists = u != null && u.exists()
      val name = u?.getString("name")?.trim()?.takeIf { it.isNotEmpty() }
        ?: m.getString("userName")?.trim()?.takeIf { it.isNotEmpty() }
        ?: ""
      val phone = if (userExists) {
        u?.getString("phone")?.trim().orEmpty()
      } else {
        m.getString("userPhone")?.trim().orEmpty()
      }
      val email = u?.getString("email")?.trim().orEmpty()
      val photoData = u?.getString("photoData")?.trim().orEmpty()
      val photoUrl = if (userExists) {
        shortHttpsUrlOrEmpty(u?.getString("photoUrl"))
      } else {
        shortHttpsUrlOrEmpty(m.getString("userPhotoUrl"))
      }
      val isManager = m.getString("role") == "manager"
      val joinedAtMillis = m.getTimestamp("joinedAt")?.toDate()?.time

      trySend(
        Result.success(
          MemberFullProfile(
            userId = cleanUid,
            name = name,
            phone = phone,
            email = email,
            photoUrl = photoUrl,
            photoData = photoData,
            initials = computeInitials(name.ifBlank { "সদস্য" }),
            isManager = isManager,
            joinedAtMillis = joinedAtMillis,
          )
        )
      )
    }

    val userRef = db.collection(USERS).document(cleanUid)
    val memberRef = db.collection(MESS_MEMBERS).document("${cleanMessId}_${cleanUid}")

    val userReg = userRef.addSnapshotListener { snap, error ->
      if (error != null) {
        Log.w(TAG, "Unable to observe user doc for member profile $USERS/$cleanUid", error)
        handleFirestoreError(error, OperationType.GET, userRef.path)
        if (!userLoaded) {
          failed = true
          trySend(Result.failure(error))
        }
        return@addSnapshotListener
      }
      userLoaded = true
      userSnapData = snap
      emitCombined()
    }

    val memberReg = memberRef.addSnapshotListener { snap, error ->
      if (error != null) {
        Log.w(TAG, "Unable to observe member doc for member profile $MESS_MEMBERS/${cleanMessId}_${cleanUid}", error)
        handleFirestoreError(error, OperationType.GET, memberRef.path)
        failed = true
        trySend(Result.failure(error))
        return@addSnapshotListener
      }
      memberLoaded = true
      memberSnapData = snap
      emitCombined()
    }

    awaitClose {
      userReg.remove()
      memberReg.remove()
    }
  }

  fun observeUsersPhotos(userIds: List<String>): Flow<Map<String, UserPhotoSnapshot>> = callbackFlow {
    val distinctIds = userIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (distinctIds.isEmpty()) {
      trySend(emptyMap())
      awaitClose { }
      return@callbackFlow
    }

    val photoMap = mutableMapOf<String, UserPhotoSnapshot>()
    val registrations = mutableListOf<ListenerRegistration>()

    distinctIds.forEach { uid ->
      val docRef = db.collection(USERS).document(uid)
      val reg = docRef.addSnapshotListener { snap, error ->
        if (error != null) {
          Log.w(TAG, "Unable to observe live user fields for $USERS/$uid (code=${error.code})", error)
          handleFirestoreError(error, OperationType.GET, docRef.path)
          return@addSnapshotListener
        }
        val entry = UserPhotoSnapshot(
          photoData = snap?.getString("photoData")?.trim().orEmpty(),
          photoUrl = shortHttpsUrlOrEmpty(snap?.getString("photoUrl")),
          name = snap?.getString("name")?.trim().orEmpty(),
          phone = snap?.getString("phone")?.trim().orEmpty(),
          userExists = snap?.exists() == true,
        )
        synchronized(photoMap) {
          if (photoMap[uid] != entry || uid !in photoMap) {
            photoMap[uid] = entry
            trySend(photoMap.toMap())
          }
        }
      }
      registrations += reg
    }

    awaitClose {
      registrations.forEach { it.remove() }
    }
  }

  fun observePendingJoinRequests(messId: String): Flow<List<PendingJoinRequest>> {
    val queryRef = db.collection(JOIN_REQUESTS)
      .whereEqualTo("messId", messId)
      .whereEqualTo("status", "pending")
    return queryRef.snapshots()
      .map { snap ->
        snap.documents
          .sortedByDescending { it.getTimestamp("createdAt")?.toDate()?.time ?: 0L }
          .map { doc ->
            val userId = doc.getString("userId").orEmpty()
            val name = doc.getString("userName")?.trim().takeIf { !it.isNullOrEmpty() } ?: "ব্যবহারকারী"
            val phone = doc.getString("userPhone").orEmpty()
            val photoUrl = shortHttpsUrlOrEmpty(doc.getString("userPhotoUrl"))
            val ts = doc.getTimestamp("createdAt")
            PendingJoinRequest(
              id = doc.id,
              userId = userId,
              nameBn = name,
              nameEn = name,
              initials = computeInitials(name),
              phone = phone,
              photoUrl = photoUrl,
              photoData = "",
              requestedTimeBn = formatTimeBn(ts),
              requestedTimeEn = formatTimeEn(ts),
            )
          }
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.LIST, "$JOIN_REQUESTS?messId=$messId")
        emit(emptyList())
      }
  }

  fun observeLatestUserJoinRequest(uid: String): Flow<UserJoinRequestStatus?> {
    val queryRef = db.collection(JOIN_REQUESTS).whereEqualTo("userId", uid)
    return queryRef.snapshots()
      .map { snap ->
        snap.documents
          .maxByOrNull { doc ->
            val decided = doc.getTimestamp("decidedAt")?.toDate()?.time ?: 0L
            val created = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
            maxOf(decided, created)
          }
          ?.let { doc ->
            val decided = doc.getTimestamp("decidedAt")?.toDate()?.time ?: 0L
            val created = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
            UserJoinRequestStatus(
              requestId = doc.id,
              messId = doc.getString("messId").orEmpty(),
              status = doc.getString("status").orEmpty(),
              updatedAtMillis = maxOf(decided, created),
            )
          }
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.LIST, "$JOIN_REQUESTS?userId=$uid")
        emit(null)
      }
  }

  suspend fun createMess(name: String, area: String): Result<CreatedMessResult> {
    val currentUser = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
    val uid = currentUser.uid
    val cleanName = name.trim()
    val cleanArea = area.trim()

    return try {
      val userRef = db.collection(USERS).document(uid)
      val userSnap = userRef.get().await()
      val existingMessId = userSnap.getString("activeMessId")?.trim().orEmpty()
      if (existingMessId.isNotEmpty()) {
        return Result.failure(AlreadyInMessException())
      }

      val userName = userSnap.getString("name")?.trim().takeIf { !it.isNullOrEmpty() }
        ?: currentUser.displayName?.trim().takeIf { !it.isNullOrEmpty() }
        ?: currentUser.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "Manager"
      val userPhone = userSnap.getString("phone")?.trim()
        ?: currentUser.phoneNumber?.trim().orEmpty()
      val userEmail = userSnap.getString("email")?.trim().takeIf { !it.isNullOrEmpty() }
        ?: currentUser.email?.trim().orEmpty()
      val userPhotoUrl = shortHttpsUrlOrEmpty(
        userSnap.getString("photoUrl")?.trim().takeIf { !it.isNullOrEmpty() }
          ?: currentUser.photoUrl?.toString()?.trim().orEmpty()
      )

      val code = generateUniqueInviteCode()
      val messRef = db.collection(MESSES).document()
      val messId = messRef.id
      val codeRef = db.collection(INVITE_CODES).document(code)
      val memberRef = db.collection(MESS_MEMBERS).document("${messId}_${uid}")
      val settingsRef = db.collection(MESS_SETTINGS).document(messId)

      val batch = db.batch()
      batch.set(
        messRef,
        mapOf(
          "name" to cleanName,
          "area" to cleanArea,
          "createdBy" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "inviteCode" to code,
          "inviteCodeActive" to true,
        )
      )
      batch.set(
        codeRef,
        mapOf(
          "messId" to messId,
          "active" to true,
        )
      )
      batch.set(
        memberRef,
        mapOf(
          "messId" to messId,
          "userId" to uid,
          "userName" to userName,
          "userPhone" to userPhone,
          "userPhotoUrl" to userPhotoUrl,
          "role" to "manager",
          "status" to "active",
          "joinedAt" to FieldValue.serverTimestamp(),
        )
      )
      batch.set(
        settingsRef,
        mapOf(
          "minimumMeal" to 0,
        )
      )
      if (userSnap.exists()) {
        batch.update(userRef, "activeMessId", messId)
      } else {
        batch.set(
          userRef,
          mapOf(
            "name" to userName,
            "phone" to userPhone,
            "email" to userEmail,
            "photoUrl" to userPhotoUrl,
            "photoData" to "",
            "activeMessId" to messId,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
      }

      batch.commit().await()
      Result.success(
        CreatedMessResult(
          messId = messId,
          inviteCode = code,
          name = cleanName,
          area = cleanArea,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, MESSES)
      Result.failure(e)
    }
  }

  suspend fun submitJoinRequest(rawCode: String): Result<String> {
    val currentUser = auth.currentUser ?: return Result.failure(NotSignedInException())
    val uid = currentUser.uid
    val code = rawCode.trim().uppercase(Locale.US)
    if (code.isEmpty() || "/" in code || "\\" in code) {
      return Result.failure(InvalidInviteCodeException())
    }

    return try {
      val userRef = db.collection(USERS).document(uid)
      val userSnap = userRef.get().await()
      val activeMessId = userSnap.getString("activeMessId")?.trim().orEmpty()
      if (activeMessId.isNotEmpty()) {
        return Result.failure(AlreadyInMessException())
      }

      // Direct document get on invite_codes/{code} — collection queries on invite_codes are denied by rules.
      val codeSnap = db.collection(INVITE_CODES).document(code).get().await()
      if (!codeSnap.exists() || codeSnap.getBoolean("active") != true) {
        return Result.failure(InvalidInviteCodeException())
      }
      val messId = codeSnap.getString("messId")?.trim().orEmpty()
      if (messId.isEmpty() || "/" in messId || "\\" in messId) {
        return Result.failure(InvalidInviteCodeException())
      }

      // Check existing requests via userId-filtered query instead of direct get() on a non-existent doc
      // (rules reject direct get() when the document does not exist yet because resource is null).
      val requestId = "${messId}_${uid}"
      val myRequestsSnap = db.collection(JOIN_REQUESTS)
        .whereEqualTo("userId", uid)
        .get()
        .await()
      val existingForMess = myRequestsSnap.documents.firstOrNull {
        it.id == requestId || it.getString("messId") == messId
      }
      if (existingForMess != null && existingForMess.getString("status") == "pending") {
        return Result.failure(DuplicatePendingRequestException())
      }

      val userName = (
        userSnap.getString("name")?.trim().takeIf { !it.isNullOrEmpty() }
          ?: currentUser.displayName?.trim().takeIf { !it.isNullOrEmpty() }
          ?: currentUser.email?.substringBefore("@")?.trim()?.takeIf { it.isNotEmpty() }
          ?: "ব্যবহারকারী"
        ).take(100)
      val userPhone = (
        userSnap.getString("phone")?.trim()
          ?: currentUser.phoneNumber?.trim().orEmpty()
        ).take(30)
      val userPhotoUrl = shortHttpsUrlOrEmpty(
        userSnap.getString("photoUrl")?.trim().takeIf { !it.isNullOrEmpty() }
          ?: currentUser.photoUrl?.toString()?.trim().orEmpty()
      )

      val payload = mutableMapOf<String, Any?>(
        "messId" to messId,
        "userId" to uid,
        "userName" to userName,
        "status" to "pending",
        "createdAt" to FieldValue.serverTimestamp(),
        "decidedBy" to "",
        "decidedAt" to null,
      )
      if (userPhone.isNotEmpty()) {
        payload["userPhone"] = userPhone
      }
      if (userPhotoUrl.isNotEmpty()) {
        payload["userPhotoUrl"] = userPhotoUrl
      }

      val reqRef = db.collection(JOIN_REQUESTS).document(requestId)
      reqRef.set(payload).await()

      Result.success(messId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, JOIN_REQUESTS)
      Result.failure(e)
    }
  }

  suspend fun approveJoinRequest(messId: String, request: PendingJoinRequest): Result<Unit> {
    val managerUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val reqRef = db.collection(JOIN_REQUESTS).document(request.id)
    val memberRef = db.collection(MESS_MEMBERS).document("${messId}_${request.userId}")
    val targetUserRef = db.collection(USERS).document(request.userId)

    return try {
      val batch = db.batch()
      batch.update(
        reqRef,
        mapOf(
          "status" to "approved",
          "decidedBy" to managerUid,
          "decidedAt" to FieldValue.serverTimestamp(),
        )
      )
      batch.set(
        memberRef,
        mapOf(
          "messId" to messId,
          "userId" to request.userId,
          "userName" to request.nameBn,
          "userPhone" to request.phone,
          "userPhotoUrl" to shortHttpsUrlOrEmpty(request.photoUrl),
          "role" to "member",
          "status" to "active",
          "joinedAt" to FieldValue.serverTimestamp(),
        )
      )
      batch.update(targetUserRef, "activeMessId", messId)
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      handleFirestoreError(e, OperationType.WRITE, reqRef.path)
      if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
        val stillManager = try {
          val myMember = db.collection(MESS_MEMBERS).document("${messId}_${managerUid}").get().await()
          myMember.exists() && myMember.getString("status") == "active" && myMember.getString("role") == "manager"
        } catch (_: Exception) {
          false
        }
        if (stillManager) {
          return Result.failure(TargetUserAlreadyInMessException())
        }
      }
      Result.failure(e)
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, reqRef.path)
      Result.failure(e)
    }
  }

  suspend fun rejectJoinRequest(request: PendingJoinRequest): Result<Unit> {
    val managerUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val reqRef = db.collection(JOIN_REQUESTS).document(request.id)
    return try {
      reqRef.update(
        mapOf(
          "status" to "rejected",
          "decidedBy" to managerUid,
          "decidedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, reqRef.path)
      Result.failure(e)
    }
  }

  suspend fun leaveMess(messId: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val memberRef = db.collection(MESS_MEMBERS).document("${messId}_${uid}")
    val userRef = db.collection(USERS).document(uid)

    return try {
      val memberSnap = memberRef.get().await()
      if (memberSnap.getString("role") == "manager") {
        return Result.failure(ManagerMustTransferBeforeLeaveException())
      }
      val batch = db.batch()
      batch.update(memberRef, "status", "left")
      batch.update(userRef, "activeMessId", "")
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, memberRef.path)
      Result.failure(e)
    }
  }

  suspend fun kickMember(messId: String, targetUserId: String): Result<Unit> {
    val currentUid = auth.currentUser?.uid ?: return Result.failure(NotSignedInException())
    val cleanMessId = messId.trim()
    val cleanTargetId = targetUserId.trim()
    if (cleanMessId.isEmpty() || cleanTargetId.isEmpty()) {
      return Result.failure(IllegalArgumentException("Missing messId or userId"))
    }
    if (cleanTargetId == currentUid) {
      return Result.failure(CannotKickSelfException())
    }
    val memberRef = db.collection(MESS_MEMBERS).document("${cleanMessId}_${cleanTargetId}")
    val userRef = db.collection(USERS).document(cleanTargetId)

    return try {
      val memberSnap = memberRef.get().await()
      if (!memberSnap.exists() || memberSnap.getString("status") != "active") {
        return Result.failure(TargetMemberNotActiveException())
      }
      if (memberSnap.getString("role") == "manager") {
        return Result.failure(CannotKickManagerException())
      }
      val batch = db.batch()
      batch.update(memberRef, "status", "left")
      batch.update(userRef, "activeMessId", "")
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, memberRef.path)
      Result.failure(e)
    }
  }

  suspend fun transferManagerRole(
    messId: String,
    targetUserId: String,
    notificationTitle: String? = null,
    notificationBody: String? = null,
  ): Result<Unit> {
    val currentUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val transferRef = db.collection(MANAGER_TRANSFERS).document()
    val targetRef = db.collection(MESS_MEMBERS).document("${messId}_${targetUserId}")
    val oldManagerRef = db.collection(MESS_MEMBERS).document("${messId}_${currentUid}")

    return try {
      val batch = db.batch()
      batch.set(
        transferRef,
        mapOf(
          "messId" to messId,
          "fromUserId" to currentUid,
          "toUserId" to targetUserId,
          "status" to "completed",
          "createdAt" to FieldValue.serverTimestamp(),
          "completedAt" to FieldValue.serverTimestamp(),
        )
      )
      batch.update(targetRef, "role", "manager")
      batch.update(oldManagerRef, "role", "member")
      val cleanNotifTitle = notificationTitle?.trim().orEmpty()
      val cleanNotifBody = notificationBody?.trim().orEmpty()
      if (cleanNotifTitle.isNotEmpty() && cleanNotifBody.isNotEmpty()) {
        val notifRef = db.collection(NOTIFICATIONS).document()
        batch.set(
          notifRef,
          mapOf(
            "messId" to messId,
            "title" to cleanNotifTitle.take(160),
            "body" to cleanNotifBody.take(500),
            "type" to NotificationTypes.MEMBER,
            "createdBy" to currentUid,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, transferRef.path)
      Result.failure(e)
    }
  }

  suspend fun regenerateInviteCode(messId: String, oldCode: String): Result<String> {
    return try {
      val newCode = generateUniqueInviteCode()
      val batch = db.batch()
      val cleanOldCode = oldCode.trim().uppercase(Locale.US)
      if (cleanOldCode.isNotEmpty() && cleanOldCode != newCode) {
        val oldCodeRef = db.collection(INVITE_CODES).document(cleanOldCode)
        val oldSnap = oldCodeRef.get().await()
        if (oldSnap.exists()) {
          batch.update(oldCodeRef, "active", false)
        }
      }
      batch.set(
        db.collection(INVITE_CODES).document(newCode),
        mapOf(
          "messId" to messId,
          "active" to true,
        )
      )
      batch.update(
        db.collection(MESSES).document(messId),
        mapOf(
          "inviteCode" to newCode,
          "inviteCodeActive" to true,
        )
      )
      batch.commit().await()
      Result.success(newCode)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "$MESSES/$messId")
      Result.failure(e)
    }
  }

  fun observeMessDeposits(messId: String): Flow<List<DepositEntry>> {
    val queryRef = db.collection(DEPOSITS).whereEqualTo("messId", messId)
    return queryRef.snapshots()
      .map { snap ->
        snap.documents.map { doc ->
          val createdAt = doc.getTimestamp(
            "createdAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )?.toDate()?.time
          DepositEntry(
            id = doc.id,
            messId = doc.getString("messId").orEmpty(),
            userId = doc.getString("userId").orEmpty(),
            amount = (doc.get("amount") as? Number)?.toInt() ?: 0,
            method = doc.getString("method").orEmpty(),
            note = doc.getString("note").orEmpty(),
            recordedBy = doc.getString("recordedBy").orEmpty(),
            type = doc.getString("type") ?: DepositTypes.DEPOSIT,
            relatedDepositId = doc.getString("relatedDepositId").orEmpty(),
            receiptNo = doc.getString("receiptNo").orEmpty(),
            date = bengaliToAsciiDigits(doc.getString("date").orEmpty()).trim(),
            createdAtMillis = createdAt,
          )
        }.let { DepositLedgerCalculator.sortHistoryNewestFirst(it) }
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.LIST, "$DEPOSITS?messId=$messId")
        emit(emptyList())
      }
  }

  suspend fun recordDeposit(
    messId: String,
    memberId: String,
    amount: Int,
    method: String,
    note: String,
    currentBalanceBefore: Int,
    dateIso: String = formatIsoDateFromMillis(System.currentTimeMillis()),
  ): Result<RecordDepositResult> {
    val managerUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val cleanNote = note.trim()
    val depositRef = db.collection(DEPOSITS).document()
    val depositId = depositRef.id
    val nowMillis = System.currentTimeMillis()
    val receiptNo = generateReceiptNumber(nowMillis)
    val cleanDate = bengaliToAsciiDigits(dateIso).trim().ifEmpty { formatIsoDateFromMillis(nowMillis) }

    return try {
      val payload = mapOf(
        "messId" to messId,
        "userId" to memberId,
        "amount" to amount,
        "method" to method,
        "note" to cleanNote,
        "recordedBy" to managerUid,
        "type" to DepositTypes.DEPOSIT,
        "relatedDepositId" to "",
        "receiptNo" to receiptNo,
        "receiptUrl" to "",
        "date" to cleanDate,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      depositRef.set(payload).await()
      Result.success(
        RecordDepositResult(
          depositId = depositId,
          memberId = memberId,
          amount = amount,
          method = method,
          receiptNo = receiptNo,
          newBalance = currentBalanceBefore + amount,
          date = cleanDate,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, depositRef.path)
      Result.failure(e)
    }
  }

  suspend fun recordDeduction(
    messId: String,
    memberId: String,
    amount: Int,
    reason: String,
    dateIso: String = formatIsoDateFromMillis(System.currentTimeMillis()),
  ): Result<Unit> {
    val managerUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docRef = db.collection(DEPOSITS).document()
    val cleanDate = bengaliToAsciiDigits(dateIso).trim().ifEmpty { formatIsoDateFromMillis(System.currentTimeMillis()) }
    return try {
      val payload = mapOf(
        "messId" to messId,
        "userId" to memberId,
        "amount" to amount,
        "method" to "",
        "note" to reason.trim(),
        "recordedBy" to managerUid,
        "type" to DepositTypes.DEDUCTION,
        "relatedDepositId" to "",
        "receiptNo" to "",
        "receiptUrl" to "",
        "date" to cleanDate,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun recordReversal(
    messId: String,
    originalEntry: DepositEntry,
    reason: String = "",
  ): Result<Unit> {
    val managerUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docRef = db.collection(DEPOSITS).document()
    return try {
      val payload = mapOf(
        "messId" to messId,
        "userId" to originalEntry.userId,
        "amount" to originalEntry.amount,
        "method" to "",
        "note" to reason.trim(),
        "recordedBy" to managerUid,
        "type" to DepositTypes.REVERSAL,
        "relatedDepositId" to originalEntry.id,
        "receiptNo" to "",
        "receiptUrl" to "",
        "createdAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  fun observeMessSettlements(
    messId: String,
    uid: String,
    isManager: Boolean,
  ): Flow<List<SettlementEntry>> {
    val queryRef = if (isManager) {
      db.collection(SETTLEMENTS).whereEqualTo("messId", messId)
    } else {
      db.collection(SETTLEMENTS)
        .whereEqualTo("messId", messId)
        .whereEqualTo("userId", uid)
    }
    return queryRef.snapshots()
      .map { snap ->
        snap.documents.map { doc ->
          val createdAt = doc.getTimestamp(
            "createdAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )?.toDate()?.time
          val lastReminderAt = doc.getTimestamp(
            "lastReminderAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )?.toDate()?.time
          SettlementEntry(
            id = doc.id,
            messId = doc.getString("messId")?.trim().orEmpty(),
            userId = doc.getString("userId")?.trim().orEmpty(),
            month = bengaliToAsciiDigits(doc.getString("month").orEmpty()).trim(),
            totalDeposits = (doc.get("totalDeposits") as? Number)?.toInt() ?: 0,
            deductionsTotal = (doc.get("deductionsTotal") as? Number)?.toInt() ?: 0,
            balanceBefore = (doc.get("balanceBefore") as? Number)?.toInt() ?: 0,
            billAmount = (doc.get("billAmount") as? Number)?.toInt() ?: 0,
            result = (doc.get("result") as? Number)?.toInt() ?: 0,
            totalMeals = doc.getString("totalMeals")?.trim().orEmpty(),
            handoverDate = doc.getString("handoverDate")?.trim().orEmpty(),
            status = doc.getString("status")
              ?.trim()
              ?.lowercase(Locale.US)
              ?.ifEmpty { SettlementStatuses.PENDING }
              ?: SettlementStatuses.PENDING,
            createdBy = doc.getString("createdBy")?.trim().orEmpty(),
            createdAtMillis = createdAt,
            lastReminderAtMillis = lastReminderAt,
          )
        }.sortedWith(
          compareByDescending<SettlementEntry> { it.month }
            .thenByDescending { it.createdAtMillis ?: Long.MAX_VALUE }
        )
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.LIST, "$SETTLEMENTS?messId=$messId")
        emit(emptyList())
      }
  }

  suspend fun updateSettlementLastReminder(settlementId: String): Result<Unit> {
    if (auth.currentUser == null) return Result.failure(NotSignedInException())
    val cleanId = settlementId.trim()
    if (cleanId.isEmpty() || "/" in cleanId || "\\" in cleanId) {
      return Result.failure(IllegalArgumentException("Invalid settlement ID"))
    }
    val ref = db.collection(SETTLEMENTS).document(cleanId)
    return try {
      ref.update(mapOf("lastReminderAt" to FieldValue.serverTimestamp())).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun createMonthlySettlements(
    messId: String,
    monthId: String,
    handoverDate: String,
    drafts: List<SettlementMemberDraft>,
  ): Result<List<SettlementEntry>> {
    val managerUid = auth.currentUser?.uid ?: return Result.failure(NotSignedInException())
    val cleanMessId = messId.trim()
    val cleanMonth = bengaliToAsciiDigits(monthId).trim()
    val cleanHandoverDate = bengaliToAsciiDigits(handoverDate).trim().take(32)

    if (cleanMessId.isEmpty() || cleanMessId.length > 128 || "/" in cleanMessId || "\\" in cleanMessId) {
      return Result.failure(
        SettlementDiagnosticException(
          step = "PRECHECK draft",
          message = "অবৈধ মেস আইডি (messId='$cleanMessId')",
        )
      )
    }
    if (!cleanMonth.matches(Regex("^[0-9]{4}-[0-9]{2}$"))) {
      return Result.failure(
        SettlementDiagnosticException(
          step = "PRECHECK draft",
          message = "অবৈধ মাসের ফরম্যাট (month='$cleanMonth', প্রত্যাশিত: YYYY-MM)",
        )
      )
    }
    if (cleanHandoverDate.isEmpty() || cleanHandoverDate.length > 32) {
      return Result.failure(
        SettlementDiagnosticException(
          step = "PRECHECK draft",
          message = "টাকা হস্তান্তরের তারিখ অবৈধ (handoverDate='$cleanHandoverDate')",
        )
      )
    }
    if (drafts.isEmpty()) {
      return Result.failure(
        SettlementDiagnosticException(
          step = "PRECHECK draft",
          message = "নিষ্পত্তির জন্য কোনো সক্রিয় সদস্য নেই",
        )
      )
    }

    // 1. Validate every draft locally before any Firestore write
    val invalidDraftReasons = mutableListOf<String>()
    val seenUserIds = mutableSetOf<String>()
    for (draft in drafts) {
      val cleanUserId = draft.userId.trim()
      val label = draft.memberName.trim().ifBlank { cleanUserId.ifBlank { "অজানা সদস্য" } }
      val uidTag = cleanUserId.ifBlank { "ফাঁকা" }
      if (cleanUserId.isEmpty() || cleanUserId.length > 128 || "/" in cleanUserId || "\\" in cleanUserId) {
        invalidDraftReasons += "$label (uid=$uidTag): userId অবৈধ"
        continue
      }
      if (!seenUserIds.add(cleanUserId)) {
        invalidDraftReasons += "$label (uid=$uidTag): ডুপ্লিকেট সদস্য এন্ট্রি"
        continue
      }
      val settlementId = "${cleanMessId}_${cleanMonth}_${cleanUserId}"
      if (settlementId.length > 128 || "/" in settlementId || "\\" in settlementId) {
        invalidDraftReasons += "$label (uid=$uidTag): settlementId দৈর্ঘ্য/অক্ষর অবৈধ ($settlementId)"
      }
      if (draft.billAmount < 0 || draft.billAmount > 10_000_000) {
        invalidDraftReasons += "$label (uid=$uidTag): billAmount=${draft.billAmount} (সীমা 0..10000000)"
      }
      val expectedResult = draft.balanceBefore - draft.billAmount
      if (draft.result != expectedResult) {
        invalidDraftReasons += "$label (uid=$uidTag): result=${draft.result} কিন্তু balanceBefore(${draft.balanceBefore}) - billAmount(${draft.billAmount}) = $expectedResult"
      }
      val normalizedMeals = bengaliToAsciiDigits(draft.totalMeals).trim()
      if (normalizedMeals.length > 32) {
        invalidDraftReasons += "$label (uid=$uidTag): totalMeals দৈর্ঘ্য ${normalizedMeals.length} (সর্বোচ্চ ৩২)"
      }
    }
    if (invalidDraftReasons.isNotEmpty()) {
      val detail = invalidDraftReasons.joinToString("\n• ")
      return Result.failure(
        SettlementDiagnosticException(
          step = "PRECHECK draft",
          message = "ব্যাচ শুরু হয়নি — নিচের ড্রাফট তথ্যে সমস্যা আছে:\n• $detail",
        )
      )
    }

    // 2. Verify live mess_members docs for the manager and every draft member (single list query)
    val membersByDocId = try {
      val snap = db.collection(MESS_MEMBERS)
        .whereEqualTo("messId", cleanMessId)
        .get()
        .await()
      snap.documents.associateBy { it.id }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, "$MESS_MEMBERS?messId=$cleanMessId")
      return Result.failure(
        SettlementDiagnosticException(
          step = "LIST mess_members",
          message = "সদস্যদের লাইভ তথ্য যাচাই ব্যর্থ (LIST $MESS_MEMBERS?messId=$cleanMessId): ${e.message ?: e::class.java.simpleName}",
          cause = e,
        )
      )
    }

    val invalidMemberReasons = mutableListOf<String>()
    val managerDocId = "${cleanMessId}_${managerUid}"
    val managerDoc = membersByDocId[managerDocId]
    if (managerDoc == null) {
      invalidMemberReasons += "ম্যানেজার (uid=$managerUid): $MESS_MEMBERS/$managerDocId ডকুমেন্ট পাওয়া যায়নি"
    } else {
      val docMessId = managerDoc.getString("messId")?.trim().orEmpty()
      val docUserId = managerDoc.getString("userId")?.trim().orEmpty()
      val docStatus = managerDoc.getString("status")?.trim().orEmpty()
      val docRole = managerDoc.getString("role")?.trim().orEmpty()
      if (docMessId != cleanMessId) {
        invalidMemberReasons += "ম্যানেজার ($managerDocId): messId='$docMessId' (প্রত্যাশিত '$cleanMessId')"
      }
      if (docUserId != managerUid) {
        invalidMemberReasons += "ম্যানেজার ($managerDocId): userId='$docUserId' (প্রত্যাশিত '$managerUid')"
      }
      if (docStatus != "active") {
        invalidMemberReasons += "ম্যানেজার ($managerDocId): status='$docStatus' (প্রত্যাশিত 'active')"
      }
      if (docRole != "manager") {
        invalidMemberReasons += "ম্যানেজার ($managerDocId): role='$docRole' (প্রত্যাশিত 'manager')"
      }
    }

    for (draft in drafts) {
      val cleanUserId = draft.userId.trim()
      val label = draft.memberName.trim().ifBlank { cleanUserId }
      val memberDocId = "${cleanMessId}_${cleanUserId}"
      val memberDoc = membersByDocId[memberDocId]
      if (memberDoc == null) {
        invalidMemberReasons += "$label (uid=$cleanUserId): $MESS_MEMBERS/$memberDocId ডকুমেন্ট নেই"
        continue
      }
      val docMessId = memberDoc.getString("messId")?.trim().orEmpty()
      val docUserId = memberDoc.getString("userId")?.trim().orEmpty()
      val docStatus = memberDoc.getString("status")?.trim().orEmpty()
      val docRole = memberDoc.getString("role")?.trim().orEmpty()
      if (docMessId != cleanMessId) {
        invalidMemberReasons += "$label ($memberDocId): messId='$docMessId' (প্রত্যাশিত '$cleanMessId')"
      }
      if (docUserId != cleanUserId) {
        invalidMemberReasons += "$label ($memberDocId): userId='$docUserId' (প্রত্যাশিত '$cleanUserId')"
      }
      if (docStatus != "active") {
        invalidMemberReasons += "$label ($memberDocId): status='$docStatus' (প্রত্যাশিত 'active')"
      }
      if (docRole != "manager" && docRole != "member") {
        invalidMemberReasons += "$label ($memberDocId): role='$docRole' (প্রত্যাশিত 'manager' বা 'member')"
      }
    }

    if (invalidMemberReasons.isNotEmpty()) {
      val detail = invalidMemberReasons.joinToString("\n• ")
      return Result.failure(
        SettlementDiagnosticException(
          step = "PRECHECK mess_members",
          message = "ব্যাচ শুরু হয়নি — নিচের mess_members তথ্যে সমস্যা আছে:\n• $detail",
        )
      )
    }

    // 3. Check existing settlements for this month (separate step so LIST errors are unmistakable)
    val existingById = try {
      val existingForMonthSnap = db.collection(SETTLEMENTS)
        .whereEqualTo("messId", cleanMessId)
        .get()
        .await()
      existingForMonthSnap.documents
        .filter { it.getString("month") == cleanMonth }
        .associateBy { it.id }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, "$SETTLEMENTS?messId=$cleanMessId")
      return Result.failure(
        SettlementDiagnosticException(
          step = "LIST settlements",
          message = "আগের নিষ্পত্তি যাচাই ব্যর্থ (LIST $SETTLEMENTS?messId=$cleanMessId): ${e.message ?: e::class.java.simpleName}",
          cause = e,
        )
      )
    }

    val pendingDrafts = drafts.filter { draft ->
      val cleanUserId = draft.userId.trim()
      val settlementId = "${cleanMessId}_${cleanMonth}_${cleanUserId}"
      settlementId !in existingById
    }

    // 4. Write in chunks of 5 members so each batch stays strictly within Firestore's 20 rule-read limit
    //    (each unique mess_members doc uses exists() + get() = 2 calls; 1 manager + 5 members = max 12 calls).
    val createdEntries = mutableListOf<SettlementEntry>()
    val chunks = pendingDrafts.chunked(SETTLEMENT_BATCH_CHUNK_SIZE)
    for ((chunkIndex, chunk) in chunks.withIndex()) {
      val batch = db.batch()
      val chunkMemberLabels = chunk.joinToString(", ") {
        val label = it.memberName.trim().ifBlank { it.userId.trim() }
        "$label(${it.userId.trim()})"
      }
      chunk.forEach { draft ->
        val cleanUserId = draft.userId.trim()
        val settlementId = "${cleanMessId}_${cleanMonth}_${cleanUserId}"
        val settlementRef = db.collection(SETTLEMENTS).document(settlementId)
        val depositRef = db.collection(DEPOSITS).document()
        val safeBill = draft.billAmount.coerceIn(0, 10_000_000)
        val resultVal = draft.balanceBefore - safeBill
        val mealsStr = bengaliToAsciiDigits(draft.totalMeals).trim().take(32)

        batch.set(
          settlementRef,
          mapOf(
            "messId" to cleanMessId,
            "userId" to cleanUserId,
            "month" to cleanMonth,
            "totalDeposits" to draft.totalDeposits,
            "deductionsTotal" to draft.deductionsTotal,
            "balanceBefore" to draft.balanceBefore,
            "billAmount" to safeBill,
            "result" to resultVal,
            "totalMeals" to mealsStr,
            "handoverDate" to cleanHandoverDate,
            "status" to SettlementStatuses.PENDING,
            "pdfUrl" to "",
            "createdBy" to managerUid,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )

        batch.set(
          depositRef,
          mapOf(
            "messId" to cleanMessId,
            "userId" to cleanUserId,
            "amount" to safeBill,
            "method" to "",
            "note" to cleanMonth,
            "recordedBy" to managerUid,
            "type" to DepositTypes.SETTLEMENT,
            "relatedDepositId" to settlementId,
            "receiptNo" to "",
            "receiptUrl" to "",
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )

        createdEntries += SettlementEntry(
          id = settlementId,
          messId = cleanMessId,
          userId = cleanUserId,
          month = cleanMonth,
          totalDeposits = draft.totalDeposits,
          deductionsTotal = draft.deductionsTotal,
          balanceBefore = draft.balanceBefore,
          billAmount = safeBill,
          result = resultVal,
          totalMeals = mealsStr,
          handoverDate = cleanHandoverDate,
          status = SettlementStatuses.PENDING,
          createdBy = managerUid,
        )
      }
      try {
        batch.commit().await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val stepName = "BATCH COMMIT settlements+deposits (ধাপ ${chunkIndex + 1}/${chunks.size})"
        handleFirestoreError(e, OperationType.WRITE, "$SETTLEMENTS+$DEPOSITS[chunk=${chunkIndex + 1}/${chunks.size}]")
        return Result.failure(
          SettlementDiagnosticException(
            step = stepName,
            message = "$stepName ব্যর্থ • সদস্য: $chunkMemberLabels • কারণ: ${e.message ?: e::class.java.simpleName}",
            cause = e,
          )
        )
      }
    }

    return Result.success(createdEntries)
  }

  suspend fun completeMemberSettlement(
    messId: String,
    settlement: SettlementEntry,
    clearAmount: Int,
  ): Result<Unit> {
    val managerUid = auth.currentUser?.uid ?: return Result.failure(NotSignedInException())
    if (settlement.id.isBlank()) {
      return Result.failure(IllegalArgumentException("Missing settlement ID"))
    }
    return try {
      val batch = db.batch()
      val depositRef = db.collection(DEPOSITS).document()
      val settlementRef = db.collection(SETTLEMENTS).document(settlement.id)

      batch.set(
        depositRef,
        mapOf(
          "messId" to messId,
          "userId" to settlement.userId,
          "amount" to clearAmount,
          "method" to "",
          "note" to settlement.month,
          "recordedBy" to managerUid,
          "type" to DepositTypes.SETTLEMENT_CLEAR,
          "relatedDepositId" to settlement.id,
          "receiptNo" to "",
          "receiptUrl" to "",
          "createdAt" to FieldValue.serverTimestamp(),
        )
      )
      batch.update(settlementRef, "status", SettlementStatuses.COMPLETED)
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "$SETTLEMENTS/${settlement.id}")
      Result.failure(e)
    }
  }

  fun observeMessMeals(messId: String): Flow<List<MealRecord>> {
    val queryRef = db.collection(MEALS).whereEqualTo("messId", messId)
    return queryRef.snapshots()
      .map { snap ->
        snap.documents.map { doc ->
          val updatedAt = doc.getTimestamp(
            "updatedAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )?.toDate()?.time
          MealRecord(
            id = doc.id,
            messId = doc.getString("messId").orEmpty(),
            userId = doc.getString("userId").orEmpty(),
            date = doc.getString("date").orEmpty(),
            breakfast = (doc.get("breakfast") as? Number)?.toDouble() ?: 0.0,
            lunch = (doc.get("lunch") as? Number)?.toDouble() ?: 0.0,
            dinner = (doc.get("dinner") as? Number)?.toDouble() ?: 0.0,
            guest = (doc.get("guest") as? Number)?.toDouble() ?: 0.0,
            updatedBy = doc.getString("updatedBy").orEmpty(),
            updatedAtMillis = updatedAt,
          )
        }
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.LIST, "$MEALS?messId=$messId")
        emit(emptyList())
      }
  }

  suspend fun upsertMealRecord(
    messId: String,
    userId: String,
    dateIso: String,
    breakfast: Double,
    lunch: Double,
    dinner: Double,
    guest: Double,
  ): Result<Unit> {
    val managerUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val docId = "${messId}_${dateIso}_${userId}"
    val docRef = db.collection(MEALS).document(docId)
    return try {
      val payload = mapOf(
        "messId" to messId,
        "userId" to userId,
        "date" to dateIso,
        "breakfast" to breakfast,
        "lunch" to lunch,
        "dinner" to dinner,
        "guest" to guest,
        "updatedBy" to managerUid,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path)
      Result.failure(e)
    }
  }

  fun observeMessBazarEntries(messId: String): Flow<List<BazarEntry>> {
    val queryRef = db.collection(BAZAR_ENTRIES).whereEqualTo("messId", messId)
    return queryRef.snapshots()
      .map { snap ->
        snap.documents.map { doc ->
          val dateIso = doc.getString("date").orEmpty()
          val createdAt = doc.getTimestamp(
            "createdAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )?.toDate()?.time
          val items = doc.getString("items").orEmpty()
          val legacyBuyerId = doc.getString("buyerId").orEmpty().trim()
          val parsedBuyerIds = (doc.get("buyerIds") as? List<*>)
            ?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
            ?.distinct()
            .orEmpty()
          val parsedBuyerNames = (doc.get("buyerNames") as? List<*>)
            ?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
            .orEmpty()
          val resolvedIds = parsedBuyerIds.ifEmpty {
            if (legacyBuyerId.isNotEmpty()) listOf(legacyBuyerId) else emptyList()
          }
          val firstBuyerName = parsedBuyerNames.firstOrNull().orEmpty()
          BazarEntry(
            id = doc.id,
            dateTextBn = formatBengaliHandoverDate(dateIso),
            dateTextEn = dateIso,
            buyerNameBn = firstBuyerName,
            buyerNameEn = firstBuyerName,
            itemsBn = items,
            itemsEn = items,
            amount = (doc.get("amount") as? Number)?.toInt() ?: 0,
            messId = doc.getString("messId").orEmpty(),
            buyerId = legacyBuyerId.ifEmpty { resolvedIds.firstOrNull().orEmpty() },
            buyerIds = resolvedIds,
            buyerNames = parsedBuyerNames,
            date = dateIso,
            receiptPhotoUrl = doc.getString("receiptPhotoUrl")?.trim().orEmpty(),
            receiptPhotoData = doc.getString("receiptPhotoData")?.trim().orEmpty(),
            note = doc.getString("note").orEmpty(),
            createdBy = doc.getString("createdBy").orEmpty(),
            createdAtMillis = createdAt,
          )
        }.sortedWith(
          compareByDescending<BazarEntry> { it.date }
            .thenByDescending { it.createdAtMillis ?: Long.MAX_VALUE }
        )
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.LIST, "$BAZAR_ENTRIES?messId=$messId")
        emit(emptyList())
      }
  }

  suspend fun createBazarEntry(
    messId: String,
    buyerIds: List<String>,
    buyerNames: List<String>,
    dateIso: String,
    items: String,
    amount: Int,
    note: String,
    receiptPhotoUri: Uri?,
  ): Result<BazarSaveResult> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val cleanBuyerIds = buyerIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (cleanBuyerIds.isEmpty()) {
      return Result.failure(IllegalArgumentException("Missing buyer ID"))
    }
    val cleanBuyerNames = cleanBuyerIds.mapIndexed { idx, _ ->
      buyerNames.getOrNull(idx)?.trim()?.takeIf { it.isNotEmpty() }?.take(120) ?: "সদস্য"
    }
    val primaryBuyerId = cleanBuyerIds.first()
    val entryRef = db.collection(BAZAR_ENTRIES).document()
    val entryId = entryRef.id

    var receiptPhotoData = ""
    var photoUploadFailed = false
    if (receiptPhotoUri != null) {
      val compressed = try {
        compressPhotoUriToDataUri(appContext, receiptPhotoUri)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Bazar receipt compression failed for $messId/$entryId", e)
        null
      }
      if (compressed == null) {
        photoUploadFailed = true
      } else {
        receiptPhotoData = compressed
      }
    }

    return try {
      val payload = mapOf(
        "messId" to messId,
        "buyerId" to primaryBuyerId,
        "buyerIds" to cleanBuyerIds,
        "buyerNames" to cleanBuyerNames,
        "date" to dateIso,
        "items" to items.trim(),
        "amount" to amount,
        "receiptPhotoUrl" to "",
        "receiptPhotoData" to receiptPhotoData,
        "note" to note.trim(),
        "createdBy" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      entryRef.set(payload).await()
      Result.success(BazarSaveResult(entryId = entryId, photoUploadFailed = photoUploadFailed))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, entryRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateBazarEntry(
    messId: String,
    entryId: String,
    buyerIds: List<String>,
    buyerNames: List<String>,
    dateIso: String,
    items: String,
    amount: Int,
    note: String,
    existingReceiptUrl: String,
    existingReceiptData: String,
    newReceiptPhotoUri: Uri?,
    removeExistingPhoto: Boolean,
  ): Result<BazarSaveResult> {
    if (entryId.isBlank()) {
      return Result.failure(IllegalArgumentException("Missing bazar entry ID"))
    }
    val cleanBuyerIds = buyerIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (cleanBuyerIds.isEmpty()) {
      return Result.failure(IllegalArgumentException("Missing buyer ID"))
    }
    val cleanBuyerNames = cleanBuyerIds.mapIndexed { idx, _ ->
      buyerNames.getOrNull(idx)?.trim()?.takeIf { it.isNotEmpty() }?.take(120) ?: "সদস্য"
    }
    val primaryBuyerId = cleanBuyerIds.first()
    var receiptUrl = if (removeExistingPhoto) "" else shortHttpsUrlOrEmpty(existingReceiptUrl)
    var receiptData = if (removeExistingPhoto) "" else existingReceiptData.trim()
    var photoUploadFailed = false
    if (newReceiptPhotoUri != null) {
      val compressed = try {
        compressPhotoUriToDataUri(appContext, newReceiptPhotoUri)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Bazar receipt update compression failed for $messId/$entryId", e)
        null
      }
      if (compressed == null) {
        photoUploadFailed = true
      } else {
        receiptData = compressed
        receiptUrl = ""
      }
    }

    val entryRef = db.collection(BAZAR_ENTRIES).document(entryId)
    return try {
      entryRef.update(
        mapOf(
          "buyerId" to primaryBuyerId,
          "buyerIds" to cleanBuyerIds,
          "buyerNames" to cleanBuyerNames,
          "date" to dateIso,
          "items" to items.trim(),
          "amount" to amount,
          "note" to note.trim(),
          "receiptPhotoUrl" to receiptUrl,
          "receiptPhotoData" to receiptData,
        )
      ).await()
      Result.success(BazarSaveResult(entryId = entryId, photoUploadFailed = photoUploadFailed))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, entryRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteBazarEntry(entryId: String): Result<Unit> {
    if (entryId.isBlank()) {
      return Result.failure(IllegalArgumentException("Missing bazar entry ID"))
    }
    val entryRef = db.collection(BAZAR_ENTRIES).document(entryId)
    return try {
      entryRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, entryRef.path)
      Result.failure(e)
    }
  }

  fun observeMessExtraExpenses(messId: String): Flow<List<ExtraExpense>> =
    db.collection(EXTRA_EXPENSES)
      .whereEqualTo("messId", messId)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          val amount = (doc.get("amount") as? Number)?.toInt() ?: 0
          val splitType = doc.getString("splitType")?.trim().orEmpty()
            .ifBlank { ExtraExpenseSplitTypes.EQUAL }
          val rawSplitUsers = (doc.get("splitUserIds") as? List<*>)
            ?.mapNotNull { it as? String }
            ?.filter { it.isNotBlank() }
            ?: emptyList()
          ExtraExpense(
            id = doc.id,
            messId = doc.getString("messId")?.trim().orEmpty(),
            title = doc.getString("title")?.trim().orEmpty(),
            amount = amount,
            date = doc.getString("date")?.trim().orEmpty(),
            splitType = splitType,
            splitUserIds = if (splitType == ExtraExpenseSplitTypes.CUSTOM) rawSplitUsers else emptyList(),
            createdBy = doc.getString("createdBy")?.trim().orEmpty(),
            createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time,
          )
        }.sortedWith(
          compareByDescending<ExtraExpense> { it.date }
            .thenByDescending { it.createdAtMillis ?: 0L },
        )
      }
      .catch { e ->
        unwrapAndLog(e, OperationType.LIST, EXTRA_EXPENSES)
        emit(emptyList())
      }

  suspend fun createExtraExpense(
    messId: String,
    title: String,
    amount: Int,
    dateIso: String,
    splitType: String,
    splitUserIds: List<String>,
  ): Result<String> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    if (messId.isBlank()) return Result.failure(IllegalArgumentException("Missing mess ID"))
    val cleanTitle = title.trim()
    val resolvedUsers = if (splitType == ExtraExpenseSplitTypes.CUSTOM) {
      splitUserIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    } else {
      emptyList()
    }
    val docRef = db.collection(EXTRA_EXPENSES).document()
    return try {
      docRef.set(
        mapOf(
          "messId" to messId,
          "title" to cleanTitle,
          "amount" to amount,
          "date" to dateIso,
          "splitType" to splitType,
          "splitUserIds" to resolvedUsers,
          "createdBy" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateExtraExpense(
    expenseId: String,
    title: String,
    amount: Int,
    dateIso: String,
    splitType: String,
    splitUserIds: List<String>,
  ): Result<Unit> {
    if (expenseId.isBlank()) return Result.failure(IllegalArgumentException("Missing expense ID"))
    val cleanTitle = title.trim()
    val resolvedUsers = if (splitType == ExtraExpenseSplitTypes.CUSTOM) {
      splitUserIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    } else {
      emptyList()
    }
    val docRef = db.collection(EXTRA_EXPENSES).document(expenseId)
    return try {
      docRef.update(
        mapOf(
          "title" to cleanTitle,
          "amount" to amount,
          "date" to dateIso,
          "splitType" to splitType,
          "splitUserIds" to resolvedUsers,
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteExtraExpense(expenseId: String): Result<Unit> {
    if (expenseId.isBlank()) return Result.failure(IllegalArgumentException("Missing expense ID"))
    val docRef = db.collection(EXTRA_EXPENSES).document(expenseId)
    return try {
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateMinimumMeal(messId: String, minimumMeal: Int): Result<Unit> {
    if (messId.isBlank()) return Result.failure(IllegalArgumentException("Missing mess ID"))
    val settingsRef = db.collection(MESS_SETTINGS).document(messId)
    return try {
      settingsRef.set(
        mapOf("minimumMeal" to minimumMeal.coerceIn(0, 500)),
        SetOptions.merge(),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, settingsRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateMessRules(messId: String, minimumMeal: Int, rulesText: String): Result<Unit> {
    if (messId.isBlank()) return Result.failure(IllegalArgumentException("Missing mess ID"))
    val settingsRef = db.collection(MESS_SETTINGS).document(messId)
    val cleanRules = rulesText.trim().take(2000)
    return try {
      settingsRef.set(
        mapOf(
          "minimumMeal" to minimumMeal.coerceIn(0, 500),
          "rulesText" to cleanRules,
        ),
        SetOptions.merge(),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, settingsRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateMealOffCutoffs(
    messId: String,
    minimumMeal: Int,
    breakfastCutoff: String,
    lunchCutoff: String,
    dinnerCutoff: String,
  ): Result<Unit> {
    if (messId.isBlank()) return Result.failure(IllegalArgumentException("Missing mess ID"))
    val settingsRef = db.collection(MESS_SETTINGS).document(messId)
    return try {
      settingsRef.set(
        mapOf(
          "minimumMeal" to minimumMeal.coerceIn(0, 500),
          "breakfastCutoff" to breakfastCutoff.trim(),
          "lunchCutoff" to lunchCutoff.trim(),
          "dinnerCutoff" to dinnerCutoff.trim(),
        ),
        SetOptions.merge(),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, settingsRef.path)
      Result.failure(e)
    }
  }

  fun observeMessMonthlyReports(messId: String): Flow<List<MonthlyReport>> {
    val queryRef = db.collection(MONTHLY_REPORTS).whereEqualTo("messId", messId)
    return queryRef.snapshots()
      .map { snap ->
        snap.documents.map { doc ->
          val createdAt = doc.getTimestamp(
            "createdAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )?.toDate()?.time
          val rawMembers = (doc.get("members") as? List<*>) ?: emptyList<Any>()
          val parsedMembers = rawMembers.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val uid = (map["userId"] as? String)?.trim().orEmpty()
            if (uid.isEmpty()) return@mapNotNull null
            MonthlyReportMember(
              userId = uid,
              userName = (map["userName"] as? String)?.trim().orEmpty(),
              totalMeals = (map["totalMeals"] as? Number)?.toDouble() ?: 0.0,
              totalDeposits = (map["totalDeposits"] as? Number)?.toInt() ?: 0,
              billAmount = (map["billAmount"] as? Number)?.toInt() ?: 0,
              result = (map["result"] as? Number)?.toInt() ?: 0,
            )
          }
          MonthlyReport(
            id = doc.id,
            messId = doc.getString("messId")?.trim().orEmpty(),
            month = doc.getString("month")?.trim().orEmpty(),
            messName = doc.getString("messName")?.trim().orEmpty(),
            totalBazar = (doc.get("totalBazar") as? Number)?.toInt() ?: 0,
            totalMeals = (doc.get("totalMeals") as? Number)?.toDouble() ?: 0.0,
            mealRate = (doc.get("mealRate") as? Number)?.toDouble() ?: 0.0,
            totalExtraExpenses = (doc.get("totalExtraExpenses") as? Number)?.toInt() ?: 0,
            handoverDate = doc.getString("handoverDate")?.trim().orEmpty(),
            createdBy = doc.getString("createdBy")?.trim().orEmpty(),
            createdByName = doc.getString("createdByName")?.trim().orEmpty(),
            createdAtMillis = createdAt,
            members = parsedMembers,
          )
        }.sortedWith(
          compareByDescending<MonthlyReport> { it.month }
            .thenByDescending { it.createdAtMillis ?: Long.MAX_VALUE }
        )
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.LIST, "$MONTHLY_REPORTS?messId=$messId")
        emit(emptyList())
      }
  }

  suspend fun createMonthlyReport(
    messId: String,
    monthId: String,
    messName: String,
    totalBazar: Int,
    totalMeals: Double,
    mealRate: Double,
    totalExtraExpenses: Int,
    handoverDate: String,
    createdByName: String,
    members: List<MonthlyReportMember>,
  ): Result<MonthlyReport> {
    val managerUid = auth.currentUser?.uid ?: return Result.failure(NotSignedInException())
    val cleanMessId = messId.trim()
    val cleanMonth = bengaliToAsciiDigits(monthId).trim()
    val cleanMessName = messName.trim().ifEmpty { "আমার মেস" }.take(120)
    val cleanHandoverDate = bengaliToAsciiDigits(handoverDate).trim().ifEmpty {
      SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }.take(32)
    val cleanCreatorName = createdByName.trim().ifEmpty { "ম্যানেজার" }.take(120)

    if (cleanMessId.isEmpty() || "/" in cleanMessId || "\\" in cleanMessId) {
      return Result.failure(IllegalArgumentException("অবৈধ মেস আইডি"))
    }
    if (!cleanMonth.matches(Regex("^[0-9]{4}-[0-9]{2}$"))) {
      return Result.failure(IllegalArgumentException("অবৈধ মাসের ফরম্যাট ($cleanMonth)"))
    }
    if (members.isEmpty()) {
      return Result.failure(IllegalArgumentException("রিপোর্টে কোনো সদস্যের তথ্য নেই"))
    }

    val safeTotalBazar = totalBazar.coerceAtLeast(0)
    val safeTotalMeals = totalMeals.coerceAtLeast(0.0)
    val safeMealRate = mealRate.coerceIn(0.0, 1_000_000.0)
    val safeTotalExtra = totalExtraExpenses.coerceAtLeast(0)
    val sanitizedMembers = members.map { m ->
      m.copy(
        userId = m.userId.trim(),
        userName = m.userName.trim().ifEmpty { "সদস্য" }.take(120),
        totalMeals = m.totalMeals.coerceAtLeast(0.0),
        actualMeals = m.actualMeals?.coerceAtLeast(0.0),
        chargeableMeals = m.chargeableMeals?.coerceAtLeast(0.0),
      )
    }
    val totalActual = sanitizedMembers.sumOf { it.actualMeals ?: it.totalMeals }
    val totalChargeable = sanitizedMembers.sumOf { it.resolvedChargeableMeals() }.let {
      if (it > 0.0) it else safeTotalMeals
    }

    val reportId = "${cleanMessId}_${cleanMonth}"
    val docRef = db.collection(MONTHLY_REPORTS).document(reportId)

    return try {
      val payload = mapOf(
        "messId" to cleanMessId,
        "month" to cleanMonth,
        "messName" to cleanMessName,
        "totalBazar" to safeTotalBazar,
        "totalMeals" to safeTotalMeals,
        "mealRate" to safeMealRate,
        "totalExtraExpenses" to safeTotalExtra,
        "handoverDate" to cleanHandoverDate,
        "createdBy" to managerUid,
        "createdByName" to cleanCreatorName,
        "createdAt" to FieldValue.serverTimestamp(),
        "members" to sanitizedMembers.map { m ->
          mapOf(
            "userId" to m.userId,
            "userName" to m.userName,
            "totalMeals" to m.totalMeals,
            "totalDeposits" to m.totalDeposits,
            "billAmount" to m.billAmount,
            "result" to m.result,
          )
        },
      )
      docRef.set(payload).await()
      Result.success(
        MonthlyReport(
          id = reportId,
          messId = cleanMessId,
          month = cleanMonth,
          messName = cleanMessName,
          totalBazar = safeTotalBazar,
          totalMeals = safeTotalMeals,
          mealRate = safeMealRate,
          totalExtraExpenses = safeTotalExtra,
          handoverDate = cleanHandoverDate,
          createdBy = managerUid,
          createdByName = cleanCreatorName,
          createdAtMillis = System.currentTimeMillis(),
          members = sanitizedMembers,
          totalActualMeals = if (sanitizedMembers.all { it.actualMeals != null }) totalActual else null,
          totalChargeableMeals = totalChargeable,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteExpiredMonthlyReports(
    messId: String,
    reportIds: List<String>,
  ): Result<Int> {
    auth.currentUser?.uid ?: return Result.failure(NotSignedInException())
    val cleanMessId = messId.trim()
    if (cleanMessId.isEmpty()) return Result.success(0)
    val uniqueIds = reportIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (uniqueIds.isEmpty()) return Result.success(0)

    return try {
      var deletedCount = 0
      for (chunk in uniqueIds.chunked(250)) {
        val batch = db.batch()
        for (reportId in chunk) {
          batch.delete(db.collection(MONTHLY_REPORTS).document(reportId))
        }
        batch.commit().await()
        deletedCount += chunk.size
      }
      Result.success(deletedCount)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "$MONTHLY_REPORTS?messId=$cleanMessId")
      Result.failure(e)
    }
  }

  fun observeMessNotices(messId: String): Flow<List<NoticeItem>> {
    val queryRef = db.collection(NOTICES).whereEqualTo("messId", messId)
    return queryRef.snapshots()
      .map { snap ->
        snap.documents.map { doc ->
          val createdAt = doc.getTimestamp(
            "createdAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )?.toDate()?.time ?: 0L
          val title = doc.getString("title")?.trim().orEmpty()
          val body = doc.getString("body")?.trim().orEmpty()
          val dateText = formatBengaliDateTime(createdAt)
          NoticeItem(
            id = doc.id,
            messId = doc.getString("messId")?.trim().orEmpty(),
            titleBn = title,
            titleEn = title,
            bodyBn = body,
            bodyEn = body,
            dateBn = dateText,
            dateEn = formatTimeEn(doc.getTimestamp("createdAt")),
            createdBy = doc.getString("createdBy")?.trim().orEmpty(),
            createdByName = doc.getString("createdByName")?.trim().orEmpty(),
            createdAtMillis = createdAt,
            isPinned = doc.getBoolean("pinned") == true,
          )
        }.sortedWith(compareByDescending<NoticeItem> { it.isPinned }.thenByDescending { it.createdAtMillis })
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.LIST, "$NOTICES?messId=$messId")
        emit(emptyList())
      }
  }

  suspend fun createNotice(
    messId: String,
    title: String,
    body: String,
    createdByName: String,
  ): Result<String> {
    val uid = auth.currentUser?.uid ?: return Result.failure(NotSignedInException())
    val cleanMessId = messId.trim()
    val cleanTitle = title.trim().take(160)
    val cleanBody = body.trim().take(2000)
    val cleanAuthor = createdByName.trim().ifEmpty { "ম্যানেজার" }.take(120)
    if (cleanMessId.isEmpty() || cleanTitle.isEmpty() || cleanBody.isEmpty()) {
      return Result.failure(IllegalArgumentException("Missing notice fields"))
    }
    val docRef = db.collection(NOTICES).document()
    return try {
      docRef.set(
        mapOf(
          "messId" to cleanMessId,
          "title" to cleanTitle,
          "body" to cleanBody,
          "createdBy" to uid,
          "createdByName" to cleanAuthor,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun toggleNoticePinned(noticeId: String, pinned: Boolean): Result<Unit> {
    if (noticeId.isBlank()) return Result.failure(IllegalArgumentException("Missing notice ID"))
    val docRef = db.collection(NOTICES).document(noticeId.trim())
    return try {
      docRef.update(mapOf("pinned" to pinned)).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteNotice(noticeId: String): Result<Unit> {
    if (noticeId.isBlank()) return Result.failure(IllegalArgumentException("Missing notice ID"))
    val docRef = db.collection(NOTICES).document(noticeId.trim())
    return try {
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun notifyMembers(
    messId: String,
    title: String,
    body: String,
    type: String,
    targetUserId: String = "",
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(NotSignedInException())
    val cleanMessId = messId.trim()
    val cleanTitle = title.trim().take(160)
    val cleanBody = body.trim().take(500)
    val cleanType = type.trim().ifEmpty { NotificationTypes.SETTINGS }
    val cleanTargetUserId = targetUserId.trim()
    if (cleanMessId.isEmpty() || cleanTitle.isEmpty() || cleanBody.isEmpty()) {
      return Result.failure(IllegalArgumentException("Missing notification fields"))
    }
    val docRef = db.collection(NOTIFICATIONS).document()
    return try {
      val payload = mutableMapOf<String, Any>(
        "messId" to cleanMessId,
        "title" to cleanTitle,
        "body" to cleanBody,
        "type" to cleanType,
        "createdBy" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      if (cleanTargetUserId.isNotEmpty()) {
        payload["targetUserId"] = cleanTargetUserId
      }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  fun observeMessNotifications(messId: String): Flow<List<NotificationItem>> {
    val queryRef = db.collection(NOTIFICATIONS).whereEqualTo("messId", messId)
    return queryRef.snapshots()
      .map { snap ->
        snap.documents.map { doc ->
          val createdAt = doc.getTimestamp(
            "createdAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )?.toDate()?.time ?: 0L
          NotificationItem(
            id = doc.id,
            messId = doc.getString("messId")?.trim().orEmpty(),
            title = doc.getString("title")?.trim().orEmpty(),
            body = doc.getString("body")?.trim().orEmpty(),
            type = doc.getString("type")?.trim().orEmpty(),
            createdAtMillis = createdAt,
            createdBy = doc.getString("createdBy")?.trim().orEmpty(),
            targetUserId = doc.getString("targetUserId")?.trim().orEmpty(),
          )
        }.sortedByDescending { it.createdAtMillis }
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.LIST, "$NOTIFICATIONS?messId=$messId")
        emit(emptyList())
      }
  }

  fun observeMealOffEntries(
    messId: String,
    uid: String,
    isManager: Boolean,
  ): Flow<List<com.example.model.MealOffEntry>> {
    val queryRef = if (isManager) {
      db.collection(MEAL_OFF).whereEqualTo("messId", messId)
    } else {
      db.collection(MEAL_OFF)
        .whereEqualTo("messId", messId)
        .whereEqualTo("userId", uid)
    }
    return queryRef.snapshots()
      .map { snap ->
        snap.documents.map { doc ->
          val mealsOff = com.example.model.MealOffHelper.normalizeSlots(
            (doc.get("mealsOff") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
          )
          val createdAt = doc.getTimestamp(
            "createdAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )?.toDate()?.time
          com.example.model.MealOffEntry(
            id = doc.id,
            userId = doc.getString("userId")?.trim().orEmpty(),
            messId = doc.getString("messId")?.trim().orEmpty(),
            date = doc.getString("date")?.trim().orEmpty(),
            mealsOff = mealsOff,
            createdAtMillis = createdAt,
          )
        }.sortedWith(
          compareBy<com.example.model.MealOffEntry> { it.date }
            .thenBy { it.userId },
        )
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.LIST, "$MEAL_OFF?messId=$messId")
        emit(emptyList())
      }
  }

  suspend fun saveMealOffEntry(
    messId: String,
    dateIso: String,
    mealsOff: List<String>,
  ): Result<String> {
    val uid = auth.currentUser?.uid ?: return Result.failure(NotSignedInException())
    val cleanMessId = messId.trim()
    val cleanDate = dateIso.trim()
    val normalized = com.example.model.MealOffHelper.normalizeSlots(mealsOff)
    if (cleanMessId.isEmpty() || !cleanDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) || normalized.isEmpty()) {
      return Result.failure(IllegalArgumentException("Invalid meal off payload"))
    }
    val docId = "${cleanMessId}_${cleanDate}_${uid}"
    val docRef = db.collection(MEAL_OFF).document(docId)
    return try {
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef.update(mapOf("mealsOff" to normalized)).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "messId" to cleanMessId,
            "date" to cleanDate,
            "mealsOff" to normalized,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(docId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteMealOffEntry(entryId: String): Result<Unit> {
    val cleanId = entryId.trim()
    if (cleanId.isEmpty()) return Result.failure(IllegalArgumentException("Missing meal off ID"))
    val docRef = db.collection(MEAL_OFF).document(cleanId)
    return try {
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun updatePermanentMealOff(
    messId: String,
    permanentMealOff: List<String>,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(NotSignedInException())
    val cleanMessId = messId.trim()
    if (cleanMessId.isEmpty()) return Result.failure(IllegalArgumentException("Missing mess ID"))
    val normalized = com.example.model.MealOffHelper.normalizeSlots(permanentMealOff)
    val docRef = db.collection(MESS_MEMBERS).document("${cleanMessId}_${uid}")
    return try {
      docRef.update(mapOf("permanentMealOff" to normalized)).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  private fun generateReceiptNumber(millis: Long): String {
    val dateCode = SimpleDateFormat("ddMMyy", Locale.US).format(Date(millis))
    val randomDigits = (1000 + random.nextInt(9000)).toString()
    return "RCP-$dateCode-$randomDigits"
  }

  private suspend fun generateUniqueInviteCode(): String {
    repeat(10) {
      val candidate = buildString(10) {
        append("MES-")
        repeat(6) {
          append(CODE_CHARS[random.nextInt(CODE_CHARS.length)])
        }
      }
      val existing = db.collection(INVITE_CODES).document(candidate).get().await()
      if (!existing.exists()) {
        return candidate
      }
    }
    throw IllegalStateException("Could not generate unique invitation code")
  }

  private fun unwrapAndLog(error: Throwable, operationType: OperationType, path: String) {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val rootError = firestoreError ?: error
    Log.w(TAG, "Firestore stream error at $path", rootError)
    handleFirestoreError(rootError, operationType, path)
  }

  private fun formatTimeBn(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "এইমাত্র"
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(date)
  }

  private fun formatTimeEn(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Just now"
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(date)
  }

  fun observeBazarDuties(messId: String): Flow<List<com.example.model.BazarDutyEntry>> {
    val queryRef = db.collection(BAZAR_DUTIES).whereEqualTo("messId", messId)
    return queryRef.snapshots()
      .map { snap ->
        snap.documents.map { doc ->
          val assignedIds = (doc.get("assignedUserIds") as? List<*>)
            ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
            .orEmpty()
          val createdAt = doc.getTimestamp(
            "createdAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )?.toDate()?.time ?: 0L
          com.example.model.BazarDutyEntry(
            id = doc.id,
            messId = doc.getString("messId")?.trim().orEmpty(),
            date = doc.getString("date")?.trim().orEmpty(),
            assignedUserIds = assignedIds,
            note = doc.getString("note")?.trim().orEmpty(),
            createdBy = doc.getString("createdBy")?.trim().orEmpty(),
            createdAtMillis = createdAt,
          )
        }.sortedBy { it.date }
      }
      .catch { error ->
        unwrapAndLog(error, OperationType.LIST, "$BAZAR_DUTIES?messId=$messId")
        emit(emptyList())
      }
  }

  suspend fun saveBazarDuty(
    messId: String,
    dateIso: String,
    assignedUserIds: List<String>,
    note: String,
  ): Result<String> {
    val uid = auth.currentUser?.uid ?: return Result.failure(NotSignedInException())
    val cleanMessId = messId.trim()
    val cleanDate = dateIso.trim()
    val cleanUsers = assignedUserIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(5)
    if (cleanMessId.isEmpty() || cleanDate.isEmpty() || cleanUsers.isEmpty()) {
      return Result.failure(IllegalArgumentException("Missing bazar duty fields"))
    }
    val docId = "${cleanMessId}_${cleanDate}"
    val docRef = db.collection(BAZAR_DUTIES).document(docId)
    return try {
      docRef.set(
        mapOf(
          "messId" to cleanMessId,
          "date" to cleanDate,
          "assignedUserIds" to cleanUsers,
          "note" to note.trim().take(200),
          "createdBy" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(docId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteBazarDuty(dutyId: String): Result<Unit> {
    if (dutyId.isBlank()) return Result.failure(IllegalArgumentException("Missing duty ID"))
    val docRef = db.collection(BAZAR_DUTIES).document(dutyId.trim())
    return try {
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }

  fun observeAppUpdateConfig(): Flow<AppUpdateConfig?> {
    val docRef = db.collection(APP_CONFIG).document(APP_UPDATE_DOC)
    return docRef.snapshots()
      .map { snap -> parseAppUpdateConfig(snap) }
      .catch { error ->
        unwrapAndLog(error, OperationType.GET, docRef.path)
        emit(null)
      }
  }

  suspend fun fetchAppUpdateConfigOnce(): Result<AppUpdateConfig?> {
    val docRef = db.collection(APP_CONFIG).document(APP_UPDATE_DOC)
    return try {
      val snap = docRef.get().await()
      Result.success(parseAppUpdateConfig(snap))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docRef.path)
      Result.failure(e)
    }
  }

  private fun parseAppUpdateConfig(snap: DocumentSnapshot): AppUpdateConfig? {
    if (!snap.exists()) return null
    val latestCode = (snap.get("latestVersionCode") as? Number)?.toInt() ?: 0
    val latestName = snap.getString("latestVersionName")?.trim().orEmpty()
      .ifBlank { if (latestCode > 0) latestCode.toString() else "" }
    val minCode = (snap.get("minRequiredVersionCode") as? Number)?.toInt() ?: 0
    val downloadUrl = snap.getString("downloadUrl")?.trim().orEmpty()
    val forceUpdate = snap.getBoolean("forceUpdate") ?: true
    val notesBn = snap.getString("releaseNotesBn")?.trim().orEmpty()
    val notesEn = snap.getString("releaseNotesEn")?.trim().orEmpty()
    return AppUpdateConfig(
      latestVersionCode = latestCode,
      latestVersionName = latestName,
      minRequiredVersionCode = minCode,
      downloadUrl = downloadUrl,
      forceUpdate = forceUpdate,
      releaseNotesBn = notesBn,
      releaseNotesEn = notesEn,
    )
  }

  companion object {
    private const val TAG = "MessRepository"
    private const val USERS = "users"
    private const val MESSES = "messes"
    private const val INVITE_CODES = "invite_codes"
    private const val MESS_MEMBERS = "mess_members"
    private const val JOIN_REQUESTS = "join_requests"
    private const val MESS_SETTINGS = "mess_settings"
    private const val MANAGER_TRANSFERS = "manager_transfers"
    private const val DEPOSITS = "deposits"
    private const val SETTLEMENTS = "settlements"
    private const val MEALS = "meals"
    private const val BAZAR_ENTRIES = "bazar_entries"
    private const val BAZAR_DUTIES = "bazar_duties"
    private const val EXTRA_EXPENSES = "extra_expenses"
    private const val MONTHLY_REPORTS = "monthly_reports"
    private const val NOTICES = "notices"
    private const val NOTIFICATIONS = "notifications"
    private const val MEAL_OFF = "meal_off"
    private const val APP_CONFIG = "app_config"
    private const val APP_UPDATE_DOC = "update"
    internal const val SETTLEMENT_BATCH_CHUNK_SIZE = 5
    private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun computeInitials(name: String): String {
      val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
      return when {
        parts.isEmpty() -> "M"
        parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
        else -> "${parts.first().first()}${parts.last().first()}".uppercase(Locale.US)
      }
    }

    fun parseMinimumMealValue(raw: Any?, defaultValue: Int = 0): Int {
      return when (raw) {
        is Number -> raw.toInt().coerceIn(0, 500)
        is String -> bengaliToAsciiDigits(raw).trim().toIntOrNull()?.coerceIn(0, 500) ?: defaultValue
        else -> defaultValue
      }
    }

    fun isNetworkFailure(error: Throwable): Boolean {
      if (error is FirebaseNetworkException) return true
      if (error is FirebaseFirestoreException &&
        error.code == FirebaseFirestoreException.Code.UNAVAILABLE
      ) {
        return true
      }
      val msg = error.message?.lowercase(Locale.US).orEmpty()
      return "network" in msg || "unavailable" in msg || "timeout" in msg || "offline" in msg
    }
  }
}
