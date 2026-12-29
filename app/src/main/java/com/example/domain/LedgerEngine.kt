package com.example.domain

import com.example.core.formatDateShortId
import com.example.core.formatRupiah
import com.example.core.largestRemainderPercentsFromTotal
import com.example.data.model.AccountEntity
import com.example.data.model.AccountSubtype
import com.example.data.model.AccountType
import com.example.data.model.AppSettingsEntity
import com.example.data.model.AssetClass
import com.example.data.model.AssetEntity
import com.example.data.model.CashflowGroup
import com.example.data.model.CategoryEntity
import com.example.data.model.DebtEntity
import com.example.data.model.DebtScheduleEntity
import com.example.data.model.DeprMethod
import com.example.data.model.GoalCompletionMode
import com.example.data.model.GoalEntity
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalLineEntity
import com.example.data.model.JournalSource
import com.example.data.model.JournalStatus
import com.example.data.model.LineDirection
import com.example.data.model.NetWorthSnapshotEntity
import com.example.data.model.PriceSnapshotEntity
import com.example.data.model.ProfileStatus
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.RuleKind
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

enum class HealthStatus(val label: String) {
    SEHAT("Sehat"),
    WASPADA("Waspada"),
    PERLU_PERHATIAN("Perlu perhatian"),
    NA("N/A")
}

data class RatioItem(
    val id: String,
    val title: String,
    val valueText: String,
    val numericValue: Double?,
    val status: HealthStatus,
    val formula: String,
    val benchmark: String,
    val insight: String
)

data class CategoryBreakdown(
    val accountId: String,
    val name: String,
    val group: CashflowGroup,
    val amountMinor: Long,
    val percentOfParent: Double
)

data class MonthlySummary(
    val yearMonth: YearMonth,
    val totalIncomeMinor: Long,
    val activeIncomeMinor: Long,
    val passiveIncomeMinor: Long,
    val totalExpenseMinor: Long,
    val fixedExpenseMinor: Long,
    val varExpenseMinor: Long,
    val discretionaryExpenseMinor: Long,
    val depreciationExpenseMinor: Long,
    val savingsDepositMinor: Long,
    val savingsWithdrawMinor: Long,
    val nonDebtSavingsMinor: Long,
    val liquidBalanceMinor: Long,
    val totalAssetsMinor: Long,
    val totalLiabilitiesMinor: Long,
    val liquidNetWorthMinor: Long,
    val totalNetWorthMinor: Long,
    val totalSavingsPortfolioMinor: Long,
    val expenseByCategory: List<CategoryBreakdown>
)

data class BalanceSheetReport(
    val totalAssetsMinor: Long,
    val totalLiabilitiesMinor: Long,
    val totalNetWorthMinor: Long,
    val liquidNetWorthMinor: Long,
    val deficitMinor: Long,
    val isSolvent: Boolean,
    val liquidAccounts: List<Pair<AccountEntity, Long>>,
    val investmentAccounts: List<Pair<AccountEntity, Long>>,
    val fixedAccounts: List<Pair<AccountEntity, Long>>,
    val receivableAccounts: List<Pair<AccountEntity, Long>>,
    val liabilityAccounts: List<Pair<AccountEntity, Long>>
)

data class CashFlowReport(
    val periodLabel: String,
    val activeIncome: List<CategoryBreakdown>,
    val passiveIncome: List<CategoryBreakdown>,
    val totalActiveIncomeMinor: Long,
    val totalPassiveIncomeMinor: Long,
    val fixedExpenses: List<CategoryBreakdown>,
    val varExpenses: List<CategoryBreakdown>,
    val discretionaryExpenses: List<CategoryBreakdown>,
    val totalFixedExpMinor: Long,
    val totalVarExpMinor: Long,
    val totalDiscretionaryExpMinor: Long,
    val depreciationNonCashMinor: Long,
    val totalIncomeMinor: Long,
    val totalExpenseMinor: Long,
    val grossSavingsMinor: Long,
    val savingsWithdrawMinor: Long,
    val nonDebtSavingsMinor: Long,
    val debtPrincipalPaidMinor: Long,
    val netCashFlowMinor: Long
)

enum class FindingActionType {
    TOP_UP_ACCOUNT,
    CONVERT_TO_DEBT,
    PAY_OBLIGATION,
    LINK_DEBT,
    CREATE_REVERSAL,
    OPEN_RATIOS
}

data class AuditFinding(
    val id: String,
    val severity: HealthStatus,
    val title: String,
    val description: String,
    val primaryActionLabel: String,
    val primaryActionType: FindingActionType,
    val secondaryActionLabel: String? = null,
    val secondaryActionType: FindingActionType? = null,
    val targetAccountId: String? = null,
    val targetEntryId: String? = null,
    val targetRuleId: String? = null,
    val suggestedAmountMinor: Long = 0L
)

data class JournalPair(
    val entry: JournalEntryEntity,
    val lines: List<JournalLineEntity>
)

data class MonthlyTableRow(
    val periodMonth: String,
    val depositMinor: Long,
    val withdrawMinor: Long,
    val netMinor: Long,
    val nonDebtSavingRatePct: Double?,
    val endingTotalMinor: Long,
    val deltaMinor: Long,
    val deltaPct: Double?
)

object LedgerEngine {

    /**
     * T01 invariant: Every posted journal entry must balance EXACTLY in IDR minor units.
     */
    fun validateBalanced(lines: List<JournalLineEntity>): Result<Unit> {
        if (lines.size < 2) {
            return Result.failure(IllegalArgumentException("Jurnal minimal harus memiliki 2 baris (debit & kredit)."))
        }
        if (lines.any { it.amountIdrMinor <= 0L || it.amountMinor <= 0L }) {
            return Result.failure(IllegalArgumentException("Nominal baris jurnal harus lebih dari Rp0."))
        }
        val totalDr = lines.filter { it.lineDirection == LineDirection.DR }.sumOf { it.amountIdrMinor }
        val totalCr = lines.filter { it.lineDirection == LineDirection.CR }.sumOf { it.amountIdrMinor }
        if (totalDr != totalCr) {
            return Result.failure(
                IllegalArgumentException("Jurnal tidak seimbang: Debit ${formatRupiah(totalDr)} != Kredit ${formatRupiah(totalCr)}.")
            )
        }
        return Result.success(Unit)
    }

