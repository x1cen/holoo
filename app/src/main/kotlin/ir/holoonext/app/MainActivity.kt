package ir.holoonext.app

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.holoonext.app.data.local.entity.TransactionEntity
import ir.holoonext.app.data.local.entity.TransactionSourceType
import ir.holoonext.app.ui.MainViewModel
import ir.holoonext.app.ui.UiEvent
import ir.holoonext.app.ui.components.PinLockOverlay
import ir.holoonext.app.ui.screens.AccountsCategoriesScreen
import ir.holoonext.app.ui.screens.ChecksLoansScreen
import ir.holoonext.app.ui.screens.DashboardScreen
import ir.holoonext.app.ui.screens.LedgerScreen
import ir.holoonext.app.ui.screens.MoreHubScreen
import ir.holoonext.app.ui.screens.PeopleDebtsScreen
import ir.holoonext.app.ui.screens.PlanningScreen
import ir.holoonext.app.ui.screens.QuickAddTransactionSheet
import ir.holoonext.app.ui.screens.ReportsScreen
import ir.holoonext.app.ui.screens.SettingsVaultScreen
import ir.holoonext.app.ui.screens.SmsTriageScreen
import ir.holoonext.app.ui.theme.HolooTheme

private enum class AppRoute(val label: String, val icon: ImageVector?) {
    HOME("خانه", Icons.Rounded.Home),
    LEDGER("تراکنش‌ها", Icons.Rounded.SwapHoriz),
    CHECKS_LOANS("چک و وام", Icons.Rounded.EventNote),
    REPORTS("گزارش‌ها", Icons.Rounded.BarChart),
    MORE("امکانات", Icons.Rounded.Apps),
    SMS_TRIAGE("پیامک", null),
    PLANNING("بودجه", null),
    PEOPLE("اشخاص", null),
    ACCOUNTS_CATS("حساب‌ها", null),
    SETTINGS("تنظیمات", null),
}

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HolooApplication

        setContent {
            val vm: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app.container.repository, app.container.preferences)
            )
            val state by vm.uiState.collectAsStateWithLifecycle()
            var isUnlocked by remember { mutableStateOf(false) }
            var backgroundedAtMillis by remember { mutableLongStateOf(0L) }
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            backgroundedAtMillis = System.currentTimeMillis()
                        }
                        Lifecycle.Event.ON_START -> {
                            if (backgroundedAtMillis > 0L && System.currentTimeMillis() - backgroundedAtMillis >= 30_000L) {
                                isUnlocked = false
                            }
                            backgroundedAtMillis = 0L
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(state.prefs.screenshotProtection, state.prefs.pinEnabled, isUnlocked) {
                if (state.prefs.screenshotProtection || (state.prefs.pinEnabled && !isUnlocked)) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            HolooTheme(
                themeMode = state.prefs.themeMode,
                dynamicColors = state.prefs.dynamicColors,
            ) {
                val pinRecord = state.prefs.toPinRecord()
                when {
                    !state.prefsLoaded -> {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {}
                    }
                    pinRecord != null && !isUnlocked -> {
                        PinLockOverlay(
                            pinRecord = pinRecord,
                            biometricEnabled = state.prefs.biometricEnabled,
                            persianDigits = state.prefs.persianDigits,
                            failedAttempts = state.prefs.pinFailedAttempts,
                            lockoutUntilMillis = state.prefs.pinLockoutUntilMillis,
                            onRecordFailure = vm::recordPinFailure,
                            onClearFailures = {
                                vm.clearPinFailures()
                            },
                            onRequestBiometric = {
                                promptBiometric {
                                    vm.clearPinFailures()
                                    isUnlocked = true
                                }
                            },
                            onUnlocked = { isUnlocked = true },
                        )
                    }
                    else -> {
                        HolooAppScaffold(vm = vm, state = state)
                    }
                }
            }
        }
    }

    private fun promptBiometric(onSuccess: () -> Unit) {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("باز کردن هلو پلاس")
            .setSubtitle("برای دسترسی به داده‌های مالی هویت خود را تأیید کنید")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("استفاده از رمز")
            .build()
        prompt.authenticate(info)
    }
}

