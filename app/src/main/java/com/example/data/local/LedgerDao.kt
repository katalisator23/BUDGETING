package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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
import com.example.data.model.FxRateEntity
import com.example.data.model.GoalEntity
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalLineEntity
import com.example.data.model.NetWorthSnapshotEntity
import com.example.data.model.PriceSnapshotEntity
import com.example.data.model.RecurringRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {
    @Query("SELECT * FROM accounts ORDER BY code ASC")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY entryDate DESC, createdAt DESC")
    fun observeEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_lines")
    fun observeLines(): Flow<List<JournalLineEntity>>

    @Query("SELECT * FROM debts ORDER BY kind ASC, name ASC")
    fun observeDebts(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debt_schedules ORDER BY dueDate ASC")
    fun observeDebtSchedules(): Flow<List<DebtScheduleEntity>>

    @Query("SELECT * FROM assets ORDER BY assetClass ASC, name ASC")
    fun observeAssets(): Flow<List<AssetEntity>>

    @Query("SELECT * FROM price_snapshots ORDER BY asOfDate DESC")
    fun observePriceSnapshots(): Flow<List<PriceSnapshotEntity>>

    @Query("SELECT * FROM goals ORDER BY status ASC, dueDate ASC")
    fun observeGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM recurring_rules ORDER BY dayOfMonth ASC")
    fun observeRecurringRules(): Flow<List<RecurringRuleEntity>>

    @Query("SELECT * FROM attachments ORDER BY docDate DESC")
    fun observeAttachments(): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM net_worth_snapshots ORDER BY periodMonth ASC")
    fun observeNetWorthSnapshots(): Flow<List<NetWorthSnapshotEntity>>

    @Query("SELECT * FROM fx_rates ORDER BY asOfDate DESC")
    fun observeFxRates(): Flow<List<FxRateEntity>>

    @Query("SELECT * FROM budget_allocations")
    fun observeBudgetAllocations(): Flow<List<BudgetAllocationEntity>>

    @Query("SELECT * FROM category_rules")
    fun observeCategoryRules(): Flow<List<CategoryRuleEntity>>

    @Query("SELECT * FROM beneficiary_vault WHERE id = 'primary' LIMIT 1")
    fun observeBeneficiaryVault(): Flow<BeneficiaryVaultEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 'default' LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM audit_events ORDER BY timestamp DESC LIMIT 100")
    fun observeAuditEvents(): Flow<List<AuditEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccounts(items: List<AccountEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(item: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(item: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(item: JournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(items: List<JournalEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLines(items: List<JournalLineEntity>)

    @Query("UPDATE journal_entries SET status = :status WHERE id = :entryId")
    suspend fun updateEntryStatus(entryId: String, status: String)

    @Transaction
    suspend fun postJournalTransaction(entry: JournalEntryEntity, lines: List<JournalLineEntity>) {
        upsertEntry(entry)
        upsertLines(lines)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDebts(items: List<DebtEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDebt(item: DebtEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDebtSchedules(items: List<DebtScheduleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssets(items: List<AssetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAsset(item: AssetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPriceSnapshots(items: List<PriceSnapshotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPriceSnapshot(item: PriceSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoals(items: List<GoalEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(item: GoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringRules(items: List<RecurringRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringRule(item: RecurringRuleEntity)

    @Query("DELETE FROM recurring_rules WHERE id = :id")
    suspend fun deleteRecurringRule(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttachment(item: AttachmentEntity)

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun deleteAttachment(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNetWorthSnapshot(item: NetWorthSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNetWorthSnapshots(items: List<NetWorthSnapshotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFxRates(items: List<FxRateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudgetAllocations(items: List<BudgetAllocationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategoryRules(items: List<CategoryRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategoryRule(item: CategoryRuleEntity)

    @Query("DELETE FROM category_rules WHERE id = :id")
    suspend fun deleteCategoryRule(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBeneficiaryVault(item: BeneficiaryVaultEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(item: AppSettingsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditEvent(item: AuditEventEntity)

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun countAccounts(): Int

    @Query("DELETE FROM journal_lines")
    suspend fun clearLines()

    @Query("DELETE FROM journal_entries")
    suspend fun clearEntries()

    @Query("DELETE FROM debt_schedules")
    suspend fun clearDebtSchedules()

    @Query("DELETE FROM debts")
    suspend fun clearDebts()

    @Query("DELETE FROM price_snapshots")
    suspend fun clearPriceSnapshots()

    @Query("DELETE FROM assets")
    suspend fun clearAssets()

    @Query("DELETE FROM goals")
    suspend fun clearGoals()

    @Query("DELETE FROM recurring_rules")
    suspend fun clearRecurringRules()

    @Query("DELETE FROM attachments")
    suspend fun clearAttachments()

    @Query("DELETE FROM net_worth_snapshots")
    suspend fun clearNetWorthSnapshots()

    @Query("DELETE FROM fx_rates")
    suspend fun clearFxRates()

    @Query("DELETE FROM budget_allocations")
    suspend fun clearBudgetAllocations()

    @Query("DELETE FROM category_rules")
    suspend fun clearCategoryRules()

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    @Query("DELETE FROM accounts")
    suspend fun clearAccounts()

    @Query("DELETE FROM audit_events")
    suspend fun clearAuditEvents()

    @Transaction
    suspend fun wipeAllData() {
        clearLines()
        clearEntries()
        clearDebtSchedules()
        clearDebts()
        clearPriceSnapshots()
        clearAssets()
        clearGoals()
        clearRecurringRules()
        clearAttachments()
        clearNetWorthSnapshots()
        clearFxRates()
        clearBudgetAllocations()
        clearCategoryRules()
        clearCategories()
        clearAccounts()
        clearAuditEvents()
    }
}
