package com.example.data.repository

import android.content.Context
import com.example.core.currentIsoDate
import com.example.core.currentJakartaYearMonth
import com.example.data.local.AppDatabase
import com.example.data.local.DemoDataSeeder
import com.example.data.local.FileCryptoHelper
import com.example.data.model.AccountEntity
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
import com.example.data.model.GoalCompletionMode
import com.example.data.model.GoalEntity
import com.example.data.model.GoalStatus
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalLineEntity
import com.example.data.model.JournalSource
import com.example.data.model.JournalStatus
import com.example.data.model.LineDirection
import com.example.data.model.NetWorthSnapshotEntity
import com.example.data.model.PriceSnapshotEntity
import com.example.data.model.RecurringRuleEntity
import com.example.domain.LedgerEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.YearMonth
import java.util.UUID

/**
 * storageAdapter interface implemented by Room (offline-first local default).
 * Ready to be swapped or extended with Supabase PostgreSQL sync.
 */
interface LedgerStorageAdapter {
    val accounts: Flow<List<AccountEntity>>
    val categories: Flow<List<CategoryEntity>>
    val entries: Flow<List<JournalEntryEntity>>
    val lines: Flow<List<JournalLineEntity>>
    val debts: Flow<List<DebtEntity>>
    val debtSchedules: Flow<List<DebtScheduleEntity>>
    val assets: Flow<List<AssetEntity>>
    val priceSnapshots: Flow<List<PriceSnapshotEntity>>
    val goals: Flow<List<GoalEntity>>
    val recurringRules: Flow<List<RecurringRuleEntity>>
    val attachments: Flow<List<AttachmentEntity>>
    val netWorthSnapshots: Flow<List<NetWorthSnapshotEntity>>
    val fxRates: Flow<List<com.example.data.model.FxRateEntity>>
    val budgets: Flow<List<BudgetAllocationEntity>>
    val categoryRules: Flow<List<CategoryRuleEntity>>
    val beneficiaryVault: Flow<BeneficiaryVaultEntity?>
    val settings: Flow<AppSettingsEntity>
    val auditEvents: Flow<List<AuditEventEntity>>
}

class FinanceRepository(private val context: Context) : LedgerStorageAdapter {
    private val dao = AppDatabase.getInstance(context).ledgerDao()

    override val accounts = dao.observeAccounts()
    override val categories = dao.observeCategories()
    override val entries = dao.observeEntries()
    override val lines = dao.observeLines()
    override val debts = dao.observeDebts()
    override val debtSchedules = dao.observeDebtSchedules()
    override val assets = dao.observeAssets()
    override val priceSnapshots = dao.observePriceSnapshots()
    override val goals = dao.observeGoals()
    override val recurringRules = dao.observeRecurringRules()
    override val attachments = dao.observeAttachments()
    override val netWorthSnapshots = dao.observeNetWorthSnapshots()
    override val fxRates = dao.observeFxRates()
    override val budgets = dao.observeBudgetAllocations()
    override val categoryRules = dao.observeCategoryRules()
    override val beneficiaryVault = dao.observeBeneficiaryVault()
    override val settings = dao.observeSettings().map { it ?: AppSettingsEntity() }
    override val auditEvents = dao.observeAuditEvents()

    suspend fun ensureInitialized() {
        if (dao.countAccounts() == 0) {
            loadDemoData()
        }
    }

    suspend fun loadDemoData() {
        val bundle = DemoDataSeeder.buildRealisticDemoBundle()
        dao.wipeAllData()
        dao.upsertAccounts(bundle.accounts)
        dao.upsertCategories(bundle.categories)
        dao.upsertEntries(bundle.entries)
        dao.upsertLines(bundle.lines)
        dao.upsertDebts(bundle.debts)
        dao.upsertDebtSchedules(bundle.schedules)
        dao.upsertAssets(bundle.assets)
        dao.upsertPriceSnapshots(bundle.prices)
        dao.upsertGoals(bundle.goals)
        dao.upsertRecurringRules(bundle.recurringRules)
        dao.upsertNetWorthSnapshots(bundle.snapshots)
        dao.upsertFxRates(bundle.fxRates)
        dao.upsertBudgetAllocations(bundle.budgets)
        dao.upsertCategoryRules(bundle.rules)
        dao.upsertBeneficiaryVault(bundle.vault)
        dao.upsertSettings(bundle.settings)
        dao.insertAuditEvent(
            AuditEventEntity(UUID.randomUUID().toString(), action = "SEED_DEMO", summary = "Memuat data demo 6 bulan terakhir")
        )
    }

