package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.formatMonthShortId
import com.example.core.formatPercentId
import com.example.core.formatRupiah
import com.example.core.formatRupiahCompact
import com.example.core.parseIndonesianNumberToMinor
import com.example.data.model.GoalCompletionMode
import com.example.data.model.GoalEntity
import com.example.data.model.GoalStatus
import com.example.ui.FinanceDashboardData
import com.example.ui.components.DonutChart
import com.example.ui.components.ObsidianCard
import com.example.ui.components.TouchMonthlyBarChart
import com.example.ui.components.obsidianTextFieldColors
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.LavenderStart
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextOnLime
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.time.YearMonth

@Composable
fun SavingsInvestScreen(
    data: FinanceDashboardData,
    onAddGoal: (name: String, targetMinor: Long, dueDateIso: String, mode: GoalCompletionMode, isAuto: Boolean) -> Unit,
    onRealizeGoal: (GoalEntity) -> Unit,
    onRunPortfolioAi: () -> Unit
) {
    var showAddGoal by remember { mutableStateOf(false) }
    var chartMode by remember { mutableIntStateOf(0) } // 0=Per bulan, 1=Total akhir bulan
    var sortBy by remember { mutableStateOf("PROGRES") }

    val holdings = data.holdings
    val totalPortfolioValue = holdings.sumOf { it.marketValueIdrMinor }
    val totalUnrealized = holdings.sumOf { it.unrealizedTotalMinor }
    val totalPureReturn = holdings.sumOf { it.pureReturnIdrMinor }
    val totalFxGain = holdings.sumOf { it.fxGainLossIdrMinor }
    val monthlyRows = data.monthlyRows
    val currentYearStr = data.selectedMonth.year.toString()
    val yearDeposits = monthlyRows.filter { it.periodMonth.startsWith(currentYearStr) }.sumOf { it.depositMinor }

    val sortedGoals = remember(data.goals, sortBy, data.lines) {
        when (sortBy) {
            "TENGGAT" -> data.goals.sortedBy { it.dueDate }
            "NOMINAL" -> data.goals.sortedByDescending { it.targetMinor }
            else -> data.goals.sortedByDescending {
                if (it.targetMinor > 0L) data.accountBalance(it.assetAccountId).toDouble() / it.targetMinor else 0.0
            }
        }
    }

    if (showAddGoal) {
        AddGoalDialog(onSave = { n, t, d, m, a -> onAddGoal(n, t, d, m, a); showAddGoal = false }) { showAddGoal = false }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Donut Gauge + 3 Mini KPIs
        item {
            ObsidianCard {
                DonutChart(
                    items = holdings.map { it.asset.assetClass to it.marketValueIdrMinor },
                    centerTitle = "Total Portofolio",
                    centerValue = formatRupiahCompact(totalPortfolioValue),
                    sizeDp = 164.dp,
                    strokeDp = 20.dp,
                    showLegend = false,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniKpiBox("Setoran bln ini", formatRupiahCompact(data.summary.savingsDepositMinor), LimeAccent, Modifier.weight(1f))
                    MiniKpiBox("Setoran thn ini", formatRupiahCompact(yearDeposits), LavenderStart, Modifier.weight(1f))
                    MiniKpiBox(
                        "Untung/rugi",
                        formatRupiahCompact(totalUnrealized),
                        if (totalUnrealized >= 0) LimeAccent else CoralAlert,
                        Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. Goals List
        item {
            ObsidianCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Rencana Tabungan Saya", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    OutlinedButton(onClick = { showAddGoal = true }, modifier = Modifier.testTag("btn_add_goal")) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = LimeAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Target baru", color = LimeAccent, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PROGRES" to "Progres", "TENGGAT" to "Tenggat", "NOMINAL" to "Nominal").forEach { (k, l) ->
                        FilterChip(
                            selected = sortBy == k,
                            onClick = { sortBy = k },
                            label = { Text(l, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                sortedGoals.forEach { goal ->
                    val saved = if (goal.goalStatus == GoalStatus.REALIZED) goal.targetMinor else data.accountBalance(goal.assetAccountId).coerceAtLeast(0L)
                    val pct = if (goal.targetMinor > 0L) (saved.toFloat() / goal.targetMinor.toFloat()).coerceIn(0f, 1f) else 0f
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianSurfaceElevated)
                            .padding(12.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Text(goal.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                if (goal.isAutoDeposit) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Default.Loop, contentDescription = "Otomatis", tint = LimeAccent, modifier = Modifier.size(14.dp))
                                }
                                if (goal.goalStatus == GoalStatus.REALIZED) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Terealisasi", tint = LimeAccent, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(formatPercentId(pct * 100.0, 0), style = MaterialTheme.typography.labelMedium, color = LimeAccent, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(100.dp)),
                            color = if (goal.goalStatus == GoalStatus.REALIZED) LavenderStart else LimeAccent,
                            trackColor = ObsidianBorder
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("${formatRupiah(saved)} / ${formatRupiah(goal.targetMinor)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    "Mode: ${if (goal.mode == GoalCompletionMode.CAPITALIZE_ASSET) "Kapitalisasi jadi Aset Tetap" else "Konsumsi"} · Tenggat ${goal.dueDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary
                                )
                            }
                            if (goal.goalStatus == GoalStatus.ACTIVE && saved > 0L) {
                                TextButton(onClick = { onRealizeGoal(goal) }) {
                                    Text("Realisasi", color = LavenderStart, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Multi-Asset Multi-Currency Portfolio
        item {
            ObsidianCard {
                Text("Portofolio Multi-Aset & Multi-Kurs", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Imbal Hasil Murni: ${formatRupiah(totalPureReturn, true)} · Selisih Kurs (FX): ${formatRupiah(totalFxGain, true)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = LavenderStart
                )
                Spacer(Modifier.height(10.dp))
                holdings.forEach { h ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(h.asset.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                "${h.asset.assetClass} · ${h.asset.costCurrency} · Est. ${formatPercentId(h.estimatedAnnualReturnPct)}/thn",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary
                            )
                            if (h.fxGainLossIdrMinor != 0L) {
                                Text(
                                    "Murni ${formatRupiahCompact(h.pureReturnIdrMinor)} | Kurs ${formatRupiahCompact(h.fxGainLossIdrMinor)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LavenderStart
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatRupiah(h.marketValueIdrMinor), style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text(
                                formatPercentId(h.unrealizedPct),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (h.unrealizedTotalMinor >= 0) LimeAccent else CoralAlert,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRunPortfolioAi,
                    colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Analisis Diversifikasi AI")
                }
            }
        }

        // 4. Monthly Chart & Snapshot History Table
        item {
            ObsidianCard {
                Text("Riwayat Snapshot Bulanan", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("Dibaca dari tutup buku permanen (bebas hitung mundur retroaktif)", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = chartMode == 0,
                        onClick = { chartMode = 0 },
                        label = { Text("Per bulan") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                    )
                    FilterChip(
                        selected = chartMode == 1,
                        onClick = { chartMode = 1 },
                        label = { Text("Total akhir bulan") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LavenderStart, selectedLabelColor = TextOnLime)
                    )
                }
                Spacer(Modifier.height(10.dp))
                val labels = monthlyRows.map { runCatching { formatMonthShortId(YearMonth.parse(it.periodMonth)) }.getOrDefault(it.periodMonth) }
                val values = monthlyRows.map { if (chartMode == 0) it.depositMinor else it.endingTotalMinor }
                TouchMonthlyBarChart(
                    labels = labels,
                    values = values,
                    barColor = if (chartMode == 0) LimeAccent else LavenderStart
                )
                Spacer(Modifier.height(14.dp))
                monthlyRows.reversed().forEach { row ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurfaceElevated)
                            .padding(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(row.periodMonth, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Akhir: ${formatRupiahCompact(row.endingTotalMinor)}", style = MaterialTheme.typography.titleSmall, color = LimeAccent, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Setor ${formatRupiahCompact(row.depositMinor)} · Tarik ${formatRupiahCompact(row.withdrawMinor)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("% Netto: ${formatPercentId(row.nonDebtSavingRatePct)}", style = MaterialTheme.typography.labelSmall, color = LavenderStart)
                        }
                        Text(
                            "Naik: ${formatRupiah(row.deltaMinor, true)} (${formatPercentId(row.deltaPct)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (row.deltaMinor >= 0) LimeAccent else CoralAlert
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniKpiBox(label: String, value: String, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurfaceElevated)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            .padding(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextTertiary, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun AddGoalDialog(
    onSave: (String, Long, String, GoalCompletionMode, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var due by remember { mutableStateOf(YearMonth.now().plusMonths(12).atEndOfMonth().toString()) }
    var mode by remember { mutableStateOf(GoalCompletionMode.CAPITALIZE_ASSET) }
    var auto by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        ObsidianCard(backgroundColor = ObsidianSurfaceHigh) {
            Text("Target Tabungan Baru", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama target") }, singleLine = true, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Nominal target (Rp)") }, singleLine = true, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Tenggat (YYYY-MM-DD)") }, singleLine = true, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Text("Mode Realisasi", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == GoalCompletionMode.CAPITALIZE_ASSET,
                    onClick = { mode = GoalCompletionMode.CAPITALIZE_ASSET },
                    label = { Text("Aset Tetap", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                )
                FilterChip(
                    selected = mode == GoalCompletionMode.CONSUMPTION,
                    onClick = { mode = GoalCompletionMode.CONSUMPTION },
                    label = { Text("Konsumsi", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Batal", color = TextSecondary) }
                Button(
                    onClick = {
                        val amt = parseIndonesianNumberToMinor(target) ?: return@Button
                        onSave(name.ifBlank { "Target Baru" }, amt, due, mode, auto)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime)
                ) { Text("Buat") }
            }
        }
    }
}
