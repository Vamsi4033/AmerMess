package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveMessResolution
import com.example.data.AlreadyInMessException
import com.example.data.AuthRepository
import com.example.data.CannotKickManagerException
import com.example.data.CannotKickSelfException
import com.example.data.DuplicatePendingRequestException
import com.example.data.InvalidInviteCodeException
import com.example.data.CrashReporter
import com.example.data.ManagerMustTransferBeforeLeaveException
import com.example.data.MessRepository
import com.example.data.NotSignedInException
import com.example.data.SettlementDiagnosticException
import com.example.data.TargetUserAlreadyInMessException
import com.example.data.UserPhotoSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.example.model.ActivityItem
import com.example.model.ActivityType
import com.example.model.AppLanguage
import com.example.model.AppUpdateConfig
import com.example.model.AppUpdateEvaluator
import com.example.model.BazarDutyEntry
import com.example.model.BazarEntry
import com.example.model.DailyMealRow
import com.example.model.DepositEntry
import com.example.model.DepositLedgerCalculator
import com.example.model.ExtraExpense
import com.example.model.ExtraExpenseSplitTypes
import com.example.model.MealCalculator
import com.example.model.MealOffCutoffHelper
import com.example.model.MealOffEntry
import com.example.model.MealOffHelper
import com.example.model.MealOffReason
import com.example.model.MealRecord
import com.example.model.MealSlot
import com.example.model.MemberFullProfile
import com.example.model.MemberMonthlyCalculation
import com.example.model.MemberProfileUiState
import com.example.model.MessMember
import com.example.model.MessSettings
import com.example.model.MonthlyCalculationCalculator
import com.example.model.MonthlyCalculationSummary
import com.example.model.MonthlyReport
import com.example.model.MonthlyReportBuilder
import com.example.model.MonthlyReportRetentionPolicy
import com.example.model.NoticeItem
import com.example.model.NotificationItem
import com.example.model.NotificationLogic
import com.example.model.NotificationTypes
import com.example.model.OwnAccountCalculator
import com.example.model.OwnAccountSnapshot
import com.example.model.PendingJoinRequest
import com.example.model.RecordDepositResult
import com.example.model.SettlementEntry
import com.example.model.SettlementMemberDraft
import com.example.model.SettlementStatuses
import com.example.model.UserJoinRequestStatus
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.notifications.LocalNotificationHelper
import com.example.ui.strings.AppStrings
import com.example.ui.strings.bengaliToAsciiDigits
import com.example.ui.strings.currentMonthId
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatIsoDateFromMillis
import com.example.ui.strings.formatMealCount
import com.example.ui.strings.formatTaka
import com.example.ui.strings.isFutureIsoDate
import com.example.ui.strings.parseLocalizedInt
import com.example.ui.strings.shiftIsoDate
import com.example.ui.strings.stringsFor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MessUiState(
  val language: AppLanguage = AppLanguage.BN,
  val hasMess: Boolean = false,
  val isCheckingMess: Boolean = false,
  val activeMessId: String = "",
  val userProfile: UserProfile? = null,
  val messNameBn: String = "",
  val messNameEn: String = "",
  val messAddress: String = "",
  val invitationCode: String = "",
  val inviteCodeActive: Boolean = true,
  val minimumMeal: Int = 0,
  val messRules: String = "",
  val breakfastCutoff: String = "",
  val lunchCutoff: String = "",
  val dinnerCutoff: String = "",
  val bazarDuties: List<BazarDutyEntry> = emptyList(),
  val selectedMealDateIso: String = formatIsoDateFromMillis(System.currentTimeMillis()),
  val members: List<MessMember> = emptyList(),
  val dailyMeals: List<DailyMealRow> = emptyList(),
  val mealRecords: List<MealRecord> = emptyList(),
  val bazarEntries: List<BazarEntry> = emptyList(),
  val extraExpenses: List<ExtraExpense> = emptyList(),
  val deposits: List<DepositEntry> = emptyList(),
  val settlements: List<SettlementEntry> = emptyList(),
  val monthlyReports: List<MonthlyReport> = emptyList(),
  val currentMonthId: String = currentMonthId(),
  val pendingRequests: List<PendingJoinRequest> = emptyList(),
  val activities: List<ActivityItem> = emptyList(),
  val notices: List<NoticeItem> = emptyList(),
  val notifications: List<NotificationItem> = emptyList(),
  val mealOffEntries: List<MealOffEntry> = emptyList(),
  val readNotificationIds: Set<String> = emptySet(),
  val isSavingNotice: Boolean = false,
  val deletingNoticeId: String? = null,
  val isSavingMealOff: Boolean = false,
  val deletingMealOffId: String? = null,
  val updatingPermanentMealOffSlot: String? = null,
  val currentMemberId: String = "",
  val joinCodeSubmitted: Boolean = false,
  val messCreatedCodeReady: Boolean = false,
  val messActionLoading: Boolean = false,
  val isSubmittingMoneyAction: Boolean = false,
  val isSubmittingSettlement: Boolean = false,
  val isResettingMonth: Boolean = false,
  val isSavingBazar: Boolean = false,
  val deletingBazarId: String? = null,
  val isSavingExtraExpense: Boolean = false,
  val deletingExtraExpenseId: String? = null,
  val isSavingMinimumMeal: Boolean = false,
  val isSavingMessRules: Boolean = false,
  val isSavingMealOffCutoffs: Boolean = false,
  val isSavingBazarDuty: Boolean = false,
  val deletingBazarDutyId: String? = null,
  val togglingNoticePinId: String? = null,
  val sendingMemberReminderId: String? = null,
  val isSavingProfile: Boolean = false,
  val isKickingMember: Boolean = false,
  val savingMealMemberId: String? = null,
  val completingSettlementId: String? = null,
  val sendingReminderSettlementId: String? = null,
  val reversingDepositId: String? = null,
  val lastDepositResult: RecordDepositResult? = null,
  val decidingRequestId: String? = null,
  val messActionError: String? = null,
  val messActionSuccess: String? = null,
  val profileSaveError: String? = null,
  val latestJoinRequestStatus: UserJoinRequestStatus? = null,
  val memberPhotoUrls: Map<String, String> = emptyMap(),
  val memberUserSnapshots: Map<String, UserPhotoSnapshot> = emptyMap(),
  val appUpdateConfig: AppUpdateConfig? = null,
  val isCheckingAppUpdate: Boolean = false,
) {
  fun isMandatoryUpdateRequired(currentVersionCode: Int): Boolean =
    AppUpdateEvaluator.isMandatoryUpdateRequired(appUpdateConfig, currentVersionCode)

  val visibleNotifications: List<NotificationItem>
    get() = NotificationLogic.visibleToUser(notifications, currentMemberId)

  val unreadNotificationCount: Int
    get() = NotificationLogic.unreadCount(
      notifications = notifications,
      readIds = readNotificationIds,
      currentUserId = currentMemberId,
    )

  val ownAccountSnapshot: OwnAccountSnapshot
    get() = OwnAccountCalculator.compute(
      member = currentMember,
      currentMemberId = currentMemberId,
      isCurrentMonthClosed = isCurrentMonthClosed,
      calculation = monthlyCalculation,
      hasPendingSettlement = hasPendingSettlementForCurrentUser,
    )
  val reversedDepositIds: Set<String>
    get() = DepositLedgerCalculator.reversedEntryIds(deposits)

  val todayDateIso: String
    get() = formatIsoDateFromMillis(System.currentTimeMillis())

  val currentMonthSettlements: List<SettlementEntry>
    get() = settlements.filter { it.month.trim() == currentMonthId.trim() }

  val currentMonthSettledCount: Int
    get() = currentMonthSettlements.count {
      it.status.trim().equals(SettlementStatuses.COMPLETED, ignoreCase = true)
    }

  val currentMonthTotalCount: Int
    get() = currentMonthSettlements.size

  val closedMonths: Set<String>
    get() = monthlyReports.map { it.month.trim() }.filter { it.isNotEmpty() }.toSet()

  val isCurrentMonthClosed: Boolean
    get() = currentMonthId.trim() in closedMonths

  val currentMonthReport: MonthlyReport?
    get() = monthlyReports.firstOrNull { it.month.trim() == currentMonthId.trim() }

  fun isMonthClosed(monthId: String): Boolean = monthId.trim() in closedMonths

  fun isMemberSettledForMonth(memberId: String, monthId: String = currentMonthId): Boolean {
    val cleanUid = memberId.trim()
    val cleanMonth = monthId.trim()
    if (cleanUid.isEmpty() || cleanMonth.isEmpty()) return false
    return settlements.any {
      it.userId.trim() == cleanUid &&
        it.month.trim() == cleanMonth &&
        it.status.trim().equals(SettlementStatuses.COMPLETED, ignoreCase = true)
    }
  }

  fun effectiveMemberBalance(member: MessMember): Int =
    if (isCurrentMonthClosed) 0 else member.balance

  fun effectiveMemberDeposit(member: MessMember): Int =
    if (isCurrentMonthClosed) 0 else member.totalDeposit

  fun effectiveMemberMeals(member: MessMember): Double =
    if (isCurrentMonthClosed) 0.0 else member.totalMeals

  val areAllActiveMembersSettledForCurrentMonth: Boolean
    get() = members.isNotEmpty() && members.all { member ->
      currentMonthSettlements.any {
        it.userId.trim() == member.id &&
          it.status.trim().equals(SettlementStatuses.COMPLETED, ignoreCase = true)
      }
    }

  val canResetCurrentMonth: Boolean
    get() = currentUserRole == UserRole.MANAGER &&
      areAllActiveMembersSettledForCurrentMonth &&
      !isCurrentMonthClosed &&
      !isResettingMonth

  val hasPendingSettlementForCurrentUser: Boolean
    get() = settlements.any {
      it.userId.trim() == currentMemberId &&
        it.status.trim().equals(SettlementStatuses.PENDING, ignoreCase = true)
    }

  val totalMembersCount: Int
    get() = members.size

  fun visibleMembersForMealViews(): List<MessMember> =
    if (currentUserRole == UserRole.MANAGER) {
      members
    } else {
      members.filter { it.id == currentMemberId }
    }

  val effectiveMealRecords: List<MealRecord>
    get() = MealOffHelper.sanitizeRecords(mealRecords, members, mealOffEntries)

  fun mealOffReasonFor(memberId: String, dateIso: String, slot: MealSlot): MealOffReason? {
    val member = members.firstOrNull { it.id == memberId }
    return MealOffHelper.mealOffReason(member, mealOffEntries, memberId, dateIso, slot)
  }

  val totalTodaysMeals: Double
    get() {
      val todayMonth = todayDateIso.take(7)
      if (isCurrentMonthClosed || isMonthClosed(todayMonth)) return 0.0
      return if (mealRecords.isNotEmpty()) {
        MealCalculator.totalForDate(effectiveMealRecords, todayDateIso)
      } else {
        dailyMeals.sumOf { it.total }
      }
    }

  val currentMonthBazarEntries: List<BazarEntry>
    get() = bazarEntries.filter { it.date.startsWith(currentMonthId) }

  val totalBazarAmount: Int
    get() {
      if (isCurrentMonthClosed) return 0
      return if (bazarEntries.any { it.date.isNotBlank() }) {
        currentMonthBazarEntries.sumOf { it.amount }
      } else {
        bazarEntries.filter { entry ->
          val m = entry.createdAtMillis?.let { currentMonthId(it) } ?: currentMonthId
          m == currentMonthId && !isMonthClosed(m)
        }.sumOf { it.amount }
      }
    }

  val totalDepositAmount: Int
    get() {
      if (isCurrentMonthClosed) return 0
      return if (deposits.isNotEmpty()) {
        DepositLedgerCalculator.messTotalDepositsForOpenMonth(
          entries = deposits,
          currentMonthId = currentMonthId,
          closedMonths = closedMonths,
        )
      } else {
        members.sumOf { it.totalDeposit }
      }
    }

  val totalMonthlyMeals: Double
    get() {
      if (isCurrentMonthClosed) return 0.0
      return if (mealRecords.isNotEmpty()) {
        MealCalculator.grandTotalForMonth(effectiveMealRecords, currentMonthId)
      } else {
        members.sumOf { it.totalMeals }
      }
    }

  val currentMonthExtraExpenses: List<ExtraExpense>
    get() = extraExpenses.filter { it.date.startsWith(currentMonthId) }

  val totalExtraExpensesAmount: Int
    get() {
      if (isCurrentMonthClosed) return 0
      return if (extraExpenses.any { it.date.isNotBlank() }) {
        currentMonthExtraExpenses.sumOf { it.amount }
      } else {
        extraExpenses.filter { entry ->
          val m = entry.createdAtMillis?.let { currentMonthId(it) } ?: currentMonthId
          m == currentMonthId && !isMonthClosed(m)
        }.sumOf { it.amount }
      }
    }

  val messSettings: MessSettings
    get() = MessSettings(
      minimumMeal = minimumMeal,
      rulesText = messRules,
      breakfastCutoff = breakfastCutoff,
      lunchCutoff = lunchCutoff,
      dinnerCutoff = dinnerCutoff,
    )

  fun monthlyCalculationFor(monthId: String): MonthlyCalculationSummary {
    val cleanMonth = monthId.trim()
    val closedReport = monthlyReports.firstOrNull { it.month.trim() == cleanMonth }
    if (closedReport != null) {
      val rows = closedReport.members.map { rm ->
        MemberMonthlyCalculation(
          memberId = rm.userId,
          actualMeals = rm.totalMeals,
          chargeableMeals = rm.totalMeals,
          minimumMealApplied = false,
          mealBillExact = rm.billAmount.toDouble(),
          extraShareExact = 0.0,
        )
      }
      return MonthlyCalculationSummary(
        monthId = cleanMonth,
        totalBazar = closedReport.totalBazar,
        totalActualMeals = closedReport.totalMeals,
        totalChargeableMeals = closedReport.totalMeals,
        mealRateExact = closedReport.mealRate,
        totalExtraExpenses = closedReport.totalExtraExpenses,
        minimumMeal = minimumMeal.coerceAtLeast(0),
        memberRows = rows,
      )
    }
    return MonthlyCalculationCalculator.compute(
      monthId = cleanMonth,
      members = members,
      mealRecords = effectiveMealRecords,
      bazarEntries = bazarEntries,
      extraExpenses = extraExpenses,
      minimumMeal = minimumMeal,
    )
  }

  val monthlyCalculation: MonthlyCalculationSummary
    get() {
      if (isCurrentMonthClosed) {
        return MonthlyCalculationSummary(
          monthId = currentMonthId,
          minimumMeal = minimumMeal.coerceAtLeast(0),
        )
      }
      return MonthlyCalculationCalculator.compute(
        monthId = currentMonthId,
        members = members,
        mealRecords = effectiveMealRecords,
        bazarEntries = bazarEntries,
        extraExpenses = extraExpenses,
        minimumMeal = minimumMeal,
      )
    }

  val mealRate: Int
    get() = kotlin.math.round(monthlyCalculation.mealRateExact).toInt()

  val currentMember: MessMember?
    get() = members.firstOrNull { it.id == currentMemberId } ?: members.firstOrNull()

  val currentManager: MessMember?
    get() = members.firstOrNull { it.isManager } ?: members.firstOrNull()

  val currentUserRole: UserRole
    get() = if (currentMember?.isManager == true) UserRole.MANAGER else UserRole.MEMBER

  fun realUserDisplayName(): String {
    val profile = userProfile
    return profile?.name?.trim().takeIf { !it.isNullOrEmpty() }
      ?: profile?.email?.substringBefore("@")?.trim().takeIf { !it.isNullOrEmpty() }
      ?: ""
  }
}