    suspend fun resetAllData() {
        dao.wipeAllData()
        val (baseAcc, baseCat) = DemoDataSeeder.buildMinimalBaseAccounts()
        dao.upsertAccounts(baseAcc)
        dao.upsertCategories(baseCat)
        dao.upsertSettings(AppSettingsEntity(isDemoDataLoaded = false, syncLabel = "Lokal"))
        dao.insertAuditEvent(
            AuditEventEntity(UUID.randomUUID().toString(), action = "RESET_DATA", summary = "Seluruh data transaksi dihapus bersih")
        )
    }

    suspend fun postSimpleTransaction(
        dateIso: String,
        description: String,
        drAccountId: String,
        crAccountId: String,
        amountMinor: Long,
        source: JournalSource = JournalSource.MANUAL,
        goalId: String? = null,
        debtId: String? = null,
        assetId: String? = null,
        importFingerprint: String? = null
    ): Result<String> {
        val entryId = UUID.randomUUID().toString()
        val entry = JournalEntryEntity(
            id = entryId,
            entryDate = dateIso,
            description = description.trim().ifBlank { "Transaksi" },
            source = source.name,
            status = JournalStatus.POSTED.name,
            importFingerprint = importFingerprint
        )
        val lines = listOf(
            JournalLineEntity(
                id = UUID.randomUUID().toString(),
                entryId = entryId,
                accountId = drAccountId,
                direction = LineDirection.DR.name,
                amountMinor = amountMinor,
                amountIdrMinor = amountMinor,
                goalId = goalId,
                debtId = debtId,
                assetId = assetId
            ),
            JournalLineEntity(
                id = UUID.randomUUID().toString(),
                entryId = entryId,
                accountId = crAccountId,
                direction = LineDirection.CR.name,
                amountMinor = amountMinor,
                amountIdrMinor = amountMinor,
                goalId = goalId,
                debtId = debtId,
                assetId = assetId
            )
        )
        val check = LedgerEngine.validateBalanced(lines)
        if (check.isFailure) return Result.failure(check.exceptionOrNull()!!)
        dao.postJournalTransaction(entry, lines)
        dao.insertAuditEvent(AuditEventEntity(UUID.randomUUID().toString(), action = "POST_TX", summary = entry.description))
        return Result.success(entryId)
    }

    suspend fun postSplitDebtPayment(
        dateIso: String,
        description: String,
        liabilityAccountId: String,
        interestExpenseAccountId: String,
        cashAccountId: String,
        principalMinor: Long,
        interestMinor: Long,
        adminFeeMinor: Long,
        debtId: String
    ): Result<String> {
        val total = principalMinor + interestMinor + adminFeeMinor
        val entryId = UUID.randomUUID().toString()
        val entry = JournalEntryEntity(
            id = entryId,
            entryDate = dateIso,
            description = description,
            source = JournalSource.MANUAL.name,
            status = JournalStatus.POSTED.name
        )
        val lines = buildList {
            if (principalMinor > 0L) add(JournalLineEntity(UUID.randomUUID().toString(), entryId, liabilityAccountId, LineDirection.DR.name, principalMinor, amountIdrMinor = principalMinor, debtId = debtId))
            if (interestMinor + adminFeeMinor > 0L) add(JournalLineEntity(UUID.randomUUID().toString(), entryId, interestExpenseAccountId, LineDirection.DR.name, interestMinor + adminFeeMinor, amountIdrMinor = interestMinor + adminFeeMinor, debtId = debtId))
            add(JournalLineEntity(UUID.randomUUID().toString(), entryId, cashAccountId, LineDirection.CR.name, total, amountIdrMinor = total, debtId = debtId))
        }
        val check = LedgerEngine.validateBalanced(lines)
        if (check.isFailure) return Result.failure(check.exceptionOrNull()!!)
        dao.postJournalTransaction(entry, lines)
        return Result.success(entryId)
    }

