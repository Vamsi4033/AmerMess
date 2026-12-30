package com.example.ui.strings

import com.example.model.AppLanguage
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

interface AppStrings {
  val isBn: Boolean
  val appName: String
  val tagline: String
  val chooseLanguage: String
  val chooseLanguageSub: String
  val bengaliLabel: String
  val englishLabel: String
  val continueBtn: String
  val loginTitle: String
  val loginSub: String
  val phoneLabel: String
  val phoneHint: String
  val passwordLabel: String
  val loginBtn: String
  val noAccountRegister: String
  val forgotPassword: String
  val resetPasswordTitle: String
  val resetPasswordDesc: String
  val sendResetLink: String
  val resetSentMsg: String
  val registerTitle: String
  val registerSub: String
  val fullNameLabel: String
  val emailLabel: String
  val registerBtn: String
  val alreadyHaveAccount: String
  val emailHint: String
  val continueWithGoogle: String
  val orDivider: String
  val errorEmptyEmail: String
  val errorInvalidEmail: String
  val errorEmptyPassword: String
  val errorWeakPassword: String
  val errorPasswordMismatch: String
  val errorEmptyName: String
  val errorEmptyPhone: String
  val errorWrongPassword: String
  val errorUserNotFound: String
  val errorNetworkProblem: String
  val errorEmailInUse: String
  val errorGoogleSignInFailed: String
  val errorGenericLogin: String
  val errorGenericRegister: String
  val addPhotoLabel: String
  val photoUploadFailedError: String
  val noMessTitle: String
  val noMessSubtitle: String
  val createNewMessBtn: String
  val joinWithCodeBtn: String
  val createMessTitle: String
  val messNameLabel: String
  val messAddressLabel: String
  val creatorBecomesManagerNote: String
  val createMessSubmitBtn: String
  val messCreatedTitle: String
  val invitationCodeLabel: String
  val copyCodeBtn: String
  val codeCopiedToast: String
  val goToDashboardBtn: String
  val joinMessTitle: String
  val enterInviteCodeLabel: String
  val sendJoinRequestBtn: String
  val joinManagerApprovalNote: String
  val requestSentTitle: String
  val requestSentDesc: String
  val backToHomeBtn: String
  val invalidInviteCodeError: String
  val alreadyInMessError: String
  val duplicatePendingRequestError: String
  val joinRejectedBanner: String
  val joinPendingBanner: String
  val userAlreadyInAnotherMessError: String
  val emptyMessNameError: String
  val emptyMessAreaError: String
  val genericActionError: String
  val regenerateInviteCodeBtn: String
  val regenerateInviteCodeConfirmTitle: String
  val regenerateInviteCodeConfirmMsg: String
  val inviteCodeRegeneratedMsg: String
  val leaveMessRow: String
  val leaveMessConfirmTitle: String
  val leaveMessConfirmMsg: String
  val managerCannotLeaveMsg: String
  val leftMessSuccessMsg: String
  val noOtherMembersToTransferMsg: String
  val checkingMessStatusMsg: String
  val okBtn: String
  val managerBadge: String
  val memberBadge: String
  val totalMembers: String
  val todaysMeals: String
  val totalBazar: String
  val totalDeposit: String
  val dueAndAdvanceTitle: String
  val dueLabel: String
  val advanceLabel: String
  val pendingRequestsTitle: String
  val approveBtn: String
  val rejectBtn: String
  val noPendingRequests: String
  val recentActivityTitle: String
  val myMeals: String
  val myDeposit: String
  val myBalance: String
  val myAccountTitle: String
  val mealBillLabel: String
  val noticeBoardTitle: String
  val mealsScreenTitle: String
  val memberCol: String
  val breakfastCol: String
  val lunchCol: String
  val dinnerCol: String
  val totalCol: String
  val bazarScreenTitle: String
  val monthlyTotalBazar: String
  val totalEntriesLabel: String
  val addBazarTitle: String
  val bazarItemsLabel: String
  val amountTakaLabel: String
  val saveBtn: String
  val cancelBtn: String
  val membersScreenTitle: String
  val dailyMealsTab: String
  val monthlyAccountsTab: String
  val transferManagerTitle: String
  val transferManagerSelectMemberTitle: String
  val transferManagerConfirmTitle: String
  val transferManagerConfirmBtn: String
  val transferManagerSuccessMsg: String
  val noticesRow: String
  val reportsRow: String
  val documentsRow: String
  val settingsRow: String
  val logoutRow: String
  val navHome: String
  val navMembers: String
  val navBazar: String
  val navHisab: String
  val navProfile: String
  val closeBtn: String
  val mealRateLabel: String
  val bazarAddedMsg: String
  val requestApprovedMsg: String
  val requestRejectedMsg: String
  val activeLanguageLabel: String
  val messInfoLabel: String
  val memberProfileTitle: String
  val callBtn: String
  val notProvidedLabel: String
  val joinedDateLabel: String
  val memberRoleManagerLabel: String
  val memberRoleMemberLabel: String
  val memberPhoneLabel: String
  val memberEmailLabel: String
  val memberProfileLoadError: String
  val dialerUnavailableMsg: String
  val myWalletTitle: String
  val myWalletProfileRow: String
  val viewWalletHint: String
  val currentBalanceLabel: String
  val allDepositsTitle: String
  val recordDepositBtn: String
  val recordDepositTitle: String
  val selectMemberLabel: String
  val depositAmountLabel: String
  val depositMethodLabel: String
  val methodCashLabel: String
  val methodBkashLabel: String
  val methodNagadLabel: String
  val methodBankLabel: String
  val optionalNoteLabel: String
  val confirmBtn: String
  val depositSuccessTitle: String
  val newBalanceLabel: String
  val receiptReadyMsg: String
  val viewReceiptBtn: String
  val deductMoneyBtn: String
  val deductMoneyTitle: String
  val deductReasonLabel: String
  val deductionSuccessMsg: String
  val depositHistoryTitle: String
  val noDepositHistoryMsg: String
  val entryDepositLabel: String
  val entryDeductionLabel: String
  val entryReversalLabel: String
  val entryReversedTag: String
  val reverseEntryBtn: String
  val reverseConfirmTitle: String
  val reverseConfirmMsg: String
  val reversalSuccessMsg: String
  val invalidAmountError: String
  val futureDateNotAllowedError: String
  val selectMemberError: String
  val shareReceiptBtn: String
  val receiptDetailTitle: String
  val deductionReceiptTitle: String
  val receiptNoLabel: String
  val dateTimeLabel: String
  val receivedByLabel: String
  val thanksLabel: String
  val shareUnavailableMsg: String
  val receiptNotFoundMsg: String
  val doneBtn: String
  val monthlySettlementBtn: String
  val settlementScreenTitle: String
  val billAmountLabel: String
  val totalMealsOptionalLabel: String
  val settlementResultLabel: String
  val willReceiveLabel: String
  val willPayLabel: String
  val settledEvenLabel: String
  val handoverDateLabel: String
  val selectHandoverDateBtn: String
  val confirmSettlementBtn: String
  val settlementConfirmDialogTitle: String
  val totalBillSummaryLabel: String
  val totalReceivableSummaryLabel: String
  val totalPayableSummaryLabel: String
  val settlementCreatedSuccessMsg: String
  val monthlyStatementsSectionTitle: String
  val statementDetailTitle: String
  val finalResultLabel: String
  val monthLabel: String
  val deductionsTotalLabel: String
  val managerLabel: String
  val statementNotFoundMsg: String
  val markSettledCompletedBtn: String
  val markSettledConfirmTitle: String
  val markSettledConfirmMsg: String
  val settlementCompletedBadge: String
  val settlementCompletedSuccessMsg: String
  val settlementPendingBadge: String
  val walletWillReceiveLabel: String
  val walletDueExistsLabel: String
  val entrySettlementLabel: String
  val entrySettlementClearLabel: String
  val settlementProgressLabel: String
  val viewStatementBtn: String
  val sendDueReminderBtn: String
  val lastReminderPrefix: String
  val dueReminderTitle: String
  val dueReminderSentMsg: String
  val guestCol: String
  val todaysTotalMealsLabel: String
  val readOnlyMealSheetHint: String
  val todayTag: String
  val bazarDateLabel: String
  val selectBuyerLabel: String
  val bazarMemberTotalsTitle: String
  val bazarEntryCountSuffix: String
  val myBazarTitle: String
  val myBazarMonthTotalLabel: String
  val myBazarEmptyMsg: String
  val memberBazarEmptyMsg: String
  val previousMonthCd: String
  val nextMonthCd: String
  val myBazarSharedTotalPrefix: String
  val myBazarSharedSplitSuffix: String
  val quickPickBazarItemsLabel: String
  val bazarStep1Title: String
  val bazarStep2Title: String
  val bazarStepProgressLabel: String
  val bazarSelectedBuyersCounter: String
  val nextBtn: String
  val changeBtn: String
  val bazarNoteLabel: String
  val bazarReceiptPhotoLabel: String
  val attachReceiptPhotoBtn: String
  val changeReceiptPhotoBtn: String
  val removePhotoBtn: String
  val editBazarTitle: String
  val deleteBazarConfirmTitle: String
  val deleteBazarConfirmMsg: String
  val deleteBtn: String
  val bazarUpdatedMsg: String
  val bazarDeletedMsg: String
  val bazarAddedPhotoFailedMsg: String
  val noBazarEntriesMsg: String
  val invalidBazarItemsError: String
  val bazarReceiptTitle: String
  val extraExpensesTitle: String
  val addExtraExpenseTitle: String
  val editExtraExpenseTitle: String
  val extraExpenseTitleLabel: String
  val splitTypeLabel: String
  val splitEqualOption: String
  val splitCustomOption: String
  val splitCustomMembersSuffix: String
  val pickSplitMembersHint: String
  val noExtraExpensesMsg: String
  val extraExpenseAddedMsg: String
  val extraExpenseUpdatedMsg: String
  val extraExpenseDeletedMsg: String
  val deleteExtraExpenseConfirmTitle: String
  val deleteExtraExpenseConfirmMsg: String
  val invalidExpenseTitleError: String
  val selectSplitMembersError: String
  val totalExtraExpensesLabel: String
  val totalActualMealsLabel: String
  val totalChargeableMealsLabel: String
  val minimumMealLabel: String
  val minimumMealSettingFieldLabel: String
  val messSettingsTitle: String
  val minimumMealUpdatedMsg: String
  val invalidMinimumMealError: String
  val chargeableMealsCol: String
  val actualMealsCol: String
  val extraShareCol: String
  val totalBillCol: String
  val estimatedMealRateLabel: String
  val estimatedBillLabel: String
  val estimateDisclaimerNote: String
  val memberTableTitle: String
  val autoCalculatedHint: String
  val resetAllAccountsBtn: String
  val resetMonthConfirmTitle: String
  val resetMonthConfirmMsg: String
  val resetMonthSuccessMsg: String
  val monthClosedBannerTitle: String
  val monthClosedBannerDesc: String
  val monthClosedEntryBlockedError: String
  val resetRequiresAllCompletedHint: String
  val monthlyReportsTitle: String
  val monthlyReportDetailTitle: String
  val noMonthlyReportsMsg: String
  val monthlyReportsRetentionNote: String
  val mealRateGraphRow: String
  val mealRateGraphTitle: String
  val mealRateTrendChartTitle: String
  val noMealRateGraphDataMsg: String
  val averageMealRateLabel: String
  val lowestMealRateLabel: String
  val highestMealRateLabel: String
  val liveCurrentMonthBadge: String
  val closedMonthBadge: String
  val reportNotFoundMsg: String
  val viewSavedReportBtn: String
  val preparedByManagerLabel: String
  val memberBreakdownTitle: String
  val reportTotalsSummaryTitle: String
  val mealsShortCol: String
  val depositShortCol: String
  val billShortCol: String
  val resultShortCol: String
  val memberAlreadySettledError: String
  val reportTotalActualMealsLabel: String
  val reportTotalChargeableMealsLabel: String
  val reportChargeableShortLabel: String
  val reportMealRateChargeableNote: String
  val editProfileBtn: String
  val editProfileTitle: String
  val tapToChangePhotoHint: String
  val emailCannotChangeNote: String
  val emptyProfileNameError: String
  val invalidBdPhoneError: String
  val profileUpdatedMsg: String
  val kickMemberBtn: String
  val kickMemberConfirmTitle: String
  val kickMemberWarningMsg: String
  val kickMemberConfirmBtn: String
  val kickMemberSuccessMsg: String
  val cannotKickManagerError: String
  val noticesScreenTitle: String
  val newNoticeBtn: String
  val createNoticeTitle: String
  val noticeTitleLabel: String
  val noticeBodyLabel: String
  val publishNoticeBtn: String
  val noticePostedMsg: String
  val noticeDeletedMsg: String
  val deleteNoticeConfirmTitle: String
  val deleteNoticeConfirmMsg: String
  val noNoticesMsg: String
  val emptyNoticeTitleError: String
  val emptyNoticeBodyError: String
  val notificationsScreenTitle: String
  val noNotificationsMsg: String
  val notificationsBellContentDesc: String
  val notificationPermissionTitle: String
  val notificationPermissionMessage: String
  val allowNotificationsBtn: String
  val laterBtn: String
  val ownMealsThisMonthLabel: String
  val ownDepositsThisMonthLabel: String
  val ownEstimatedBillLabel: String
  val mealOffTitle: String
  val mealOffShortBadge: String
  val mealOffSubtitleMember: String
  val mealOffSubtitleManager: String
  val permanentMealOffTitle: String
  val permanentMealOffHint: String
  val permanentMealOffBadge: String
  val temporaryMealOffTitle: String
  val selectMealOffDateLabel: String
  val selectMealsToTurnOffLabel: String
  val saveMealOffBtn: String
  val myMealOffListTitle: String
  val noPermanentMealOffMsg: String
  val noTemporaryMealOffMsg: String
  val mealOffSavedMsg: String
  val mealOffRemovedMsg: String
  val permanentMealOffUpdatedMsg: String
  val pastDateMealOffError: String
  val selectAtLeastOneMealOffError: String
  val mealOffNotifTitle: String
  val permanentMealOffActiveLabel: String
  val mealOffCountSuffix: String
  val forceUpdateBadge: String
  val forceUpdateTitle: String
  val forceUpdateSubtitle: String
  val currentVersionLabel: String
  val newVersionLabel: String
  val releaseNotesTitle: String
  val downloadUpdateBtn: String
  val checkAgainBtn: String
  val checkingUpdateLabel: String
  val downloadLinkOpenError: String
  val mandatoryUpdateBlockedHint: String
}

