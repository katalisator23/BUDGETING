package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatDateShortId
import com.example.core.formatMonthFullId
import com.example.core.formatMonthShortId
import com.example.core.formatPercentId
import com.example.core.formatRupiah
import com.example.data.model.AccountType
import com.example.data.model.GoalCompletionMode
import com.example.data.model.GoalStatus
import com.example.data.model.JournalStatus
import com.example.data.model.LineDirection
import com.example.domain.AuditFinding
import com.example.ui.AppDestination
import com.example.ui.FinanceDashboardData
import com.example.ui.components.DirectionKpiCard
import com.example.ui.components.DonutChart
import com.example.ui.components.IndonesianMonthPickerDialog
import com.example.ui.components.InteractiveTimelineScrubber
import com.example.ui.components.ObsidianCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.LavenderEnd
import com.example.ui.theme.LavenderStart
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.LimeAccentDim
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextOnLavender
import com.example.ui.theme.TextOnLime
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.time.YearMonth

@Composable
fun AnalyticsScreen(
    data: FinanceDashboardData,
    onSelectMonth: (YearMonth) -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onFindingAction: (AuditFinding, Boolean) -> Unit,
    onRunDeepAi: () -> Unit
) {
    var activeFilter by remember { mutableStateOf("Semua") }
    var showMonthPicker by remember { mutableStateOf(false) }

    val summary = data.summary
    val selectedMonthIso = data.selectedMonth.toString()
    val monthEntries = remember(data.entries, selectedMonthIso) {
        data.entries.filter { it.entryDate.startsWith(selectedMonthIso) }
    }
    val snaps = remember(data.snapshots) { data.snapshots.sortedBy { it.periodMonth }.takeLast(6) }
    val scrubberLabels = remember(snaps) {
        snaps.map { runCatching { formatMonthShortId(YearMonth.parse(it.periodMonth)) }.getOrDefault(it.periodMonth) }
    }
    val scrubberValues = remember(snaps, activeFilter) {
        snaps.map { s ->
            when (activeFilter) {
                "Pemasukan" -> s.incomeMinor
                "Pengeluaran" -> s.expenseMinor
                "Tabungan" -> s.savingsTotalMinor
                else -> s.totalNetWorthMinor
            }
        }
    }
    val activeScrubberIndex = snaps.indexOfFirst { it.periodMonth == selectedMonthIso }
        .takeIf { it >= 0 } ?: snaps.lastIndex.coerceAtLeast(0)

    if (showMonthPicker) {
        IndonesianMonthPickerDialog(
            current = data.selectedMonth,
            onSelect = onSelectMonth,
            onDismiss = { showMonthPicker = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Filter pills + Month selector
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(100.dp))
                        .clickable { showMonthPicker = true }
                        .padding(horizontal = 12.dp)
                        .testTag("analytics_month_picker"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Pilih Bulan", tint = LimeAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(formatMonthShortId(data.selectedMonth), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
                listOf("Semua", "Pemasukan", "Pengeluaran", "Tabungan").forEach { pill ->
                    val selected = activeFilter == pill
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(if (selected) LimeAccent else ObsidianSurface)
                            .border(1.dp, if (selected) LimeAccent else ObsidianBorder, RoundedCornerShape(100.dp))
                            .clickable { activeFilter = pill }
                            .padding(horizontal = 16.dp)
                            .testTag("filter_pill_${pill.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = pill,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) TextOnLime else TextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Empty month banner with jump button
        if (monthEntries.isEmpty() && data.latestTransactionMonth != null && data.latestTransactionMonth != data.selectedMonth) {
            item {
                ObsidianCard(backgroundColor = LimeAccentDim) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Bulan ini belum ada transaksi", style = MaterialTheme.typography.titleSmall, color = LimeAccent)
                            Text("Data terakhir ada di ${formatMonthFullId(data.latestTransactionMonth!!)}.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        TextButton(onClick = { onSelectMonth(data.latestTransactionMonth!!) }) {
                            Text("Loncat", color = LimeAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. Hero Saldo + Dual Net Worth
        item {
            ObsidianCard {
                Text(
                    text = "Total saldo · ${formatMonthFullId(data.selectedMonth)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(4.dp))
                val heroVal = when (activeFilter) {
                    "Pemasukan" -> summary.totalIncomeMinor
                    "Pengeluaran" -> summary.totalExpenseMinor
                    "Tabungan" -> summary.totalSavingsPortfolioMinor
                    else -> summary.liquidBalanceMinor
                }
                Text(
                    text = formatRupiah(heroVal),
                    style = MaterialTheme.typography.displayLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Total Kekayaan Bersih", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                        Text(formatRupiah(summary.totalNetWorthMinor), style = MaterialTheme.typography.titleSmall, color = LimeAccent, fontWeight = FontWeight.SemiBold)
                    }
                    if (summary.liquidNetWorthMinor != summary.totalNetWorthMinor) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Kekayaan Bersih Likuid", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                            Text(formatRupiah(summary.liquidNetWorthMinor), style = MaterialTheme.typography.titleSmall, color = LavenderStart, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (scrubberLabels.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    InteractiveTimelineScrubber(
                        labels = scrubberLabels,
                        values = scrubberValues,
                        selectedIndex = activeScrubberIndex,
                        onSelectIndex = { idx ->
                            snaps.getOrNull(idx)?.let { snap ->
                                runCatching { YearMonth.parse(snap.periodMonth) }.getOrNull()?.let(onSelectMonth)
                            }
                        }
                    )
                }
            }
        }

        // 3. Two side-by-side KPI cards
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DirectionKpiCard(
                    title = "Total pemasukan",
                    amountMinor = summary.totalIncomeMinor,
                    isIncome = true,
                    modifier = Modifier.weight(1f)
                )
                DirectionKpiCard(
                    title = "Total pengeluaran",
                    amountMinor = summary.totalExpenseMinor,
                    isIncome = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Lavender Banner: Pengeluaran bulan ini
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.horizontalGradient(listOf(LavenderStart, LavenderEnd)))
                    .clickable { onNavigate(AppDestination.CashFlow) }
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .testTag("lavender_expense_banner"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Pengeluaran bulan ini",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextOnLavender.copy(alpha = 0.78f)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        formatRupiah(summary.totalExpenseMinor),
                        style = MaterialTheme.typography.displayMedium,
                        color = TextOnLavender,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(TextOnLavender.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Lihat Arus Kas",
                        tint = TextOnLavender
                    )
                }
            }
        }

        // 5. Recent Transactions (5 latest)
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Riwayat Transaksi", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "Lihat semua",
                        style = MaterialTheme.typography.labelMedium,
                        color = LimeAccent,
                        modifier = Modifier
                            .clickable { onNavigate(AppDestination.Transactions) }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                val recent = monthEntries.take(5).ifEmpty { data.entries.take(5) }
                if (recent.isEmpty()) {
                    Text("Belum ada transaksi tercatat. Ketuk + untuk mulai.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                } else {
                    recent.forEach { entry ->
                        val eLines = data.linesByEntryId[entry.id].orEmpty()
                        val amount = eLines.filter { it.lineDirection == LineDirection.DR }.sumOf { it.amountIdrMinor }
                        val isInc = eLines.any { data.accountsById[it.accountId]?.accountType == AccountType.INCOME }
                        val isExp = eLines.any { data.accountsById[it.accountId]?.accountType == AccountType.EXPENSE }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (entry.journalStatus == JournalStatus.VOIDED) TextTertiary else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${formatDateShortId(entry.entryDate)} · ${entry.journalSource.name}${if (entry.journalStatus == JournalStatus.VOIDED) " (Dibatalkan)" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = (if (isInc) "+" else if (isExp) "-" else "") + formatRupiah(amount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = when {
                                    entry.journalStatus == JournalStatus.VOIDED -> TextTertiary
                                    isInc -> LimeAccent
                                    isExp -> LavenderStart
                                    else -> TextPrimary
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // 6. 2-Column Grid: Category Donut & Financial Health Ratios
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ObsidianCard(modifier = Modifier.weight(1f)) {
                    Text("Kategori keluar", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    DonutChart(
                        items = summary.expenseByCategory.map { it.name to it.amountMinor },
                        centerTitle = "Total",
                        centerValue = "${summary.expenseByCategory.size} kat",
                        sizeDp = 112.dp,
                        strokeDp = 14.dp,
                        showLegend = true
                    )
                }
                ObsidianCard(modifier = Modifier.weight(1f), onClick = { onNavigate(AppDestination.Ratios) }) {
                    Text("Kesehatan keuangan", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    data.ratios.take(4).forEach { r ->
                        Column(modifier = Modifier.padding(vertical = 5.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(r.title, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(r.valueText, style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                                StatusBadge(r.status)
                            }
                        }
                    }
                }
            }
        }

        // 7. Actionable Audit Findings + AI Button
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Catatan & Temuan", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("${data.findings.size} item", style = MaterialTheme.typography.labelSmall, color = if (data.findings.isEmpty()) LimeAccent else AmberWarn)
                }
                Spacer(Modifier.height(10.dp))
                if (data.findings.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LimeAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Tidak ada anomali saldo, duplikat, atau tagihan mendesak.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                } else {
                    data.findings.forEach { finding ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ObsidianSurfaceElevated)
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (finding.severity == com.example.domain.HealthStatus.PERLU_PERHATIAN) CoralAlert else AmberWarn,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(finding.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(finding.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onFindingAction(finding, false) },
                                    colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text(finding.primaryActionLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                if (finding.secondaryActionLabel != null) {
                                    OutlinedButton(
                                        onClick = { onFindingAction(finding, true) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text(finding.secondaryActionLabel, style = MaterialTheme.typography.labelSmall, color = LavenderStart)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRunDeepAi,
                    colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_deep_ai_analysis")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Analisis AI Mendalam", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // 8. Goals Progress & Debt Progress
        item {
            ObsidianCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Progres Target", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("Kelola", style = MaterialTheme.typography.labelMedium, color = LimeAccent, modifier = Modifier.clickable { onNavigate(AppDestination.SavingsInvest) })
                }
                Spacer(Modifier.height(10.dp))
                data.goals.forEach { goal ->
                    val saved = if (goal.goalStatus == GoalStatus.REALIZED) goal.targetMinor else data.accountBalance(goal.assetAccountId).coerceAtLeast(0L)
                    val pct = if (goal.targetMinor > 0L) (saved.toFloat() / goal.targetMinor.toFloat()).coerceIn(0f, 1f) else 0f
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Text(goal.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                if (goal.isAutoDeposit) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Default.Loop, contentDescription = "Otomatis", tint = LimeAccent, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                if (goal.goalStatus == GoalStatus.REALIZED) "Terealisasi" else formatPercentId(pct * 100.0, 0),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (goal.goalStatus == GoalStatus.REALIZED) LimeAccent else TextSecondary
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(100.dp)),
                            color = if (goal.goalStatus == GoalStatus.REALIZED) LavenderStart else LimeAccent,
                            trackColor = ObsidianSurfaceElevated
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${formatRupiah(saved)} / ${formatRupiah(goal.targetMinor)} · ${if (goal.mode == GoalCompletionMode.CAPITALIZE_ASSET) "Kapitalisasi Aset" else "Konsumsi"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary
                        )
                    }
                }
            }
        }

        if (data.debts.isNotEmpty()) {
            item {
                ObsidianCard(onClick = { onNavigate(AppDestination.BalanceSheet) }) {
                    Text("Progres Pelunasan Utang", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    data.debts.forEach { debt ->
                        val rem = data.debtRemaining(debt)
                        val paidPct = if (debt.principalOriginalMinor > 0L) {
                            ((debt.principalOriginalMinor - rem).toFloat() / debt.principalOriginalMinor.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(debt.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("Terbayar ${formatPercentId(paidPct * 100.0, 0)}", style = MaterialTheme.typography.labelSmall, color = LavenderStart)
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { paidPct },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(100.dp)),
                                color = LavenderStart,
                                trackColor = ObsidianSurfaceElevated
                            )
                            Text(
                                "Sisa pokok: ${formatRupiah(rem)} · Bunga ${formatPercentId(debt.annualRateBps / 100.0, 2)}/thn",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary
                            )
                        }
                    }
                }
            }
        }
    }
}
