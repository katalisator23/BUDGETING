package com.example.data.local

import com.example.core.currentJakartaDate
import com.example.core.currentJakartaYearMonth
import com.example.data.model.AccountEntity
import com.example.data.model.AccountSubtype
import com.example.data.model.AccountType
import com.example.data.model.AppSettingsEntity
import com.example.data.model.AssetClass
import com.example.data.model.AssetEntity
import com.example.data.model.BeneficiaryVaultEntity
import com.example.data.model.BudgetAllocationEntity
import com.example.data.model.CashflowGroup
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryRuleEntity
import com.example.data.model.DebtEntity
import com.example.data.model.DebtKind
import com.example.data.model.DebtScheduleEntity
import com.example.data.model.DeprMethod
import com.example.data.model.FxRateEntity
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
import com.example.data.model.RuleKind
import com.example.domain.LedgerEngine
import java.time.YearMonth
import java.util.UUID

object DemoDataSeeder {

    data class SeedBundle(
        val accounts: List<AccountEntity>,
        val categories: List<CategoryEntity>,
        val entries: List<JournalEntryEntity>,
        val lines: List<JournalLineEntity>,
        val debts: List<DebtEntity>,
        val schedules: List<DebtScheduleEntity>,
        val assets: List<AssetEntity>,
        val prices: List<PriceSnapshotEntity>,
        val goals: List<GoalEntity>,
        val recurringRules: List<RecurringRuleEntity>,
        val snapshots: List<NetWorthSnapshotEntity>,
        val fxRates: List<FxRateEntity>,
        val budgets: List<BudgetAllocationEntity>,
        val rules: List<CategoryRuleEntity>,
        val vault: BeneficiaryVaultEntity,
        val settings: AppSettingsEntity
    )

