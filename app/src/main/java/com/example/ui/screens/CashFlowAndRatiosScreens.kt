package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.formatMonthFullId
import com.example.core.formatPercentId
import com.example.core.formatRupiah
import com.example.domain.CategoryBreakdown
import com.example.domain.LedgerEngine
import com.example.ui.FinanceDashboardData
import com.example.ui.components.ObsidianCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.LavenderStart
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextOnLime
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun CashFlowScreen(
    data: FinanceDashboardData,
    onExportCsv: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var periodMode by remember { mutableIntStateOf(0) } // 0=Bulanan, 1=Kuartalan, 2=Tahunan
    val months = remember(data.selectedMonth, periodMode) {
        when (periodMode) {
            1 -> (2 downTo 0).map { data.selectedMonth.minusMonths(it.toLong()) }
            2 -> (11 downTo 0).map { data.selectedMonth.minusMonths(it.toLong()) }
            else -> listOf(data.selectedMonth)
        }
    }
    val label = when (periodMode) {
        1 -> "3 Bulan Terakhir"
        2 -> "12 Bulan Terakhir"
        else -> formatMonthFullId(data.selectedMonth)
    }
    val report = remember(data.entries, data.lines, months) {
        LedgerEngine.computeCashFlowReport(months, label, data.accounts, data.categories, data.entries, data.lines)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Bulanan", "Kuartalan", "Tahunan").forEachIndexed { i, t ->
                        FilterChip(
                            selected = periodMode == i,
                            onClick = { periodMode = i },
                            label = { Text(t, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                        )
                    }
                }
                OutlinedButton(onClick = onExportCsv, modifier = Modifier.height(40.dp)) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = LavenderStart, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("CSV", color = LavenderStart, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        item {
            ObsidianCard {
                Text("Ringkasan Arus Kas · $label", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Text(
                    formatRupiah(report.netCashFlowMinor, true),
                    style = MaterialTheme.typography.displayMedium,
                    color = if (report.netCashFlowMinor >= 0) LimeAccent else CoralAlert,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Inflow", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Text(formatRupiah(report.totalIncomeMinor), color = LimeAccent, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Outflow Tunai", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Text(formatRupiah(report.totalExpenseMinor), color = LavenderStart, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Penyesuaian Non-Kas (Depresiasi)", color = TextTertiary, style = MaterialTheme.typography.bodySmall)
                    Text(formatRupiah(report.depreciationNonCashMinor), color = TextTertiary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            BreakdownGroupCard("Pendapatan Aktif", report.totalActiveIncomeMinor, report.activeIncome, LimeAccent)
        }
        item {
            BreakdownGroupCard("Pendapatan Pasif", report.totalPassiveIncomeMinor, report.passiveIncome, LimeAccent)
        }
        item {
            BreakdownGroupCard("Pengeluaran Tetap (Fixed)", report.totalFixedExpMinor, report.fixedExpenses, LavenderStart)
        }
        item {
            BreakdownGroupCard("Pengeluaran Variabel", report.totalVarExpMinor, report.varExpenses, LavenderStart)
        }
        item {
            BreakdownGroupCard("Pengeluaran Diskresioner", report.totalDiscretionaryExpMinor, report.discretionaryExpenses, CoralAlert)
        }

        item {
            ObsidianCard {
                Text("Aktivitas Tabungan, Investasi & Utang", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                KvRow("Setoran Tabungan/Investasi (Bruto)", formatRupiah(report.grossSavingsMinor))
                KvRow("Penarikan Tabungan", formatRupiah(report.savingsWithdrawMinor))
                KvRow("Tabungan Netto Non-Utang", formatRupiah(report.nonDebtSavingsMinor), LimeAccent)
                KvRow("Pembayaran Pokok Utang", formatRupiah(report.debtPrincipalPaidMinor), LavenderStart)
            }
        }
    }
}

@Composable
private fun BreakdownGroupCard(
    title: String,
    totalMinor: Long,
    items: List<CategoryBreakdown>,
    accent: androidx.compose.ui.graphics.Color
) {
    ObsidianCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(formatRupiah(totalMinor), style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        if (items.isEmpty()) {
            Text("Belum ada data pada kelompok ini.", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        } else {
            items.forEach { cat ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(cat.name, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f))
                    Text("${formatPercentId(cat.percentOfParent)} · ${formatRupiah(cat.amountMinor)}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
fun RatiosScreen(
    data: FinanceDashboardData,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ObsidianCard {
                Text("Evaluasi 8 Rasio Keuangan", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("Periode: ${formatMonthFullId(data.selectedMonth)} · Menghindari false-positive 0% saat pendapatan Rp0", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        items(data.ratios, key = { it.id }) { ratio ->
            ObsidianCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(ratio.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    StatusBadge(ratio.status)
                }
                Spacer(Modifier.height(6.dp))
                Text(ratio.valueText, style = MaterialTheme.typography.displayMedium, color = LimeAccent, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceElevated)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("Rumus: ${ratio.formula}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("Acuan: ${ratio.benchmark}", style = MaterialTheme.typography.labelSmall, color = LavenderStart)
                }
                Spacer(Modifier.height(6.dp))
                Text(ratio.insight, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
fun KvRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color = TextPrimary) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = valueColor, fontWeight = FontWeight.SemiBold)
    }
}
