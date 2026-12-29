package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AccountType { ASSET, LIABILITY, EQUITY, INCOME, EXPENSE }

enum class AccountSubtype {
    CASH, BANK, EWALLET, PAYLATER, INVESTMENT, FIXED, CONTRA_ASSET, RECEIVABLE, LOAN, OTHER
}

enum class CashflowGroup { ACTIVE_INC, PASSIVE_INC, FIXED_EXP, VAR_EXP, DISCRETIONARY }

enum class JournalSource { MANUAL, RECURRING, IMPORT, AI, DEPRECIATION, REVERSAL }

enum class JournalStatus { POSTED, VOIDED }

enum class LineDirection { DR, CR }

enum class DebtKind { SHORT, LONG, KPR, PAYLATER }

enum class AssetClass {
    RDPU, SBN, STOCK, CRYPTO, DEPOSIT, GOLD, INSURANCE_CSV, JHT_DPLK, VEHICLE, GADGET, PROPERTY, OTHER
}

enum class DeprMethod { NONE, STRAIGHT_LINE, DECLINING_BALANCE }

enum class GoalCompletionMode { CONSUMPTION, CAPITALIZE_ASSET }

enum class GoalStatus { ACTIVE, REALIZED }

enum class RuleKind { CASHFLOW, ANNUAL_SINKING, TAX, PREMI }

enum class DocType { RECEIPT, POLICY, STNK, BUKTI_POTONG, INVOICE, ESTATE }

enum class ProfileStatus { LAJANG, MENIKAH, BERKELUARGA }

enum class BudgetPreset { P50_30_20, P40_30_20_10, CUSTOM }

enum class ZakatMode { PROFESI, MAAL }

enum class ZakatBasis { BRUTO, NETTO }

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val userId: String = "local",
    val code: String,
    val name: String,
    val type: String, // AccountType.name
    val subtype: String, // AccountSubtype.name
    val currency: String = "IDR",
    val allowNegative: Boolean = false,
    val includeInLiquidNw: Boolean = true,
    val isActive: Boolean = true,
    val taxCodeSpt: String = ""
) {
    val accountType: AccountType get() = AccountType.valueOf(type)
    val accountSubtype: AccountSubtype get() = AccountSubtype.valueOf(subtype)
}

@Entity(
    tableName = "categories",
    indices = [Index(value = ["accountId"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val name: String,
    val cashflowGroup: String, // CashflowGroup.name
    val iconName: String = "Category"
) {
    val group: CashflowGroup get() = CashflowGroup.valueOf(cashflowGroup)
}

@Entity(
    tableName = "journal_entries",
    indices = [Index(value = ["entryDate"]), Index(value = ["importFingerprint"])]
)
data class JournalEntryEntity(
    @PrimaryKey val id: String, // UUID idempotency key
    val entryDate: String, // ISO YYYY-MM-DD
    val description: String,
    val source: String = JournalSource.MANUAL.name,
    val status: String = JournalStatus.POSTED.name,
    val reversesEntryId: String? = null,
    val importFingerprint: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val journalSource: JournalSource get() = JournalSource.valueOf(source)
    val journalStatus: JournalStatus get() = JournalStatus.valueOf(status)
}

@Entity(
    tableName = "journal_lines",
    indices = [Index(value = ["entryId"]), Index(value = ["accountId"])]
)
data class JournalLineEntity(
    @PrimaryKey val id: String,
    val entryId: String,
    val accountId: String,
    val direction: String, // LineDirection.name
    val amountMinor: Long,
    val currency: String = "IDR",
    val fxRateToIdr: Double = 1.0,
    val amountIdrMinor: Long,
    val goalId: String? = null,
    val debtId: String? = null,
    val assetId: String? = null
) {
    val lineDirection: LineDirection get() = LineDirection.valueOf(direction)
}

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey val id: String,
    val liabilityAccountId: String,
    val name: String,
    val principalOriginalMinor: Long,
    val annualRateBps: Int, // e.g., 850 = 8.50%
    val tenorMonths: Int,
    val dueDay: Int, // 1..28
    val kind: String, // DebtKind.name
    val startDate: String,
    val monthlyAdminFeeMinor: Long = 0L,
    val isFloating: Boolean = false
) {
    val debtKind: DebtKind get() = DebtKind.valueOf(kind)
}

@Entity(
    tableName = "debt_schedules",
    indices = [Index(value = ["debtId"])]
)
data class DebtScheduleEntity(
    @PrimaryKey val id: String,
    val debtId: String,
    val monthIndex: Int,
    val dueDate: String,
    val principalMinor: Long,
    val interestMinor: Long,
    val adminFeeMinor: Long = 0L,
    val paidEntryId: String? = null
)

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey val id: String,
    val assetAccountId: String,
    val name: String,
    val assetClass: String, // AssetClass.name
    val unitsScale: Int = 0,
    val unitsMinor: Long = 1L,
    val costBasisMinor: Long,
    val costCurrency: String = "IDR",
    val costFxRateToIdr: Double = 1.0,
    val salvageMinor: Long = 0L,
    val usefulLifeMonths: Int = 0,
    val deprMethod: String = DeprMethod.NONE.name,
    val purchaseDate: String,
    val taxCodeSpt: String = "",
    val targetAllocationPct: Double = 0.0,
    val dividendReinvested: Boolean = false,
    val isDisposed: Boolean = false
) {
    val clazz: AssetClass get() = AssetClass.valueOf(assetClass)
    val depreciationMethod: DeprMethod get() = DeprMethod.valueOf(deprMethod)
}

@Entity(
    tableName = "price_snapshots",
    indices = [Index(value = ["assetId", "asOfDate"])]
)
data class PriceSnapshotEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val asOfDate: String,
    val priceMinor: Long,
    val currency: String = "IDR"
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val assetAccountId: String,
    val name: String,
    val iconName: String = "Savings",
    val targetMinor: Long,
    val dueDate: String,
    val completionMode: String = GoalCompletionMode.CONSUMPTION.name,
    val status: String = GoalStatus.ACTIVE.name,
    val isAutoDeposit: Boolean = false,
    val realizedEntryId: String? = null
) {
    val mode: GoalCompletionMode get() = GoalCompletionMode.valueOf(completionMode)
    val goalStatus: GoalStatus get() = GoalStatus.valueOf(status)
}

