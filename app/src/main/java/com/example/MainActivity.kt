package com.example

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.repository.FinanceRepository
import com.example.ui.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.components.AiInsightSheet
import com.example.ui.components.DesktopNavigationRail
import com.example.ui.components.ExportPreviewDialog
import com.example.ui.components.FloatingBottomDock
import com.example.ui.components.MenuGridSheet
import com.example.ui.components.PinLockOverlay
import com.example.ui.components.QuickAddTransactionSheet
import com.example.ui.components.StickyTopHeader
import com.example.ui.screens.AllocationScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BalanceSheetScreen
import com.example.ui.screens.CashFlowScreen
import com.example.ui.screens.FireProjectionScreen
import com.example.ui.screens.RatiosScreen
import com.example.ui.screens.SavingsInvestScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatementImportScreen
import com.example.ui.screens.TaxZakatScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.VaultAttachmentsScreen
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.NeracaKuTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CRITICAL: Configure Firebase App Check with launch intent before setContent / ViewModel AI calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            NeracaKuTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        val email = user.email.orEmpty()
        key(uid) {
            val viewModel: MainViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        MainViewModel(
                            repository = FinanceRepository(app),
                            firestoreSync = FirestoreSyncRepository(app),
                            currentUserId = uid,
                            userEmail = email
                        )
                    }
                }
            )
            NeracaKuApp(viewModel)
        }
    }
}