    suspend fun reverseEntry(
        original: JournalEntryEntity,
        originalLines: List<JournalLineEntity>,
        reason: String
    ): Result<String> {
        if (original.journalStatus == JournalStatus.VOIDED) {
            return Result.failure(IllegalStateException("Transaksi sudah dibatalkan sebelumnya."))
        }
        val pair = LedgerEngine.createReversingEntry(original, originalLines, currentIsoDate(), reason)
        dao.updateEntryStatus(original.id, JournalStatus.VOIDED.name)
        dao.postJournalTransaction(pair.entry, pair.lines)
        dao.insertAuditEvent(
            AuditEventEntity(UUID.randomUUID().toString(), action = "REVERSE_TX", summary = "Jurnal balik: ${original.description}")
        )
        return Result.success(pair.entry.id)
    }

    suspend fun saveAccount(account: AccountEntity) = dao.upsertAccount(account)

    suspend fun saveCategory(category: CategoryEntity) = dao.upsertCategory(category)

    suspend fun saveGoal(goal: GoalEntity, linkedAccount: AccountEntity? = null) {
        if (linkedAccount != null) dao.upsertAccount(linkedAccount)
        dao.upsertGoal(goal)
    }

    suspend fun realizeGoal(
        goal: GoalEntity,
        savedMinor: Long,
        destinationAccountId: String,
        mode: GoalCompletionMode
    ) {
        val pair = LedgerEngine.createGoalRealizationEntry(goal, savedMinor, destinationAccountId, mode, currentIsoDate())
        dao.postJournalTransaction(pair.entry, pair.lines)
        dao.upsertGoal(goal.copy(status = GoalStatus.REALIZED.name, realizedEntryId = pair.entry.id))
    }

    suspend fun fundGoalFromDebt(goal: GoalEntity, liabilityAccountId: String, debtId: String, amountMinor: Long) {
        val pair = LedgerEngine.createDebtFundedGoalEntry(goal, liabilityAccountId, debtId, amountMinor, currentIsoDate(), "Setoran Target ${goal.name} (Dibiayai Utang)")
        dao.postJournalTransaction(pair.entry, pair.lines)
    }

    suspend fun saveAsset(asset: AssetEntity, priceSnapshot: PriceSnapshotEntity? = null) {
        dao.upsertAsset(asset)
        if (priceSnapshot != null) dao.upsertPriceSnapshot(priceSnapshot)
    }

    suspend fun savePriceSnapshot(snapshot: PriceSnapshotEntity) = dao.upsertPriceSnapshot(snapshot)

    suspend fun saveDebt(debt: DebtEntity, schedules: List<DebtScheduleEntity> = emptyList()) {
        dao.upsertDebt(debt)
        if (schedules.isNotEmpty()) dao.upsertDebtSchedules(schedules)
    }

    suspend fun saveRecurringRule(rule: RecurringRuleEntity) = dao.upsertRecurringRule(rule)

    suspend fun deleteRecurringRule(id: String) = dao.deleteRecurringRule(id)

    suspend fun markRulePaidThisMonth(rule: RecurringRuleEntity, periodMonth: String): Result<String> {
        val res = postSimpleTransaction(
            dateIso = currentIsoDate(),
            description = rule.name,
            drAccountId = rule.toAccountId,
            crAccountId = rule.fromAccountId,
            amountMinor = rule.amountMinor,
            source = JournalSource.RECURRING,
            goalId = rule.goalId,
            debtId = rule.debtId
        )
        if (res.isSuccess) {
            dao.upsertRecurringRule(rule.copy(lastGeneratedMonth = periodMonth))
        }
        return res
    }

    suspend fun saveEncryptedAttachment(
        title: String,
        fileName: String,
        mime: String,
        docType: String,
        docDate: String,
        expiryDate: String?,
        linkedEntryId: String?,
        plainBytes: ByteArray
    ) {
        val id = UUID.randomUUID().toString()
        val enc = FileCryptoHelper.encryptAndSaveAttachment(context, id, plainBytes)
        dao.upsertAttachment(
            AttachmentEntity(
                id = id,
                title = title,
                fileName = fileName,
                objectKey = "vault/$id.enc",
                sha256 = enc.sha256Hex,
                mime = mime,
                sizeBytes = enc.sizeBytes,
                encryptionIv = enc.ivBase64,
                docType = docType,
                docDate = docDate,
                expiryDate = expiryDate,
                linkedEntryId = linkedEntryId,
                localEncryptedPath = enc.filePath
            )
        )
    }

    suspend fun deleteAttachment(id: String) = dao.deleteAttachment(id)