class MessViewModel(
  private val authRepository: AuthRepository? = null,
  private val messRepository: MessRepository? = null,
  initialLanguage: AppLanguage = AppLanguage.BN,
) : ViewModel() {
  private val _uiState = MutableStateFlow(MessUiState(language = initialLanguage))
  val uiState: StateFlow<MessUiState> = _uiState.asStateFlow()

  private val _memberProfileState = MutableStateFlow<MemberProfileUiState>(MemberProfileUiState.Loading)
  val memberProfileState: StateFlow<MemberProfileUiState> = _memberProfileState.asStateFlow()

  private val _newNotificationEvents = MutableSharedFlow<NotificationItem>(extraBufferCapacity = 16)
  val newNotificationEvents: SharedFlow<NotificationItem> = _newNotificationEvents.asSharedFlow()

  private var profileJob: Job? = null
  private var messObserversJob: Job? = null
  private var memberPhotosJob: Job? = null
  private var settlementsJob: Job? = null
  private var mealOffJob: Job? = null
  private var memberProfileJob: Job? = null
  private var joinRequestObserverJob: Job? = null
  private var mealNotificationJob: Job? = null
  private var appUpdateJob: Job? = null
  private var observedMessId: String? = null
  private var observedJoinUid: String? = null
  private var observedPhotoUids: List<String> = emptyList()
  private var observedSettlementKey: Triple<String, String, Boolean>? = null
  private var observedMealOffKey: Triple<String, String, Boolean>? = null
  private var notificationsInitializedMessId: String? = null
  private var knownNotificationIds: Set<String> = emptySet()
  private val attemptedExpiredReportDeletions = mutableSetOf<String>()
  private var pendingExpiredReportDeletions: List<MonthlyReport> = emptyList()

  fun currentDateLabel(): String {
    val state = _uiState.value
    return formatBengaliHandoverDate(state.selectedMealDateIso)
  }

  fun selectLanguage(language: AppLanguage) {
    com.example.ui.strings.ActiveAppLanguage.current = language
    _uiState.update { it.copy(language = language) }
  }

  fun clearMessages() {
    _uiState.update { it.copy(messActionError = null, messActionSuccess = null) }
  }

  fun startUserSession(uid: String) {
    val authRepo = authRepository ?: return
    val messRepo = messRepository ?: return

    stopObservers()
    _uiState.update { state ->
      MessUiState(
        language = state.language,
        isCheckingMess = true,
        currentMemberId = uid,
      )
    }

    // Initial check of users/{uid}.activeMessId + mess_members/{messId}_{uid} + app_config/update
    CrashReporter.setUserContext(uid = uid)
    appUpdateJob = viewModelScope.launch {
      messRepo.observeAppUpdateConfig().collect { config ->
        _uiState.update { it.copy(appUpdateConfig = config) }
      }
    }
    viewModelScope.launch {
      val resolution = messRepo.resolveActiveMessOnce(uid)
      resolution.onSuccess { res ->
        when (res) {
          is ActiveMessResolution.NoMess -> {
            CrashReporter.setUserContext(uid = uid, messId = "", role = "")
            _uiState.update {
              it.copy(
                hasMess = false,
                isCheckingMess = false,
                activeMessId = "",
              )
            }
            startJoinRequestObserver(uid)
          }
          is ActiveMessResolution.ActiveMess -> {
            CrashReporter.setUserContext(
              uid = uid,
              messId = res.messId,
              role = if (res.isManager) "manager" else "member",
            )
            _uiState.update {
              it.copy(
                hasMess = true,
                isCheckingMess = false,
                activeMessId = res.messId,
                currentMemberId = uid,
              )
            }
            startMessObservers(res.messId)
          }
        }
      }.onFailure {
        _uiState.update { it.copy(isCheckingMess = false) }
      }
    }

    profileJob = viewModelScope.launch {
      authRepo.observeUserProfile(uid).collect { profile ->
        _uiState.update { state ->
          val withProfile = state.copy(userProfile = profile, currentMemberId = uid)
          val snapshot = UserPhotoSnapshot(
            photoData = profile.photoData.trim(),
            photoUrl = profile.photoUrl.trim(),
            name = profile.name.trim(),
            phone = profile.phone.trim(),
            userExists = profile.name.trim().isNotEmpty() || profile.email.trim().isNotEmpty(),
          )
          syncLiveUserSnapshotIntoState(withProfile, uid, snapshot)
        }
        val activeId = profile.activeMessId
        if (activeId.isNotEmpty()) {
          val resolution = messRepo.resolveActiveMessOnce(uid).getOrNull()
          if (resolution is ActiveMessResolution.ActiveMess) {
            CrashReporter.setUserContext(
              uid = uid,
              messId = resolution.messId,
              role = if (resolution.isManager) "manager" else "member",
            )
            stopJoinRequestObserver()
            _uiState.update {
              it.copy(
                hasMess = true,
                isCheckingMess = false,
                activeMessId = resolution.messId,
                latestJoinRequestStatus = null,
              )
            }
            startMessObservers(resolution.messId)
          } else if (resolution is ActiveMessResolution.NoMess) {
            CrashReporter.setUserContext(uid = uid, messId = "", role = "")
            if (observedMessId != null) {
              stopMessObservers()
            }
            _uiState.update {
              it.copy(
                hasMess = false,
                isCheckingMess = false,
                activeMessId = "",
                messNameBn = "",
                messNameEn = "",
                messAddress = "",
                invitationCode = "",
                members = emptyList(),
                pendingRequests = emptyList(),
                dailyMeals = emptyList(),
                mealRecords = emptyList(),
                mealOffEntries = emptyList(),
                bazarEntries = emptyList(),
                extraExpenses = emptyList(),
                deposits = emptyList(),
                settlements = emptyList(),
                monthlyReports = emptyList(),
                activities = emptyList(),
                notices = emptyList(),
                lastDepositResult = null,
              )
            }
            startJoinRequestObserver(uid)
          }
        } else {
          if (observedMessId != null) {
            stopMessObservers()
          }
          _uiState.update {
            it.copy(
              hasMess = false,
              isCheckingMess = false,
              activeMessId = "",
              messNameBn = "",
              messNameEn = "",
              messAddress = "",
              invitationCode = "",
              members = emptyList(),
              pendingRequests = emptyList(),
              dailyMeals = emptyList(),
              mealRecords = emptyList(),
              mealOffEntries = emptyList(),
              bazarEntries = emptyList(),
              extraExpenses = emptyList(),
              deposits = emptyList(),
              settlements = emptyList(),
              monthlyReports = emptyList(),
              activities = emptyList(),
              notices = emptyList(),
              lastDepositResult = null,
            )
          }
          startJoinRequestObserver(uid)
        }
      }
    }
  }

  private fun startMessObservers(messId: String) {
    val messRepo = messRepository ?: return
    if (observedMessId == messId && messObserversJob?.isActive == true) return

    stopMessObservers()
    observedMessId = messId

    messObserversJob = viewModelScope.launch {
      launch {
        messRepo.observeMess(messId).collect { mess ->
          if (mess != null) {
            _uiState.update {
              it.copy(
                messNameBn = mess.name,
                messNameEn = mess.name,
                messAddress = mess.area,
                invitationCode = mess.inviteCode,
                inviteCodeActive = mess.inviteCodeActive,
              )
            }
          }
        }
      }
      launch {
        messRepo.observeMessSettings(messId).collect { settings ->
          _uiState.update {
            it.copy(
              minimumMeal = settings.minimumMeal,
              messRules = settings.rulesText,
              breakfastCutoff = settings.breakfastCutoff,
              lunchCutoff = settings.lunchCutoff,
              dinnerCutoff = settings.dinnerCutoff,
            )
          }
        }
      }
      launch {
        messRepo.observeBazarDuties(messId).collect { duties ->
          _uiState.update { it.copy(bazarDuties = duties) }
        }
      }
      launch {
        messRepo.observeActiveMembers(messId).collect { rawMembers ->
          _uiState.update { state ->
            val mergedMembers = applyUserSnapshotsToMembers(rawMembers, state.memberUserSnapshots)
            val updatedMembers = applyWalletAndMealsToMembers(
              members = mergedMembers,
              deposits = state.deposits,
              mealRecords = state.mealRecords,
              monthId = state.currentMonthId,
              closedMonths = state.closedMonths,
            )
            val mealRows = buildDailyMealRows(
              updatedMembers,
              state.mealRecords,
              state.selectedMealDateIso,
              state.mealOffEntries,
            )
            val updatedBazar = enrichBazarBuyerNames(state.bazarEntries, updatedMembers)
            state.copy(
              members = updatedMembers,
              dailyMeals = mealRows,
              bazarEntries = updatedBazar,
            )
          }
          val stateSnapshot = _uiState.value
          startMemberPhotosObserver(rawMembers.map { it.id })
          startSettlementsObserver(
            messId = messId,
            uid = stateSnapshot.currentMemberId,
            isManager = stateSnapshot.currentUserRole == UserRole.MANAGER,
          )
          startMealOffObserver(
            messId = messId,
            uid = stateSnapshot.currentMemberId,
            isManager = stateSnapshot.currentUserRole == UserRole.MANAGER,
          )
          scheduleExpiredMonthlyReportsCleanup(messId, pendingExpiredReportDeletions)
        }
      }
      launch {
        messRepo.observeMessDeposits(messId).collect { depositList ->
          _uiState.update { state ->
            val updatedMembers = applyWalletAndMealsToMembers(
              members = state.members,
              deposits = depositList,
              mealRecords = state.mealRecords,
              monthId = state.currentMonthId,
              closedMonths = state.closedMonths,
            )
            state.copy(
              deposits = depositList,
              members = updatedMembers,
            )
          }
        }
      }
      launch {
        messRepo.observeMessMeals(messId).collect { records ->
          _uiState.update { state ->
            val updatedMembers = applyWalletAndMealsToMembers(
              members = state.members,
              deposits = state.deposits,
              mealRecords = records,
              monthId = state.currentMonthId,
              closedMonths = state.closedMonths,
            )
            val mealRows = buildDailyMealRows(
              updatedMembers,
              records,
              state.selectedMealDateIso,
              state.mealOffEntries,
            )
            state.copy(
              mealRecords = records,
              dailyMeals = mealRows,
              members = updatedMembers,
            )
          }
        }
      }
      launch {
        messRepo.observeMessBazarEntries(messId).collect { entries ->
          _uiState.update { state ->
            state.copy(bazarEntries = enrichBazarBuyerNames(entries, state.members))
          }
        }
      }
      launch {
        messRepo.observeMessExtraExpenses(messId).collect { expenses ->
          _uiState.update { it.copy(extraExpenses = expenses) }
        }
      }
      launch {
        messRepo.observePendingJoinRequests(messId).collect { requests ->
          _uiState.update { it.copy(pendingRequests = requests) }
        }
      }
      launch {
        messRepo.observeMessMonthlyReports(messId).collect { reports ->
          val nowMillis = System.currentTimeMillis()
          var expiredList: List<MonthlyReport> = emptyList()
          _uiState.update { state ->
            val (retained, expired) = MonthlyReportRetentionPolicy.partition(
              reports = reports,
              referenceMonth = state.currentMonthId,
              nowMillis = nowMillis,
            )
            expiredList = expired
            val newClosed = retained.map { it.month.trim() }.filter { it.isNotEmpty() }.toSet()
            val updatedMembers = applyWalletAndMealsToMembers(
              members = state.members,
              deposits = state.deposits,
              mealRecords = state.mealRecords,
              monthId = state.currentMonthId,
              closedMonths = newClosed,
            )
            state.copy(
              monthlyReports = retained,
              members = updatedMembers,
            )
          }
          pendingExpiredReportDeletions = expiredList
          scheduleExpiredMonthlyReportsCleanup(messId, expiredList)
        }
      }
      launch {
        messRepo.observeMessNotices(messId).collect { notices ->
          _uiState.update { it.copy(notices = notices) }
        }
      }
      launch {
        messRepo.observeMessNotifications(messId).collect { items ->
          val currentUid = _uiState.value.currentMemberId
          if (notificationsInitializedMessId == messId) {
            val fresh = NotificationLogic.newlyArrivedFromOthers(
              previousKnownIds = knownNotificationIds,
              latestNotifications = items,
              currentUserId = currentUid,
            )
            fresh.forEach { _newNotificationEvents.tryEmit(it) }
          } else {
            notificationsInitializedMessId = messId
          }
          knownNotificationIds = knownNotificationIds + items.map { it.id }
          _uiState.update { it.copy(notifications = items) }
        }
      }
    }
  }

  private fun applyWalletAndMealsToMembers(
    members: List<MessMember>,
    deposits: List<DepositEntry>,
    mealRecords: List<MealRecord>,
    monthId: String,
    closedMonths: Set<String> = emptySet(),
  ): List<MessMember> {
    if (monthId.trim() in closedMonths) {
      return members.map { member ->
        member.copy(
          totalDeposit = 0,
          walletDelta = 0,
          totalMeals = 0.0,
        )
      }
    }
    val monthlyTotals = MealCalculator.memberMonthlyTotals(mealRecords, monthId)
    return members.map { member ->
      val totalDep = DepositLedgerCalculator.memberTotalDepositsForOpenMonth(
        userId = member.id,
        entries = deposits,
        currentMonthId = monthId,
        closedMonths = closedMonths,
      )
      val walletBal = DepositLedgerCalculator.memberWalletBalance(member.id, deposits)
      val monthlyMeals = monthlyTotals[member.id] ?: 0.0
      member.copy(
        totalDeposit = totalDep,
        walletDelta = walletBal,
        totalMeals = monthlyMeals,
      )
    }
  }

  private fun buildDailyMealRows(
    members: List<MessMember>,
    mealRecords: List<MealRecord>,
    dateIso: String,
    mealOffEntries: List<MealOffEntry> = emptyList(),
  ): List<DailyMealRow> {
    val membersById = members.associateBy { it.id }
    val byUser = mealRecords.filter { it.date == dateIso }.associateBy { it.userId }
    return members.map { member ->
      val rawRec = byUser[member.id]
      val rec = rawRec?.let { MealOffHelper.sanitizeRecord(it, membersById[member.id], mealOffEntries) }
      DailyMealRow(
        memberId = member.id,
        breakfast = rec?.breakfast ?: 0.0,
        lunch = rec?.lunch ?: 0.0,
        dinner = rec?.dinner ?: 0.0,
        guest = rec?.guest ?: 0.0,
      )
    }
  }

  private fun enrichBazarBuyerNames(
    entries: List<BazarEntry>,
    members: List<MessMember>,
  ): List<BazarEntry> {
    val byId = members.associateBy { it.id }
    return entries.map { entry ->
      val ids = entry.resolvedBuyerIds()
      if (ids.isEmpty()) {
        entry
      } else {
        val namesBn = entry.resolvedBuyerNames(byId, isBn = true)
        val namesEn = entry.resolvedBuyerNames(byId, isBn = false)
        entry.copy(
          buyerId = entry.buyerId.ifBlank { ids.first() },
          buyerIds = ids,
          buyerNames = namesBn,
          buyerNameBn = namesBn.joinToString(", "),
          buyerNameEn = namesEn.joinToString(", "),
        )
      }
    }
  }

  private fun startMemberPhotosObserver(userIds: List<String>) {
    val messRepo = messRepository ?: return
    val normalized = userIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    if (normalized == observedPhotoUids && memberPhotosJob?.isActive == true) return

    memberPhotosJob?.cancel()
    observedPhotoUids = normalized
    if (normalized.isEmpty()) {
      _uiState.update { it.copy(memberPhotoUrls = emptyMap()) }
      return
    }

    memberPhotosJob = viewModelScope.launch {
      messRepo.observeUsersPhotos(normalized).collect { photoMap ->
        val allowedUids = normalized.toSet()
        _uiState.update { state ->
          val keepSelf = state.currentMemberId.takeIf { it.isNotBlank() }
          val prunedExisting = state.memberUserSnapshots.filterKeys { key ->
            key in allowedUids || key == keepSelf
          }
          val mergedSnapshots = prunedExisting + photoMap
          val mergedPhotoUrls = mergedSnapshots.mapValues { (_, snap) -> snap.resolved() }
          val updatedMembers = applyUserSnapshotsToMembers(state.members, mergedSnapshots)
          val updatedBazar = enrichBazarBuyerNames(state.bazarEntries, updatedMembers)
          state.copy(
            memberPhotoUrls = mergedPhotoUrls,
            memberUserSnapshots = mergedSnapshots,
            members = updatedMembers,
            bazarEntries = updatedBazar,
          )
        }
      }
    }
  }

  private fun syncLiveUserSnapshotIntoState(
    state: MessUiState,
    uid: String,
    snapshot: UserPhotoSnapshot,
  ): MessUiState {
    val cleanUid = uid.trim()
    if (cleanUid.isEmpty()) return state
    val updatedSnapshots = state.memberUserSnapshots + (cleanUid to snapshot)
    val updatedPhotoUrls = state.memberPhotoUrls + (cleanUid to snapshot.resolved())
    val updatedMembers = applyUserSnapshotsToMembers(state.members, updatedSnapshots)
    val updatedBazar = enrichBazarBuyerNames(state.bazarEntries, updatedMembers)
    return state.copy(
      memberUserSnapshots = updatedSnapshots,
      memberPhotoUrls = updatedPhotoUrls,
      members = updatedMembers,
      bazarEntries = updatedBazar,
    )
  }

  internal fun applyUserSnapshotsToMembers(
    members: List<MessMember>,
    snapshots: Map<String, UserPhotoSnapshot>,
  ): List<MessMember> {
    if (snapshots.isEmpty()) return members
    return members.map { member ->
      val snap = snapshots[member.id] ?: return@map member
      val trimmedName = snap.name.trim()
      val resolvedName = trimmedName.ifEmpty { member.nameBn }
      val resolvedInitials = if (trimmedName.isNotEmpty()) {
        MessRepository.computeInitials(resolvedName)
      } else {
        member.initials
      }
      val resolvedPhone = if (snap.userExists) snap.phone else member.phone
      val resolvedPhotoData = if (snap.userExists || snap.photoData.isNotEmpty()) {
        snap.photoData
      } else {
        member.photoData
      }
      val resolvedPhotoUrl = if (snap.userExists) {
        snap.photoUrl
      } else {
        snap.photoUrl.ifBlank { member.photoUrl }
      }
      member.copy(
        nameBn = resolvedName,
        nameEn = resolvedName,
        initials = resolvedInitials,
        phone = resolvedPhone,
        photoData = resolvedPhotoData,
        photoUrl = resolvedPhotoUrl,
      )
    }
  }

  private fun startJoinRequestObserver(uid: String) {
    val messRepo = messRepository ?: return
    if (observedJoinUid == uid && joinRequestObserverJob?.isActive == true) return
    stopJoinRequestObserver()
    observedJoinUid = uid
    joinRequestObserverJob = viewModelScope.launch {
      messRepo.observeLatestUserJoinRequest(uid).collect { status ->
        _uiState.update { it.copy(latestJoinRequestStatus = status) }
      }
    }
  }

  private fun startSettlementsObserver(messId: String, uid: String, isManager: Boolean) {
    val messRepo = messRepository ?: return
    if (messId.isBlank() || uid.isBlank()) return
    val key = Triple(messId, uid, isManager)
    if (observedSettlementKey == key && settlementsJob?.isActive == true) return

    settlementsJob?.cancel()
    observedSettlementKey = key
    settlementsJob = viewModelScope.launch {
      messRepo.observeMessSettlements(messId, uid, isManager).collect { list ->
        _uiState.update { it.copy(settlements = list) }
      }
    }
  }

  private fun startMealOffObserver(messId: String, uid: String, isManager: Boolean) {
    val messRepo = messRepository ?: return
    if (messId.isBlank() || uid.isBlank()) return
    val key = Triple(messId, uid, isManager)
    if (observedMealOffKey == key && mealOffJob?.isActive == true) return

    mealOffJob?.cancel()
    observedMealOffKey = key
    mealOffJob = viewModelScope.launch {
      messRepo.observeMealOffEntries(messId, uid, isManager).collect { list ->
        _uiState.update { state ->
          val mealRows = buildDailyMealRows(
            state.members,
            state.mealRecords,
            state.selectedMealDateIso,
            list,
          )
          state.copy(
            mealOffEntries = list,
            dailyMeals = mealRows,
          )
        }
      }
    }
  }

  private fun stopMessObservers() {
    messObserversJob?.cancel()
    messObserversJob = null
    memberPhotosJob?.cancel()
    memberPhotosJob = null
    settlementsJob?.cancel()
    settlementsJob = null
    mealOffJob?.cancel()
    mealOffJob = null
    memberProfileJob?.cancel()
    memberProfileJob = null
    mealNotificationJob?.cancel()
    mealNotificationJob = null
    observedMessId = null
    observedPhotoUids = emptyList()
    observedSettlementKey = null
    observedMealOffKey = null
    notificationsInitializedMessId = null
    knownNotificationIds = emptySet()
    attemptedExpiredReportDeletions.clear()
    pendingExpiredReportDeletions = emptyList()
  }

  private fun scheduleExpiredMonthlyReportsCleanup(
    messId: String,
    expiredReports: List<MonthlyReport>,
  ) {
    val messRepo = messRepository ?: return
    if (messId.isBlank() || expiredReports.isEmpty()) return
    if (_uiState.value.currentUserRole != UserRole.MANAGER) return
    val nowMillis = System.currentTimeMillis()
    val idsToDelete = expiredReports
      .filter {
        MonthlyReportRetentionPolicy.isEligibleForFirestoreDelete(it, nowMillis) &&
          it.id.isNotBlank() &&
          it.id !in attemptedExpiredReportDeletions
      }
      .map { it.id }
    if (idsToDelete.isEmpty()) return
    attemptedExpiredReportDeletions.addAll(idsToDelete)
    viewModelScope.launch {
      val result = messRepo.deleteExpiredMonthlyReports(messId, idsToDelete)
      if (result.isFailure) {
        attemptedExpiredReportDeletions.removeAll(idsToDelete.toSet())
      }
    }
  }

  fun hydrateReadNotifications(context: Context) {
    val state = _uiState.value
    val messId = state.activeMessId
    val uid = state.currentMemberId
    if (messId.isBlank() || uid.isBlank()) return
    val savedRead = LocalNotificationHelper.getReadNotificationIds(context, messId, uid)
    if (savedRead.isNotEmpty()) {
      _uiState.update { current ->
        current.copy(readNotificationIds = current.readNotificationIds + savedRead)
      }
    }
  }

  fun markAllNotificationsRead(context: Context? = null) {
    val state = _uiState.value
    val allIds = state.readNotificationIds + state.visibleNotifications.map { it.id }
    _uiState.update { it.copy(readNotificationIds = allIds) }
    if (context != null && state.activeMessId.isNotBlank() && state.currentMemberId.isNotBlank()) {
      LocalNotificationHelper.saveReadNotificationIds(
        context = context,
        messId = state.activeMessId,
        uid = state.currentMemberId,
        ids = allIds,
      )
    }
  }

  private fun fireNotification(
    messId: String,
    title: String,
    body: String,
    type: String,
    targetUserId: String = "",
  ) {
    val messRepo = messRepository ?: return
    if (messId.isBlank() || title.isBlank() || body.isBlank()) return
    viewModelScope.launch {
      messRepo.notifyMembers(
        messId = messId,
        title = title,
        body = body,
        type = type,
        targetUserId = targetUserId,
      )
    }
  }

  private fun memberDisplayName(memberId: String): String {
    val member = _uiState.value.members.firstOrNull { it.id == memberId.trim() }
    return member?.nameBn?.ifBlank { member.nameEn }?.ifBlank { "সদস্য" } ?: "সদস্য"
  }

  fun createNotice(
    title: String,
    body: String,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    if (state.isSavingNotice) return
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val cleanTitle = title.trim()
    val cleanBody = body.trim()
    when {
      cleanTitle.isEmpty() -> {
        _uiState.update { it.copy(messActionError = strings.emptyNoticeTitleError) }
        return
      }
      cleanBody.isEmpty() -> {
        _uiState.update { it.copy(messActionError = strings.emptyNoticeBodyError) }
        return
      }
    }
    val messId = state.activeMessId
    val messRepo = messRepository ?: return
    if (messId.isBlank()) return
    val authorName = state.realUserDisplayName()
      .ifBlank { state.currentManager?.nameBn.orEmpty() }
      .ifBlank { strings.managerBadge }

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingNotice = true, messActionError = null) }
      val result = messRepo.createNotice(
        messId = messId,
        title = cleanTitle,
        body = cleanBody,
        createdByName = authorName,
      )
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(
              isSavingNotice = false,
              messActionSuccess = strings.noticePostedMsg,
            )
          }
          fireNotification(
            messId = messId,
            title = "নতুন নোটিশ",
            body = cleanTitle,
            type = NotificationTypes.NOTICE,
          )
          onSuccess()
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.genericActionError
          }
          _uiState.update { it.copy(isSavingNotice = false, messActionError = msg) }
        },
      )
    }
  }

  fun deleteNotice(
    noticeId: String,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    if (state.deletingNoticeId != null || state.isSavingNotice) return
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val messRepo = messRepository ?: return
    if (noticeId.isBlank()) return

    viewModelScope.launch {
      _uiState.update { it.copy(deletingNoticeId = noticeId, messActionError = null) }
      val result = messRepo.deleteNotice(noticeId)
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(
              deletingNoticeId = null,
              messActionSuccess = strings.noticeDeletedMsg,
            )
          }
          onSuccess()
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.genericActionError
          }
          _uiState.update { it.copy(deletingNoticeId = null, messActionError = msg) }
        },
      )
    }
  }

  private fun stopJoinRequestObserver() {
    joinRequestObserverJob?.cancel()
    joinRequestObserverJob = null
    observedJoinUid = null
  }

  private fun stopObservers() {
    profileJob?.cancel()
    profileJob = null
    appUpdateJob?.cancel()
    appUpdateJob = null
    stopMessObservers()
    stopJoinRequestObserver()
  }

  fun refreshAppUpdateConfig() {
    val messRepo = messRepository ?: return
    if (_uiState.value.isCheckingAppUpdate) return
    viewModelScope.launch {
      _uiState.update { it.copy(isCheckingAppUpdate = true) }
      val result = messRepo.fetchAppUpdateConfigOnce()
      result.fold(
        onSuccess = { config ->
          _uiState.update { it.copy(appUpdateConfig = config, isCheckingAppUpdate = false) }
        },
        onFailure = {
          _uiState.update { it.copy(isCheckingAppUpdate = false) }
        },
      )
    }
  }

  fun setUserProfile(profile: UserProfile?) {
    _uiState.update { it.copy(userProfile = profile) }
  }

  fun resetMessState(preserveProfile: Boolean = false) {
    if (!preserveProfile) {
      CrashReporter.clearUserContext()
      stopObservers()
    }
    _uiState.update { state ->
      MessUiState(
        language = state.language,
        userProfile = if (preserveProfile) state.userProfile else null,
        currentMemberId = if (preserveProfile) state.currentMemberId else "",
      )
    }
  }

  fun createMess(name: String, address: String, strings: AppStrings) {
    if (_uiState.value.messActionLoading) return
    val cleanName = name.trim()
    val cleanArea = address.trim()

    val validationError = when {
      cleanName.isEmpty() -> strings.emptyMessNameError
      cleanArea.isEmpty() -> strings.emptyMessAreaError
      else -> null
    }
    if (validationError != null) {
      _uiState.update { it.copy(messActionError = validationError) }
      return
    }

    val messRepo = messRepository ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(messActionLoading = true, messActionError = null) }
      val result = messRepo.createMess(cleanName, cleanArea)
      result.fold(
        onSuccess = { created ->
          _uiState.update {
            it.copy(
              hasMess = true,
              activeMessId = created.messId,
              messNameBn = created.name,
              messNameEn = created.name,
              messAddress = created.area,
              invitationCode = created.inviteCode,
              inviteCodeActive = true,
              messCreatedCodeReady = true,
              messActionLoading = false,
              messActionError = null,
            )
          }
          startMessObservers(created.messId)
        },
        onFailure = { error ->
          val msg = when {
            error is AlreadyInMessException -> strings.alreadyInMessError
            MessRepository.isNetworkFailure(error) -> strings.errorNetworkProblem
            else -> strings.genericActionError
          }
          _uiState.update { it.copy(messActionLoading = false, messActionError = msg) }
        },
      )
    }
  }

  fun resetCreateMessFlow() {
    _uiState.update { it.copy(messCreatedCodeReady = false, messActionError = null) }
  }

  fun submitJoinRequest(rawCode: String, strings: AppStrings) {
    if (_uiState.value.messActionLoading) return
    val trimmed = rawCode.trim().uppercase()
    val normalizedCode = if (trimmed.length == 6 && !trimmed.startsWith("MES-")) {
      "MES-$trimmed"
    } else {
      trimmed
    }

    if (normalizedCode.isEmpty() || !normalizedCode.matches(Regex("^MES-[A-Z0-9]{6}$"))) {
      _uiState.update { it.copy(messActionError = strings.invalidInviteCodeError) }
      return
    }

    val messRepo = messRepository ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(messActionLoading = true, messActionError = null) }
      val result = messRepo.submitJoinRequest(normalizedCode)
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(
              joinCodeSubmitted = true,
              messActionLoading = false,
              messActionError = null,
            )
          }
        },
        onFailure = { error ->
          val msg = formatJoinErrorMessage(error, strings)
          _uiState.update { it.copy(messActionLoading = false, messActionError = msg) }
        },
      )
    }
  }

  internal fun formatJoinErrorMessage(error: Throwable, strings: AppStrings): String {
    val isBn = strings.isBn
    return when {
      error is AlreadyInMessException -> strings.alreadyInMessError
      error is InvalidInviteCodeException -> strings.invalidInviteCodeError
      error is DuplicatePendingRequestException -> strings.duplicatePendingRequestError
      error is NotSignedInException ->
        if (isBn) "আপনার লগইন সেশন পাওয়া যায়নি। অনুগ্রহ করে আবার লগইন করুন।"
        else "Your login session was not found. Please sign in again."
      MessRepository.isNetworkFailure(error) -> strings.errorNetworkProblem
      error is FirebaseFirestoreException -> {
        val rawDetail = error.localizedMessage?.trim()?.takeIf { it.isNotEmpty() }
          ?: error.message?.trim()?.takeIf { it.isNotEmpty() }
        when (error.code) {
          FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            if (isBn) {
              if (rawDetail != null) "অনুমতি পাওয়া যায়নি (Permission Denied): $rawDetail"
              else "অনুমতি পাওয়া যায়নি (Permission Denied)"
            } else {
              if (rawDetail != null) "Permission denied: $rawDetail"
              else "Permission denied"
            }
          FirebaseFirestoreException.Code.UNAVAILABLE -> strings.errorNetworkProblem
          FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            if (isBn) "সার্ভার থেকে উত্তর আসতে বেশি সময় লেগেছে (Timeout)। আবার চেষ্টা করুন।"
            else "The server took too long to respond (Timeout). Please try again."
          FirebaseFirestoreException.Code.NOT_FOUND ->
            if (isBn) {
              if (rawDetail != null) "তথ্য পাওয়া যায়নি: $rawDetail" else "তথ্য পাওয়া যায়নি"
            } else {
              if (rawDetail != null) "Information not found: $rawDetail" else "Information not found"
            }
          FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            if (isBn) "আপনার লগইন সেশন মেয়াদোত্তীর্ণ হয়েছে। অনুগ্রহ করে আবার লগইন করুন।"
            else "Your login session has expired. Please sign in again."
          else ->
            if (isBn) {
              if (rawDetail != null) "ডেটাবেজ ত্রুটি (${error.code.name}): $rawDetail"
              else "ডেটাবেজ ত্রুটি (${error.code.name})"
            } else {
              if (rawDetail != null) "Database error (${error.code.name}): $rawDetail"
              else "Database error (${error.code.name})"
            }
        }
      }
      else -> {
        val detail = error.localizedMessage?.trim()?.takeIf { it.isNotEmpty() }
          ?: error.message?.trim()?.takeIf { it.isNotEmpty() }
          ?: error::class.java.simpleName
        if (isBn) "অনুরোধ পাঠানো যায়নি: $detail" else "Could not send request: $detail"
      }
    }
  }

  fun resetJoinFlow() {
    _uiState.update { it.copy(joinCodeSubmitted = false, messActionError = null) }
  }

  fun approveRequest(requestId: String, strings: AppStrings) {
    val state = _uiState.value
    if (state.decidingRequestId != null || state.messActionLoading) return
    val messId = state.activeMessId
    val request = state.pendingRequests.firstOrNull { it.id == requestId } ?: return
    val messRepo = messRepository ?: return

    viewModelScope.launch {
      _uiState.update { it.copy(decidingRequestId = requestId, messActionError = null) }
      val result = messRepo.approveJoinRequest(messId, request)
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(decidingRequestId = null, messActionSuccess = strings.requestApprovedMsg)
          }
          val reqName = request.nameBn.ifBlank { request.nameEn }.ifBlank { "নতুন সদস্য" }
          fireNotification(
            messId = messId,
            title = "নতুন সদস্য যুক্ত হয়েছে",
            body = "$reqName মেসে যুক্ত হয়েছেন",
            type = NotificationTypes.MEMBER,
          )
        },
        onFailure = { error ->
          val msg = when {
            error is TargetUserAlreadyInMessException -> strings.userAlreadyInAnotherMessError
            MessRepository.isNetworkFailure(error) -> strings.errorNetworkProblem
            else -> strings.genericActionError
          }
          _uiState.update { it.copy(decidingRequestId = null, messActionError = msg) }
        },
      )
    }
  }

  fun rejectRequest(requestId: String, strings: AppStrings) {
    val state = _uiState.value
    if (state.decidingRequestId != null || state.messActionLoading) return
    val request = state.pendingRequests.firstOrNull { it.id == requestId } ?: return
    val messRepo = messRepository ?: return

    viewModelScope.launch {
      _uiState.update { it.copy(decidingRequestId = requestId, messActionError = null) }
      val result = messRepo.rejectJoinRequest(request)
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(decidingRequestId = null, messActionSuccess = strings.requestRejectedMsg)
          }
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.genericActionError
          }
          _uiState.update { it.copy(decidingRequestId = null, messActionError = msg) }
        },
      )
    }
  }

  fun transferManagerRole(
    targetUserId: String,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    if (state.messActionLoading) return
    val messId = state.activeMessId
    if (messId.isEmpty()) return
    val messRepo = messRepository ?: return

    viewModelScope.launch {
      _uiState.update { it.copy(messActionLoading = true, messActionError = null) }
      val targetName = memberDisplayName(targetUserId)
      val result = messRepo.transferManagerRole(
        messId = messId,
        targetUserId = targetUserId,
        notificationTitle = "নতুন ম্যানেজার দায়িত্ব নিয়েছেন",
        notificationBody = "$targetName এখন মেসের নতুন ম্যানেজার",
      )
      result.fold(
        onSuccess = {
          _uiState.update { current ->
            val updatedMembers = current.members.map { member ->
              member.copy(isManager = member.id == targetUserId)
            }
            current.copy(
              members = updatedMembers,
              messActionLoading = false,
              messActionSuccess = strings.transferManagerSuccessMsg,
            )
          }
          onSuccess()
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.genericActionError
          }
          _uiState.update { it.copy(messActionLoading = false, messActionError = msg) }
        },
      )
    }
  }

  fun leaveMess(
    strings: AppStrings,
    onLeftMess: () -> Unit = {},
  ) {
    val state = _uiState.value
    if (state.messActionLoading) return
    val messId = state.activeMessId
    if (messId.isEmpty()) return
    if (state.currentUserRole == UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.managerCannotLeaveMsg) }
      return
    }
    val messRepo = messRepository ?: return

    viewModelScope.launch {
      _uiState.update { it.copy(messActionLoading = true, messActionError = null) }
      val result = messRepo.leaveMess(messId)
      result.fold(
        onSuccess = {
          stopMessObservers()
          _uiState.update { current ->
            current.copy(
              hasMess = false,
              activeMessId = "",
              messNameBn = "",
              messNameEn = "",
              messAddress = "",
              invitationCode = "",
              members = emptyList(),
              pendingRequests = emptyList(),
              dailyMeals = emptyList(),
              mealRecords = emptyList(),
              mealOffEntries = emptyList(),
              bazarEntries = emptyList(),
              deposits = emptyList(),
              settlements = emptyList(),
              monthlyReports = emptyList(),
              activities = emptyList(),
              notices = emptyList(),
              notifications = emptyList(),
              readNotificationIds = emptySet(),
              lastDepositResult = null,
              messActionLoading = false,
              messActionSuccess = strings.leftMessSuccessMsg,
            )
          }
          onLeftMess()
        },
        onFailure = { error ->
          val msg = when {
            error is ManagerMustTransferBeforeLeaveException -> strings.managerCannotLeaveMsg
            MessRepository.isNetworkFailure(error) -> strings.errorNetworkProblem
            else -> strings.genericActionError
          }
          _uiState.update { it.copy(messActionLoading = false, messActionError = msg) }
        },
      )
    }
  }

  fun kickMember(
    targetUserId: String,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    if (state.isKickingMember || state.messActionLoading) return
    val messId = state.activeMessId
    val cleanTargetId = targetUserId.trim()
    if (cleanTargetId.isEmpty()) return
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val targetMember = state.members.firstOrNull { it.id == cleanTargetId }
    if (cleanTargetId == state.currentMemberId || targetMember?.isManager == true) {
      _uiState.update { it.copy(messActionError = strings.cannotKickManagerError) }
      return
    }
    if (messId.isEmpty()) return
    val messRepo = messRepository ?: return

    viewModelScope.launch {
      _uiState.update { it.copy(isKickingMember = true, messActionError = null) }
      val result = messRepo.kickMember(messId, cleanTargetId)
      result.fold(
        onSuccess = {
          val targetName = targetMember?.nameBn?.ifBlank { targetMember.nameEn }?.ifBlank { "সদস্য" } ?: "সদস্য"
          closeMemberProfile()
          _uiState.update { current ->
            current.copy(
              isKickingMember = false,
              members = current.members.filterNot { it.id == cleanTargetId },
              messActionSuccess = strings.kickMemberSuccessMsg,
            )
          }
          fireNotification(
            messId = messId,
            title = "সদস্য মেস থেকে সরানো হয়েছে",
            body = "$targetName-কে মেস থেকে সরানো হয়েছে",
            type = NotificationTypes.MEMBER,
          )
          onSuccess()
        },
        onFailure = { error ->
          val msg = when {
            error is CannotKickManagerException || error is CannotKickSelfException ->
              strings.cannotKickManagerError
            MessRepository.isNetworkFailure(error) -> strings.errorNetworkProblem
            else -> strings.genericActionError
          }
          _uiState.update { it.copy(isKickingMember = false, messActionError = msg) }
        },
      )
    }
  }

  fun regenerateInviteCode(strings: AppStrings) {
    val state = _uiState.value
    if (state.messActionLoading) return
    val messId = state.activeMessId
    if (messId.isEmpty() || state.currentUserRole != UserRole.MANAGER) return
    val messRepo = messRepository ?: return

    viewModelScope.launch {
      _uiState.update { it.copy(messActionLoading = true, messActionError = null) }
      val result = messRepo.regenerateInviteCode(messId, state.invitationCode)
      result.fold(
        onSuccess = { newCode ->
          _uiState.update {
            it.copy(
              invitationCode = newCode,
              inviteCodeActive = true,
              messActionLoading = false,
              messActionSuccess = strings.inviteCodeRegeneratedMsg,
            )
          }
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.genericActionError
          }
          _uiState.update { it.copy(messActionLoading = false, messActionError = msg) }
        },
      )
    }
  }

  fun clearProfileSaveError() {
    _uiState.update { it.copy(profileSaveError = null) }
  }

  fun updateOwnProfile(
    name: String,
    phone: String,
    newPhotoUri: Uri?,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    if (_uiState.value.isSavingProfile) return
    val validation = validateAndNormalizeProfileInput(
      rawName = name,
      rawPhone = phone,
      strings = strings,
    )
    if (validation is ProfileValidationResult.Error) {
      _uiState.update { it.copy(profileSaveError = validation.message) }
      return
    }
    val valid = validation as ProfileValidationResult.Valid
    val authRepo = authRepository ?: return

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingProfile = true, profileSaveError = null, messActionError = null) }
      val result = authRepo.updateOwnProfile(
        name = valid.name,
        phone = valid.phone,
        newPhotoUri = newPhotoUri,
      )
      result.fold(
        onSuccess = { updated ->
          _uiState.update { state ->
            val uid = state.currentMemberId.ifBlank { authRepo.currentUser?.uid.orEmpty() }
            val existingProfile = state.userProfile
            val existingMember = state.members.firstOrNull { it.id == uid }
            val effectivePhotoData = updated.photoData
              ?: existingProfile?.photoData
              ?: existingMember?.photoData
              ?: ""
            val existingPhotoUrl = existingProfile?.photoUrl
              ?: existingMember?.photoUrl
              ?: ""

            val updatedProfile = (existingProfile ?: UserProfile(
              uid = uid,
              email = authRepo.currentUser?.email?.trim().orEmpty(),
              photoUrl = existingPhotoUrl,
              activeMessId = state.activeMessId,
            )).copy(
              name = updated.name,
              phone = updated.phone,
              photoData = effectivePhotoData,
            )

            val newSnapshot = UserPhotoSnapshot(
              photoData = effectivePhotoData,
              photoUrl = existingPhotoUrl,
              name = updated.name,
              phone = updated.phone,
              userExists = true,
            )
            syncLiveUserSnapshotIntoState(
              state = state.copy(
                userProfile = updatedProfile,
                isSavingProfile = false,
                profileSaveError = null,
                messActionSuccess = strings.profileUpdatedMsg,
              ),
              uid = uid,
              snapshot = newSnapshot,
            )
          }
          onSuccess()
        },
        onFailure = { error ->
          val msg = formatProfileUpdateErrorMessage(error, strings)
          _uiState.update { it.copy(isSavingProfile = false, profileSaveError = msg) }
        },
      )
    }
  }

  internal fun formatProfileUpdateErrorMessage(error: Throwable, strings: AppStrings): String {
    val isBn = strings.isBn
    return when {
      error is NotSignedInException ->
        if (isBn) "আপনার লগইন সেশন পাওয়া যায়নি। অনুগ্রহ করে আবার লগইন করুন।"
        else "Your login session was not found. Please sign in again."
      MessRepository.isNetworkFailure(error) -> strings.errorNetworkProblem
      error is FirebaseFirestoreException -> {
        val rawDetail = error.localizedMessage?.trim()?.takeIf { it.isNotEmpty() }
          ?: error.message?.trim()?.takeIf { it.isNotEmpty() }
        when (error.code) {
          FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            if (isBn) {
              if (rawDetail != null) "প্রোফাইল আপডেটের অনুমতি পাওয়া যায়নি ($rawDetail)"
              else "প্রোফাইল আপডেটের অনুমতি পাওয়া যায়নি"
            } else {
              if (rawDetail != null) "Permission denied to update profile ($rawDetail)"
              else "Permission denied to update profile"
            }
          FirebaseFirestoreException.Code.UNAVAILABLE,
          FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> strings.errorNetworkProblem
          FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            if (isBn) "আপনার লগইন সেশন মেয়াদোত্তীর্ণ হয়েছে। অনুগ্রহ করে আবার লগইন করুন।"
            else "Your login session has expired. Please sign in again."
          FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
            if (isBn) {
              if (rawDetail != null) "প্রদত্ত তথ্য সঠিক নয় ($rawDetail)"
              else "প্রদত্ত তথ্য সঠিক নয়"
            } else {
              if (rawDetail != null) "Invalid input provided ($rawDetail)"
              else "Invalid input provided"
            }
          else ->
            if (isBn) {
              if (rawDetail != null) "প্রোফাইল আপডেট ব্যর্থ হয়েছে: $rawDetail"
              else "প্রোফাইল আপডেট ব্যর্থ হয়েছে (${error.code.name})"
            } else {
              if (rawDetail != null) "Profile update failed: $rawDetail"
              else "Profile update failed (${error.code.name})"
            }
        }
      }
      error.message?.contains("compress", ignoreCase = true) == true -> strings.photoUploadFailedError
      else -> {
        val detail = error.localizedMessage?.trim()?.takeIf { it.isNotEmpty() }
        if (detail != null) {
          if (isBn) "প্রোফাইল আপডেট ব্যর্থ হয়েছে: $detail" else "Profile update failed: $detail"
        } else {
          strings.photoUploadFailedError
        }
      }
    }
  }

  fun openMemberProfile(memberUserId: String, strings: AppStrings) {
    val state = _uiState.value
    if (state.currentUserRole != UserRole.MANAGER) {
      _memberProfileState.value = MemberProfileUiState.Error(strings.memberProfileLoadError)
      return
    }
    val messId = state.activeMessId
    val messRepo = messRepository
    if (messId.isEmpty() || messRepo == null) {
      val cached = state.members.firstOrNull { it.id == memberUserId }
      _memberProfileState.value = if (cached != null) {
        MemberProfileUiState.Success(
          MemberFullProfile(
            userId = cached.id,
            name = cached.nameBn,
            phone = cached.phone,
            email = "",
            photoUrl = cached.photoUrl,
            photoData = cached.photoData,
            initials = cached.initials,
            isManager = cached.isManager,
            joinedAtMillis = cached.joinedAtMillis,
          )
        )
      } else {
        MemberProfileUiState.Error(strings.memberProfileLoadError)
      }
      return
    }

    memberProfileJob?.cancel()
    _memberProfileState.value = MemberProfileUiState.Loading
    memberProfileJob = viewModelScope.launch {
      messRepo.observeMemberFullProfile(messId, memberUserId).collect { result ->
        result.fold(
          onSuccess = { profile ->
            _memberProfileState.value = MemberProfileUiState.Success(profile)
            val liveSnapshot = UserPhotoSnapshot(
              photoData = profile.photoData.trim(),
              photoUrl = profile.photoUrl.trim(),
              name = profile.name.trim(),
              phone = profile.phone.trim(),
              userExists = true,
            )
            _uiState.update { state ->
              syncLiveUserSnapshotIntoState(state, profile.userId, liveSnapshot)
            }
          },
          onFailure = { error ->
            val msg = if (MessRepository.isNetworkFailure(error)) {
              strings.errorNetworkProblem
            } else {
              strings.memberProfileLoadError
            }
            _memberProfileState.value = MemberProfileUiState.Error(msg)
          },
        )
      }
    }
  }

  fun closeMemberProfile() {
    memberProfileJob?.cancel()
    memberProfileJob = null
  }

  fun clearLastDepositResult() {
    _uiState.update { it.copy(lastDepositResult = null) }
  }

  private fun closedMonthMessage(monthId: String, strings: AppStrings): String {
    val isBn = strings.isBn
    val monthLabel = formatBengaliMonthYear(monthId, if (isBn) AppLanguage.BN else AppLanguage.EN)
    return if (monthLabel.isNotBlank() && monthLabel != monthId) {
      if (isBn) {
        "$monthLabel মাসটি ইতিমধ্যে বন্ধ করা হয়েছে — এই মাসে নতুন কোনো মিল, বাজার, জমা, টাকা কাটা বা অন্যান্য খরচ যোগ করা যাবে না।"
      } else {
        "$monthLabel is already closed — no new meals, bazar, deposits, deductions, or extra expenses can be added for this month."
      }
    } else {
      strings.monthClosedEntryBlockedError
    }
  }

  fun recordDeposit(
    memberId: String,
    amountText: String,
    method: String,
    note: String,
    strings: AppStrings,
    dateIso: String = formatIsoDateFromMillis(System.currentTimeMillis()),
  ) {
    val state = _uiState.value
    if (state.isSubmittingMoneyAction) return
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val cleanDate = bengaliToAsciiDigits(dateIso).trim().ifEmpty { state.todayDateIso }
    if (!cleanDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    if (isFutureIsoDate(cleanDate, state.todayDateIso)) {
      _uiState.update { it.copy(messActionError = strings.futureDateNotAllowedError) }
      return
    }
    val targetMonth = cleanDate.take(7)
    if (state.isCurrentMonthClosed || state.isMonthClosed(targetMonth)) {
      val closedId = if (state.isMonthClosed(targetMonth)) targetMonth else state.currentMonthId
      _uiState.update { it.copy(messActionError = closedMonthMessage(closedId, strings)) }
      return
    }
    if (memberId.isBlank()) {
      _uiState.update { it.copy(messActionError = strings.selectMemberError) }
      return
    }
    if (state.isMemberSettledForMonth(memberId, targetMonth)) {
      _uiState.update { it.copy(messActionError = strings.memberAlreadySettledError) }
      return
    }
    val amount = amountText.trim().toIntOrNull()
    if (amount == null || amount <= 0) {
      _uiState.update { it.copy(messActionError = strings.invalidAmountError) }
      return
    }
    val messId = state.activeMessId
    val messRepo = messRepository ?: return
    val currentBalanceBefore = DepositLedgerCalculator.memberWalletBalance(memberId, state.deposits)

    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isSubmittingMoneyAction = true,
          messActionError = null,
          lastDepositResult = null,
        )
      }
      val result = messRepo.recordDeposit(
        messId = messId,
        memberId = memberId,
        amount = amount,
        method = method,
        note = note,
        currentBalanceBefore = currentBalanceBefore,
        dateIso = cleanDate,
      )
      result.fold(
        onSuccess = { depositResult ->
          _uiState.update {
            it.copy(
              isSubmittingMoneyAction = false,
              lastDepositResult = depositResult,
            )
          }
          val memberName = memberDisplayName(memberId)
          fireNotification(
            messId = messId,
            title = "${formatTaka(amount)} জমা হয়েছে",
            body = "$memberName ($method)",
            type = NotificationTypes.DEPOSIT,
          )
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.genericActionError
          }
          _uiState.update {
            it.copy(isSubmittingMoneyAction = false, messActionError = msg)
          }
        },
      )
    }
  }

  fun recordDeduction(
    memberId: String,
    amountText: String,
    reason: String,
    strings: AppStrings,
    dateIso: String = formatIsoDateFromMillis(System.currentTimeMillis()),
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    if (state.isSubmittingMoneyAction) return
    if (state.currentUserRole != UserRole.MANAGER || memberId.isBlank()) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val cleanDate = bengaliToAsciiDigits(dateIso).trim().ifEmpty { state.todayDateIso }
    if (!cleanDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    if (isFutureIsoDate(cleanDate, state.todayDateIso)) {
      _uiState.update { it.copy(messActionError = strings.futureDateNotAllowedError) }
      return
    }
    val targetMonth = cleanDate.take(7)
    if (state.isCurrentMonthClosed || state.isMonthClosed(targetMonth)) {
      val closedId = if (state.isMonthClosed(targetMonth)) targetMonth else state.currentMonthId
      _uiState.update { it.copy(messActionError = closedMonthMessage(closedId, strings)) }
      return
    }
    if (state.isMemberSettledForMonth(memberId, targetMonth)) {
      _uiState.update { it.copy(messActionError = strings.memberAlreadySettledError) }
      return
    }
    val amount = amountText.trim().toIntOrNull()
    if (amount == null || amount <= 0) {
      _uiState.update { it.copy(messActionError = strings.invalidAmountError) }
      return
    }
    val messId = state.activeMessId
    val messRepo = messRepository ?: return

    viewModelScope.launch {
      _uiState.update { it.copy(isSubmittingMoneyAction = true, messActionError = null) }
      val result = messRepo.recordDeduction(
        messId = messId,
        memberId = memberId,
        amount = amount,
        reason = reason,
        dateIso = cleanDate,
      )
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(
              isSubmittingMoneyAction = false,
              messActionSuccess = strings.deductionSuccessMsg,
            )
          }
          val memberName = memberDisplayName(memberId)
          val reasonText = reason.trim()
          fireNotification(
            messId = messId,
            title = "${formatTaka(amount)} কাটা হয়েছে",
            body = if (reasonText.isNotEmpty()) "$memberName — $reasonText" else memberName,
            type = NotificationTypes.DEDUCTION,
          )
          onSuccess()
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.genericActionError
          }
          _uiState.update {
            it.copy(isSubmittingMoneyAction = false, messActionError = msg)
          }
        },
      )
    }
  }

  fun reverseDepositEntry(
    originalEntry: DepositEntry,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    if (state.reversingDepositId != null || state.isSubmittingMoneyAction) return
    if (state.currentUserRole != UserRole.MANAGER) return
    if (originalEntry.type == com.example.model.DepositTypes.REVERSAL ||
      originalEntry.id in state.reversedDepositIds
    ) {
      return
    }
    val entryMonth = originalEntry.effectiveMonthId().ifBlank { state.currentMonthId }
    val blockedMonth = when {
      state.isMonthClosed(state.currentMonthId) -> state.currentMonthId
      state.isMonthClosed(entryMonth) -> entryMonth
      else -> null
    }
    if (blockedMonth != null) {
      _uiState.update { it.copy(messActionError = closedMonthMessage(blockedMonth, strings)) }
      return
    }
    if (state.isMemberSettledForMonth(originalEntry.userId, state.currentMonthId) ||
      state.isMemberSettledForMonth(originalEntry.userId, entryMonth)
    ) {
      _uiState.update { it.copy(messActionError = strings.memberAlreadySettledError) }
      return
    }
    val messId = state.activeMessId
    val messRepo = messRepository ?: return

    viewModelScope.launch {
      _uiState.update { it.copy(reversingDepositId = originalEntry.id, messActionError = null) }
      val result = messRepo.recordReversal(
        messId = messId,
        originalEntry = originalEntry,
      )
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(
              reversingDepositId = null,
              messActionSuccess = strings.reversalSuccessMsg,
            )
          }
          val memberName = memberDisplayName(originalEntry.userId)
          fireNotification(
            messId = messId,
            title = "লেনদেন সংশোধন করা হয়েছে",
            body = "$memberName — ${formatTaka(originalEntry.amount)}",
            type = NotificationTypes.DEDUCTION,
          )
          onSuccess()
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.genericActionError
          }
          _uiState.update {
            it.copy(reversingDepositId = null, messActionError = msg)
          }
        },
      )
    }
  }

  fun submitMonthlySettlement(
    handoverDate: String,
    billInputs: Map<String, String>,
    mealInputs: Map<String, String>,
    strings: AppStrings,
  ) {
    val state = _uiState.value
    if (state.isSubmittingSettlement) return
    val isBn = strings.isBn
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update {
        it.copy(
          messActionError = if (isBn) "শুধুমাত্র ম্যানেজার মাসের হিসাব ও নিষ্পত্তি তৈরি করতে পারবেন।"
          else "Only the manager can generate monthly statements and settlements.",
        )
      }
      return
    }
    if (state.isCurrentMonthClosed) {
      _uiState.update { it.copy(messActionError = closedMonthMessage(state.currentMonthId, strings)) }
      return
    }
    val messId = state.activeMessId
    val messRepo = messRepository ?: return
    if (messId.isBlank()) {
      _uiState.update {
        it.copy(messActionError = if (isBn) "সক্রিয় মেস পাওয়া যায়নি।" else "No active mess found.")
      }
      return
    }
    if (state.members.isEmpty()) {
      _uiState.update {
        it.copy(
          messActionError = if (isBn) "নিষ্পত্তির জন্য কোনো সক্রিয় সদস্য নেই।"
          else "There are no active members to settle.",
        )
      }
      return
    }
    if (handoverDate.isBlank()) {
      _uiState.update {
        it.copy(
          messActionError = if (isBn) "টাকা হস্তান্তরের তারিখ নির্বাচন করুন।"
          else "Please select a handover date.",
        )
      }
      return
    }

    val calculation = state.monthlyCalculation
    val drafts = mutableListOf<SettlementMemberDraft>()
    for (member in state.members) {
      val displayName = member.nameBn.ifBlank { member.nameEn }.ifBlank { member.id }
      if (member.id.isBlank()) {
        _uiState.update {
          it.copy(
            messActionError = if (isBn) "ব্যাচ শুরু হয়নি — সদস্য '$displayName' এর userId ফাঁকা।"
            else "Batch not started — member '$displayName' has an empty userId.",
          )
        }
        return
      }
      val autoRow = calculation.rowFor(member.id)
      val billRaw = if (billInputs.containsKey(member.id)) {
        billInputs[member.id].orEmpty()
      } else {
        autoRow?.totalBill?.toString().orEmpty()
      }
      val bill = if (billInputs.containsKey(member.id)) {
        parseLocalizedInt(billRaw)
      } else {
        autoRow?.totalBill
      }
      if (bill == null || bill < 0 || bill > 10_000_000) {
        _uiState.update {
          it.copy(
            messActionError = if (isBn) {
              "ব্যাচ শুরু হয়নি — $displayName (uid=${member.id}): billAmount='$billRaw' অবৈধ (0..10000000 হতে হবে)।"
            } else {
              "Batch not started — $displayName (uid=${member.id}): invalid billAmount='$billRaw' (must be 0..10000000)."
            },
          )
        }
        return
      }
      val rawMeals = if (mealInputs.containsKey(member.id)) {
        mealInputs[member.id].orEmpty()
      } else {
        autoRow?.let { formatMealCount(it.actualMeals) }.orEmpty()
      }
      val normalizedMeals = bengaliToAsciiDigits(rawMeals).trim().take(32)
      val (cycleDeposits, cycleDeductions) = DepositLedgerCalculator.memberCurrentCycleDepositsAndDeductions(
        userId = member.id,
        entries = state.deposits,
      )
      val currentBalance = DepositLedgerCalculator.memberWalletBalance(member.id, state.deposits)
      drafts += SettlementMemberDraft(
        userId = member.id,
        memberName = displayName,
        totalDeposits = cycleDeposits,
        deductionsTotal = cycleDeductions,
        balanceBefore = currentBalance,
        billAmount = bill,
        totalMeals = normalizedMeals,
      )
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isSubmittingSettlement = true, messActionError = null) }
      val result = messRepo.createMonthlySettlements(
        messId = messId,
        monthId = state.currentMonthId,
        handoverDate = handoverDate,
        drafts = drafts,
      )
      result.fold(
        onSuccess = { createdEntries ->
          _uiState.update { current ->
            val existingIds = current.settlements.map { it.id }.toSet()
            val merged = (createdEntries.filter { it.id !in existingIds } + current.settlements)
              .sortedWith(
                compareByDescending<SettlementEntry> { it.month }
                  .thenByDescending { it.createdAtMillis ?: Long.MAX_VALUE }
              )
            current.copy(
              isSubmittingSettlement = false,
              settlements = merged,
              messActionSuccess = strings.settlementCreatedSuccessMsg,
            )
          }
          viewModelScope.launch {
            val notifyResult = messRepo.notifyMembers(
              messId = messId,
              title = "মাসের মিল হিসাব তৈরি হয়েছে",
              body = "${formatBengaliMonthYear(state.currentMonthId)} — সবার হিসাব দেখুন",
              type = NotificationTypes.SETTLEMENT,
            )
            notifyResult.onFailure { notifyErr ->
              val errDetail = notifyErr.localizedMessage?.trim()?.takeIf { it.isNotEmpty() }
                ?: notifyErr.message?.trim()?.takeIf { it.isNotEmpty() }
                ?: notifyErr::class.java.simpleName
              _uiState.update {
                it.copy(
                  messActionError = "হিসাব তৈরি হয়েছে, কিন্তু নোটিফিকেশন পাঠানো যায়নি (CREATE notifications): $errDetail",
                )
              }
            }
          }
        },
        onFailure = { error ->
          val msg = formatSettlementErrorMessage(error, strings)
          _uiState.update { it.copy(isSubmittingSettlement = false, messActionError = msg) }
        },
      )
    }
  }

  fun sendDueReminder(settlement: SettlementEntry, strings: AppStrings) {
    val state = _uiState.value
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    if (state.sendingReminderSettlementId != null) return
    if (settlement.status.trim().equals(SettlementStatuses.COMPLETED, ignoreCase = true)) return
    val resolved = DepositLedgerCalculator.resolveEffectiveSettlement(settlement, state.deposits)
    if (resolved.result >= 0) return
    val messId = state.activeMessId
    if (messId.isBlank() || settlement.id.isBlank() || settlement.userId.isBlank()) return
    val messRepo = messRepository ?: return
    val dueAmountText = formatTaka(kotlin.math.abs(resolved.result))

    viewModelScope.launch {
      _uiState.update { it.copy(sendingReminderSettlementId = settlement.id, messActionError = null) }
      val result = messRepo.updateSettlementLastReminder(settlement.id)
      result.fold(
        onSuccess = {
          val nowMillis = System.currentTimeMillis()
          _uiState.update { current ->
            val updatedSettlements = current.settlements.map { item ->
              if (item.id == settlement.id) item.copy(lastReminderAtMillis = nowMillis) else item
            }
            current.copy(
              settlements = updatedSettlements,
              sendingReminderSettlementId = null,
              messActionSuccess = strings.dueReminderSentMsg,
            )
          }
          fireNotification(
            messId = messId,
            title = strings.dueReminderTitle,
            body = "আপনার $dueAmountText বকেয়া আছে। অনুগ্রহ করে ম্যানেজারের সাথে যোগাযোগ করুন।",
            type = NotificationTypes.SETTLEMENT,
            targetUserId = settlement.userId,
          )
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            formatSettlementErrorMessage(error, strings)
          }
          _uiState.update { it.copy(sendingReminderSettlementId = null, messActionError = msg) }
        },
      )
    }
  }

  fun completeMemberSettlement(settlement: SettlementEntry, strings: AppStrings) {
    val state = _uiState.value
    if (state.completingSettlementId != null || state.currentUserRole != UserRole.MANAGER) return
    if (state.isCurrentMonthClosed) {
      _uiState.update { it.copy(messActionError = closedMonthMessage(state.currentMonthId, strings)) }
      return
    }
    if (settlement.status.trim().equals(SettlementStatuses.COMPLETED, ignoreCase = true)) return
    val messId = state.activeMessId
    if (messId.isBlank()) return
    val messRepo = messRepository ?: return
    val resolved = DepositLedgerCalculator.resolveEffectiveSettlement(settlement, state.deposits)
    val clearAmount = DepositLedgerCalculator.clearAmountForSettlement(settlement, state.deposits)

    viewModelScope.launch {
      _uiState.update { it.copy(completingSettlementId = settlement.id, messActionError = null) }
      val result = messRepo.completeMemberSettlement(
        messId = messId,
        settlement = settlement,
        clearAmount = clearAmount,
      )
      result.fold(
        onSuccess = {
          _uiState.update { current ->
            val updatedSettlements = current.settlements.map { item ->
              if (item.id == settlement.id) {
                item.copy(
                  status = SettlementStatuses.COMPLETED,
                  totalDeposits = resolved.totalDeposits,
                  deductionsTotal = resolved.deductionsTotal,
                  balanceBefore = resolved.balanceBefore,
                  result = resolved.result,
                )
              } else {
                item
              }
            }
            val hasClearEntry = current.deposits.any {
              it.type == com.example.model.DepositTypes.SETTLEMENT_CLEAR &&
                it.relatedDepositId == settlement.id
            }
            val updatedDeposits = if (hasClearEntry) {
              current.deposits
            } else {
              listOf(
                DepositEntry(
                  id = "local_clear_${settlement.id}",
                  messId = messId,
                  userId = settlement.userId,
                  amount = clearAmount,
                  note = settlement.month,
                  recordedBy = current.currentMemberId,
                  type = com.example.model.DepositTypes.SETTLEMENT_CLEAR,
                  relatedDepositId = settlement.id,
                  createdAtMillis = System.currentTimeMillis(),
                )
              ) + current.deposits
            }
            val updatedMembers = applyWalletAndMealsToMembers(
              members = current.members,
              deposits = updatedDeposits,
              mealRecords = current.mealRecords,
              monthId = current.currentMonthId,
              closedMonths = current.closedMonths,
            )
            current.copy(
              completingSettlementId = null,
              settlements = updatedSettlements,
              deposits = updatedDeposits,
              members = updatedMembers,
              messActionSuccess = strings.settlementCompletedSuccessMsg,
            )
          }
          val memberName = memberDisplayName(settlement.userId)
          fireNotification(
            messId = messId,
            title = "নিষ্পত্তি সম্পন্ন",
            body = "$memberName — ${formatBengaliMonthYear(settlement.month)}",
            type = NotificationTypes.SETTLEMENT,
          )
        },
        onFailure = { error ->
          val msg = formatSettlementErrorMessage(error, strings)
          _uiState.update { it.copy(completingSettlementId = null, messActionError = msg) }
        },
      )
    }
  }

  fun resetAndCreateMonthlyReport(strings: AppStrings) {
    val state = _uiState.value
    if (state.isResettingMonth) return
    val isBn = strings.isBn
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update {
        it.copy(
          messActionError = if (isBn) "শুধুমাত্র ম্যানেজার পুরো হিসাব রিসেট করতে পারবেন।"
          else "Only the manager can reset the monthly account.",
        )
      }
      return
    }
    if (state.isCurrentMonthClosed) {
      _uiState.update { it.copy(messActionError = closedMonthMessage(state.currentMonthId, strings)) }
      return
    }
    if (!state.areAllActiveMembersSettledForCurrentMonth) {
      _uiState.update { it.copy(messActionError = strings.resetRequiresAllCompletedHint) }
      return
    }
    val messId = state.activeMessId
    val messRepo = messRepository ?: return
    if (messId.isBlank()) {
      _uiState.update {
        it.copy(messActionError = if (isBn) "সক্রিয় মেস পাওয়া যায়নি।" else "No active mess found.")
      }
      return
    }

    val payload = MonthlyReportBuilder.build(
      monthId = state.currentMonthId,
      members = state.members,
      mealRecords = state.effectiveMealRecords,
      bazarEntries = state.bazarEntries,
      extraExpenses = state.extraExpenses,
      deposits = state.deposits,
      settlements = state.currentMonthSettlements,
      minimumMeal = state.minimumMeal,
      memberDefaultLabel = strings.memberBadge,
    )
    val handoverDate = state.currentMonthSettlements
      .firstOrNull { it.handoverDate.isNotBlank() }
      ?.handoverDate
      ?: state.todayDateIso
    val messName = state.messNameBn.ifBlank { state.messNameEn }.ifBlank { strings.appName }
    val creatorName = state.realUserDisplayName()
      .ifBlank { state.currentManager?.nameBn.orEmpty() }
      .ifBlank { strings.managerBadge }

    viewModelScope.launch {
      _uiState.update { it.copy(isResettingMonth = true, messActionError = null) }
      val result = messRepo.createMonthlyReport(
        messId = messId,
        monthId = state.currentMonthId,
        messName = messName,
        totalBazar = payload.totalBazar,
        totalMeals = payload.totalMeals,
        mealRate = payload.mealRate,
        totalExtraExpenses = payload.totalExtraExpenses,
        handoverDate = handoverDate,
        createdByName = creatorName,
        members = payload.members,
      )
      result.fold(
        onSuccess = { createdReport ->
          val nowMillis = System.currentTimeMillis()
          var expiredList: List<MonthlyReport> = emptyList()
          _uiState.update { current ->
            val combinedReports = if (current.monthlyReports.any { it.id == createdReport.id }) {
              current.monthlyReports
            } else {
              listOf(createdReport) + current.monthlyReports
            }
            val (retained, expired) = MonthlyReportRetentionPolicy.partition(
              reports = combinedReports,
              referenceMonth = current.currentMonthId,
              nowMillis = nowMillis,
            )
            expiredList = expired
            val newClosed = retained.map { it.month.trim() }.filter { it.isNotEmpty() }.toSet()
            val updatedMembers = applyWalletAndMealsToMembers(
              members = current.members,
              deposits = current.deposits,
              mealRecords = current.mealRecords,
              monthId = current.currentMonthId,
              closedMonths = newClosed,
            )
            current.copy(
              isResettingMonth = false,
              monthlyReports = retained,
              members = updatedMembers,
              messActionSuccess = strings.resetMonthSuccessMsg,
            )
          }
          scheduleExpiredMonthlyReportsCleanup(messId, expiredList)
          fireNotification(
            messId = messId,
            title = "মাসের হিসাব বন্ধ ও রিপোর্ট সংরক্ষিত",
            body = "${formatBengaliMonthYear(state.currentMonthId)} — মোট বাজার ${formatTaka(payload.totalBazar)}",
            type = NotificationTypes.MONTH_CLOSED,
          )
        },
        onFailure = { error ->
          val msg = formatMonthlyReportErrorMessage(error, strings)
          _uiState.update { it.copy(isResettingMonth = false, messActionError = msg) }
        },
      )
    }
  }

  internal fun formatMonthlyReportErrorMessage(error: Throwable, strings: AppStrings): String {
    val isBn = strings.isBn
    return when {
      error is NotSignedInException ->
        if (isBn) "আপনার লগইন সেশন পাওয়া যায়নি। অনুগ্রহ করে আবার লগইন করুন।"
        else "Your login session was not found. Please sign in again."
      MessRepository.isNetworkFailure(error) -> strings.errorNetworkProblem
      error is FirebaseFirestoreException -> {
        val rawDetail = error.localizedMessage?.trim()?.takeIf { it.isNotEmpty() }
          ?: error.message?.trim()?.takeIf { it.isNotEmpty() }
        when (error.code) {
          FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            if (isBn) {
              if (rawDetail != null) "রিপোর্ট সংরক্ষণের অনুমতি পাওয়া যায়নি (Permission Denied): $rawDetail"
              else "রিপোর্ট সংরক্ষণের অনুমতি পাওয়া যায়নি (Permission Denied)"
            } else {
              if (rawDetail != null) "Permission denied to save report: $rawDetail"
              else "Permission denied to save report"
            }
          FirebaseFirestoreException.Code.ALREADY_EXISTS ->
            if (isBn) "এই মাসের রিপোর্ট ইতিমধ্যে তৈরি হয়ে গেছে।"
            else "A report for this month already exists."
          FirebaseFirestoreException.Code.UNAVAILABLE -> strings.errorNetworkProblem
          FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            if (isBn) "আপনার লগইন সেশন মেয়াদোত্তীর্ণ হয়েছে। অনুগ্রহ করে আবার লগইন করুন।"
            else "Your login session has expired. Please sign in again."
          else ->
            if (isBn) {
              if (rawDetail != null) "মাসিক রিপোর্ট তৈরি করা যায়নি (${error.code.name}): $rawDetail"
              else "মাসিক রিপোর্ট তৈরি করা যায়নি (${error.code.name})"
            } else {
              if (rawDetail != null) "Could not create monthly report (${error.code.name}): $rawDetail"
              else "Could not create monthly report (${error.code.name})"
            }
        }
      }
      else -> {
        val detail = error.localizedMessage?.trim()?.takeIf { it.isNotEmpty() }
          ?: error.message?.trim()?.takeIf { it.isNotEmpty() }
          ?: error::class.java.simpleName
        if (isBn) "মাসিক রিপোর্ট তৈরি করা যায়নি: $detail"
        else "Could not create monthly report: $detail"
      }
    }
  }

  internal fun formatSettlementErrorMessage(error: Throwable, strings: AppStrings): String {
    val isBn = strings.isBn
    return when {
      error is SettlementDiagnosticException -> error.message
      error is NotSignedInException ->
        if (isBn) "আপনার লগইন সেশন পাওয়া যায়নি। অনুগ্রহ করে আবার লগইন করুন।"
        else "Your login session was not found. Please sign in again."
      MessRepository.isNetworkFailure(error) -> strings.errorNetworkProblem
      error is FirebaseFirestoreException -> {
        val rawDetail = error.localizedMessage?.trim()?.takeIf { it.isNotEmpty() }
          ?: error.message?.trim()?.takeIf { it.isNotEmpty() }
        when (error.code) {
          FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            if (isBn) {
              if (rawDetail != null) "অনুমতি পাওয়া যায়নি (Permission Denied): $rawDetail"
              else "অনুমতি পাওয়া যায়নি (Permission Denied)"
            } else {
              if (rawDetail != null) "Permission denied: $rawDetail"
              else "Permission denied"
            }
          FirebaseFirestoreException.Code.UNAVAILABLE -> strings.errorNetworkProblem
          FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            if (isBn) "সার্ভার থেকে উত্তর আসতে বেশি সময় লেগেছে (Timeout)। আবার চেষ্টা করুন।"
            else "The server took too long to respond (Timeout). Please try again."
          FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            if (isBn) "আপনার লগইন সেশন মেয়াদোত্তীর্ণ হয়েছে। অনুগ্রহ করে আবার লগইন করুন।"
            else "Your login session has expired. Please sign in again."
          FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
            if (isBn) {
              if (rawDetail != null) "সঠিক তথ্য দেওয়া হয়নি: $rawDetail"
              else "সঠিক তথ্য দেওয়া হয়নি"
            } else {
              if (rawDetail != null) "Invalid input provided: $rawDetail"
              else "Invalid input provided"
            }
          FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
            if (isBn) {
              if (rawDetail != null) "সার্ভারের শর্ত পূরণ হয়নি: $rawDetail"
              else "সার্ভারের শর্ত পূরণ হয়নি"
            } else {
              if (rawDetail != null) "Server precondition failed: $rawDetail"
              else "Server precondition failed"
            }
          else ->
            if (isBn) {
              if (rawDetail != null) "স্টেটমেন্ট তৈরি করা যায়নি (${error.code.name}): $rawDetail"
              else "স্টেটমেন্ট তৈরি করা যায়নি (${error.code.name})"
            } else {
              if (rawDetail != null) "Could not generate statements (${error.code.name}): $rawDetail"
              else "Could not generate statements (${error.code.name})"
            }
        }
      }
      else -> {
        val detail = error.localizedMessage?.trim()?.takeIf { it.isNotEmpty() }
          ?: error.message?.trim()?.takeIf { it.isNotEmpty() }
          ?: error::class.java.simpleName
        if (isBn) "স্টেটমেন্ট তৈরি করা যায়নি: $detail"
        else "Could not generate statements: $detail"
      }
    }
  }

  fun cycleMealValue(
    memberId: String,
    slot: MealSlot,
    delta: Int,
    strings: AppStrings? = null,
  ) {
    val state = _uiState.value
    val messRepo = messRepository
    if (messRepo != null && state.currentUserRole != UserRole.MANAGER) {
      return
    }
    val selectedMonth = state.selectedMealDateIso.take(7)
    if (state.isMonthClosed(selectedMonth)) {
      val resolvedStrings = strings ?: stringsFor(state.language)
      _uiState.update { it.copy(messActionError = closedMonthMessage(selectedMonth, resolvedStrings)) }
      return
    }

    val dateIso = state.selectedMealDateIso
    if (state.mealOffReasonFor(memberId, dateIso, slot) != null) {
      return
    }

    val currentRow = state.dailyMeals.firstOrNull { it.memberId == memberId }
      ?: DailyMealRow(memberId, 0.0, 0.0, 0.0, 0.0)
    val nextRow = when (slot) {
      MealSlot.BREAKFAST -> currentRow.copy(breakfast = MealCalculator.stepRegular(currentRow.breakfast, delta))
      MealSlot.LUNCH -> currentRow.copy(lunch = MealCalculator.stepRegular(currentRow.lunch, delta))
      MealSlot.DINNER -> currentRow.copy(dinner = MealCalculator.stepRegular(currentRow.dinner, delta))
      MealSlot.GUEST -> currentRow.copy(guest = MealCalculator.stepGuest(currentRow.guest, delta))
    }
    if (nextRow == currentRow) return

    val messId = state.activeMessId
    val docId = "${messId}_${dateIso}_${memberId}"

    // Optimistically update local mealRows & mealRecords for snappy UI feedback
    _uiState.update { current ->
      val updatedDaily = if (current.dailyMeals.any { it.memberId == memberId }) {
        current.dailyMeals.map { if (it.memberId == memberId) nextRow else it }
      } else {
        current.dailyMeals + nextRow
      }
      val newRecord = MealRecord(
        id = docId,
        messId = messId,
        userId = memberId,
        date = dateIso,
        breakfast = nextRow.breakfast,
        lunch = nextRow.lunch,
        dinner = nextRow.dinner,
        guest = nextRow.guest,
        updatedBy = current.currentMemberId,
        updatedAtMillis = System.currentTimeMillis(),
      )
      val updatedRecords = if (current.mealRecords.any { it.date == dateIso && it.userId == memberId }) {
        current.mealRecords.map { if (it.date == dateIso && it.userId == memberId) newRecord else it }
      } else {
        current.mealRecords + newRecord
      }
      val updatedMembers = applyWalletAndMealsToMembers(
        members = current.members,
        deposits = current.deposits,
        mealRecords = updatedRecords,
        monthId = current.currentMonthId,
        closedMonths = current.closedMonths,
      )
      current.copy(
        dailyMeals = updatedDaily,
        mealRecords = updatedRecords,
        members = updatedMembers,
      )
    }

    if (messRepo == null || messId.isBlank()) return

    viewModelScope.launch {
      _uiState.update { it.copy(savingMealMemberId = memberId) }
      val result = messRepo.upsertMealRecord(
        messId = messId,
        userId = memberId,
        dateIso = dateIso,
        breakfast = nextRow.breakfast,
        lunch = nextRow.lunch,
        dinner = nextRow.dinner,
        guest = nextRow.guest,
      )
      result.fold(
        onSuccess = {
          _uiState.update { it.copy(savingMealMemberId = null) }
          val memberName = memberDisplayName(memberId)
          val isToday = dateIso == state.todayDateIso
          val mealTitle = if (isToday) "আজকের মিল দেওয়া হয়েছে" else "মিল আপডেট করা হয়েছে"
          val mealBody = "$memberName — ${formatMealCount(nextRow.total)} মিল"
          mealNotificationJob?.cancel()
          mealNotificationJob = viewModelScope.launch {
            delay(1000L)
            messRepo.notifyMembers(
              messId = messId,
              title = mealTitle,
              body = mealBody,
              type = NotificationTypes.MEAL,
            )
          }
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings?.errorNetworkProblem ?: "ইন্টারনেট সংযোগে সমস্যা, আবার চেষ্টা করুন"
          } else {
            strings?.genericActionError ?: "কাজটি সম্পন্ন করা যায়নি, আবার চেষ্টা করুন"
          }
          _uiState.update {
            it.copy(
              savingMealMemberId = null,
              messActionError = msg,
            )
          }
        },
      )
    }
  }

  fun shiftDate(deltaDays: Int) {
    _uiState.update { state ->
      val nextDateIso = shiftIsoDate(state.selectedMealDateIso, deltaDays)
      val nextDaily = buildDailyMealRows(
        state.members,
        state.mealRecords,
        nextDateIso,
        state.mealOffEntries,
      )
      state.copy(
        selectedMealDateIso = nextDateIso,
        dailyMeals = nextDaily,
      )
    }
  }

  fun saveMealOffEntry(
    dateIso: String,
    mealsOff: List<String>,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    val messRepo = messRepository ?: return
    val messId = state.activeMessId.trim()
    val uid = state.currentMemberId.trim()
    if (messId.isEmpty() || uid.isEmpty() || state.isSavingMealOff) return

    val cleanDate = dateIso.trim()
    if (!MealOffHelper.isDateAllowedForOff(cleanDate, state.todayDateIso)) {
      _uiState.update { it.copy(messActionError = strings.pastDateMealOffError) }
      return
    }
    val normalized = MealOffHelper.normalizeSlots(mealsOff)
    if (normalized.isEmpty()) {
      _uiState.update { it.copy(messActionError = strings.selectAtLeastOneMealOffError) }
      return
    }
    if (state.currentUserRole != UserRole.MANAGER) {
      val settings = state.messSettings
      val blockedSlot = normalized.firstOrNull { slot ->
        val cutoff = MealOffCutoffHelper.cutoffForSlot(settings, slot)
        MealOffCutoffHelper.isSlotCutoffPassedNow(cleanDate, state.todayDateIso, cutoff)
      }
      if (blockedSlot != null) {
        val cutoff = MealOffCutoffHelper.cutoffForSlot(settings, blockedSlot)
        val slotLabel = MealOffHelper.slotShortLabel(blockedSlot, strings.isBn)
        val msg = if (strings.isBn) {
          "$slotLabel মিল অফ করার সময়সীমা ($cutoff) পার হয়ে গেছে।"
        } else {
          "Cutoff time ($cutoff) has passed for $slotLabel meal off."
        }
        _uiState.update { it.copy(messActionError = msg) }
        return
      }
    }

    val managerUid = state.currentManager?.id?.trim().orEmpty()
    val memberName = state.realUserDisplayName().ifBlank { "সদস্য" }
    val dateLabel = com.example.ui.strings.formatBengaliDayMonth(com.example.ui.strings.isoDateToUtcMillis(cleanDate))
      .ifBlank { cleanDate }
    val mealsLabel = MealOffHelper.formatMealsLabelBn(normalized)

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingMealOff = true, messActionError = null) }
      val result = messRepo.saveMealOffEntry(messId, cleanDate, normalized)
      result.fold(
        onSuccess = { entryId ->
          _uiState.update { current ->
            val newEntry = MealOffEntry(
              id = entryId,
              userId = uid,
              messId = messId,
              date = cleanDate,
              mealsOff = normalized,
              createdAtMillis = System.currentTimeMillis(),
            )
            val updatedEntries = (current.mealOffEntries.filterNot { it.id == entryId } + newEntry)
              .sortedWith(compareBy<MealOffEntry> { it.date }.thenBy { it.userId })
            val mealRows = buildDailyMealRows(
              current.members,
              current.mealRecords,
              current.selectedMealDateIso,
              updatedEntries,
            )
            current.copy(
              mealOffEntries = updatedEntries,
              dailyMeals = mealRows,
              isSavingMealOff = false,
              messActionSuccess = strings.mealOffSavedMsg,
            )
          }
          if (managerUid.isNotEmpty() && managerUid != uid) {
            messRepo.notifyMembers(
              messId = messId,
              title = strings.mealOffNotifTitle,
              body = "$memberName $dateLabel $mealsLabel বন্ধ করেছে।",
              type = NotificationTypes.MEAL_OFF,
              targetUserId = managerUid,
            )
          }
          onSuccess()
        },
        onFailure = { error ->
          val detail = error.localizedMessage ?: strings.genericActionError
          _uiState.update { it.copy(isSavingMealOff = false, messActionError = detail) }
        },
      )
    }
  }

  fun deleteMealOffEntry(
    entry: MealOffEntry,
    strings: AppStrings,
  ) {
    val state = _uiState.value
    val messRepo = messRepository ?: return
    val messId = state.activeMessId.trim()
    val uid = state.currentMemberId.trim()
    if (messId.isEmpty() || uid.isEmpty() || entry.userId != uid || state.deletingMealOffId != null) return
    if (!MealOffHelper.isDateAllowedForOff(entry.date, state.todayDateIso)) {
      _uiState.update { it.copy(messActionError = strings.pastDateMealOffError) }
      return
    }

    val managerUid = state.currentManager?.id?.trim().orEmpty()
    val memberName = state.realUserDisplayName().ifBlank { "সদস্য" }
    val dateLabel = com.example.ui.strings.formatBengaliDayMonth(com.example.ui.strings.isoDateToUtcMillis(entry.date))
      .ifBlank { entry.date }
    val mealsLabel = MealOffHelper.formatMealsLabelBn(entry.mealsOff)

    viewModelScope.launch {
      _uiState.update { it.copy(deletingMealOffId = entry.id, messActionError = null) }
      val result = messRepo.deleteMealOffEntry(entry.id)
      result.fold(
        onSuccess = {
          _uiState.update { current ->
            val updatedEntries = current.mealOffEntries.filterNot { it.id == entry.id }
            val mealRows = buildDailyMealRows(
              current.members,
              current.mealRecords,
              current.selectedMealDateIso,
              updatedEntries,
            )
            current.copy(
              mealOffEntries = updatedEntries,
              dailyMeals = mealRows,
              deletingMealOffId = null,
              messActionSuccess = strings.mealOffRemovedMsg,
            )
          }
          if (managerUid.isNotEmpty() && managerUid != uid) {
            messRepo.notifyMembers(
              messId = messId,
              title = strings.mealOffNotifTitle,
              body = "$memberName $dateLabel $mealsLabel পুনরায় চালু করেছে।",
              type = NotificationTypes.MEAL_OFF,
              targetUserId = managerUid,
            )
          }
        },
        onFailure = { error ->
          val detail = error.localizedMessage ?: strings.genericActionError
          _uiState.update { it.copy(deletingMealOffId = null, messActionError = detail) }
        },
      )
    }
  }

  fun togglePermanentMealOff(
    slotKey: String,
    turnOff: Boolean,
    strings: AppStrings,
  ) {
    val state = _uiState.value
    val messRepo = messRepository ?: return
    val messId = state.activeMessId.trim()
    val uid = state.currentMemberId.trim()
    if (messId.isEmpty() || uid.isEmpty() || state.updatingPermanentMealOffSlot != null) return

    val currentMember = state.members.firstOrNull { it.id == uid } ?: return
    val currentSet = currentMember.permanentMealOff.map { it.trim().lowercase() }.toMutableSet()
    val cleanKey = slotKey.trim().lowercase()
    if (cleanKey !in com.example.model.MealOffSlots.ALL) return
    if (turnOff) {
      currentSet.add(cleanKey)
    } else {
      currentSet.remove(cleanKey)
    }
    val updatedList = MealOffHelper.normalizeSlots(currentSet)
    val managerUid = state.currentManager?.id?.trim().orEmpty()
    val memberName = state.realUserDisplayName().ifBlank { "সদস্য" }
    val mealLabel = MealOffHelper.slotLabelBn(cleanKey)

    viewModelScope.launch {
      _uiState.update { it.copy(updatingPermanentMealOffSlot = cleanKey, messActionError = null) }
      val result = messRepo.updatePermanentMealOff(messId, updatedList)
      result.fold(
        onSuccess = {
          _uiState.update { current ->
            val updatedMembers = current.members.map { m ->
              if (m.id == uid) m.copy(permanentMealOff = updatedList) else m
            }
            val mealRows = buildDailyMealRows(
              updatedMembers,
              current.mealRecords,
              current.selectedMealDateIso,
              current.mealOffEntries,
            )
            current.copy(
              members = updatedMembers,
              dailyMeals = mealRows,
              updatingPermanentMealOffSlot = null,
              messActionSuccess = strings.permanentMealOffUpdatedMsg,
            )
          }
          if (managerUid.isNotEmpty() && managerUid != uid) {
            val actionText = if (turnOff) "বন্ধ করেছে।" else "পুনরায় চালু করেছে।"
            messRepo.notifyMembers(
              messId = messId,
              title = strings.mealOffNotifTitle,
              body = "$memberName স্থায়ীভাবে $mealLabel $actionText",
              type = NotificationTypes.MEAL_OFF,
              targetUserId = managerUid,
            )
          }
        },
        onFailure = { error ->
          val detail = error.localizedMessage ?: strings.genericActionError
          _uiState.update { it.copy(updatingPermanentMealOffSlot = null, messActionError = detail) }
        },
      )
    }
  }

  fun saveBazarEntry(
    entryToEdit: BazarEntry?,
    buyerIds: List<String>,
    dateIso: String,
    items: String,
    amountText: String,
    note: String,
    receiptPhotoUri: Uri?,
    removeExistingPhoto: Boolean,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    if (state.isSavingBazar) return
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val targetMonth = dateIso.take(7)
    val originalMonth = entryToEdit?.date?.take(7).orEmpty()
    val blockedMonth = when {
      state.isMonthClosed(targetMonth) -> targetMonth
      originalMonth.isNotBlank() && state.isMonthClosed(originalMonth) -> originalMonth
      else -> null
    }
    if (blockedMonth != null) {
      _uiState.update { it.copy(messActionError = closedMonthMessage(blockedMonth, strings)) }
      return
    }
    val messId = state.activeMessId
    val messRepo = messRepository ?: return
    if (messId.isBlank()) return

    val cleanItems = items.trim()
    if (cleanItems.isEmpty()) {
      _uiState.update { it.copy(messActionError = strings.invalidBazarItemsError) }
      return
    }
    val amount = amountText.trim().toIntOrNull()
    if (amount == null || amount <= 0) {
      _uiState.update { it.copy(messActionError = strings.invalidAmountError) }
      return
    }
    if (dateIso.isBlank()) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }

    val cleanedBuyerIds = buyerIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    val resolvedBuyerIds = cleanedBuyerIds.ifEmpty {
      listOf(state.currentMemberId).filter { it.isNotBlank() }
    }
    if (resolvedBuyerIds.isEmpty()) {
      _uiState.update { it.copy(messActionError = strings.selectMemberError) }
      return
    }
    val resolvedBuyerNames = resolvedBuyerIds.map { memberDisplayName(it) }

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingBazar = true, messActionError = null) }
      val result = if (entryToEdit == null) {
        messRepo.createBazarEntry(
          messId = messId,
          buyerIds = resolvedBuyerIds,
          buyerNames = resolvedBuyerNames,
          dateIso = dateIso,
          items = cleanItems,
          amount = amount,
          note = note,
          receiptPhotoUri = receiptPhotoUri,
        )
      } else {
        messRepo.updateBazarEntry(
          messId = messId,
          entryId = entryToEdit.id,
          buyerIds = resolvedBuyerIds,
          buyerNames = resolvedBuyerNames,
          dateIso = dateIso,
          items = cleanItems,
          amount = amount,
          note = note,
          existingReceiptUrl = entryToEdit.receiptPhotoUrl,
          existingReceiptData = entryToEdit.receiptPhotoData,
          newReceiptPhotoUri = receiptPhotoUri,
          removeExistingPhoto = removeExistingPhoto,
        )
      }

      result.fold(
        onSuccess = { saveResult ->
          val msg = when {
            saveResult.photoUploadFailed -> strings.bazarAddedPhotoFailedMsg
            entryToEdit != null -> strings.bazarUpdatedMsg
            else -> strings.bazarAddedMsg
          }
          _uiState.update {
            it.copy(
              isSavingBazar = false,
              messActionSuccess = msg,
            )
          }
          val buyerNamesText = resolvedBuyerNames.joinToString(", ")
          val notifTitle = if (entryToEdit == null) {
            "বাজার যোগ করা হয়েছে — ${formatTaka(amount)}"
          } else {
            "বাজার এন্ট্রি আপডেট — ${formatTaka(amount)}"
          }
          fireNotification(
            messId = messId,
            title = notifTitle,
            body = "$cleanItems ($buyerNamesText)",
            type = NotificationTypes.BAZAR,
          )
          if (entryToEdit == null) {
            val amountBn = formatTaka(amount)
            resolvedBuyerIds.forEach { targetBuyerId ->
              fireNotification(
                messId = messId,
                title = "আজকের বাজার",
                body = "তুমি আজ এই বাজারটা করেছো — $amountBn ($cleanItems)",
                type = NotificationTypes.BAZAR,
                targetUserId = targetBuyerId,
              )
            }
          }
          onSuccess()
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.genericActionError
          }
          _uiState.update { it.copy(isSavingBazar = false, messActionError = msg) }
        },
      )
    }
  }

  fun deleteBazarEntry(
    entry: BazarEntry,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    if (state.deletingBazarId != null || state.isSavingBazar) return
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val entryMonth = entry.date.take(7)
    if (state.isMonthClosed(entryMonth)) {
      _uiState.update { it.copy(messActionError = closedMonthMessage(entryMonth, strings)) }
      return
    }
    val messRepo = messRepository ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(deletingBazarId = entry.id, messActionError = null) }
      val result = messRepo.deleteBazarEntry(entry.id)
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(
              deletingBazarId = null,
              messActionSuccess = strings.bazarDeletedMsg,
            )
          }
          val messId = state.activeMessId
          if (messId.isNotBlank()) {
            fireNotification(
              messId = messId,
              title = "বাজার এন্ট্রি মুছে ফেলা হয়েছে — ${formatTaka(entry.amount)}",
              body = entry.itemsBn.ifBlank { entry.itemsEn }.ifBlank { "বাজার এন্ট্রি" },
              type = NotificationTypes.BAZAR,
            )
          }
          onSuccess()
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.genericActionError
          }
          _uiState.update { it.copy(deletingBazarId = null, messActionError = msg) }
        },
      )
    }
  }

  fun addBazarEntry(buyerName: String, items: String, amount: Int) {
    if (amount <= 0 || items.isBlank()) return
    val stateSnapshot = _uiState.value
    val fallbackBuyer = stateSnapshot.realUserDisplayName().ifBlank {
      stateSnapshot.currentManager?.nameBn ?: ""
    }
    val cleanBuyer = buyerName.trim().ifEmpty { fallbackBuyer }
    val todayIso = formatIsoDateFromMillis(System.currentTimeMillis())
    val entry = BazarEntry(
      id = "b_${System.currentTimeMillis()}",
      dateTextBn = formatBengaliHandoverDate(todayIso),
      dateTextEn = todayIso,
      buyerNameBn = cleanBuyer,
      buyerNameEn = cleanBuyer,
      itemsBn = items.trim(),
      itemsEn = items.trim(),
      amount = amount,
      date = todayIso,
    )
    val newActivity = ActivityItem(
      id = "act_b_${System.currentTimeMillis()}",
      type = ActivityType.BAZAR,
      titleBn = "নতুন বাজার এন্ট্রি: ৳$amount",
      titleEn = "New bazar entry: ৳$amount",
      subtitleBn = items.trim(),
      subtitleEn = items.trim(),
      timeBn = "এইমাত্র",
      timeEn = "Just now",
    )
    _uiState.update { state ->
      state.copy(
        bazarEntries = listOf(entry) + state.bazarEntries,
        activities = listOf(newActivity) + state.activities,
      )
    }
  }

  fun saveExtraExpense(
    expenseToEdit: ExtraExpense?,
    title: String,
    amountText: String,
    dateIso: String,
    splitType: String,
    splitUserIds: List<String>,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    if (state.isSavingExtraExpense) return
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val targetMonth = dateIso.take(7)
    val originalMonth = expenseToEdit?.date?.take(7).orEmpty()
    val blockedMonth = when {
      state.isMonthClosed(targetMonth) -> targetMonth
      originalMonth.isNotBlank() && state.isMonthClosed(originalMonth) -> originalMonth
      else -> null
    }
    if (blockedMonth != null) {
      _uiState.update { it.copy(messActionError = closedMonthMessage(blockedMonth, strings)) }
      return
    }
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) {
      _uiState.update { it.copy(messActionError = strings.invalidExpenseTitleError) }
      return
    }
    val amount = amountText.trim().toIntOrNull()
    if (amount == null || amount <= 0) {
      _uiState.update { it.copy(messActionError = strings.invalidAmountError) }
      return
    }
    if (splitType == ExtraExpenseSplitTypes.CUSTOM && splitUserIds.isEmpty()) {
      _uiState.update { it.copy(messActionError = strings.selectSplitMembersError) }
      return
    }
    val messId = state.activeMessId
    val messRepo = messRepository ?: return
    if (messId.isBlank()) return

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingExtraExpense = true, messActionError = null) }
      val result = if (expenseToEdit == null) {
        messRepo.createExtraExpense(
          messId = messId,
          title = cleanTitle,
          amount = amount,
          dateIso = dateIso,
          splitType = splitType,
          splitUserIds = splitUserIds,
        ).map { Unit }
      } else {
        messRepo.updateExtraExpense(
          expenseId = expenseToEdit.id,
          title = cleanTitle,
          amount = amount,
          dateIso = dateIso,
          splitType = splitType,
          splitUserIds = splitUserIds,
        )
      }
      result.fold(
        onSuccess = {
          val msg = if (expenseToEdit == null) {
            strings.extraExpenseAddedMsg
          } else {
            strings.extraExpenseUpdatedMsg
          }
          _uiState.update {
            it.copy(
              isSavingExtraExpense = false,
              messActionSuccess = msg,
            )
          }
          val notifTitle = if (expenseToEdit == null) {
            "অন্যান্য খরচ যোগ হয়েছে — ${formatTaka(amount)}"
          } else {
            "অন্যান্য খরচ আপডেট — ${formatTaka(amount)}"
          }
          fireNotification(
            messId = messId,
            title = notifTitle,
            body = cleanTitle,
            type = NotificationTypes.EXPENSE,
          )
          onSuccess()
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.genericActionError
          }
          _uiState.update { it.copy(isSavingExtraExpense = false, messActionError = msg) }
        },
      )
    }
  }

  fun deleteExtraExpense(
    expense: ExtraExpense,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    if (state.deletingExtraExpenseId != null || state.isSavingExtraExpense) return
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val entryMonth = expense.date.take(7)
    if (state.isMonthClosed(entryMonth)) {
      _uiState.update { it.copy(messActionError = closedMonthMessage(entryMonth, strings)) }
      return
    }
    val messRepo = messRepository ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(deletingExtraExpenseId = expense.id, messActionError = null) }
      val result = messRepo.deleteExtraExpense(expense.id)
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(
              deletingExtraExpenseId = null,
              messActionSuccess = strings.extraExpenseDeletedMsg,
            )
          }
          val messId = state.activeMessId
          if (messId.isNotBlank()) {
            fireNotification(
              messId = messId,
              title = "অন্যান্য খরচ মুছে ফেলা হয়েছে — ${formatTaka(expense.amount)}",
              body = expense.title,
              type = NotificationTypes.EXPENSE,
            )
          }
          onSuccess()
        },
        onFailure = { error ->
          val msg = if (MessRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.genericActionError
          }
          _uiState.update { it.copy(deletingExtraExpenseId = null, messActionError = msg) }
        },
      )
    }
  }

  fun updateMinimumMeal(
    minimumMealText: String,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    if (state.isSavingMinimumMeal) return
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val parsed = parseLocalizedInt(minimumMealText)
    if (parsed == null || parsed < 0 || parsed > 500) {
      _uiState.update { it.copy(messActionError = strings.invalidMinimumMealError) }
      return
    }
    val messId = state.activeMessId
    val messRepo = messRepository ?: return
    if (messId.isBlank()) return

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingMinimumMeal = true, messActionError = null) }
      val result = messRepo.updateMinimumMeal(messId, parsed)
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(
              isSavingMinimumMeal = false,
              minimumMeal = parsed,
              messActionSuccess = strings.minimumMealUpdatedMsg,
            )
          }
          fireNotification(
            messId = messId,
            title = "সর্বনিম্ন মিল আপডেট হয়েছে",
            body = "নতুন সর্বনিম্ন মিল: $parsed",
            type = NotificationTypes.SETTINGS,
          )
          onSuccess()
        },
        onFailure = { error ->
          val msg = formatSettlementErrorMessage(error, strings)
          _uiState.update { it.copy(isSavingMinimumMeal = false, messActionError = msg) }
        },
      )
    }
  }

  fun saveMessRules(
    rulesText: String,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    val messRepo = messRepository ?: return
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val messId = state.activeMessId.trim()
    if (messId.isEmpty() || state.isSavingMessRules) return
    val cleanRules = rulesText.trim().take(2000)

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingMessRules = true, messActionError = null) }
      val result = messRepo.updateMessRules(messId, state.minimumMeal, cleanRules)
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(
              messRules = cleanRules,
              isSavingMessRules = false,
              messActionSuccess = if (strings.isBn) "মেসের নিয়মাবলি সংরক্ষিত হয়েছে।" else "Mess rules saved.",
            )
          }
          onSuccess()
        },
        onFailure = { error ->
          val msg = formatSettlementErrorMessage(error, strings)
          _uiState.update { it.copy(isSavingMessRules = false, messActionError = msg) }
        },
      )
    }
  }

  fun saveMealOffCutoffs(
    breakfastCutoff: String,
    lunchCutoff: String,
    dinnerCutoff: String,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    val messRepo = messRepository ?: return
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val messId = state.activeMessId.trim()
    if (messId.isEmpty() || state.isSavingMealOffCutoffs) return
    val bf = breakfastCutoff.trim()
    val ln = lunchCutoff.trim()
    val dn = dinnerCutoff.trim()
    if (!MealOffCutoffHelper.isValidTime(bf) || !MealOffCutoffHelper.isValidTime(ln) || !MealOffCutoffHelper.isValidTime(dn)) {
      _uiState.update {
        it.copy(
          messActionError = if (strings.isBn) {
            "সঠিক সময় লিখুন (যেমন 07:30, 11:00, 18:00) অথবা খালি রাখুন।"
          } else {
            "Enter valid HH:mm time (e.g. 07:30) or leave blank."
          },
        )
      }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isSavingMealOffCutoffs = true, messActionError = null) }
      val result = messRepo.updateMealOffCutoffs(messId, state.minimumMeal, bf, ln, dn)
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(
              breakfastCutoff = bf,
              lunchCutoff = ln,
              dinnerCutoff = dn,
              isSavingMealOffCutoffs = false,
              messActionSuccess = if (strings.isBn) "মিল অফের সময়সীমা সংরক্ষিত হয়েছে।" else "Meal-off cutoff times saved.",
            )
          }
          onSuccess()
        },
        onFailure = { error ->
          val msg = formatSettlementErrorMessage(error, strings)
          _uiState.update { it.copy(isSavingMealOffCutoffs = false, messActionError = msg) }
        },
      )
    }
  }

  fun toggleNoticePinned(notice: NoticeItem, strings: AppStrings) {
    val state = _uiState.value
    val messRepo = messRepository ?: return
    if (state.currentUserRole != UserRole.MANAGER || state.togglingNoticePinId != null) return
    val nextPinned = !notice.isPinned

    viewModelScope.launch {
      _uiState.update { it.copy(togglingNoticePinId = notice.id, messActionError = null) }
      val result = messRepo.toggleNoticePinned(notice.id, nextPinned)
      result.fold(
        onSuccess = {
          _uiState.update { current ->
            val updated = current.notices
              .map { item -> if (item.id == notice.id) item.copy(isPinned = nextPinned) else item }
              .sortedWith(compareByDescending<NoticeItem> { it.isPinned }.thenByDescending { it.createdAtMillis })
            current.copy(
              notices = updated,
              togglingNoticePinId = null,
              messActionSuccess = when {
                nextPinned && strings.isBn -> "নোটিশটি পিন করা হয়েছে।"
                nextPinned -> "Notice pinned."
                strings.isBn -> "নোটিশের পিন সরানো হয়েছে।"
                else -> "Notice unpinned."
              },
            )
          }
        },
        onFailure = { error ->
          val msg = formatSettlementErrorMessage(error, strings)
          _uiState.update { it.copy(togglingNoticePinId = null, messActionError = msg) }
        },
      )
    }
  }

  fun saveBazarDuty(
    dateIso: String,
    assignedUserIds: List<String>,
    note: String,
    strings: AppStrings,
    onSuccess: () -> Unit = {},
  ) {
    val state = _uiState.value
    val messRepo = messRepository ?: return
    if (state.currentUserRole != UserRole.MANAGER) {
      _uiState.update { it.copy(messActionError = strings.genericActionError) }
      return
    }
    val messId = state.activeMessId.trim()
    val cleanDate = dateIso.trim()
    val cleanUsers = assignedUserIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(5)
    if (messId.isEmpty() || cleanDate.isEmpty() || cleanUsers.isEmpty() || state.isSavingBazarDuty) {
      _uiState.update {
        it.copy(
          messActionError = if (strings.isBn) "তারিখ ও অন্তত একজন সদস্য নির্বাচন করুন।" else "Select a date and at least one member.",
        )
      }
      return
    }

    val dateLabel = formatBengaliHandoverDate(cleanDate)
    viewModelScope.launch {
      _uiState.update { it.copy(isSavingBazarDuty = true, messActionError = null) }
      val result = messRepo.saveBazarDuty(messId, cleanDate, cleanUsers, note)
      result.fold(
        onSuccess = { dutyId ->
          val newDuty = BazarDutyEntry(
            id = dutyId,
            messId = messId,
            date = cleanDate,
            assignedUserIds = cleanUsers,
            note = note.trim().take(200),
            createdBy = state.currentMemberId,
            createdAtMillis = System.currentTimeMillis(),
          )
          _uiState.update { current ->
            val updated = (current.bazarDuties.filterNot { it.id == dutyId } + newDuty).sortedBy { it.date }
            current.copy(
              bazarDuties = updated,
              isSavingBazarDuty = false,
              messActionSuccess = if (strings.isBn) "বাজারের পালা সংরক্ষিত হয়েছে।" else "Bazar duty saved.",
            )
          }
          cleanUsers.forEach { targetId ->
            if (targetId != state.currentMemberId) {
              fireNotification(
                messId = messId,
                title = if (strings.isBn) "বাজারের পালার রিমাইন্ডার" else "Bazar Duty Reminder",
                body = if (strings.isBn) {
                  "$dateLabel তারিখে আপনার বাজারের পালা নির্ধারণ করা হয়েছে।"
                } else {
                  "You are assigned bazar duty for $dateLabel."
                },
                type = NotificationTypes.BAZAR,
                targetUserId = targetId,
              )
            }
          }
          onSuccess()
        },
        onFailure = { error ->
          val msg = formatSettlementErrorMessage(error, strings)
          _uiState.update { it.copy(isSavingBazarDuty = false, messActionError = msg) }
        },
      )
    }
  }

  fun deleteBazarDuty(dutyId: String, strings: AppStrings) {
    val state = _uiState.value
    val messRepo = messRepository ?: return
    if (state.currentUserRole != UserRole.MANAGER || state.deletingBazarDutyId != null) return

    viewModelScope.launch {
      _uiState.update { it.copy(deletingBazarDutyId = dutyId, messActionError = null) }
      val result = messRepo.deleteBazarDuty(dutyId)
      result.fold(
        onSuccess = {
          _uiState.update { current ->
            current.copy(
              bazarDuties = current.bazarDuties.filterNot { it.id == dutyId },
              deletingBazarDutyId = null,
              messActionSuccess = if (strings.isBn) "বাজারের পালা মুছে ফেলা হয়েছে।" else "Bazar duty removed.",
            )
          }
        },
        onFailure = { error ->
          val msg = formatSettlementErrorMessage(error, strings)
          _uiState.update { it.copy(deletingBazarDutyId = null, messActionError = msg) }
        },
      )
    }
  }

  fun sendMemberDueReminder(memberId: String, dueAmount: Int, strings: AppStrings) {
    val state = _uiState.value
    if (state.currentUserRole != UserRole.MANAGER) return
    val messId = state.activeMessId.trim()
    val cleanMemberId = memberId.trim()
    if (messId.isEmpty() || cleanMemberId.isEmpty() || dueAmount <= 0 || state.sendingMemberReminderId != null) return
    val amountText = formatTaka(dueAmount)

    viewModelScope.launch {
      _uiState.update { it.copy(sendingMemberReminderId = cleanMemberId, messActionError = null) }
      fireNotification(
        messId = messId,
        title = strings.dueReminderTitle,
        body = if (strings.isBn) {
          "আপনার $amountText বকেয়া রয়েছে। অনুগ্রহ করে সময়মতো জমা দিন।"
        } else {
          "You have a due of $amountText. Please deposit at your earliest convenience."
        },
        type = NotificationTypes.SETTLEMENT,
        targetUserId = cleanMemberId,
      )
      _uiState.update {
        it.copy(
          sendingMemberReminderId = null,
          messActionSuccess = strings.dueReminderSentMsg,
        )
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    stopObservers()
  }
}

sealed interface ProfileValidationResult {
  data class Valid(val name: String, val phone: String) : ProfileValidationResult
  data class Error(val message: String) : ProfileValidationResult
}

fun validateAndNormalizeProfileInput(
  rawName: String,
  rawPhone: String,
  strings: AppStrings,
): ProfileValidationResult {
  val cleanName = rawName.trim().take(100)
  if (cleanName.isEmpty()) {
    return ProfileValidationResult.Error(strings.emptyProfileNameError)
  }
  val cleanPhone = bengaliToAsciiDigits(rawPhone).trim()
  if (cleanPhone.isNotEmpty() && !cleanPhone.matches(Regex("^01[0-9]{9}$"))) {
    return ProfileValidationResult.Error(strings.invalidBdPhoneError)
  }
  return ProfileValidationResult.Valid(name = cleanName, phone = cleanPhone)
}

fun canShowKickMemberButton(
  viewerIsManager: Boolean,
  viewerUserId: String,
  targetUserId: String,
  targetIsManager: Boolean,
): Boolean {
  val cleanViewer = viewerUserId.trim()
  val cleanTarget = targetUserId.trim()
  return viewerIsManager &&
    cleanTarget.isNotEmpty() &&
    !targetIsManager &&
    cleanTarget != cleanViewer
}