    /**
     * Returns normal balance of an account up to (inclusive) optional ISO date.
     * ASSET / EXPENSE are debit-normal; LIABILITY / EQUITY / INCOME are credit-normal.
     */
    fun computeAccountBalance(
        account: AccountEntity,
        entriesById: Map<String, JournalEntryEntity>,
        allLines: List<JournalLineEntity>,
        upToDateIso: String? = null
    ): Long {
        var balance = 0L
        val debitNormal = account.accountType == AccountType.ASSET || account.accountType == AccountType.EXPENSE
        for (line in allLines) {
            if (line.accountId != account.id) continue
            val entry = entriesById[line.entryId] ?: continue
            if (upToDateIso != null && entry.entryDate > upToDateIso) continue
            // Reversed entries still balance mathematically with their reversing entry (both POSTED or VOIDED+REVERSAL).
            // Never skip reversal rows if original is included!
            val signed = if (line.lineDirection == LineDirection.DR) line.amountIdrMinor else -line.amountIdrMinor
            balance += if (debitNormal) signed else -signed
        }
        return balance
    }

    /**
     * Creates an append-only reversing journal entry (swaps DR and CR).
     */
    fun createReversingEntry(
        originalEntry: JournalEntryEntity,
        originalLines: List<JournalLineEntity>,
        reversalDateIso: String,
        reason: String
    ): JournalPair {
        val reversalId = UUID.randomUUID().toString()
        val entry = JournalEntryEntity(
            id = reversalId,
            entryDate = reversalDateIso,
            description = "Jurnal Balik: ${originalEntry.description} ($reason)",
            source = JournalSource.REVERSAL.name,
            status = JournalStatus.POSTED.name,
            reversesEntryId = originalEntry.id
        )
        val reversedLines = originalLines.map { line ->
            line.copy(
                id = UUID.randomUUID().toString(),
                entryId = reversalId,
                direction = if (line.lineDirection == LineDirection.DR) LineDirection.CR.name else LineDirection.DR.name
            )
        }
        validateBalanced(reversedLines).getOrThrow()
        return JournalPair(entry, reversedLines)
    }

    /**
     * T03: Anti Double-Counting Utang — target/savings funded by new debt creates atomic
     * Dr Asset:Target / Cr Liability:Utang (linked to debt_id). Δ Net Worth == 0.
     */
    fun createDebtFundedGoalEntry(
        goal: GoalEntity,
        liabilityAccountId: String,
        debtId: String,
        amountMinor: Long,
        dateIso: String,
        description: String
    ): JournalPair {
        val entryId = UUID.randomUUID().toString()
        val entry = JournalEntryEntity(
            id = entryId,
            entryDate = dateIso,
            description = description,
            source = JournalSource.MANUAL.name,
            status = JournalStatus.POSTED.name
        )
        val lines = listOf(
            JournalLineEntity(
                id = UUID.randomUUID().toString(),
                entryId = entryId,
                accountId = goal.assetAccountId,
                direction = LineDirection.DR.name,
                amountMinor = amountMinor,
                amountIdrMinor = amountMinor,
                goalId = goal.id,
                debtId = debtId
            ),
            JournalLineEntity(
                id = UUID.randomUUID().toString(),
                entryId = entryId,
                accountId = liabilityAccountId,
                direction = LineDirection.CR.name,
                amountMinor = amountMinor,
                amountIdrMinor = amountMinor,
                goalId = goal.id,
                debtId = debtId
            )
        )
        validateBalanced(lines).getOrThrow()
        return JournalPair(entry, lines)
    }

    /**
     * T04: Realisasi Target Tabungan.
     * CAPITALIZE_ASSET: Dr Aset:Tetap / Cr Aset:Target (Δ Net Worth == 0, no -100% crash!).
     * CONSUMPTION: Dr Beban / Cr Aset:Target.
     */
    fun createGoalRealizationEntry(
        goal: GoalEntity,
        currentSavedMinor: Long,
        destinationAccountId: String,
        mode: GoalCompletionMode,
        dateIso: String
    ): JournalPair {
        val entryId = UUID.randomUUID().toString()
        val label = if (mode == GoalCompletionMode.CAPITALIZE_ASSET) {
            "Realisasi & Kapitalisasi Target: ${goal.name}"
        } else {
            "Realisasi Konsumsi Target: ${goal.name}"
        }
        val entry = JournalEntryEntity(
            id = entryId,
            entryDate = dateIso,
            description = label,
            source = JournalSource.MANUAL.name,
            status = JournalStatus.POSTED.name
        )
        val lines = listOf(
            JournalLineEntity(
                id = UUID.randomUUID().toString(),
                entryId = entryId,
                accountId = destinationAccountId,
                direction = LineDirection.DR.name,
                amountMinor = currentSavedMinor,
                amountIdrMinor = currentSavedMinor,
                goalId = goal.id
            ),
            JournalLineEntity(
                id = UUID.randomUUID().toString(),
                entryId = entryId,
                accountId = goal.assetAccountId,
                direction = LineDirection.CR.name,
                amountMinor = currentSavedMinor,
                amountIdrMinor = currentSavedMinor,
                goalId = goal.id
            )
        )
        validateBalanced(lines).getOrThrow()
        return JournalPair(entry, lines)
    }

