package com.example.domain

import com.example.core.parseIndonesianNumberToMinor
import com.example.data.model.AccountEntity
import com.example.data.model.AccountSubtype
import com.example.data.model.AccountType
import com.example.data.model.AppSettingsEntity
import com.example.data.model.AssetClass
import com.example.data.model.AssetEntity
import com.example.data.model.CategoryRuleEntity
import com.example.data.model.DebtEntity
import com.example.data.model.DebtKind
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalLineEntity
import com.example.data.model.ZakatBasis
import com.example.data.model.ZakatMode
import java.security.MessageDigest
import java.time.LocalDate
import java.util.UUID
import kotlin.math.pow
import kotlin.math.roundToLong

enum class DebtStrategy(val label: String) {
    AVALANCHE("Avalanche (Bunga Tertinggi)"),
    SNOWBALL("Snowball (Saldo Terkecil)")
}

data class DebtSimulationResult(
    val strategy: DebtStrategy,
    val totalMonths: Int,
    val totalInterestMinor: Long,
    val payoffOrderNames: List<String>
)

data class KprSensitivityRow(
    val shockBps: Int,
    val newRateBps: Int,
    val monthlyPaymentMinor: Long,
    val deltaMonthlyMinor: Long
)

data class QuickTransactionDraft(
    val description: String,
    val amountMinor: Long,
    val fromAccountId: String,
    val fromAccountName: String,
    val toAccountId: String,
    val toAccountName: String,
    val isIncome: Boolean,
    val isTransfer: Boolean
)

data class TaxSbnBenchmark(
    val series: String,
    val couponPct: String,
    val tenor: String,
    val type: String
)

data class TaxCoretaxSummary(
    val hartaCodeTotals: Map<String, Long>,
    val totalHartaMinor: Long,
    val totalUtangMinor: Long,
    val estimatedDepositoTaxMinor: Long,
    val estimatedSbnTaxMinor: Long,
    val estimatedCryptoPph22Minor: Long,
    val zakatNisabMinor: Long,
    val zakatBaseMinor: Long,
    val isWajibZakat: Boolean,
    val zakatDueMinor: Long,
    val sbnBenchmarks: List<TaxSbnBenchmark>
)

data class FireScenarioSeries(
    val name: String,
    val inflationPct: Double,
    val realReturnPct: Double,
    val years: List<Int>,
    val balancesMinor: List<Long>,
    val yearsToFire: Int?
)

data class ParsedStatementRow(
    val id: String = UUID.randomUUID().toString(),
    val dateIso: String,
    val description: String,
    val amountMinor: Long, // positive = CR (inflow), negative = DR (outflow)
    val runningBalanceMinor: Long?,
    val checksumValid: Boolean,
    val isDuplicate: Boolean,
    val fingerprint: String,
    val matchedCategoryAccountId: String?,
    val matchedCategoryLabel: String,
    val matchSource: String // "RULES", "AI", "MANUAL"
)

object ProFinanceEngine {

    val sbnBenchmarks2026 = listOf(
        TaxSbnBenchmark("ORI029T3", "5,45%", "3 thn", "Fixed Rate"),
        TaxSbnBenchmark("ORI029T6", "5,80%", "6 thn", "Fixed Rate"),
        TaxSbnBenchmark("SBR015T2", "6,75%", "2 thn", "Floating w/ Floor"),
        TaxSbnBenchmark("SBR015T4", "6,85%", "4 thn", "Floating w/ Floor")
    )

