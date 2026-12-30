package com.example

import com.example.data.AlreadyInMessException
import com.example.data.DuplicatePendingRequestException
import com.example.data.InvalidInviteCodeException
import com.example.data.MessRepository
import com.example.data.NotSignedInException
import com.example.data.resolvePhotoSource
import com.example.data.shortHttpsUrlOrEmpty
import com.example.data.toCoilImageModel
import com.example.model.AppLanguage
import com.example.model.AppUpdateConfig
import com.example.model.AppUpdateEvaluator
import com.example.model.BazarEntry
import com.example.model.BazarItemHelper
import com.example.model.BazarMemberSummaryCalculator
import com.example.model.DailyMealRow
import com.example.model.DepositEntry
import com.example.model.DepositLedgerCalculator
import com.example.model.DepositMethods
import com.example.model.DepositTypes
import com.example.model.ExtraExpense
import com.example.model.ExtraExpenseSplitTypes
import com.example.model.MealCalculator
import com.example.model.MealOffEntry
import com.example.model.MealOffHelper
import com.example.model.MealOffReason
import com.example.model.MealOffSlots
import com.example.model.MealRecord
import com.example.model.MealSlot
import com.example.model.MemberFullProfile
import com.example.model.MemberProfileUiState
import com.example.model.MessMember
import com.example.model.PendingJoinRequest
import com.example.features.reports.buildMonthlyReportShareText
import com.example.features.reports.formatReportMemberResultShort
import com.example.features.wallet.buildReceiptShareText
import com.example.features.wallet.buildStatementShareText
import com.example.features.wallet.formatSettlementResultHeadline
import com.example.model.MonthlyCalculationCalculator
import com.example.model.MonthlyCalculationSummary
import com.example.model.MonthlyReport
import com.example.model.MonthlyReportBuilder
import com.example.model.MonthlyReportMealResolver
import com.example.model.MonthlyReportMember
import com.example.model.NoticeItem
import com.example.model.NotificationItem
import com.example.model.NotificationLogic
import com.example.model.NotificationTypes
import com.example.model.OwnAccountCalculator
import com.example.model.RealMessInfo
import com.example.model.SettlementCalculator
import com.example.model.SettlementEntry
import com.example.model.SettlementMemberDraft
import com.example.model.SettlementStatuses
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.strings.amountToEnglishWords
import com.example.ui.strings.bengaliToAsciiDigits
import com.example.ui.strings.formatBengaliDate
import com.example.ui.strings.formatBengaliDayMonth
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatBengaliMealCount
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatMealRate
import com.example.ui.strings.formatTakaExact
import com.example.ui.strings.isFutureIsoDate
import com.example.ui.strings.isoDateToUtcMillis
import com.example.ui.strings.parseLocalizedInt
import com.example.ui.strings.shiftIsoDate
import com.example.ui.strings.stringsFor
import com.example.ui.strings.toBengaliDigits
import com.example.ui.strings.utcMillisToIsoDate
import com.example.viewmodel.MessUiState
import com.example.viewmodel.MessViewModel
import com.example.viewmodel.ProfileValidationResult
import com.example.viewmodel.canShowKickMemberButton
import com.example.viewmodel.validateAndNormalizeProfileInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MessViewModelTest {

  @Test
  fun initialStateStartsWithNoMessAndEmptyData() {
    val vm = MessViewModel()
    val state = vm.uiState.value

    assertFalse(state.hasMess)
    assertFalse(state.isCheckingMess)
    assertTrue(state.members.isEmpty())
    assertTrue(state.bazarEntries.isEmpty())
    assertTrue(state.dailyMeals.isEmpty())
    assertTrue(state.notices.isEmpty())
    assertTrue(state.pendingRequests.isEmpty())
    assertNull(state.currentMember)
    assertNull(state.currentManager)
  }

  @Test
  fun setUserProfileBeforeMessKeepsMessEmpty() {
    val vm = MessViewModel()
    vm.setUserProfile(
      UserProfile(
        uid = "u123",
        name = "তারেক রহমান",
        phone = "01799001122",
        email = "tarek@example.com",
      )
    )

    assertFalse(vm.uiState.value.hasMess)
    assertTrue(vm.uiState.value.members.isEmpty())
    assertEquals("তারেক রহমান", vm.uiState.value.realUserDisplayName())
  }

  @Test
  fun createMessEmptyFieldsSetsValidationError() {
    val vm = MessViewModel()
    val strings = stringsFor(AppLanguage.BN)

    vm.createMess("   ", "মিরপুর ১০", strings)
    assertEquals(strings.emptyMessNameError, vm.uiState.value.messActionError)

    vm.createMess("আনন্দ নিবাস", "", strings)
    assertEquals(strings.emptyMessAreaError, vm.uiState.value.messActionError)
  }

  @Test
  fun submitJoinRequestInvalidCodeSetsBengaliError() {
    val vm = MessViewModel()
    val strings = stringsFor(AppLanguage.BN)

    vm.submitJoinRequest("123", strings)
    assertEquals(strings.invalidInviteCodeError, vm.uiState.value.messActionError)

    vm.submitJoinRequest("BAD-CODE", strings)
    assertEquals(strings.invalidInviteCodeError, vm.uiState.value.messActionError)
  }

  @Test
  fun resetMessStateClearsProfileAndMessStateOnLogout() {
    val vm = MessViewModel()
    vm.setUserProfile(
      UserProfile(
        uid = "u123",
        name = "রাইয়ান করিম",
        phone = "01811223344",
        email = "raiyan@example.com",
      )
    )
    vm.addBazarEntry("রাইয়ান", "চাল, ডাল", 450)
    assertEquals(1, vm.uiState.value.bazarEntries.size)

    vm.resetMessState()
    val cleared = vm.uiState.value
    assertFalse(cleared.hasMess)
    assertTrue(cleared.members.isEmpty())
    assertTrue(cleared.bazarEntries.isEmpty())
    assertNull(cleared.userProfile)
    assertEquals("", cleared.messNameBn)
    assertEquals("", cleared.invitationCode)
  }

  @Test
  fun realMemberAndManagerComputedCorrectly() {
    val members = listOf(
      MessMember(
        id = "u_mgr",
        nameBn = "ম্যানেজার",
        nameEn = "Manager",
        initials = "ম",
        roomNumber = "",
        phone = "01711000001",
        isManager = true,
        totalMeals = 0.0,
        totalDeposit = 0,
        mealBill = 0,
        otherCost = 0,
      ),
      MessMember(
        id = "u_mem",
        nameBn = "সদস্য",
        nameEn = "Member",
        initials = "স",
        roomNumber = "",
        phone = "01711000002",
        isManager = false,
        totalMeals = 0.0,
        totalDeposit = 0,
        mealBill = 0,
        otherCost = 0,
      ),
    )

    val row = DailyMealRow(memberId = "u_mem", breakfast = 0.5, lunch = 1.0, dinner = 1.0)
    assertEquals(2.5, row.total, 0.001)
    assertEquals(UserRole.MANAGER, if (members.first().isManager) UserRole.MANAGER else UserRole.MEMBER)
    assertEquals(MealSlot.LUNCH.name, "LUNCH")
  }

  @Test
  fun formatBengaliDateFormatsMonthsAndDigitsProperly() {
    val cal = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 5, 10, 0, 0)
    }
    assertEquals("৫ ডিসেম্বর ২০২৬", formatBengaliDate(cal.timeInMillis))
    assertEquals("", formatBengaliDate(null))
  }

  @Test
  fun nonManagerCannotOpenMemberProfile() {
    val vm = MessViewModel()
    val strings = stringsFor(AppLanguage.BN)
    vm.openMemberProfile("u_mem", strings)
    assertTrue(vm.memberProfileState.value is MemberProfileUiState.Error)
  }

  @Test
  fun depositLedgerCalculatorComputesBalanceDepositsDeductionsAndReversals() {
    val entries = listOf(
      DepositEntry(
        id = "d1",
        messId = "m1",
        userId = "u1",
        amount = 1500,
        method = DepositMethods.CASH,
        type = DepositTypes.DEPOSIT,
      ),
      DepositEntry(
        id = "d2",
        messId = "m1",
        userId = "u1",
        amount = 500,
        method = DepositMethods.BKASH,
        type = DepositTypes.DEPOSIT,
      ),
      DepositEntry(
        id = "d3",
        messId = "m1",
        userId = "u1",
        amount = 700,
        type = DepositTypes.DEDUCTION,
      ),
      DepositEntry(
        id = "r1",
        messId = "m1",
        userId = "u1",
        amount = 500,
        type = DepositTypes.REVERSAL,
        relatedDepositId = "d2",
      ),
      DepositEntry(
        id = "d4",
        messId = "m1",
        userId = "u2",
        amount = 200,
        type = DepositTypes.DEPOSIT,
      ),
      DepositEntry(
        id = "d5",
        messId = "m1",
        userId = "u2",
        amount = 600,
        type = DepositTypes.DEDUCTION,
      ),
      DepositEntry(
        id = "r2",
        messId = "m1",
        userId = "u2",
        amount = 600,
        type = DepositTypes.REVERSAL,
        relatedDepositId = "d5",
      ),
    )

    // u1: +1500 +500 -700 -500 = +800
    assertEquals(800, DepositLedgerCalculator.memberWalletBalance("u1", entries))
    // u1 active deposits exclude reversed d2 -> 1500
    assertEquals(1500, DepositLedgerCalculator.memberTotalDeposits("u1", entries))

    // u2: +200 -600 +600 = +200
    assertEquals(200, DepositLedgerCalculator.memberWalletBalance("u2", entries))
    assertEquals(200, DepositLedgerCalculator.memberTotalDeposits("u2", entries))

    // Mess total deposits = 1500 + 200 = 1700
    assertEquals(1700, DepositLedgerCalculator.messTotalDeposits(entries))
    assertEquals(setOf("d2", "d5"), DepositLedgerCalculator.reversedEntryIds(entries))
  }

  @Test
  fun depositLedgerCalculatorSupportsNegativeBalance() {
    val entries = listOf(
      DepositEntry(id = "d1", messId = "m1", userId = "u1", amount = 300, type = DepositTypes.DEPOSIT),
      DepositEntry(id = "d2", messId = "m1", userId = "u1", amount = 850, type = DepositTypes.DEDUCTION),
    )
    assertEquals(-550, DepositLedgerCalculator.memberWalletBalance("u1", entries))
  }

  @Test
  fun amountToEnglishWordsFormatsExpectedReceiptPhrases() {
    assertEquals("Taka Zero Only", amountToEnglishWords(0))
    assertEquals("Taka One Thousand Five Hundred Only", amountToEnglishWords(1500))
    assertEquals("Taka One Lakh Five Thousand Only", amountToEnglishWords(105000))
  }

  @Test
  fun nonManagerCannotRecordDepositOrDeduction() {
    val vm = MessViewModel()
    val strings = stringsFor(AppLanguage.BN)

    vm.recordDeposit("u_mem", "1000", DepositMethods.CASH, "", strings)
    assertEquals(strings.genericActionError, vm.uiState.value.messActionError)

    vm.clearMessages()
    vm.recordDeduction("u_mem", "200", "penalty", strings)
    assertEquals(strings.genericActionError, vm.uiState.value.messActionError)
  }

  @Test
  fun settlementAndClearEntriesZeroBothPositiveAndNegativeBalances() {
    // Member u_pos: deposited 2000, bill 1700 -> +300 refund -> clear(-300) -> 0
    val uPosBeforeClear = listOf(
      DepositEntry(id = "d1", messId = "m1", userId = "u_pos", amount = 2000, type = DepositTypes.DEPOSIT, createdAtMillis = 1000L),
      DepositEntry(id = "s1", messId = "m1", userId = "u_pos", amount = 1700, type = DepositTypes.SETTLEMENT, createdAtMillis = 2000L),
    )
    val posBalanceAfterSettlement = DepositLedgerCalculator.memberWalletBalance("u_pos", uPosBeforeClear)
    assertEquals(300, posBalanceAfterSettlement)
    val posClearAmount = SettlementCalculator.clearAmountForBalance(posBalanceAfterSettlement)
    assertEquals(-300, posClearAmount)
    val uPosAfterClear = uPosBeforeClear + DepositEntry(
      id = "c1",
      messId = "m1",
      userId = "u_pos",
      amount = posClearAmount,
      type = DepositTypes.SETTLEMENT_CLEAR,
      createdAtMillis = 3000L,
    )
    assertEquals(0, DepositLedgerCalculator.memberWalletBalance("u_pos", uPosAfterClear))

    // Member u_neg: deposited 1000, deducted 100, bill 1350 -> -450 due -> clear(+450) -> 0
    val uNegBeforeClear = listOf(
      DepositEntry(id = "d2", messId = "m1", userId = "u_neg", amount = 1000, type = DepositTypes.DEPOSIT, createdAtMillis = 1000L),
      DepositEntry(id = "ded2", messId = "m1", userId = "u_neg", amount = 100, type = DepositTypes.DEDUCTION, createdAtMillis = 1500L),
      DepositEntry(id = "s2", messId = "m1", userId = "u_neg", amount = 1350, type = DepositTypes.SETTLEMENT, createdAtMillis = 2000L),
    )
    val negBalanceAfterSettlement = DepositLedgerCalculator.memberWalletBalance("u_neg", uNegBeforeClear)
    assertEquals(-450, negBalanceAfterSettlement)
    val negClearAmount = SettlementCalculator.clearAmountForBalance(negBalanceAfterSettlement)
    assertEquals(450, negClearAmount)
    val uNegAfterClear = uNegBeforeClear + DepositEntry(
      id = "c2",
      messId = "m1",
      userId = "u_neg",
      amount = negClearAmount,
      type = DepositTypes.SETTLEMENT_CLEAR,
      createdAtMillis = 3000L,
    )
    assertEquals(0, DepositLedgerCalculator.memberWalletBalance("u_neg", uNegAfterClear))

    // Subsequent deposits after settlement_clear count only current cycle deposits/deductions
    val nextCycleEntries = uPosAfterClear + listOf(
      DepositEntry(id = "d3", messId = "m1", userId = "u_pos", amount = 1200, type = DepositTypes.DEPOSIT, createdAtMillis = 4000L),
      DepositEntry(id = "ded3", messId = "m1", userId = "u_pos", amount = 150, type = DepositTypes.DEDUCTION, createdAtMillis = 5000L),
    )
    val (cycleDeposits, cycleDeductions) =
      DepositLedgerCalculator.memberCurrentCycleDepositsAndDeductions("u_pos", nextCycleEntries)
    assertEquals(1200, cycleDeposits)
    assertEquals(150, cycleDeductions)
    assertEquals(1050, DepositLedgerCalculator.memberWalletBalance("u_pos", nextCycleEntries))
  }

  @Test
  fun settlementCalculatorSummarizesBillsReceivablesAndPayables() {
    val drafts = listOf(
      SettlementMemberDraft(
        userId = "u1",
        memberName = "A",
        totalDeposits = 2000,
        deductionsTotal = 0,
        balanceBefore = 2000,
        billAmount = 1650,
      ),
      SettlementMemberDraft(
        userId = "u2",
        memberName = "B",
        totalDeposits = 1000,
        deductionsTotal = 0,
        balanceBefore = 1000,
        billAmount = 1450,
      ),
      SettlementMemberDraft(
        userId = "u3",
        memberName = "C",
        totalDeposits = 1500,
        deductionsTotal = 0,
        balanceBefore = 1500,
        billAmount = 1500,
      ),
    )

    assertEquals(4600, SettlementCalculator.totalBill(drafts))
    assertEquals(350, SettlementCalculator.totalReceivable(drafts))
    assertEquals(450, SettlementCalculator.totalPayable(drafts))
  }

  @Test
  fun bengaliMonthAndHandoverDateFormattingMatchesExpectedText() {
    assertEquals("ডিসেম্বর ২০২৬", formatBengaliMonthYear("2026-12"))
    assertEquals("৩১ ডিসেম্বর ২০২৬", formatBengaliHandoverDate("2026-12-31"))
  }

  @Test
  fun nonManagerCannotSubmitOrCompleteSettlement() {
    val vm = MessViewModel()
    val strings = stringsFor(AppLanguage.BN)

    vm.submitMonthlySettlement(
      handoverDate = "2026-12-31",
      billInputs = mapOf("u1" to "1500"),
      mealInputs = emptyMap(),
      strings = strings,
    )
    assertTrue(vm.uiState.value.messActionError?.contains("ম্যানেজার") == true)
    assertTrue(vm.uiState.value.messActionError != strings.genericActionError)

    vm.clearMessages()
    vm.completeMemberSettlement(
      settlement = com.example.model.SettlementEntry(id = "m1_2026-12_u1", userId = "u1"),
      strings = strings,
    )
    // With default currentUserRole = MEMBER, action must be ignored safely
    assertNull(vm.uiState.value.completingSettlementId)
  }

  @Test
  fun mealCalculatorStepsRegularAndGuestMealsAndTotalsByDateAndMonth() {
    assertEquals(0.5, MealCalculator.stepRegular(0.0, 1), 0.001)
    assertEquals(1.0, MealCalculator.stepRegular(0.5, 1), 0.001)
    assertEquals(2.0, MealCalculator.stepRegular(1.5, 1), 0.001)
    assertEquals(2.0, MealCalculator.stepRegular(2.0, 1), 0.001)
    assertEquals(0.0, MealCalculator.stepRegular(0.0, -1), 0.001)

    assertEquals(0.5, MealCalculator.stepGuest(0.0, 1), 0.001)
    assertEquals(2.5, MealCalculator.stepGuest(2.0, 1), 0.001)
    assertEquals(0.0, MealCalculator.stepGuest(0.0, -1), 0.001)

    val records = listOf(
      MealRecord(id = "m_2026-12-07_u1", messId = "m", userId = "u1", date = "2026-12-07", breakfast = 0.5, lunch = 1.0, dinner = 1.0, guest = 1.0),
      MealRecord(id = "m_2026-12-07_u2", messId = "m", userId = "u2", date = "2026-12-07", breakfast = 1.0, lunch = 1.0, dinner = 0.5, guest = 0.0),
      MealRecord(id = "m_2026-12-06_u1", messId = "m", userId = "u1", date = "2026-12-06", breakfast = 1.0, lunch = 1.0, dinner = 1.0, guest = 0.0),
      MealRecord(id = "m_2026-11-30_u1", messId = "m", userId = "u1", date = "2026-11-30", breakfast = 1.0, lunch = 1.0, dinner = 1.0, guest = 0.0),
    )

    assertEquals(6.0, MealCalculator.totalForDate(records, "2026-12-07"), 0.001)
    assertEquals(3.0, MealCalculator.totalForDate(records, "2026-12-06"), 0.001)

    val decTotals = MealCalculator.memberMonthlyTotals(records, "2026-12")
    assertEquals(6.5, decTotals["u1"] ?: 0.0, 0.001)
    assertEquals(2.5, decTotals["u2"] ?: 0.0, 0.001)
    assertEquals(9.0, MealCalculator.grandTotalForMonth(records, "2026-12"), 0.001)
  }

  @Test
  fun shiftIsoDateAndBengaliMealFormattingWorkCorrectly() {
    assertEquals("2026-12-06", shiftIsoDate("2026-12-07", -1))
    assertEquals("2026-12-08", shiftIsoDate("2026-12-07", 1))
    assertEquals("2026-11-30", shiftIsoDate("2026-12-01", -1))
    assertEquals("2027-01-01", shiftIsoDate("2026-12-31", 1))

    assertEquals("২", formatBengaliMealCount(2.0))
    assertEquals("১.৫", formatBengaliMealCount(1.5))
    assertEquals("০", formatBengaliMealCount(0.0))
  }

  @Test
  fun uiStateTotalsUseTodayForMealsAndCurrentMonthForBazar() {
    val vm = MessViewModel()
    val today = vm.uiState.value.todayDateIso
    val yesterday = shiftIsoDate(today, -1)
    val monthId = today.take(7)
    val prevMonthDate = "2025-01-15"

    val state = MessUiState(
      currentMonthId = monthId,
      selectedMealDateIso = yesterday,
      mealRecords = listOf(
        MealRecord(id = "r1", messId = "m1", userId = "u1", date = today, breakfast = 1.0, lunch = 1.0, dinner = 1.0, guest = 0.5),
        MealRecord(id = "r2", messId = "m1", userId = "u1", date = yesterday, breakfast = 0.5, lunch = 0.5, dinner = 0.5, guest = 0.0),
      ),
      dailyMeals = listOf(DailyMealRow("u1", 0.5, 0.5, 0.5, 0.0)),
      bazarEntries = listOf(
        BazarEntry(id = "b1", dateTextBn = "", dateTextEn = today, buyerNameBn = "A", buyerNameEn = "A", itemsBn = "Rice", itemsEn = "Rice", amount = 1200, date = today),
        BazarEntry(id = "b2", dateTextBn = "", dateTextEn = prevMonthDate, buyerNameBn = "A", buyerNameEn = "A", itemsBn = "Old", itemsEn = "Old", amount = 5000, date = prevMonthDate),
      ),
    )

    assertEquals(3.5, state.totalTodaysMeals, 0.001)
    assertEquals(1200, state.totalBazarAmount)
    assertEquals(1, state.currentMonthBazarEntries.size)
    assertEquals(5.0, state.totalMonthlyMeals, 0.001)
  }

  @Test
  fun shiftDateUpdatesSelectedIsoDateWithoutAffectingTodayMeals() {
    val vm = MessViewModel()
    val today = vm.uiState.value.todayDateIso
    vm.shiftDate(-1)
    assertEquals(shiftIsoDate(today, -1), vm.uiState.value.selectedMealDateIso)
    vm.shiftDate(1)
    assertEquals(today, vm.uiState.value.selectedMealDateIso)
  }

  @Test
  fun monthlyCalculationAppliesMinimumMealEqualAndCustomSplitsAndExcludesPreviousMonth() {
    val m1 = MessMember(id = "u1", nameBn = "A", nameEn = "A", initials = "A", roomNumber = "", phone = "", totalMeals = 0.0, totalDeposit = 0, mealBill = 0, otherCost = 0, isManager = true)
    val m2 = MessMember(id = "u2", nameBn = "B", nameEn = "B", initials = "B", roomNumber = "", phone = "", totalMeals = 0.0, totalDeposit = 0, mealBill = 0, otherCost = 0, isManager = false)
    val m3 = MessMember(id = "u3", nameBn = "C", nameEn = "C", initials = "C", roomNumber = "", phone = "", totalMeals = 0.0, totalDeposit = 0, mealBill = 0, otherCost = 0, isManager = false)

    val records = listOf(
      MealRecord(id = "r1", messId = "m", userId = "u1", date = "2026-12-01", breakfast = 2.0, lunch = 2.0, dinner = 2.0, guest = 14.0), // 20 < 30 min -> 30
      MealRecord(id = "r2", messId = "m", userId = "u2", date = "2026-12-01", breakfast = 2.0, lunch = 2.0, dinner = 2.0, guest = 34.0), // 40 >= 30 -> 40
      MealRecord(id = "r3", messId = "m", userId = "u3", date = "2026-12-01", breakfast = 2.0, lunch = 2.0, dinner = 2.0, guest = 24.0), // 30 >= 30 -> 30
      MealRecord(id = "r_old", messId = "m", userId = "u1", date = "2026-11-30", breakfast = 2.0, lunch = 2.0, dinner = 2.0, guest = 4.0), // prev month excluded
    )
    val bazars = listOf(
      BazarEntry(id = "b1", dateTextBn = "", dateTextEn = "", buyerNameBn = "A", buyerNameEn = "A", itemsBn = "Food", itemsEn = "Food", amount = 7000, date = "2026-12-05"),
      BazarEntry(id = "b_old", dateTextBn = "", dateTextEn = "", buyerNameBn = "A", buyerNameEn = "A", itemsBn = "Old", itemsEn = "Old", amount = 5000, date = "2026-11-29"),
    )
    val extras = listOf(
      ExtraExpense(id = "e1", messId = "m", title = "খালার বেতন", amount = 3000, date = "2026-12-02", splitType = ExtraExpenseSplitTypes.EQUAL, splitUserIds = emptyList()), // 1000 each
      ExtraExpense(id = "e2", messId = "m", title = "ইন্টারনেট বিল", amount = 1000, date = "2026-12-03", splitType = ExtraExpenseSplitTypes.CUSTOM, splitUserIds = listOf("u1", "u2")), // 500 each u1, u2
      ExtraExpense(id = "e_old", messId = "m", title = "গ্যাস বিল", amount = 1500, date = "2026-11-28", splitType = ExtraExpenseSplitTypes.EQUAL, splitUserIds = emptyList()),
    )

    val summary = MonthlyCalculationCalculator.compute(
      monthId = "2026-12",
      members = listOf(m1, m2, m3),
      mealRecords = records,
      bazarEntries = bazars,
      extraExpenses = extras,
      minimumMeal = 30,
    )

    // Total actual = 20 + 40 + 30 = 90; chargeable = 30 + 40 + 30 = 100; rate = 7000 / 100 = 70.0
    assertEquals(7000, summary.totalBazar)
    assertEquals(90.0, summary.totalActualMeals, 0.001)
    assertEquals(100.0, summary.totalChargeableMeals, 0.001)
    assertEquals(70.0, summary.mealRateExact, 0.001)
    assertEquals(4000, summary.totalExtraExpenses)

    val row1 = summary.rowFor("u1")!!
    assertTrue(row1.minimumMealApplied)
    assertEquals(30.0, row1.chargeableMeals, 0.001)
    assertEquals(2100, row1.mealBill)
    assertEquals(1500, row1.extraShare)
    assertEquals(3600, row1.totalBill)

    val row2 = summary.rowFor("u2")!!
    assertFalse(row2.minimumMealApplied)
    assertEquals(40.0, row2.chargeableMeals, 0.001)
    assertEquals(2800, row2.mealBill)
    assertEquals(1500, row2.extraShare)
    assertEquals(4300, row2.totalBill)

    val row3 = summary.rowFor("u3")!!
    assertFalse(row3.minimumMealApplied)
    assertEquals(30.0, row3.chargeableMeals, 0.001)
    assertEquals(2100, row3.mealBill)
    assertEquals(1000, row3.extraShare)
    assertEquals(3100, row3.totalBill)
  }

  @Test
  fun monthlyCalculationHandlesZeroMealsWithoutDivisionByZeroAndFormatsRate() {
    val m1 = MessMember(id = "u1", nameBn = "A", nameEn = "A", initials = "A", roomNumber = "", phone = "", totalMeals = 0.0, totalDeposit = 0, mealBill = 0, otherCost = 0, isManager = true)
    val extras = listOf(
      ExtraExpense(id = "e1", messId = "m", title = "গ্যাস বিল", amount = 1000, date = "2026-12-01", splitType = ExtraExpenseSplitTypes.EQUAL),
    )

    val summary = MonthlyCalculationCalculator.compute(
      monthId = "2026-12",
      members = listOf(m1),
      mealRecords = emptyList(),
      bazarEntries = listOf(
        BazarEntry(id = "b1", dateTextBn = "", dateTextEn = "", buyerNameBn = "A", buyerNameEn = "A", itemsBn = "Food", itemsEn = "Food", amount = 1000, date = "2026-12-01"),
      ),
      extraExpenses = extras,
      minimumMeal = 0,
    )

    assertEquals(0.0, summary.mealRateExact, 0.001)
    assertEquals("৳০", formatMealRate(summary.mealRateExact))
    assertEquals("৳৭০.৫০", formatMealRate(70.5))
    val row1 = summary.rowFor("u1")!!
    assertEquals(0, row1.mealBill)
    assertEquals(1000, row1.extraShare)
    assertEquals(1000, row1.totalBill)
  }

  @Test
  fun nonManagerCannotSaveDeleteExtraExpenseOrUpdateMinimumMeal() {
    val vm = MessViewModel()
    val strings = stringsFor(AppLanguage.BN)

    vm.saveExtraExpense(
      expenseToEdit = null,
      title = "গ্যাস বিল",
      amountText = "1000",
      dateIso = "2026-12-07",
      splitType = ExtraExpenseSplitTypes.EQUAL,
      splitUserIds = emptyList(),
      strings = strings,
    )
    assertEquals(strings.genericActionError, vm.uiState.value.messActionError)

    vm.clearMessages()
    vm.deleteExtraExpense(
      expense = ExtraExpense(id = "e1", messId = "m1", title = "গ্যাস বিল", amount = 1000, date = "2026-12-07"),
      strings = strings,
    )
    assertEquals(strings.genericActionError, vm.uiState.value.messActionError)

    vm.clearMessages()
    vm.updateMinimumMeal("25", strings = strings)
    assertEquals(strings.genericActionError, vm.uiState.value.messActionError)
  }

  @Test
  fun formatJoinErrorMessageSurfacesSpecificBengaliReasonsInsteadOfGenericError() {
    val vm = MessViewModel()
    val strings = stringsFor(AppLanguage.BN)

    assertEquals(
      "এই ইনভাইটেশন কোডটি সঠিক নয় বা আর চালু নেই",
      vm.formatJoinErrorMessage(InvalidInviteCodeException(), strings),
    )
    assertEquals(
      strings.alreadyInMessError,
      vm.formatJoinErrorMessage(AlreadyInMessException(), strings),
    )
    assertEquals(
      strings.duplicatePendingRequestError,
      vm.formatJoinErrorMessage(DuplicatePendingRequestException(), strings),
    )

    assertEquals(
      strings.errorNetworkProblem,
      vm.formatJoinErrorMessage(IllegalStateException("Network timeout"), strings),
    )

    val notSignedInMsg = vm.formatJoinErrorMessage(NotSignedInException(), strings)
    assertTrue(notSignedInMsg.contains("লগইন"))
    assertTrue(notSignedInMsg != strings.genericActionError)

    val otherMsg = vm.formatJoinErrorMessage(IllegalStateException("PERMISSION_DENIED: Missing permissions"), strings)
    assertTrue(otherMsg.contains("PERMISSION_DENIED: Missing permissions"))
    assertTrue(otherMsg != strings.genericActionError)
  }

  @Test
  fun buildReceiptShareTextContainsAllRequiredReceiptFields() {
    val strings = stringsFor(AppLanguage.BN)
    val text = buildReceiptShareText(
      messName = "আনন্দ নিবাস",
      badgeTitle = strings.receiptDetailTitle,
      receiptNo = "RCP-151226-4821",
      dateTimeText = "১৫ ডিসেম্বর ২০২৬, সকাল ১০:৩০",
      memberName = "রাইয়ান করিম",
      amountFormatted = "৳1,500",
      methodText = "নগদ",
      noteText = "ডিসেম্বর মাসের জমা",
      managerName = "তারেক রহমান",
      strings = strings,
    )

    assertTrue(text.contains("AmarMess"))
    assertTrue(text.contains("আনন্দ নিবাস"))
    assertTrue(text.contains("জমার রসিদ"))
    assertTrue(text.contains("RCP-151226-4821"))
    assertTrue(text.contains("১৫ ডিসেম্বর ২০২৬, সকাল ১০:৩০"))
    assertTrue(text.contains("রাইয়ান করিম"))
    assertTrue(text.contains("৳1,500"))
    assertTrue(text.contains("নগদ"))
    assertTrue(text.contains("গ্রহণ করেছেন: তারেক রহমান"))
    assertTrue(text.contains("ধন্যবাদ"))
  }

  @Test
  fun buildStatementShareTextContainsAllRequiredStatementFields() {
    val strings = stringsFor(AppLanguage.BN)
    val refundEntry = SettlementEntry(
      id = "m1_2026-12_u1",
      messId = "m1",
      userId = "u1",
      month = "2026-12",
      totalDeposits = 3000,
      deductionsTotal = 0,
      balanceBefore = 3000,
      billAmount = 2450,
      result = 550,
      totalMeals = "35",
      handoverDate = "2026-12-31",
    )
    val refundText = buildStatementShareText(
      messName = "আনন্দ নিবাস",
      statement = refundEntry,
      memberName = "রাইয়ান করিম",
      managerName = "তারেক রহমান",
      strings = strings,
    )

    assertTrue(refundText.contains("AmarMess"))
    assertTrue(refundText.contains("আনন্দ নিবাস"))
    assertTrue(refundText.contains("মাসিক মিল হিসাব"))
    assertTrue(refundText.contains("ডিসেম্বর ২০২৬"))
    assertTrue(refundText.contains("রাইয়ান করিম"))
    assertTrue(refundText.contains("৩৫"))
    assertTrue(refundText.contains("৳3,000"))
    assertTrue(refundText.contains("৳2,450"))
    assertTrue(refundText.contains("+৳550 — আপনি ফেরত পাবেন"))
    assertTrue(refundText.contains("৩১ ডিসেম্বর ২০২৬"))
    assertTrue(refundText.contains("তারেক রহমান"))
    assertTrue(refundText.contains("ধন্যবাদ"))

    assertEquals("−৳400 — আপনাকে দিতে হবে", formatSettlementResultHeadline(-400))
    assertEquals("৳০ — মিলে গেছে", formatSettlementResultHeadline(0))
  }

  @Test
  fun photoResolutionPrioritizesPhotoDataOverPhotoUrlAcrossAllModels() {
    val dataUri = "data:image/jpeg;base64,/9j/4AAQSkZJRg=="
    val httpsUrl = "https://lh3.googleusercontent.com/avatar.jpg"

    assertEquals(dataUri, resolvePhotoSource(dataUri, httpsUrl))
    assertEquals(httpsUrl, resolvePhotoSource("", httpsUrl))
    assertEquals("", resolvePhotoSource("   ", "  "))

    val userWithBoth = UserProfile(uid = "u1", photoUrl = httpsUrl, photoData = dataUri)
    val userWithUrlOnly = UserProfile(uid = "u2", photoUrl = httpsUrl, photoData = "")
    assertEquals(dataUri, userWithBoth.resolvedPhoto())
    assertEquals(httpsUrl, userWithUrlOnly.resolvedPhoto())

    val memberWithBoth = MessMember(
      id = "u1",
      nameBn = "A",
      nameEn = "A",
      initials = "A",
      roomNumber = "",
      phone = "",
      totalMeals = 0.0,
      totalDeposit = 0,
      mealBill = 0,
      otherCost = 0,
      photoUrl = httpsUrl,
      photoData = dataUri,
    )
    assertEquals(dataUri, memberWithBoth.resolvedPhoto())

    val fullProfile = MemberFullProfile(userId = "u1", photoUrl = httpsUrl, photoData = dataUri)
    assertEquals(dataUri, fullProfile.resolvedPhoto())

    val request = PendingJoinRequest(
      id = "r1",
      nameBn = "A",
      nameEn = "A",
      initials = "A",
      phone = "01711111111",
      requestedTimeBn = "",
      requestedTimeEn = "",
      photoUrl = httpsUrl,
      photoData = dataUri,
    )
    assertEquals(dataUri, request.resolvedPhoto())

    val bazarWithBoth = BazarEntry(
      id = "b1",
      dateTextBn = "",
      dateTextEn = "",
      buyerNameBn = "A",
      buyerNameEn = "A",
      itemsBn = "Rice",
      itemsEn = "Rice",
      amount = 500,
      receiptPhotoUrl = httpsUrl,
      receiptPhotoData = dataUri,
    )
    val bazarWithUrlOnly = bazarWithBoth.copy(receiptPhotoData = "")
    assertEquals(dataUri, bazarWithBoth.resolvedReceiptPhoto())
    assertEquals(httpsUrl, bazarWithUrlOnly.resolvedReceiptPhoto())
  }

  @Test
  fun shortHttpsUrlOrEmptyRejectsBase64DataUrisAndNonHttpsUrls() {
    assertEquals("https://example.com/p.jpg", shortHttpsUrlOrEmpty("  https://example.com/p.jpg  "))
    assertEquals("", shortHttpsUrlOrEmpty("data:image/jpeg;base64,/9j/4AAQ"))
    assertEquals("", shortHttpsUrlOrEmpty("http://example.com/p.jpg"))
    assertEquals("", shortHttpsUrlOrEmpty("https://example.com/" + "a".repeat(2100)))
    assertEquals("", shortHttpsUrlOrEmpty(null))

    assertEquals("https://example.com/p.jpg", toCoilImageModel("  https://example.com/p.jpg  "))
    assertNull(toCoilImageModel(""))
    assertNull(toCoilImageModel("data:image/jpeg;not-base64"))
    assertNull(toCoilImageModel("data:image/jpeg;base64,   "))
  }

  @Test
  fun minimumMealParsingAndBengaliDigitHelpersWorkCorrectly() {
    assertEquals("৩০", toBengaliDigits("30"))
    assertEquals("2026-12", bengaliToAsciiDigits("২০২৬-১২"))
    assertEquals(30, parseLocalizedInt("৩০"))
    assertEquals(45, parseLocalizedInt(" 45 "))
    assertNull(parseLocalizedInt("abc"))

    assertEquals(0, MessRepository.parseMinimumMealValue(null))
    assertEquals(0, MessUiState().minimumMeal)
    assertEquals(0, RealMessInfo().minimumMeal)
    assertEquals(0, MonthlyCalculationSummary().minimumMeal)
    assertEquals(30, MessRepository.parseMinimumMealValue(30L))
    assertEquals(30, MessRepository.parseMinimumMealValue(30.0))
    assertEquals(30, MessRepository.parseMinimumMealValue("30"))
    assertEquals(30, MessRepository.parseMinimumMealValue("৩০"))
    assertEquals(0, MessRepository.parseMinimumMealValue(0L))
    assertEquals(500, MessRepository.parseMinimumMealValue(999L))
  }

  @Test
  fun zeroActualMealsMemberGetsBilledForMinimumMealPlusExtraExpenses() {
    val activeMember = MessMember(
      id = "u1",
      nameBn = "A",
      nameEn = "A",
      initials = "A",
      roomNumber = "",
      phone = "",
      totalMeals = 0.0,
      totalDeposit = 0,
      mealBill = 0,
      otherCost = 0,
      isManager = true,
    )
    val zeroMealMember = MessMember(
      id = "u2",
      nameBn = "B",
      nameEn = "B",
      initials = "B",
      roomNumber = "",
      phone = "",
      totalMeals = 0.0,
      totalDeposit = 0,
      mealBill = 0,
      otherCost = 0,
      isManager = false,
    )

    val summary = MonthlyCalculationCalculator.compute(
      monthId = "2026-12",
      members = listOf(activeMember, zeroMealMember),
      mealRecords = listOf(
        MealRecord(id = "r1", messId = "m", userId = "u1", date = "2026-12-01", breakfast = 2.0, lunch = 2.0, dinner = 2.0, guest = 24.0), // 30
      ),
      bazarEntries = listOf(
        BazarEntry(id = "b1", dateTextBn = "", dateTextEn = "", buyerNameBn = "A", buyerNameEn = "A", itemsBn = "Food", itemsEn = "Food", amount = 3000, date = "2026-12-05"),
      ),
      extraExpenses = listOf(
        ExtraExpense(id = "e1", messId = "m", title = "খালার বেতন", amount = 1000, date = "2026-12-05", splitType = ExtraExpenseSplitTypes.EQUAL),
      ),
      minimumMeal = 30,
    )

    assertEquals(30, summary.minimumMeal)
    assertEquals(60.0, summary.totalChargeableMeals, 0.001)
    assertEquals(50.0, summary.mealRateExact, 0.001)

    val zeroRow = summary.rowFor("u2")!!
    assertEquals(0.0, zeroRow.actualMeals, 0.001)
    assertEquals(30.0, zeroRow.chargeableMeals, 0.001)
    assertTrue(zeroRow.minimumMealApplied)
    assertEquals(1500, zeroRow.mealBill)
    assertEquals(500, zeroRow.extraShare)
    assertEquals(2000, zeroRow.totalBill)
  }

  @Test
  fun formatSettlementErrorMessageReturnsRealBengaliReasons() {
    val vm = MessViewModel()
    val strings = stringsFor(AppLanguage.BN)

    val authMsg = vm.formatSettlementErrorMessage(NotSignedInException(), strings)
    assertTrue(authMsg.contains("লগইন"))
    assertTrue(authMsg != strings.genericActionError)

    val networkMsg = vm.formatSettlementErrorMessage(IllegalStateException("Network unavailable"), strings)
    assertEquals(strings.errorNetworkProblem, networkMsg)

    val detailMsg = vm.formatSettlementErrorMessage(IllegalArgumentException("PERMISSION_DENIED: invalid totalMeals"), strings)
    assertTrue(detailMsg.contains("PERMISSION_DENIED: invalid totalMeals"))
    assertTrue(detailMsg != strings.genericActionError)
  }

  @Test
  fun canResetCurrentMonthRequiresManagerAllSettledAndMonthNotClosed() {
    val m1 = MessMember(id = "u1", nameBn = "তারেক", nameEn = "Tareq", initials = "ত", roomNumber = "", phone = "", totalMeals = 30.0, totalDeposit = 2000, mealBill = 1800, otherCost = 0, isManager = true)
    val m2 = MessMember(id = "u2", nameBn = "রাইয়ান", nameEn = "Raiyan", initials = "র", roomNumber = "", phone = "", totalMeals = 25.0, totalDeposit = 1500, mealBill = 1500, otherCost = 0, isManager = false)

    val s1Done = SettlementEntry(id = "m_2026-12_u1", messId = "m1", userId = "u1", month = "2026-12", status = SettlementStatuses.COMPLETED)
    val s2Pending = SettlementEntry(id = "m_2026-12_u2", messId = "m1", userId = "u2", month = "2026-12", status = SettlementStatuses.PENDING)
    val s2Done = s2Pending.copy(status = SettlementStatuses.COMPLETED)

    // Pending member blocks reset
    val pendingState = MessUiState(
      activeMessId = "m1",
      currentMonthId = "2026-12",
      currentMemberId = "u1",
      members = listOf(m1, m2),
      settlements = listOf(s1Done, s2Pending),
    )
    assertFalse(pendingState.areAllActiveMembersSettledForCurrentMonth)
    assertFalse(pendingState.canResetCurrentMonth)

    // Non-manager cannot reset even when all settled
    val nonManagerState = pendingState.copy(
      currentMemberId = "u2",
      settlements = listOf(s1Done, s2Done),
    )
    assertTrue(nonManagerState.areAllActiveMembersSettledForCurrentMonth)
    assertFalse(nonManagerState.canResetCurrentMonth)

    // Manager with all settled can reset
    val readyState = nonManagerState.copy(currentMemberId = "u1")
    assertTrue(readyState.canResetCurrentMonth)
    assertFalse(readyState.isCurrentMonthClosed)

    // Already closed month disables reset and marks month closed
    val closedReport = MonthlyReport(id = "m1_2026-12", messId = "m1", month = "2026-12")
    val closedState = readyState.copy(monthlyReports = listOf(closedReport))
    assertTrue(closedState.isCurrentMonthClosed)
    assertTrue(closedState.isMonthClosed("2026-12"))
    assertFalse(closedState.isMonthClosed("2026-11"))
    assertFalse(closedState.canResetCurrentMonth)
    assertEquals(closedReport, closedState.currentMonthReport)
  }

  @Test
  fun resetAndCreateMonthlyReportBlocksNonManagerAndUnsettledMonth() {
    val vm = MessViewModel()
    val strings = stringsFor(AppLanguage.BN)

    vm.resetAndCreateMonthlyReport(strings)
    assertTrue(vm.uiState.value.messActionError?.contains("ম্যানেজার") == true)
  }

  @Test
  fun buildMonthlyReportShareTextIncludesSummaryAndPerMemberBreakdown() {
    val strings = stringsFor(AppLanguage.BN)
    val report = MonthlyReport(
      id = "m1_2026-12",
      messId = "m1",
      month = "2026-12",
      messName = "আনন্দ নিবাস",
      totalBazar = 7200,
      totalMeals = 120.0,
      mealRate = 60.0,
      totalExtraExpenses = 1800,
      handoverDate = "2026-12-31",
      createdBy = "u1",
      createdByName = "তারেক রহমান",
      members = listOf(
        MonthlyReportMember(userId = "u1", userName = "তারেক রহমান", totalMeals = 60.0, totalDeposits = 5000, billAmount = 4500, result = 500),
        MonthlyReportMember(userId = "u2", userName = "রাইয়ান করিম", totalMeals = 60.0, totalDeposits = 4000, billAmount = 4500, result = -500),
      ),
    )

    val text = buildMonthlyReportShareText(report = report, strings = strings)
    assertTrue(text.contains("AmarMess"))
    assertTrue(text.contains("আনন্দ নিবাস"))
    assertTrue(text.contains("ডিসেম্বর ২০২৬"))
    assertTrue(text.contains("৳7,200"))
    assertTrue(text.contains("১২০"))
    assertTrue(text.contains("৳৬০"))
    assertTrue(text.contains("৳1,800"))
    assertTrue(text.contains("৩১ ডিসেম্বর ২০২৬"))
    assertTrue(text.contains("তারেক রহমান"))
    assertTrue(text.contains("রাইয়ান করিম"))
    assertTrue(text.contains("+৳500 পাবে"))
    assertTrue(text.contains("−৳500 দেবে"))
    assertEquals("৳০", formatReportMemberResultShort(0, strings))
  }

  @Test
  fun formatMonthlyReportErrorMessageReturnsRealBengaliReasons() {
    val vm = MessViewModel()
    val strings = stringsFor(AppLanguage.BN)

    val authMsg = vm.formatMonthlyReportErrorMessage(NotSignedInException(), strings)
    assertTrue(authMsg.contains("লগইন"))
    assertTrue(authMsg != strings.genericActionError)

    val networkMsg = vm.formatMonthlyReportErrorMessage(IllegalStateException("Network unavailable"), strings)
    assertEquals(strings.errorNetworkProblem, networkMsg)

    val detailMsg = vm.formatMonthlyReportErrorMessage(IllegalArgumentException("PERMISSION_DENIED: invalid members"), strings)
    assertTrue(detailMsg.contains("PERMISSION_DENIED: invalid members"))
  }

  @Test
  fun closedMonthZeroesDashboardTotalsAndPreservesSettlementCounterAndHistory() {
    val todayIso = MessUiState().todayDateIso
    val openMonth = todayIso.take(7)
    val decCal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 15, 12, 0, 0) }
    val decMillis = decCal.timeInMillis

    val m1 = MessMember(
      id = "u1",
      nameBn = "A",
      nameEn = "A",
      initials = "A",
      roomNumber = "",
      phone = "",
      isManager = true,
      walletDelta = 500,
      totalMeals = 3.0,
      totalDeposit = 2000,
      mealBill = 1500,
      otherCost = 0,
    )
    val m2 = MessMember(
      id = "u2",
      nameBn = "B",
      nameEn = "B",
      initials = "B",
      roomNumber = "",
      phone = "",
      isManager = false,
      walletDelta = -300,
      totalMeals = 2.0,
      totalDeposit = 1000,
      mealBill = 1300,
      otherCost = 0,
    )
    val decDeposit = DepositEntry(
      id = "d_dec",
      messId = "m1",
      userId = "u1",
      amount = 2000,
      type = DepositTypes.DEPOSIT,
      createdAtMillis = decMillis,
    )
    val decReport = MonthlyReport(id = "m1_$openMonth", messId = "m1", month = openMonth)
    val closedSameMonthState = MessUiState(
      activeMessId = "m1",
      currentMonthId = openMonth,
      members = listOf(m1, m2),
      mealRecords = listOf(
        MealRecord(id = "mr1", messId = "m1", userId = "u1", date = todayIso, breakfast = 1.0, lunch = 1.0, dinner = 1.0),
      ),
      bazarEntries = listOf(
        BazarEntry(id = "b1", dateTextBn = "", dateTextEn = "", buyerNameBn = "A", buyerNameEn = "A", itemsBn = "Rice", itemsEn = "Rice", amount = 1500, date = todayIso),
      ),
      extraExpenses = listOf(
        ExtraExpense(id = "e1", messId = "m1", title = "গ্যাস", amount = 600, date = todayIso),
      ),
      deposits = listOf(decDeposit),
      settlements = listOf(
        SettlementEntry(id = "s1", messId = "m1", userId = "u1", month = openMonth, status = SettlementStatuses.COMPLETED),
        SettlementEntry(id = "s2", messId = "m1", userId = "u2", month = openMonth, status = SettlementStatuses.COMPLETED),
      ),
      monthlyReports = listOf(decReport),
    )

    // Bug 1: closed month zeroes all dashboard totals and effective member balances/deposits/meals
    assertTrue(closedSameMonthState.isCurrentMonthClosed)
    assertEquals(0.0, closedSameMonthState.totalTodaysMeals, 0.001)
    assertEquals(0, closedSameMonthState.totalBazarAmount)
    assertEquals(0, closedSameMonthState.totalDepositAmount)
    assertEquals(0.0, closedSameMonthState.totalMonthlyMeals, 0.001)
    assertEquals(0, closedSameMonthState.totalExtraExpensesAmount)
    assertEquals(0, closedSameMonthState.monthlyCalculation.totalBazar)
    assertEquals(0.0, closedSameMonthState.monthlyCalculation.mealRateExact, 0.001)
    assertEquals(0, closedSameMonthState.effectiveMemberBalance(m1))
    assertEquals(0, closedSameMonthState.effectiveMemberBalance(m2))
    assertEquals(0, closedSameMonthState.effectiveMemberDeposit(m1))
    assertEquals(0.0, closedSameMonthState.effectiveMemberMeals(m1), 0.001)

    // Bug 2: settlement counter still reflects 2/2 completed after close
    assertEquals(2, closedSameMonthState.currentMonthSettledCount)
    assertEquals(2, closedSameMonthState.currentMonthTotalCount)

    // Subsequent open month ignores closed December 2026 deposit even before new entries arrive
    val nextOpenState = closedSameMonthState.copy(
      currentMonthId = "2027-01",
      monthlyReports = listOf(MonthlyReport(id = "m1_2026-12", messId = "m1", month = "2026-12")),
      deposits = listOf(decDeposit),
      bazarEntries = listOf(
        BazarEntry(id = "b_dec", dateTextBn = "", dateTextEn = "", buyerNameBn = "A", buyerNameEn = "A", itemsBn = "Rice", itemsEn = "Rice", amount = 1500, date = "2026-12-10"),
      ),
      mealRecords = listOf(
        MealRecord(id = "mr_dec", messId = "m1", userId = "u1", date = "2026-12-10", breakfast = 1.0, lunch = 1.0, dinner = 1.0),
      ),
    )
    assertFalse(nextOpenState.isCurrentMonthClosed)
    assertEquals(0, nextOpenState.totalBazarAmount)
    assertEquals(0, nextOpenState.totalDepositAmount)
    assertEquals(0.0, nextOpenState.totalMonthlyMeals, 0.001)
  }

  @Test
  fun resolveEffectiveSettlementRecomputesResultAfterDeductionsBeforeClearWithoutDoubleCountingBill() {
    // Exact bug scenario: +90 deposit, settlement bill 1513, then 3 deductions (-150, -150, -100 = -400)
    val settlementId = "m1_2026-12_hhhh"
    val pendingSettlement = SettlementEntry(
      id = settlementId,
      messId = "m1",
      userId = "hhhh",
      month = "2026-12",
      totalDeposits = 90,
      deductionsTotal = 0,
      balanceBefore = 90,
      billAmount = 1513,
      result = -1423,
      status = SettlementStatuses.PENDING,
    )
    val depositsBeforeClear = listOf(
      DepositEntry(id = "d1", messId = "m1", userId = "hhhh", amount = 90, type = DepositTypes.DEPOSIT, createdAtMillis = 1000L),
      DepositEntry(id = "s_deb", messId = "m1", userId = "hhhh", amount = 1513, type = DepositTypes.SETTLEMENT, relatedDepositId = settlementId, createdAtMillis = 2000L),
      DepositEntry(id = "ded1", messId = "m1", userId = "hhhh", amount = 150, type = DepositTypes.DEDUCTION, createdAtMillis = 3000L),
      DepositEntry(id = "ded2", messId = "m1", userId = "hhhh", amount = 150, type = DepositTypes.DEDUCTION, createdAtMillis = 4000L),
      DepositEntry(id = "ded3", messId = "m1", userId = "hhhh", amount = 100, type = DepositTypes.DEDUCTION, createdAtMillis = 5000L),
    )

    assertEquals(-1823, DepositLedgerCalculator.memberWalletBalance("hhhh", depositsBeforeClear))
    val resolvedPending = DepositLedgerCalculator.resolveEffectiveSettlement(pendingSettlement, depositsBeforeClear)
    assertEquals(90, resolvedPending.totalDeposits)
    assertEquals(400, resolvedPending.deductionsTotal)
    assertEquals(-310, resolvedPending.balanceBefore)
    assertEquals(-1823, resolvedPending.result)

    val clearAmount = DepositLedgerCalculator.clearAmountForSettlement(pendingSettlement, depositsBeforeClear)
    assertEquals(1823, clearAmount)

    val depositsAfterClear = depositsBeforeClear + DepositEntry(
      id = "clear_1",
      messId = "m1",
      userId = "hhhh",
      amount = clearAmount,
      type = DepositTypes.SETTLEMENT_CLEAR,
      relatedDepositId = settlementId,
      createdAtMillis = 6000L,
    )
    assertEquals(0, DepositLedgerCalculator.memberWalletBalance("hhhh", depositsAfterClear))

    val resolvedCompleted = DepositLedgerCalculator.resolveEffectiveSettlement(
      pendingSettlement.copy(status = SettlementStatuses.COMPLETED),
      depositsAfterClear,
    )
    assertEquals(90, resolvedCompleted.totalDeposits)
    assertEquals(400, resolvedCompleted.deductionsTotal)
    assertEquals(-310, resolvedCompleted.balanceBefore)
    assertEquals(-1823, resolvedCompleted.result)
  }

  @Test
  fun settledMemberHelperDetectsCompletedAndBlocksFurtherActionsMessageExists() {
    val strings = stringsFor(AppLanguage.BN)
    assertEquals("এই সদস্যের এই মাসের নিষ্পত্তি সম্পন্ন হয়েছে", strings.memberAlreadySettledError)

    val state = MessUiState(
      activeMessId = "m1",
      currentMonthId = "2026-12",
      settlements = listOf(
        SettlementEntry(id = "s1", messId = "m1", userId = "u1", month = "2026-12", status = " Completed "),
        SettlementEntry(id = "s2", messId = "m1", userId = "u2", month = "2026-12", status = SettlementStatuses.PENDING),
      ),
    )
    assertTrue(state.isMemberSettledForMonth("u1"))
    assertFalse(state.isMemberSettledForMonth("u2"))
    assertEquals(1, state.currentMonthSettledCount)
    assertEquals(2, state.currentMonthTotalCount)
  }

  @Test
  fun monthlyReportBuilderUsesChargeableMealsAndComputesMealRateFromTotalBazarAndChargeableMeals() {
    val m1 = MessMember(id = "u1", nameBn = "A", nameEn = "A", initials = "A", roomNumber = "", phone = "", totalMeals = 0.0, totalDeposit = 0, mealBill = 0, otherCost = 0, isManager = true)
    val m2 = MessMember(id = "u2", nameBn = "B", nameEn = "B", initials = "B", roomNumber = "", phone = "", totalMeals = 0.0, totalDeposit = 0, mealBill = 0, otherCost = 0, isManager = false)
    val m3 = MessMember(id = "u3", nameBn = "C", nameEn = "C", initials = "C", roomNumber = "", phone = "", totalMeals = 0.0, totalDeposit = 0, mealBill = 0, otherCost = 0, isManager = false)

    val meals = listOf(
      MealRecord(id = "r1", messId = "m1", userId = "u1", date = "2026-12-10", breakfast = 1.0, lunch = 1.0, dinner = 1.0),
    ) // 3 actual meals total, minimumMeal = 30 -> 30 chargeable per member = 90 total chargeable
    val bazars = listOf(
      BazarEntry(id = "b1", dateTextBn = "", dateTextEn = "", buyerNameBn = "A", buyerNameEn = "A", itemsBn = "Market", itemsEn = "Market", amount = 1500, date = "2026-12-10"),
    )

    val payload = MonthlyReportBuilder.build(
      monthId = "2026-12",
      members = listOf(m1, m2, m3),
      mealRecords = meals,
      bazarEntries = bazars,
      extraExpenses = emptyList(),
      deposits = emptyList(),
      settlements = emptyList(),
      minimumMeal = 30,
    )

    assertEquals(1500, payload.totalBazar)
    assertEquals(90.0, payload.totalMeals, 0.001)
    assertEquals(16.67, payload.mealRate, 0.001)
    assertEquals(3, payload.members.size)
    payload.members.forEach { member ->
      assertEquals(30.0, member.totalMeals, 0.001)
    }

    // Zero chargeable meals safely yields 0.0 mealRate
    val zeroPayload = MonthlyReportBuilder.build(
      monthId = "2026-12",
      members = listOf(m1),
      mealRecords = emptyList(),
      bazarEntries = bazars,
      extraExpenses = emptyList(),
      deposits = emptyList(),
      settlements = emptyList(),
      minimumMeal = 0,
    )
    assertEquals(0.0, zeroPayload.totalMeals, 0.001)
    assertEquals(0.0, zeroPayload.mealRate, 0.001)
  }

  @Test
  fun monthlyReportShowsActualAndChargeableMealsForNiribiliExampleAndNewReports() {
    val strings = stringsFor(AppLanguage.BN)
    assertEquals("মোট মিল (আসল)", strings.reportTotalActualMealsLabel)
    assertEquals("চার্জযোগ্য মিল", strings.reportTotalChargeableMealsLabel)
    assertEquals("মিল রেট চার্জযোগ্য মিল দিয়ে হিসাব করা হয় (সর্বনিম্ন মিলের নিয়ম অনুযায়ী)", strings.reportMealRateChargeableNote)

    val syaf = MessMember(id = "u1", nameBn = "MD Syaf Islam", nameEn = "MD Syaf Islam", initials = "MS", roomNumber = "", phone = "", totalMeals = 0.0, totalDeposit = 0, mealBill = 0, otherCost = 0, isManager = true)
    val yy = MessMember(id = "u2", nameBn = "yy", nameEn = "yy", initials = "YY", roomNumber = "", phone = "", totalMeals = 0.0, totalDeposit = 0, mealBill = 0, otherCost = 0, isManager = false)
    val meals = listOf(
      MealRecord(id = "r1", messId = "niribili", userId = "u2", date = "2026-12-10", breakfast = 1.0, lunch = 2.0, dinner = 1.0),
    )
    val bazars = listOf(
      BazarEntry(id = "b1", dateTextBn = "", dateTextEn = "", buyerNameBn = "MD Syaf Islam", buyerNameEn = "MD Syaf Islam", itemsBn = "Market", itemsEn = "Market", amount = 1500, date = "2026-12-10"),
    )

    // 1. Newly built report payload stores both actualMeals and chargeableMeals while keeping mealRate = 25.0
    val payload = MonthlyReportBuilder.build(
      monthId = "2026-12",
      members = listOf(syaf, yy),
      mealRecords = meals,
      bazarEntries = bazars,
      extraExpenses = emptyList(),
      deposits = emptyList(),
      settlements = emptyList(),
      minimumMeal = 30,
    )
    assertEquals(4.0, payload.totalActualMeals, 0.001)
    assertEquals(60.0, payload.totalChargeableMeals, 0.001)
    assertEquals(25.0, payload.mealRate, 0.001)
    assertEquals(0.0, payload.members[0].actualMeals ?: -1.0, 0.001)
    assertEquals(30.0, payload.members[0].resolvedChargeableMeals(), 0.001)
    assertEquals(4.0, payload.members[1].actualMeals ?: -1.0, 0.001)
    assertEquals(30.0, payload.members[1].resolvedChargeableMeals(), 0.001)

    // 2. Saved Firestore report (without extra Firestore member fields) resolves actual meals from mealRecords/settlements
    val savedReport = MonthlyReport(
      id = "niribili_2026-12",
      messId = "niribili",
      month = "2026-12",
      messName = "NIRIBILI",
      totalBazar = 1500,
      totalMeals = 60.0,
      mealRate = 25.0,
      totalExtraExpenses = 0,
      handoverDate = "2026-12-31",
      createdBy = "u1",
      createdByName = "MD Syaf Islam",
      members = listOf(
        MonthlyReportMember(userId = "u1", userName = "MD Syaf Islam", totalMeals = 30.0, totalDeposits = 0, billAmount = 750, result = -750),
        MonthlyReportMember(userId = "u2", userName = "yy", totalMeals = 30.0, totalDeposits = 0, billAmount = 750, result = -750),
      ),
    )

    val resolved = MonthlyReportMealResolver.resolve(
      report = savedReport,
      mealRecords = meals,
      settlements = emptyList(),
    )
    assertEquals(4.0, resolved.totalActualMeals, 0.001)
    assertEquals(60.0, resolved.totalChargeableMeals, 0.001)
    assertEquals(0.0, resolved.members[0].actualMeals, 0.001)
    assertEquals(30.0, resolved.members[0].chargeableMeals, 0.001)
    assertEquals(4.0, resolved.members[1].actualMeals, 0.001)
    assertEquals(30.0, resolved.members[1].chargeableMeals, 0.001)

    val shareText = buildMonthlyReportShareText(
      report = savedReport,
      strings = strings,
      mealRecords = meals,
      settlements = emptyList(),
    )
    assertTrue(shareText.contains("মোট মিল (আসল): ৪"))
    assertTrue(shareText.contains("চার্জযোগ্য মিল: ৬০"))
    assertTrue(shareText.contains("৳২৫.০০"))
    assertTrue(shareText.contains("০ (চার্জযোগ্য: ৩০)"))
    assertTrue(shareText.contains("৪ (চার্জযোগ্য: ৩০)"))

    // 3. Month where nobody ate any meals (0 mealRecords, settlement records totalMeals = "0")
    val zeroResolved = MonthlyReportMealResolver.resolve(
      report = savedReport,
      mealRecords = emptyList(),
      settlements = listOf(
        SettlementEntry(id = "s1", messId = "niribili", userId = "u1", month = "2026-12", totalMeals = "0", status = SettlementStatuses.COMPLETED),
        SettlementEntry(id = "s2", messId = "niribili", userId = "u2", month = "2026-12", totalMeals = "0", status = SettlementStatuses.COMPLETED),
      ),
    )
    assertEquals(0.0, zeroResolved.totalActualMeals, 0.001)
    assertEquals(60.0, zeroResolved.totalChargeableMeals, 0.001)
  }

  @Test
  fun profileEditValidationAndBengaliErrorMessagesWorkProperly() {
    val strings = stringsFor(AppLanguage.BN)
    assertEquals("এডিট করুন", strings.editProfileBtn)
    assertEquals("ইমেইল পরিবর্তন করা যায় না", strings.emailCannotChangeNote)
    assertEquals("প্রোফাইল আপডেট হয়েছে", strings.profileUpdatedMsg)

    val emptyName = validateAndNormalizeProfileInput("   ", "01712345678", strings)
    assertTrue(emptyName is ProfileValidationResult.Error)
    assertEquals("নাম খালি রাখা যাবে না", (emptyName as ProfileValidationResult.Error).message)

    val shortPhone = validateAndNormalizeProfileInput("তারেক রহমান", "0171234", strings)
    assertTrue(shortPhone is ProfileValidationResult.Error)
    assertEquals("সঠিক মোবাইল নম্বর দিন (01XXXXXXXXX)", (shortPhone as ProfileValidationResult.Error).message)

    val wrongPrefixPhone = validateAndNormalizeProfileInput("তারেক রহমান", "02712345678", strings)
    assertTrue(wrongPrefixPhone is ProfileValidationResult.Error)
    assertEquals("সঠিক মোবাইল নম্বর দিন (01XXXXXXXXX)", (wrongPrefixPhone as ProfileValidationResult.Error).message)

    val validWithBlankPhone = validateAndNormalizeProfileInput("তারেক রহমান", "", strings)
    assertEquals(ProfileValidationResult.Valid(name = "তারেক রহমান", phone = ""), validWithBlankPhone)

    val validWithBnDigitsPhone = validateAndNormalizeProfileInput("  রাইয়ান করিম  ", "০১৭১২৩৪৫৬৭৮", strings)
    assertEquals(ProfileValidationResult.Valid(name = "রাইয়ান করিম", phone = "01712345678"), validWithBnDigitsPhone)

    val vm = MessViewModel()
    vm.updateOwnProfile(name = "", phone = "01712345678", newPhotoUri = null, strings = strings)
    assertEquals("নাম খালি রাখা যাবে না", vm.uiState.value.profileSaveError)
    vm.clearProfileSaveError()
    assertNull(vm.uiState.value.profileSaveError)

    val authMsg = vm.formatProfileUpdateErrorMessage(NotSignedInException(), strings)
    assertTrue(authMsg.contains("লগইন"))
    val netMsg = vm.formatProfileUpdateErrorMessage(IllegalStateException("Network unavailable"), strings)
    assertEquals(strings.errorNetworkProblem, netMsg)
    val detailMsg = vm.formatProfileUpdateErrorMessage(IllegalStateException("Firestore write rejected"), strings)
    assertTrue(detailMsg.contains("Firestore write rejected"))
  }

  @Test
  fun memberCannotSaveBazarAndMealViewsAreScopedByRole() {
    val strings = stringsFor(AppLanguage.BN)
    val vm = MessViewModel()
    vm.setUserProfile(
      UserProfile(uid = "u_member", name = "সদস্য", phone = "01711111111", email = "m@example.com")
    )
    vm.saveBazarEntry(
      entryToEdit = null,
      buyerIds = listOf("u_member"),
      dateIso = "2026-12-16",
      items = "চাল, ডাল",
      amountText = "500",
      note = "",
      receiptPhotoUri = null,
      removeExistingPhoto = false,
      strings = strings,
    )
    assertEquals(strings.genericActionError, vm.uiState.value.messActionError)
    assertFalse(vm.uiState.value.isSavingBazar)

    val mgr = MessMember(
      id = "u_mgr",
      nameBn = "ম্যানেজার",
      nameEn = "Manager",
      initials = "ম",
      roomNumber = "",
      phone = "01700000001",
      isManager = true,
      totalMeals = 0.0,
      totalDeposit = 0,
      mealBill = 0,
      otherCost = 0,
    )
    val mem1 = MessMember(
      id = "u_member",
      nameBn = "সদস্য ১",
      nameEn = "Member 1",
      initials = "স১",
      roomNumber = "",
      phone = "01700000002",
      isManager = false,
      totalMeals = 0.0,
      totalDeposit = 0,
      mealBill = 0,
      otherCost = 0,
    )
    val mem2 = MessMember(
      id = "u_other",
      nameBn = "সদস্য ২",
      nameEn = "Member 2",
      initials = "স২",
      roomNumber = "",
      phone = "01700000003",
      isManager = false,
      totalMeals = 0.0,
      totalDeposit = 0,
      mealBill = 0,
      otherCost = 0,
    )

    val memberState = MessUiState(
      members = listOf(mgr, mem1, mem2),
      userProfile = UserProfile(uid = "u_member", name = "সদস্য ১", phone = "01700000002", email = "m@example.com"),
      currentMemberId = "u_member",
      currentMonthId = "2026-12",
      bazarEntries = listOf(
        BazarEntry(id = "b1", dateTextBn = "", dateTextEn = "", buyerNameBn = "ম্যানেজার", buyerNameEn = "Manager", itemsBn = "Market", itemsEn = "Market", amount = 3000, date = "2026-12-10"),
      ),
      mealRecords = listOf(
        MealRecord(id = "m1", messId = "mess1", userId = "u_mgr", date = "2026-12-10", lunch = 20.0),
        MealRecord(id = "m2", messId = "mess1", userId = "u_member", date = "2026-12-10", lunch = 10.0),
        MealRecord(id = "m3", messId = "mess1", userId = "u_other", date = "2026-12-10", lunch = 30.0),
      ),
      minimumMeal = 0,
    )
    assertEquals(UserRole.MEMBER, memberState.currentUserRole)
    assertEquals(listOf("u_member"), memberState.visibleMembersForMealViews().map { it.id })
    assertEquals(50.0, memberState.monthlyCalculation.mealRateExact, 0.001)
    assertEquals(10.0, memberState.monthlyCalculation.rowFor("u_member")?.actualMeals ?: -1.0, 0.001)
    assertEquals(500, memberState.monthlyCalculation.rowFor("u_member")?.totalBill ?: -1)

    val managerState = memberState.copy(
      userProfile = UserProfile(uid = "u_mgr", name = "ম্যানেজার", phone = "01700000001", email = "mgr@example.com"),
      currentMemberId = "u_mgr",
    )
    assertEquals(UserRole.MANAGER, managerState.currentUserRole)
    assertEquals(listOf("u_mgr", "u_member", "u_other"), managerState.visibleMembersForMealViews().map { it.id })
  }

  @Test
  fun depositDateHelpersAllowYesterdayAndBlockFutureDates() {
    val todayIso = "2026-12-18"
    val yesterdayIso = shiftIsoDate(todayIso, -1)
    val tomorrowIso = shiftIsoDate(todayIso, 1)

    assertEquals("2026-12-17", yesterdayIso)
    assertEquals("2026-12-19", tomorrowIso)
    assertFalse(isFutureIsoDate(todayIso, todayIso))
    assertFalse(isFutureIsoDate(yesterdayIso, todayIso))
    assertFalse(isFutureIsoDate("2026-11-30", todayIso))
    assertTrue(isFutureIsoDate(tomorrowIso, todayIso))
    assertTrue(isFutureIsoDate("2027-01-01", todayIso))

    val utcMillis = isoDateToUtcMillis(yesterdayIso)!!
    assertEquals(yesterdayIso, utcMillisToIsoDate(utcMillis))

    val strings = stringsFor(AppLanguage.BN)
    assertEquals("ভবিষ্যতের তারিখ দেওয়া যাবে না", strings.futureDateNotAllowedError)
  }

  @Test
  fun depositHistoryAndReceiptDisplaySortAndMonthlyTotalsUseChosenDate() {
    val todayCal = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 18, 14, 30, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val yesterdayCal = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 17, 10, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }

    // Recorded today (Dec 18), but member handed cash yesterday (Dec 17)
    val backdatedYesterday = DepositEntry(
      id = "dep_yesterday",
      messId = "mess1",
      userId = "u1",
      amount = 1000,
      method = DepositMethods.CASH,
      type = DepositTypes.DEPOSIT,
      receiptNo = "RCP-181226-1001",
      date = "2026-12-17",
      createdAtMillis = todayCal.timeInMillis,
    )
    // Recorded yesterday (Dec 17) for today? Wait: recorded Dec 17 with date Dec 17 -> same day
    val normalYesterday = DepositEntry(
      id = "dep_normal_yesterday",
      messId = "mess1",
      userId = "u1",
      amount = 500,
      method = DepositMethods.BKASH,
      type = DepositTypes.DEPOSIT,
      receiptNo = "RCP-171226-1000",
      date = "2026-12-17",
      createdAtMillis = yesterdayCal.timeInMillis,
    )
    // Recorded today (Dec 18) for Nov 30 (closed/previous month)
    val prevMonthBackdated = DepositEntry(
      id = "dep_nov",
      messId = "mess1",
      userId = "u1",
      amount = 800,
      method = DepositMethods.CASH,
      type = DepositTypes.DEPOSIT,
      receiptNo = "RCP-181226-1002",
      date = "2026-11-30",
      createdAtMillis = todayCal.timeInMillis + 1000L,
    )
    // Recorded yesterday for Dec 18? Suppose earlier entry on Dec 18
    val sameDayToday = DepositEntry(
      id = "dep_today",
      messId = "mess1",
      userId = "u1",
      amount = 1200,
      method = DepositMethods.CASH,
      type = DepositTypes.DEPOSIT,
      receiptNo = "RCP-181226-1003",
      date = "2026-12-18",
      createdAtMillis = todayCal.timeInMillis - 5000L,
    )

    // Backdated receipt/history display shows yesterday's handover date (not today's entry date)
    assertEquals("১৭ ডিসেম্বর ২০২৬", DepositLedgerCalculator.formatDisplayDateTime(backdatedYesterday))
    assertEquals("১৭ ডিসেম্বর ২০২৬", formatBengaliHandoverDate(backdatedYesterday.date))
    // Same-day entry shows date + time
    assertTrue(DepositLedgerCalculator.formatDisplayDateTime(sameDayToday).startsWith("১৮ ডিসেম্বর ২০২৬"))

    // Receipt text builder uses the chosen deposit date
    val strings = stringsFor(AppLanguage.BN)
    val shareText = buildReceiptShareText(
      messName = "আনন্দ নিবাস",
      badgeTitle = strings.receiptDetailTitle,
      receiptNo = backdatedYesterday.receiptNo,
      dateTimeText = DepositLedgerCalculator.formatDisplayDateTime(backdatedYesterday),
      memberName = "সদস্য ১",
      amountFormatted = "৳১,০০০",
      methodText = strings.methodCashLabel,
      noteText = "",
      managerName = "ম্যানেজার",
      strings = strings,
    )
    assertTrue(shareText.contains("১৭ ডিসেম্বর ২০২৬"))
    assertFalse(shareText.contains("১৮ ডিসেম্বর ২০২৬"))

    // Sorting: newest deposit date first, tie-broken by createdAtMillis descending
    val sorted = DepositLedgerCalculator.sortHistoryNewestFirst(
      listOf(prevMonthBackdated, normalYesterday, backdatedYesterday, sameDayToday),
    )
    assertEquals(
      listOf("dep_today", "dep_yesterday", "dep_normal_yesterday", "dep_nov"),
      sorted.map { it.id },
    )

    // Monthly deposit totals filter by chosen deposit date month, NOT createdAtMillis
    val allEntries = listOf(prevMonthBackdated, normalYesterday, backdatedYesterday, sameDayToday)
    assertEquals(
      2700,
      DepositLedgerCalculator.messTotalDepositsForOpenMonth(allEntries, "2026-12", emptySet()),
    )
    assertEquals(
      2700,
      DepositLedgerCalculator.memberTotalDepositsForOpenMonth("u1", allEntries, "2026-12", emptySet()),
    )
    assertEquals(
      800,
      DepositLedgerCalculator.messTotalDepositsForOpenMonth(allEntries, "2026-11", emptySet()),
    )
  }

  @Test
  fun kickMemberButtonVisibleOnlyToManagerForNonManagerMembers() {
    assertTrue(
      canShowKickMemberButton(
        viewerIsManager = true,
        viewerUserId = "mgr_1",
        targetUserId = "mem_1",
        targetIsManager = false,
      )
    )
    // Never shown on manager's own profile
    assertFalse(
      canShowKickMemberButton(
        viewerIsManager = true,
        viewerUserId = "mgr_1",
        targetUserId = "mgr_1",
        targetIsManager = true,
      )
    )
    // Never shown on any manager profile
    assertFalse(
      canShowKickMemberButton(
        viewerIsManager = true,
        viewerUserId = "mgr_1",
        targetUserId = "mgr_2",
        targetIsManager = true,
      )
    )
    // Regular member never sees it
    assertFalse(
      canShowKickMemberButton(
        viewerIsManager = false,
        viewerUserId = "mem_1",
        targetUserId = "mem_2",
        targetIsManager = false,
      )
    )
    // Blank target ID never shows it
    assertFalse(
      canShowKickMemberButton(
        viewerIsManager = true,
        viewerUserId = "mgr_1",
        targetUserId = "  ",
        targetIsManager = false,
      )
    )
  }

  @Test
  fun kickMemberDialogStringsAndGuardBehaveCorrectly() {
    val bn = stringsFor(AppLanguage.BN)
    assertEquals("মেস থেকে বের করুন", bn.kickMemberBtn)
    assertEquals("বাতিল", bn.cancelBtn)
    assertEquals("বের করুন", bn.kickMemberConfirmBtn)
    assertEquals(
      "এই সদস্য মেসের সবকিছু দেখতে পাবে না। তার আগের মিল, জমা ও হিসাবের রেকর্ড থেকে যাবে (ইতিহাস মোছা হবে না)।",
      bn.kickMemberWarningMsg,
    )

    val vm = MessViewModel()
    // Without active mess or manager role, kickMember fails safely with generic error and leaves flag false
    vm.kickMember(targetUserId = "mem_1", strings = bn)
    assertFalse(vm.uiState.value.isKickingMember)
    assertEquals(bn.genericActionError, vm.uiState.value.messActionError)
  }

  @Test
  fun notificationLogicFiltersSelfCreatedAndTracksUnreadAndFreshArrivals() {
    val nFromManager = NotificationItem(
      id = "n1",
      messId = "mess1",
      title = "বাজার যোগ করা হয়েছে — ৳500",
      body = "চাল, ডাল",
      type = NotificationTypes.BAZAR,
      createdAtMillis = 1000L,
      createdBy = "mgr_1",
    )
    val nFromOther = NotificationItem(
      id = "n2",
      messId = "mess1",
      title = "আজকের মিল দেওয়া হয়েছে",
      body = "সদস্য — ৩ মিল",
      type = NotificationTypes.MEAL,
      createdAtMillis = 2000L,
      createdBy = "mgr_2",
    )

    // Member sees both mgr_1 and mgr_2 as unread until marked read
    assertEquals(2, NotificationLogic.unreadCount(listOf(nFromManager, nFromOther), emptySet(), "mem_1"))
    assertEquals(1, NotificationLogic.unreadCount(listOf(nFromManager, nFromOther), setOf("n1"), "mem_1"))
    assertEquals(0, NotificationLogic.unreadCount(listOf(nFromManager, nFromOther), setOf("n1", "n2"), "mem_1"))

    // Manager mgr_1 does not get unread/banner alerts for notifications they created themselves
    assertEquals(1, NotificationLogic.unreadCount(listOf(nFromManager, nFromOther), emptySet(), "mgr_1"))
    val freshForMgr1 = NotificationLogic.newlyArrivedFromOthers(
      previousKnownIds = emptySet(),
      latestNotifications = listOf(nFromManager, nFromOther),
      currentUserId = "mgr_1",
    )
    assertEquals(listOf("n2"), freshForMgr1.map { it.id })

    // Already known IDs are never re-emitted as newly arrived
    val freshAfterSeen = NotificationLogic.newlyArrivedFromOthers(
      previousKnownIds = setOf("n1", "n2"),
      latestNotifications = listOf(nFromManager, nFromOther),
      currentUserId = "mem_1",
    )
    assertTrue(freshAfterSeen.isEmpty())
  }

  @Test
  fun ownAccountSnapshotWorksForBothManagerAndMemberAndZeroesWhenMonthClosed() {
    val manager = MessMember(
      id = "mgr_1",
      nameBn = "ম্যানেজার",
      nameEn = "Manager",
      initials = "ম",
      roomNumber = "",
      phone = "",
      isManager = true,
      walletDelta = 400,
      totalMeals = 12.0,
      totalDeposit = 2000,
      mealBill = 0,
      otherCost = 0,
    )
    val member = MessMember(
      id = "mem_1",
      nameBn = "সদস্য",
      nameEn = "Member",
      initials = "স",
      roomNumber = "",
      phone = "",
      isManager = false,
      walletDelta = -250,
      totalMeals = 8.0,
      totalDeposit = 1000,
      mealBill = 0,
      otherCost = 0,
    )
    val calc = MonthlyCalculationCalculator.compute(
      monthId = "2026-12",
      members = listOf(manager, member),
      mealRecords = listOf(
        MealRecord(id = "r1", messId = "m1", userId = "mgr_1", date = "2026-12-05", breakfast = 4.0, lunch = 4.0, dinner = 4.0),
        MealRecord(id = "r2", messId = "m1", userId = "mem_1", date = "2026-12-05", breakfast = 3.0, lunch = 3.0, dinner = 2.0),
      ),
      bazarEntries = listOf(
        BazarEntry(id = "b1", dateTextBn = "", dateTextEn = "", buyerNameBn = "ম্যানেজার", buyerNameEn = "Manager", itemsBn = "Market", itemsEn = "Market", amount = 3000, date = "2026-12-05"),
      ),
      extraExpenses = emptyList(),
      minimumMeal = 30,
    )

    val mgrSnapshot = OwnAccountCalculator.compute(
      member = manager,
      currentMemberId = "mgr_1",
      isCurrentMonthClosed = false,
      calculation = calc,
      hasPendingSettlement = false,
    )
    assertEquals(400, mgrSnapshot.balance)
    assertEquals(2000, mgrSnapshot.totalDeposits)
    assertEquals(12.0, mgrSnapshot.actualMeals, 0.001)
    assertEquals(1500, mgrSnapshot.estimatedBill)

    val memSnapshot = OwnAccountCalculator.compute(
      member = member,
      currentMemberId = "mem_1",
      isCurrentMonthClosed = false,
      calculation = calc,
      hasPendingSettlement = true,
    )
    assertEquals(-250, memSnapshot.balance)
    assertEquals(1000, memSnapshot.totalDeposits)
    assertEquals(8.0, memSnapshot.actualMeals, 0.001)
    assertEquals(1500, memSnapshot.estimatedBill)
    assertTrue(memSnapshot.hasPendingSettlement)

    val closedSnapshot = OwnAccountCalculator.compute(
      member = manager,
      currentMemberId = "mgr_1",
      isCurrentMonthClosed = true,
      calculation = calc,
      hasPendingSettlement = false,
    )
    assertEquals(0, closedSnapshot.balance)
    assertEquals(0, closedSnapshot.totalDeposits)
    assertEquals(0.0, closedSnapshot.actualMeals, 0.001)
    assertEquals(0, closedSnapshot.estimatedBill)
  }

  @Test
  fun noticeGuardsAndPermissionStringsMatchRequirements() {
    val bn = stringsFor(AppLanguage.BN)
    assertEquals("নোটিশ", bn.noticesScreenTitle)
    assertEquals("নতুন নোটিশ", bn.newNoticeBtn)
    assertEquals("নোটিফিকেশন", bn.notificationsScreenTitle)
    assertEquals("আমার হিসাব", bn.myAccountTitle)
    assertEquals(
      "নোটিফিকেশন পেতে অনুমতি দিন — ম্যানেজার কিছু করলেই জানতে পারবেন",
      bn.notificationPermissionMessage,
    )

    val vm = MessViewModel()
    vm.createNotice("Title", "Body", bn)
    assertEquals(bn.genericActionError, vm.uiState.value.messActionError)

    vm.deleteNotice("n1", bn)
    assertEquals(bn.genericActionError, vm.uiState.value.messActionError)
  }

  @Test
  fun bazarItemHelperTogglesPresetsAndPreservesManualItems() {
    assertEquals(18, BazarItemHelper.PRESET_ITEMS.size)
    assertTrue(BazarItemHelper.PRESET_ITEMS.containsAll(listOf("চাল", "ডাল", "তেল", "লবণ", "মরিচ", "হলুদ", "পেঁয়াজ", "রসুন", "আদা", "আলু", "ডিম", "মাছ", "মাংস", "মুরগি", "সবজি", "চিনি", "আটা", "সাবান")))

    var text = ""
    text = BazarItemHelper.togglePresetItem(text, "চাল")
    assertEquals("চাল", text)
    assertTrue(BazarItemHelper.isPresetSelected(text, "চাল"))
    assertFalse(BazarItemHelper.isPresetSelected(text, "ডাল"))

    text = BazarItemHelper.togglePresetItem(text, "ডাল")
    assertEquals("চাল, ডাল", text)
    text = BazarItemHelper.togglePresetItem(text, "তেল")
    assertEquals("চাল, ডাল, তেল", text)

    // Combine seamlessly with manually typed items
    text = "$text, ধনিয়া পাতা"
    assertTrue(BazarItemHelper.isPresetSelected(text, "ডাল"))
    text = BazarItemHelper.togglePresetItem(text, "ডাল")
    assertEquals("চাল, তেল, ধনিয়া পাতা", text)
    assertFalse(BazarItemHelper.isPresetSelected(text, "ডাল"))
  }

  @Test
  fun bazarEntryResolvesMultipleBuyersAndFallsBackToLegacySingleBuyer() {
    val m1 = MessMember(id = "u1", nameBn = "তারেক", nameEn = "Tareq", initials = "ত", roomNumber = "", phone = "", totalMeals = 0.0, totalDeposit = 0, mealBill = 0, otherCost = 0)
    val m2 = MessMember(id = "u2", nameBn = "রাইয়ান", nameEn = "Raiyan", initials = "র", roomNumber = "", phone = "", totalMeals = 0.0, totalDeposit = 0, mealBill = 0, otherCost = 0)
    val m3 = MessMember(id = "u3", nameBn = "পাভেল", nameEn = "Pavel", initials = "প", roomNumber = "", phone = "", totalMeals = 0.0, totalDeposit = 0, mealBill = 0, otherCost = 0)
    val membersById = mapOf("u1" to m1, "u2" to m2, "u3" to m3)

    // Multi-buyer entry (3+ buyers, no max limit)
    val multiBuyer = BazarEntry(
      id = "b1",
      dateTextBn = "",
      dateTextEn = "",
      buyerNameBn = "তারেক",
      buyerNameEn = "Tareq",
      itemsBn = "চাল, ডাল",
      itemsEn = "চাল, ডাল",
      amount = 800,
      buyerId = "u1",
      buyerIds = listOf("u1", "u2", "u3"),
      buyerNames = listOf("পুরোনো নাম ১", "পুরোনো নাম ২", "পুরোনো নাম ৩"),
    )
    assertEquals(listOf("u1", "u2", "u3"), multiBuyer.resolvedBuyerIds())
    assertEquals(listOf("তারেক", "রাইয়ান", "পাভেল"), multiBuyer.resolvedBuyerNames(membersById, isBn = true))
    assertEquals(listOf("Tareq", "Raiyan", "Pavel"), multiBuyer.resolvedBuyerNames(membersById, isBn = false))

    // Stored buyerNames fallback when members have left
    assertEquals(listOf("পুরোনো নাম ১", "পুরোনো নাম ২", "পুরোনো নাম ৩"), multiBuyer.resolvedBuyerNames(emptyMap(), isBn = true))

    // Legacy single-buyer entry without buyerIds/buyerNames
    val legacy = BazarEntry(
      id = "b2",
      dateTextBn = "",
      dateTextEn = "",
      buyerNameBn = "রাইয়ান",
      buyerNameEn = "Raiyan",
      itemsBn = "ডিম",
      itemsEn = "ডিম",
      amount = 150,
      buyerId = "u2",
    )
    assertEquals(listOf("u2"), legacy.resolvedBuyerIds())
    assertEquals(listOf("রাইয়ান"), legacy.resolvedBuyerNames(emptyMap(), isBn = true))
  }

  @Test
  fun notificationLogicScopesTargetedBuyerNotificationsStrictlyToTargetUser() {
    val broadcast = NotificationItem(
      id = "n_all",
      messId = "mess1",
      title = "বাজার যোগ করা হয়েছে — ৳500",
      body = "চাল, ডাল",
      type = NotificationTypes.BAZAR,
      createdAtMillis = 1000L,
      createdBy = "mgr_1",
      targetUserId = "",
    )
    val targetedToManager = NotificationItem(
      id = "n_mgr",
      messId = "mess1",
      title = "আজকের বাজার",
      body = "তুমি আজ এই বাজারটা করেছো — ৳500 (চাল, ডাল)",
      type = NotificationTypes.BAZAR,
      createdAtMillis = 1001L,
      createdBy = "mgr_1",
      targetUserId = "mgr_1",
    )
    val targetedToMember = NotificationItem(
      id = "n_mem1",
      messId = "mess1",
      title = "আজকের বাজার",
      body = "তুমি আজ এই বাজারটা করেছো — ৳500 (চাল, ডাল)",
      type = NotificationTypes.BAZAR,
      createdAtMillis = 1002L,
      createdBy = "mgr_1",
      targetUserId = "mem_1",
    )
    val all = listOf(broadcast, targetedToManager, targetedToMember)

    // Buyer who is also the creating manager sees broadcast + own targeted notice (not mem_1's)
    assertEquals(listOf("n_all", "n_mgr"), NotificationLogic.visibleToUser(all, "mgr_1").map { it.id })
    assertEquals(1, NotificationLogic.unreadCount(all, emptySet(), "mgr_1"))
    assertEquals(
      listOf("n_mgr"),
      NotificationLogic.newlyArrivedFromOthers(emptySet(), all, "mgr_1").map { it.id },
    )

    // Selected member buyer sees broadcast + own targeted notice
    assertEquals(listOf("n_all", "n_mem1"), NotificationLogic.visibleToUser(all, "mem_1").map { it.id })
    assertEquals(2, NotificationLogic.unreadCount(all, emptySet(), "mem_1"))
    assertEquals(
      listOf("n_all", "n_mem1"),
      NotificationLogic.newlyArrivedFromOthers(emptySet(), all, "mem_1").map { it.id },
    )

    // Bystander member sees only broadcast, never targeted buyer notifications
    assertEquals(listOf("n_all"), NotificationLogic.visibleToUser(all, "mem_2").map { it.id })
    assertEquals(1, NotificationLogic.unreadCount(all, emptySet(), "mem_2"))
    assertEquals(
      listOf("n_all"),
      NotificationLogic.newlyArrivedFromOthers(emptySet(), all, "mem_2").map { it.id },
    )
  }

  @Test
  fun dueReminderFormattingAndNonManagerGuardWorkCorrectly() {
    val cal = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 22, 10, 0, 0)
    }
    assertEquals("২২ ডিসেম্বর", formatBengaliDayMonth(cal.timeInMillis))
    assertEquals("", formatBengaliDayMonth(null))
    assertEquals("", formatBengaliDayMonth(0L))

    val bn = stringsFor(AppLanguage.BN)
    assertEquals("রিমাইন্ডার পাঠান", bn.sendDueReminderBtn)
    assertEquals("শেষ রিমাইন্ডার", bn.lastReminderPrefix)
    assertEquals("বকেয়া রিমাইন্ডার", bn.dueReminderTitle)

    val vm = MessViewModel()
    vm.sendDueReminder(
      settlement = SettlementEntry(id = "m1_2026-12_u1", messId = "m1", userId = "u1", result = -450),
      strings = bn,
    )
    assertEquals(bn.genericActionError, vm.uiState.value.messActionError)
    assertNull(vm.uiState.value.sendingReminderSettlementId)
  }

  @Test
  fun perMemberBazarTotalsSplitEquallyFilterByMonthAndRespectPrivacy() {
    val members = listOf(
      MessMember(
        id = "m_mgr", nameBn = "ম্যানেজার", nameEn = "Manager", initials = "ম",
        roomNumber = "1", phone = "", isManager = true,
        totalMeals = 0.0, totalDeposit = 0, mealBill = 0,
      ),
      MessMember(
        id = "m_a", nameBn = "আরিফ", nameEn = "Arif", initials = "আ",
        roomNumber = "2", phone = "", isManager = false,
        totalMeals = 0.0, totalDeposit = 0, mealBill = 0,
      ),
      MessMember(
        id = "m_b", nameBn = "হাসান", nameEn = "Hasan", initials = "হা",
        roomNumber = "3", phone = "", isManager = false,
        totalMeals = 0.0, totalDeposit = 0, mealBill = 0,
      ),
    )

    val entries = listOf(
      // Single buyer (legacy buyerId only)
      BazarEntry(
        id = "b1", dateTextBn = "", dateTextEn = "", buyerNameBn = "আরিফ", buyerNameEn = "Arif",
        itemsBn = "চাল", itemsEn = "Rice", amount = 500, buyerId = "m_a", date = "2026-12-05",
      ),
      // Two buyers: 1080 / 2 = 540 each
      BazarEntry(
        id = "b2", dateTextBn = "", dateTextEn = "", buyerNameBn = "আরিফ, হাসান", buyerNameEn = "Arif, Hasan",
        itemsBn = "মাছ, সবজি", itemsEn = "Fish, Veg", amount = 1080,
        buyerIds = listOf("m_a", "m_b"), date = "2026-12-10",
      ),
      // Three buyers: 1000 / 3 = 333.333... each
      BazarEntry(
        id = "b3", dateTextBn = "", dateTextEn = "", buyerNameBn = "সবাই", buyerNameEn = "All",
        itemsBn = "ডাল, তেল", itemsEn = "Lentil, Oil", amount = 1000,
        buyerIds = listOf("m_mgr", "m_a", "m_b"), date = "2026-12-15",
      ),
      // Previous month entry must be excluded
      BazarEntry(
        id = "b_old", dateTextBn = "", dateTextEn = "", buyerNameBn = "ম্যানেজার", buyerNameEn = "Manager",
        itemsBn = "পুরোনো বাজার", itemsEn = "Old", amount = 900,
        buyerIds = listOf("m_mgr"), date = "2026-11-28",
      ),
    )

    // Monthly raw total stays equal to sum of current-month entries (500 + 1080 + 1000 = 2580)
    val monthEntries = BazarMemberSummaryCalculator.entriesForMonth(entries, "2026-12")
    assertEquals(2580, monthEntries.sumOf { it.amount })

    // Manager sees all active members sorted by highest total first
    val managerView = BazarMemberSummaryCalculator.compute(
      monthId = "2026-12",
      members = members,
      bazarEntries = entries,
      isManager = true,
      currentUserId = "m_mgr",
    )
    assertEquals(listOf("m_a", "m_b", "m_mgr"), managerView.map { it.memberId })
    assertEquals(1373.33, managerView[0].totalAmountExact, 0.01)
    assertEquals(3, managerView[0].entryCount)
    assertEquals(873.33, managerView[1].totalAmountExact, 0.01)
    assertEquals(2, managerView[1].entryCount)
    assertEquals(333.33, managerView[2].totalAmountExact, 0.01)
    assertEquals(1, managerView[2].entryCount)

    // Regular member sees ONLY their own row
    val memberView = BazarMemberSummaryCalculator.compute(
      monthId = "2026-12",
      members = members,
      bazarEntries = entries,
      isManager = false,
      currentUserId = "m_b",
    )
    assertEquals(1, memberView.size)
    assertEquals("m_b", memberView.first().memberId)
    assertEquals(873.33, memberView.first().totalAmountExact, 0.01)
    assertEquals(2, memberView.first().entryCount)

    // Formatting: even splits show whole taka, fractional splits show 2 decimals
    assertEquals("৳540", formatTakaExact(540.0))
    assertEquals("৳333.33", formatTakaExact(1000.0 / 3.0))
    assertEquals("৳0", formatTakaExact(0.0))

    // Zero-entry active member still shows for manager
    val emptyMonth = BazarMemberSummaryCalculator.compute(
      monthId = "2027-01",
      members = members,
      bazarEntries = entries,
      isManager = true,
      currentUserId = "m_mgr",
    )
    assertEquals(3, emptyMonth.size)
    assertTrue(emptyMonth.all { it.totalAmountExact == 0.0 && it.entryCount == 0 })

    // "আমার বাজার" (My Bazar) for member m_b: only own current-month entries, newest first, equal split
    val memberBEntries = BazarMemberSummaryCalculator.myEntriesForMonth(
      monthId = "2026-12",
      currentUserId = "m_b",
      bazarEntries = entries,
    )
    assertEquals(listOf("b3", "b2"), memberBEntries.map { it.entry.id })
    assertEquals(333.33, memberBEntries[0].shareAmountExact, 0.01)
    assertTrue(memberBEntries[0].isShared)
    assertEquals(3, memberBEntries[0].buyerCount)
    assertEquals(540.0, memberBEntries[1].shareAmountExact, 0.01)
    assertTrue(memberBEntries[1].isShared)
    assertEquals(2, memberBEntries[1].buyerCount)
    assertEquals(873.33, memberBEntries.sumOf { it.shareAmountExact }, 0.01)

    // "আমার বাজার" (My Bazar) for manager: only manager's own current-month entries (b_old excluded)
    val managerOwnEntries = BazarMemberSummaryCalculator.myEntriesForMonth(
      monthId = "2026-12",
      currentUserId = "m_mgr",
      bazarEntries = entries,
    )
    assertEquals(listOf("b3"), managerOwnEntries.map { it.entry.id })
    assertEquals(333.33, managerOwnEntries.sumOf { it.shareAmountExact }, 0.01)

    // Single buyer entry is not marked shared
    val memberAEntries = BazarMemberSummaryCalculator.myEntriesForMonth(
      monthId = "2026-12",
      currentUserId = "m_a",
      bazarEntries = entries,
    )
    val b1Item = memberAEntries.first { it.entry.id == "b1" }
    assertEquals(500.0, b1Item.shareAmountExact, 0.01)
    assertEquals(false, b1Item.isShared)
    assertEquals(1373.33, memberAEntries.sumOf { it.shareAmountExact }, 0.01)

    // Month selector shifting across year boundary
    assertEquals("2026-11", com.example.ui.strings.shiftMonthId("2026-12", -1))
    assertEquals("2027-01", com.example.ui.strings.shiftMonthId("2026-12", 1))
    assertEquals("2025-12", com.example.ui.strings.shiftMonthId("2026-01", -1))
  }

  @Test
  fun mealOffBlockingSanitizationAndDateRulesWorkCorrectly() {
    val member = MessMember(
      id = "m_sayim", nameBn = "Sayim", nameEn = "Sayim", initials = "SA",
      roomNumber = "1", phone = "", isManager = false,
      totalMeals = 0.0, totalDeposit = 0, mealBill = 0,
      permanentMealOff = listOf(MealOffSlots.BREAKFAST),
    )
    val offEntries = listOf(
      MealOffEntry(
        id = "m1_2026-12-23_m_sayim",
        userId = "m_sayim",
        messId = "m1",
        date = "2026-12-23",
        mealsOff = listOf(MealOffSlots.LUNCH),
      ),
    )

    // Date validation: only today or future allowed
    assertFalse(MealOffHelper.isDateAllowedForOff("2026-12-21", "2026-12-22"))
    assertTrue(MealOffHelper.isDateAllowedForOff("2026-12-22", "2026-12-22"))
    assertTrue(MealOffHelper.isDateAllowedForOff("2026-12-23", "2026-12-22"))

    // Permanent breakfast off applies every day
    assertEquals(
      MealOffReason.PERMANENT,
      MealOffHelper.mealOffReason(member, offEntries, member.id, "2026-12-10", MealSlot.BREAKFAST),
    )
    assertEquals(
      MealOffReason.PERMANENT,
      MealOffHelper.mealOffReason(member, offEntries, member.id, "2026-12-23", MealSlot.BREAKFAST),
    )

    // Temporary lunch off applies ONLY on 2026-12-23
    assertEquals(
      MealOffReason.TEMPORARY,
      MealOffHelper.mealOffReason(member, offEntries, member.id, "2026-12-23", MealSlot.LUNCH),
    )
    assertNull(
      MealOffHelper.mealOffReason(member, offEntries, member.id, "2026-12-24", MealSlot.LUNCH),
    )

    // Dinner and guest remain allowed on 2026-12-23
    assertNull(
      MealOffHelper.mealOffReason(member, offEntries, member.id, "2026-12-23", MealSlot.DINNER),
    )
    assertNull(
      MealOffHelper.mealOffReason(member, offEntries, member.id, "2026-12-23", MealSlot.GUEST),
    )

    // Sanitization zeroes off meals so they are never counted or charged
    val rawRecord = MealRecord(
      id = "r1", messId = "m1", userId = "m_sayim", date = "2026-12-23",
      breakfast = 1.0, lunch = 1.0, dinner = 1.0, guest = 1.0,
    )
    val sanitized = MealOffHelper.sanitizeRecord(rawRecord, member, offEntries)
    assertEquals(0.0, sanitized.breakfast, 0.001)
    assertEquals(0.0, sanitized.lunch, 0.001)
    assertEquals(1.0, sanitized.dinner, 0.001)
    assertEquals(1.0, sanitized.guest, 0.001)
    assertEquals(2.0, sanitized.total, 0.001)

    // Labels format nicely in Bengali
    assertEquals(
      "সকালের নাস্তা, দুপুরের খাবার",
      MealOffHelper.formatMealsLabelBn(listOf(MealOffSlots.LUNCH, MealOffSlots.BREAKFAST)),
    )
  }

  @Test
  fun liveUserProfileSyncsEverywhereWithoutRewritingHistory() {
    val vm = MessViewModel()
    val staleMembers = listOf(
      MessMember(
        id = "mgr",
        nameBn = "Old Manager",
        nameEn = "Old Manager",
        initials = "OM",
        roomNumber = "",
        phone = "01700000001",
        photoUrl = "https://example.com/old_mgr.jpg",
        isManager = true,
        totalMeals = 0.0,
        totalDeposit = 0,
        mealBill = 0,
      ),
      MessMember(
        id = "mem1",
        nameBn = "Old Member",
        nameEn = "Old Member",
        initials = "OM",
        roomNumber = "",
        phone = "01700000002",
        photoUrl = "https://example.com/old_mem.jpg",
        isManager = false,
        totalMeals = 0.0,
        totalDeposit = 0,
        mealBill = 0,
      ),
    )

    val liveSnapshots = mapOf(
      "mgr" to com.example.data.UserPhotoSnapshot(
        name = "New Manager",
        phone = "01799999991",
        photoData = "data:image/jpeg;base64,/9j/mgrnew==",
        photoUrl = "",
        userExists = true,
      ),
      "mem1" to com.example.data.UserPhotoSnapshot(
        name = "New Member",
        phone = "",
        photoData = "data:image/jpeg;base64,/9j/memnew==",
        photoUrl = "",
        userExists = true,
      ),
    )

    val merged = vm.applyUserSnapshotsToMembers(staleMembers, liveSnapshots)
    val liveMgr = merged.first { it.id == "mgr" }
    val liveMem = merged.first { it.id == "mem1" }

    // Live users/{uid} name, initials, phone, photoData, and cleared photoUrl strictly win
    assertEquals("New Manager", liveMgr.nameBn)
    assertEquals("New Manager", liveMgr.nameEn)
    assertEquals("NM", liveMgr.initials)
    assertEquals("01799999991", liveMgr.phone)
    assertEquals("data:image/jpeg;base64,/9j/mgrnew==", liveMgr.photoData)
    assertEquals("", liveMgr.photoUrl)

    assertEquals("New Member", liveMem.nameBn)
    assertEquals("New Member", liveMem.nameEn)
    assertEquals("NM", liveMem.initials)
    assertEquals("", liveMem.phone)
    assertEquals("data:image/jpeg;base64,/9j/memnew==", liveMem.photoData)
    assertEquals("", liveMem.photoUrl)

    // Bazar buyer names resolve from live merged members
    val bazarEntry = BazarEntry(
      id = "b1",
      dateTextBn = "",
      dateTextEn = "",
      buyerNameBn = "Old Member",
      buyerNameEn = "Old Member",
      itemsBn = "চাল",
      itemsEn = "Rice",
      amount = 500,
      buyerId = "mem1",
      buyerIds = listOf("mem1", "mgr"),
      buyerNames = listOf("Old Member", "Old Manager"),
    )
    assertEquals(
      listOf("New Member", "New Manager"),
      bazarEntry.resolvedBuyerNames(merged.associateBy { it.id }, isBn = true),
    )

    // Live notice author resolves to live manager name (and falls back to snapshot only if author left)
    val liveAuthor = com.example.model.LiveProfileHelper.resolveNoticeAuthorName(
      createdBy = "mgr",
      fallbackSnapshotName = "Old Manager",
      members = merged,
      currentUserId = "mem1",
      currentUserDisplayName = "New Member",
      isBn = true,
      defaultLabel = "ম্যানেজার",
    )
    assertEquals("New Manager", liveAuthor)

    val selfAuthor = com.example.model.LiveProfileHelper.resolveNoticeAuthorName(
      createdBy = "mgr",
      fallbackSnapshotName = "Old Manager",
      members = staleMembers,
      currentUserId = "mgr",
      currentUserDisplayName = "New Manager Self",
      isBn = true,
      defaultLabel = "ম্যানেজার",
    )
    assertEquals("New Manager Self", selfAuthor)

    val formerAuthor = com.example.model.LiveProfileHelper.resolveNoticeAuthorName(
      createdBy = "former_mgr",
      fallbackSnapshotName = "Past Manager",
      members = merged,
      currentUserId = "mem1",
      currentUserDisplayName = "New Member",
      isBn = true,
      defaultLabel = "ম্যানেজার",
    )
    assertEquals("Past Manager", formerAuthor)

    // History records keep their snapshot names untouched
    val historicalReport = MonthlyReport(
      id = "rep_2026_11",
      messId = "m1",
      month = "2026-11",
      createdByName = "Old Manager",
      members = listOf(MonthlyReportMember(userId = "mem1", userName = "Old Member")),
    )
    assertEquals("Old Manager", historicalReport.createdByName)
    assertEquals("Old Member", historicalReport.members.first().userName)
  }

  @Test
  fun mealOffCutoffHelperValidatesTimeAndEnforcesTodayCutoffOnly() {
    assertTrue(com.example.model.MealOffCutoffHelper.isValidTime(""))
    assertTrue(com.example.model.MealOffCutoffHelper.isValidTime("07:30"))
    assertTrue(com.example.model.MealOffCutoffHelper.isValidTime("23:59"))
    assertFalse(com.example.model.MealOffCutoffHelper.isValidTime("24:00"))
    assertFalse(com.example.model.MealOffCutoffHelper.isValidTime("7:30"))

    // Before cutoff on today -> not passed
    assertFalse(
      com.example.model.MealOffCutoffHelper.isSlotCutoffPassed(
        dateIso = "2026-12-30",
        todayIso = "2026-12-30",
        cutoffHHmm = "10:30",
        currentHour = 10,
        currentMinute = 29,
      )
    )
    // At or after cutoff on today -> passed
    assertTrue(
      com.example.model.MealOffCutoffHelper.isSlotCutoffPassed(
        dateIso = "2026-12-30",
        todayIso = "2026-12-30",
        cutoffHHmm = "10:30",
        currentHour = 10,
        currentMinute = 30,
      )
    )
    // Future date -> never blocked even late in the day
    assertFalse(
      com.example.model.MealOffCutoffHelper.isSlotCutoffPassed(
        dateIso = "2026-12-31",
        todayIso = "2026-12-30",
        cutoffHHmm = "10:30",
        currentHour = 23,
        currentMinute = 0,
      )
    )
  }

  @Test
  fun trendChartHelperAggregatesDailyBazarSpendingSortedByDate() {
    val entries = listOf(
      BazarEntry(id = "b1", dateTextBn = "", dateTextEn = "", buyerNameBn = "", buyerNameEn = "", itemsBn = "", itemsEn = "", amount = 450, date = "2026-12-12"),
      BazarEntry(id = "b2", dateTextBn = "", dateTextEn = "", buyerNameBn = "", buyerNameEn = "", itemsBn = "", itemsEn = "", amount = 300, date = "2026-12-05"),
      BazarEntry(id = "b3", dateTextBn = "", dateTextEn = "", buyerNameBn = "", buyerNameEn = "", itemsBn = "", itemsEn = "", amount = 250, date = "2026-12-12"),
      BazarEntry(id = "b4", dateTextBn = "", dateTextEn = "", buyerNameBn = "", buyerNameEn = "", itemsBn = "", itemsEn = "", amount = 900, date = "2026-11-28"),
    )
    val decPoints = com.example.model.TrendChartHelper.dailyBazarPointsForMonth(entries, "2026-12")
    assertEquals(2, decPoints.size)
    assertEquals("2026-12-05", decPoints[0].dateIso)
    assertEquals("5", decPoints[0].dayLabel)
    assertEquals(300, decPoints[0].amount)
    assertEquals("2026-12-12", decPoints[1].dateIso)
    assertEquals("12", decPoints[1].dayLabel)
    assertEquals(700, decPoints[1].amount)
  }

  @Test
  fun monthlyReportRetentionKeepsTwelveMonthsAndMarksOlderThanOneYearExpired() {
    val policy = com.example.model.MonthlyReportRetentionPolicy
    val now = 1_800_000_000_000L
    val oneDayMs = 24L * 60L * 60L * 1000L

    // Create 13 monthly reports from 2025-12 through 2026-12
    val months = listOf(
      "2025-12", "2026-01", "2026-02", "2026-03", "2026-04", "2026-05",
      "2026-06", "2026-07", "2026-08", "2026-09", "2026-10", "2026-11", "2026-12",
    )
    val reports = months.mapIndexed { idx, month ->
      val ageDays = if (month == "2025-12") 366L else (months.size - 1 - idx) * 28L
      MonthlyReport(
        id = "m1_$month",
        messId = "m1",
        month = month,
        createdAtMillis = now - ageDays * oneDayMs,
      )
    }

    val (retained, expired) = policy.partition(
      reports = reports,
      referenceMonth = "2026-12",
      nowMillis = now,
    )

    assertEquals(12, retained.size)
    assertEquals("2026-12", retained.first().month)
    assertEquals("2026-01", retained.last().month)
    assertEquals(listOf("m1_2025-12"), expired.map { it.id })
    assertTrue(policy.isEligibleForFirestoreDelete(expired.first(), now))
    assertFalse(policy.isEligibleForFirestoreDelete(retained.last(), now))

    // Report older than 12 calendar months without timestamp is also expired from UI retention
    val staleNoTimestamp = MonthlyReport(id = "m1_2025-10", messId = "m1", month = "2025-10", createdAtMillis = null)
    assertTrue(policy.isExpiredByAge(staleNoTimestamp, referenceMonth = "2026-12", nowMillis = now))
    assertFalse(policy.isEligibleForFirestoreDelete(staleNoTimestamp, now))
  }

  @Test
  fun mealRateGraphHelperCombinesClosedReportsAndLiveCurrentMonth() {
    val closed = listOf(
      MonthlyReport(id = "m1_2026-10", messId = "m1", month = "2026-10", totalBazar = 6000, totalMeals = 100.0, mealRate = 60.0),
      MonthlyReport(id = "m1_2026-11", messId = "m1", month = "2026-11", totalBazar = 7500, totalMeals = 120.0, mealRate = 62.5),
    )
    val openSummary = com.example.model.MonthlyCalculationSummary(
      monthId = "2026-12",
      totalBazar = 4200,
      totalActualMeals = 60.0,
      totalChargeableMeals = 60.0,
      mealRateExact = 70.0,
      totalExtraExpenses = 0,
      memberRows = emptyList(),
    )

    val livePoints = com.example.model.MealRateGraphHelper.buildPoints(
      monthlyReports = closed,
      currentMonthId = "2026-12",
      isCurrentMonthClosed = false,
      currentCalculation = openSummary,
    )
    assertEquals(3, livePoints.size)
    assertEquals("2026-10", livePoints[0].monthId)
    assertFalse(livePoints[0].isLiveCurrentMonth)
    assertEquals("2026-12", livePoints[2].monthId)
    assertTrue(livePoints[2].isLiveCurrentMonth)
    assertEquals(70.0, livePoints[2].mealRate, 0.001)

    // If current month is already closed, do not duplicate it as a live point
    val closedPoints = com.example.model.MealRateGraphHelper.buildPoints(
      monthlyReports = closed + MonthlyReport(id = "m1_2026-12", messId = "m1", month = "2026-12", totalBazar = 4200, totalMeals = 60.0, mealRate = 70.0),
      currentMonthId = "2026-12",
      isCurrentMonthClosed = true,
      currentCalculation = openSummary,
    )
    assertEquals(3, closedPoints.size)
    assertFalse(closedPoints.last().isLiveCurrentMonth)
  }

  @Test
  fun mandatoryAppUpdateEvaluatorBlocksOlderVersionsWithValidUrlAndAllowsUpdatedVersions() {
    assertFalse(AppUpdateEvaluator.isMandatoryUpdateRequired(null, currentVersionCode = 1))

    val sameVersion = AppUpdateConfig(
      latestVersionCode = 1,
      latestVersionName = "1.0",
      downloadUrl = "https://drive.google.com/file/d/abc/view",
      forceUpdate = true,
    )
    assertFalse(AppUpdateEvaluator.isMandatoryUpdateRequired(sameVersion, currentVersionCode = 1))

    val invalidUrlUpdate = AppUpdateConfig(
      latestVersionCode = 2,
      latestVersionName = "1.1",
      downloadUrl = "not-a-url",
      forceUpdate = true,
    )
    assertFalse(AppUpdateEvaluator.isMandatoryUpdateRequired(invalidUrlUpdate, currentVersionCode = 1))

    val validMandatory = AppUpdateConfig(
      latestVersionCode = 2,
      latestVersionName = "1.1",
      minRequiredVersionCode = 2,
      downloadUrl = "https://drive.google.com/file/d/abc/view",
      forceUpdate = true,
    )
    assertTrue(AppUpdateEvaluator.isMandatoryUpdateRequired(validMandatory, currentVersionCode = 1))
    assertFalse(AppUpdateEvaluator.isMandatoryUpdateRequired(validMandatory, currentVersionCode = 2))

    // Even if forceUpdate flag is omitted/false, minRequiredVersionCode > current still enforces update
    val minVersionFallback = AppUpdateConfig(
      latestVersionCode = 3,
      latestVersionName = "1.2",
      minRequiredVersionCode = 2,
      downloadUrl = "https://drive.google.com/file/d/xyz/view",
      forceUpdate = false,
    )
    assertTrue(MessUiState(appUpdateConfig = minVersionFallback).isMandatoryUpdateRequired(1))
    assertFalse(MessUiState(appUpdateConfig = minVersionFallback).isMandatoryUpdateRequired(2))
    assertFalse(MessUiState(appUpdateConfig = minVersionFallback).isMandatoryUpdateRequired(3))
  }
}