    /**
     * Monthly depreciation calculation (Straight-Line or Declining Balance).
     */
    fun computeMonthlyDepreciation(asset: AssetEntity, asOfMonth: YearMonth): Long {
        if (asset.isDisposed || asset.usefulLifeMonths <= 0 || asset.depreciationMethod == DeprMethod.NONE) return 0L
        val purchaseYm = runCatching { YearMonth.parse(asset.purchaseDate.take(7)) }.getOrNull() ?: return 0L
        if (asOfMonth.isBefore(purchaseYm)) return 0L
        val monthsElapsed = ChronoUnit.MONTHS.between(purchaseYm, asOfMonth).toInt()
        if (monthsElapsed >= asset.usefulLifeMonths) return 0L
        val costIdr = (asset.costBasisMinor * asset.costFxRateToIdr).roundToLong()
        val depreciable = (costIdr - asset.salvageMinor).coerceAtLeast(0L)
        return when (asset.depreciationMethod) {
            DeprMethod.STRAIGHT_LINE -> depreciable / asset.usefulLifeMonths
            DeprMethod.DECLINING_BALANCE -> {
                val monthlyRate = 2.0 / asset.usefulLifeMonths
                var bookValue = costIdr.toDouble()
                repeat(monthsElapsed) {
                    val d = (bookValue * monthlyRate).coerceAtMost((bookValue - asset.salvageMinor).coerceAtLeast(0.0))
                    bookValue -= d
                }
                val currentDepr = (bookValue * monthlyRate)
                    .coerceAtMost((bookValue - asset.salvageMinor).coerceAtLeast(0.0))
                currentDepr.roundToLong()
            }
            DeprMethod.NONE -> 0L
        }
    }

    fun computeAccumulatedDepreciation(asset: AssetEntity, upToMonth: YearMonth): Long {
        if (asset.usefulLifeMonths <= 0 || asset.depreciationMethod == DeprMethod.NONE) return 0L
        val purchaseYm = runCatching { YearMonth.parse(asset.purchaseDate.take(7)) }.getOrNull() ?: return 0L
        if (upToMonth.isBefore(purchaseYm)) return 0L
        val maxMonths = ChronoUnit.MONTHS.between(purchaseYm, upToMonth).toInt().coerceAtMost(asset.usefulLifeMonths - 1)
        var total = 0L
        for (i in 0..maxMonths) {
            total += computeMonthlyDepreciation(asset, purchaseYm.plusMonths(i.toLong()))
        }
        val costIdr = (asset.costBasisMinor * asset.costFxRateToIdr).roundToLong()
        return total.coerceAtMost((costIdr - asset.salvageMinor).coerceAtLeast(0L))
    }

    fun computeDisposalGainLoss(asset: AssetEntity, salePriceMinor: Long, asOfMonth: YearMonth): Long {
        val costIdr = (asset.costBasisMinor * asset.costFxRateToIdr).roundToLong()
        val accDepr = computeAccumulatedDepreciation(asset, asOfMonth)
        val bookValue = costIdr - accDepr
        return salePriceMinor - bookValue
    }

    fun computeBalanceSheet(
        accounts: List<AccountEntity>,
        entries: List<JournalEntryEntity>,
        lines: List<JournalLineEntity>,
        upToDateIso: String? = null
    ): BalanceSheetReport {
        val entriesById = entries.associateBy { it.id }
        val liquid = mutableListOf<Pair<AccountEntity, Long>>()
        val invest = mutableListOf<Pair<AccountEntity, Long>>()
        val fixed = mutableListOf<Pair<AccountEntity, Long>>()
        val receivables = mutableListOf<Pair<AccountEntity, Long>>()
        val liabilities = mutableListOf<Pair<AccountEntity, Long>>()

        var totalAssets = 0L
        var totalLiabilities = 0L
        var liquidAssets = 0L

        for (acc in accounts) {
            if (!acc.isActive) continue
            val bal = computeAccountBalance(acc, entriesById, lines, upToDateIso)
            when (acc.accountType) {
                AccountType.ASSET -> {
                    when (acc.accountSubtype) {
                        AccountSubtype.CONTRA_ASSET -> {
                            totalAssets -= bal // Contra asset reduces net fixed assets
                            fixed.add(acc to -bal)
                        }
                        AccountSubtype.CASH, AccountSubtype.BANK, AccountSubtype.EWALLET -> {
                            totalAssets += bal
                            if (acc.includeInLiquidNw) liquidAssets += bal
                            liquid.add(acc to bal)
                        }
                        AccountSubtype.INVESTMENT -> {
                            totalAssets += bal
                            if (acc.includeInLiquidNw) liquidAssets += bal
                            invest.add(acc to bal)
                        }
                        AccountSubtype.FIXED -> {
                            totalAssets += bal
                            fixed.add(acc to bal)
                        }
                        AccountSubtype.RECEIVABLE -> {
                            totalAssets += bal
                            receivables.add(acc to bal)
                        }
                        else -> {
                            totalAssets += bal
                            if (acc.includeInLiquidNw) liquidAssets += bal
                            liquid.add(acc to bal)
                        }
                    }
                }
                AccountType.LIABILITY -> {
                    totalLiabilities += bal
                    liabilities.add(acc to bal)
                }
                else -> Unit
            }
        }
        val totalNw = totalAssets - totalLiabilities
        val liquidNw = liquidAssets - totalLiabilities
        val isSolvent = totalAssets >= totalLiabilities
        return BalanceSheetReport(
            totalAssetsMinor = totalAssets,
            totalLiabilitiesMinor = totalLiabilities,
            totalNetWorthMinor = totalNw,
            liquidNetWorthMinor = liquidNw,
            deficitMinor = if (isSolvent) 0L else totalLiabilities - totalAssets,
            isSolvent = isSolvent,
            liquidAccounts = liquid,
            investmentAccounts = invest,
            fixedAccounts = fixed,
            receivableAccounts = receivables,
            liabilityAccounts = liabilities
        )
    }

