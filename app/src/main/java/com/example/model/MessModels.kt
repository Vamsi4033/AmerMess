package com.example.model

import com.example.ui.strings.formatBengaliDateTime
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatIsoDateFromMillis

enum class AppLanguage {
  BN,
  EN,
}

enum class UserRole {
  MANAGER,
  MEMBER,
}

data class UserProfile(
  val uid: String = "",
  val name: String = "",
  val phone: String = "",
  val email: String = "",
  val photoUrl: String = "",
  val photoData: String = "",
  val activeMessId: String = "",
) {
  fun resolvedPhoto(): String = photoData.trim().ifEmpty { photoUrl.trim() }
}

data class RealMessInfo(
  val id: String = "",
  val name: String = "",
  val area: String = "",
  val createdBy: String = "",
  val inviteCode: String = "",
  val inviteCodeActive: Boolean = true,
  val minimumMeal: Int = 0,
)

data class UserJoinRequestStatus(
  val requestId: String = "",
  val messId: String = "",
  val status: String = "",
  val updatedAtMillis: Long = 0L,
)

enum class MealSlot {
  BREAKFAST,
  LUNCH,
  DINNER,
  GUEST,
}

enum class ActivityType {
  MEAL,
  BAZAR,
  DEPOSIT,
}

data class MemberFullProfile(
  val userId: String = "",
  val name: String = "",
  val phone: String = "",
  val email: String = "",
  val photoUrl: String = "",
  val photoData: String = "",
  val initials: String = "",
  val isManager: Boolean = false,
  val joinedAtMillis: Long? = null,
) {
  fun resolvedPhoto(): String = photoData.trim().ifEmpty { photoUrl.trim() }
}

sealed interface MemberProfileUiState {
  data object Loading : MemberProfileUiState
  data class Success(val profile: MemberFullProfile) : MemberProfileUiState
  data class Error(val message: String) : MemberProfileUiState
}

object DepositTypes {
  const val DEPOSIT = "deposit"
  const val DEDUCTION = "deduction"
  const val REVERSAL = "reversal"
  const val SETTLEMENT = "settlement"
  const val SETTLEMENT_CLEAR = "settlement_clear"
}

object DepositMethods {
  const val CASH = "cash"
  const val BKASH = "bkash"
  const val NAGAD = "nagad"
  const val BANK = "bank"
}

data class DepositEntry(
  val id: String = "",
  val messId: String = "",
  val userId: String = "",
  val amount: Int = 0,
  val method: String = "",
  val note: String = "",
  val recordedBy: String = "",
  val type: String = DepositTypes.DEPOSIT,
  val relatedDepositId: String = "",
  val receiptNo: String = "",
  val date: String = "",
  val createdAtMillis: Long? = null,
) {
  fun effectiveDateIso(): String {
    val clean = date.trim()
    if (clean.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) return clean
    return createdAtMillis?.let { formatIsoDateFromMillis(it) }.orEmpty()
  }

  fun effectiveMonthId(): String {
    val iso = effectiveDateIso()
    return if (iso.length >= 7) iso.take(7) else ""
  }
}

object DepositLedgerCalculator {
  fun reversedEntryIds(entries: List<DepositEntry>): Set<String> {
    return entries
      .filter { it.type == DepositTypes.REVERSAL && it.relatedDepositId.isNotBlank() }
      .map { it.relatedDepositId }
      .toSet()
  }

  fun signedAmount(entry: DepositEntry, entriesById: Map<String, DepositEntry>): Int {
    return when (entry.type) {
      DepositTypes.DEPOSIT -> entry.amount
      DepositTypes.DEDUCTION -> -entry.amount
      DepositTypes.REVERSAL -> {
        val original = entriesById[entry.relatedDepositId]
        if (original?.type == DepositTypes.DEDUCTION || original?.type == "settlement") {
          entry.amount
        } else {
          -entry.amount
        }
      }
      DepositTypes.SETTLEMENT -> -entry.amount
      DepositTypes.SETTLEMENT_CLEAR -> entry.amount
      else -> 0
    }
  }

  fun memberWalletBalance(userId: String, entries: List<DepositEntry>): Int {
    val entriesById = entries.associateBy { it.id }
    return entries
      .filter { it.userId == userId }
      .sumOf { signedAmount(it, entriesById) }
  }

  fun memberTotalDeposits(userId: String, entries: List<DepositEntry>): Int {
    val reversed = reversedEntryIds(entries)
    return entries
      .filter { it.userId == userId && it.type == DepositTypes.DEPOSIT && it.id !in reversed }
      .sumOf { it.amount }
  }

  fun memberCurrentCycleDepositsAndDeductions(
    userId: String,
    entries: List<DepositEntry>,
  ): Pair<Int, Int> {
    val reversed = reversedEntryIds(entries)
    val userEntries = entries.filter { it.userId == userId }
    val latestClearMillis = userEntries
      .filter { it.type == DepositTypes.SETTLEMENT_CLEAR }
      .maxOfOrNull { it.createdAtMillis ?: 0L }
    val cycleEntries = if (latestClearMillis == null) {
      userEntries
    } else {
      userEntries.filter { (it.createdAtMillis ?: Long.MAX_VALUE) > latestClearMillis }
    }
    val depositsSum = cycleEntries
      .filter { it.type == DepositTypes.DEPOSIT && it.id !in reversed }
      .sumOf { it.amount }
    val deductionsSum = cycleEntries
      .filter { it.type == DepositTypes.DEDUCTION && it.id !in reversed }
      .sumOf { it.amount }
    return depositsSum to deductionsSum
  }

  fun messTotalDeposits(entries: List<DepositEntry>): Int {
    val reversed = reversedEntryIds(entries)
    return entries
      .filter { it.type == DepositTypes.DEPOSIT && it.id !in reversed }
      .sumOf { it.amount }
  }

  fun sortHistoryNewestFirst(entries: List<DepositEntry>): List<DepositEntry> {
    return entries.sortedWith(
      compareByDescending<DepositEntry> {
        val iso = it.effectiveDateIso()
        if (iso.isEmpty() && it.createdAtMillis == null) "9999-99-99" else iso
      }.thenByDescending { it.createdAtMillis ?: Long.MAX_VALUE }
    )
  }