private object BnAppStrings : AppStrings {
  override val isBn = true
  override val appName = "AmarMess"
  override val tagline = "আপনার মেস, আপনার হিসাব"
  override val chooseLanguage = "ভাষা বেছে নিন"
  override val chooseLanguageSub = "অ্যাপের ভাষা নির্বাচন করুন"
  override val bengaliLabel = "বাংলা"
  override val englishLabel = "English"
  override val continueBtn = "চালিয়ে যান"
  override val loginTitle = "লগইন করুন"
  override val loginSub = "আপনার মেস অ্যাকাউন্টে প্রবেশ করুন"
  override val phoneLabel = "মোবাইল নম্বর"
  override val phoneHint = "017XXXXXXXX"
  override val passwordLabel = "পাসওয়ার্ড"
  override val loginBtn = "লগইন"
  override val noAccountRegister = "অ্যাকাউন্ট নেই? রেজিস্ট্রেশন করুন"
  override val forgotPassword = "পাসওয়ার্ড ভুলে গেছেন?"
  override val resetPasswordTitle = "পাসওয়ার্ড রিসেট"
  override val resetPasswordDesc = "আপনার নিবন্ধিত ইমেইল লিখুন, পাসওয়ার্ড রিসেট লিংক পাঠানো হবে।"
  override val sendResetLink = "লিংক পাঠান"
  override val resetSentMsg = "পাসওয়ার্ড রিসেট লিংক ইমেইলে পাঠানো হয়েছে"
  override val registerTitle = "নতুন অ্যাকাউন্ট"
  override val registerSub = "আমার মেসে রেজিস্ট্রেশন করুন"
  override val fullNameLabel = "নাম"
  override val emailLabel = "ইমেইল"
  override val registerBtn = "রেজিস্ট্রেশন"
  override val alreadyHaveAccount = "ইতিমধ্যে অ্যাকাউন্ট আছে? লগইন করুন"
  override val emailHint = "example@email.com"
  override val continueWithGoogle = "Google দিয়ে চালিয়ে যান"
  override val orDivider = "অথবা"
  override val errorEmptyEmail = "ইমেইল ঠিকানা লিখুন"
  override val errorInvalidEmail = "সঠিক ইমেইল ঠিকানা লিখুন"
  override val errorEmptyPassword = "পাসওয়ার্ড লিখুন"
  override val errorWeakPassword = "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে"
  override val errorPasswordMismatch = "পাসওয়ার্ড দুটি মেলেনি"
  override val errorEmptyName = "আপনার নাম লিখুন"
  override val errorEmptyPhone = "মোবাইল নম্বর লিখুন"
  override val errorWrongPassword = "পাসওয়ার্ড সঠিক নয়"
  override val errorUserNotFound = "এই ইমেইল দিয়ে কোনো অ্যাকাউন্ট পাওয়া যায়নি"
  override val errorNetworkProblem = "ইন্টারনেট সংযোগে সমস্যা, আবার চেষ্টা করুন"
  override val errorEmailInUse = "এই ইমেইল দিয়ে ইতিমধ্যে অ্যাকাউন্ট রয়েছে"
  override val errorGoogleSignInFailed = "Google সাইন-ইন সম্পন্ন করা যায়নি, আবার চেষ্টা করুন"
  override val errorGenericLogin = "লগইন করা যায়নি, আবার চেষ্টা করুন"
  override val errorGenericRegister = "রেজিস্ট্রেশন সম্পন্ন করা যায়নি, আবার চেষ্টা করুন"
  override val addPhotoLabel = "ছবি যোগ করুন"
  override val photoUploadFailedError = "ছবি সংরক্ষণ করা যায়নি, আবার চেষ্টা করুন"
  override val noMessTitle = "আপনি এখনো কোনো মেসে যোগ দেননি"
  override val noMessSubtitle = "নতুন একটি মেস তৈরি করুন অথবা ইনভাইটেশন কোড ব্যবহার করে আপনার বর্তমান মেসে যুক্ত হন।"
  override val createNewMessBtn = "নতুন মেস তৈরি করুন"
  override val joinWithCodeBtn = "Invitation Code দিয়ে Join করুন"
  override val createMessTitle = "নতুন মেস তৈরি করুন"
  override val messNameLabel = "মেসের নাম"
  override val messAddressLabel = "এলাকা / ঠিকানা"
  override val creatorBecomesManagerNote = "মেস তৈরি করলে আপনি প্রথম ম্যানেজার হিসেবে দায়িত্ব পাবেন এবং সদস্যদের যোগ করার কোড তৈরি হবে।"
  override val createMessSubmitBtn = "মেস তৈরি করুন"
  override val messCreatedTitle = "মেস তৈরি হয়েছে"
  override val invitationCodeLabel = "মেস ইনভাইটেশন কোড"
  override val copyCodeBtn = "কোড কপি করুন"
  override val codeCopiedToast = "কোড কপি করা হয়েছে"
  override val goToDashboardBtn = "ড্যাশবোর্ডে যান"
  override val joinMessTitle = "মেসে যোগ দিন"
  override val enterInviteCodeLabel = "Invitation Code লিখুন (যেমন: MES-7K2Q9X)"
  override val sendJoinRequestBtn = "Join Request পাঠান"
  override val joinManagerApprovalNote = "অনুরোধ পাঠানোর পর মেস ম্যানেজার অনুমোদন করলে আপনি মেসে যুক্ত হবেন।"
  override val requestSentTitle = "আপনার অনুরোধ পাঠানো হয়েছে"
  override val requestSentDesc = "মেস ম্যানেজারের অনুমোদনের জন্য অপেক্ষা করা হচ্ছে। অনুমোদন হলেই আপনি মেসের সকল হিসাব দেখতে পারবেন।"
  override val backToHomeBtn = "পিছনে যান"
  override val invalidInviteCodeError = "এই ইনভাইটেশন কোডটি সঠিক নয় বা আর চালু নেই"
  override val alreadyInMessError = "তুমি ইতিমধ্যে একটি মেসের সদস্য। নতুন মেসে যোগ দিতে আগে বর্তমান মেস Leave করো।"
  override val duplicatePendingRequestError = "তোমার অনুরোধ ইতিমধ্যে পাঠানো হয়েছে, ম্যানেজারের অনুমোদনের অপেক্ষায় আছে।"
  override val joinRejectedBanner = "তোমার Join অনুরোধটি অনুমোদিত হয়নি।"
  override val joinPendingBanner = "তোমার Join অনুরোধটি ম্যানেজারের অনুমোদনের অপেক্ষায় আছে।"
  override val userAlreadyInAnotherMessError = "এই ব্যবহারকারী ইতিমধ্যে অন্য একটি মেসের সদস্য।"
  override val emptyMessNameError = "মেসের নাম লিখুন"
  override val emptyMessAreaError = "এলাকা / ঠিকানা লিখুন"
  override val genericActionError = "কাজটি সম্পন্ন করা যায়নি, আবার চেষ্টা করুন"
  override val regenerateInviteCodeBtn = "নতুন Invitation Code তৈরি করুন"
  override val regenerateInviteCodeConfirmTitle = "নতুন Invitation Code তৈরি"
  override val regenerateInviteCodeConfirmMsg = "নতুন Invitation Code তৈরি করলে পুরোনো কোডটি অকার্যকর হয়ে যাবে। আপনি কি নিশ্চিত?"
  override val inviteCodeRegeneratedMsg = "নতুন Invitation Code তৈরি হয়েছে"
  override val leaveMessRow = "মেস থেকে Leave করুন"
  override val leaveMessConfirmTitle = "মেস থেকে Leave করুন"
  override val leaveMessConfirmMsg = "তুমি কি নিশ্চিত? Leave করলে তুমি আর এই মেসের ডেটা দেখতে পারবে না। তোমার পুরোনো হিসাবের রেকর্ড মেসে থেকে যাবে।"
  override val managerCannotLeaveMsg = "তুমি এই মেসের ম্যানেজার। Leave করার আগে অন্য একজন সদস্যের কাছে ম্যানেজারের দায়িত্ব হস্তান্তর করতে হবে।"
  override val leftMessSuccessMsg = "আপনি মেস থেকে Leave করেছেন"
  override val noOtherMembersToTransferMsg = "দায়িত্ব হস্তান্তরের জন্য মেসে অন্য কোনো সক্রিয় সদস্য নেই।"
  override val checkingMessStatusMsg = "মেসের তথ্য যাচাই করা হচ্ছে..."
  override val okBtn = "ঠিক আছে"
  override val managerBadge = "ম্যানেজার"
  override val memberBadge = "সদস্য"
  override val totalMembers = "মোট সদস্য"
  override val todaysMeals = "আজকের মিল"
  override val totalBazar = "মোট বাজার"
  override val totalDeposit = "মোট জমা"
  override val dueAndAdvanceTitle = "বকেয়া ও অগ্রিম"
  override val dueLabel = "বকেয়া"
  override val advanceLabel = "অগ্রিম"
  override val pendingRequestsTitle = "Pending অনুরোধ"
  override val approveBtn = "অনুমোদন"
  override val rejectBtn = "বাতিল"
  override val noPendingRequests = "কোনো পেন্ডিং অনুরোধ নেই"
  override val recentActivityTitle = "সাম্প্রতিক কার্যক্রম"
  override val myMeals = "আমার মিল"
  override val myDeposit = "আমার জমা"
  override val myBalance = "আমার ব্যালেন্স"
  override val myAccountTitle = "আমার হিসাব"
  override val mealBillLabel = "মিলের বিল"
  override val noticeBoardTitle = "নোটিশ বোর্ড"
  override val mealsScreenTitle = "মিল এন্ট্রি"
  override val memberCol = "সদস্য"
  override val breakfastCol = "সকাল"
  override val lunchCol = "দুপুর"
  override val dinnerCol = "রাত"
  override val totalCol = "মোট"
  override val bazarScreenTitle = "বাজার হিসাব"
  override val monthlyTotalBazar = "মাসিক মোট বাজার"
  override val totalEntriesLabel = "মোট এন্ট্রি"
  override val addBazarTitle = "নতুন বাজার এন্ট্রি"
  override val bazarItemsLabel = "বাজারের বিবরণ (যেমন: চাল, ডাল, মুরগি)"
  override val amountTakaLabel = "মোট টাকা (৳)"
  override val saveBtn = "সংরক্ষণ করুন"
  override val cancelBtn = "বাতিল"
  override val membersScreenTitle = "মেস সদস্যবৃন্দ"
  override val dailyMealsTab = "দৈনিক মিল"
  override val monthlyAccountsTab = "মাসিক হিসাব"
  override val transferManagerTitle = "ম্যানেজারের দায়িত্ব হস্তান্তর"
  override val transferManagerSelectMemberTitle = "নতুন ম্যানেজার নির্বাচন করুন"
  override val transferManagerConfirmTitle = "দায়িত্ব হস্তান্তর নিশ্চিত করুন"
  override val transferManagerConfirmBtn = "নিশ্চিত করুন"
  override val transferManagerSuccessMsg = "ম্যানেজারের দায়িত্ব হস্তান্তর সম্পন্ন হয়েছে"
  override val noticesRow = "নোটিশ"
  override val reportsRow = "রিপোর্ট"
  override val documentsRow = "ডকুমেন্ট"
  override val settingsRow = "সেটিংস"
  override val logoutRow = "লগআউট"
  override val navHome = "হোম"
  override val navMembers = "সদস্য"
  override val navBazar = "বাজার"
  override val navHisab = "হিসাব"
  override val navProfile = "প্রোফাইল"
  override val closeBtn = "বন্ধ করুন"
  override val mealRateLabel = "মিল রেট"
  override val bazarAddedMsg = "নতুন বাজার যোগ করা হয়েছে"
  override val requestApprovedMsg = "অনুরোধ অনুমোদন করা হয়েছে"
  override val requestRejectedMsg = "অনুরোধ বাতিল করা হয়েছে"
  override val activeLanguageLabel = "ভাষা"
  override val messInfoLabel = "মেসের তথ্য"
  override val memberProfileTitle = "সদস্য প্রোফাইল"
  override val callBtn = "কল করুন"
  override val notProvidedLabel = "দেওয়া হয়নি"
  override val joinedDateLabel = "যোগদানের তারিখ"
  override val memberRoleManagerLabel = "ম্যানেজার"
  override val memberRoleMemberLabel = "সদস্য"
  override val memberPhoneLabel = "মোবাইল নম্বর"
  override val memberEmailLabel = "ইমেইল"
  override val memberProfileLoadError = "সদস্যের তথ্য লোড করা যায়নি"
  override val dialerUnavailableMsg = "ফোন ডায়ালার খোলা যায়নি"
  override val myWalletTitle = "আমার ওয়ালেট"
  override val myWalletProfileRow = "আমার ওয়ালেট ও রসিদ"
  override val viewWalletHint = "ওয়ালেট দেখুন"
  override val currentBalanceLabel = "বর্তমান ব্যালেন্স"
  override val allDepositsTitle = "সব জমার তালিকা"
  override val recordDepositBtn = "টাকা জমা করুন"
  override val recordDepositTitle = "টাকা জমা করুন"
  override val selectMemberLabel = "সদস্য নির্বাচন করুন"
  override val depositAmountLabel = "টাকার পরিমাণ (৳)"
  override val depositMethodLabel = "জমার মাধ্যম"
  override val methodCashLabel = "নগদ (ক্যাশ)"
  override val methodBkashLabel = "বিকাশ"
  override val methodNagadLabel = "নগদ (মোবাইল)"
  override val methodBankLabel = "ব্যাংক"
  override val optionalNoteLabel = "নোট (ঐচ্ছিক)"
  override val confirmBtn = "নিশ্চিত করুন"
  override val depositSuccessTitle = "জমা সম্পন্ন হয়েছে"
  override val newBalanceLabel = "নতুন ব্যালেন্স"
  override val receiptReadyMsg = "রসিদ তৈরি হয়েছে"
  override val viewReceiptBtn = "রসিদ দেখুন"
  override val deductMoneyBtn = "টাকা কেটে নিন"
  override val deductMoneyTitle = "টাকা কেটে নিন"
  override val deductReasonLabel = "কারণ (ঐচ্ছিক)"
  override val deductionSuccessMsg = "টাকা কেটে নেওয়া সম্পন্ন হয়েছে"
  override val depositHistoryTitle = "জমার ইতিহাস"
  override val noDepositHistoryMsg = "এখনো কোনো লেনদেন হয়নি"
  override val entryDepositLabel = "জমা"
  override val entryDeductionLabel = "কেটে নেওয়া হয়েছে"
  override val entryReversalLabel = "সংশোধনী"
  override val entryReversedTag = "বাতিলকৃত"
  override val reverseEntryBtn = "ভুল সংশোধন করুন"
  override val reverseConfirmTitle = "ভুল সংশোধন নিশ্চিত করুন"
  override val reverseConfirmMsg = "এই এন্ট্রিটি বাতিল করতে একটি সংশোধনী এন্ট্রি যোগ করা হবে। মূল এন্ট্রিটিও ইতিহাসে থেকে যাবে।"
  override val reversalSuccessMsg = "সংশোধনী এন্ট্রি যোগ করা হয়েছে"
  override val invalidAmountError = "সঠিক টাকার পরিমাণ লিখুন"
  override val futureDateNotAllowedError = "ভবিষ্যতের তারিখ দেওয়া যাবে না"
  override val selectMemberError = "একজন সদস্য নির্বাচন করুন"
  override val shareReceiptBtn = "শেয়ার করুন"
  override val receiptDetailTitle = "জমার রসিদ"
  override val deductionReceiptTitle = "টাকা কাটার রসিদ"
  override val receiptNoLabel = "রসিদ নম্বর"
  override val dateTimeLabel = "তারিখ ও সময়"
  override val receivedByLabel = "গ্রহণ করেছেন"
  override val thanksLabel = "ধন্যবাদ"
  override val shareUnavailableMsg = "শেয়ার করার জন্য কোনো অ্যাপ পাওয়া যায়নি"
  override val receiptNotFoundMsg = "রসিদের তথ্য পাওয়া যায়নি"
  override val doneBtn = "সম্পন্ন"
  override val monthlySettlementBtn = "মাসের হিসাব ও নিষ্পত্তি"
  override val settlementScreenTitle = "মাসের মিল হিসাব ও নিষ্পত্তি"
  override val billAmountLabel = "মোট বিল (কত টাকা খেয়েছে)"
  override val totalMealsOptionalLabel = "মোট মিল (ঐচ্ছিক)"
  override val settlementResultLabel = "ফলাফল"
  override val willReceiveLabel = "পাবে"
  override val willPayLabel = "দেবে"
  override val settledEvenLabel = "মিলে গেছে"
  override val handoverDateLabel = "টাকা হস্তান্তরের তারিখ"
  override val selectHandoverDateBtn = "তারিখ নির্বাচন করুন"
  override val confirmSettlementBtn = "নিষ্পত্তি নিশ্চিত করুন"
  override val settlementConfirmDialogTitle = "মাসের নিষ্পত্তি নিশ্চিত করুন"
  override val totalBillSummaryLabel = "মোট বিল"
  override val totalReceivableSummaryLabel = "মোট পাবে"
  override val totalPayableSummaryLabel = "মোট দেবে"
  override val settlementCreatedSuccessMsg = "মাসের হিসাব ও নিষ্পত্তি সম্পন্ন হয়েছে"
  override val monthlyStatementsSectionTitle = "মাসিক হিসাবের রসিদ"
  override val statementDetailTitle = "মাসিক মিল হিসাব"
  override val finalResultLabel = "চূড়ান্ত ফলাফল"
  override val monthLabel = "মাস"
  override val deductionsTotalLabel = "মোট কেটে নেওয়া"
  override val managerLabel = "ম্যানেজার"
  override val statementNotFoundMsg = "মাসিক হিসাবের তথ্য পাওয়া যায়নি"
  override val markSettledCompletedBtn = "নিষ্পত্তি সম্পন্ন"
  override val markSettledConfirmTitle = "নগদ নিষ্পত্তি নিশ্চিত করুন"
  override val markSettledConfirmMsg = "নগদ টাকা লেনদেন সম্পন্ন হয়ে থাকলে নিশ্চিত করুন। এতে সদস্যের ব্যালেন্স ৳0 হয়ে যাবে।"
  override val settlementCompletedBadge = "নিষ্পত্তি সম্পন্ন"
  override val settlementCompletedSuccessMsg = "নগদ নিষ্পত্তি সম্পন্ন হয়েছে"
  override val settlementPendingBadge = "অপেক্ষমাণ"
  override val walletWillReceiveLabel = "ফেরত পাবেন"
  override val walletDueExistsLabel = "বকেয়া আছে"
  override val entrySettlementLabel = "মাসিক বিল"
  override val entrySettlementClearLabel = "নিষ্পত্তি সম্পন্ন"
  override val settlementProgressLabel = "নিষ্পত্তি"
  override val viewStatementBtn = "স্টেটমেন্ট দেখুন"
  override val sendDueReminderBtn = "রিমাইন্ডার পাঠান"
  override val lastReminderPrefix = "শেষ রিমাইন্ডার"
  override val dueReminderTitle = "বকেয়া রিমাইন্ডার"
  override val dueReminderSentMsg = "রিমাইন্ডার পাঠানো হয়েছে"
  override val guestCol = "গেস্ট"
  override val todaysTotalMealsLabel = "সর্বমোট মিল"
  override val readOnlyMealSheetHint = "শুধুমাত্র ম্যানেজার মিল পরিবর্তন করতে পারবেন"
  override val todayTag = "আজ"
  override val bazarDateLabel = "তারিখ"
  override val selectBuyerLabel = "বাজারকারী"
  override val bazarMemberTotalsTitle = "কে কত বাজার করলো"
  override val bazarEntryCountSuffix = "টি এন্ট্রি"
  override val myBazarTitle = "আমার বাজার"
  override val myBazarMonthTotalLabel = "এই মাসের মোট"
  override val myBazarEmptyMsg = "এই মাসে আপনার কোনো বাজার এন্ট্রি নেই।"
  override val memberBazarEmptyMsg = "এই মাসে এই সদস্যের কোনো বাজার এন্ট্রি নেই।"
  override val previousMonthCd = "আগের মাস"
  override val nextMonthCd = "পরের মাস"
  override val myBazarSharedTotalPrefix = "মোট"
  override val myBazarSharedSplitSuffix = "জনের মধ্যে সমান ভাগ"
  override val quickPickBazarItemsLabel = "দ্রুত আইটেম বাছাই"
  override val bazarStep1Title = "কে বাজার করেছে"
  override val bazarStep2Title = "কী বাজার করেছে"
  override val bazarStepProgressLabel = "ধাপ"
  override val bazarSelectedBuyersCounter = "নির্বাচিত"
  override val nextBtn = "পরবর্তী"
  override val changeBtn = "পরিবর্তন"
  override val bazarNoteLabel = "নোট (ঐচ্ছিক)"
  override val bazarReceiptPhotoLabel = "রসিদের ছবি (ঐচ্ছিক)"
  override val attachReceiptPhotoBtn = "ছবি সংযুক্ত করুন"
  override val changeReceiptPhotoBtn = "ছবি পরিবর্তন করুন"
  override val removePhotoBtn = "ছবি সরান"
  override val editBazarTitle = "বাজার এন্ট্রি সম্পাদনা"
  override val deleteBazarConfirmTitle = "বাজার এন্ট্রি মুছে ফেলবেন?"
  override val deleteBazarConfirmMsg = "এই বাজার এন্ট্রিটি স্থায়ীভাবে মুছে ফেলা হবে। আপনি কি নিশ্চিত?"
  override val deleteBtn = "মুছে ফেলুন"
  override val bazarUpdatedMsg = "বাজার এন্ট্রি আপডেট হয়েছে"
  override val bazarDeletedMsg = "বাজার এন্ট্রি মুছে ফেলা হয়েছে"
  override val bazarAddedPhotoFailedMsg = "বাজার এন্ট্রি সংরক্ষিত হয়েছে, তবে রসিদের ছবি সংরক্ষণ করা যায়নি"
  override val noBazarEntriesMsg = "এই মাসে এখনো কোনো বাজার এন্ট্রি হয়নি"
  override val invalidBazarItemsError = "বাজারে কী কেনা হয়েছে তা লিখুন"
  override val bazarReceiptTitle = "বাজারের রসিদ"
  override val extraExpensesTitle = "অন্যান্য খরচ"
  override val addExtraExpenseTitle = "নতুন খরচ যোগ করুন"
  override val editExtraExpenseTitle = "খরচ সম্পাদনা"
  override val extraExpenseTitleLabel = "খরচের নাম"
  override val splitTypeLabel = "ভাগের ধরন"
  override val splitEqualOption = "সবার মধ্যে সমান ভাগ"
  override val splitCustomOption = "নির্দিষ্ট সদস্যদের মধ্যে"
  override val splitCustomMembersSuffix = "জনের মধ্যে ভাগ"
  override val pickSplitMembersHint = "কারা এই খরচ ভাগ করবেন নির্বাচন করুন"
  override val noExtraExpensesMsg = "এই মাসে এখনো কোনো অতিরিক্ত খরচ যোগ হয়নি"
  override val extraExpenseAddedMsg = "নতুন খরচ যোগ করা হয়েছে"
  override val extraExpenseUpdatedMsg = "খরচের তথ্য আপডেট হয়েছে"
  override val extraExpenseDeletedMsg = "খরচটি মুছে ফেলা হয়েছে"
  override val deleteExtraExpenseConfirmTitle = "খরচ মুছে ফেলবেন?"
  override val deleteExtraExpenseConfirmMsg = "এই অতিরিক্ত খরচটি স্থায়ীভাবে মুছে ফেলা হবে। আপনি কি নিশ্চিত?"
  override val invalidExpenseTitleError = "খরচের নাম লিখুন"
  override val selectSplitMembersError = "অন্তত একজন সদস্য নির্বাচন করুন"
  override val totalExtraExpensesLabel = "অন্যান্য খরচের মোট"
  override val totalActualMealsLabel = "মোট মিল"
  override val totalChargeableMealsLabel = "মোট Chargeable মিল"
  override val minimumMealLabel = "সর্বনিম্ন মিল"
  override val minimumMealSettingFieldLabel = "Minimum Meal (সর্বনিম্ন মিল)"
  override val messSettingsTitle = "মেস সেটিংস"
  override val minimumMealUpdatedMsg = "সর্বনিম্ন মিল আপডেট হয়েছে"
  override val invalidMinimumMealError = "সঠিক সর্বনিম্ন মিল সংখ্যা লিখুন"
  override val chargeableMealsCol = "Chargeable মিল"
  override val actualMealsCol = "তাদের মিল"
  override val extraShareCol = "অন্যান্য খরচের ভাগ"
  override val totalBillCol = "মোট বিল"
  override val estimatedMealRateLabel = "আনুমানিক মিল রেট"
  override val estimatedBillLabel = "আনুমানিক বিল"
  override val estimateDisclaimerNote = "এটি চলতি মাসের আনুমানিক হিসাব — চূড়ান্ত বিল মাসের নিষ্পত্তির সময় নির্ধারিত হবে।"
  override val memberTableTitle = "সদস্যভিত্তিক হিসাব"
  override val autoCalculatedHint = "স্বয়ংক্রিয় হিসাব থেকে পূরণ করা হয়েছে (প্রয়োজনে পরিবর্তন করুন)"
  override val resetAllAccountsBtn = "পুরো হিসাব রিসেট করুন"
  override val resetMonthConfirmTitle = "মাসের হিসাব রিসেট ও বন্ধ করুন"
  override val resetMonthConfirmMsg = "নিশ্চিত করলে এই মাসের একটি পূর্ণাঙ্গ রিপোর্ট তৈরি হয়ে সংরক্ষিত হবে, সবার ব্যালেন্স ৳০ থাকবে এবং এই মাসটি বন্ধ (Close) হয়ে যাবে। মাসটি বন্ধ হলে এই মাসে আর কোনো মিল, বাজার, জমা, টাকা কাটা বা অন্যান্য খরচ যোগ করা যাবে না।"
  override val resetMonthSuccessMsg = "মাসিক রিপোর্ট সংরক্ষিত হয়েছে এবং মাসটি বন্ধ করা হয়েছে"
  override val monthClosedBannerTitle = "এই মাসটি বন্ধ (Closed) করা হয়েছে"
  override val monthClosedBannerDesc = "মাসের চূড়ান্ত রিপোর্ট সংরক্ষিত হয়েছে। এই মাসে আর কোনো নতুন মিল, বাজার, জমা, টাকা কাটা বা অন্যান্য খরচ যোগ করা যাবে না।"
  override val monthClosedEntryBlockedError = "এই মাসটি ইতিমধ্যে বন্ধ করা হয়েছে — বন্ধ মাসে নতুন মিল, বাজার, জমা, টাকা কাটা বা অন্যান্য খরচ যোগ বা পরিবর্তন করা যাবে না।"
  override val resetRequiresAllCompletedHint = "সকল সদস্য \"নিষ্পত্তি সম্পন্ন\" হলে এই বাটনটি চালু হবে।"
  override val monthlyReportsTitle = "মাসিক রিপোর্ট"
  override val monthlyReportDetailTitle = "মাসিক রিপোর্টের বিবরণ"
  override val noMonthlyReportsMsg = "এখনো কোনো মাসিক রিপোর্ট সংরক্ষিত হয়নি"
  override val monthlyReportsRetentionNote = "ক্লোজ করা সব মাসের রিপোর্ট এখানে একসাথে সংরক্ষিত থাকে এবং পরবর্তী ম্যানেজারও সব রিপোর্ট দেখতে পারবেন। ১২ মাস (১ বছর) পূর্ণ হলে পুরোনো রিপোর্ট স্বয়ংক্রিয়ভাবে মুছে যাবে।"
  override val mealRateGraphRow = "মিল রেট গ্রাফ"
  override val mealRateGraphTitle = "মিল রেট গ্রাফ"
  override val mealRateTrendChartTitle = "মাসিক মিল রেটের গ্রাফ"
  override val noMealRateGraphDataMsg = "মিল রেট গ্রাফ দেখার জন্য এখনো পর্যাপ্ত বাজার বা মিলের হিসাব নেই।"
  override val averageMealRateLabel = "গড় রেট"
  override val lowestMealRateLabel = "সর্বনিম্ন"
  override val highestMealRateLabel = "সর্বোচ্চ"
  override val liveCurrentMonthBadge = "চলতি (লাইভ)"
  override val closedMonthBadge = "ক্লোজড"
  override val reportNotFoundMsg = "রিপোর্টের তথ্য পাওয়া যায়নি"
  override val viewSavedReportBtn = "সংরক্ষিত রিপোর্ট দেখুন"
  override val preparedByManagerLabel = "তৈরি করেছেন (ম্যানেজার)"
  override val memberBreakdownTitle = "সদস্যভিত্তিক হিসাব"
  override val reportTotalsSummaryTitle = "মাসের সারসংক্ষেপ"
  override val mealsShortCol = "মিল"
  override val depositShortCol = "জমা"
  override val billShortCol = "বিল"
  override val resultShortCol = "ফলাফল"
  override val memberAlreadySettledError = "এই সদস্যের এই মাসের নিষ্পত্তি সম্পন্ন হয়েছে"
  override val reportTotalActualMealsLabel = "মোট মিল (আসল)"
  override val reportTotalChargeableMealsLabel = "চার্জযোগ্য মিল"
  override val reportChargeableShortLabel = "চার্জযোগ্য"
  override val reportMealRateChargeableNote = "মিল রেট চার্জযোগ্য মিল দিয়ে হিসাব করা হয় (সর্বনিম্ন মিলের নিয়ম অনুযায়ী)"
  override val editProfileBtn = "এডিট করুন"
  override val editProfileTitle = "প্রোফাইল এডিট করুন"
  override val tapToChangePhotoHint = "ছবি পরিবর্তন করতে ট্যাপ করুন"
  override val emailCannotChangeNote = "ইমেইল পরিবর্তন করা যায় না"
  override val emptyProfileNameError = "নাম খালি রাখা যাবে না"
  override val invalidBdPhoneError = "সঠিক মোবাইল নম্বর দিন (01XXXXXXXXX)"
  override val profileUpdatedMsg = "প্রোফাইল আপডেট হয়েছে"
  override val kickMemberBtn = "মেস থেকে বের করুন"
  override val kickMemberConfirmTitle = "মেস থেকে বের করবেন?"
  override val kickMemberWarningMsg = "এই সদস্য মেসের সবকিছু দেখতে পাবে না। তার আগের মিল, জমা ও হিসাবের রেকর্ড থেকে যাবে (ইতিহাস মোছা হবে না)।"
  override val kickMemberConfirmBtn = "বের করুন"
  override val kickMemberSuccessMsg = "সদস্যকে মেস থেকে বের করা হয়েছে"
  override val cannotKickManagerError = "ম্যানেজারকে মেস থেকে বের করা যাবে না"
  override val noticesScreenTitle = "নোটিশ"
  override val newNoticeBtn = "নতুন নোটিশ"
  override val createNoticeTitle = "নতুন নোটিশ প্রকাশ করুন"
  override val noticeTitleLabel = "নোটিশের শিরোনাম"
  override val noticeBodyLabel = "বিস্তারিত বিবরণ"
  override val publishNoticeBtn = "প্রকাশ করুন"
  override val noticePostedMsg = "নতুন নোটিশ প্রকাশ করা হয়েছে"
  override val noticeDeletedMsg = "নোটিশ মুছে ফেলা হয়েছে"
  override val deleteNoticeConfirmTitle = "নোটিশ মুছে ফেলবেন?"
  override val deleteNoticeConfirmMsg = "এই নোটিশটি সবার তালিকা থেকে স্থায়ীভাবে মুছে যাবে।"
  override val noNoticesMsg = "এখনো কোনো নোটিশ প্রকাশ করা হয়নি"
  override val emptyNoticeTitleError = "নোটিশের শিরোনাম লিখুন"
  override val emptyNoticeBodyError = "নোটিশের বিস্তারিত লিখুন"
  override val notificationsScreenTitle = "নোটিফিকেশন"
  override val noNotificationsMsg = "এখনো কোনো নোটিফিকেশন আসেনি"
  override val notificationsBellContentDesc = "নোটিফিকেশন"
  override val notificationPermissionTitle = "নোটিফিকেশন চালু করুন"
  override val notificationPermissionMessage = "নোটিফিকেশন পেতে অনুমতি দিন — ম্যানেজার কিছু করলেই জানতে পারবেন"
  override val allowNotificationsBtn = "অনুমতি দিন"
  override val laterBtn = "পরে"
  override val ownMealsThisMonthLabel = "এই মাসের আসল মিল"
  override val ownDepositsThisMonthLabel = "এই মাসের মোট জমা"
  override val ownEstimatedBillLabel = "আনুমানিক বিল"
  override val mealOffTitle = "মিল ছুটি"
  override val mealOffShortBadge = "ছুটি"
  override val mealOffSubtitleMember = "স্থায়ী ও তারিখভিত্তিক মিল বন্ধ করুন"
  override val mealOffSubtitleManager = "কোন সদস্যের কোন মিল বন্ধ আছে দেখুন"
  override val permanentMealOffTitle = "স্থায়ী মিল ছুটি"
  override val permanentMealOffHint = "যে বেলা বন্ধ করবেন, সেটির জন্য কোনো দিনই মিল যোগ করা যাবে না।"
  override val permanentMealOffBadge = "স্থায়ী"
  override val temporaryMealOffTitle = "তারিখভিত্তিক মিল ছুটি"
  override val selectMealOffDateLabel = "তারিখ নির্বাচন করুন"
  override val selectMealsToTurnOffLabel = "কোন বেলা বন্ধ থাকবে?"
  override val saveMealOffBtn = "মিল ছুটি সংরক্ষণ করুন"
  override val myMealOffListTitle = "আমার মিল ছুটির তালিকা"
  override val noPermanentMealOffMsg = "কারো স্থায়ী মিল ছুটি চালু নেই"
  override val noTemporaryMealOffMsg = "কোনো তারিখভিত্তিক মিল ছুটি নেই"
  override val mealOffSavedMsg = "মিল ছুটি সংরক্ষণ করা হয়েছে"
  override val mealOffRemovedMsg = "মিল ছুটি বাতিল করা হয়েছে"
  override val permanentMealOffUpdatedMsg = "স্থায়ী মিল ছুটি আপডেট হয়েছে"
  override val pastDateMealOffError = "অতীতের তারিখে মিল ছুটি দেওয়া যাবে না"
  override val selectAtLeastOneMealOffError = "অন্তত একটি বেলা নির্বাচন করুন"
  override val mealOffNotifTitle = "মিল ছুটি"
  override val permanentMealOffActiveLabel = "স্থায়ীভাবে বন্ধ"
  override val mealOffCountSuffix = "টি ছুটি"
  override val forceUpdateBadge = "বাধ্যতামূলক আপডেট"
  override val forceUpdateTitle = "নতুন আপডেট পাওয়া গেছে!"
  override val forceUpdateSubtitle = "অ্যাপ ব্যবহার চালিয়ে যেতে অনুগ্রহ করে নতুন ভার্সনটি ডাউনলোড ও ইনস্টল করুন। আপডেট না দেওয়া পর্যন্ত অ্যাপে প্রবেশ করা যাবে না।"
  override val currentVersionLabel = "আপনার ভার্সন"
  override val newVersionLabel = "নতুন ভার্সন"
  override val releaseNotesTitle = "এই আপডেটে যা থাকছে"
  override val downloadUpdateBtn = "এখনই আপডেট ডাউনলোড করুন"
  override val checkAgainBtn = "আবার যাচাই করুন"
  override val checkingUpdateLabel = "যাচাই করা হচ্ছে..."
  override val downloadLinkOpenError = "ডাউনলোড লিংক খোলা যায়নি। অনুগ্রহ করে ব্রাউজার দিয়ে চেষ্টা করুন।"
  override val mandatoryUpdateBlockedHint = "আপডেট সম্পন্ন করে নতুন অ্যাপ ওপেন করলে স্বয়ংক্রিয়ভাবে প্রবেশ করতে পারবেন।"
}