    fun computeCashFlowReport(
        months: List<YearMonth>,
        periodLabel: String,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        entries: List<JournalEntryEntity>,
        lines: List<JournalLineEntity>
    ): CashFlowReport {
        val monthSet = months.map { it.toString() }.toSet()
        val accountsById = accounts.associateBy { it.id }
        val catsByAccountId = categories.associateBy { it.accountId }
        val validEntries = entries.filter { it.entryDate.take(7) in monthSet }
        val validEntryIds = validEntries.map { it.id }.toSet()
        val linesByEntry = lines.filter { it.entryId in validEntryIds }.groupBy { it.entryId }

        val incTotals = mutableMapOf<String, Long>()
        val expTotals = mutableMapOf<String, Long>()
        var depreciationNonCash = 0L
        var savingsDeposit = 0L
        var savingsWithdraw = 0L
        var debtFundedSavings = 0L
        var debtPrincipalPaid = 0L

        for ((_, entryLines) in linesByEntry) {
            val hasLiabilityCredit = entryLines.any {
                val acc = accountsById[it.accountId]
                acc?.accountType == AccountType.LIABILITY && it.lineDirection == LineDirection.CR
            }
            for (line in entryLines) {
                val acc = accountsById[line.accountId] ?: continue
                when (acc.accountType) {
                    AccountType.INCOME -> {
                        val delta = if (line.lineDirection == LineDirection.CR) line.amountIdrMinor else -line.amountIdrMinor
                        incTotals[acc.id] = (incTotals[acc.id] ?: 0L) + delta
                    }
                    AccountType.EXPENSE -> {
                        val delta = if (line.lineDirection == LineDirection.DR) line.amountIdrMinor else -line.amountIdrMinor
                        if (acc.code.startsWith("59") || acc.name.contains("Depresiasi", ignoreCase = true)) {
                            depreciationNonCash += delta
                        } else {
                            expTotals[acc.id] = (expTotals[acc.id] ?: 0L) + delta
                        }
                    }
                    AccountType.ASSET -> {
                        if (acc.accountSubtype == AccountSubtype.INVESTMENT) {
                            if (line.lineDirection == LineDirection.DR) {
                                savingsDeposit += line.amountIdrMinor
                                if (hasLiabilityCredit || line.debtId != null) {
                                    debtFundedSavings += line.amountIdrMinor
                                }
                            } else {
                                savingsWithdraw += line.amountIdrMinor
                            }
                        }
                    }
                    AccountType.LIABILITY -> {
                        if (line.lineDirection == LineDirection.DR) {
                            debtPrincipalPaid += line.amountIdrMinor
                        }
                    }
                    else -> Unit
                }
            }
        }

        val totalIncome = incTotals.values.filter { it > 0 }.sum()
        val totalExpense = expTotals.values.filter { it > 0 }.sum()

        fun buildGroup(type: AccountType, group: CashflowGroup, map: Map<String, Long>, parentTotal: Long): List<CategoryBreakdown> {
            val raw = map.entries
                .filter { (accId, amt) ->
                    amt > 0L && (catsByAccountId[accId]?.group ?: defaultGroupFor(accountsById[accId], type)) == group
                }
                .sortedByDescending { it.value }
            val groupTotal = raw.sumOf { it.value }
            val groupPctOfParent = if (parentTotal > 0L) (groupTotal.toDouble() / parentTotal.toDouble()) * 100.0 else 0.0
            val roundedPcts = largestRemainderPercentsFromTotal(raw.map { it.value }, groupPctOfParent)
            return raw.mapIndexed { idx, (accId, amt) ->
                val accName = catsByAccountId[accId]?.name ?: accountsById[accId]?.name ?: "Lainnya"
                CategoryBreakdown(accId, accName, group, amt, roundedPcts[idx])
            }
        }

        val activeInc = buildGroup(AccountType.INCOME, CashflowGroup.ACTIVE_INC, incTotals, totalIncome)
        val passiveInc = buildGroup(AccountType.INCOME, CashflowGroup.PASSIVE_INC, incTotals, totalIncome)
        val fixedExp = buildGroup(AccountType.EXPENSE, CashflowGroup.FIXED_EXP, expTotals, totalExpense)
        val varExp = buildGroup(AccountType.EXPENSE, CashflowGroup.VAR_EXP, expTotals, totalExpense)
        val discExp = buildGroup(AccountType.EXPENSE, CashflowGroup.DISCRETIONARY, expTotals, totalExpense)

        val nonDebtSavings = (savingsDeposit - savingsWithdraw - debtFundedSavings).coerceAtLeast(0L)
        return CashFlowReport(
            periodLabel = periodLabel,
            activeIncome = activeInc,
            passiveIncome = passiveInc,
            totalActiveIncomeMinor = activeInc.sumOf { it.amountMinor },
            totalPassiveIncomeMinor = passiveInc.sumOf { it.amountMinor },
            fixedExpenses = fixedExp,
            varExpenses = varExp,
            discretionaryExpenses = discExp,
            totalFixedExpMinor = fixedExp.sumOf { it.amountMinor },
            totalVarExpMinor = varExp.sumOf { it.amountMinor },
            totalDiscretionaryExpMinor = discExp.sumOf { it.amountMinor },
            depreciationNonCashMinor = depreciationNonCash,
            totalIncomeMinor = totalIncome,
            totalExpenseMinor = totalExpense,
            grossSavingsMinor = savingsDeposit,
            savingsWithdrawMinor = savingsWithdraw,
            nonDebtSavingsMinor = nonDebtSavings,
            debtPrincipalPaidMinor = debtPrincipalPaid,
            netCashFlowMinor = totalIncome - totalExpense
        )
    }

    private fun defaultGroupFor(acc: AccountEntity?, type: AccountType): CashflowGroup {
        if (type == AccountType.INCOME) {
            return if (acc?.name?.contains("Dividen", true) == true || acc?.name?.contains("Kupon", true) == true) {
                CashflowGroup.PASSIVE_INC
            } else CashflowGroup.ACTIVE_INC
        }
        return CashflowGroup.VAR_EXP
    }