  fun formatDisplayDateTime(entry: DepositEntry): String {
    val cleanDate = entry.date.trim()
    val validDate = cleanDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))
    val createdDate = entry.createdAtMillis?.let { formatIsoDateFromMillis(it) }
    return when {
      validDate && createdDate != null && cleanDate == createdDate ->
        formatBengaliDateTime(entry.createdAtMillis)
      validDate ->
        formatBengaliHandoverDate(cleanDate)
      else ->
        formatBengaliDateTime(entry.createdAtMillis)
    }
  }

  fun messTotalDepositsForOpenMonth(
    entries: List<DepositEntry>,
    currentMonthId: String,
    closedMonths: Set<String>,
  ): Int {
    val cleanMonth = currentMonthId.trim()
    if (cleanMonth.isEmpty() || cleanMonth in closedMonths) return 0
    val reversed = reversedEntryIds(entries)
    return entries
      .filter { entry ->
        if (entry.type != DepositTypes.DEPOSIT || entry.id in reversed) return@filter false
        val entryMonth = entry.effectiveMonthId().ifBlank { cleanMonth }
        entryMonth == cleanMonth && entryMonth !in closedMonths
      }
      .sumOf { it.amount }
  }

  fun memberTotalDepositsForOpenMonth(
    userId: String,
    entries: List<DepositEntry>,
    currentMonthId: String,
    closedMonths: Set<String>,
  ): Int {
    val cleanMonth = currentMonthId.trim()
    if (cleanMonth.isEmpty() || cleanMonth in closedMonths) return 0
    val reversed = reversedEntryIds(entries)
    return entries
      .filter { entry ->
        if (entry.userId != userId || entry.type != DepositTypes.DEPOSIT || entry.id in reversed) {
          return@filter false
        }
        val entryMonth = entry.effectiveMonthId().ifBlank { cleanMonth }
        entryMonth == cleanMonth && entryMonth !in closedMonths
      }
      .sumOf { it.amount }
  }

  fun resolveEffectiveSettlement(
    settlement: SettlementEntry,
    entries: List<DepositEntry>,
  ): EffectiveSettlementAmounts {
    val userEntries = entries.filter { it.userId == settlement.userId }
    if (userEntries.isEmpty()) {
      return EffectiveSettlementAmounts(
        totalDeposits = settlement.totalDeposits,
        deductionsTotal = settlement.deductionsTotal,
        balanceBefore = settlement.balanceBefore,
        result = settlement.result,
      )
    }

    val reversed = reversedEntryIds(userEntries)
    val clearEntry = userEntries.firstOrNull {
      it.type == DepositTypes.SETTLEMENT_CLEAR && it.relatedDepositId == settlement.id
    }
    if (clearEntry != null) {
      val effectiveResult = -clearEntry.amount
      val effectiveBalanceBefore = effectiveResult + settlement.billAmount
      val ordered = userEntries.sortedWith(
        compareBy<DepositEntry> { it.createdAtMillis ?: Long.MAX_VALUE }
          .thenBy { it.type == DepositTypes.SETTLEMENT_CLEAR }
      )
      val clearIdx = ordered.indexOfFirst { it.id == clearEntry.id }
      val prevClearIdx = (clearIdx - 1 downTo 0).firstOrNull {
        ordered[it].type == DepositTypes.SETTLEMENT_CLEAR
      } ?: -1
      val cycleEntries = if (clearIdx >= 0) {
        ordered.subList(prevClearIdx + 1, clearIdx)
      } else {
        emptyList()
      }
      val cycleDep = cycleEntries
        .filter { it.type == DepositTypes.DEPOSIT && it.id !in reversed }
        .sumOf { it.amount }
      val cycleDed = cycleEntries
        .filter { it.type == DepositTypes.DEDUCTION && it.id !in reversed }
        .sumOf { it.amount }
      return EffectiveSettlementAmounts(
        totalDeposits = if (cycleEntries.isNotEmpty()) cycleDep else settlement.totalDeposits,
        deductionsTotal = if (cycleEntries.isNotEmpty()) cycleDed else settlement.deductionsTotal,
        balanceBefore = effectiveBalanceBefore,
        result = effectiveResult,
      )
    }

    val settlementDebitEntry = userEntries.firstOrNull {
      it.type == DepositTypes.SETTLEMENT && it.relatedDepositId == settlement.id
    }
    val currentWallet = memberWalletBalance(settlement.userId, userEntries)
    val (cycleDep, cycleDed) = memberCurrentCycleDepositsAndDeductions(settlement.userId, userEntries)
    return if (settlementDebitEntry != null) {
      EffectiveSettlementAmounts(
        totalDeposits = cycleDep,
        deductionsTotal = cycleDed,
        balanceBefore = currentWallet + settlementDebitEntry.amount,
        result = currentWallet,
      )
    } else if (settlement.status.trim().equals(SettlementStatuses.COMPLETED, ignoreCase = true)) {
      EffectiveSettlementAmounts(
        totalDeposits = settlement.totalDeposits,
        deductionsTotal = settlement.deductionsTotal,
        balanceBefore = settlement.balanceBefore,
        result = settlement.result,
      )
    } else {
      EffectiveSettlementAmounts(
        totalDeposits = cycleDep,
        deductionsTotal = cycleDed,
        balanceBefore = currentWallet,
        result = currentWallet - settlement.billAmount,
      )
    }
  }

  fun clearAmountForSettlement(
    settlement: SettlementEntry,
    entries: List<DepositEntry>,
  ): Int {
    val resolved = resolveEffectiveSettlement(settlement, entries)
    return SettlementCalculator.clearAmountForBalance(resolved.result)
  }
}

data class EffectiveSettlementAmounts(
  val totalDeposits: Int,
  val deductionsTotal: Int,
  val balanceBefore: Int,
  val result: Int,
)

object SettlementStatuses {
  const val PENDING = "pending"
  const val COMPLETED = "completed"
}

data class SettlementEntry(
  val id: String = "",
  val messId: String = "",
  val userId: String = "",
  val month: String = "",
  val totalDeposits: Int = 0,
  val deductionsTotal: Int = 0,
  val balanceBefore: Int = 0,
  val billAmount: Int = 0,
  val result: Int = 0,
  val totalMeals: String = "",
  val handoverDate: String = "",
  val status: String = SettlementStatuses.PENDING,
  val createdBy: String = "",
  val createdAtMillis: Long? = null,
  val lastReminderAtMillis: Long? = null,
)

data class SettlementMemberDraft(
  val userId: String,
  val memberName: String,
  val totalDeposits: Int,
  val deductionsTotal: Int,
  val balanceBefore: Int,
  val billAmount: Int,
  val totalMeals: String = "",
) {
  val result: Int
    get() = balanceBefore - billAmount
}

object SettlementCalculator {
  fun totalBill(drafts: List<SettlementMemberDraft>): Int = drafts.sumOf { it.billAmount }

  fun totalReceivable(drafts: List<SettlementMemberDraft>): Int =
    drafts.filter { it.result > 0 }.sumOf { it.result }

  fun totalPayable(drafts: List<SettlementMemberDraft>): Int =
    drafts.filter { it.result < 0 }.sumOf { -it.result }

  fun clearAmountForBalance(currentBalance: Int): Int = -currentBalance
}

data class RecordDepositResult(
  val depositId: String,
  val memberId: String,
  val amount: Int,
  val method: String,
  val receiptNo: String,
  val newBalance: Int,
  val date: String = "",
)

data class MessMember(
  val id: String,
  val nameBn: String,
  val nameEn: String,
  val initials: String,
  val roomNumber: String,
  val phone: String,
  val photoUrl: String = "",
  val photoData: String = "",
  val isManager: Boolean = false,
  val joinedAtMillis: Long? = null,
  val walletDelta: Int? = null,
  val totalMeals: Double,
  val totalDeposit: Int,
  val mealBill: Int,
  val otherCost: Int = 350,
  val permanentMealOff: List<String> = emptyList(),
) {
  fun resolvedPhoto(): String = photoData.trim().ifEmpty { photoUrl.trim() }

  // Positive = Advance (অগ্রিম), Negative = Due (বকেয়া)
  val balance: Int
    get() = walletDelta ?: (totalDeposit - (mealBill + otherCost))
}

