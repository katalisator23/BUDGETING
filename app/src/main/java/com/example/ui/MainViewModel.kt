package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiFinanceService
import com.example.core.currentIsoDate
import com.example.data.remote.FirestoreSyncRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.core.currentJakartaDate
import com.example.core.currentJakartaYearMonth
import com.example.core.formatMonthFullId
import com.example.core.formatPercentId
import com.example.core.formatRupiah
import com.example.data.local.FileCryptoHelper
import com.example.data.model.AccountEntity
import com.example.data.model.AccountSubtype
import com.example.data.model.AccountType
import com.example.data.model.AppSettingsEntity
import com.example.data.model.AssetEntity
import com.example.data.model.AttachmentEntity
import com.example.data.model.AuditEventEntity
import com.example.data.model.BeneficiaryVaultEntity
import com.example.data.model.BudgetAllocationEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryRuleEntity
import com.example.data.model.DebtEntity
import com.example.data.model.DebtScheduleEntity
import com.example.data.model.FxRateEntity
import com.example.data.model.GoalCompletionMode
import com.example.data.model.GoalEntity
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalLineEntity
import com.example.data.model.NetWorthSnapshotEntity
import com.example.data.model.PriceSnapshotEntity
import com.example.data.model.RecurringRuleEntity
import com.example.data.repository.FinanceRepository
import com.example.domain.AuditFinding
import com.example.domain.BalanceSheetReport
import com.example.domain.CashFlowReport
import com.example.domain.LedgerEngine
import com.example.domain.MonthlySummary
import com.example.domain.MonthlyTableRow
import com.example.domain.ProFinanceEngine
import com.example.domain.QuickTransactionDraft
import com.example.domain.RatioItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.util.UUID

sealed class AppDestination(val title: String, val isPrimaryDock: Boolean = false) {
    data object Analytics : AppDestination("Analitik", true)
    data object Transactions : AppDestination("Transaksi", true)
    data object SavingsInvest : AppDestination("Tabungan & Investasi", true)
    data object CashFlow : AppDestination("Arus Kas")
    data object BalanceSheet : AppDestination("Neraca")
    data object Ratios : AppDestination("Rasio Keuangan")
    data object Vault : AppDestination("Lampiran & Brankas")
    data object Allocation : AppDestination("Alokasi")
    data object Settings : AppDestination("Setelan")
    data object TaxZakat : AppDestination("Pajak & Zakat")
    data object FireProjection : AppDestination("Proyeksi FIRE")
    data object StatementImport : AppDestination("Impor Mutasi")
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val title: String, val text: String) : AiUiState
    data class Success(val title: String, val text: String) : AiUiState
    data class Error(val title: String, val message: String) : AiUiState
}