    fun simulateDebtPayoff(
        debts: List<DebtEntity>,
        remainingPrincipalByDebtId: Map<String, Long>,
        extraMonthlyMinor: Long,
        strategy: DebtStrategy
    ): DebtSimulationResult {
        if (debts.isEmpty()) return DebtSimulationResult(strategy, 0, 0L, emptyList())
        data class ActiveDebt(val debt: DebtEntity, var balance: Long, val basePayment: Long)
        val active = debts.mapNotNull { d ->
            val rem = remainingPrincipalByDebtId[d.id] ?: d.principalOriginalMinor
            if (rem <= 0L) null else ActiveDebt(d, rem, LedgerEngine.estimateMonthlyInstallment(d))
        }.toMutableList()
        if (active.isEmpty()) return DebtSimulationResult(strategy, 0, 0L, emptyList())

        var totalInterest = 0L
        val order = mutableListOf<String>()
        var month = 0
        val maxMonths = 480 // 40 years safety cap

        while (active.any { it.balance > 0L } && month < maxMonths) {
            month++
            var snowballPool = extraMonthlyMinor
            // Pay minimums first
            for (d in active) {
                if (d.balance <= 0L) continue
                val monthlyRate = (d.debt.annualRateBps / 10000.0) / 12.0
                val interest = (d.balance * monthlyRate).roundToLong()
                totalInterest += interest
                val principalPay = (d.basePayment - d.debt.monthlyAdminFeeMinor - interest).coerceAtLeast(0L)
                if (principalPay >= d.balance) {
                    snowballPool += (principalPay - d.balance)
                    d.balance = 0L
                    order.add(d.debt.name)
                } else {
                    d.balance -= principalPay
                }
            }
            // Apply extra pool per strategy
            val targetOrder = if (strategy == DebtStrategy.AVALANCHE) {
                active.filter { it.balance > 0L }.sortedByDescending { it.debt.annualRateBps }
            } else {
                active.filter { it.balance > 0L }.sortedBy { it.balance }
            }
            for (d in targetOrder) {
                if (snowballPool <= 0L) break
                val applied = snowballPool.coerceAtMost(d.balance)
                d.balance -= applied
                snowballPool -= applied
                if (d.balance == 0L) order.add(d.debt.name)
            }
        }
        return DebtSimulationResult(strategy, month, totalInterest, order.distinct())
    }

    fun computeKprSensitivity(
        kprRemainingPrincipalMinor: Long,
        remainingTenorMonths: Int,
        currentRateBps: Int,
        biRateBps: Int = 625
    ): List<KprSensitivityRow> {
        if (kprRemainingPrincipalMinor <= 0L || remainingTenorMonths <= 0) return emptyList()
        fun calcPayment(rateBps: Int): Long {
            val r = (rateBps / 10000.0) / 12.0
            val factor = (1.0 + r).pow(remainingTenorMonths.toDouble())
            return (kprRemainingPrincipalMinor * (r * factor) / (factor - 1.0)).roundToLong()
        }
        val baseRate = maxOf(currentRateBps, biRateBps)
        val basePay = calcPayment(baseRate)
        return listOf(0, 50, 100, 150, 200).map { shock ->
            val newRate = baseRate + shock
            val pay = calcPayment(newRate)
            KprSensitivityRow(shock, newRate, pay, pay - basePay)
        }
    }