@Composable
private fun HolooAppScaffold(
    vm: MainViewModel,
    state: ir.holoonext.app.ui.HolooUiState,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentRoute by rememberSaveable { mutableStateOf(AppRoute.HOME) }
    var showQuickAdd by remember { mutableStateOf(false) }
    var quickAddInitialMode by remember { mutableIntStateOf(0) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    BackHandler(enabled = currentRoute != AppRoute.HOME) {
        currentRoute = when (currentRoute) {
            AppRoute.PLANNING, AppRoute.PEOPLE, AppRoute.ACCOUNTS_CATS, AppRoute.SETTINGS -> AppRoute.MORE
            else -> AppRoute.HOME
        }
    }

    fun openEditTransaction(tx: TransactionEntity) {
        if (tx.sourceType == TransactionSourceType.CHECK || tx.sourceType == TransactionSourceType.LOAN_INSTALLMENT) {
            vm.emitMessage("این تراکنش از بخش چک و وام قابل مدیریت است")
            currentRoute = AppRoute.CHECKS_LOANS
            return
        }
        editingTx = tx
        showQuickAdd = true
    }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is UiEvent.UndoDelete -> {
                    val res = snackbarHostState.showSnackbar(
                        message = event.text,
                        actionLabel = "واگرد",
                        duration = SnackbarDuration.Long,
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        vm.undoDelete(event.snapshot)
                    }
                }
                is UiEvent.ShareFile -> {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        event.file,
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = event.mimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, event.title))
                    }.onFailure {
                        snackbarHostState.showSnackbar("برنامه‌ای برای اشتراک‌گذاری فایل پیدا نشد")
                    }
                }
            }
        }
    }

    val topTabs = listOf(AppRoute.HOME, AppRoute.LEDGER, AppRoute.CHECKS_LOANS, AppRoute.REPORTS, AppRoute.MORE)
    val showChrome = currentRoute in topTabs

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showChrome) {
                NavigationBar {
                    topTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab,
                            onClick = { currentRoute = tab },
                            icon = { Icon(tab.icon!!, contentDescription = tab.label) },
                            label = {
                                Text(
                                    tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == AppRoute.HOME || currentRoute == AppRoute.LEDGER) {
                FloatingActionButton(
                    onClick = {
                        editingTx = null
                        quickAddInitialMode = 0
                        showQuickAdd = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "ثبت سریع")
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Crossfade(
                targetState = currentRoute,
                animationSpec = tween(160),
                label = "route_crossfade",
            ) { route ->
                when (route) {
                AppRoute.HOME -> DashboardScreen(
                    state = state,
                    onShiftMonth = vm::shiftMonth,
                    onResetMonth = vm::resetToCurrentMonth,
                    onToggleMask = vm::toggleHideBalances,
                    onOpenSmsTriage = { currentRoute = AppRoute.SMS_TRIAGE },
                    onOpenChecksLoans = { currentRoute = AppRoute.CHECKS_LOANS },
                    onOpenLedger = { currentRoute = AppRoute.LEDGER },
                    onOpenAccounts = { currentRoute = AppRoute.ACCOUNTS_CATS },
                    onOpenPlanning = { currentRoute = AppRoute.PLANNING },
                    onQuickAddMode = { mode ->
                        editingTx = null
                        quickAddInitialMode = mode
                        showQuickAdd = true
                    },
                    onEditTransaction = ::openEditTransaction,
                    onCopied = vm::emitMessage,
                )
                AppRoute.LEDGER -> LedgerScreen(
                    state = state,
                    onOpenSmsTriage = { currentRoute = AppRoute.SMS_TRIAGE },
                    onEditTransaction = ::openEditTransaction,
                    onQuickAdd = {
                        editingTx = null
                        quickAddInitialMode = 0
                        showQuickAdd = true
                    },
                )
                AppRoute.CHECKS_LOANS -> ChecksLoansScreen(
                    state = state,
                    onSaveCheck = vm::saveCheck,
                    onUpdateCheckStatus = vm::updateCheckStatus,
                    onDeleteCheck = vm::deleteCheck,
                    onCreateLoan = vm::createLoan,
                    onPayInstallment = vm::payInstallment,
                    onRevertInstallment = vm::revertInstallment,
                    onFinishLoan = vm::finishLoanEarly,
                    onDeleteLoan = vm::deleteLoan,
                )
                AppRoute.REPORTS -> ReportsScreen(
                    state = state,
                    onShiftMonth = vm::shiftMonth,
                    onResetMonth = vm::resetToCurrentMonth,
                    onExport = { fmt, range -> vm.exportTransactionsReport(context, fmt, range) },
                )
                AppRoute.MORE -> MoreHubScreen(
                    state = state,
                    onOpenSms = { currentRoute = AppRoute.SMS_TRIAGE },
                    onOpenPlanning = { currentRoute = AppRoute.PLANNING },
                    onOpenPeople = { currentRoute = AppRoute.PEOPLE },
                    onOpenAccountsCats = { currentRoute = AppRoute.ACCOUNTS_CATS },
                    onOpenSettings = { currentRoute = AppRoute.SETTINGS },
                )
                AppRoute.SMS_TRIAGE -> SmsTriageScreen(
                    state = state,
                    onBack = { currentRoute = AppRoute.HOME },
                    onScanInbox = { vm.scanSmsInbox(context) },
                    onParseSandbox = vm::parseSandboxSms,
                    onApproveSms = vm::approveSms,
                    onApproveAll = vm::approveAllPendingSms,
                    onSetSmsState = vm::setSmsState,
                    onSaveAutoRule = vm::saveAutoRule,
                    onDeleteAutoRule = vm::deleteAutoRule,
                    onMessage = vm::emitMessage,
                )
                AppRoute.PLANNING -> PlanningScreen(
                    state = state,
                    onBack = { currentRoute = AppRoute.MORE },
                    onSaveBudget = vm::saveBudget,
                    onDeleteBudget = vm::deleteBudget,
                    onSaveGoal = vm::saveGoal,
                    onDeleteGoal = vm::deleteGoal,
                    onContributeGoal = vm::contributeGoal,
                    onSaveRecurring = vm::saveRecurring,
                    onDeleteRecurring = vm::deleteRecurring,
                    onPostRecurring = vm::postRecurring,
                )
                AppRoute.PEOPLE -> PeopleDebtsScreen(
                    state = state,
                    onBack = { currentRoute = AppRoute.MORE },
                    onSavePerson = vm::savePerson,
                    onDeletePerson = vm::deletePerson,
                    onSettle = vm::settlePerson,
                )
                AppRoute.ACCOUNTS_CATS -> AccountsCategoriesScreen(
                    state = state,
                    onBack = { currentRoute = AppRoute.MORE },
                    onSaveAccount = vm::saveAccount,
                    onDeleteAccount = vm::deleteAccount,
                    onSaveCategory = vm::saveCategory,
                    onDeleteCategory = vm::deleteCategory,
                )
                AppRoute.SETTINGS -> SettingsVaultScreen(
                    state = state,
                    onBack = { currentRoute = AppRoute.MORE },
                    onSetCurrency = vm::setCurrencyUnit,
                    onSetPersianDigits = vm::setPersianDigits,
                    onSetTheme = vm::setThemeMode,
                    onSetDynamicColors = vm::setDynamicColors,
                    onSetScreenshotProtection = vm::setScreenshotProtection,
                    onSetReminders = vm::setRemindersEnabled,
                    onSetBiometric = vm::setBiometricEnabled,
                    onSetPin = vm::setPin,
                    onExportBackup = { pass -> vm.exportBackup(context, pass) },
                    onRestoreBackup = { uri, pass -> vm.restoreBackup(context, uri, pass) },
                    onImportLegacyHdb = { uri, isToman -> vm.importLegacyHdb(context, uri, isToman) },
                )
                }
            }
        }
    }

    if (showQuickAdd) {
        QuickAddTransactionSheet(
            state = state,
            editing = editingTx,
            initialMode = quickAddInitialMode,
            onDismiss = { showQuickAdd = false; editingTx = null },
            onSaveTransaction = vm::saveTransaction,
            onSaveTransfer = vm::saveTransfer,
            onUpdateTransferPair = vm::updateTransferPair,
            onDeleteTransaction = vm::deleteTransaction,
        )
    }
}