data class FinanceDashboardData(
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val entries: List<JournalEntryEntity> = emptyList(),
    val lines: List<JournalLineEntity> = emptyList(),
    val debts: List<DebtEntity> = emptyList(),
    val schedules: List<DebtScheduleEntity> = emptyList(),
    val assets: List<AssetEntity> = emptyList(),
    val prices: List<PriceSnapshotEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val recurringRules: List<RecurringRuleEntity> = emptyList(),
    val attachments: List<AttachmentEntity> = emptyList(),
    val snapshots: List<NetWorthSnapshotEntity> = emptyList(),
    val fxRates: List<FxRateEntity> = emptyList(),
    val budgets: List<BudgetAllocationEntity> = emptyList(),
    val rules: List<CategoryRuleEntity> = emptyList(),
    val vault: BeneficiaryVaultEntity = BeneficiaryVaultEntity(),
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val auditEvents: List<AuditEventEntity> = emptyList(),
    val selectedMonth: YearMonth = currentJakartaYearMonth(),
    val isReady: Boolean = false
) {
    val entriesById: Map<String, JournalEntryEntity> get() = entries.associateBy { it.id }
    val accountsById: Map<String, AccountEntity> get() = accounts.associateBy { it.id }
    val linesByEntryId: Map<String, List<JournalLineEntity>> get() = lines.groupBy { it.entryId }

    val summary: MonthlySummary
        get() = LedgerEngine.computeMonthlySummary(selectedMonth, accounts, categories, entries, lines)

    val balanceSheet: BalanceSheetReport
        get() = LedgerEngine.computeBalanceSheet(accounts, entries, lines, selectedMonth.atEndOfMonth().toString())

    val ratios: List<RatioItem>
        get() = LedgerEngine.computeRatios(summary, debts, schedules, settings)

    val findings: List<AuditFinding>
        get() = LedgerEngine.computeActionableFindings(currentJakartaDate(), accounts, entries, lines, recurringRules, ratios)

    val cashFlowMonth: CashFlowReport
        get() = LedgerEngine.computeCashFlowReport(listOf(selectedMonth), formatMonthFullId(selectedMonth), accounts, categories, entries, lines)

    val monthlyRows: List<MonthlyTableRow>
        get() = LedgerEngine.buildMonthlySavingsRows(snapshots)

    val latestTransactionMonth: YearMonth?
        get() = entries.maxOfOrNull { it.entryDate }?.let { runCatching { YearMonth.parse(it.take(7)) }.getOrNull() }

    val fxRateMap: Map<String, Double>
        get() = fxRates.associate { it.currency.uppercase() to it.rateToIdr }

    val holdings: List<LedgerEngine.PortfolioHoldingMetric>
        get() = assets.filter { !it.isDisposed && LedgerEngine.isInvestmentAsset(it.clazz) }.map { asset ->
            val fx = if (asset.costCurrency.equals("IDR", true)) 1.0 else (fxRateMap[asset.costCurrency.uppercase()] ?: asset.costFxRateToIdr)
            LedgerEngine.computePortfolioHolding(asset, prices, fx)
        }

    fun accountBalance(accountId: String): Long {
        val acc = accountsById[accountId] ?: return 0L
        return LedgerEngine.computeAccountBalance(acc, entriesById, lines)
    }

    fun debtRemaining(debt: DebtEntity): Long = accountBalance(debt.liabilityAccountId).coerceAtLeast(0L)
}