    /**
     * Parses Indonesian natural language like:
     * "makan 45rb gopay, parkir 3rb tunai"
     * "gaji 15jt bca"
     * "transfer bca ke bibit 2jt"
     */
    fun parseNaturalLanguageInput(
        raw: String,
        accounts: List<AccountEntity>
    ): List<QuickTransactionDraft> {
        val segments = raw.split(",", ";", "\n").map { it.trim() }.filter { it.isNotEmpty() }
        val liquidAccounts = accounts.filter {
            it.accountType == AccountType.ASSET && it.accountSubtype in setOf(
                AccountSubtype.CASH, AccountSubtype.BANK, AccountSubtype.EWALLET, AccountSubtype.INVESTMENT
            )
        }
        val defaultCash = liquidAccounts.firstOrNull { it.accountSubtype == AccountSubtype.BANK }
            ?: liquidAccounts.firstOrNull()
            ?: return emptyList()
        val defaultExpense = accounts.firstOrNull { it.accountType == AccountType.EXPENSE } ?: return emptyList()
        val defaultIncome = accounts.firstOrNull { it.accountType == AccountType.INCOME }

        val amountRegex = Regex("(\\d+(?:[.,]\\d+)?)\\s*(jt|juta|rb|ribu|k|m)?", RegexOption.IGNORE_CASE)

        return segments.mapNotNull { seg ->
            val lower = seg.lowercase()
            val match = amountRegex.find(lower) ?: return@mapNotNull null
            val num = match.groupValues[1].replace(",", ".").toDoubleOrNull() ?: return@mapNotNull null
            val unit = match.groupValues[2].lowercase()
            val mult = when (unit) {
                "jt", "juta" -> 1_000_000.0
                "m" -> 1_000_000_000.0
                "rb", "ribu", "k" -> 1_000.0
                else -> 1.0
            }
            val amountMinor = (num * mult).roundToLong()
            if (amountMinor <= 0L) return@mapNotNull null

            val isTransfer = lower.contains("transfer") || lower.contains(" ke ") || lower.contains("top up") || lower.contains("topup")
            val isIncome = !isTransfer && listOf("gaji", "bonus", "dividen", "kupon", "terima", "fee", "honor", "masuk").any { lower.contains(it) }

            val matchedAccs = liquidAccounts.filter { acc ->
                val short = acc.name.lowercase().replace("bank ", "").replace("e-wallet ", "").trim()
                lower.contains(short) || lower.contains(acc.name.lowercase())
            }
            val description = seg.replace(match.value, "").trim()
                .replace(Regex("\\s+"), " ")
                .replaceFirstChar { it.uppercase() }
                .ifBlank { "Transaksi Cepat" }

            when {
                isTransfer && matchedAccs.size >= 2 -> {
                    val fromIdx = lower.indexOf(matchedAccs[0].name.lowercase().replace("bank ", "").trim())
                    val toIdx = lower.indexOf(matchedAccs[1].name.lowercase().replace("bank ", "").trim())
                    val (from, to) = if (fromIdx <= toIdx) matchedAccs[0] to matchedAccs[1] else matchedAccs[1] to matchedAccs[0]
                    QuickTransactionDraft(description, amountMinor, from.id, from.name, to.id, to.name, isIncome = false, isTransfer = true)
                }
                isIncome -> {
                    val to = matchedAccs.firstOrNull() ?: defaultCash
                    val from = accounts.firstOrNull { acc ->
                        acc.accountType == AccountType.INCOME && lower.contains(acc.name.lowercase().split(" ").first())
                    } ?: defaultIncome ?: return@mapNotNull null
                    QuickTransactionDraft(description, amountMinor, from.id, from.name, to.id, to.name, isIncome = true, isTransfer = false)
                }
                else -> {
                    val from = matchedAccs.firstOrNull() ?: defaultCash
                    val to = matchExpenseCategory(lower, accounts) ?: defaultExpense
                    QuickTransactionDraft(description, amountMinor, from.id, from.name, to.id, to.name, isIncome = false, isTransfer = false)
                }
            }
        }
    }

    private fun matchExpenseCategory(lower: String, accounts: List<AccountEntity>): AccountEntity? {
        val expenses = accounts.filter { it.accountType == AccountType.EXPENSE }
        val keywordMap = mapOf(
            listOf("makan", "kopi", "nasi", "bakso", "resto", "cafe", "minum", "sarapan", "snack") to "Makan",
            listOf("parkir", "bensin", "pertalite", "pertamax", "gojek", "grab", "tol", "ojol", "transport") to "Transport",
            listOf("listrik", "pln", "wifi", "internet", "air", "pdam", "sewa", "kos", "kontrakan") to "Tagihan",
            listOf("belanja", "indomaret", "alfamart", "supermarket", "tokopedia", "shopee") to "Belanja",
            listOf("dokter", "obat", "apotek", "klinik", "rumah sakit") to "Kesehatan",
            listOf("nonton", "bioskop", "netflix", "spotify", "game", "hiburan") to "Hiburan"
        )
        for ((keys, target) in keywordMap) {
            if (keys.any { lower.contains(it) }) {
                expenses.firstOrNull { it.name.contains(target, ignoreCase = true) }?.let { return it }
            }
        }
        return expenses.firstOrNull()
    }

