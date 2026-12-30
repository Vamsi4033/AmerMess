package com.example.navigation

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.amarmess.app.BuildConfig
import com.example.data.AppPreferences
import com.example.data.AuthRepository
import com.example.data.MessRepository
import com.example.features.auth.LanguageSelectionScreen
import com.example.features.auth.LoginScreen
import com.example.features.auth.RegistrationScreen
import com.example.features.auth.SplashScreen
import com.example.features.bazar.AddBazarScreen
import com.example.features.bazar.AssignBazarDutyScreen
import com.example.features.bazar.BazarDutyScreen
import com.example.features.bazar.BazarScreen
import com.example.features.dashboard.ManagerDashboardScreen
import com.example.features.dashboard.MemberDashboardScreen
import com.example.features.meals.ExtraExpenseFormScreen
import com.example.features.meals.ExtraExpensesScreen
import com.example.features.meals.HisabScreen
import com.example.features.meals.MealOffScreen
import com.example.features.members.MemberProfileScreen
import com.example.features.members.MembersScreen
import com.example.features.members.TransferManagerScreen
import com.example.features.mess.CreateMessScreen
import com.example.features.mess.JoinMessScreen
import com.example.features.mess.NoMessHomeScreen
import com.example.features.notices.CreateNoticeScreen
import com.example.features.notices.NoticesScreen
import com.example.features.notifications.NotificationsScreen
import com.example.features.profile.AllMembersBazarScreen
import com.example.features.profile.DocumentsScreen
import com.example.features.profile.EditProfileScreen
import com.example.features.profile.MemberBazarDetailScreen
import com.example.features.profile.ProfileScreen
import com.example.features.profile.SettingsScreen
import com.example.features.reports.MealRateGraphScreen
import com.example.features.reports.MonthlyReportDetailScreen
import com.example.features.reports.MonthlyReportsScreen
import com.example.features.update.ForceUpdateScreen
import com.example.features.wallet.AllDepositsScreen
import com.example.features.wallet.DeductMoneyScreen
import com.example.features.wallet.MyWalletScreen
import com.example.features.wallet.ReceiptDetailScreen
import com.example.features.wallet.RecordDepositScreen
import com.example.features.wallet.SettlementScreen
import com.example.features.wallet.StatementDetailScreen
import com.example.model.UserRole
import com.example.notifications.LocalNotificationHelper
import com.example.ui.components.MainNavTab
import com.example.ui.components.MessBottomNavBar
import com.example.ui.strings.stringsFor
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.MessBondhuTheme
import com.example.viewmodel.MessViewModel
import kotlinx.coroutines.launch

object AppRoutes {
  const val SPLASH = "splash"
  const val SESSION_CHECK = "session_check"
  const val LANGUAGE = "language"
  const val LOGIN = "login"
  const val REGISTER = "register"
  const val NO_MESS_HOME = "no_mess_home"
  const val CREATE_MESS = "create_mess"
  const val JOIN_MESS = "join_mess"
  const val MAIN = "main"
  const val MEMBER_PROFILE_PATTERN = "main/member_profile/{memberId}"
  const val MY_WALLET = "main/my_wallet"
  const val ALL_DEPOSITS = "main/all_deposits"
  const val RECORD_DEPOSIT_PATTERN = "main/record_deposit?memberId={memberId}"
  const val SETTLEMENT = "main/settlement"
  const val EXTRA_EXPENSES = "main/extra_expenses"
  const val RECEIPT_DETAIL_PATTERN = "main/receipt_detail/{depositId}"
  const val STATEMENT_DETAIL_PATTERN = "main/statement_detail/{settlementId}"
  const val MONTHLY_REPORTS = "main/monthly_reports"
  const val MEAL_RATE_GRAPH = "main/meal_rate_graph"
  const val MONTHLY_REPORT_DETAIL_PATTERN = "main/monthly_report_detail/{reportId}"
  const val EDIT_PROFILE = "main/edit_profile"
  const val SETTINGS = "main/settings"
  const val NOTICES = "main/notices"
  const val NOTIFICATIONS = "main/notifications"
  const val MEAL_OFF = "main/meal_off"
  const val BAZAR_DUTY = "main/bazar_duty"
  const val MY_BAZAR = "main/my_bazar"
  const val ALL_MEMBERS_BAZAR = "main/all_members_bazar"
  const val MEMBER_BAZAR_DETAIL_PATTERN = "main/member_bazar_detail/{memberId}?monthId={monthId}"
  const val TRANSFER_MANAGER = "main/transfer_manager"
  const val DOCUMENTS = "main/documents"
  const val DEDUCT_MONEY_PATTERN = "main/deduct_money/{memberId}"
  const val BAZAR_FORM_PATTERN = "main/bazar_form?entryId={entryId}"
  const val ASSIGN_BAZAR_DUTY = "main/assign_bazar_duty"
  const val EXTRA_EXPENSE_FORM_PATTERN = "main/extra_expense_form?expenseId={expenseId}"
  const val CREATE_NOTICE = "main/create_notice"

  fun memberProfileRoute(memberId: String): String =
    "main/member_profile/${Uri.encode(memberId)}"

  fun deductMoneyRoute(memberId: String): String =
    "main/deduct_money/${Uri.encode(memberId)}"

  fun bazarFormRoute(entryId: String? = null): String =
    if (entryId.isNullOrBlank()) {
      "main/bazar_form"
    } else {
      "main/bazar_form?entryId=${Uri.encode(entryId)}"
    }

  fun extraExpenseFormRoute(expenseId: String? = null): String =
    if (expenseId.isNullOrBlank()) {
      "main/extra_expense_form"
    } else {
      "main/extra_expense_form?expenseId=${Uri.encode(expenseId)}"
    }

  fun memberBazarDetailRoute(memberId: String, monthId: String): String =
    "main/member_bazar_detail/${Uri.encode(memberId)}?monthId=${Uri.encode(monthId)}"