    fun computeMonthlySummary(
        month: YearMonth,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        entries: List<JournalEntryEntity>,
        lines: List<JournalLineEntity>
    ): MonthlySummary {
        val endDate = month.atEndOfMonth().toString()
        val cf = computeCashFlowReport(listOf(month), month.toString(), accounts, categories, entries, lines)
        val bs = computeBalanceSheet(accounts, entries, lines, endDate)
        val liquidBal = bs.liquidAccounts.sumOf { it.second }
        val savingsPortfolio = bs.investmentAccounts.sumOf { it.second }
        val allExp = (cf.fixedExpenses + cf.varExpenses + cf.discretionaryExpenses).sortedByDescending { it.amountMinor }
        return MonthlySummary(
            yearMonth = month,
            totalIncomeMinor = cf.totalIncomeMinor,
            activeIncomeMinor = cf.totalActiveIncomeMinor,
            passiveIncomeMinor = cf.totalPassiveIncomeMinor,
            totalExpenseMinor = cf.totalExpenseMinor,
            fixedExpenseMinor = cf.totalFixedExpMinor,
            varExpenseMinor = cf.totalVarExpMinor,
            discretionaryExpenseMinor = cf.totalDiscretionaryExpMinor,
            depreciationExpenseMinor = cf.depreciationNonCashMinor,
            savingsDepositMinor = cf.grossSavingsMinor,
            savingsWithdrawMinor = cf.savingsWithdrawMinor,
            nonDebtSavingsMinor = cf.nonDebtSavingsMinor,
            liquidBalanceMinor = liquidBal,
            totalAssetsMinor = bs.totalAssetsMinor,
            totalLiabilitiesMinor = bs.totalLiabilitiesMinor,
            liquidNetWorthMinor = bs.liquidNetWorthMinor,
            totalNetWorthMinor = bs.totalNetWorthMinor,
            totalSavingsPortfolioMinor = savingsPortfolio,
            expenseByCategory = allExp
        )
    }