    fun computeTaxAndZakat(
        settings: AppSettingsEntity,
        balanceSheet: BalanceSheetReport,
        assets: List<AssetEntity>,
        assetMarketValues: Map<String, Long>,
        monthlyIncomeMinor: Long,
        monthlyExpenseMinor: Long
    ): TaxCoretaxSummary {
        // Coretax Lampiran L-1 3-digit asset code grouping
        val codeTotals = linkedMapOf<String, Long>(
            "011 - Kas & Setara Kas (Tunai/Bank/E-Wallet)" to 0L,
            "021 - Piutang" to 0L,
            "031 - Investasi / Sekuritas (RDPU/SBN/Saham/Deposito)" to 0L,
            "041 - Harta Bergerak (Kendaraan/Elektronik)" to 0L,
            "051 - Harta Tidak Bergerak (Properti)" to 0L,
            "061 - Harta Lainnya (Emas/Kripto/Unit Link/JHT)" to 0L
        )
        for ((acc, bal) in balanceSheet.liquidAccounts) {
            codeTotals["011 - Kas & Setara Kas (Tunai/Bank/E-Wallet)"] =
                (codeTotals["011 - Kas & Setara Kas (Tunai/Bank/E-Wallet)"] ?: 0L) + bal.coerceAtLeast(0L)
        }
        for ((_, bal) in balanceSheet.receivableAccounts) {
            codeTotals["021 - Piutang"] = (codeTotals["021 - Piutang"] ?: 0L) + bal.coerceAtLeast(0L)
        }
        for (asset in assets.filter { !it.isDisposed }) {
            val valIdr = assetMarketValues[asset.id] ?: (asset.costBasisMinor * asset.costFxRateToIdr).roundToLong()
            val key = when (asset.clazz) {
                AssetClass.RDPU, AssetClass.SBN, AssetClass.STOCK, AssetClass.DEPOSIT ->
                    "031 - Investasi / Sekuritas (RDPU/SBN/Saham/Deposito)"
                AssetClass.VEHICLE, AssetClass.GADGET -> "041 - Harta Bergerak (Kendaraan/Elektronik)"
                AssetClass.PROPERTY -> "051 - Harta Tidak Bergerak (Properti)"
                AssetClass.GOLD, AssetClass.CRYPTO, AssetClass.INSURANCE_CSV, AssetClass.JHT_DPLK, AssetClass.OTHER ->
                    "061 - Harta Lainnya (Emas/Kripto/Unit Link/JHT)"
            }
            codeTotals[key] = (codeTotals[key] ?: 0L) + valIdr.coerceAtLeast(0L)
        }

        // Instrument tax estimates (editable config 2026)
        val depositoVal = assets.filter { it.clazz == AssetClass.DEPOSIT }.sumOf { assetMarketValues[it.id] ?: it.costBasisMinor }
        val depositoTax = if (depositoVal > 7_500_000L) ((depositoVal * 0.04) * 0.20).roundToLong() else 0L

        val sbnVal = assets.filter { it.clazz == AssetClass.SBN }.sumOf { assetMarketValues[it.id] ?: it.costBasisMinor }
        val sbnTax = ((sbnVal * 0.058) * 0.10).roundToLong() // PP 91/2021 10% final

        val cryptoVal = assets.filter { it.clazz == AssetClass.CRYPTO }.sumOf { assetMarketValues[it.id] ?: it.costBasisMinor }
        val cryptoTax = (cryptoVal * 0.0021).roundToLong() // PMK 50/2025 0.21% PAKD domestic reference

        // Zakat Dual-Standard
        val mode = runCatching { ZakatMode.valueOf(settings.zakatMode) }.getOrDefault(ZakatMode.PROFESI)
        val basis = runCatching { ZakatBasis.valueOf(settings.zakatBasis) }.getOrDefault(ZakatBasis.NETTO)
        val nisab: Long
        val base: Long
        if (mode == ZakatMode.PROFESI) {
            nisab = settings.profesiNisabMonthlyMinor // Default SK BAZNAS No. 15/2026 = Rp7.640.144/bln
            base = if (basis == ZakatBasis.BRUTO) monthlyIncomeMinor else (monthlyIncomeMinor - monthlyExpenseMinor).coerceAtLeast(0L)
        } else {
            nisab = settings.goldPrice24kPerGramMinor * 85L // 85 gr emas 24k aktual
            base = balanceSheet.totalNetWorthMinor.coerceAtLeast(0L)
        }
        val wajib = base >= nisab && nisab > 0L
        val zakatDue = if (wajib) (base * 0.025).roundToLong() else 0L

        return TaxCoretaxSummary(
            hartaCodeTotals = codeTotals,
            totalHartaMinor = codeTotals.values.sum(),
            totalUtangMinor = balanceSheet.totalLiabilitiesMinor,
            estimatedDepositoTaxMinor = depositoTax,
            estimatedSbnTaxMinor = sbnTax,
            estimatedCryptoPph22Minor = cryptoTax,
            zakatNisabMinor = nisab,
            zakatBaseMinor = base,
            isWajibZakat = wajib,
            zakatDueMinor = zakatDue,
            sbnBenchmarks = sbnBenchmarks2026
        )
    }