  fun recordDepositRoute(memberId: String? = null): String =
    if (memberId.isNullOrBlank()) {
      "main/record_deposit"
    } else {
      "main/record_deposit?memberId=${Uri.encode(memberId)}"
    }

  fun receiptDetailRoute(depositId: String): String =
    "main/receipt_detail/${Uri.encode(depositId)}"

  fun statementDetailRoute(settlementId: String): String =
    "main/statement_detail/${Uri.encode(settlementId)}"

  fun monthlyReportDetailRoute(reportId: String): String =
    "main/monthly_report_detail/${Uri.encode(reportId)}"
}

@Composable
fun MessBondhuApp() {
  val appContext = LocalContext.current.applicationContext
  val authRepository = remember(appContext) { AuthRepository(appContext) }
  val messRepository = remember(appContext) { MessRepository(appContext) }
  val savedLanguage = remember(appContext) { AppPreferences.getSavedLanguage(appContext) }
  val viewModel: MessViewModel = viewModel(
    factory = remember(authRepository, messRepository, savedLanguage) {
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return MessViewModel(
            authRepository = authRepository,
            messRepository = messRepository,
            initialLanguage = savedLanguage,
          ) as T
        }
      }
    },
  )

  val handleSelectLanguage: (com.example.model.AppLanguage) -> Unit = remember(appContext, viewModel) {
    { language ->
      AppPreferences.saveLanguage(appContext, language)
      viewModel.selectLanguage(language)
    }
  }

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = remember(uiState.language) { stringsFor(uiState.language) }
  val rootNavController = rememberNavController()
  val backStackEntry by rootNavController.currentBackStackEntryAsState()
  val currentRootRoute = backStackEntry?.destination?.route
  val currentUser by authRepository.authStateFlow().collectAsStateWithLifecycle(
    initialValue = authRepository.currentUser,
  )
  val scope = rememberCoroutineScope()

  val protectedRoutes = remember {
    setOf(
      AppRoutes.SESSION_CHECK,
      AppRoutes.NO_MESS_HOME,
      AppRoutes.CREATE_MESS,
      AppRoutes.JOIN_MESS,
      AppRoutes.MAIN,
    )
  }

  LaunchedEffect(currentUser?.uid) {
    val uid = currentUser?.uid
    if (uid == null) {
      viewModel.resetMessState()
    } else {
      viewModel.startUserSession(uid)
    }
  }

  LaunchedEffect(currentUser, currentRootRoute, uiState.hasMess, uiState.isCheckingMess) {
    if (currentUser == null && currentRootRoute in protectedRoutes) {
      rootNavController.navigate(AppRoutes.LOGIN) {
        popUpTo(0) { inclusive = true }
        launchSingleTop = true
      }
    } else if (currentUser != null && !uiState.isCheckingMess) {
      if (currentRootRoute == AppRoutes.MAIN && !uiState.hasMess) {
        rootNavController.navigate(AppRoutes.NO_MESS_HOME) {
          popUpTo(0) { inclusive = true }
          launchSingleTop = true
        }
      } else if ((currentRootRoute == AppRoutes.NO_MESS_HOME || currentRootRoute == AppRoutes.JOIN_MESS) && uiState.hasMess) {
        rootNavController.navigate(AppRoutes.MAIN) {
          popUpTo(0) { inclusive = true }
          launchSingleTop = true
        }
      }
    }
  }

  val showForceUpdate = currentUser != null &&
    currentRootRoute in protectedRoutes &&
    uiState.isMandatoryUpdateRequired(BuildConfig.VERSION_CODE)

  val usesLightStatusBarIcons = !showForceUpdate && currentRootRoute in setOf(
    AppRoutes.SPLASH,
    AppRoutes.LANGUAGE,
    AppRoutes.LOGIN,
    AppRoutes.REGISTER,
  )

  val performLogout: () -> Unit = {
    scope.launch {
      LocalNotificationHelper.resetPermissionPromptOnLogout(appContext)
      viewModel.resetMessState()
      authRepository.signOut(appContext)
      rootNavController.navigate(AppRoutes.LOGIN) {
        popUpTo(0) { inclusive = true }
        launchSingleTop = true
      }
    }
  }

  var showNotificationPermissionDialog by remember { mutableStateOf(false) }
  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
    onResult = {
      LocalNotificationHelper.markPermissionPromptShownForLogin(appContext)
    },
  )

  LaunchedEffect(currentUser?.uid, currentRootRoute, showForceUpdate) {
    val inSignedInDestination = currentRootRoute == AppRoutes.MAIN || currentRootRoute == AppRoutes.NO_MESS_HOME
    if (!showForceUpdate &&
      inSignedInDestination &&
      LocalNotificationHelper.shouldShowPermissionDialog(
        context = appContext,
        isAuthenticated = currentUser != null,
      )
    ) {
      showNotificationPermissionDialog = true
    } else if (currentUser == null || showForceUpdate) {
      showNotificationPermissionDialog = false
    }
  }

  MessBondhuTheme(darkStatusBarIcons = usesLightStatusBarIcons) {
    val activeUpdateConfig = uiState.appUpdateConfig
    if (showForceUpdate && activeUpdateConfig != null) {
      ForceUpdateScreen(
        strings = strings,
        currentVersionName = BuildConfig.VERSION_NAME,
        currentVersionCode = BuildConfig.VERSION_CODE,
        updateConfig = activeUpdateConfig,
        isCheckingUpdate = uiState.isCheckingAppUpdate,
        onCheckAgain = viewModel::refreshAppUpdateConfig,
        onLogout = performLogout,
      )
    } else {
    if (showNotificationPermissionDialog) {
      AlertDialog(
        onDismissRequest = {
          LocalNotificationHelper.markPermissionPromptShownForLogin(appContext)
          showNotificationPermissionDialog = false
        },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
          Text(
            text = strings.notificationPermissionTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        },
        text = {
          Text(
            text = strings.notificationPermissionMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        },
        confirmButton = {
          TextButton(
            onClick = {
              LocalNotificationHelper.markPermissionPromptShownForLogin(appContext)
              showNotificationPermissionDialog = false
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            },
          ) {
            Text(
              text = strings.allowNotificationsBtn,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
        },
        dismissButton = {
          TextButton(
            onClick = {
              LocalNotificationHelper.markPermissionPromptShownForLogin(appContext)
              showNotificationPermissionDialog = false
            },
          ) {
            Text(
              text = strings.laterBtn,
              color = LocalMessColors.current.secondaryText,
            )
          }
        },
      )
    }
    NavHost(
      navController = rootNavController,
      startDestination = AppRoutes.SPLASH,
      modifier = Modifier.fillMaxSize(),
    ) {
      composable(AppRoutes.SPLASH) {
        SplashScreen(
          strings = strings,
          onFinished = {
            val destination = when {
              authRepository.currentUser == null -> AppRoutes.LANGUAGE
              uiState.isCheckingMess -> AppRoutes.SESSION_CHECK
              uiState.hasMess -> AppRoutes.MAIN
              else -> AppRoutes.NO_MESS_HOME
            }
            rootNavController.navigate(destination) {
              popUpTo(AppRoutes.SPLASH) { inclusive = true }
              launchSingleTop = true
            }
          },
        )
      }

      composable(AppRoutes.SESSION_CHECK) {
        LaunchedEffect(currentUser, uiState.isCheckingMess, uiState.hasMess) {
          if (currentUser == null) {
            rootNavController.navigate(AppRoutes.LOGIN) {
              popUpTo(0) { inclusive = true }
              launchSingleTop = true
            }
          } else if (!uiState.isCheckingMess) {
            val dest = if (uiState.hasMess) AppRoutes.MAIN else AppRoutes.NO_MESS_HOME
            rootNavController.navigate(dest) {
              popUpTo(0) { inclusive = true }
              launchSingleTop = true
            }
          }
        }
        SessionCheckLoadingScreen(message = strings.checkingMessStatusMsg)
      }

      composable(AppRoutes.LANGUAGE) {
        LanguageSelectionScreen(
          selectedLanguage = uiState.language,
          strings = strings,
          onSelectLanguage = handleSelectLanguage,
          onContinue = { rootNavController.navigate(AppRoutes.LOGIN) },
        )
      }

      composable(AppRoutes.LOGIN) {
        LoginScreen(
          strings = strings,
          onLoginSuccess = {
            authRepository.currentUser?.uid?.let { viewModel.startUserSession(it) }
            rootNavController.navigate(AppRoutes.SESSION_CHECK) {
              popUpTo(0) { inclusive = true }
              launchSingleTop = true
            }
          },
          onNavigateToRegister = { rootNavController.navigate(AppRoutes.REGISTER) },
        )
      }

      composable(AppRoutes.REGISTER) {
        RegistrationScreen(
          strings = strings,
          onRegisterSuccess = {
            authRepository.currentUser?.uid?.let { viewModel.startUserSession(it) }
            rootNavController.navigate(AppRoutes.SESSION_CHECK) {
              popUpTo(0) { inclusive = true }
              launchSingleTop = true
            }
          },
          onNavigateToLogin = { rootNavController.popBackStack() },
        )
      }

      composable(AppRoutes.NO_MESS_HOME) {
        NoMessHomeScreen(
          strings = strings,
          latestJoinRequestStatus = uiState.latestJoinRequestStatus,
          onCreateMessClick = {
            viewModel.resetCreateMessFlow()
            rootNavController.navigate(AppRoutes.CREATE_MESS)
          },
          onJoinMessClick = {
            viewModel.resetJoinFlow()
            rootNavController.navigate(AppRoutes.JOIN_MESS)
          },
          onLogoutClick = performLogout,
        )
      }

      composable(AppRoutes.CREATE_MESS) {
        CreateMessScreen(
          strings = strings,
          language = uiState.language,
          invitationCode = uiState.invitationCode,
          isCodeGenerated = uiState.messCreatedCodeReady,
          createdMessName = uiState.messNameBn,
          isLoading = uiState.messActionLoading,
          errorMessage = uiState.messActionError,
          onBackClick = {
            viewModel.clearMessages()
            rootNavController.popBackStack()
          },
          onCreateMess = { name, area -> viewModel.createMess(name, area, strings) },
          onClearError = viewModel::clearMessages,
          onGoToDashboard = {
            viewModel.resetCreateMessFlow()
            rootNavController.navigate(AppRoutes.MAIN) {
              popUpTo(0) { inclusive = true }
              launchSingleTop = true
            }
          },
        )
      }

      composable(AppRoutes.JOIN_MESS) {
        JoinMessScreen(
          strings = strings,
          isSubmitted = uiState.joinCodeSubmitted,
          isLoading = uiState.messActionLoading,
          errorMessage = uiState.messActionError,
          onBackClick = {
            if (uiState.joinCodeSubmitted) {
              viewModel.resetJoinFlow()
            }
            viewModel.clearMessages()
            rootNavController.popBackStack()
          },
          onSubmitJoinRequest = { code -> viewModel.submitJoinRequest(code, strings) },
          onClearError = viewModel::clearMessages,
        )
      }

      composable(AppRoutes.MAIN) {
        MainShell(
          viewModel = viewModel,
          onSelectLanguage = handleSelectLanguage,
          onLeftMess = {
            rootNavController.navigate(AppRoutes.NO_MESS_HOME) {
              popUpTo(0) { inclusive = true }
              launchSingleTop = true
            }
          },
          onLogout = performLogout,
        )
      }
    }
    }
  }
}

@Composable
private fun SessionCheckLoadingScreen(message: String) {
  val messColors = LocalMessColors.current
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      CircularProgressIndicator(
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp),
      )
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = messColors.secondaryText,
      )
    }
  }
}

