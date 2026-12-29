package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.formatPercentId
import com.example.core.formatRupiah
import com.example.core.formatRupiahCompact
import com.example.core.parseIndonesianNumberToMinor
import com.example.core.redactPii
import com.example.data.model.AccountType
import com.example.data.model.AppSettingsEntity
import com.example.data.model.ZakatBasis
import com.example.data.model.ZakatMode
import com.example.domain.ParsedStatementRow
import com.example.domain.ProFinanceEngine
import com.example.ui.FinanceDashboardData
import com.example.ui.components.FireScenarioChart
import com.example.ui.components.ObsidianCard
import com.example.ui.components.obsidianTextFieldColors
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.LavenderStart
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextOnLime
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun TaxZakatScreen(
    data: FinanceDashboardData,
    onSaveSettings: (AppSettingsEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val assetValues = data.holdings.associate { it.asset.id to it.marketValueIdrMinor }
    val summary = remember(data.settings, data.balanceSheet, data.assets, assetValues, data.summary) {
        ProFinanceEngine.computeTaxAndZakat(
            settings = data.settings,
            balanceSheet = data.balanceSheet,
            assets = data.assets,
            assetMarketValues = assetValues,
            monthlyIncomeMinor = data.summary.totalIncomeMinor,
            monthlyExpenseMinor = data.summary.totalExpenseMinor
        )
    }
    val zMode = runCatching { ZakatMode.valueOf(data.settings.zakatMode) }.getOrDefault(ZakatMode.PROFESI)
    val zBasis = runCatching { ZakatBasis.valueOf(data.settings.zakatBasis) }.getOrDefault(ZakatBasis.NETTO)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Coretax L-1 3-digit codes
        item {
            ObsidianCard {
                Text("SPT Tahunan OP Coretax (Lampiran L-1)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("Pemetaan akun otomatis ke kode harta 3 digit (Config JSON 2026)", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                Spacer(Modifier.height(10.dp))
                summary.hartaCodeTotals.forEach { (label, value) ->
                    KvRow(label, formatRupiahCompact(value), LimeAccent)
                }
                Spacer(Modifier.height(6.dp))
                KvRow("Total Harta (Bagian A)", formatRupiah(summary.totalHartaMinor), LimeAccent)
                KvRow("Total Utang (Bagian B)", formatRupiah(summary.totalUtangMinor), CoralAlert)
            }
        }

        // Indonesian Instrument Tax Estimator
        item {
            ObsidianCard {
                Text("Estimasi Pajak Instrumen Indonesia", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                KvRow("Deposito (PPh Final 20% > Rp7,5 jt)", formatRupiah(summary.estimatedDepositoTaxMinor))
                KvRow("SBN Ritel (PPh Final 10%, PP 91/2021)", formatRupiah(summary.estimatedSbnTaxMinor))
                KvRow("Kripto (PPh 22 0,21% PAKD, PMK 50/2025)", formatRupiah(summary.estimatedCryptoPph22Minor))
                Spacer(Modifier.height(8.dp))
                Text("Benchmark SBN Ritel 2026:", style = MaterialTheme.typography.labelSmall, color = LavenderStart)
                summary.sbnBenchmarks.forEach { b ->
                    Text("• ${b.series} (${b.tenor}): ${b.couponPct} — ${b.type}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Catatan: Reksa dana bukan objek PPh. Dividen BEI 0% jika direinvestasikan min. 3 tahun (PMK 18/2021). JHT/DPLK PP 68/2009: 0% s.d. Rp50 jt (jendela 2 thn).",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary
                )
            }
        }

        // Zakat Dual-Standard Calculator
        item {
            ObsidianCard {
                Text("Kalkulator Zakat Dual-Standar (2,5%)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("Profesi (SK BAZNAS 15/2026: Rp7.640.144/bln) vs Maal (85 gr emas 24k)", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = zMode == ZakatMode.PROFESI,
                        onClick = { onSaveSettings(data.settings.copy(zakatMode = ZakatMode.PROFESI.name)) },
                        label = { Text("Zakat Profesi") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                    )
                    FilterChip(
                        selected = zMode == ZakatMode.MAAL,
                        onClick = { onSaveSettings(data.settings.copy(zakatMode = ZakatMode.MAAL.name)) },
                        label = { Text("Zakat Maal") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                    )
                }
                if (zMode == ZakatMode.PROFESI) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = zBasis == ZakatBasis.BRUTO,
                            onClick = { onSaveSettings(data.settings.copy(zakatBasis = ZakatBasis.BRUTO.name)) },
                            label = { Text("Basis Bruto") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LavenderStart, selectedLabelColor = TextOnLime)
                        )
                        FilterChip(
                            selected = zBasis == ZakatBasis.NETTO,
                            onClick = { onSaveSettings(data.settings.copy(zakatBasis = ZakatBasis.NETTO.name)) },
                            label = { Text("Basis Netto") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LavenderStart, selectedLabelColor = TextOnLime)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                KvRow("Nisab Acuan", formatRupiah(summary.zakatNisabMinor))
                KvRow("Dasar Hitung", formatRupiah(summary.zakatBaseMinor))
                KvRow(
                    "Status",
                    if (summary.isWajibZakat) "Wajib Zakat" else "Di Bawah Nisab",
                    if (summary.isWajibZakat) LimeAccent else TextSecondary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Zakat Terutang: ${formatRupiah(summary.zakatDueMinor)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (summary.isWajibZakat) LimeAccent else TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun FireProjectionScreen(
    data: FinanceDashboardData,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var monthlyContribText by remember { mutableStateOf("6000000") }
    var annualExpText by remember { mutableStateOf((data.summary.totalExpenseMinor.coerceAtLeast(8_000_000L) * 12).toString()) }
    var windfallText by remember { mutableStateOf("50000000") }
    var wrBps by remember { mutableStateOf(data.settings.fireWithdrawalRateBps) }

    val startPortfolio = data.holdings.sumOf { it.marketValueIdrMinor }
    val contrib = parseIndonesianNumberToMinor(monthlyContribText) ?: 0L
    val annualExp = parseIndonesianNumberToMinor(annualExpText) ?: 100_000_000L
    val windfall = parseIndonesianNumberToMinor(windfallText) ?: 0L
    val fireTarget = (annualExp / (wrBps / 10000.0)).toLong()

    val scenarios = remember(startPortfolio, contrib, annualExp, wrBps, windfall) {
        ProFinanceEngine.computeFireProjections(startPortfolio, contrib, annualExp, wrBps, windfallMinor = windfall)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ObsidianCard {
                Text("Target Dana FIRE (${formatPercentId(wrBps / 100.0, 1)} SWR)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text(formatRupiahCompact(fireTarget), style = MaterialTheme.typography.displayMedium, color = LimeAccent, fontWeight = FontWeight.Bold)
                Text("Portofolio saat ini: ${formatRupiahCompact(startPortfolio)}", style = MaterialTheme.typography.bodySmall, color = LavenderStart)
                Spacer(Modifier.height(12.dp))
                FireScenarioChart(scenarios, fireTarget)
            }
        }

        item {
            ObsidianCard {
                Text("Parameter Simulasi", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = monthlyContribText, onValueChange = { monthlyContribText = it }, label = { Text("Kontribusi rutin / bulan (Rp)") }, singleLine = true, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = annualExpText, onValueChange = { annualExpText = it }, label = { Text("Target pengeluaran / tahun (Rp)") }, singleLine = true, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = windfallText, onValueChange = { windfallText = it }, label = { Text("Windfall satu kali di thn ke-2 (Rp)") }, singleLine = true, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(300 to "3,0%", 350 to "3,5%", 400 to "4,0%").forEach { (bps, lbl) ->
                        FilterChip(
                            selected = wrBps == bps,
                            onClick = { wrBps = bps },
                            label = { Text("SWR $lbl") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                        )
                    }
                }
            }
        }

        item {
            ObsidianCard {
                Text("Hasil 3 Skenario Inflasi Indonesia", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                scenarios.forEach { sc ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(12.dp)).background(ObsidianSurfaceElevated).padding(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(sc.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                sc.yearsToFire?.let { "FIRE: $it thn" } ?: "> 25 thn",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (sc.yearsToFire != null && sc.yearsToFire <= 15) LimeAccent else LavenderStart,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text("Return riil: ${formatPercentId(sc.realReturnPct)}/thn · Nilai thn ke-25: ${formatRupiahCompact(sc.balancesMinor.lastOrNull() ?: 0L)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun StatementImportScreen(
    data: FinanceDashboardData,
    onCommitRow: (dateIso: String, desc: String, drId: String, crId: String, amount: Long, fingerprint: String) -> Unit,
    onRequestAiCategorize: (List<String>) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var preset by remember { mutableStateOf("BCA") }
    var csvText by remember {
        mutableStateOf(
            "Tanggal,Keterangan,Nominal,Saldo\n" +
                "2026-12-20,TRSF E-BANKING KOPI KENANGAN,-38.000,12.462.000\n" +
                "2026-12-21,QRIS WARTEG BAHARI,-25.000,12.437.000\n" +
                "2026-12-22,BONUS PROYEK DESAIN,1.500.000,13.937.000"
        )
    }
    var previewRows by remember { mutableStateOf<List<ParsedStatementRow>>(emptyList()) }
    val existingFps = remember(data.entries) { data.entries.mapNotNull { it.importFingerprint }.toSet() }
    val bankAcc = data.accounts.firstOrNull { it.accountType == AccountType.ASSET }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ObsidianCard {
                Text("Impor Mutasi (Zero-Upload Parser)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("Parsing 100% lokal di perangkat — cek duplikat & checksum saldo berjalan.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("BCA", "Mandiri", "Jago", "SeaBank", "GoPay", "Bibit", "Stockbit").forEach { bank ->
                        FilterChip(
                            selected = preset == bank,
                            onClick = { preset = bank },
                            label = { Text(bank, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = csvText,
                    onValueChange = { csvText = it },
                    label = { Text("Tempel CSV mutasi ($preset)") },
                    minLines = 5,
                    colors = obsidianTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            previewRows = ProFinanceEngine.parseStatementCsv(csvText, existingFps, data.rules, data.accounts)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Parse & Validasi") }
                    OutlinedButton(
                        onClick = {
                            val unknowns = previewRows.filter { it.matchSource == "PERLU_KONFIRMASI" }.map { redactPii(it.description) }
                            if (unknowns.isNotEmpty()) onRequestAiCategorize(unknowns)
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = LavenderStart, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI", color = LavenderStart)
                    }
                }
            }
        }

        if (previewRows.isNotEmpty()) {
            item {
                ObsidianCard {
                    Text("Pratinjau (${previewRows.size} baris)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    previewRows.forEach { row ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(12.dp)).background(ObsidianSurfaceElevated).padding(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        if (row.checksumValid) Icons.Default.CheckCircle else Icons.Default.Error,
                                        contentDescription = null,
                                        tint = if (row.checksumValid) LimeAccent else CoralAlert,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(row.description, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
                                }
                                Text(formatRupiah(row.amountMinor, true), style = MaterialTheme.typography.titleSmall, color = if (row.amountMinor >= 0) LimeAccent else LavenderStart, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "${row.dateIso} · ${row.matchedCategoryLabel} (${row.matchSource})${if (row.isDuplicate) " · DUPLIKAT" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (row.isDuplicate) AmberWarn else TextSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val bId = bankAcc?.id ?: return@Button
                            previewRows.filter { !it.isDuplicate && it.matchedCategoryAccountId != null }.forEach { r ->
                                val (dr, cr) = if (r.amountMinor >= 0L) bId to r.matchedCategoryAccountId!! else r.matchedCategoryAccountId!! to bId
                                onCommitRow(r.dateIso, r.description, dr, cr, kotlin.math.abs(r.amountMinor), r.fingerprint)
                            }
                            previewRows = emptyList()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Impor Baris Valid (Blokir Duplikat)") }
                }
            }
        }
    }
}