    fun computeFireProjections(
        startingPortfolioMinor: Long,
        monthlyContributionMinor: Long,
        annualExpenseMinor: Long,
        withdrawalRateBps: Int,
        expectedNominalReturnPct: Double = 9.0,
        windfallMinor: Long = 0L,
        horizonYears: Int = 25
    ): List<FireScenarioSeries> {
        val wr = (withdrawalRateBps / 10000.0).coerceAtLeast(0.02)
        val fireTarget = (annualExpenseMinor / wr).roundToLong()

        val scenarios = listOf(
            Triple("Optimis (Inflasi 2,8%)", 2.8, expectedNominalReturnPct - 2.8),
            Triple("Realistis (Inflasi 4,5%)", 4.5, expectedNominalReturnPct - 4.5),
            Triple("Stress-Test (Inflasi 7,0%)", 7.0, expectedNominalReturnPct - 7.0)
        )
        return scenarios.map { (name, inf, realReturn) ->
            val r = realReturn / 100.0
            val years = (0..horizonYears).toList()
            val balances = mutableListOf<Long>()
            var bal = startingPortfolioMinor.toDouble()
            var yearsToFire: Int? = if (bal >= fireTarget && fireTarget > 0) 0 else null
            for (yr in years) {
                balances.add(bal.roundToLong())
                if (yearsToFire == null && fireTarget > 0 && bal >= fireTarget) {
                    yearsToFire = yr
                }
                bal = bal * (1.0 + r) + (monthlyContributionMinor * 12.0) + if (yr == 2) windfallMinor else 0L
            }
            FireScenarioSeries(name, inf, realReturn, years, balances, yearsToFire)
        }
    }

    /**
     * Local zero-upload CSV bank statement parser supporting Indonesian numbers,
     * DB/CR indicators, running balance checksum verification, and duplicate fingerprint detection.
     */
    fun parseStatementCsv(
        csvText: String,
        existingFingerprints: Set<String>,
        rules: List<CategoryRuleEntity>,
        accounts: List<AccountEntity>
    ): List<ParsedStatementRow> {
        val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()
        val result = mutableListOf<ParsedStatementRow>()
        val fallbackExp = accounts.firstOrNull { it.accountType == AccountType.EXPENSE }
        val fallbackInc = accounts.firstOrNull { it.accountType == AccountType.INCOME }
        var prevBalance: Long? = null

        for (line in lines) {
            if (line.lowercase().startsWith("tanggal") || line.lowercase().startsWith("date")) continue
            val parts = splitCsvLine(line)
            if (parts.size < 3) continue
            val dateRaw = parts[0].trim()
            val dateIso = normalizeDate(dateRaw)
            val desc = parts[1].trim()
            val amountRaw = parts[2].trim()
            val balanceRaw = parts.getOrNull(3)?.trim()
            val amountSigned = parseIndonesianNumberToMinor(amountRaw) ?: continue
            val runningBal = balanceRaw?.let { parseIndonesianNumberToMinor(it) }

            val checksumValid = if (prevBalance != null && runningBal != null) {
                (prevBalance + amountSigned) == runningBal
            } else true
            prevBalance = runningBal

            val fp = sha256Short("$dateIso|$desc|$amountSigned")
            val isDup = fp in existingFingerprints

            // Layer 1: Deterministic local rules engine
            val matchedRule = rules.firstOrNull { rule ->
                runCatching { Regex(rule.pattern, RegexOption.IGNORE_CASE).containsMatchIn(desc) }.getOrDefault(false)
            }
            val (catId, catLabel, source) = if (matchedRule != null) {
                Triple(matchedRule.targetAccountId, matchedRule.targetLabel, "RULES")
            } else if (amountSigned >= 0L) {
                Triple(fallbackInc?.id, fallbackInc?.name ?: "Pendapatan Lainnya", "PERLU_KONFIRMASI")
            } else {
                Triple(fallbackExp?.id, fallbackExp?.name ?: "Belum Diklasifikasi", "PERLU_KONFIRMASI")
            }

            result.add(
                ParsedStatementRow(
                    dateIso = dateIso,
                    description = desc,
                    amountMinor = amountSigned,
                    runningBalanceMinor = runningBal,
                    checksumValid = checksumValid,
                    isDuplicate = isDup,
                    fingerprint = fp,
                    matchedCategoryAccountId = catId,
                    matchedCategoryLabel = catLabel,
                    matchSource = source
                )
            )
        }
        return result
    }