    /**
     * T05 & T06: 8 financial ratios with strict N/A handling when income == 0,
     * Prospective DSR from scheduled mandatory installments, and Solvensi Negatif deficit display.
     */
    fun computeRatios(
        summary: MonthlySummary,
        debts: List<DebtEntity>,
        schedules: List<DebtScheduleEntity>,
        settings: AppSettingsEntity
    ): List<RatioItem> {
        val monthlyExpense = summary.totalExpenseMinor
        val monthlyIncome = summary.totalIncomeMinor
        val emergencyTargetMonths = when (settings.profile) {
            ProfileStatus.LAJANG -> 3.0..6.0
            ProfileStatus.MENIKAH -> 6.0..9.0
            ProfileStatus.BERKELUARGA -> 6.0..12.0
        }

        // 1. Dana Darurat (months of liquid balance / monthly expense)
        val emergencyMonths = if (monthlyExpense > 0L) summary.liquidBalanceMinor.toDouble() / monthlyExpense.toDouble() else null
        val emergencyStatus = when {
            emergencyMonths == null -> HealthStatus.NA
            emergencyMonths >= emergencyTargetMonths.start -> HealthStatus.SEHAT
            emergencyMonths >= emergencyTargetMonths.start * 0.5 -> HealthStatus.WASPADA
            else -> HealthStatus.PERLU_PERHATIAN
        }

        // 2. Tabungan Netto Non-Utang (never 0.0% Sehat when income == 0!)
        val savingRate = if (monthlyIncome > 0L) {
            (summary.nonDebtSavingsMinor.toDouble() / monthlyIncome.toDouble()) * 100.0
        } else null
        val savingStatus = when {
            savingRate == null -> HealthStatus.NA
            savingRate >= 20.0 -> HealthStatus.SEHAT
            savingRate >= 10.0 -> HealthStatus.WASPADA
            else -> HealthStatus.PERLU_PERHATIAN
        }

        // 3. DSR Prospektif (from active scheduled mandatory monthly installments, NOT just paid)
        val targetYm = summary.yearMonth.toString()
        val prospectiveInstallment = debts.sumOf { debt ->
            val monthSched = schedules.firstOrNull { it.debtId == debt.id && it.dueDate.startsWith(targetYm) }
                ?: schedules.firstOrNull { it.debtId == debt.id && it.paidEntryId == null }
            if (monthSched != null) {
                monthSched.principalMinor + monthSched.interestMinor + monthSched.adminFeeMinor
            } else {
                // Estimate annuity payment if no schedule rows exist
                estimateMonthlyInstallment(debt)
            }
        }
        val dsrPct = if (monthlyIncome > 0L) (prospectiveInstallment.toDouble() / monthlyIncome.toDouble()) * 100.0 else null
        val dsrStatus = when {
            dsrPct == null -> HealthStatus.NA
            dsrPct <= 30.0 -> HealthStatus.SEHAT
            dsrPct <= 40.0 -> HealthStatus.WASPADA
            else -> HealthStatus.PERLU_PERHATIAN
        }

        // 4. Debt-to-Asset
        val dtaPct = if (summary.totalAssetsMinor > 0L) {
            (summary.totalLiabilitiesMinor.toDouble() / summary.totalAssetsMinor.toDouble()) * 100.0
        } else null
        val dtaStatus = when {
            dtaPct == null -> HealthStatus.NA
            dtaPct <= 35.0 -> HealthStatus.SEHAT
            dtaPct <= 50.0 -> HealthStatus.WASPADA
            else -> HealthStatus.PERLU_PERHATIAN
        }

        // 5. Solvensi
        val solvencyValue = if (summary.totalAssetsMinor < summary.totalLiabilitiesMinor) {
            val deficit = summary.totalLiabilitiesMinor - summary.totalAssetsMinor
            "Defisit ${formatRupiah(deficit)}"
        } else {
            formatRupiah(summary.totalNetWorthMinor)
        }
        val solvencyRatioPct = if (summary.totalAssetsMinor > 0L) {
            (summary.totalNetWorthMinor.toDouble() / summary.totalAssetsMinor.toDouble()) * 100.0
        } else null
        val solvencyStatus = when {
            summary.totalAssetsMinor < summary.totalLiabilitiesMinor -> HealthStatus.PERLU_PERHATIAN
            summary.totalAssetsMinor == 0L -> HealthStatus.NA
            (solvencyRatioPct ?: 0.0) >= 50.0 -> HealthStatus.SEHAT
            else -> HealthStatus.WASPADA
        }

        // 6. Likuiditas (Liquid / Liabilities or Months)
        val liqRatio = if (summary.totalLiabilitiesMinor > 0L) {
            summary.liquidBalanceMinor.toDouble() / summary.totalLiabilitiesMinor.toDouble()
        } else null
        val liqStatus = when {
            summary.totalLiabilitiesMinor == 0L && summary.liquidBalanceMinor > 0L -> HealthStatus.SEHAT
            liqRatio == null -> HealthStatus.NA
            liqRatio >= 0.5 -> HealthStatus.SEHAT
            liqRatio >= 0.2 -> HealthStatus.WASPADA
            else -> HealthStatus.PERLU_PERHATIAN
        }

        // 7. Rasio Pendapatan Pasif
        val passivePct = if (monthlyIncome > 0L) {
            (summary.passiveIncomeMinor.toDouble() / monthlyIncome.toDouble()) * 100.0
        } else null
        val passiveStatus = when {
            passivePct == null -> HealthStatus.NA
            passivePct >= 20.0 -> HealthStatus.SEHAT
            passivePct >= 5.0 -> HealthStatus.WASPADA
            else -> HealthStatus.PERLU_PERHATIAN
        }

        // 8. Rasio Beban Tetap / Variabel / Diskresioner
        val expRatioText = if (monthlyExpense > 0L) {
            val f = ((summary.fixedExpenseMinor.toDouble() / monthlyExpense) * 100).roundToLong()
            val v = ((summary.varExpenseMinor.toDouble() / monthlyExpense) * 100).roundToLong()
            val d = (100 - f - v).coerceAtLeast(0L)
            "$f / $v / $d%"
        } else "—"
        val discPct = if (monthlyExpense > 0L) (summary.discretionaryExpenseMinor.toDouble() / monthlyExpense) * 100.0 else null
        val expMixStatus = when {
            discPct == null -> HealthStatus.NA
            discPct <= 30.0 -> HealthStatus.SEHAT
            discPct <= 45.0 -> HealthStatus.WASPADA
            else -> HealthStatus.PERLU_PERHATIAN
        }

        return listOf(
            RatioItem(
                id = "emergency",
                title = "Dana Darurat",
                valueText = emergencyMonths?.let { "${String.format(java.util.Locale.US, "%.1f", it).replace('.', ',')} bln" } ?: "—",
                numericValue = emergencyMonths,
                status = emergencyStatus,
                formula = "Kas & Likuid ÷ Pengeluaran Bulanan",
                benchmark = "Target ${emergencyTargetMonths.start.toInt()}–${emergencyTargetMonths.endInclusive.toInt()} bulan (${settings.profile.name.lowercase().replaceFirstChar { it.uppercase() }})",
                insight = if (emergencyStatus == HealthStatus.SEHAT) "Bantalan likuid aman untuk kebutuhan mendesak." else "Prioritaskan menambah saldo kas/RDPU likuid."
            ),
            RatioItem(
                id = "saving_rate",
                title = "Tabungan Netto Non-Utang",
                valueText = savingRate?.let { "${String.format(java.util.Locale.US, "%.1f", it).replace('.', ',')}%" } ?: "—",
                numericValue = savingRate,
                status = savingStatus,
                formula = "(Setoran − Penarikan − Dari Utang) ÷ Pendapatan",
                benchmark = "Sehat ≥ 20% · Waspada 10–19%",
                insight = if (savingRate == null) "Pendapatan bulan ini Rp0 (N/A)." else "Mengeluarkan dana pinjaman agar rasio tabungan akurat."
            ),
            RatioItem(
                id = "dsr",
                title = "DSR Prospektif",
                valueText = dsrPct?.let { "${String.format(java.util.Locale.US, "%.1f", it).replace('.', ',')}%" } ?: "—",
                numericValue = dsrPct,
                status = dsrStatus,
                formula = "Cicilan Wajib Jadwal Aktif ÷ Pendapatan Bulanan",
                benchmark = "Sehat ≤ 30% · Waspada 31–40%",
                insight = "Total kewajiban cicilan terjadwal: ${formatRupiah(prospectiveInstallment)}/bln."
            ),
            RatioItem(
                id = "solvency",
                title = if (summary.totalAssetsMinor < summary.totalLiabilitiesMinor) "Solvensi Negatif" else "Solvensi",
                valueText = solvencyValue,
                numericValue = solvencyRatioPct,
                status = solvencyStatus,
                formula = "Total Aset − Total Liabilitas",
                benchmark = "Positif & rasio ekuitas ≥ 50%",
                insight = if (summary.totalAssetsMinor < summary.totalLiabilitiesMinor) "Total utang melebihi total aset." else "Aset bersih dalam kondisi positif."
            ),
            RatioItem(
                id = "dta",
                title = "Debt-to-Asset",
                valueText = dtaPct?.let { "${String.format(java.util.Locale.US, "%.1f", it).replace('.', ',')}%" } ?: "—",
                numericValue = dtaPct,
                status = dtaStatus,
                formula = "Total Liabilitas ÷ Total Aset",
                benchmark = "Sehat ≤ 35%",
                insight = "Mengukur porsi aset yang dibiayai utang."
            ),
            RatioItem(
                id = "liquidity",
                title = "Likuiditas",
                valueText = if (summary.totalLiabilitiesMinor == 0L && summary.liquidBalanceMinor > 0L) "Bebas Utang" else liqRatio?.let { "${String.format(java.util.Locale.US, "%.2f", it).replace('.', ',')}×" } ?: "—",
                numericValue = liqRatio,
                status = liqStatus,
                formula = "Aset Likuid ÷ Total Liabilitas",
                benchmark = "Sehat ≥ 0,50×",
                insight = "Kemampuan kas menutupi kewajiban saat ini."
            ),
            RatioItem(
                id = "passive",
                title = "Pendapatan Pasif",
                valueText = passivePct?.let { "${String.format(java.util.Locale.US, "%.1f", it).replace('.', ',')}%" } ?: "—",
                numericValue = passivePct,
                status = passiveStatus,
                formula = "Pendapatan Pasif ÷ Total Pendapatan",
                benchmark = "FIRE: mendekati 100% beban",
                insight = "Kupon SBN, dividen, dan imbal hasil bunga."
            ),
            RatioItem(
                id = "expense_mix",
                title = "Beban Tetap/Var/Diskr",
                valueText = expRatioText,
                numericValue = discPct,
                status = expMixStatus,
                formula = "Porsi Pengeluaran Tetap / Variabel / Diskresioner",
                benchmark = "Diskresioner ideal ≤ 30%",
                insight = "Menjaga ruang fleksibilitas arus kas bulanan."
            )
        )
    }