@Composable
private fun MainShell(
  viewModel: MessViewModel,
  onSelectLanguage: (com.example.model.AppLanguage) -> Unit,
  onLeftMess: () -> Unit,
  onLogout: () -> Unit,
) {
  val appContext = LocalContext.current.applicationContext
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = remember(uiState.language) { stringsFor(uiState.language) }
  val tabNavController = rememberNavController()
  val tabBackStackEntry by tabNavController.currentBackStackEntryAsState()
  val currentTabRoute = tabBackStackEntry?.destination?.route
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  LaunchedEffect(uiState.activeMessId, uiState.currentMemberId) {
    viewModel.hydrateReadNotifications(appContext)
  }

  LaunchedEffect(viewModel) {
    viewModel.newNotificationEvents.collect { event ->
      LocalNotificationHelper.showInAppBannerNotification(
        context = appContext,
        notificationId = event.id,
        title = event.title,
        body = event.body,
      )
    }
  }

  LaunchedEffect(uiState.messActionError, uiState.messActionSuccess) {
    val msg = uiState.messActionError ?: uiState.messActionSuccess
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessages()
    }
  }

  val onTransferManager: (String) -> Unit = { targetUserId ->
    viewModel.transferManagerRole(targetUserId, strings) {
      tabNavController.navigate(MainNavTab.HOME.route) {
        popUpTo(tabNavController.graph.findStartDestination().id) {
          inclusive = false
        }
        launchSingleTop = true
      }
    }
  }

  val detailRoutesWithoutBottomBar = remember {
    setOf(
      AppRoutes.MEMBER_PROFILE_PATTERN,
      AppRoutes.MY_WALLET,
      AppRoutes.ALL_DEPOSITS,
      AppRoutes.RECORD_DEPOSIT_PATTERN,
      AppRoutes.SETTLEMENT,
      AppRoutes.EXTRA_EXPENSES,
      AppRoutes.RECEIPT_DETAIL_PATTERN,
      AppRoutes.STATEMENT_DETAIL_PATTERN,
      AppRoutes.MONTHLY_REPORTS,
      AppRoutes.MEAL_RATE_GRAPH,
      AppRoutes.MONTHLY_REPORT_DETAIL_PATTERN,
      AppRoutes.EDIT_PROFILE,
      AppRoutes.SETTINGS,
      AppRoutes.NOTICES,
      AppRoutes.NOTIFICATIONS,
      AppRoutes.MEAL_OFF,
      AppRoutes.BAZAR_DUTY,
      AppRoutes.MY_BAZAR,
      AppRoutes.ALL_MEMBERS_BAZAR,
      AppRoutes.MEMBER_BAZAR_DETAIL_PATTERN,
      AppRoutes.TRANSFER_MANAGER,
      AppRoutes.DOCUMENTS,
      AppRoutes.DEDUCT_MONEY_PATTERN,
      AppRoutes.BAZAR_FORM_PATTERN,
      AppRoutes.ASSIGN_BAZAR_DUTY,
      AppRoutes.EXTRA_EXPENSE_FORM_PATTERN,
      AppRoutes.CREATE_NOTICE,
    )
  }
  val showBottomBar = currentTabRoute !in detailRoutesWithoutBottomBar

  val openReceiptDetail: (String) -> Unit = { depositId ->
    if (depositId.isNotBlank()) {
      tabNavController.navigate(AppRoutes.receiptDetailRoute(depositId)) {
        launchSingleTop = true
      }
    }
  }

  val openStatementDetail: (String) -> Unit = { settlementId ->
    if (settlementId.isNotBlank()) {
      tabNavController.navigate(AppRoutes.statementDetailRoute(settlementId)) {
        launchSingleTop = true
      }
    }
  }

  val openMemberProfile: (String) -> Unit = { memberId ->
    if (uiState.currentUserRole == UserRole.MANAGER && memberId.isNotBlank()) {
      tabNavController.navigate(AppRoutes.memberProfileRoute(memberId)) {
        launchSingleTop = true
      }
    }
  }

  val openRecordDeposit: (String?) -> Unit = { memberId ->
    if (uiState.currentUserRole == UserRole.MANAGER) {
      tabNavController.navigate(AppRoutes.recordDepositRoute(memberId)) {
        launchSingleTop = true
      }
    }
  }

  val openMyWallet: () -> Unit = {
    tabNavController.navigate(AppRoutes.MY_WALLET) {
      launchSingleTop = true
    }
  }

  val openMyBazar: () -> Unit = {
    tabNavController.navigate(AppRoutes.MY_BAZAR) {
      launchSingleTop = true
    }
  }

  val openAllMembersBazar: () -> Unit = {
    if (uiState.currentUserRole == UserRole.MANAGER) {
      tabNavController.navigate(AppRoutes.ALL_MEMBERS_BAZAR) {
        launchSingleTop = true
      }
    }
  }

  val openMemberBazarDetail: (String, String) -> Unit = { memberId, monthId ->
    if (uiState.currentUserRole == UserRole.MANAGER && memberId.isNotBlank()) {
      tabNavController.navigate(AppRoutes.memberBazarDetailRoute(memberId, monthId)) {
        launchSingleTop = true
      }
    }
  }

  val openAllDeposits: () -> Unit = {
    if (uiState.currentUserRole == UserRole.MANAGER) {
      tabNavController.navigate(AppRoutes.ALL_DEPOSITS) {
        launchSingleTop = true
      }
    }
  }

  val openSettlement: () -> Unit = {
    if (uiState.currentUserRole == UserRole.MANAGER) {
      tabNavController.navigate(AppRoutes.SETTLEMENT) {
        launchSingleTop = true
      }
    }
  }

  val openExtraExpenses: () -> Unit = {
    tabNavController.navigate(AppRoutes.EXTRA_EXPENSES) {
      launchSingleTop = true
    }
  }

  val openMonthlyReports: () -> Unit = {
    tabNavController.navigate(AppRoutes.MONTHLY_REPORTS) {
      launchSingleTop = true
    }
  }

  val openMealRateGraph: () -> Unit = {
    tabNavController.navigate(AppRoutes.MEAL_RATE_GRAPH) {
      launchSingleTop = true
    }
  }

  val openMonthlyReportDetail: (String) -> Unit = { reportId ->
    if (reportId.isNotBlank()) {
      tabNavController.navigate(AppRoutes.monthlyReportDetailRoute(reportId)) {
        launchSingleTop = true
      }
    }
  }

  val openEditProfile: () -> Unit = {
    viewModel.clearProfileSaveError()
    tabNavController.navigate(AppRoutes.EDIT_PROFILE) {
      launchSingleTop = true
    }
  }

  val openSettings: () -> Unit = {
    tabNavController.navigate(AppRoutes.SETTINGS) {
      launchSingleTop = true
    }
  }

  val openNotices: () -> Unit = {
    tabNavController.navigate(AppRoutes.NOTICES) {
      launchSingleTop = true
    }
  }

  val openNotifications: () -> Unit = {
    viewModel.markAllNotificationsRead(appContext)
    tabNavController.navigate(AppRoutes.NOTIFICATIONS) {
      launchSingleTop = true
    }
  }

  val openMealOff: () -> Unit = {
    tabNavController.navigate(AppRoutes.MEAL_OFF) {
      launchSingleTop = true
    }
  }

  val openBazarDuty: () -> Unit = {
    tabNavController.navigate(AppRoutes.BAZAR_DUTY) {
      launchSingleTop = true
    }
  }

  val openTransferManager: () -> Unit = {
    if (uiState.currentUserRole == UserRole.MANAGER) {
      tabNavController.navigate(AppRoutes.TRANSFER_MANAGER) {
        launchSingleTop = true
      }
    }
  }

  val openDocuments: () -> Unit = {
    tabNavController.navigate(AppRoutes.DOCUMENTS) {
      launchSingleTop = true
    }
  }

  val openDeductMoney: (String) -> Unit = { memberId ->
    if (uiState.currentUserRole == UserRole.MANAGER && memberId.isNotBlank()) {
      tabNavController.navigate(AppRoutes.deductMoneyRoute(memberId)) {
        launchSingleTop = true
      }
    }
  }

  val openBazarForm: (String?) -> Unit = { entryId ->
    if (uiState.currentUserRole == UserRole.MANAGER) {
      tabNavController.navigate(AppRoutes.bazarFormRoute(entryId)) {
        launchSingleTop = true
      }
    }
  }

  val openAssignBazarDuty: () -> Unit = {
    if (uiState.currentUserRole == UserRole.MANAGER) {
      tabNavController.navigate(AppRoutes.ASSIGN_BAZAR_DUTY) {
        launchSingleTop = true
      }
    }
  }

  val openExtraExpenseForm: (String?) -> Unit = { expenseId ->
    if (uiState.currentUserRole == UserRole.MANAGER) {
      tabNavController.navigate(AppRoutes.extraExpenseFormRoute(expenseId)) {
        launchSingleTop = true
      }
    }
  }

  val openCreateNotice: () -> Unit = {
    if (uiState.currentUserRole == UserRole.MANAGER) {
      tabNavController.navigate(AppRoutes.CREATE_NOTICE) {
        launchSingleTop = true
      }
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    bottomBar = {
      if (showBottomBar) {
        MessBottomNavBar(
          currentRoute = currentTabRoute,
          strings = strings,
          onNavigate = { tab ->
            tabNavController.navigate(tab.route) {
              popUpTo(tabNavController.graph.findStartDestination().id) {
                saveState = true
              }
              launchSingleTop = true
              restoreState = true
            }
          },
        )
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      NavHost(
        navController = tabNavController,
        startDestination = MainNavTab.HOME.route,
      ) {
        composable(MainNavTab.HOME.route) {
          if (uiState.currentUserRole == UserRole.MANAGER) {
            ManagerDashboardScreen(
              uiState = uiState,
              strings = strings,
              onApproveRequest = { id -> viewModel.approveRequest(id, strings) },
              onRejectRequest = { id -> viewModel.rejectRequest(id, strings) },
              onRegenerateInviteCode = { viewModel.regenerateInviteCode(strings) },
              onCopyInviteCode = {
                scope.launch { snackbarHostState.showSnackbar(strings.codeCopiedToast) }
              },
              onMemberClick = openMemberProfile,
              onOpenAllDeposits = openAllDeposits,
              onRecordDepositClick = { openRecordDeposit(null) },
              onOpenSettlement = openSettlement,
              onOpenExtraExpenses = openExtraExpenses,
              onOpenSettings = openSettings,
              onOpenNotifications = openNotifications,
              onOpenNotices = openNotices,
              onOpenMealOff = openMealOff,
              onSendMemberDueReminder = { memberId, dueAmount ->
                viewModel.sendMemberDueReminder(memberId, dueAmount, strings)
              },
            )
          } else {
            MemberDashboardScreen(
              uiState = uiState,
              strings = strings,
              onOpenMyWallet = openMyWallet,
              onOpenNotifications = openNotifications,
              onOpenNotices = openNotices,
              onOpenMealOff = openMealOff,
            )
          }
        }

        composable(MainNavTab.MEMBERS.route) {
          MembersScreen(
            uiState = uiState,
            strings = strings,
            onOpenTransferManager = openTransferManager,
            onMemberClick = openMemberProfile,
          )
        }

        composable(
          route = AppRoutes.MEMBER_PROFILE_PATTERN,
          arguments = listOf(navArgument("memberId") { type = NavType.StringType }),
        ) { backStack ->
          val encodedId = backStack.arguments?.getString("memberId").orEmpty()
          val memberId = remember(encodedId) { Uri.decode(encodedId) }
          val memberProfileState by viewModel.memberProfileState.collectAsStateWithLifecycle()

          LaunchedEffect(uiState.currentUserRole) {
            if (uiState.currentUserRole != UserRole.MANAGER) {
              tabNavController.popBackStack()
            }
          }
          LaunchedEffect(memberId, uiState.activeMessId, uiState.currentUserRole) {
            if (uiState.currentUserRole == UserRole.MANAGER) {
              viewModel.openMemberProfile(memberId, strings)
            }
          }
          DisposableEffect(Unit) {
            onDispose { viewModel.closeMemberProfile() }
          }

          MemberProfileScreen(
            profileState = memberProfileState,
            deposits = uiState.deposits,
            reversedDepositIds = uiState.reversedDepositIds,
            viewerIsManager = uiState.currentUserRole == UserRole.MANAGER,
            currentMemberId = uiState.currentMemberId,
            isKickingMember = uiState.isKickingMember,
            isSubmittingMoneyAction = uiState.isSubmittingMoneyAction,
            reversingDepositId = uiState.reversingDepositId,
            isSettledForCurrentMonth = uiState.isMemberSettledForMonth(memberId),
            isBn = uiState.language == com.example.model.AppLanguage.BN,
            isSendingDueReminder = uiState.sendingMemberReminderId == memberId,
            todayDateIso = uiState.todayDateIso,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onRetry = { viewModel.openMemberProfile(memberId, strings) },
            onDialerError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onRecordDepositClick = { id -> openRecordDeposit(id) },
            onOpenDeductMoney = openDeductMoney,
            onSendDueReminder = { id, dueAmount ->
              viewModel.sendMemberDueReminder(id, dueAmount, strings)
            },
            onViewReceipt = { entry -> openReceiptDetail(entry.id) },
            onReverseEntry = { entry -> viewModel.reverseDepositEntry(entry, strings) },
            onKickMember = { targetUserId, onDone ->
              viewModel.kickMember(targetUserId, strings, onSuccess = onDone)
            },
          )
        }

        composable(AppRoutes.MY_WALLET) {
          MyWalletScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onViewReceipt = { entry -> openReceiptDetail(entry.id) },
            onViewStatement = { settlement -> openStatementDetail(settlement.id) },
          )
        }

        composable(AppRoutes.SETTLEMENT) {
          LaunchedEffect(uiState.currentUserRole) {
            if (uiState.currentUserRole != UserRole.MANAGER) {
              tabNavController.popBackStack()
            }
          }
          SettlementScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onSubmitSettlement = { handoverDate, billInputs, mealInputs ->
              viewModel.submitMonthlySettlement(handoverDate, billInputs, mealInputs, strings)
            },
            onCompleteMemberSettlement = { settlement ->
              viewModel.completeMemberSettlement(settlement, strings)
            },
            onSendDueReminder = { settlement ->
              viewModel.sendDueReminder(settlement, strings)
            },
            onViewStatement = { settlement -> openStatementDetail(settlement.id) },
            onResetMonth = { viewModel.resetAndCreateMonthlyReport(strings) },
            onViewSavedReport = openMonthlyReportDetail,
          )
        }

        composable(AppRoutes.ALL_DEPOSITS) {
          LaunchedEffect(uiState.currentUserRole) {
            if (uiState.currentUserRole != UserRole.MANAGER) {
              tabNavController.popBackStack()
            }
          }
          AllDepositsScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onRecordDepositClick = { openRecordDeposit(null) },
            onViewReceipt = { entry -> openReceiptDetail(entry.id) },
            onReverseEntry = { entry -> viewModel.reverseDepositEntry(entry, strings) },
          )
        }

        composable(
          route = AppRoutes.RECORD_DEPOSIT_PATTERN,
          arguments = listOf(
            navArgument("memberId") {
              type = NavType.StringType
              nullable = true
              defaultValue = null
            },
          ),
        ) { backStack ->
          val rawMemberId = backStack.arguments?.getString("memberId")
          val preselectedMemberId = remember(rawMemberId) {
            rawMemberId?.let { Uri.decode(it) }?.takeIf { it.isNotBlank() }
          }
          LaunchedEffect(uiState.currentUserRole) {
            if (uiState.currentUserRole != UserRole.MANAGER) {
              tabNavController.popBackStack()
            }
          }
          RecordDepositScreen(
            uiState = uiState,
            preselectedMemberId = preselectedMemberId,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onSubmitDeposit = { memberId, amountText, method, note, dateIso ->
              viewModel.recordDeposit(memberId, amountText, method, note, strings, dateIso)
            },
            onViewReceipt = { entry -> openReceiptDetail(entry.id) },
            onClearResult = { viewModel.clearLastDepositResult() },
          )
        }

        composable(
          route = AppRoutes.RECEIPT_DETAIL_PATTERN,
          arguments = listOf(navArgument("depositId") { type = NavType.StringType }),
        ) { backStack ->
          val encodedId = backStack.arguments?.getString("depositId").orEmpty()
          val depositId = remember(encodedId) { Uri.decode(encodedId) }
          ReceiptDetailScreen(
            depositId = depositId,
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onShareError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
          )
        }

        composable(
          route = AppRoutes.STATEMENT_DETAIL_PATTERN,
          arguments = listOf(navArgument("settlementId") { type = NavType.StringType }),
        ) { backStack ->
          val encodedId = backStack.arguments?.getString("settlementId").orEmpty()
          val settlementId = remember(encodedId) { Uri.decode(encodedId) }
          StatementDetailScreen(
            settlementId = settlementId,
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onShareError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
          )
        }

        composable(MainNavTab.BAZAR.route) {
          BazarScreen(
            uiState = uiState,
            strings = strings,
            onOpenAddBazar = { openBazarForm(null) },
            onOpenEditBazar = { entryId -> openBazarForm(entryId) },
            onDeleteBazar = { entry, onSuccess ->
              viewModel.deleteBazarEntry(entry = entry, strings = strings, onSuccess = onSuccess)
            },
            onOpenBazarDuty = openBazarDuty,
          )
        }

        composable(
          route = AppRoutes.BAZAR_FORM_PATTERN,
          arguments = listOf(
            navArgument("entryId") {
              type = NavType.StringType
              nullable = true
              defaultValue = null
            },
          ),
        ) { backStack ->
          val rawEntryId = backStack.arguments?.getString("entryId")
          val entryId = remember(rawEntryId) {
            rawEntryId?.let { Uri.decode(it) }?.takeIf { it.isNotBlank() }
          }
          val entryToEdit = remember(entryId, uiState.bazarEntries) {
            entryId?.let { id -> uiState.bazarEntries.firstOrNull { it.id == id } }
          }
          LaunchedEffect(uiState.currentUserRole) {
            if (uiState.currentUserRole != UserRole.MANAGER) {
              tabNavController.popBackStack()
            }
          }
          AddBazarScreen(
            uiState = uiState,
            strings = strings,
            entryToEdit = entryToEdit,
            onDismiss = { tabNavController.popBackStack() },
            onSave = { buyerIds, dateIso, items, amountText, note, photoUri, removeExisting ->
              viewModel.saveBazarEntry(
                entryToEdit = entryToEdit,
                buyerIds = buyerIds,
                dateIso = dateIso,
                items = items,
                amountText = amountText,
                note = note,
                receiptPhotoUri = photoUri,
                removeExistingPhoto = removeExisting,
                strings = strings,
                onSuccess = { tabNavController.popBackStack() },
              )
            },
          )
        }

        composable(AppRoutes.BAZAR_DUTY) {
          BazarDutyScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onOpenAssignDuty = openAssignBazarDuty,
            onDeleteDuty = { dutyId ->
              viewModel.deleteBazarDuty(dutyId, strings)
            },
          )
        }

        composable(AppRoutes.ASSIGN_BAZAR_DUTY) {
          LaunchedEffect(uiState.currentUserRole) {
            if (uiState.currentUserRole != UserRole.MANAGER) {
              tabNavController.popBackStack()
            }
          }
          AssignBazarDutyScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onSaveDuty = { dateIso, assignedUserIds, note, onSuccess ->
              viewModel.saveBazarDuty(
                dateIso = dateIso,
                assignedUserIds = assignedUserIds,
                note = note,
                strings = strings,
                onSuccess = onSuccess,
              )
            },
          )
        }

        composable(AppRoutes.EXTRA_EXPENSES) {
          ExtraExpensesScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onOpenExtraExpenseForm = openExtraExpenseForm,
            onDeleteExtraExpense = { expense, onSuccess ->
              viewModel.deleteExtraExpense(expense = expense, strings = strings, onSuccess = onSuccess)
            },
          )
        }

        composable(
          route = AppRoutes.EXTRA_EXPENSE_FORM_PATTERN,
          arguments = listOf(
            navArgument("expenseId") {
              type = NavType.StringType
              nullable = true
              defaultValue = null
            },
          ),
        ) { backStack ->
          val rawExpenseId = backStack.arguments?.getString("expenseId")
          val expenseId = remember(rawExpenseId) {
            rawExpenseId?.let { Uri.decode(it) }?.takeIf { it.isNotBlank() }
          }
          LaunchedEffect(uiState.currentUserRole) {
            if (uiState.currentUserRole != UserRole.MANAGER) {
              tabNavController.popBackStack()
            }
          }
          ExtraExpenseFormScreen(
            expenseId = expenseId,
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onSaveExtraExpense = { expenseToEdit, title, amountText, dateIso, splitType, splitUserIds, onSuccess ->
              viewModel.saveExtraExpense(
                expenseToEdit = expenseToEdit,
                title = title,
                amountText = amountText,
                dateIso = dateIso,
                splitType = splitType,
                splitUserIds = splitUserIds,
                strings = strings,
                onSuccess = onSuccess,
              )
            },
          )
        }

        composable(MainNavTab.HISAB.route) {
          HisabScreen(
            uiState = uiState,
            strings = strings,
            dateLabel = viewModel.currentDateLabel(),
            onShiftDate = viewModel::shiftDate,
            onStepMeal = { memberId, slot, delta ->
              viewModel.cycleMealValue(memberId, slot, delta, strings)
            },
            onOpenExtraExpenses = openExtraExpenses,
            onOpenMealOff = openMealOff,
            onShareError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
          )
        }

        composable(MainNavTab.PROFILE.route) {
          ProfileScreen(
            uiState = uiState,
            strings = strings,
            onLeaveMess = {
              viewModel.leaveMess(strings, onLeftMess = onLeftMess)
            },
            onEditProfile = openEditProfile,
            onOpenMyWallet = openMyWallet,
            onOpenMyBazar = openMyBazar,
            onOpenAllMembersBazar = openAllMembersBazar,
            onOpenTransferManager = openTransferManager,
            onOpenNotices = openNotices,
            onOpenReports = openMonthlyReports,
            onOpenMealRateGraph = openMealRateGraph,
            onOpenDocuments = openDocuments,
            onOpenSettings = openSettings,
            onLogout = onLogout,
          )
        }

        composable(AppRoutes.TRANSFER_MANAGER) {
          LaunchedEffect(uiState.currentUserRole) {
            if (uiState.currentUserRole != UserRole.MANAGER) {
              tabNavController.popBackStack()
            }
          }
          TransferManagerScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onConfirmTransfer = onTransferManager,
          )
        }

        composable(AppRoutes.DOCUMENTS) {
          DocumentsScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onSaveMessRules = { text, onDone ->
              viewModel.saveMessRules(text, strings, onSuccess = onDone)
            },
            onCopyInviteCode = {
              scope.launch { snackbarHostState.showSnackbar(strings.codeCopiedToast) }
            },
          )
        }

        composable(
          route = AppRoutes.DEDUCT_MONEY_PATTERN,
          arguments = listOf(navArgument("memberId") { type = NavType.StringType }),
        ) { backStack ->
          val encodedId = backStack.arguments?.getString("memberId").orEmpty()
          val memberId = remember(encodedId) { Uri.decode(encodedId) }
          LaunchedEffect(uiState.currentUserRole) {
            if (uiState.currentUserRole != UserRole.MANAGER) {
              tabNavController.popBackStack()
            }
          }
          DeductMoneyScreen(
            memberId = memberId,
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onConfirmDeduct = { amountText, reason, dateIso ->
              viewModel.recordDeduction(
                memberId = memberId,
                amountText = amountText,
                reason = reason,
                strings = strings,
                dateIso = dateIso,
                onSuccess = { tabNavController.popBackStack() },
              )
            },
          )
        }

        composable(AppRoutes.NOTICES) {
          NoticesScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onOpenCreateNotice = openCreateNotice,
            onDeleteNotice = { noticeId, onSuccess ->
              viewModel.deleteNotice(noticeId, strings, onSuccess = onSuccess)
            },
            onTogglePin = { notice ->
              viewModel.toggleNoticePinned(notice, strings)
            },
          )
        }

        composable(AppRoutes.CREATE_NOTICE) {
          LaunchedEffect(uiState.currentUserRole) {
            if (uiState.currentUserRole != UserRole.MANAGER) {
              tabNavController.popBackStack()
            }
          }
          CreateNoticeScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onCreateNotice = { title, body, onSuccess ->
              viewModel.createNotice(title, body, strings, onSuccess = onSuccess)
            },
          )
        }

        composable(AppRoutes.NOTIFICATIONS) {
          NotificationsScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onMarkAllRead = { viewModel.markAllNotificationsRead(appContext) },
          )
        }

        composable(AppRoutes.MEAL_OFF) {
          MealOffScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onSaveMealOff = { dateIso, mealsOff, onSuccess ->
              viewModel.saveMealOffEntry(dateIso, mealsOff, strings, onSuccess = onSuccess)
            },
            onDeleteMealOff = { entry ->
              viewModel.deleteMealOffEntry(entry, strings)
            },
            onTogglePermanentMealOff = { slotKey, turnOff ->
              viewModel.togglePermanentMealOff(slotKey, turnOff, strings)
            },
          )
        }

        composable(AppRoutes.EDIT_PROFILE) {
          EditProfileScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onClearError = viewModel::clearProfileSaveError,
            onSaveProfile = { name, phone, selectedPhotoUri ->
              viewModel.updateOwnProfile(
                name = name,
                phone = phone,
                newPhotoUri = selectedPhotoUri,
                strings = strings,
                onSuccess = { tabNavController.popBackStack() },
              )
            },
          )
        }

        composable(AppRoutes.SETTINGS) {
          SettingsScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onSwitchLanguage = onSelectLanguage,
            onUpdateMinimumMeal = { text -> viewModel.updateMinimumMeal(text, strings) },
            onSaveCutoffs = { breakfast, lunch, dinner ->
              viewModel.saveMealOffCutoffs(breakfast, lunch, dinner, strings)
            },
            onCopyInviteCode = {
              scope.launch { snackbarHostState.showSnackbar(strings.codeCopiedToast) }
            },
            onRegenerateInviteCode = { viewModel.regenerateInviteCode(strings) },
          )
        }

        composable(AppRoutes.MONTHLY_REPORTS) {
          MonthlyReportsScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onReportClick = { report -> openMonthlyReportDetail(report.id) },
          )
        }

        composable(AppRoutes.MEAL_RATE_GRAPH) {
          MealRateGraphScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
          )
        }

        composable(
          route = AppRoutes.MONTHLY_REPORT_DETAIL_PATTERN,
          arguments = listOf(navArgument("reportId") { type = NavType.StringType }),
        ) { backStack ->
          val encodedId = backStack.arguments?.getString("reportId").orEmpty()
          val reportId = remember(encodedId) { Uri.decode(encodedId) }
          MonthlyReportDetailScreen(
            reportId = reportId,
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onShareError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
          )
        }

        composable(AppRoutes.MY_BAZAR) {
          MemberBazarDetailScreen(
            memberId = uiState.currentMemberId,
            initialMonthId = uiState.currentMonthId,
            isSelf = true,
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
          )
        }

        composable(AppRoutes.ALL_MEMBERS_BAZAR) {
          AllMembersBazarScreen(
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
            onMemberClick = openMemberBazarDetail,
          )
        }

        composable(
          route = AppRoutes.MEMBER_BAZAR_DETAIL_PATTERN,
          arguments = listOf(
            navArgument("memberId") { type = NavType.StringType },
            navArgument("monthId") {
              type = NavType.StringType
              defaultValue = ""
              nullable = true
            },
          ),
        ) { backStack ->
          val encodedMemberId = backStack.arguments?.getString("memberId").orEmpty()
          val memberId = remember(encodedMemberId) { Uri.decode(encodedMemberId) }
          val encodedMonthId = backStack.arguments?.getString("monthId").orEmpty()
          val monthId = remember(encodedMonthId) { Uri.decode(encodedMonthId) }
          MemberBazarDetailScreen(
            memberId = memberId,
            initialMonthId = monthId.ifBlank { uiState.currentMonthId },
            isSelf = false,
            uiState = uiState,
            strings = strings,
            onBackClick = { tabNavController.popBackStack() },
          )
        }
      }
    }
  }
}
