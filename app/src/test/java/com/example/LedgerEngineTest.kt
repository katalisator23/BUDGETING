package com.example

import com.example.core.largestRemainderPercentsFromTotal
import com.example.core.parseIndonesianNumberToMinor
import com.example.core.redactPii
import com.example.data.local.DemoDataSeeder
import com.example.data.model.AccountEntity
import com.example.data.model.AccountSubtype
import com.example.data.model.AccountType
import com.example.data.model.AppSettingsEntity
import com.example.data.model.DebtEntity
import com.example.data.model.DebtKind
import com.example.data.model.GoalCompletionMode
import com.example.data.model.GoalEntity
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalLineEntity
import com.example.data.model.LineDirection
import com.example.domain.HealthStatus
import com.example.domain.LedgerEngine
import com.example.domain.ProFinanceEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth
import java.util.UUID

class LedgerEngineTest {

    private val bank = AccountEntity("a_bank", code = "1101", name = "BCA", type = AccountType.ASSET.name, subtype = AccountSubtype.BANK.name)
    private val ewallet = AccountEntity("a_ewallet", code = "1102", name = "GoPay", type = AccountType.ASSET.name, subtype = AccountSubtype.EWALLET.name)
    private val goalAcc = AccountEntity("a_goal", code = "1201", name = "Target HP", type = AccountType.ASSET.name, subtype = AccountSubtype.INVESTMENT.name)
    private val fixedHp = AccountEntity("a_fixed_hp", code = "1301", name = "HP Flagship", type = AccountType.ASSET.name, subtype = AccountSubtype.FIXED.name, includeInLiquidNw = false)
    private val liabDebt = AccountEntity("l_debt", code = "2101", name = "PayLater", type = AccountType.LIABILITY.name, subtype = AccountSubtype.PAYLATER.name)
    private val equity = AccountEntity("e_open", code = "3101", name = "Modal Awal", type = AccountType.EQUITY.name, subtype = AccountSubtype.OTHER.name)
    private val expense = AccountEntity("x_misc", code = "5101", name = "Pengeluaran", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name)

    private val accounts = listOf(bank, ewallet, goalAcc, fixedHp, liabDebt, equity, expense)

    private fun line(entryId: String, accId: String, dir: LineDirection, amt: Long) =
        JournalLineEntity(UUID.randomUUID().toString(), entryId, accId, dir.name, amt, amountIdrMinor = amt)

    @Test
    fun t01_allDemoJournalEntriesAreBalanced() {
        val bundle = DemoDataSeeder.buildRealisticDemoBundle()
        val byEntry = bundle.lines.groupBy { it.entryId }
        bundle.entries.forEach { entry ->
            val lines = byEntry[entry.id].orEmpty()
            val dr = lines.filter { it.lineDirection == LineDirection.DR }.sumOf { it.amountIdrMinor }
            val cr = lines.filter { it.lineDirection == LineDirection.CR }.sumOf { it.amountIdrMinor }
            assertEquals("Entry ${entry.description} unbalanced", dr, cr)
            assertTrue(LedgerEngine.validateBalanced(lines).isSuccess)
        }
        val badLines = listOf(
            line("bad", bank.id, LineDirection.DR, 100_000L),
            line("bad", expense.id, LineDirection.CR, 99_999L)
        )
        assertTrue(LedgerEngine.validateBalanced(badLines).isFailure)
    }

    @Test
    fun t02_transferAndOwnSavingsDoNotChangeNetWorthOrExpense() {
        val e0 = JournalEntryEntity("e0", "2026-12-01", "Modal Awal")
        val l0 = listOf(line("e0", bank.id, LineDirection.DR, 20_000_000L), line("e0", equity.id, LineDirection.CR, 20_000_000L))
        val ym = YearMonth.of(2026, 12)

        val before = LedgerEngine.computeMonthlySummary(ym, accounts, emptyList(), listOf(e0), l0)

        val e1 = JournalEntryEntity("e1", "2026-12-05", "Transfer GoPay")
        val l1 = listOf(line("e1", ewallet.id, LineDirection.DR, 1_000_000L), line("e1", bank.id, LineDirection.CR, 1_000_000L))

        val e2 = JournalEntryEntity("e2", "2026-12-06", "Setor Tabungan")
        val l2 = listOf(line("e2", goalAcc.id, LineDirection.DR, 5_000_000L), line("e2", bank.id, LineDirection.CR, 5_000_000L))

        val after = LedgerEngine.computeMonthlySummary(ym, accounts, emptyList(), listOf(e0, e1, e2), l0 + l1 + l2)

        assertEquals(before.totalNetWorthMinor, after.totalNetWorthMinor)
        assertEquals(before.totalExpenseMinor, after.totalExpenseMinor)
        assertEquals(5_000_000L, after.nonDebtSavingsMinor)
    }