@Composable
private fun NeracaKuApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Auto-sync queued offline changes whenever internet returns
    DisposableEffect(context, viewModel) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                viewModel.onNetworkAvailable()
            }
        }
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm?.registerNetworkCallback(req, callback) }
        onDispose { runCatching { cm?.unregisterNetworkCallback(callback) } }
    }

    val data by viewModel.dashboard.collectAsStateWithLifecycle()
    val dest by viewModel.destination.collectAsStateWithLifecycle()
    val showQuickAdd by viewModel.showQuickAdd.collectAsStateWithLifecycle()
    val quickPrefill by viewModel.quickAddPrefill.collectAsStateWithLifecycle()
    val showMenu by viewModel.showMenuSheet.collectAsStateWithLifecycle()
    val showAi by viewModel.showAiSheet.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val exportTitle by viewModel.exportPreviewTitle.collectAsStateWithLifecycle()
    val exportContent by viewModel.exportPreviewContent.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message!!)
            viewModel.clearMessage()
        }
    }

    if (isLocked) {
        PinLockOverlay(onUnlock = viewModel::unlockApp)
        return
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.padding(bottom = 96.dp)) { sbData ->
                Snackbar(
                    snackbarData = sbData,
                    containerColor = ObsidianSurfaceElevated,
                    contentColor = TextPrimary,
                    actionColor = LimeAccent
                )
            }
        }
    ) { _ ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
            val isWideScreen = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWideScreen) {
                    DesktopNavigationRail(
                        current = dest,
                        isProMode = data.settings.isProMode,
                        onSelect = viewModel::navigateTo,
                        onQuickAdd = { viewModel.openQuickAdd() },
                        onOpenMenu = { viewModel.toggleMenuSheet(true) },
                        modifier = Modifier.fillMaxHeight()
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        StickyTopHeader(
                            title = dest.title,
                            syncLabel = data.settings.syncLabel,
                            isProMode = data.settings.isProMode,
                            showBackButton = dest != AppDestination.Analytics,
                            onBack = { viewModel.navigateBack() },
                            onToggleProMode = viewModel::toggleProMode,
                            onLockApp = viewModel::lockApp,
                            onExportBackup = viewModel::exportBackupJson,
                            onLoadDemo = viewModel::loadDemoData,
                            onResetDemo = viewModel::resetAllData
                        )

                        Box(
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (isWideScreen) Modifier.widthIn(max = 1040.dp) else Modifier)
                            ) {
                                if (!data.isReady) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = LimeAccent)
                                    }
                                } else {
                                    when (dest) {
                                        is AppDestination.Analytics -> AnalyticsScreen(
                                            data = data,
                                            onSelectMonth = viewModel::selectMonth,
                                            onNavigate = viewModel::navigateTo,
                                            onFindingAction = viewModel::executeFindingAction,
                                            onRunDeepAi = viewModel::runDeepAiAnalysis
                                        )
                                        is AppDestination.Transactions -> TransactionsScreen(
                                            data = data,
                                            onSelectMonth = viewModel::selectMonth,
                                            onOpenQuickAdd = { viewModel.openQuickAdd() },
                                            onPostBatch = viewModel::postNaturalLanguageBatch,
                                            onReverse = { viewModel.reverseTransaction(it) },
                                            onBulkReverse = viewModel::bulkReverse,
                                            onExportCsv = viewModel::exportCsv,
                                            onAddRule = viewModel::addRecurringRule,
                                            onTogglePauseRule = viewModel::togglePauseRule,
                                            onDeleteRule = viewModel::deleteRule
                                        )
                                        is AppDestination.SavingsInvest -> SavingsInvestScreen(
                                            data = data,
                                            onAddGoal = viewModel::addGoal,
                                            onRealizeGoal = viewModel::realizeGoal,
                                            onRunPortfolioAi = viewModel::runPortfolioAiAnalysis
                                        )
                                        is AppDestination.CashFlow -> CashFlowScreen(
                                            data = data,
                                            onExportCsv = viewModel::exportCsv,
                                            onBack = viewModel::navigateBack
                                        )
                                        is AppDestination.BalanceSheet -> BalanceSheetScreen(
                                            data = data,
                                            onCloseBooks = viewModel::closeMonthlyBooks,
                                            onRunDepreciation = viewModel::runDepreciationForCurrentMonth,
                                            onAddAccount = viewModel::addAccount,
                                            onToggleLiquid = viewModel::toggleAccountLiquid,
                                            onBack = viewModel::navigateBack
                                        )
                                        is AppDestination.Ratios -> RatiosScreen(
                                            data = data,
                                            onBack = viewModel::navigateBack
                                        )
                                        is AppDestination.Vault -> VaultAttachmentsScreen(
                                            data = data,
                                            onUploadEncrypted = viewModel::saveEncryptedAttachment,
                                            onDeleteAttachment = viewModel::deleteAttachment,
                                            onSaveVault = viewModel::saveVault,
                                            onCheckIn = viewModel::checkInVault,
                                            onBack = viewModel::navigateBack
                                        )
                                        is AppDestination.Allocation -> AllocationScreen(
                                            data = data,
                                            onSavePreset = { preset ->
                                                viewModel.saveSettings(data.settings.copy(budgetPreset = preset.name))
                                            },
                                            onBack = viewModel::navigateBack
                                        )
                                        is AppDestination.Settings -> SettingsScreen(
                                            data = data,
                                            userEmail = viewModel.userEmail,
                                            onSyncNow = { viewModel.syncNow(silent = false) },
                                            onSignOut = {
                                                signOutFromGoogle(
                                                    credentialManager = credentialManager,
                                                    scope = scope
                                                )
                                            },
                                            onSaveSettings = viewModel::saveSettings,
                                            onSetPin = viewModel::setPin,
                                            onAddRule = viewModel::addCategoryRule,
                                            onDeleteRule = viewModel::deleteCategoryRule,
                                            onExportJson = viewModel::exportBackupJson,
                                            onExportCsv = viewModel::exportCsv,
                                            onExportBeancount = viewModel::exportBeancount,
                                            onLoadDemo = viewModel::loadDemoData,
                                            onResetAll = viewModel::resetAllData,
                                            onBack = viewModel::navigateBack
                                        )
                                        is AppDestination.TaxZakat -> TaxZakatScreen(
                                            data = data,
                                            onSaveSettings = viewModel::saveSettings,
                                            onBack = viewModel::navigateBack
                                        )
                                        is AppDestination.FireProjection -> FireProjectionScreen(
                                            data = data,
                                            onBack = viewModel::navigateBack
                                        )
                                        is AppDestination.StatementImport -> StatementImportScreen(
                                            data = data,
                                            onCommitRow = { d, desc, dr, cr, amt, fp ->
                                                viewModel.postTransaction(d, desc, dr, cr, amt, importFingerprint = fp)
                                            },
                                            onRequestAiCategorize = viewModel::launchAiCategorizePreview,
                                            onBack = viewModel::navigateBack
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Floating bottom dock shown on phones / narrow windows
                    if (!isWideScreen) {
                        FloatingBottomDock(
                            current = dest,
                            onSelect = viewModel::navigateTo,
                            onQuickAdd = { viewModel.openQuickAdd() },
                            onOpenMenu = { viewModel.toggleMenuSheet(true) },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }

    if (showMenu) {
        MenuGridSheet(
            isProMode = data.settings.isProMode,
            onSelect = viewModel::navigateTo,
            onDismiss = { viewModel.toggleMenuSheet(false) }
        )
    }

    if (showQuickAdd) {
        QuickAddTransactionSheet(
            accounts = data.accounts,
            prefill = quickPrefill,
            onPostSimple = { d, desc, dr, cr, amt ->
                viewModel.postTransaction(d, desc, dr, cr, amt)
            },
            onPostBatch = viewModel::postNaturalLanguageBatch,
            onDismiss = viewModel::closeQuickAdd
        )
    }

    if (showAi) {
        AiInsightSheet(
            state = aiState,
            onDismiss = viewModel::closeAiSheet
        )
    }

    if (exportTitle != null && exportContent != null) {
        ExportPreviewDialog(
            title = exportTitle!!,
            content = exportContent!!,
            onDismiss = viewModel::dismissExportPreview
        )
    }
}