    fun estimateMonthlyInstallment(debt: DebtEntity): Long {
        if (debt.tenorMonths <= 0) return 0L
        val r = (debt.annualRateBps / 10000.0) / 12.0
        val payment = if (r <= 0.0) {
            debt.principalOriginalMinor.toDouble() / debt.tenorMonths
        } else {
            val factor = Math.pow(1.0 + r, debt.tenorMonths.toDouble())
            debt.principalOriginalMinor * (r * factor) / (factor - 1.0)
        }
        return payment.roundToLong() + debt.monthlyAdminFeeMinor
    }

    /**
     * Actionable Audit findings with 1-click remediation buttons.
     */
    fun computeActionableFindings(
        today: LocalDate,
        accounts: List<AccountEntity>,
        entries: List<JournalEntryEntity>,
        lines: List<JournalLineEntity>,
        recurringRules: List<RecurringRuleEntity>,
        ratios: List<RatioItem>
    ): List<AuditFinding> {
        val findings = mutableListOf<AuditFinding>()
        val entriesById = entries.associateBy { it.id }

        // 1. Negative cash / e-wallet balances
        for (acc in accounts) {
            if (!acc.allowNegative && (acc.accountSubtype == AccountSubtype.CASH || acc.accountSubtype == AccountSubtype.EWALLET)) {
                val bal = computeAccountBalance(acc, entriesById, lines)
                if (bal < 0L) {
                    findings.add(
                        AuditFinding(
                            id = "neg_${acc.id}",
                            severity = HealthStatus.PERLU_PERHATIAN,
                            title = "Saldo ${acc.name} negatif (${formatRupiah(bal)})",
                            description = "Rekening kas/e-wallet seharusnya tidak negatif. Kemungkinan lupa catat top-up atau dibayar memakai PayLater.",
                            primaryActionLabel = "+ Catat Top-Up",
                            primaryActionType = FindingActionType.TOP_UP_ACCOUNT,
                            secondaryActionLabel = "Ubah ke PayLater",
                            secondaryActionType = FindingActionType.CONVERT_TO_DEBT,
                            targetAccountId = acc.id,
                            suggestedAmountMinor = abs(bal)
                        )
                    )
                }
            }
        }

        // 2. Upcoming Pajak Tahunan (STNK) / Premi / Cicilan within H-7
        val currentYm = YearMonth.from(today)
        for (rule in recurringRules) {
            if (rule.isPaused) continue
            if (rule.kind == RuleKind.TAX || rule.kind == RuleKind.PREMI || rule.kind == RuleKind.ANNUAL_SINKING) {
                val dueDay = rule.dayOfMonth.coerceIn(1, currentYm.lengthOfMonth())
                val dueDate = currentYm.atDay(dueDay)
                val daysLeft = ChronoUnit.DAYS.between(today, dueDate)
                if (daysLeft in -7..10 && currentYm.toString() !in rule.dismissedPeriods && rule.lastGeneratedMonth != currentYm.toString()) {
                    val label = when {
                        daysLeft < 0 -> "Lewat tempo ${abs(daysLeft)} hari"
                        daysLeft == 0L -> "Jatuh tempo hari ini"
                        else -> "Jatuh tempo H-$daysLeft (${formatDateShortId(dueDate.toString())})"
                    }
                    val prefix = if (rule.kind == RuleKind.TAX) "Pajak Tahunan (STNK)" else if (rule.kind == RuleKind.PREMI) "Premi Asuransi" else "Sinking Fund"
                    findings.add(
                        AuditFinding(
                            id = "due_${rule.id}",
                            severity = if (daysLeft <= 2) HealthStatus.PERLU_PERHATIAN else HealthStatus.WASPADA,
                            title = "$prefix: ${rule.name}",
                            description = "$label · Nominal ${formatRupiah(rule.amountMinor)}.",
                            primaryActionLabel = "Catat Pembayaran",
                            primaryActionType = FindingActionType.PAY_OBLIGATION,
                            targetRuleId = rule.id,
                            suggestedAmountMinor = rule.amountMinor
                        )
                    )
                }
            }
        }

        // 3. High DSR alert
        val dsr = ratios.firstOrNull { it.id == "dsr" }
        if (dsr != null && (dsr.numericValue ?: 0.0) > 30.0) {
            findings.add(
                AuditFinding(
                    id = "high_dsr",
                    severity = dsr.status,
                    title = "DSR Prospektif ${dsr.valueText}",
                    description = "Rasio cicilan aktif di atas batas sehat 30%. Tinjau strategi pelunasan Avalanche/Snowball.",
                    primaryActionLabel = "Tinjau Rasio",
                    primaryActionType = FindingActionType.OPEN_RATIOS
                )
            )
        }

        // 4. Duplicate import fingerprint check
        val dupEntry = entries
            .filter { !it.importFingerprint.isNullOrBlank() && it.journalStatus == JournalStatus.POSTED }
            .groupBy { it.importFingerprint }
            .values
            .firstOrNull { it.size > 1 }
            ?.lastOrNull()
        if (dupEntry != null) {
            findings.add(
                AuditFinding(
                    id = "dup_${dupEntry.id}",
                    severity = HealthStatus.WASPADA,
                    title = "Potensi transaksi duplikat",
                    description = "${dupEntry.description} (${formatDateShortId(dupEntry.entryDate)}) memiliki sidik jari impor ganda.",
                    primaryActionLabel = "Buat Jurnal Balik",
                    primaryActionType = FindingActionType.CREATE_REVERSAL,
                    targetEntryId = dupEntry.id
                )
            )
        }

        return findings
    }