    private fun splitCsvLine(line: String): List<String> {
        val delim = if (line.count { it == ';' } > line.count { it == ',' }) ';' else ','
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delim && !inQuotes -> {
                    out.add(cur.toString())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
        }
        out.add(cur.toString())
        return out
    }

    private fun normalizeDate(raw: String): String {
        if (Regex("\\d{4}-\\d{2}-\\d{2}").matches(raw)) return raw
        val parts = raw.split("/", "-").map { it.trim() }
        val year = LocalDate.now().year
        return if (parts.size == 3) {
            val d = parts[0].padStart(2, '0')
            val m = parts[1].padStart(2, '0')
            val y = if (parts[2].length == 2) "20${parts[2]}" else parts[2]
            "$y-$m-$d"
        } else if (parts.size == 2) {
            val d = parts[0].padStart(2, '0')
            val m = parts[1].padStart(2, '0')
            "$year-$m-$d"
        } else {
            LocalDate.now().toString()
        }
    }

    fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(16)
    }

    fun exportToBeancount(
        accounts: List<AccountEntity>,
        entries: List<JournalEntryEntity>,
        lines: List<JournalLineEntity>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("; Exported from NeracaKu (Double-Entry Ledger)")
        sb.appendLine("option \"title\" \"Laporan Keuangan Pribadi\"")
        sb.appendLine("option \"operating_currency\" \"IDR\"")
        sb.appendLine()
        val accMap = accounts.associateBy { it.id }
        val beancountName: (AccountEntity) -> String = { acc ->
            val prefix = when (acc.accountType) {
                AccountType.ASSET -> "Assets"
                AccountType.LIABILITY -> "Liabilities"
                AccountType.EQUITY -> "Equity"
                AccountType.INCOME -> "Income"
                AccountType.EXPENSE -> "Expenses"
            }
            "$prefix:${acc.name.replace(Regex("[^A-Za-z0-9]"), "")}"
        }
        accounts.forEach { acc ->
            sb.appendLine("2026-01-01 open ${beancountName(acc)} IDR")
        }
        sb.appendLine()
        val linesByEntry = lines.groupBy { it.entryId }
        for (entry in entries.sortedBy { it.entryDate }) {
            val flag = if (entry.journalStatus == com.example.data.model.JournalStatus.VOIDED) "!" else "*"
            sb.appendLine("${entry.entryDate} $flag \"${entry.description.replace("\"", "'")}\"")
            linesByEntry[entry.id].orEmpty().forEach { line ->
                val acc = accMap[line.accountId] ?: return@forEach
                val signed = if (line.lineDirection == com.example.data.model.LineDirection.DR) line.amountIdrMinor else -line.amountIdrMinor
                sb.appendLine("  ${beancountName(acc).padEnd(36)} $signed IDR")
            }
            sb.appendLine()
        }
        return sb.toString()
    }
}