data class MealRecord(
  val id: String = "",
  val messId: String = "",
  val userId: String = "",
  val date: String = "",
  val breakfast: Double = 0.0,
  val lunch: Double = 0.0,
  val dinner: Double = 0.0,
  val guest: Double = 0.0,
  val updatedBy: String = "",
  val updatedAtMillis: Long? = null,
) {
  val total: Double
    get() = breakfast + lunch + dinner + guest
}

object MealCalculator {
  val REGULAR_STEPS = listOf(0.0, 0.5, 1.0, 1.5, 2.0)

  fun stepRegular(current: Double, delta: Int): Double {
    val curIdx = REGULAR_MEAL_IDX(current)
    val nextIdx = (curIdx + delta).coerceIn(0, REGULAR_STEPS.lastIndex)
    return REGULAR_STEPS[nextIdx]
  }

  private fun REGULAR_MEAL_IDX(current: Double): Int {
    val idx = REGULAR_STEPS.indexOfFirst { kotlin.math.abs(it - current) < 0.01 }
    return if (idx == -1) 0 else idx
  }

  fun stepGuest(current: Double, delta: Int): Double {
    val nextHalves = kotlin.math.round(current * 2.0).toInt() + delta
    return nextHalves.coerceIn(0, 100) / 2.0
  }

  fun totalForDate(records: List<MealRecord>, dateIso: String): Double =
    records.filter { it.date == dateIso }.sumOf { it.total }

  fun memberMonthlyTotals(records: List<MealRecord>, monthId: String): Map<String, Double> {
    if (monthId.isBlank()) return emptyMap()
    return records
      .filter { it.date.startsWith(monthId) }
      .groupBy { it.userId }
      .mapValues { (_, list) -> list.sumOf { it.total } }
  }

  fun grandTotalForMonth(records: List<MealRecord>, monthId: String): Double =
    if (monthId.isBlank()) 0.0 else records.filter { it.date.startsWith(monthId) }.sumOf { it.total }
}

object MealOffSlots {
  const val BREAKFAST = "breakfast"
  const val LUNCH = "lunch"
  const val DINNER = "dinner"

  val ALL = listOf(BREAKFAST, LUNCH, DINNER)
}

enum class MealOffReason {
  TEMPORARY,
  PERMANENT,
}

data class MealOffEntry(
  val id: String = "",
  val userId: String = "",
  val messId: String = "",
  val date: String = "",
  val mealsOff: List<String> = emptyList(),
  val createdAtMillis: Long? = null,
)

object MealOffHelper {
  fun normalizeSlots(slots: Collection<String>): List<String> {
    val clean = slots.map { it.trim().lowercase() }.filter { it in MealOffSlots.ALL }.toSet()
    return MealOffSlots.ALL.filter { it in clean }
  }

  fun keyForSlot(slot: MealSlot): String? = when (slot) {
    MealSlot.BREAKFAST -> MealOffSlots.BREAKFAST
    MealSlot.LUNCH -> MealOffSlots.LUNCH
    MealSlot.DINNER -> MealOffSlots.DINNER
    MealSlot.GUEST -> null
  }

  fun slotLabelBn(slotKey: String): String = slotLabel(slotKey, isBn = true)

  fun slotLabel(slotKey: String, isBn: Boolean): String = when (slotKey.trim().lowercase()) {
    MealOffSlots.BREAKFAST -> if (isBn) "সকালের নাস্তা" else "Breakfast"
    MealOffSlots.LUNCH -> if (isBn) "দুপুরের খাবার" else "Lunch"
    MealOffSlots.DINNER -> if (isBn) "রাতের খাবার" else "Dinner"
    else -> slotKey
  }

  fun slotShortLabel(slotKey: String, isBn: Boolean): String = when (slotKey.trim().lowercase()) {
    MealOffSlots.BREAKFAST -> if (isBn) "সকাল" else "Breakfast"
    MealOffSlots.LUNCH -> if (isBn) "দুপুর" else "Lunch"
    MealOffSlots.DINNER -> if (isBn) "রাত" else "Dinner"
    else -> slotKey
  }

  fun formatMealsLabelBn(slots: Collection<String>): String =
    formatMealsLabel(slots, isBn = true)

  fun formatMealsLabel(slots: Collection<String>, isBn: Boolean): String =
    normalizeSlots(slots).joinToString(", ") { slotLabel(it, isBn) }

  fun isDateAllowedForOff(dateIso: String, todayIso: String): Boolean {
    val cleanDate = dateIso.trim()
    val cleanToday = todayIso.trim()
    if (!cleanDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) return false
    return cleanDate >= cleanToday
  }

  fun mealOffReason(
    member: MessMember?,
    mealOffEntries: List<MealOffEntry>,
    memberId: String,
    dateIso: String,
    slot: MealSlot,
  ): MealOffReason? {
    val key = keyForSlot(slot) ?: return null
    val permanentSet = member?.permanentMealOff?.map { it.trim().lowercase() }?.toSet().orEmpty()
    if (key in permanentSet) return MealOffReason.PERMANENT
    val hasTemp = mealOffEntries.any {
      it.userId == memberId && it.date == dateIso && key in it.mealsOff.map { s -> s.trim().lowercase() }
    }
    return if (hasTemp) MealOffReason.TEMPORARY else null
  }

  fun sanitizeRecord(
    record: MealRecord,
    member: MessMember?,
    mealOffEntries: List<MealOffEntry>,
  ): MealRecord {
    val tempKeys = mealOffEntries
      .filter { it.userId == record.userId && it.date == record.date }
      .flatMap { it.mealsOff }
      .map { it.trim().lowercase() }
      .toSet()
    val permKeys = member?.permanentMealOff
      ?.map { it.trim().lowercase() }
      ?.toSet()
      .orEmpty()
    val offKeys = tempKeys + permKeys
    if (offKeys.isEmpty()) return record
    return record.copy(
      breakfast = if (MealOffSlots.BREAKFAST in offKeys) 0.0 else record.breakfast,
      lunch = if (MealOffSlots.LUNCH in offKeys) 0.0 else record.lunch,
      dinner = if (MealOffSlots.DINNER in offKeys) 0.0 else record.dinner,
    )
  }

  fun sanitizeRecords(
    records: List<MealRecord>,
    members: List<MessMember>,
    mealOffEntries: List<MealOffEntry>,
  ): List<MealRecord> {
    if (mealOffEntries.isEmpty() && members.all { it.permanentMealOff.isEmpty() }) return records
    val membersById = members.associateBy { it.id }
    return records.map { rec ->
      sanitizeRecord(rec, membersById[rec.userId], mealOffEntries)
    }
  }
}

data class DailyMealRow(
  val memberId: String,
  val breakfast: Double,
  val lunch: Double,
  val dinner: Double,
  val guest: Double = 0.0,
) {
  val total: Double
    get() = breakfast + lunch + dinner + guest
}