    @Test
    fun t03_debtFundedGoalAddsAssetAndLiabilityWithZeroNetWorthDelta() {
        val goal = GoalEntity("g1", goalAcc.id, "Dana Darurat", targetMinor = 10_000_000L, dueDate = "2027-06-01")
        val pair = LedgerEngine.createDebtFundedGoalEntry(goal, liabDebt.id, "debt1", 3_500_000L, "2026-12-10", "Utang untuk target")
        val bs = LedgerEngine.computeBalanceSheet(accounts, listOf(pair.entry), pair.lines)

        assertEquals(3_500_000L, bs.totalAssetsMinor)
        assertEquals(3_500_000L, bs.totalLiabilitiesMinor)
        assertEquals(0L, bs.totalNetWorthMinor)

        val summary = LedgerEngine.computeMonthlySummary(YearMonth.of(2026, 12), accounts, emptyList(), listOf(pair.entry), pair.lines)
        assertEquals(0L, summary.nonDebtSavingsMinor)
    }

    @Test
    fun t04_capitalizeAssetGoalRealizationPreservesNetWorth() {
        val e0 = JournalEntryEntity("e0", "2026-12-01", "Modal Awal Target HP")
        val l0 = listOf(line("e0", goalAcc.id, LineDirection.DR, 18_500_000L), line("e0", equity.id, LineDirection.CR, 18_500_000L))
        val goal = GoalEntity("g_hp", goalAcc.id, "HP Flagship", targetMinor = 18_500_000L, dueDate = "2026-12-20", completionMode = GoalCompletionMode.CAPITALIZE_ASSET.name)

        val beforeBs = LedgerEngine.computeBalanceSheet(accounts, listOf(e0), l0)
        val realPair = LedgerEngine.createGoalRealizationEntry(goal, 18_500_000L, fixedHp.id, GoalCompletionMode.CAPITALIZE_ASSET, "2026-12-20")
        val afterBs = LedgerEngine.computeBalanceSheet(accounts, listOf(e0, realPair.entry), l0 + realPair.lines)

        assertEquals(0L, afterBs.investmentAccounts.first { it.first.id == goalAcc.id }.second)
        assertEquals(18_500_000L, afterBs.fixedAccounts.first { it.first.id == fixedHp.id }.second)
        assertEquals(beforeBs.totalNetWorthMinor, afterBs.totalNetWorthMinor)
    }

    @Test
    fun t05_zeroIncomeProducesNaRatiosNotHealthyZero() {
        val ym = YearMonth.of(2026, 12)
        val summary = LedgerEngine.computeMonthlySummary(ym, accounts, emptyList(), emptyList(), emptyList())
        val debt = DebtEntity("d1", liabDebt.id, "Cicilan", 12_000_000L, 1200, 12, 10, DebtKind.SHORT.name, "2026-01-10")
        val ratios = LedgerEngine.computeRatios(summary, listOf(debt), emptyList(), AppSettingsEntity())
        val savingRatio = ratios.first { it.id == "saving_rate" }
        val dsrRatio = ratios.first { it.id == "dsr" }
        assertNull(savingRatio.numericValue)
        assertEquals(HealthStatus.NA, savingRatio.status)
        assertEquals("—", savingRatio.valueText)
        assertEquals(HealthStatus.NA, dsrRatio.status)
    }

    @Test
    fun t06_negativeSolvencyShowsDeficitWhenLiabilitiesExceedAssets() {
        val e0 = JournalEntryEntity("e0", "2026-12-01", "Saldo Kas Kecil")
        val l0 = listOf(line("e0", bank.id, LineDirection.DR, 1_000_000L), line("e0", equity.id, LineDirection.CR, 1_000_000L))
        val e1 = JournalEntryEntity("e1", "2026-12-02", "Utang Besar")
        val l1 = listOf(line("e1", expense.id, LineDirection.DR, 5_000_000L), line("e1", liabDebt.id, LineDirection.CR, 5_000_000L))
        val summary = LedgerEngine.computeMonthlySummary(YearMonth.of(2026, 12), accounts, emptyList(), listOf(e0, e1), l0 + l1)
        val ratios = LedgerEngine.computeRatios(summary, emptyList(), emptyList(), AppSettingsEntity())
        val solvency = ratios.first { it.id == "solvency" }
        assertEquals("Solvensi Negatif", solvency.title)
        assertEquals(HealthStatus.PERLU_PERHATIAN, solvency.status)
        assertTrue(solvency.valueText.contains("Defisit"))
    }

    @Test
    fun t07_largestRemainderPercentsSumExactlyToParent() {
        val rounded = largestRemainderPercentsFromTotal(listOf(100L, 100L, 100L), 100.0)
        val sumTenths = rounded.sumOf { (it * 10.0).toInt() }
        assertEquals(1000, sumTenths)
    }

    @Test
    fun t08_indonesianNumberParserAndPiiRedaction() {
        assertEquals(-1_234_567L, parseIndonesianNumberToMinor("1.234.567,89 DB"))
        assertEquals(1_500_000L, parseIndonesianNumberToMinor("Rp1.500.000"))
        val redacted = redactPii("Transfer ke 1234567890 NIK 3174012345678901 HP 081234567890 email test@mail.id")
        assertFalse(redacted.contains("1234567890"))
        assertFalse(redacted.contains("3174012345678901"))
        assertFalse(redacted.contains("test@mail.id"))
        val drafts = ProFinanceEngine.parseNaturalLanguageInput("makan 45rb gopay, parkir 3rb tunai", accounts)
        assertEquals(2, drafts.size)
        assertEquals(45_000L, drafts[0].amountMinor)
        assertEquals(3_000L, drafts[1].amountMinor)
    }
}