private object EnAppStrings : AppStrings {
  override val isBn = false
  override val appName = "AmarMess"
  override val tagline = "Your Mess, Your Accounts, One App."
  override val chooseLanguage = "Choose Language"
  override val chooseLanguageSub = "Select your preferred app language"
  override val bengaliLabel = "বাংলা"
  override val englishLabel = "English"
  override val continueBtn = "Continue"
  override val loginTitle = "Sign In"
  override val loginSub = "Access your mess account"
  override val phoneLabel = "Phone Number"
  override val phoneHint = "017XXXXXXXX"
  override val passwordLabel = "Password"
  override val loginBtn = "Login"
  override val noAccountRegister = "No account? Register here"
  override val forgotPassword = "Forgot password?"
  override val resetPasswordTitle = "Reset Password"
  override val resetPasswordDesc = "Enter your registered email to receive a password reset link."
  override val sendResetLink = "Send Link"
  override val resetSentMsg = "Password reset link sent to your email"
  override val registerTitle = "Create Account"
  override val registerSub = "Register on AmarMess"
  override val fullNameLabel = "Full Name"
  override val emailLabel = "Email"
  override val registerBtn = "Register"
  override val alreadyHaveAccount = "Already have an account? Login"
  override val emailHint = "example@email.com"
  override val continueWithGoogle = "Continue with Google"
  override val orDivider = "or"
  override val errorEmptyEmail = "Enter your email address"
  override val errorInvalidEmail = "Enter a valid email address"
  override val errorEmptyPassword = "Enter your password"
  override val errorWeakPassword = "Password must be at least 6 characters"
  override val errorPasswordMismatch = "Passwords do not match"
  override val errorEmptyName = "Enter your full name"
  override val errorEmptyPhone = "Enter your mobile number"
  override val errorWrongPassword = "Incorrect password"
  override val errorUserNotFound = "No account found with this email"
  override val errorNetworkProblem = "Network connection error, please try again"
  override val errorEmailInUse = "An account already exists with this email"
  override val errorGoogleSignInFailed = "Google sign-in failed, please try again"
  override val errorGenericLogin = "Unable to sign in, please try again"
  override val errorGenericRegister = "Registration failed, please try again"
  override val addPhotoLabel = "Add Photo"
  override val photoUploadFailedError = "Could not save photo, please try again"
  override val noMessTitle = "You haven't joined any mess yet"
  override val noMessSubtitle = "Create a new mess or join an existing one using an invitation code."
  override val createNewMessBtn = "Create New Mess"
  override val joinWithCodeBtn = "Join with Invitation Code"
  override val createMessTitle = "Create New Mess"
  override val messNameLabel = "Mess Name"
  override val messAddressLabel = "Area / Address"
  override val creatorBecomesManagerNote = "As the creator, you automatically become the first manager and receive an invitation code for members."
  override val createMessSubmitBtn = "Create Mess"
  override val messCreatedTitle = "Mess Created"
  override val invitationCodeLabel = "Mess Invitation Code"
  override val copyCodeBtn = "Copy Code"
  override val codeCopiedToast = "Code copied to clipboard"
  override val goToDashboardBtn = "Go to Dashboard"
  override val joinMessTitle = "Join a Mess"
  override val enterInviteCodeLabel = "Enter Invitation Code (e.g. MES-7K2Q9X)"
  override val sendJoinRequestBtn = "Send Join Request"
  override val joinManagerApprovalNote = "The mess manager must approve your request before you join."
  override val requestSentTitle = "Your request has been sent"
  override val requestSentDesc = "Waiting for the mess manager's approval. Once approved, you can view all mess records."
  override val backToHomeBtn = "Go Back"
  override val invalidInviteCodeError = "This invitation code is invalid or no longer active"
  override val alreadyInMessError = "You are already in a mess. Leave your current mess before joining a new one."
  override val duplicatePendingRequestError = "Your request has already been sent and is waiting for manager approval."
  override val joinRejectedBanner = "Your join request was declined."
  override val joinPendingBanner = "Your join request is waiting for the manager's approval."
  override val userAlreadyInAnotherMessError = "This user is already a member of another mess."
  override val emptyMessNameError = "Enter mess name"
  override val emptyMessAreaError = "Enter area / address"
  override val genericActionError = "Action could not be completed, please try again"
  override val regenerateInviteCodeBtn = "Regenerate Invitation Code"
  override val regenerateInviteCodeConfirmTitle = "Regenerate Invitation Code"
  override val regenerateInviteCodeConfirmMsg = "Generating a new invitation code will deactivate the old code. Are you sure?"
  override val inviteCodeRegeneratedMsg = "New invitation code generated"
  override val leaveMessRow = "Leave Mess"
  override val leaveMessConfirmTitle = "Leave Mess"
  override val leaveMessConfirmMsg = "Are you sure? After leaving, you will no longer be able to view this mess's data. Your past records will stay in the mess history."
  override val managerCannotLeaveMsg = "You are the manager of this mess. Transfer the manager role to another member before leaving."
  override val leftMessSuccessMsg = "Left mess successfully"
  override val noOtherMembersToTransferMsg = "No other active members available for transfer."
  override val checkingMessStatusMsg = "Checking mess status..."
  override val okBtn = "OK"
  override val managerBadge = "Manager"
  override val memberBadge = "Member"
  override val totalMembers = "Total Members"
  override val todaysMeals = "Today's Meals"
  override val totalBazar = "Total Bazar"
  override val totalDeposit = "Total Deposit"
  override val dueAndAdvanceTitle = "Due & Advance"
  override val dueLabel = "Due"
  override val advanceLabel = "Advance"
  override val pendingRequestsTitle = "Pending Requests"
  override val approveBtn = "Approve"
  override val rejectBtn = "Reject"
  override val noPendingRequests = "No pending requests"
  override val recentActivityTitle = "Recent Activity"
  override val myMeals = "My Meals"
  override val myDeposit = "My Deposit"
  override val myBalance = "My Balance"
  override val myAccountTitle = "My Account"
  override val mealBillLabel = "Meal Bill"
  override val noticeBoardTitle = "Notice Board"
  override val mealsScreenTitle = "Meal Entry"
  override val memberCol = "Member"
  override val breakfastCol = "B'fast"
  override val lunchCol = "Lunch"
  override val dinnerCol = "Dinner"
  override val totalCol = "Total"
  override val bazarScreenTitle = "Bazar Ledger"
  override val monthlyTotalBazar = "Monthly Total Bazar"
  override val totalEntriesLabel = "Total Entries"
  override val addBazarTitle = "Add Bazar Entry"
  override val bazarItemsLabel = "Items (e.g. Rice, Lentils, Chicken)"
  override val amountTakaLabel = "Amount (৳)"
  override val saveBtn = "Save Entry"
  override val cancelBtn = "Cancel"
  override val membersScreenTitle = "Mess Members"
  override val dailyMealsTab = "Daily Meals"
  override val monthlyAccountsTab = "Monthly Accounts"
  override val transferManagerTitle = "Transfer Manager Role"
  override val transferManagerSelectMemberTitle = "Select New Manager"
  override val transferManagerConfirmTitle = "Confirm Role Transfer"
  override val transferManagerConfirmBtn = "Confirm"
  override val transferManagerSuccessMsg = "Manager role handover completed"
  override val noticesRow = "Notices"
  override val reportsRow = "Reports"
  override val documentsRow = "Documents"
  override val settingsRow = "Settings"
  override val logoutRow = "Logout"
  override val navHome = "Home"
  override val navMembers = "Members"
  override val navBazar = "Bazar"
  override val navHisab = "Hisab"
  override val navProfile = "Profile"
  override val closeBtn = "Close"
  override val mealRateLabel = "Meal Rate"
  override val bazarAddedMsg = "New bazar entry added"
  override val requestApprovedMsg = "Join request approved"
  override val requestRejectedMsg = "Join request rejected"
  override val activeLanguageLabel = "Language"
  override val messInfoLabel = "Mess Details"
  override val memberProfileTitle = "Member Profile"
  override val callBtn = "Call"
  override val notProvidedLabel = "Not provided"
  override val joinedDateLabel = "Joined"
  override val memberRoleManagerLabel = "Manager"
  override val memberRoleMemberLabel = "Member"
  override val memberPhoneLabel = "Phone Number"
  override val memberEmailLabel = "Email"
  override val memberProfileLoadError = "Could not load member details"
  override val dialerUnavailableMsg = "Phone dialer is not available"
  override val myWalletTitle = "My Wallet"
  override val myWalletProfileRow = "My Wallet & Receipts"
  override val viewWalletHint = "View Wallet"
  override val currentBalanceLabel = "Current Balance"
  override val allDepositsTitle = "All Deposits"
  override val recordDepositBtn = "Record Deposit"
  override val recordDepositTitle = "Record Deposit"
  override val selectMemberLabel = "Select Member"
  override val depositAmountLabel = "Amount (৳)"
  override val depositMethodLabel = "Payment Method"
  override val methodCashLabel = "Cash"
  override val methodBkashLabel = "bKash"
  override val methodNagadLabel = "Nagad"
  override val methodBankLabel = "Bank"
  override val optionalNoteLabel = "Note (Optional)"
  override val confirmBtn = "Confirm"
  override val depositSuccessTitle = "Deposit Recorded"
  override val newBalanceLabel = "New Balance"
  override val receiptReadyMsg = "Receipt generated"
  override val viewReceiptBtn = "View Receipt"
  override val deductMoneyBtn = "Deduct Money"
  override val deductMoneyTitle = "Deduct Money"
  override val deductReasonLabel = "Reason (Optional)"
  override val deductionSuccessMsg = "Deduction recorded successfully"
  override val depositHistoryTitle = "Transaction History"
  override val noDepositHistoryMsg = "No transactions yet"
  override val entryDepositLabel = "Deposit"
  override val entryDeductionLabel = "Deduction"
  override val entryReversalLabel = "Reversal"
  override val entryReversedTag = "Reversed"
  override val reverseEntryBtn = "Reverse Entry"
  override val reverseConfirmTitle = "Confirm Reversal"
  override val reverseConfirmMsg = "A reversal entry will be added to cancel this transaction. The original entry will remain in history."
  override val reversalSuccessMsg = "Reversal entry added"
  override val invalidAmountError = "Enter a valid amount"
  override val futureDateNotAllowedError = "Future dates are not allowed"
  override val selectMemberError = "Select a member"
  override val shareReceiptBtn = "Share"
  override val receiptDetailTitle = "Deposit Receipt"
  override val deductionReceiptTitle = "Deduction Receipt"
  override val receiptNoLabel = "Receipt No."
  override val dateTimeLabel = "Date & Time"
  override val receivedByLabel = "Received by"
  override val thanksLabel = "Thank you"
  override val shareUnavailableMsg = "No app available to share"
  override val receiptNotFoundMsg = "Receipt details not found"
  override val doneBtn = "Done"
  override val monthlySettlementBtn = "Monthly Settlement"
  override val settlementScreenTitle = "Monthly Meal Settlement"
  override val billAmountLabel = "Total Bill"
  override val totalMealsOptionalLabel = "Total Meals (Optional)"
  override val settlementResultLabel = "Result"
  override val willReceiveLabel = "Receives"
  override val willPayLabel = "Pays"
  override val settledEvenLabel = "Settled"
  override val handoverDateLabel = "Handover Date"
  override val selectHandoverDateBtn = "Select Date"
  override val confirmSettlementBtn = "Confirm Settlement"
  override val settlementConfirmDialogTitle = "Confirm Monthly Settlement"
  override val totalBillSummaryLabel = "Total Bill"
  override val totalReceivableSummaryLabel = "Total Receivable"
  override val totalPayableSummaryLabel = "Total Payable"
  override val settlementCreatedSuccessMsg = "Monthly settlement completed"
  override val monthlyStatementsSectionTitle = "Monthly Statements"
  override val statementDetailTitle = "Monthly Statement"
  override val finalResultLabel = "Final Result"
  override val monthLabel = "Month"
  override val deductionsTotalLabel = "Total Deductions"
  override val managerLabel = "Manager"
  override val statementNotFoundMsg = "Statement details not found"
  override val markSettledCompletedBtn = "Mark Settled"
  override val markSettledConfirmTitle = "Confirm Cash Settlement"
  override val markSettledConfirmMsg = "Confirm once cash has been handed over. This member's balance will become ৳0."
  override val settlementCompletedBadge = "Settled"
  override val settlementCompletedSuccessMsg = "Cash settlement marked complete"
  override val settlementPendingBadge = "Pending"
  override val walletWillReceiveLabel = "To receive"
  override val walletDueExistsLabel = "Due"
  override val entrySettlementLabel = "Monthly Bill"
  override val entrySettlementClearLabel = "Settled"
  override val settlementProgressLabel = "Settled"
  override val viewStatementBtn = "View Statement"
  override val sendDueReminderBtn = "Send Reminder"
  override val lastReminderPrefix = "Last reminder"
  override val dueReminderTitle = "Due Reminder"
  override val dueReminderSentMsg = "Reminder sent"
  override val guestCol = "Guest"
  override val todaysTotalMealsLabel = "Total Meals"
  override val readOnlyMealSheetHint = "Only the manager can edit meals"
  override val todayTag = "Today"
  override val bazarDateLabel = "Date"
  override val selectBuyerLabel = "Buyers"
  override val bazarMemberTotalsTitle = "Bazar by Member"
  override val bazarEntryCountSuffix = "entries"
  override val myBazarTitle = "My Bazar"
  override val myBazarMonthTotalLabel = "This Month Total"
  override val myBazarEmptyMsg = "You have no bazar entries this month."
  override val memberBazarEmptyMsg = "No bazar entries for this member this month."
  override val previousMonthCd = "Previous month"
  override val nextMonthCd = "Next month"
  override val myBazarSharedTotalPrefix = "Total"
  override val myBazarSharedSplitSuffix = "buyers, split equally"
  override val quickPickBazarItemsLabel = "Quick Pick Items"
  override val bazarStep1Title = "Who did the bazar"
  override val bazarStep2Title = "What was bought"
  override val bazarStepProgressLabel = "Step"
  override val bazarSelectedBuyersCounter = "Selected"
  override val nextBtn = "Next"
  override val changeBtn = "Change"
  override val bazarNoteLabel = "Note (Optional)"
  override val bazarReceiptPhotoLabel = "Receipt Photo (Optional)"
  override val attachReceiptPhotoBtn = "Attach Photo"
  override val changeReceiptPhotoBtn = "Change Photo"
  override val removePhotoBtn = "Remove Photo"
  override val editBazarTitle = "Edit Bazar Entry"
  override val deleteBazarConfirmTitle = "Delete bazar entry?"
  override val deleteBazarConfirmMsg = "This bazar entry will be permanently deleted. Are you sure?"
  override val deleteBtn = "Delete"
  override val bazarUpdatedMsg = "Bazar entry updated"
  override val bazarDeletedMsg = "Bazar entry deleted"
  override val bazarAddedPhotoFailedMsg = "Bazar entry saved, but receipt photo could not be saved"
  override val noBazarEntriesMsg = "No bazar entries this month"
  override val invalidBazarItemsError = "Enter what was purchased"
  override val bazarReceiptTitle = "Bazar Receipt"
  override val extraExpensesTitle = "Extra Expenses"
  override val addExtraExpenseTitle = "Add Expense"
  override val editExtraExpenseTitle = "Edit Expense"
  override val extraExpenseTitleLabel = "Expense Name"
  override val splitTypeLabel = "Split Type"
  override val splitEqualOption = "Split equally among all"
  override val splitCustomOption = "Specific members"
  override val splitCustomMembersSuffix = "members split"
  override val pickSplitMembersHint = "Select members to share this expense"
  override val noExtraExpensesMsg = "No extra expenses added this month"
  override val extraExpenseAddedMsg = "Expense added"
  override val extraExpenseUpdatedMsg = "Expense updated"
  override val extraExpenseDeletedMsg = "Expense deleted"
  override val deleteExtraExpenseConfirmTitle = "Delete expense?"
  override val deleteExtraExpenseConfirmMsg = "This extra expense will be permanently deleted. Are you sure?"
  override val invalidExpenseTitleError = "Enter an expense name"
  override val selectSplitMembersError = "Select at least one member"
  override val totalExtraExpensesLabel = "Total Extra Expenses"
  override val totalActualMealsLabel = "Total Meals"
  override val totalChargeableMealsLabel = "Total Chargeable Meals"
  override val minimumMealLabel = "Minimum Meal"
  override val minimumMealSettingFieldLabel = "Minimum Meal"
  override val messSettingsTitle = "Mess Settings"
  override val minimumMealUpdatedMsg = "Minimum meal updated"
  override val invalidMinimumMealError = "Enter a valid minimum meal count"
  override val chargeableMealsCol = "Chargeable"
  override val actualMealsCol = "Actual Meals"
  override val extraShareCol = "Extra Share"
  override val totalBillCol = "Total Bill"
  override val estimatedMealRateLabel = "Est. Meal Rate"
  override val estimatedBillLabel = "Estimated Bill"
  override val estimateDisclaimerNote = "This is a live running estimate — final bills are set at monthly settlement."
  override val memberTableTitle = "Member Summary"
  override val autoCalculatedHint = "Auto-filled from live accounts (edit if needed)"
  override val resetAllAccountsBtn = "Reset & Close Month"
  override val resetMonthConfirmTitle = "Reset & Close Month"
  override val resetMonthConfirmMsg = "Confirming will create and save a monthly report, keep all balances at ৳0, and close this month. Once closed, no further meal, bazar, deposit, deduction, or extra expense entries can be added to this month."
  override val resetMonthSuccessMsg = "Monthly report saved and month closed"
  override val monthClosedBannerTitle = "This month is closed"
  override val monthClosedBannerDesc = "The monthly report has been saved. No further meal, bazar, deposit, deduction, or extra expense entries can be added to this month."
  override val monthClosedEntryBlockedError = "This month is already closed — meals, bazar, deposits, deductions, or extra expenses cannot be added or modified."
  override val resetRequiresAllCompletedHint = "Mark every member as settled to enable reset."
  override val monthlyReportsTitle = "Monthly Reports"
  override val monthlyReportDetailTitle = "Monthly Report Details"
  override val noMonthlyReportsMsg = "No monthly reports saved yet"
  override val monthlyReportsRetentionNote = "All closed monthly reports remain saved here together so the next manager can view them. Reports older than 12 months (1 year) are automatically deleted."
  override val mealRateGraphRow = "Meal Rate Graph"
  override val mealRateGraphTitle = "Meal Rate Graph"
  override val mealRateTrendChartTitle = "Monthly Meal Rate Graph"
  override val noMealRateGraphDataMsg = "Not enough bazar or meal records yet to display the meal rate graph."
  override val averageMealRateLabel = "Average"
  override val lowestMealRateLabel = "Lowest"
  override val highestMealRateLabel = "Highest"
  override val liveCurrentMonthBadge = "Current (Live)"
  override val closedMonthBadge = "Closed"
  override val reportNotFoundMsg = "Report details not found"
  override val viewSavedReportBtn = "View Saved Report"
  override val preparedByManagerLabel = "Prepared by (Manager)"
  override val memberBreakdownTitle = "Member Breakdown"
  override val reportTotalsSummaryTitle = "Monthly Summary"
  override val mealsShortCol = "Meals"
  override val depositShortCol = "Deposit"
  override val billShortCol = "Bill"
  override val resultShortCol = "Result"
  override val memberAlreadySettledError = "This member's settlement for this month is already completed"
  override val reportTotalActualMealsLabel = "Total Meals (Actual)"
  override val reportTotalChargeableMealsLabel = "Chargeable Meals"
  override val reportChargeableShortLabel = "Chargeable"
  override val reportMealRateChargeableNote = "Meal rate is calculated using chargeable meals (per minimum meal rule)"
  override val editProfileBtn = "Edit Profile"
  override val editProfileTitle = "Edit Profile"
  override val tapToChangePhotoHint = "Tap to change photo"
  override val emailCannotChangeNote = "Email cannot be changed"
  override val emptyProfileNameError = "Name cannot be empty"
  override val invalidBdPhoneError = "Enter a valid mobile number (01XXXXXXXXX)"
  override val profileUpdatedMsg = "Profile updated"
  override val kickMemberBtn = "Remove from Mess"
  override val kickMemberConfirmTitle = "Remove from mess?"
  override val kickMemberWarningMsg = "This member will lose access to the mess. Their previous meals, deposits, and records will remain in history."
  override val kickMemberConfirmBtn = "Remove"
  override val kickMemberSuccessMsg = "Member removed from mess"
  override val cannotKickManagerError = "The manager cannot be removed from the mess"
  override val noticesScreenTitle = "Notices"
  override val newNoticeBtn = "New Notice"
  override val createNoticeTitle = "Post Notice"
  override val noticeTitleLabel = "Notice Title"
  override val noticeBodyLabel = "Notice Details"
  override val publishNoticeBtn = "Publish"
  override val noticePostedMsg = "Notice published"
  override val noticeDeletedMsg = "Notice deleted"
  override val deleteNoticeConfirmTitle = "Delete notice?"
  override val deleteNoticeConfirmMsg = "This notice will be permanently removed for all members."
  override val noNoticesMsg = "No notices posted yet"
  override val emptyNoticeTitleError = "Enter a notice title"
  override val emptyNoticeBodyError = "Enter notice details"
  override val notificationsScreenTitle = "Notifications"
  override val noNotificationsMsg = "No notifications yet"
  override val notificationsBellContentDesc = "Notifications"
  override val notificationPermissionTitle = "Enable Notifications"
  override val notificationPermissionMessage = "Allow notifications to get instant updates whenever the manager posts changes"
  override val allowNotificationsBtn = "Allow"
  override val laterBtn = "Later"
  override val ownMealsThisMonthLabel = "Actual Meals (This Month)"
  override val ownDepositsThisMonthLabel = "Total Deposits (This Month)"
  override val ownEstimatedBillLabel = "Estimated Bill"
  override val mealOffTitle = "Meal Off"
  override val mealOffShortBadge = "Off"
  override val mealOffSubtitleMember = "Turn off meals permanently or for specific dates"
  override val mealOffSubtitleManager = "See which members have meals turned off"
  override val permanentMealOffTitle = "Permanent Meal Off"
  override val permanentMealOffHint = "Any meal turned off here stays disabled every day."
  override val permanentMealOffBadge = "Permanent"
  override val temporaryMealOffTitle = "Date-specific Meal Off"
  override val selectMealOffDateLabel = "Select Date"
  override val selectMealsToTurnOffLabel = "Which meals are off?"
  override val saveMealOffBtn = "Save Meal Off"
  override val myMealOffListTitle = "My Meal Off Entries"
  override val noPermanentMealOffMsg = "No permanent meal off active"
  override val noTemporaryMealOffMsg = "No date-specific meal off entries"
  override val mealOffSavedMsg = "Meal off saved"
  override val mealOffRemovedMsg = "Meal off removed"
  override val permanentMealOffUpdatedMsg = "Permanent meal off updated"
  override val pastDateMealOffError = "Past dates cannot be marked off"
  override val selectAtLeastOneMealOffError = "Select at least one meal"
  override val mealOffNotifTitle = "Meal Off"
  override val permanentMealOffActiveLabel = "Permanently off"
  override val mealOffCountSuffix = "off"
  override val forceUpdateBadge = "Mandatory Update"
  override val forceUpdateTitle = "New Update Available!"
  override val forceUpdateSubtitle = "Please download and install the latest version to continue using AmarMess. Access is paused until you update."
  override val currentVersionLabel = "Current Version"
  override val newVersionLabel = "New Version"
  override val releaseNotesTitle = "What's New"
  override val downloadUpdateBtn = "Download Update Now"
  override val checkAgainBtn = "Check Again"
  override val checkingUpdateLabel = "Checking..."
  override val downloadLinkOpenError = "Could not open the download link. Please check your browser."
  override val mandatoryUpdateBlockedHint = "Once you install the updated app and reopen it, you will be able to continue normally."
}