    /**
     * Builds monthly savings/investment trend rows strictly from immutable net_worth_snapshots
     * (never retroactively rewritten by today's price changes).
     */
    fun buildMonthlySavingsRows(
        snapshots: List<NetWorthSnapshotEntity>,
        limit: Int = 12
    ): List<MonthlyTableRow> {
        val sorted = snapshots.sortedBy { it.periodMonth }.takeLast(limit)
        return sorted.mapIndexed { idx, snap ->
            val prevTotal = if (idx > 0) sorted[idx - 1].savingsTotalMinor else snap.savingsTotalMinor
            val delta = if (idx > 0) snap.savingsTotalMinor - prevTotal else 0L
            val deltaPct = if (idx > 0 && prevTotal > 0L) (delta.toDouble() / prevTotal.toDouble()) * 100.0 else null
            val nonDebtRate = if (snap.incomeMinor > 0L) (snap.nonDebtSavingsMinor.toDouble() / snap.incomeMinor.toDouble()) * 100.0 else null
            MonthlyTableRow(
                periodMonth = snap.periodMonth,
                depositMinor = snap.savingsDepositMinor,
                withdrawMinor = snap.savingsWithdrawMinor,
                netMinor = snap.savingsDepositMinor - snap.savingsWithdrawMinor,
                nonDebtSavingRatePct = nonDebtRate,
                endingTotalMinor = snap.savingsTotalMinor,
                deltaMinor = delta,
                deltaPct = deltaPct
            )
        }
    }

    /**
     * Computes pure asset valuation from latest price_snapshot <= asOfDate,
     * separating FX gain/loss from pure investment return.
     */
    data class PortfolioHoldingMetric(
        val asset: AssetEntity,
        val costIdrMinor: Long,
        val marketValueIdrMinor: Long,
        val pureReturnIdrMinor: Long,
        val fxGainLossIdrMinor: Long,
        val unrealizedTotalMinor: Long,
        val unrealizedPct: Double,
        val estimatedAnnualReturnPct: Double
    )

    fun computePortfolioHolding(
        asset: AssetEntity,
        snapshots: List<PriceSnapshotEntity>,
        currentFxRate: Double = 1.0,
        asOfDateIso: String? = null
    ): PortfolioHoldingMetric {
        val scaleDiv = Math.pow(10.0, asset.unitsScale.toDouble())
        val units = asset.unitsMinor / scaleDiv
        val costIdr = (asset.costBasisMinor * asset.costFxRateToIdr).roundToLong()
        val latestPrice = snapshots
            .filter { it.assetId == asset.id && (asOfDateIso == null || it.asOfDate <= asOfDateIso) }
            .maxByOrNull { it.asOfDate }
        val currentPriceInAssetCurrency = latestPrice?.priceMinor?.toDouble() ?: (asset.costBasisMinor / units.coerceAtLeast(0.000001))
        val marketInOrigCurrency = (currentPriceInAssetCurrency * units).roundToLong()
        val marketIdr = (marketInOrigCurrency * currentFxRate).roundToLong()

        // Pure return (at constant purchase FX rate) vs FX gain/loss
        val marketAtOldFx = (marketInOrigCurrency * asset.costFxRateToIdr).roundToLong()
        val pureReturn = marketAtOldFx - costIdr
        val fxGain = marketIdr - marketAtOldFx
        val totalUnrealized = marketIdr - costIdr
        val pct = if (costIdr > 0L) (totalUnrealized.toDouble() / costIdr.toDouble()) * 100.0 else 0.0

        val daysHeld = runCatching {
            val start = LocalDate.parse(asset.purchaseDate)
            val end = asOfDateIso?.let { LocalDate.parse(it) } ?: LocalDate.now()
            ChronoUnit.DAYS.between(start, end).coerceAtLeast(30)
        }.getOrDefault(180L)
        val yearsHeld = daysHeld / 365.0
        val annualized = if (costIdr > 0L && marketIdr > 0L) {
            (Math.pow(marketIdr.toDouble() / costIdr.toDouble(), 1.0 / yearsHeld) - 1.0) * 100.0
        } else 0.0

        return PortfolioHoldingMetric(
            asset = asset,
            costIdrMinor = costIdr,
            marketValueIdrMinor = marketIdr,
            pureReturnIdrMinor = pureReturn,
            fxGainLossIdrMinor = fxGain,
            unrealizedTotalMinor = totalUnrealized,
            unrealizedPct = pct,
            estimatedAnnualReturnPct = annualized
        )
    }

    fun isInvestmentAsset(assetClass: AssetClass): Boolean = when (assetClass) {
        AssetClass.RDPU, AssetClass.SBN, AssetClass.STOCK, AssetClass.CRYPTO,
        AssetClass.DEPOSIT, AssetClass.GOLD, AssetClass.INSURANCE_CSV, AssetClass.JHT_DPLK, AssetClass.OTHER -> true
        AssetClass.VEHICLE, AssetClass.GADGET, AssetClass.PROPERTY -> false
    }
}