class MainViewModel(
    val repository: FinanceRepository,
    private val firestoreSync: FirestoreSyncRepository,
    val currentUserId: String,
    val userEmail: String
) : ViewModel() {
    private val aiService = AiFinanceService()

    private val _selectedMonth = MutableStateFlow(currentJakartaYearMonth())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.Analytics)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val backStack = mutableListOf<AppDestination>()

    private val _showQuickAdd = MutableStateFlow(false)
    val showQuickAdd: StateFlow<Boolean> = _showQuickAdd.asStateFlow()

    private val _quickAddPrefill = MutableStateFlow<QuickTransactionDraft?>(null)
    val quickAddPrefill: StateFlow<QuickTransactionDraft?> = _quickAddPrefill.asStateFlow()

    private val _showMenuSheet = MutableStateFlow(false)
    val showMenuSheet: StateFlow<Boolean> = _showMenuSheet.asStateFlow()

    private val _showAiSheet = MutableStateFlow(false)
    val showAiSheet: StateFlow<Boolean> = _showAiSheet.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _exportPreviewTitle = MutableStateFlow<String?>(null)
    val exportPreviewTitle: StateFlow<String?> = _exportPreviewTitle.asStateFlow()

    private val _exportPreviewContent = MutableStateFlow<String?>(null)
    val exportPreviewContent: StateFlow<String?> = _exportPreviewContent.asStateFlow()

    private val _isInitialized = MutableStateFlow(false)

    private val partA = combine(
        repository.accounts,
        repository.categories,
        repository.entries,
        repository.lines,
        repository.debts
    ) { a, c, e, l, d -> Quint(a, c, e, l, d) }

    private val partB = combine(
        repository.debtSchedules,
        repository.assets,
        repository.priceSnapshots,
        repository.goals,
        repository.recurringRules
    ) { s, a, p, g, r -> Quint(s, a, p, g, r) }

    private val partC = combine(
        repository.attachments,
        repository.netWorthSnapshots,
        repository.fxRates,
        repository.budgets,
        repository.categoryRules
    ) { att, nw, fx, bud, rul -> Quint(att, nw, fx, bud, rul) }

    private val partD = combine(
        repository.beneficiaryVault,
        repository.settings,
        repository.auditEvents,
        _selectedMonth,
        _isInitialized
    ) { v, set, aud, ym, init -> Quint(v ?: BeneficiaryVaultEntity(), set, aud, ym, init) }

    val dashboard: StateFlow<FinanceDashboardData> = combine(partA, partB, partC, partD) { a, b, c, d ->
        FinanceDashboardData(
            accounts = a.first,
            categories = a.second,
            entries = a.third,
            lines = a.fourth,
            debts = a.fifth,
            schedules = b.first,
            assets = b.second,
            prices = b.third,
            goals = b.fourth,
            recurringRules = b.fifth,
            attachments = c.first,
            snapshots = c.second,
            fxRates = c.third,
            budgets = c.fourth,
            rules = c.fifth,
            vault = d.first,
            settings = d.second,
            auditEvents = d.third,
            selectedMonth = d.fourth,
            isReady = d.fifth
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FinanceDashboardData())

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            _isInitialized.value = true
            syncNow(silent = true)
        }
        viewModelScope.launch {
            try {
                firestoreSync.observeTransactions(currentUserId).collect { remoteTxs ->
                    Log.d("MainViewModel", "Firestore snapshot synced: ${remoteTxs.size} tx")
                }
            } catch (e: CancellationException) {
                val fsError = generateSequence(e as Throwable) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null) throw e
                Log.w("MainViewModel", "Firestore observer error: ${fsError.message}")
            } catch (e: Exception) {
                Log.w("MainViewModel", "Firestore observer paused: ${e.message}")
            }
        }
    }

    private fun currentTimeLabel(): String =
        SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID")).format(Date())

    fun syncNow(silent: Boolean = false) {
        viewModelScope.launch {
            val currentSettings = dashboard.value.settings
            runCatching {
                repository.saveSettings(currentSettings.copy(syncLabel = "Menyinkronkan..."))
                firestoreSync.flushPendingOfflineWrites()
                val d = dashboard.value
                d.accounts.filter { it.accountType == AccountType.ASSET }.take(25).forEach { acc ->
                    val kind = if (acc.accountSubtype == AccountSubtype.INVESTMENT || acc.accountSubtype == AccountSubtype.FIXED) "INVESTASI" else "KAS"
                    firestoreSync.upsertAccount(acc.id, acc.name, kind, 0L)
                }
                d.goals.take(25).forEach { g ->
                    firestoreSync.upsertGoal(g.id, g.name, g.targetMinor, d.accountBalance(g.assetAccountId).coerceAtLeast(0L))
                }
                d.debts.take(25).forEach { debt ->
                    val monthlyDue = d.schedules
                        .firstOrNull { it.debtId == debt.id && it.paidEntryId == null }
                        ?.let { it.principalMinor + it.interestMinor }
                        ?: if (debt.tenorMonths > 0) debt.principalOriginalMinor / debt.tenorMonths else 0L
                    firestoreSync.upsertDebt(debt.id, debt.name, d.debtRemaining(debt), monthlyDue)
                }
                d.entries.take(50).forEach { entry ->
                    val lines = d.linesByEntryId[entry.id].orEmpty()
                    val dr = lines.firstOrNull { it.direction == "DR" }
                    val cr = lines.firstOrNull { it.direction == "CR" }
                    if (dr != null && cr != null) {
                        val drAcc = d.accountsById[dr.accountId]
                        val crAcc = d.accountsById[cr.accountId]
                        val txType = when {
                            crAcc?.accountType == AccountType.INCOME -> "INCOME"
                            drAcc?.accountType == AccountType.EXPENSE -> "EXPENSE"
                            else -> "TRANSFER"
                        }
                        val primaryAcc = if (txType == "INCOME") dr.accountId else cr.accountId
                        val toAcc = if (txType == "TRANSFER") dr.accountId else null
                        val cat = if (txType == "INCOME") (crAcc?.name ?: "Pemasukan") else if (txType == "EXPENSE") (drAcc?.name ?: "Pengeluaran") else "Transfer"
                        firestoreSync.upsertTransaction(
                            id = entry.id,
                            dateIso = entry.entryDate,
                            txType = txType,
                            amount = dr.amountIdrMinor,
                            category = cat,
                            note = entry.description,
                            accountId = primaryAcc,
                            toAccountId = toAcc
                        )
                    }
                }
                val flush = firestoreSync.flushPendingOfflineWrites()
                val label = if (flush.isSuccess) "Tersinkron ${currentTimeLabel()}" else "Offline • Tersimpan Lokal"
                repository.saveSettings(dashboard.value.settings.copy(syncLabel = label))
                if (!silent) _message.value = if (flush.isSuccess) "Sinkronisasi Firestore berhasil" else "Offline — data aman lokal & akan sinkron otomatis"
            }.onFailure {
                repository.saveSettings(dashboard.value.settings.copy(syncLabel = "Offline • Tersimpan Lokal"))
                if (!silent) _message.value = "Menyimpan lokal — akan sinkron ulang saat internet kembali"
            }
        }
    }

    fun onNetworkAvailable() {
        syncNow(silent = true)
    }

    fun navigateTo(dest: AppDestination) {
        if (_destination.value == dest) return
        if (dest.isPrimaryDock) {
            backStack.clear()
        } else {
            backStack.add(_destination.value)
        }
        _destination.value = dest
        _showMenuSheet.value = false
    }

    fun navigateBack() {
        _destination.value = if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) else AppDestination.Analytics
    }

    fun selectMonth(ym: YearMonth) { _selectedMonth.value = ym }

    fun openQuickAdd(prefill: QuickTransactionDraft? = null) {
        _quickAddPrefill.value = prefill
        _showQuickAdd.value = true
    }

    fun closeQuickAdd() {
        _showQuickAdd.value = false
        _quickAddPrefill.value = null
    }

    fun toggleMenuSheet(show: Boolean) { _showMenuSheet.value = show }
    fun closeAiSheet() { _showAiSheet.value = false }
    fun clearMessage() { _message.value = null }
    fun dismissExportPreview() { _exportPreviewTitle.value = null; _exportPreviewContent.value = null }

    fun toggleProMode() {
        val current = dashboard.value.settings
        viewModelScope.launch {
            repository.saveSettings(current.copy(isProMode = !current.isProMode))
            _message.value = if (!current.isProMode) "Mode Pro / Kekayaan diaktifkan" else "Kembali ke Mode Harian"
        }
    }

    fun lockApp() {
        if (dashboard.value.settings.isPinEnabled) _isLocked.value = true
        else _message.value = "Aktifkan Kunci PIN terlebih dahulu di Setelan."
    }

    fun unlockApp(pin: String): Boolean {
        val ok = FileCryptoHelper.hashPin(pin) == dashboard.value.settings.pinHash
        if (ok) _isLocked.value = false
        return ok
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            val hash = if (pin.isBlank()) "" else FileCryptoHelper.hashPin(pin)
            repository.saveSettings(dashboard.value.settings.copy(pinHash = hash, isPinEnabled = pin.isNotBlank()))
            _message.value = if (pin.isNotBlank()) "Kunci PIN aktif" else "Kunci PIN dinonaktifkan"
        }
    }

    fun postTransaction(
        dateIso: String,
        description: String,
        drAccountId: String,
        crAccountId: String,
        amountMinor: Long,
        goalId: String? = null,
        debtId: String? = null,
        importFingerprint: String? = null
    ) {
        viewModelScope.launch {
            val res = repository.postSimpleTransaction(dateIso, description, drAccountId, crAccountId, amountMinor, goalId = goalId, debtId = debtId, importFingerprint = importFingerprint)
            _message.value = if (res.isSuccess) "Transaksi tersimpan (jurnal seimbang)" else res.exceptionOrNull()?.message
            if (res.isSuccess) {
                val entryId = res.getOrNull()
                if (entryId != null) {
                    val d = dashboard.value
                    val drAcc = d.accountsById[drAccountId]
                    val crAcc = d.accountsById[crAccountId]
                    val txType = when {
                        crAcc?.accountType == AccountType.INCOME -> "INCOME"
                        drAcc?.accountType == AccountType.EXPENSE -> "EXPENSE"
                        else -> "TRANSFER"
                    }
                    val primaryAcc = if (txType == "INCOME") drAccountId else crAccountId
                    val toAcc = if (txType == "TRANSFER") drAccountId else null
                    val cat = if (txType == "INCOME") (crAcc?.name ?: "Pemasukan") else if (txType == "EXPENSE") (drAcc?.name ?: "Pengeluaran") else "Transfer"
                    firestoreSync.upsertTransaction(entryId, dateIso, txType, amountMinor, cat, description, primaryAcc, toAcc)
                }
                closeQuickAdd()
            }
        }
    }

    fun postNaturalLanguageBatch(drafts: List<QuickTransactionDraft>) {
        viewModelScope.launch {
            var count = 0
            drafts.forEach { d ->
                val (dr, cr) = if (d.isIncome || d.isTransfer) d.toAccountId to d.fromAccountId else d.toAccountId to d.fromAccountId
                val res = repository.postSimpleTransaction(currentIsoDate(), d.description, dr, cr, d.amountMinor)
                if (res.isSuccess) count++
            }
            _message.value = "$count transaksi berhasil dicatat dari input cepat"
            closeQuickAdd()
        }
    }

    fun reverseTransaction(entry: JournalEntryEntity, reason: String = "Koreksi pengguna") {
        val lines = dashboard.value.linesByEntryId[entry.id].orEmpty()
        viewModelScope.launch {
            val res = repository.reverseEntry(entry, lines, reason)
            _message.value = if (res.isSuccess) "Jurnal balik dibuat (riwayat audit aman)" else res.exceptionOrNull()?.message
        }
    }

    fun bulkReverse(entryIds: Set<String>) {
        viewModelScope.launch {
            var ok = 0
            entryIds.forEach { id ->
                val e = dashboard.value.entriesById[id] ?: return@forEach
                val l = dashboard.value.linesByEntryId[id].orEmpty()
                if (repository.reverseEntry(e, l, "Hapus massal aman").isSuccess) ok++
            }
            _message.value = "$ok transaksi dibatalkan via jurnal balik"
        }
    }

    fun executeFindingAction(finding: AuditFinding, isSecondary: Boolean = false) {
        val type = if (isSecondary) finding.secondaryActionType ?: finding.primaryActionType else finding.primaryActionType
        val data = dashboard.value
        when (type) {
            com.example.domain.FindingActionType.TOP_UP_ACCOUNT -> {
                val targetAcc = data.accountsById[finding.targetAccountId] ?: return
                val sourceBank = data.accounts.firstOrNull { it.accountSubtype == AccountSubtype.BANK } ?: return
                openQuickAdd(
                    QuickTransactionDraft(
                        description = "Top-Up ${targetAcc.name}",
                        amountMinor = finding.suggestedAmountMinor.coerceAtLeast(100_000L),
                        fromAccountId = sourceBank.id,
                        fromAccountName = sourceBank.name,
                        toAccountId = targetAcc.id,
                        toAccountName = targetAcc.name,
                        isIncome = false,
                        isTransfer = true
                    )
                )
            }
            com.example.domain.FindingActionType.CONVERT_TO_DEBT -> {
                val paylater = data.accounts.firstOrNull { it.accountSubtype == AccountSubtype.PAYLATER } ?: return
                val targetAcc = data.accountsById[finding.targetAccountId] ?: return
                postTransaction(currentIsoDate(), "Reklasifikasi saldo ${targetAcc.name} ke PayLater", targetAcc.id, paylater.id, finding.suggestedAmountMinor)
            }
            com.example.domain.FindingActionType.PAY_OBLIGATION -> {
                val rule = data.recurringRules.firstOrNull { it.id == finding.targetRuleId } ?: return
                viewModelScope.launch {
                    val res = repository.markRulePaidThisMonth(rule, _selectedMonth.value.toString())
                    _message.value = if (res.isSuccess) "Pembayaran ${rule.name} tercatat" else res.exceptionOrNull()?.message
                }
            }
            com.example.domain.FindingActionType.CREATE_REVERSAL -> {
                val entry = data.entriesById[finding.targetEntryId] ?: return
                reverseTransaction(entry, "Duplikat impor")
            }
            com.example.domain.FindingActionType.OPEN_RATIOS -> navigateTo(AppDestination.Ratios)
            com.example.domain.FindingActionType.LINK_DEBT -> navigateTo(AppDestination.BalanceSheet)
        }
    }

    fun addGoal(name: String, targetMinor: Long, dueDateIso: String, mode: GoalCompletionMode, isAuto: Boolean) {
        viewModelScope.launch {
            val accId = "acc_goal_${UUID.randomUUID().toString().take(8)}"
            val acc = AccountEntity(accId, code = "12${(10..99).random()}", name = "Target: $name", type = AccountType.ASSET.name, subtype = AccountSubtype.INVESTMENT.name, taxCodeSpt = "011")
            val goal = GoalEntity(UUID.randomUUID().toString(), accId, name, "Savings", targetMinor, dueDateIso, mode.name, isAutoDeposit = isAuto)
            repository.saveGoal(goal, acc)
            _message.value = "Target tabungan '$name' dibuat"
        }
    }

    fun realizeGoal(goal: GoalEntity) {
        val data = dashboard.value
        val saved = data.accountBalance(goal.assetAccountId)
        if (saved <= 0L) {
            _message.value = "Saldo target masih Rp0"
            return
        }
        val destAcc = if (goal.mode == GoalCompletionMode.CAPITALIZE_ASSET) {
            data.accounts.firstOrNull { it.accountSubtype == AccountSubtype.FIXED }
        } else {
            data.accounts.firstOrNull { it.accountType == AccountType.EXPENSE }
        } ?: return
        viewModelScope.launch {
            repository.realizeGoal(goal, saved, destAcc.id, goal.mode)
            _message.value = if (goal.mode == GoalCompletionMode.CAPITALIZE_ASSET) {
                "Target dikapitalisasi ke Aset Tetap (Kekayaan Bersih tetap)"
            } else {
                "Target direalisasikan sebagai konsumsi"
            }
        }
    }

    fun closeMonthlyBooks() {
        val d = dashboard.value
        viewModelScope.launch {
            repository.saveSnapshot(_selectedMonth.value, d.accounts, d.categories, d.entries, d.lines)
            _message.value = "Tutup buku ${formatMonthFullId(_selectedMonth.value)} berhasil disimpan"
        }
    }

    fun runDepreciationForCurrentMonth() {
        val d = dashboard.value
        viewModelScope.launch {
            repository.runMonthlyDepreciation(d.assets, _selectedMonth.value)
            _message.value = "Jurnal depresiasi non-kas bulan ini selesai diposting"
        }
    }

    fun addAccount(name: String, type: AccountType, subtype: AccountSubtype, includeLiquid: Boolean, allowNegative: Boolean) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        if (dashboard.value.accounts.any { it.name.equals(trimmed, ignoreCase = true) }) {
            _message.value = "Rekening '$trimmed' sudah ada (cek duplikat)."
            return
        }
        viewModelScope.launch {
            val codePrefix = when (type) {
                AccountType.ASSET -> "1"
                AccountType.LIABILITY -> "2"
                AccountType.EQUITY -> "3"
                AccountType.INCOME -> "4"
                AccountType.EXPENSE -> "5"
            }
            val acc = AccountEntity(
                id = "acc_${UUID.randomUUID().toString().take(8)}",
                code = "$codePrefix${(100..999).random()}",
                name = trimmed,
                type = type.name,
                subtype = subtype.name,
                allowNegative = allowNegative,
                includeInLiquidNw = includeLiquid
            )
            repository.saveAccount(acc)
            _message.value = "Akun '$trimmed' ditambahkan"
        }
    }

    fun toggleAccountLiquid(acc: AccountEntity) {
        viewModelScope.launch {
            repository.saveAccount(acc.copy(includeInLiquidNw = !acc.includeInLiquidNw))
        }
    }

    fun addRecurringRule(rule: RecurringRuleEntity) {
        viewModelScope.launch {
            repository.saveRecurringRule(rule)
            _message.value = "Aturan berulang '${rule.name}' disimpan"
        }
    }

    fun togglePauseRule(rule: RecurringRuleEntity) {
        viewModelScope.launch { repository.saveRecurringRule(rule.copy(isPaused = !rule.isPaused)) }
    }

    fun deleteRule(id: String) {
        viewModelScope.launch { repository.deleteRecurringRule(id) }
    }

    fun saveEncryptedAttachment(title: String, fileName: String, mime: String, docType: String, expiryDate: String?, bytes: ByteArray) {
        viewModelScope.launch {
            runCatching {
                repository.saveEncryptedAttachment(title, fileName, mime, docType, currentIsoDate(), expiryDate, null, bytes)
            }.onSuccess {
                _message.value = "Lampiran dienkripsi AES-GCM dan disimpan lokal"
            }.onFailure {
                _message.value = "Gagal menyimpan lampiran: ${it.localizedMessage}"
            }
        }
    }

    fun deleteAttachment(id: String) {
        viewModelScope.launch { repository.deleteAttachment(id) }
    }

    fun saveVault(vault: BeneficiaryVaultEntity) {
        viewModelScope.launch {
            repository.saveBeneficiaryVault(vault)
            _message.value = "Brankas Ahli Waris diperbarui"
        }
    }

    fun checkInVault() {
        val current = dashboard.value.vault
        saveVault(current.copy(lastCheckInDate = currentIsoDate()))
    }

    fun saveSettings(updated: AppSettingsEntity) {
        viewModelScope.launch {
            repository.saveSettings(updated)
            _message.value = "Pengaturan tersimpan"
        }
    }

    fun addCategoryRule(pattern: String, targetAccountId: String, targetLabel: String) {
        viewModelScope.launch {
            repository.saveCategoryRule(CategoryRuleEntity(UUID.randomUUID().toString(), pattern, targetAccountId, targetLabel))
            _message.value = "Aturan regex ditambahkan"
        }
    }

    fun deleteCategoryRule(id: String) {
        viewModelScope.launch { repository.deleteCategoryRule(id) }
    }

    fun loadDemoData() {
        viewModelScope.launch {
            repository.loadDemoData()
            _selectedMonth.value = currentJakartaYearMonth()
            _message.value = "Data demo 6 bulan berhasil dimuat"
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllData()
            _message.value = "Semua data demo berhasil dihapus"
        }
    }

    fun exportBackupJson() {
        val d = dashboard.value
        _exportPreviewTitle.value = "Backup JSON (schema_version: 1)"
        _exportPreviewContent.value = repository.buildBackupJson(d.accounts, d.entries, d.lines, d.goals, d.debts)
    }

    fun exportBeancount() {
        val d = dashboard.value
        _exportPreviewTitle.value = "Ekspor Teks Polos (.beancount)"
        _exportPreviewContent.value = ProFinanceEngine.exportToBeancount(d.accounts, d.entries, d.lines)
    }

    fun exportCsv() {
        val d = dashboard.value
        _exportPreviewTitle.value = "Ekspor CSV UTF-8"
        _exportPreviewContent.value = repository.buildCashFlowCsv(d.entries, d.lines, d.accounts)
    }

    fun runDeepAiAnalysis() {
        val d = dashboard.value
        val s = d.summary
        val ratiosSummary = d.ratios.joinToString("; ") { "${it.title}: ${it.valueText} (${it.status.label})" }
        val prompt = """
            Analisis kondisi keuangan pribadi saya untuk bulan ${formatMonthFullId(d.selectedMonth)}:
            - Pemasukan Total: ${formatRupiah(s.totalIncomeMinor)} (Aktif: ${formatRupiah(s.activeIncomeMinor)}, Pasif: ${formatRupiah(s.passiveIncomeMinor)})
            - Pengeluaran Total: ${formatRupiah(s.totalExpenseMinor)} (Tetap: ${formatRupiah(s.fixedExpenseMinor)}, Variabel: ${formatRupiah(s.varExpenseMinor)}, Diskresioner: ${formatRupiah(s.discretionaryExpenseMinor)})
            - Kekayaan Bersih Likuid: ${formatRupiah(s.liquidNetWorthMinor)}
            - Total Kekayaan Bersih: ${formatRupiah(s.totalNetWorthMinor)}
            - Utang Total: ${formatRupiah(s.totalLiabilitiesMinor)}
            - Rasio: $ratiosSummary
            Berikan 3 temuan utama dan 3 langkah aksi prioritas yang konkret untuk 30 hari ke depan.
        """.trimIndent()
        launchAiStream("Analisis AI Mendalam", prompt)
    }

    fun runPortfolioAiAnalysis() {
        val d = dashboard.value
        val total = d.holdings.sumOf { it.marketValueIdrMinor }.coerceAtLeast(1L)
        val lines = d.holdings.joinToString("\n") { h ->
            val pct = (h.marketValueIdrMinor.toDouble() / total) * 100.0
            "- ${h.asset.name} (${h.asset.assetClass}): ${formatRupiah(h.marketValueIdrMinor)} (${formatPercentId(pct)}), P/L: ${formatPercentId(h.unrealizedPct)}, FX: ${formatRupiah(h.fxGainLossIdrMinor)}"
        }
        val prompt = """
            Tinjau diversifikasi portofolio investasi saya saat ini:
            Total Portofolio: ${formatRupiah(total)}
            $lines
            Berikan evaluasi risiko konsentrasi, pajak instrumen Indonesia (SBN/RDPU/Saham/Kripto), dan saran rebalancing praktis.
        """.trimIndent()
        launchAiStream("Analisis Diversifikasi AI", prompt)
    }

    fun launchAiCategorizePreview(sampleLines: List<String>) {
        val safe = sampleLines.joinToString("\n") { "- $it" }
        val cats = dashboard.value.accounts.filter { it.accountType == AccountType.EXPENSE || it.accountType == AccountType.INCOME }.joinToString(", ") { it.name }
        val prompt = "Klasifikasikan baris mutasi bank berikut ke salah satu kategori ($cats). Berikan daftar singkat saja:\n$safe"
        launchAiStream("Kategorisasi Mutasi AI (PII Disamarkan)", prompt)
    }

    private fun launchAiStream(title: String, prompt: String) {
        _showAiSheet.value = true
        _aiState.value = AiUiState.Loading
        viewModelScope.launch {
            try {
                val result = aiService.streamFinancialInsight(prompt) { partial ->
                    _aiState.value = AiUiState.Streaming(title, partial)
                }
                _aiState.value = if (result.isNotBlank()) AiUiState.Success(title, result)
                else AiUiState.Error(title, "Model mengembalikan respons kosong.")
            } catch (e: TimeoutCancellationException) {
                Log.e("MainViewModel", "AI timeout", e)
                _aiState.value = AiUiState.Error(title, "Permintaan analisis melebihi batas waktu. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "AI failure", e)
                _aiState.value = AiUiState.Error(title, e.localizedMessage ?: "Gagal menghubungi layanan AI.")
            }
        }
    }

    private data class Quint<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
}