data class BazarEntry(
  val id: String,
  val dateTextBn: String,
  val dateTextEn: String,
  val buyerNameBn: String,
  val buyerNameEn: String,
  val itemsBn: String,
  val itemsEn: String,
  val amount: Int,
  val messId: String = "",
  val buyerId: String = "",
  val buyerIds: List<String> = emptyList(),
  val buyerNames: List<String> = emptyList(),
  val date: String = "",
  val receiptPhotoUrl: String = "",
  val receiptPhotoData: String = "",
  val note: String = "",
  val createdBy: String = "",
  val createdAtMillis: Long? = null,
) {
  fun resolvedReceiptPhoto(): String = receiptPhotoData.trim().ifEmpty { receiptPhotoUrl.trim() }

  fun resolvedBuyerIds(): List<String> {
    val fromList = buyerIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    return when {
      fromList.isNotEmpty() -> fromList
      buyerId.isNotBlank() -> listOf(buyerId.trim())
      else -> emptyList()
    }
  }

  fun resolvedBuyerNames(
    membersById: Map<String, MessMember>,
    isBn: Boolean,
    fallbackLabel: String = "সদস্য",
  ): List<String> {
    val ids = resolvedBuyerIds()
    if (ids.isNotEmpty()) {
      return ids.mapIndexed { idx, id ->
        val member = membersById[id]
        val liveName = member?.let { if (isBn) it.nameBn else it.nameEn }?.trim().orEmpty()
        val storedName = buyerNames.getOrNull(idx)?.trim().orEmpty()
        val legacyName = if (ids.size == 1 || idx == 0) {
          (if (isBn) buyerNameBn else buyerNameEn).trim()
        } else {
          ""
        }
        liveName.ifEmpty { storedName }.ifEmpty { legacyName }.ifEmpty { fallbackLabel }
      }
    }
    val storedList = buyerNames.map { it.trim() }.filter { it.isNotEmpty() }
    if (storedList.isNotEmpty()) return storedList
    val single = (if (isBn) buyerNameBn else buyerNameEn).trim()
    return if (single.isNotEmpty()) listOf(single) else listOf(fallbackLabel)
  }
}

object BazarItemHelper {
  val PRESET_ITEM_PAIRS = listOf(
    "চাল" to "Rice",
    "ডাল" to "Lentils",
    "তেল" to "Oil",
    "লবণ" to "Salt",
    "মরিচ" to "Chili",
    "হলুদ" to "Turmeric",
    "পেঁয়াজ" to "Onion",
    "রসুন" to "Garlic",
    "আদা" to "Ginger",
    "আলু" to "Potato",
    "ডিম" to "Egg",
    "মাছ" to "Fish",
    "মাংস" to "Meat",
    "মুরগি" to "Chicken",
    "সবজি" to "Vegetables",
    "চিনি" to "Sugar",
    "আটা" to "Flour",
    "সাবান" to "Soap",
  )

  val PRESET_ITEMS = PRESET_ITEM_PAIRS.map { it.first }

  fun presetItems(isBn: Boolean): List<String> =
    PRESET_ITEM_PAIRS.map { if (isBn) it.first else it.second }

  fun parseItemsList(raw: String): List<String> =
    raw.split(',', '，')
      .map { it.trim() }
      .filter { it.isNotEmpty() }

  fun isPresetSelected(raw: String, item: String): Boolean {
    val cleanItem = item.trim()
    if (cleanItem.isEmpty()) return false
    val pair = PRESET_ITEM_PAIRS.firstOrNull {
      it.first == cleanItem || it.second.equals(cleanItem, ignoreCase = true)
    }
    val tokens = parseItemsList(raw)
    return if (pair != null) {
      tokens.any { it == pair.first || it.equals(pair.second, ignoreCase = true) }
    } else {
      tokens.any { it == cleanItem }
    }
  }

  fun togglePresetItem(raw: String, item: String): String {
    val cleanItem = item.trim()
    if (cleanItem.isEmpty()) return raw.trim()
    val pair = PRESET_ITEM_PAIRS.firstOrNull {
      it.first == cleanItem || it.second.equals(cleanItem, ignoreCase = true)
    }
    val tokens = parseItemsList(raw).toMutableList()
    val removed = if (pair != null) {
      tokens.removeAll { it == pair.first || it.equals(pair.second, ignoreCase = true) }
    } else {
      tokens.removeAll { it == cleanItem }
    }
    if (!removed) {
      tokens.add(cleanItem)
    }
    return tokens.joinToString(", ")
  }
}

data class BazarSaveResult(
  val entryId: String,
  val photoUploadFailed: Boolean = false,
)

data class MemberBazarSummary(
  val member: MessMember,
  val totalAmountExact: Double,
  val entryCount: Int,
) {
  val memberId: String
    get() = member.id
}

data class MyBazarEntryItem(
  val entry: BazarEntry,
  val shareAmountExact: Double,
  val buyerCount: Int,
) {
  val isShared: Boolean
    get() = buyerCount > 1
}

object BazarMemberSummaryCalculator {
  fun entriesForMonth(
    entries: List<BazarEntry>,
    monthId: String,
    monthIdFromMillis: (Long) -> String = { formatIsoDateFromMillis(it).take(7) },
  ): List<BazarEntry> {
    val cleanMonth = monthId.trim()
    if (cleanMonth.isEmpty()) return emptyList()
    return entries.filter { entry ->
      val entryMonth = if (entry.date.isNotBlank()) {
        entry.date.trim().take(7)
      } else {
        entry.createdAtMillis?.let(monthIdFromMillis).orEmpty()
      }
      entryMonth == cleanMonth
    }
  }

  fun myEntriesForMonth(
    monthId: String,
    currentUserId: String,
    bazarEntries: List<BazarEntry>,
  ): List<MyBazarEntryItem> {
    val cleanUid = currentUserId.trim()
    if (cleanUid.isEmpty()) return emptyList()
    return entriesForMonth(bazarEntries, monthId)
      .mapNotNull { entry ->
        val buyers = entry.resolvedBuyerIds()
        if (!buyers.contains(cleanUid) || buyers.isEmpty()) return@mapNotNull null
        MyBazarEntryItem(
          entry = entry,
          shareAmountExact = entry.amount.toDouble() / buyers.size.toDouble(),
          buyerCount = buyers.size,
        )
      }
      .sortedWith(
        compareByDescending<MyBazarEntryItem> { it.entry.date }
          .thenByDescending { it.entry.createdAtMillis ?: 0L },
      )
  }

  fun compute(
    monthId: String,
    members: List<MessMember>,
    bazarEntries: List<BazarEntry>,
    isManager: Boolean,
    currentUserId: String,
  ): List<MemberBazarSummary> {
    val targetMembers = if (isManager) {
      members
    } else {
      val cleanUid = currentUserId.trim()
      if (cleanUid.isEmpty()) emptyList() else members.filter { it.id == cleanUid }
    }
    if (targetMembers.isEmpty()) return emptyList()

    val monthEntries = entriesForMonth(bazarEntries, monthId)
    val amountByMember = mutableMapOf<String, Double>()
    val countByMember = mutableMapOf<String, Int>()

    for (entry in monthEntries) {
      val buyers = entry.resolvedBuyerIds()
      if (buyers.isEmpty()) continue
      val share = entry.amount.toDouble() / buyers.size.toDouble()
      for (buyerId in buyers) {
        amountByMember[buyerId] = (amountByMember[buyerId] ?: 0.0) + share
        countByMember[buyerId] = (countByMember[buyerId] ?: 0) + 1
      }
    }

    return targetMembers
      .map { member ->
        MemberBazarSummary(
          member = member,
          totalAmountExact = amountByMember[member.id] ?: 0.0,
          entryCount = countByMember[member.id] ?: 0,
        )
      }
      .sortedWith(
        compareByDescending<MemberBazarSummary> { it.totalAmountExact }
          .thenByDescending { it.entryCount }
          .thenBy { (it.member.nameBn.ifBlank { it.member.nameEn }).lowercase() },
      )
  }
}