@Entity(tableName = "recurring_rules")
data class RecurringRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val amountMinor: Long,
    val fromAccountId: String,
    val toAccountId: String,
    val ruleKind: String = RuleKind.CASHFLOW.name,
    val dayOfMonth: Int = 1, // 1..28
    val startMonth: String, // YYYY-MM
    val endMonth: String? = null,
    val isPaused: Boolean = false,
    val dismissedPeriodsCsv: String = "",
    val lastGeneratedMonth: String? = null,
    val goalId: String? = null,
    val debtId: String? = null
) {
    val kind: RuleKind get() = RuleKind.valueOf(ruleKind)
    val dismissedPeriods: Set<String>
        get() = dismissedPeriodsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

@Entity(tableName = "attachments")
data class AttachmentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val fileName: String,
    val objectKey: String,
    val sha256: String,
    val mime: String,
    val sizeBytes: Long,
    val encryptionIv: String,
    val docType: String, // DocType.name
    val docDate: String,
    val expiryDate: String? = null,
    val linkedEntryId: String? = null,
    val localEncryptedPath: String = ""
) {
    val documentType: DocType get() = DocType.valueOf(docType)
}

@Entity(tableName = "net_worth_snapshots")
data class NetWorthSnapshotEntity(
    @PrimaryKey val periodMonth: String, // YYYY-MM
    val closedAt: Long,
    val totalAssetsMinor: Long,
    val totalLiabilitiesMinor: Long,
    val liquidNetWorthMinor: Long,
    val totalNetWorthMinor: Long,
    val savingsTotalMinor: Long,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val savingsDepositMinor: Long,
    val savingsWithdrawMinor: Long,
    val nonDebtSavingsMinor: Long
)

@Entity(tableName = "fx_rates")
data class FxRateEntity(
    @PrimaryKey val id: String,
    val currency: String,
    val asOfDate: String,
    val rateToIdr: Double
)

@Entity(tableName = "budget_allocations")
data class BudgetAllocationEntity(
    @PrimaryKey val id: String,
    val groupKey: String, // NEEDS | WANTS | SAVINGS | INVESTMENT | CATEGORY:<id>
    val label: String,
    val targetPercent: Double,
    val monthlyLimitMinor: Long
)

@Entity(tableName = "category_rules")
data class CategoryRuleEntity(
    @PrimaryKey val id: String,
    val pattern: String,
    val targetAccountId: String,
    val targetLabel: String
)

/**
 * Beneficiary Vault (Dead Man's Switch).
 * SECURITY INVARIANT: Never store PINs, m-banking passwords, or crypto seed phrases.
 */
@Entity(tableName = "beneficiary_vault")
data class BeneficiaryVaultEntity(
    @PrimaryKey val id: String = "primary",
    val emergencyContactName: String = "",
    val emergencyContactRelation: String = "",
    val emergencyContactPhone: String = "",
    val checkInIntervalDays: Int = 90,
    val lastCheckInDate: String = "",
    val bankLocationMap: String = "",
    val policyLocationNotes: String = ""
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: String = "default",
    val isProMode: Boolean = false,
    val profileStatus: String = ProfileStatus.MENIKAH.name,
    val riskProfile: String = "Moderat",
    val fireTargetMinor: Long = 3_500_000_000L,
    val fireWithdrawalRateBps: Int = 350, // 3.50%
    val zakatMode: String = ZakatMode.PROFESI.name,
    val zakatBasis: String = ZakatBasis.NETTO.name,
    val ptkpStatus: String = "K/1",
    val goldPrice24kPerGramMinor: Long = 1_650_000L,
    val goldPrice14kPerGramMinor: Long = 1_078_608L, // ~91.681.728 / 85
    val profesiNisabMonthlyMinor: Long = 7_640_144L, // SK Ketua BAZNAS No. 15/2026
    val biRateBps: Int = 625, // 6.25%
    val budgetPreset: String = BudgetPreset.P50_30_20.name,
    val pinHash: String = "",
    val isPinEnabled: Boolean = false,
    val isDemoDataLoaded: Boolean = false,
    val lastSyncTime: Long = 0L,
    val syncLabel: String = "Lokal"
) {
    val profile: ProfileStatus get() = ProfileStatus.valueOf(profileStatus)
    val preset: BudgetPreset get() = BudgetPreset.valueOf(budgetPreset)
}

@Entity(tableName = "audit_events")
data class AuditEventEntity(
    @PrimaryKey val id: String,
    val schemaVersion: Int = 1,
    val timestamp: Long = System.currentTimeMillis(),
    val action: String,
    val summary: String,
    val diffJson: String = "{}"
)