object ActiveAppLanguage {
  @Volatile
  var current: AppLanguage = AppLanguage.BN
}

fun stringsFor(language: AppLanguage): AppStrings {
  ActiveAppLanguage.current = language
  return when (language) {
    AppLanguage.BN -> BnAppStrings
    AppLanguage.EN -> EnAppStrings
  }
}

fun formatTaka(amount: Int): String {
  val formatter = NumberFormat.getNumberInstance(Locale.US)
  return "৳${formatter.format(kotlin.math.abs(amount))}"
}

fun formatTakaExact(amountExact: Double): String {
  val absValue = kotlin.math.abs(amountExact)
  val rounded = kotlin.math.round(absValue)
  return if (kotlin.math.abs(absValue - rounded) < 0.005) {
    formatTaka(rounded.toInt())
  } else {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
      minimumFractionDigits = 2
      maximumFractionDigits = 2
    }
    "৳${formatter.format(absValue)}"
  }
}

fun formatSignedTaka(amount: Int): String {
  val formatter = NumberFormat.getNumberInstance(Locale.US)
  return if (amount >= 0) {
    "+৳${formatter.format(amount)}"
  } else {
    "-৳${formatter.format(kotlin.math.abs(amount))}"
  }
}

fun formatMealCount(value: Double): String {
  return if (value % 1.0 == 0.0) {
    value.toInt().toString()
  } else {
    String.format(Locale.US, "%.1f", value)
  }
}