object ExtraExpenseSplitTypes {
  const val EQUAL = "equal"
  const val CUSTOM = "custom"
}

val EXTRA_EXPENSE_QUICK_TITLES = listOf(
  "গ্যাস বিল",
  "পানির বিল",
  "বিদ্যুৎ বিল",
  "খালার বেতন",
  "বাসা ভাড়া",
  "অন্যান্য",
)

val EXTRA_EXPENSE_QUICK_TITLES_EN = listOf(
  "Gas Bill",
  "Water Bill",
  "Electricity Bill",
  "Maid Salary",
  "House Rent",
  "Other",
)

fun extraExpenseQuickTitles(isBn: Boolean): List<String> =
  if (isBn) EXTRA_EXPENSE_QUICK_TITLES else EXTRA_EXPENSE_QUICK_TITLES_EN

data class ExtraExpense(
  val id: String = "",
  val messId: String = "",
  val title: String = "",
  val amount: Int = 0,
  val date: String = "",
  val splitType: String = ExtraExpenseSplitTypes.EQUAL,
  val splitUserIds: List<String> = emptyList(),
  val createdBy: String = "",
  val createdAtMillis: Long? = null,
)

data class MemberMonthlyCalculation(
  val memberId: String,
  val actualMeals: Double,
  val chargeableMeals: Double,
  val minimumMealApplied: Boolean,
  val mealBillExact: Double,
  val extraShareExact: Double,
) {
  val mealBill: Int
    get() = kotlin.math.round(mealBillExact).toInt()

  val extraShare: Int
    get() = kotlin.math.round(extraShareExact).toInt()

  val totalBill: Int
    get() = kotlin.math.round(mealBillExact + extraShareExact).toInt()
}

data class MonthlyCalculationSummary(
  val monthId: String = "",
  val minimumMeal: Int = 0,
  val totalBazar: Int = 0,
  val totalActualMeals: Double = 0.0,
  val totalChargeableMeals: Double = 0.0,
  val mealRateExact: Double = 0.0,
  val totalExtraExpenses: Int = 0,
  val memberRows: List<MemberMonthlyCalculation> = emptyList(),
) {
  fun rowFor(memberId: String): MemberMonthlyCalculation? =
    memberRows.firstOrNull { it.memberId == memberId }
}

object MonthlyCalculationCalculator {
  fun memberExtraShare(
    userId: String,
    activeMemberIds: Set<String>,
    monthExpenses: List<ExtraExpense>,
  ): Double {
    if (userId.isBlank() || monthExpenses.isEmpty()) return 0.0
    var sum = 0.0
    for (expense in monthExpenses) {
      if (expense.amount <= 0) continue
      if (expense.splitType == ExtraExpenseSplitTypes.CUSTOM) {
        val participants = expense.splitUserIds
          .distinct()
          .filter { activeMemberIds.isEmpty() || it in activeMemberIds }
        if (participants.isNotEmpty() && userId in participants) {
          sum += expense.amount.toDouble() / participants.size
        }
      } else {
        if (activeMemberIds.isNotEmpty() && userId in activeMemberIds) {
          sum += expense.amount.toDouble() / activeMemberIds.size
        }
      }
    }
    return sum
  }

  fun compute(
    monthId: String,
    members: List<MessMember>,
    mealRecords: List<MealRecord>,
    bazarEntries: List<BazarEntry>,
    extraExpenses: List<ExtraExpense>,
    minimumMeal: Int,
  ): MonthlyCalculationSummary {
    val totalBazar = if (bazarEntries.any { it.date.isNotBlank() }) {
      bazarEntries.filter { it.date.startsWith(monthId) }.sumOf { it.amount }
    } else {
      bazarEntries.sumOf { it.amount }
    }
    val monthExpenses = if (extraExpenses.any { it.date.isNotBlank() }) {
      extraExpenses.filter { it.date.startsWith(monthId) }
    } else {
      extraExpenses
    }
    val totalExtraExpenses = monthExpenses.sumOf { it.amount }

    val mealTotalsByUser = MealCalculator.memberMonthlyTotals(mealRecords, monthId)
    val activeIds = members.map { it.id }.toSet()
    val safeMinMeal = minimumMeal.coerceAtLeast(0)
    val minMealDouble = safeMinMeal.toDouble()

    val memberMealPairs = members.map { member ->
      val actual = mealTotalsByUser[member.id] ?: 0.0
      val chargeable = maxOf(actual, minMealDouble)
      Triple(member.id, actual, chargeable)
    }

    val totalActualMeals = memberMealPairs.sumOf { it.second }
    val totalChargeableMeals = memberMealPairs.sumOf { it.third }
    val mealRateExact = if (totalChargeableMeals > 0.0) {
      totalBazar.toDouble() / totalChargeableMeals
    } else {
      0.0
    }

    val rows = memberMealPairs.map { (memberId, actual, chargeable) ->
      val mealBillExact = if (totalChargeableMeals > 0.0) chargeable * mealRateExact else 0.0
      val extraShareExact = memberExtraShare(memberId, activeIds, monthExpenses)
      MemberMonthlyCalculation(
        memberId = memberId,
        actualMeals = actual,
        chargeableMeals = chargeable,
        minimumMealApplied = actual < minMealDouble && safeMinMeal > 0,
        mealBillExact = mealBillExact,
        extraShareExact = extraShareExact,
      )
    }

    return MonthlyCalculationSummary(
      monthId = monthId,
      minimumMeal = safeMinMeal,
      totalBazar = totalBazar,
      totalActualMeals = totalActualMeals,
      totalChargeableMeals = totalChargeableMeals,
      mealRateExact = mealRateExact,
      totalExtraExpenses = totalExtraExpenses,
      memberRows = rows,
    )
  }
}

data class MonthlyReportMember(
  val userId: String = "",
  val userName: String = "",
  val totalMeals: Double = 0.0,
  val totalDeposits: Int = 0,
  val billAmount: Int = 0,
  val result: Int = 0,
  val actualMeals: Double? = null,
  val chargeableMeals: Double? = null,
) {
  fun resolvedChargeableMeals(): Double = chargeableMeals ?: totalMeals
}

data class MonthlyReport(
  val id: String = "",
  val messId: String = "",
  val month: String = "",
  val messName: String = "",
  val totalBazar: Int = 0,
  val totalMeals: Double = 0.0,
  val mealRate: Double = 0.0,
  val totalExtraExpenses: Int = 0,
  val handoverDate: String = "",
  val createdBy: String = "",
  val createdByName: String = "",
  val createdAtMillis: Long? = null,
  val members: List<MonthlyReportMember> = emptyList(),
  val totalActualMeals: Double? = null,
  val totalChargeableMeals: Double? = null,
)