    suspend fun saveSnapshot(month: YearMonth, accounts: List<AccountEntity>, categories: List<CategoryEntity>, entries: List<JournalEntryEntity>, lines: List<JournalLineEntity>) {
        val s = LedgerEngine.computeMonthlySummary(month, accounts, categories, entries, lines)
        dao.upsertNetWorthSnapshot(
            NetWorthSnapshotEntity(
                periodMonth = month.toString(),
                closedAt = System.currentTimeMillis(),
                totalAssetsMinor = s.totalAssetsMinor,
                totalLiabilitiesMinor = s.totalLiabilitiesMinor,
                liquidNetWorthMinor = s.liquidNetWorthMinor,
                totalNetWorthMinor = s.totalNetWorthMinor,
                savingsTotalMinor = s.totalSavingsPortfolioMinor,
                incomeMinor = s.totalIncomeMinor,
                expenseMinor = s.totalExpenseMinor,
                savingsDepositMinor = s.savingsDepositMinor,
                savingsWithdrawMinor = s.savingsWithdrawMinor,
                nonDebtSavingsMinor = s.nonDebtSavingsMinor
            )
        )
        dao.insertAuditEvent(AuditEventEntity(UUID.randomUUID().toString(), action = "CLOSE_BOOKS", summary = "Tutup buku periode ${month}"))
    }

    suspend fun saveBudgetAllocations(items: List<BudgetAllocationEntity>) = dao.upsertBudgetAllocations(items)

    suspend fun saveCategoryRule(rule: CategoryRuleEntity) = dao.upsertCategoryRule(rule)

    suspend fun deleteCategoryRule(id: String) = dao.deleteCategoryRule(id)

    suspend fun saveBeneficiaryVault(vault: BeneficiaryVaultEntity) = dao.upsertBeneficiaryVault(vault)

    suspend fun saveSettings(settings: AppSettingsEntity) = dao.upsertSettings(settings)

    suspend fun runMonthlyDepreciation(assets: List<AssetEntity>, month: YearMonth) {
        for (asset in assets.filter { !it.isDisposed }) {
            val depr = LedgerEngine.computeMonthlyDepreciation(asset, month)
            if (depr > 0L) {
                postSimpleTransaction(
                    dateIso = month.atEndOfMonth().toString(),
                    description = "Depresiasi ${asset.name} ($month)",
                    drAccountId = "acc_exp_depr",
                    crAccountId = "acc_fix_acc_depr",
                    amountMinor = depr,
                    source = JournalSource.DEPRECIATION,
                    assetId = asset.id
                )
            }
        }
    }

    fun buildBackupJson(
        accounts: List<AccountEntity>,
        entries: List<JournalEntryEntity>,
        lines: List<JournalLineEntity>,
        goals: List<GoalEntity>,
        debts: List<DebtEntity>
    ): String {
        val root = JSONObject()
        root.put("schema_version", 1)
        root.put("exported_at", currentIsoDate())
        root.put("app", "NeracaKu")
        root.put("accounts_count", accounts.size)
        root.put("entries_count", entries.size)
        val entriesArr = JSONArray()
        entries.forEach { e ->
            entriesArr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("entry_date", e.entryDate)
                    .put("description", e.description)
                    .put("source", e.source)
                    .put("status", e.status)
            )
        }
        root.put("journal_entries", entriesArr)
        root.put("journal_lines_count", lines.size)
        root.put("goals_count", goals.size)
        root.put("debts_count", debts.size)
        return root.toString(2)
    }

    fun buildCashFlowCsv(
        entries: List<JournalEntryEntity>,
        lines: List<JournalLineEntity>,
        accounts: List<AccountEntity>
    ): String {
        val accMap = accounts.associateBy { it.id }
        val lineMap = lines.groupBy { it.entryId }
        val sb = StringBuilder()
        sb.appendLine("Tanggal,Deskripsi,Sumber,Status,Akun,Arah,Nominal_IDR")
        for (e in entries.sortedByDescending { it.entryDate }) {
            lineMap[e.id].orEmpty().forEach { l ->
                val accName = accMap[l.accountId]?.name ?: l.accountId
                sb.appendLine("${e.entryDate},\"${e.description.replace("\"", "\"\"")}\",${e.source},${e.status},\"$accName\",${l.direction},${l.amountIdrMinor}")
            }
        }
        return sb.toString()
    }
}