private val BENGALI_MONTHS = listOf(
  "জানুয়ারি",
  "ফেব্রুয়ারি",
  "মার্চ",
  "এপ্রিল",
  "মে",
  "জুন",
  "জুলাই",
  "আগস্ট",
  "সেপ্টেম্বর",
  "অক্টোবর",
  "নভেম্বর",
  "ডিসেম্বর",
)

private val ENGLISH_MONTHS = listOf(
  "January",
  "February",
  "March",
  "April",
  "May",
  "June",
  "July",
  "August",
  "September",
  "October",
  "November",
  "December",
)

fun localizedDigits(
  input: String,
  language: AppLanguage = ActiveAppLanguage.current,
): String = if (language == AppLanguage.BN) toBengaliDigits(input) else bengaliToAsciiDigits(input)

fun toBengaliDigits(input: String): String {
  val sb = StringBuilder(input.length)
  for (ch in input) {
    if (ch in '0'..'9') {
      sb.append(('০'.code + (ch.code - '0'.code)).toChar())
    } else {
      sb.append(ch)
    }
  }
  return sb.toString()
}

fun bengaliToAsciiDigits(input: String): String {
  val sb = StringBuilder(input.length)
  for (ch in input) {
    if (ch in '০'..'৯') {
      sb.append(('0'.code + (ch.code - '০'.code)).toChar())
    } else {
      sb.append(ch)
    }
  }
  return sb.toString()
}