data class MonthlyReportPayload(
  val totalBazar: Int,
  val totalMeals: Double,
  val mealRate: Double,
  val totalExtraExpenses: Int,
  val members: List<MonthlyReportMember>,
  val totalActualMeals: Double = totalMeals,
  val totalChargeableMeals: Double = totalMeals,
)

data class ResolvedMonthlyReportMember(
  val member: MonthlyReportMember,
  val actualMeals: Double,
  val chargeableMeals: Double,
)

data class ResolvedMonthlyReport(
  val report: MonthlyReport,
  val totalActualMeals: Double,
  val totalChargeableMeals: Double,
  val members: List<ResolvedMonthlyReportMember>,
)

object MonthlyReportMealResolver {
  internal fun parseDecimalMeals(raw: String): Double? {
    val sb = StringBuilder(raw.length)
    for (ch in raw.trim()) {
      if (ch in '০'..'৯') {
        sb.append(('0'.code + (ch.code - '০'.code)).toChar())
      } else {
        sb.append(ch)
      }
    }
    return sb.toString().trim().toDoubleOrNull()
  }

  fun resolve(
    report: MonthlyReport,
    mealRecords: List<MealRecord>,
    settlements: List<SettlementEntry>,
  ): ResolvedMonthlyReport {
    val monthId = report.month.trim()
    val monthMealRecords = if (monthId.isEmpty()) {
      emptyList()
    } else {
      mealRecords.filter { it.date.startsWith(monthId) }
    }
    val monthMealsByUser = MealCalculator.memberMonthlyTotals(monthMealRecords, monthId)
    val monthSettlementsByUser = if (monthId.isEmpty()) {
      emptyMap()
    } else {
      settlements.filter { it.month.trim() == monthId }.associateBy { it.userId }
    }
    val hasMonthMealSource = monthMealRecords.isNotEmpty() ||
      monthSettlementsByUser.values.any { it.totalMeals.isNotBlank() }

    val resolvedMembers = report.members.map { member ->
      val chargeable = member.resolvedChargeableMeals()
      val settlementMeals = monthSettlementsByUser[member.userId]
        ?.totalMeals
        ?.takeIf { it.isNotBlank() }
        ?.let(::parseDecimalMeals)
      val actual = when {
        member.actualMeals != null -> member.actualMeals
        member.userId in monthMealsByUser -> monthMealsByUser.getValue(member.userId)
        settlementMeals != null -> settlementMeals
        hasMonthMealSource -> 0.0
        else -> chargeable
      }
      ResolvedMonthlyReportMember(
        member = member,
        actualMeals = actual,
        chargeableMeals = chargeable,
      )
    }

    val totalChargeable = report.totalChargeableMeals
      ?: if (report.totalMeals > 0.0) report.totalMeals else resolvedMembers.sumOf { it.chargeableMeals }
    val totalActual = report.totalActualMeals ?: resolvedMembers.sumOf { it.actualMeals }

    return ResolvedMonthlyReport(
      report = report,
      totalActualMeals = totalActual,
      totalChargeableMeals = totalChargeable,
      members = resolvedMembers,
    )
  }
}

object MonthlyReportBuilder {
  fun build(
    monthId: String,
    members: List<MessMember>,
    mealRecords: List<MealRecord>,
    bazarEntries: List<BazarEntry>,
    extraExpenses: List<ExtraExpense>,
    deposits: List<DepositEntry>,
    settlements: List<SettlementEntry>,
    minimumMeal: Int,
    memberDefaultLabel: String = "সদস্য",
  ): MonthlyReportPayload {
    val calculation = MonthlyCalculationCalculator.compute(
      monthId = monthId,
      members = members,
      mealRecords = mealRecords,
      bazarEntries = bazarEntries,
      extraExpenses = extraExpenses,
      minimumMeal = minimumMeal,
    )
    val minMealDouble = minimumMeal.coerceAtLeast(0).toDouble()
    val settlementsByUser = settlements
      .filter { it.month.trim() == monthId.trim() }
      .associateBy { it.userId }

    val reportMembers = members.map { member ->
      val autoRow = calculation.rowFor(member.id)
      val settlement = settlementsByUser[member.id]
      val hasMonthRecords = mealRecords.any {
        it.userId == member.id && it.date.startsWith(monthId)
      }
      val parsedSettlementMeals = settlement?.totalMeals
        ?.takeIf { it.isNotBlank() }
        ?.let(MonthlyReportMealResolver::parseDecimalMeals)
        ?: 0.0
      val actualMeals = if (hasMonthRecords) {
        autoRow?.actualMeals ?: 0.0
      } else {
        maxOf(autoRow?.actualMeals ?: 0.0, parsedSettlementMeals, member.totalMeals)
      }
      val chargeableMeals = maxOf(actualMeals, minMealDouble)

      val (totalDeposits, billAmount, resultVal) = if (settlement != null) {
        val resolved = DepositLedgerCalculator.resolveEffectiveSettlement(settlement, deposits)
        Triple(resolved.totalDeposits, settlement.billAmount, resolved.result)
      } else {
        val dep = DepositLedgerCalculator.memberCurrentCycleDepositsAndDeductions(member.id, deposits).first
        val bill = autoRow?.totalBill ?: 0
        val res = DepositLedgerCalculator.memberWalletBalance(member.id, deposits) - bill
        Triple(dep, bill, res)
      }

      MonthlyReportMember(
        userId = member.id,
        userName = member.nameBn.ifBlank { member.nameEn }.ifBlank { memberDefaultLabel },
        totalMeals = chargeableMeals,
        totalDeposits = totalDeposits,
        billAmount = billAmount,
        result = resultVal,
        actualMeals = actualMeals,
        chargeableMeals = chargeableMeals,
      )
    }

    val totalActualMeals = reportMembers.sumOf { it.actualMeals ?: 0.0 }
    val totalChargeableMeals = reportMembers.sumOf { it.resolvedChargeableMeals() }
    val mealRate = if (totalChargeableMeals > 0.0) {
      kotlin.math.round((calculation.totalBazar.toDouble() / totalChargeableMeals) * 100.0) / 100.0
    } else {
      0.0
    }

    return MonthlyReportPayload(
      totalBazar = calculation.totalBazar,
      totalMeals = totalChargeableMeals,
      mealRate = mealRate,
      totalExtraExpenses = calculation.totalExtraExpenses,
      members = reportMembers,
      totalActualMeals = totalActualMeals,
      totalChargeableMeals = totalChargeableMeals,
    )
  }
}

object MonthlyReportRetentionPolicy {
  const val MAX_RETENTION_MONTHS = 12
  const val ONE_YEAR_MILLIS = 365L * 24L * 60L * 60L * 1000L