    fun buildMinimalBaseAccounts(): Pair<List<AccountEntity>, List<CategoryEntity>> {
        val accounts = listOf(
            AccountEntity("acc_bca", code = "1101", name = "Bank BCA", type = AccountType.ASSET.name, subtype = AccountSubtype.BANK.name, taxCodeSpt = "011"),
            AccountEntity("acc_tunai", code = "1102", name = "Dompet Tunai", type = AccountType.ASSET.name, subtype = AccountSubtype.CASH.name, allowNegative = false, taxCodeSpt = "011"),
            AccountEntity("acc_gopay", code = "1103", name = "GoPay", type = AccountType.ASSET.name, subtype = AccountSubtype.EWALLET.name, allowNegative = false, taxCodeSpt = "011"),
            AccountEntity("acc_equity", code = "3101", name = "Modal Awal", type = AccountType.EQUITY.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_inc_gaji", code = "4101", name = "Gaji Utama", type = AccountType.INCOME.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_exp_makan", code = "5101", name = "Makan & Minum", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_exp_transport", code = "5102", name = "Transportasi", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_exp_tagihan", code = "5103", name = "Tagihan Tetap", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_exp_hiburan", code = "5104", name = "Hiburan & Gaya Hidup", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name)
        )
        val categories = listOf(
            CategoryEntity("cat_gaji", "acc_inc_gaji", "Gaji Utama", CashflowGroup.ACTIVE_INC.name, "Payments"),
            CategoryEntity("cat_makan", "acc_exp_makan", "Makan & Minum", CashflowGroup.VAR_EXP.name, "Restaurant"),
            CategoryEntity("cat_transport", "acc_exp_transport", "Transportasi", CashflowGroup.VAR_EXP.name, "DirectionsCar"),
            CategoryEntity("cat_tagihan", "acc_exp_tagihan", "Tagihan Tetap", CashflowGroup.FIXED_EXP.name, "ReceiptLong"),
            CategoryEntity("cat_hiburan", "acc_exp_hiburan", "Hiburan & Gaya Hidup", CashflowGroup.DISCRETIONARY.name, "Movie")
        )
        return accounts to categories
    }

    /**
     * Generates 6 full months of balanced double-entry demo data anchored to today's Jakarta month.
     */
    fun buildRealisticDemoBundle(): SeedBundle {
        val today = currentJakartaDate()
        val currentYm = currentJakartaYearMonth()
        val months = (5 downTo 0).map { currentYm.minusMonths(it.toLong()) }

        val accounts = listOf(
            // Liquid Assets
            AccountEntity("acc_bca", code = "1101", name = "Bank BCA", type = AccountType.ASSET.name, subtype = AccountSubtype.BANK.name, taxCodeSpt = "011"),
            AccountEntity("acc_jago", code = "1102", name = "Bank Jago", type = AccountType.ASSET.name, subtype = AccountSubtype.BANK.name, taxCodeSpt = "011"),
            AccountEntity("acc_tunai", code = "1103", name = "Dompet Tunai", type = AccountType.ASSET.name, subtype = AccountSubtype.CASH.name, allowNegative = false, taxCodeSpt = "011"),
            AccountEntity("acc_gopay", code = "1104", name = "GoPay", type = AccountType.ASSET.name, subtype = AccountSubtype.EWALLET.name, allowNegative = false, taxCodeSpt = "011"),
            AccountEntity("acc_piutang", code = "1109", name = "Piutang Talangan", type = AccountType.ASSET.name, subtype = AccountSubtype.RECEIVABLE.name, includeInLiquidNw = false, taxCodeSpt = "021"),
            // Savings & Investments
            AccountEntity("acc_inv_emergency", code = "1201", name = "RDPU Dana Darurat", type = AccountType.ASSET.name, subtype = AccountSubtype.INVESTMENT.name, taxCodeSpt = "031"),
            AccountEntity("acc_inv_sbn", code = "1202", name = "SBN ORI029T3", type = AccountType.ASSET.name, subtype = AccountSubtype.INVESTMENT.name, includeInLiquidNw = true, taxCodeSpt = "031"),
            AccountEntity("acc_inv_stock", code = "1203", name = "Saham BEI (BBCA)", type = AccountType.ASSET.name, subtype = AccountSubtype.INVESTMENT.name, taxCodeSpt = "031"),
            AccountEntity("acc_inv_gold", code = "1204", name = "Emas Antam", type = AccountType.ASSET.name, subtype = AccountSubtype.INVESTMENT.name, taxCodeSpt = "061"),
            AccountEntity("acc_inv_crypto", code = "1205", name = "Kripto BTC (USD)", type = AccountType.ASSET.name, subtype = AccountSubtype.INVESTMENT.name, currency = "USD", includeInLiquidNw = false, taxCodeSpt = "061"),
            AccountEntity("acc_inv_depo", code = "1206", name = "Deposito SeaBank", type = AccountType.ASSET.name, subtype = AccountSubtype.INVESTMENT.name, taxCodeSpt = "031"),
            AccountEntity("acc_goal_laptop", code = "1210", name = "Target: Laptop Kerja", type = AccountType.ASSET.name, subtype = AccountSubtype.INVESTMENT.name, taxCodeSpt = "011"),
            AccountEntity("acc_goal_hp", code = "1211", name = "Target: HP Flagship", type = AccountType.ASSET.name, subtype = AccountSubtype.INVESTMENT.name, taxCodeSpt = "011"),
            // Fixed Assets & Contra-Asset
            AccountEntity("acc_fix_hp", code = "1301", name = "HP Flagship (Aset)", type = AccountType.ASSET.name, subtype = AccountSubtype.FIXED.name, includeInLiquidNw = false, taxCodeSpt = "041"),
            AccountEntity("acc_fix_motor", code = "1302", name = "Motor Honda ADV", type = AccountType.ASSET.name, subtype = AccountSubtype.FIXED.name, includeInLiquidNw = false, taxCodeSpt = "041"),
            AccountEntity("acc_fix_acc_depr", code = "1399", name = "Akumulasi Depresiasi", type = AccountType.ASSET.name, subtype = AccountSubtype.CONTRA_ASSET.name, includeInLiquidNw = false),
            // Liabilities
            AccountEntity("acc_liab_paylater", code = "2101", name = "PayLater Tokopedia", type = AccountType.LIABILITY.name, subtype = AccountSubtype.PAYLATER.name),
            AccountEntity("acc_liab_kpr", code = "2201", name = "KPR Bank Mandiri", type = AccountType.LIABILITY.name, subtype = AccountSubtype.LOAN.name),
            // Equity
            AccountEntity("acc_equity", code = "3101", name = "Ekuitas Saldo Awal", type = AccountType.EQUITY.name, subtype = AccountSubtype.OTHER.name),
            // Income
            AccountEntity("acc_inc_gaji", code = "4101", name = "Gaji Utama", type = AccountType.INCOME.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_inc_freelance", code = "4102", name = "Freelance Desain", type = AccountType.INCOME.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_inc_kupon", code = "4201", name = "Kupon SBN & Bunga", type = AccountType.INCOME.name, subtype = AccountSubtype.OTHER.name),
            // Expenses
            AccountEntity("acc_exp_makan", code = "5101", name = "Makan & Minum", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_exp_transport", code = "5102", name = "Transportasi", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_exp_tagihan", code = "5103", name = "Tagihan & Utilitas", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_exp_bunga", code = "5104", name = "Bunga & Admin Utang", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_exp_belanja", code = "5105", name = "Belanja Kebutuhan", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_exp_hiburan", code = "5106", name = "Hiburan & Kopi", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_exp_pajak", code = "5107", name = "Pajak Tahunan (STNK)", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name),
            AccountEntity("acc_exp_depr", code = "5901", name = "Beban Depresiasi", type = AccountType.EXPENSE.name, subtype = AccountSubtype.OTHER.name)
        )

        val categories = listOf(
            CategoryEntity("cat_gaji", "acc_inc_gaji", "Gaji Utama", CashflowGroup.ACTIVE_INC.name, "Work"),
            CategoryEntity("cat_freelance", "acc_inc_freelance", "Freelance Desain", CashflowGroup.ACTIVE_INC.name, "Palette"),
            CategoryEntity("cat_kupon", "acc_inc_kupon", "Kupon SBN & Bunga", CashflowGroup.PASSIVE_INC.name, "TrendingUp"),
            CategoryEntity("cat_makan", "acc_exp_makan", "Makan & Minum", CashflowGroup.VAR_EXP.name, "Restaurant"),
            CategoryEntity("cat_transport", "acc_exp_transport", "Transportasi", CashflowGroup.VAR_EXP.name, "DirectionsCar"),
            CategoryEntity("cat_tagihan", "acc_exp_tagihan", "Tagihan & Utilitas", CashflowGroup.FIXED_EXP.name, "ReceiptLong"),
            CategoryEntity("cat_bunga", "acc_exp_bunga", "Bunga & Admin Utang", CashflowGroup.FIXED_EXP.name, "Percent"),
            CategoryEntity("cat_belanja", "acc_exp_belanja", "Belanja Kebutuhan", CashflowGroup.VAR_EXP.name, "ShoppingBag"),
            CategoryEntity("cat_hiburan", "acc_exp_hiburan", "Hiburan & Kopi", CashflowGroup.DISCRETIONARY.name, "LocalCafe"),
            CategoryEntity("cat_pajak", "acc_exp_pajak", "Pajak Tahunan (STNK)", CashflowGroup.FIXED_EXP.name, "Verified"),
            CategoryEntity("cat_depr", "acc_exp_depr", "Beban Depresiasi", CashflowGroup.FIXED_EXP.name, "TrendingDown")
        )

        val entries = mutableListOf<JournalEntryEntity>()
        val lines = mutableListOf<JournalLineEntity>()

        fun post(
            date: String,
            desc: String,
            drAcc: String,
            crAcc: String,
            amount: Long,
            source: JournalSource = JournalSource.MANUAL,
            goalId: String? = null,
            debtId: String? = null,
            assetId: String? = null
        ): String {
            val eId = UUID.randomUUID().toString()
            entries.add(
                JournalEntryEntity(
                    id = eId,
                    entryDate = date,
                    description = desc,
                    source = source.name,
                    status = JournalStatus.POSTED.name,
                    createdAt = System.currentTimeMillis() - (entries.size * 1000L)
                )
            )
            val pair = listOf(
                JournalLineEntity(UUID.randomUUID().toString(), eId, drAcc, LineDirection.DR.name, amount, amountIdrMinor = amount, goalId = goalId, debtId = debtId, assetId = assetId),
                JournalLineEntity(UUID.randomUUID().toString(), eId, crAcc, LineDirection.CR.name, amount, amountIdrMinor = amount, goalId = goalId, debtId = debtId, assetId = assetId)
            )
            LedgerEngine.validateBalanced(pair).getOrThrow()
            lines.addAll(pair)
            return eId
        }

        // Opening balances 6 months ago
        val openDate = months.first().atDay(1).toString()
        post(openDate, "Saldo Awal Bank BCA", "acc_bca", "acc_equity", 24_500_000L)
        post(openDate, "Saldo Awal Bank Jago", "acc_jago", "acc_equity", 8_200_000L)
        post(openDate, "Saldo Awal Dompet Tunai", "acc_tunai", "acc_equity", 950_000L)
        post(openDate, "Saldo Awal GoPay", "acc_gopay", "acc_equity", 350_000L)
        post(openDate, "Saldo Awal RDPU Dana Darurat", "acc_inv_emergency", "acc_equity", 42_000_000L, goalId = "goal_emergency")
        post(openDate, "Saldo Awal SBN ORI029T3", "acc_inv_sbn", "acc_equity", 50_000_000L, assetId = "asset_sbn")
        post(openDate, "Saldo Awal Saham BBCA", "acc_inv_stock", "acc_equity", 35_000_000L, assetId = "asset_bbca")
        post(openDate, "Saldo Awal Emas Antam", "acc_inv_gold", "acc_equity", 16_000_000L, assetId = "asset_gold")
        post(openDate, "Saldo Awal Kripto BTC", "acc_inv_crypto", "acc_equity", 14_500_000L, assetId = "asset_btc")
        post(openDate, "Saldo Awal Deposito SeaBank", "acc_inv_depo", "acc_equity", 20_000_000L, assetId = "asset_depo")
        post(openDate, "Saldo Awal Motor Honda ADV", "acc_fix_motor", "acc_equity", 36_000_000L, assetId = "asset_motor")
        post(openDate, "Saldo Awal Target HP Flagship", "acc_goal_hp", "acc_equity", 15_000_000L, goalId = "goal_hp")
        post(openDate, "Saldo Awal KPR Bank Mandiri", "acc_equity", "acc_liab_kpr", 210_000_000L, debtId = "debt_kpr")
        post(openDate, "Saldo Awal PayLater Tokopedia", "acc_equity", "acc_liab_paylater", 2_400_000L, debtId = "debt_paylater")

        // Generate 6 months of realistic Indonesian transactions
        months.forEachIndexed { idx, ym ->
            val salaryDay = ym.atDay(2).toString()
            val maxDay = if (ym == currentYm) today.dayOfMonth else ym.lengthOfMonth()
            fun d(day: Int): String = ym.atDay(day.coerceIn(1, maxDay)).toString()

            post(salaryDay, "Gaji Bulanan", "acc_bca", "acc_inc_gaji", 18_500_000L, JournalSource.RECURRING)
            if (idx % 2 == 0) {
                post(d(12), "Proyek Freelance UI/UX", "acc_jago", "acc_inc_freelance", 4_200_000L)
            }
            post(d(15), "Kupon SBN & Bunga Deposito", "acc_bca", "acc_inc_kupon", 680_000L)

            // Fixed & variable expenses
            post(d(4), "Listrik PLN & WiFi Biznet", "acc_exp_tagihan", "acc_bca", 890_000L, JournalSource.RECURRING)
            post(d(6), "Belanja Bulanan Supermarket", "acc_exp_belanja", "acc_bca", 1_650_000L + (idx * 75_000L))
            post(d(9), "Makan Siang & Catering", "acc_exp_makan", "acc_gopay", 420_000L + (idx * 20_000L))
            post(d(11), "Bensin & Tol", "acc_exp_transport", "acc_tunai", 310_000L)
            post(d(14), "Kopi & Nongkrong Akhir Pekan", "acc_exp_hiburan", "acc_gopay", 245_000L)
            post(d(18), "Makan Malam Keluarga", "acc_exp_makan", "acc_jago", 580_000L)

            // Debt payments (split principal + interest!)
            val kprId = UUID.randomUUID().toString()
            val kprLines = listOf(
                JournalLineEntity(UUID.randomUUID().toString(), kprId, "acc_liab_kpr", LineDirection.DR.name, 1_450_000L, amountIdrMinor = 1_450_000L, debtId = "debt_kpr"),
                JournalLineEntity(UUID.randomUUID().toString(), kprId, "acc_exp_bunga", LineDirection.DR.name, 1_750_000L, amountIdrMinor = 1_750_000L, debtId = "debt_kpr"),
                JournalLineEntity(UUID.randomUUID().toString(), kprId, "acc_bca", LineDirection.CR.name, 3_200_000L, amountIdrMinor = 3_200_000L, debtId = "debt_kpr")
            )
            LedgerEngine.validateBalanced(kprLines).getOrThrow()
            entries.add(JournalEntryEntity(kprId, d(10), "Cicilan KPR Mandiri (Pokok + Bunga)", JournalSource.RECURRING.name, JournalStatus.POSTED.name))
            lines.addAll(kprLines)

            if (idx < 5) {
                post(d(16), "Cicilan PayLater Tokopedia", "acc_liab_paylater", "acc_bca", 350_000L, debtId = "debt_paylater")
            }

            // Savings deposits
            post(d(3), "Setoran Rutin Dana Darurat", "acc_inv_emergency", "acc_bca", 2_500_000L, JournalSource.RECURRING, goalId = "goal_emergency")
            post(d(5), "DCA Saham BBCA", "acc_inv_stock", "acc_jago", 2_000_000L, assetId = "asset_bbca")
            post(d(8), "Tabungan Laptop Kerja", "acc_goal_laptop", "acc_jago", 1_500_000L, goalId = "goal_laptop")

            // Non-cash monthly depreciation for Motor
            post(d(25), "Depresiasi Motor Honda ADV", "acc_exp_depr", "acc_fix_acc_depr", 400_000L, JournalSource.DEPRECIATION, assetId = "asset_motor")
        }

        // Complete HP Flagship goal via CAPITALIZE_ASSET in month index 3 (demonstrating T04!)
        val hpMonth = months[3].atDay(20).toString()
        post(hpMonth, "Setoran Terakhir Target HP", "acc_goal_hp", "acc_bca", 3_500_000L, goalId = "goal_hp")
        val realizedEntryId = post(hpMonth, "Realisasi & Kapitalisasi Target: HP Flagship", "acc_fix_hp", "acc_goal_hp", 18_500_000L, goalId = "goal_hp", assetId = "asset_hp")

        // Reimbursement receivable example
        post(currentYm.atDay(3.coerceAtMost(today.dayOfMonth)).toString(), "Talangan Makan Tim Kantor", "acc_piutang", "acc_bca", 650_000L)

        // Intentionally make GoPay slightly negative to trigger Actionable Audit card immediately!
        post(today.toString(), "Pesanan GoFood & Mart", "acc_exp_makan", "acc_gopay", 820_000L)

        val debts = listOf(
            DebtEntity("debt_kpr", "acc_liab_kpr", "KPR Bank Mandiri", 210_000_000L, annualRateBps = 825, tenorMonths = 120, dueDay = 10, kind = DebtKind.KPR.name, startDate = months.first().minusMonths(12).atDay(10).toString(), monthlyAdminFeeMinor = 0L, isFloating = true),
            DebtEntity("debt_paylater", "acc_liab_paylater", "PayLater Tokopedia", 2_400_000L, annualRateBps = 2400, tenorMonths = 6, dueDay = 20, kind = DebtKind.PAYLATER.name, startDate = months.first().atDay(20).toString(), monthlyAdminFeeMinor = 25_000L, isFloating = false)
        )

        val schedules = (0..5).map { i ->
            DebtScheduleEntity(
                id = "sch_kpr_$i",
                debtId = "debt_kpr",
                monthIndex = i + 1,
                dueDate = months[i].atDay(10).toString(),
                principalMinor = 1_450_000L,
                interestMinor = 1_750_000L,
                adminFeeMinor = 0L
            )
        } + (0..5).map { i ->
            DebtScheduleEntity(
                id = "sch_pl_$i",
                debtId = "debt_paylater",
                monthIndex = i + 1,
                dueDate = months[i].atDay(20).toString(),
                principalMinor = 350_000L,
                interestMinor = 45_000L,
                adminFeeMinor = 25_000L
            )
        }

        val assets = listOf(
            AssetEntity("asset_rdpu", "acc_inv_emergency", "Bibit RDPU Pasar Uang", AssetClass.RDPU.name, 0, 1L, 57_000_000L, purchaseDate = months.first().atDay(1).toString(), taxCodeSpt = "031", targetAllocationPct = 30.0),
            AssetEntity("asset_sbn", "acc_inv_sbn", "SBN ORI029T3", AssetClass.SBN.name, 0, 1L, 50_000_000L, purchaseDate = months.first().atDay(1).toString(), taxCodeSpt = "031", targetAllocationPct = 25.0),
            AssetEntity("asset_bbca", "acc_inv_stock", "Saham BBCA (47 Lot)", AssetClass.STOCK.name, 0, 4700L, 47_000_000L, purchaseDate = months.first().atDay(1).toString(), taxCodeSpt = "031", targetAllocationPct = 25.0, dividendReinvested = true),
            AssetEntity("asset_gold", "acc_inv_gold", "Emas Antam (10 gr)", AssetClass.GOLD.name, 0, 10L, 16_000_000L, purchaseDate = months.first().atDay(1).toString(), taxCodeSpt = "061", targetAllocationPct = 10.0),
            AssetEntity("asset_btc", "acc_inv_crypto", "Bitcoin (0,01 BTC)", AssetClass.CRYPTO.name, 4, 100L, 900L, costCurrency = "USD", costFxRateToIdr = 16_100.0, purchaseDate = months.first().atDay(1).toString(), taxCodeSpt = "061", targetAllocationPct = 5.0),
            AssetEntity("asset_depo", "acc_inv_depo", "Deposito SeaBank", AssetClass.DEPOSIT.name, 0, 1L, 20_000_000L, purchaseDate = months.first().atDay(1).toString(), taxCodeSpt = "031", targetAllocationPct = 5.0),
            AssetEntity("asset_motor", "acc_fix_motor", "Motor Honda ADV 160", AssetClass.VEHICLE.name, 0, 1L, 36_000_000L, salvageMinor = 12_000_000L, usefulLifeMonths = 60, deprMethod = DeprMethod.STRAIGHT_LINE.name, purchaseDate = months.first().atDay(1).toString(), taxCodeSpt = "041"),
            AssetEntity("asset_hp", "acc_fix_hp", "HP Flagship 256GB", AssetClass.GADGET.name, 0, 1L, 18_500_000L, salvageMinor = 4_100_000L, usefulLifeMonths = 36, deprMethod = DeprMethod.STRAIGHT_LINE.name, purchaseDate = hpMonth, taxCodeSpt = "041")
        )

        val todayIso = today.toString()
        val prices = listOf(
            PriceSnapshotEntity("px_rdpu", "asset_rdpu", todayIso, 58_650_000L),
            PriceSnapshotEntity("px_sbn", "asset_sbn", todayIso, 50_250_000L),
            PriceSnapshotEntity("px_bbca", "asset_bbca", todayIso, 10_650L),
            PriceSnapshotEntity("px_gold", "asset_gold", todayIso, 1_780_000L),
            PriceSnapshotEntity("px_btc", "asset_btc", todayIso, 98_500L, "USD"),
            PriceSnapshotEntity("px_depo", "asset_depo", todayIso, 20_520_000L)
        )

        val goals = listOf(
            GoalEntity("goal_emergency", "acc_inv_emergency", "Dana Darurat 6 Bulan", "Shield", 60_000_000L, currentYm.plusMonths(6).atEndOfMonth().toString(), GoalCompletionMode.CONSUMPTION.name, GoalStatus.ACTIVE.name, isAutoDeposit = true),
            GoalEntity("goal_laptop", "acc_goal_laptop", "Laptop Kerja Pro", "Laptop", 24_000_000L, currentYm.plusMonths(9).atEndOfMonth().toString(), GoalCompletionMode.CAPITALIZE_ASSET.name, GoalStatus.ACTIVE.name, isAutoDeposit = false),
            GoalEntity("goal_hp", "acc_goal_hp", "HP Flagship", "Smartphone", 18_500_000L, hpMonth, GoalCompletionMode.CAPITALIZE_ASSET.name, GoalStatus.REALIZED.name, isAutoDeposit = false, realizedEntryId = realizedEntryId)
        )

        val dueDaySoon = today.plusDays(4).dayOfMonth.coerceIn(1, 28)
        val recurringRules = listOf(
            RecurringRuleEntity("rec_gaji", "Gaji Bulanan", 18_500_000L, "acc_inc_gaji", "acc_bca", RuleKind.CASHFLOW.name, 2, months.first().toString(), lastGeneratedMonth = currentYm.toString()),
            RecurringRuleEntity("rec_pln", "Listrik PLN & WiFi", 890_000L, "acc_bca", "acc_exp_tagihan", RuleKind.CASHFLOW.name, 4, months.first().toString(), lastGeneratedMonth = currentYm.toString()),
            RecurringRuleEntity("rec_darurat", "Auto-Debit Dana Darurat", 2_500_000L, "acc_bca", "acc_inv_emergency", RuleKind.CASHFLOW.name, 3, months.first().toString(), lastGeneratedMonth = currentYm.toString(), goalId = "goal_emergency"),
            RecurringRuleEntity("rec_stnk", "Motor ADV (Tahunan)", 685_000L, "acc_bca", "acc_exp_pajak", RuleKind.TAX.name, dueDaySoon, months.first().toString()),
            RecurringRuleEntity("rec_premi", "Premi Asuransi Kesehatan", 750_000L, "acc_jago", "acc_exp_tagihan", RuleKind.PREMI.name, 24, months.first().toString())
        )

        // Compute immutable historical monthly snapshots
        val snapshots = months.mapIndexed { idx, ym ->
            val summary = LedgerEngine.computeMonthlySummary(ym, accounts, categories, entries, lines)
            NetWorthSnapshotEntity(
                periodMonth = ym.toString(),
                closedAt = System.currentTimeMillis() - ((5 - idx) * 86_400_000L),
                totalAssetsMinor = summary.totalAssetsMinor,
                totalLiabilitiesMinor = summary.totalLiabilitiesMinor,
                liquidNetWorthMinor = summary.liquidNetWorthMinor,
                totalNetWorthMinor = summary.totalNetWorthMinor,
                savingsTotalMinor = summary.totalSavingsPortfolioMinor,
                incomeMinor = summary.totalIncomeMinor,
                expenseMinor = summary.totalExpenseMinor,
                savingsDepositMinor = summary.savingsDepositMinor,
                savingsWithdrawMinor = summary.savingsWithdrawMinor,
                nonDebtSavingsMinor = summary.nonDebtSavingsMinor
            )
        }

        val fxRates = listOf(
            FxRateEntity("fx_usd", "USD", todayIso, 16_450.0),
            FxRateEntity("fx_sgd", "SGD", todayIso, 12_250.0),
            FxRateEntity("fx_eur", "EUR", todayIso, 17_600.0)
        )

        val budgets = listOf(
            BudgetAllocationEntity("bud_needs", "NEEDS", "Kebutuhan Tetap & Variabel", 50.0, 9_250_000L),
            BudgetAllocationEntity("bud_wants", "WANTS", "Keinginan & Gaya Hidup", 30.0, 5_550_000L),
            BudgetAllocationEntity("bud_savings", "SAVINGS", "Tabungan & Investasi", 20.0, 3_700_000L)
        )

        val rules = listOf(
            CategoryRuleEntity("rule_kopi", "(kopi|starbucks|kenangan|fore)", "acc_exp_hiburan", "Hiburan & Kopi"),
            CategoryRuleEntity("rule_makan", "(gofood|grabfood|warung|resto|warteg|makan)", "acc_exp_makan", "Makan & Minum"),
            CategoryRuleEntity("rule_transport", "(pertamina|shell|goride|grabbike|toll|parkir)", "acc_exp_transport", "Transportasi"),
            CategoryRuleEntity("rule_pln", "(pln|biznet|indihome|pdam|telkom)", "acc_exp_tagihan", "Tagihan & Utilitas")
        )

        val vault = BeneficiaryVaultEntity(
            id = "primary",
            emergencyContactName = "Siti Rahmawati",
            emergencyContactRelation = "Pasangan",
            emergencyContactPhone = "0812-3456-7890",
            checkInIntervalDays = 90,
            lastCheckInDate = today.minusDays(22).toString(),
            bankLocationMap = "Bank BCA (Cabang Sudirman), Bank Jago (Digital), Bibit & Stockbit (terdaftar email utama)",
            policyLocationNotes = "Map dokumen biru di lemari arsip rumah: BPKB Motor, Polis Asuransi, Akta & Sertifikat."
        )

        val settings = AppSettingsEntity(
            id = "default",
            isProMode = false,
            isDemoDataLoaded = true,
            lastSyncTime = System.currentTimeMillis(),
            syncLabel = "Lokal"
        )

        return SeedBundle(
            accounts, categories, entries, lines, debts, schedules, assets,
            prices, goals, recurringRules, snapshots, fxRates, budgets, rules, vault, settings
        )
    }
}