fun parseLocalizedInt(input: String): Int? =
  bengaliToAsciiDigits(input).trim().toIntOrNull()

fun formatBengaliDate(
  millis: Long?,
  language: AppLanguage = ActiveAppLanguage.current,
): String {
  if (millis == null || millis <= 0L) return ""
  val cal = Calendar.getInstance().apply { timeInMillis = millis }
  val day = localizedDigits(cal.get(Calendar.DAY_OF_MONTH).toString(), language)
  val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
  val monthName = if (language == AppLanguage.BN) BENGALI_MONTHS[monthIdx] else ENGLISH_MONTHS[monthIdx]
  val year = localizedDigits(cal.get(Calendar.YEAR).toString(), language)
  return "$day $monthName $year"
}

fun formatBengaliDayMonth(
  millis: Long?,
  language: AppLanguage = ActiveAppLanguage.current,
): String {
  if (millis == null || millis <= 0L) return ""
  val cal = Calendar.getInstance().apply { timeInMillis = millis }
  val day = localizedDigits(cal.get(Calendar.DAY_OF_MONTH).toString(), language)
  val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
  val monthName = if (language == AppLanguage.BN) BENGALI_MONTHS[monthIdx] else ENGLISH_MONTHS[monthIdx]
  return "$day $monthName"
}