  fun monthsBetween(reportMonth: String, referenceMonth: String): Int? {
    val repParts = reportMonth.trim().split("-")
    val refParts = referenceMonth.trim().split("-")
    if (repParts.size != 2 || refParts.size != 2) return null
    val repYear = repParts[0].toIntOrNull() ?: return null
    val repMon = repParts[1].toIntOrNull() ?: return null
    val refYear = refParts[0].toIntOrNull() ?: return null
    val refMon = refParts[1].toIntOrNull() ?: return null
    if (repMon !in 1..12 || refMon !in 1..12) return null
    return (refYear - repYear) * 12 + (refMon - repMon)
  }

  fun isExpiredByAge(
    report: MonthlyReport,
    referenceMonth: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    val diff = monthsBetween(report.month, referenceMonth)
    if (diff != null && diff > MAX_RETENTION_MONTHS) return true
    val createdAt = report.createdAtMillis
    if (createdAt != null && (nowMillis - createdAt) >= ONE_YEAR_MILLIS) return true
    return false
  }

  fun isEligibleForFirestoreDelete(
    report: MonthlyReport,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    val createdAt = report.createdAtMillis ?: return false
    return (nowMillis - createdAt) >= ONE_YEAR_MILLIS
  }

  fun partition(
    reports: List<MonthlyReport>,
    referenceMonth: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): Pair<List<MonthlyReport>, List<MonthlyReport>> {
    val sorted = reports.sortedWith(
      compareByDescending<MonthlyReport> { it.month }
        .thenByDescending { it.createdAtMillis ?: Long.MAX_VALUE }
    )
    val ageRetained = mutableListOf<MonthlyReport>()
    val expired = mutableListOf<MonthlyReport>()
    for (report in sorted) {
      if (isExpiredByAge(report, referenceMonth, nowMillis)) {
        expired += report
      } else {
        ageRetained += report
      }
    }
    if (ageRetained.size <= MAX_RETENTION_MONTHS) {
      return ageRetained to expired
    }
    val kept = ageRetained.take(MAX_RETENTION_MONTHS)
    val overflowExpired = ageRetained.drop(MAX_RETENTION_MONTHS)
    return kept to (expired + overflowExpired)
  }
}

data class MealRateGraphPoint(
  val monthId: String,
  val mealRate: Double,
  val totalBazar: Int,
  val totalMeals: Double,
  val isLiveCurrentMonth: Boolean,
)

object MealRateGraphHelper {
  fun buildPoints(
    monthlyReports: List<MonthlyReport>,
    currentMonthId: String,
    isCurrentMonthClosed: Boolean,
    currentCalculation: MonthlyCalculationSummary,
  ): List<MealRateGraphPoint> {
    val cleanCurrentMonth = currentMonthId.trim()
    val byMonth = linkedMapOf<String, MealRateGraphPoint>()

    monthlyReports
      .sortedBy { it.month }
      .forEach { report ->
        val m = report.month.trim()
        if (m.isNotEmpty()) {
          byMonth[m] = MealRateGraphPoint(
            monthId = m,
            mealRate = report.mealRate.coerceAtLeast(0.0),
            totalBazar = report.totalBazar.coerceAtLeast(0),
            totalMeals = (report.totalChargeableMeals ?: report.totalMeals).coerceAtLeast(0.0),
            isLiveCurrentMonth = false,
          )
        }
      }

    if (!isCurrentMonthClosed &&
      cleanCurrentMonth.isNotEmpty() &&
      cleanCurrentMonth !in byMonth &&
      (currentCalculation.totalBazar > 0 || currentCalculation.totalActualMeals > 0.0 || currentCalculation.mealRateExact > 0.0)
    ) {
      byMonth[cleanCurrentMonth] = MealRateGraphPoint(
        monthId = cleanCurrentMonth,
        mealRate = currentCalculation.mealRateExact.coerceAtLeast(0.0),
        totalBazar = currentCalculation.totalBazar.coerceAtLeast(0),
        totalMeals = currentCalculation.totalChargeableMeals.coerceAtLeast(0.0),
        isLiveCurrentMonth = true,
      )
    }

    return byMonth.values
      .sortedBy { it.monthId }
      .takeLast(MonthlyReportRetentionPolicy.MAX_RETENTION_MONTHS)
  }
}

data class PendingJoinRequest(
  val id: String,
  val userId: String = "",
  val nameBn: String,
  val nameEn: String,
  val initials: String,
  val phone: String,
  val photoUrl: String = "",
  val photoData: String = "",
  val requestedTimeBn: String,
  val requestedTimeEn: String,
) {
  fun resolvedPhoto(): String = photoData.trim().ifEmpty { photoUrl.trim() }
}

data class ActivityItem(
  val id: String,
  val type: ActivityType,
  val titleBn: String,
  val titleEn: String,
  val subtitleBn: String,
  val subtitleEn: String,
  val timeBn: String,
  val timeEn: String,
)

data class NoticeItem(
  val id: String,
  val messId: String = "",
  val titleBn: String,
  val titleEn: String,
  val bodyBn: String,
  val bodyEn: String,
  val dateBn: String,
  val dateEn: String,
  val createdBy: String = "",
  val createdByName: String = "",
  val createdAtMillis: Long = 0L,
  val isPinned: Boolean = false,
)

object LiveProfileHelper {
  fun resolveNoticeAuthorName(
    createdBy: String,
    fallbackSnapshotName: String,
    members: List<MessMember>,
    currentUserId: String,
    currentUserDisplayName: String,
    isBn: Boolean,
    defaultLabel: String,
  ): String {
    val cleanAuthorId = createdBy.trim()
    if (cleanAuthorId.isNotEmpty()) {
      if (cleanAuthorId == currentUserId.trim() && currentUserDisplayName.trim().isNotEmpty()) {
        return currentUserDisplayName.trim()
      }
      val liveMember = members.firstOrNull { it.id == cleanAuthorId }
      val liveName = liveMember?.let {
        (if (isBn) it.nameBn else it.nameEn)
          .ifBlank { it.nameBn }
          .ifBlank { it.nameEn }
      }?.trim().orEmpty()
      if (liveName.isNotEmpty()) return liveName
    }
    return fallbackSnapshotName.trim().ifBlank { defaultLabel }
  }
}

object NotificationTypes {
  const val BAZAR = "bazar"
  const val MEAL = "meal"
  const val MEAL_OFF = "meal_off"
  const val DEPOSIT = "deposit"
  const val DEDUCTION = "deduction"
  const val SETTLEMENT = "settlement"
  const val MONTH_CLOSED = "month_closed"
  const val NOTICE = "notice"
  const val MEMBER = "member"
  const val EXPENSE = "expense"
  const val SETTINGS = "settings"
}

data class NotificationItem(
  val id: String,
  val messId: String,
  val title: String,
  val body: String,
  val type: String,
  val createdAtMillis: Long = 0L,
  val createdBy: String = "",
  val targetUserId: String = "",
)

object NotificationLogic {
  fun isVisibleToUser(
    item: NotificationItem,
    currentUserId: String,
  ): Boolean {
    val target = item.targetUserId.trim()
    if (target.isEmpty()) return true
    val cleanUid = currentUserId.trim()
    return cleanUid.isNotEmpty() && target == cleanUid
  }

  fun visibleToUser(
    notifications: List<NotificationItem>,
    currentUserId: String,
  ): List<NotificationItem> = notifications.filter { isVisibleToUser(it, currentUserId) }