fun formatBengaliDateTime(
  millis: Long?,
  language: AppLanguage = ActiveAppLanguage.current,
): String {
  if (millis == null || millis <= 0L) {
    return if (language == AppLanguage.BN) "এইমাত্র" else "Just now"
  }
  val cal = Calendar.getInstance().apply { timeInMillis = millis }
  val datePart = formatBengaliDate(millis, language)
  val hour24 = cal.get(Calendar.HOUR_OF_DAY)
  val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
  val hour12 = when {
    hour24 == 0 -> 12
    hour24 > 12 -> hour24 - 12
    else -> hour24
  }
  return if (language == AppLanguage.BN) {
    val period = when {
      hour24 < 5 -> "রাত"
      hour24 < 12 -> "সকাল"
      hour24 < 16 -> "দুপুর"
      hour24 < 18 -> "বিকাল"
      hour24 < 20 -> "সন্ধ্যা"
      else -> "রাত"
    }
    "$datePart, $period ${toBengaliDigits(hour12.toString())}:${toBengaliDigits(minute)}"
  } else {
    val amPm = if (hour24 < 12) "AM" else "PM"
    "$datePart, $hour12:$minute $amPm"
  }
}

fun depositMethodLabelBn(
  method: String,
  language: AppLanguage = ActiveAppLanguage.current,
): String = if (language == AppLanguage.BN) {
  when (method) {
    "cash" -> "নগদ"
    "bkash" -> "বিকাশ"
    "nagad" -> "নগদ (মোবাইল)"
    "bank" -> "ব্যাংক"
    else -> ""
  }
} else {
  when (method) {
    "cash" -> "Cash"
    "bkash" -> "bKash"
    "nagad" -> "Nagad"
    "bank" -> "Bank"
    else -> ""
  }
}

private val ONES = listOf(
  "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
  "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
  "Seventeen", "Eighteen", "Nineteen",
)
private val TENS = listOf(
  "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety",
)

private fun convertBelowThousand(n: Int): String {
  val sb = mutableListOf<String>()
  val hundreds = n / 100
  val rem = n % 100
  if (hundreds > 0) {
    sb += "${ONES[hundreds]} Hundred"
  }
  if (rem > 0) {
    if (rem < 20) {
      sb += ONES[rem]
    } else {
      val t = TENS[rem / 10]
      val o = ONES[rem % 10]
      sb += if (o.isNotEmpty()) "$t $o" else t
    }
  }
  return sb.joinToString(" ")
}

fun amountToEnglishWords(amount: Long): String {
  if (amount <= 0L) return "Taka Zero Only"
  val parts = mutableListOf<String>()
  var remaining = amount
  val crores = (remaining / 10_000_000L).toInt()
  remaining %= 10_000_000L
  val lakhs = (remaining / 100_000L).toInt()
  remaining %= 100_000L
  val thousands = (remaining / 1_000L).toInt()
  remaining %= 1_000L
  val hundreds = remaining.toInt()

  if (crores > 0) parts += "${convertBelowThousand(crores)} Crore"
  if (lakhs > 0) parts += "${convertBelowThousand(lakhs)} Lakh"
  if (thousands > 0) parts += "${convertBelowThousand(thousands)} Thousand"
  if (hundreds > 0) parts += convertBelowThousand(hundreds)

  return "Taka ${parts.joinToString(" ")} Only"
}

fun currentMonthId(millis: Long = System.currentTimeMillis()): String {
  val cal = Calendar.getInstance().apply { timeInMillis = millis }
  val year = cal.get(Calendar.YEAR)
  val month = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
  return "$year-$month"
}

fun formatBengaliMonthYear(
  monthId: String,
  language: AppLanguage = ActiveAppLanguage.current,
): String {
  val parts = monthId.trim().split("-")
  if (parts.size != 2) return monthId
  val year = parts[0].toIntOrNull() ?: return monthId
  val monthNum = parts[1].toIntOrNull() ?: return monthId
  if (monthNum !in 1..12) return monthId
  val monthName = if (language == AppLanguage.BN) BENGALI_MONTHS[monthNum - 1] else ENGLISH_MONTHS[monthNum - 1]
  return "$monthName ${localizedDigits(year.toString(), language)}"
}

fun formatIsoDateFromMillis(millis: Long): String {
  val cal = Calendar.getInstance().apply { timeInMillis = millis }
  val year = cal.get(Calendar.YEAR)
  val month = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
  val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
  return "$year-$month-$day"
}

fun formatBengaliHandoverDate(
  dateIso: String,
  language: AppLanguage = ActiveAppLanguage.current,
): String {
  val parts = dateIso.trim().split("-")
  if (parts.size != 3) return dateIso
  val year = parts[0].toIntOrNull() ?: return dateIso
  val month = parts[1].toIntOrNull() ?: return dateIso
  val day = parts[2].toIntOrNull() ?: return dateIso
  if (month !in 1..12 || day !in 1..31) return dateIso
  val monthName = if (language == AppLanguage.BN) BENGALI_MONTHS[month - 1] else ENGLISH_MONTHS[month - 1]
  return "${localizedDigits(day.toString(), language)} $monthName ${localizedDigits(year.toString(), language)}"
}

fun formatBengaliMealCount(
  value: Double,
  language: AppLanguage = ActiveAppLanguage.current,
): String = localizedDigits(formatMealCount(value), language)

fun formatMealRate(
  rateExact: Double,
  language: AppLanguage = ActiveAppLanguage.current,
): String {
  if (rateExact <= 0.0) return if (language == AppLanguage.BN) "৳০" else "৳0"
  val formatted = String.format(Locale.US, "%.2f", rateExact)
  return "৳${localizedDigits(formatted, language)}"
}

fun shiftIsoDate(dateIso: String, deltaDays: Int): String {
  val parts = dateIso.trim().split("-")
  if (parts.size != 3) return formatIsoDateFromMillis(System.currentTimeMillis())
  val year = parts[0].toIntOrNull() ?: return dateIso
  val month = parts[1].toIntOrNull() ?: return dateIso
  val day = parts[2].toIntOrNull() ?: return dateIso
  val cal = Calendar.getInstance().apply {
    clear()
    set(year, (month - 1).coerceIn(0, 11), day.coerceIn(1, 31))
    add(Calendar.DAY_OF_MONTH, deltaDays)
  }
  return formatIsoDateFromMillis(cal.timeInMillis)
}

fun shiftMonthId(monthId: String, deltaMonths: Int): String {
  val parts = bengaliToAsciiDigits(monthId).trim().split("-")
  val fallback = currentMonthId()
  if (parts.size != 2) return fallback
  val year = parts[0].toIntOrNull() ?: return fallback
  val month = parts[1].toIntOrNull() ?: return fallback
  if (month !in 1..12) return fallback
  val cal = Calendar.getInstance().apply {
    clear()
    set(year, month - 1, 1)
    add(Calendar.MONTH, deltaMonths)
  }
  val newYear = cal.get(Calendar.YEAR)
  val newMonth = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
  return "$newYear-$newMonth"
}

fun isFutureIsoDate(
  dateIso: String,
  todayIso: String = formatIsoDateFromMillis(System.currentTimeMillis()),
): Boolean {
  val clean = bengaliToAsciiDigits(dateIso).trim()
  if (!clean.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) return false
  return clean > todayIso
}

fun isoDateToUtcMillis(dateIso: String): Long? {
  val clean = bengaliToAsciiDigits(dateIso).trim()
  val parts = clean.split("-")
  if (parts.size != 3) return null
  val year = parts[0].toIntOrNull() ?: return null
  val month = parts[1].toIntOrNull() ?: return null
  val day = parts[2].toIntOrNull() ?: return null
  if (month !in 1..12 || day !in 1..31) return null
  val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
    clear()
    set(year, month - 1, day, 0, 0, 0)
    set(Calendar.MILLISECOND, 0)
  }
  return cal.timeInMillis
}

fun utcMillisToIsoDate(utcMillis: Long): String {
  val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
    timeInMillis = utcMillis
  }
  val year = cal.get(Calendar.YEAR)
  val month = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
  val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
  return "$year-$month-$day"
}