  fun unreadCount(
    notifications: List<NotificationItem>,
    readIds: Set<String>,
    currentUserId: String,
  ): Int {
    val cleanUid = currentUserId.trim()
    return visibleToUser(notifications, cleanUid).count { item ->
      item.id !in readIds && (
        item.targetUserId.trim() == cleanUid && cleanUid.isNotEmpty() ||
          item.createdBy.trim() != cleanUid
        )
    }
  }

  fun newlyArrivedFromOthers(
    previousKnownIds: Set<String>,
    latestNotifications: List<NotificationItem>,
    currentUserId: String,
  ): List<NotificationItem> {
    val cleanUid = currentUserId.trim()
    return visibleToUser(latestNotifications, cleanUid).filter { item ->
      val target = item.targetUserId.trim()
      item.id.isNotBlank() &&
        item.id !in previousKnownIds && (
        (target.isNotEmpty() && target == cleanUid) ||
          (target.isEmpty() && item.createdBy.trim().isNotEmpty() && item.createdBy.trim() != cleanUid)
        )
    }
  }
}

data class OwnAccountSnapshot(
  val memberId: String,
  val balance: Int,
  val totalDeposits: Int,
  val actualMeals: Double,
  val estimatedBill: Int,
  val hasPendingSettlement: Boolean,
)

object OwnAccountCalculator {
  fun compute(
    member: MessMember?,
    currentMemberId: String,
    isCurrentMonthClosed: Boolean,
    calculation: MonthlyCalculationSummary,
    hasPendingSettlement: Boolean,
  ): OwnAccountSnapshot {
    val cleanId = currentMemberId.trim().ifEmpty { member?.id.orEmpty() }
    val balance = if (isCurrentMonthClosed) 0 else (member?.balance ?: 0)
    val totalDeposits = if (isCurrentMonthClosed) 0 else (member?.totalDeposit ?: 0)
    val row = calculation.rowFor(cleanId)
    val actualMeals = if (isCurrentMonthClosed) {
      0.0
    } else {
      row?.actualMeals ?: member?.totalMeals ?: 0.0
    }
    val estimatedBill = if (isCurrentMonthClosed) 0 else (row?.totalBill ?: 0)
    return OwnAccountSnapshot(
      memberId = cleanId,
      balance = balance,
      totalDeposits = totalDeposits,
      actualMeals = actualMeals,
      estimatedBill = estimatedBill,
      hasPendingSettlement = hasPendingSettlement,
    )
  }
}

data class MessSettings(
  val minimumMeal: Int = 0,
  val rulesText: String = "",
  val breakfastCutoff: String = "",
  val lunchCutoff: String = "",
  val dinnerCutoff: String = "",
)

object MealOffCutoffHelper {
  private val HHMM_REGEX = Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$")

  fun isValidTime(value: String): Boolean {
    val clean = value.trim()
    return clean.isEmpty() || HHMM_REGEX.matches(clean)
  }

  fun cutoffForSlot(settings: MessSettings, slotKey: String): String = when (slotKey) {
    MealOffSlots.BREAKFAST -> settings.breakfastCutoff.trim()
    MealOffSlots.LUNCH -> settings.lunchCutoff.trim()
    MealOffSlots.DINNER -> settings.dinnerCutoff.trim()
    else -> ""
  }

  fun isSlotCutoffPassed(
    dateIso: String,
    todayIso: String,
    cutoffHHmm: String,
    currentHour: Int,
    currentMinute: Int,
  ): Boolean {
    val cleanCutoff = cutoffHHmm.trim()
    if (dateIso.trim() != todayIso.trim() || !HHMM_REGEX.matches(cleanCutoff)) return false
    val parts = cleanCutoff.split(":")
    val cutoffMinutes = parts[0].toInt() * 60 + parts[1].toInt()
    val nowMinutes = currentHour * 60 + currentMinute
    return nowMinutes >= cutoffMinutes
  }

  fun isSlotCutoffPassedNow(dateIso: String, todayIso: String, cutoffHHmm: String): Boolean {
    val cal = java.util.Calendar.getInstance()
    return isSlotCutoffPassed(
      dateIso = dateIso,
      todayIso = todayIso,
      cutoffHHmm = cutoffHHmm,
      currentHour = cal.get(java.util.Calendar.HOUR_OF_DAY),
      currentMinute = cal.get(java.util.Calendar.MINUTE),
    )
  }

  fun defaultRulesText(isBn: Boolean): String = if (isBn) {
    "১. প্রতি মাসের ৫ তারিখের মধ্যে পূর্বের মাসের বকেয়া পরিশোধ করতে হবে।\n২. গেস্ট মিলের জন্য অন্তত ৪ ঘণ্টা আগে জানাতে হবে।\n৩. মিল অন বা অফ করার নির্ধারিত সময়ের আগে অ্যাপে আপডেট করুন।"
  } else {
    "1. Previous month dues must be cleared by the 5th of every month.\n2. Guest meals require at least 4 hours prior notice.\n3. Update meal on/off in the app before the cutoff time."
  }
}

data class BazarDutyEntry(
  val id: String = "",
  val messId: String = "",
  val date: String = "",
  val assignedUserIds: List<String> = emptyList(),
  val note: String = "",
  val createdBy: String = "",
  val createdAtMillis: Long = 0L,
)

data class DailyBazarTrendPoint(
  val dayLabel: String,
  val dateIso: String,
  val amount: Int,
)

object TrendChartHelper {
  fun dailyBazarPointsForMonth(entries: List<BazarEntry>, monthId: String): List<DailyBazarTrendPoint> {
    val cleanMonth = monthId.trim()
    return entries
      .filter { it.date.startsWith(cleanMonth) && it.date.length >= 10 && it.amount > 0 }
      .groupBy { it.date }
      .entries
      .sortedBy { it.key }
      .map { (dateIso, dayEntries) ->
        DailyBazarTrendPoint(
          dayLabel = dateIso.takeLast(2).trimStart('0').ifEmpty { "0" },
          dateIso = dateIso,
          amount = dayEntries.sumOf { it.amount },
        )
      }
  }
}

data class AppUpdateConfig(
  val latestVersionCode: Int = 0,
  val latestVersionName: String = "",
  val minRequiredVersionCode: Int = 0,
  val downloadUrl: String = "",
  val forceUpdate: Boolean = true,
  val releaseNotesBn: String = "",
  val releaseNotesEn: String = "",
)

object AppUpdateEvaluator {
  fun isValidDownloadUrl(rawUrl: String): Boolean {
    val clean = rawUrl.trim()
    if (clean.isEmpty() || clean.any { it.isWhitespace() }) return false
    val lower = clean.lowercase()
    return (lower.startsWith("https://") && clean.length > 8) ||
      (lower.startsWith("http://") && clean.length > 7)
  }

  fun isMandatoryUpdateRequired(
    config: AppUpdateConfig?,
    currentVersionCode: Int,
  ): Boolean {
    if (config == null) return false
    if (config.latestVersionCode <= currentVersionCode) return false
    if (!config.forceUpdate && config.minRequiredVersionCode <= currentVersionCode) return false
    return isValidDownloadUrl(config.downloadUrl)
  }
}

