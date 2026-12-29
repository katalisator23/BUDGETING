package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.formatBpsToPercent
import com.example.core.formatMonthFullId
import com.example.core.formatRupiah
import com.example.core.parseIndonesianNumberToMinor
import com.example.data.model.AccountEntity
import com.example.data.model.AccountSubtype
import com.example.data.model.AccountType
import com.example.data.model.DebtKind
import com.example.domain.DebtStrategy
import com.example.domain.LedgerEngine
import com.example.domain.ProFinanceEngine
import com.example.ui.FinanceDashboardData
import com.example.ui.components.ObsidianCard
import com.example.ui.components.obsidianTextFieldColors
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.LavenderStart
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextOnLime
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun BalanceSheetScreen(
    data: FinanceDashboardData,
    onCloseBooks: () -> Unit,
    onRunDepreciation: () -> Unit,
    onAddAccount: (String, AccountType, AccountSubtype, Boolean, Boolean) -> Unit,
    onToggleLiquid: (AccountEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val bs = data.balanceSheet
    var showAddAcc by remember { mutableStateOf(false) }
    var strategy by remember { mutableStateOf(DebtStrategy.AVALANCHE) }
    var extraPayText by remember { mutableStateOf("1000000") }

    val extraMinor = parseIndonesianNumberToMinor(extraPayText) ?: 0L
    val remMap = data.debts.associate { it.id to data.debtRemaining(it) }
    val simResult = remember(data.debts, remMap, extraMinor, strategy) {
        ProFinanceEngine.simulateDebtPayoff(data.debts, remMap, extraMinor, strategy)
    }
    val kprDebt = data.debts.firstOrNull { it.debtKind == DebtKind.KPR }
    val kprSensitivity = remember(kprDebt, remMap, data.settings.biRateBps) {
        if (kprDebt != null) {
            ProFinanceEngine.computeKprSensitivity(
                remMap[kprDebt.id] ?: kprDebt.principalOriginalMinor,
                kprDebt.tenorMonths,
                kprDebt.annualRateBps,
                data.settings.biRateBps
            )
        } else emptyList()
    }

    if (showAddAcc) {
        AddAccountDialog(onSave = { n, t, s, liq, neg -> onAddAccount(n, t, s, liq, neg); showAddAcc = false }) {
            showAddAcc = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Dual Net Worth Hero
        item {
            ObsidianCard {
                Text("Neraca · ${formatMonthFullId(data.selectedMonth)}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                Text(
                    formatRupiah(bs.totalNetWorthMinor),
                    style = MaterialTheme.typography.displayMedium,
                    color = if (bs.isSolvent) LimeAccent else CoralAlert,
                    fontWeight = FontWeight.Bold
                )
                if (!bs.isSolvent) {
                    Text("Solvensi Negatif — Defisit ${formatRupiah(bs.deficitMinor)}", color = CoralAlert, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(10.dp))
                KvRow("Kekayaan Bersih Likuid", formatRupiah(bs.liquidNetWorthMinor), LavenderStart)
                KvRow("Total Aset", formatRupiah(bs.totalAssetsMinor), LimeAccent)
                KvRow("Total Liabilitas", formatRupiah(bs.totalLiabilitiesMinor), CoralAlert)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onCloseBooks,
                        colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Default.BookmarkAdded, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tutup Buku", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(onClick = { showAddAcc = true }, modifier = Modifier.height(46.dp)) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = LavenderStart, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rekening", color = LavenderStart, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Liquid & Investment Accounts with include_in_liquid_nw toggle
        item {
            ObsidianCard {
                Text("Rekening & Likuiditas", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("Matikan toggle untuk mengeluarkan dari Kekayaan Bersih Likuid", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                Spacer(Modifier.height(8.dp))
                (bs.liquidAccounts + bs.investmentAccounts).forEach { (acc, bal) ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(acc.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(formatRupiah(bal), style = MaterialTheme.typography.bodySmall, color = if (bal < 0) CoralAlert else LimeAccent)
                        }
                        Switch(
                            checked = acc.includeInLiquidNw,
                            onCheckedChange = { onToggleLiquid(acc) },
                            colors = SwitchDefaults.colors(checkedThumbColor = TextOnLime, checkedTrackColor = LimeAccent)
                        )
                    }
                }
            }
        }

        // Fixed Assets & Depreciation
        item {
            ObsidianCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Aset Tetap & Depresiasi", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Garis lurus & saldo menurun", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                    }
                    OutlinedButton(onClick = onRunDepreciation) {
                        Icon(Icons.Default.TrendingDown, contentDescription = null, tint = LavenderStart, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Posting", color = LavenderStart, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(8.dp))
                data.assets.filter { !LedgerEngine.isInvestmentAsset(it.clazz) && !it.isDisposed }.forEach { asset ->
                    val accDepr = LedgerEngine.computeAccumulatedDepreciation(asset, data.selectedMonth)
                    val bookValue = (asset.costBasisMinor - accDepr).coerceAtLeast(0L)
                    val mDepr = LedgerEngine.computeMonthlyDepreciation(asset, data.selectedMonth)
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(12.dp)).background(ObsidianSurfaceElevated).padding(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(asset.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(formatRupiah(bookValue), style = MaterialTheme.typography.titleSmall, color = LavenderStart, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Biaya: ${formatRupiah(asset.costBasisMinor)} · Akum. Depr: ${formatRupiah(accDepr)} · ${formatRupiah(mDepr)}/bln",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary
                        )
                    }
                }
            }
        }

        // Receivables
        if (bs.receivableAccounts.isNotEmpty()) {
            item {
                ObsidianCard {
                    Text("Piutang & Talangan (Reimbursement)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    bs.receivableAccounts.forEach { (acc, bal) ->
                        KvRow(acc.name, formatRupiah(bal), LimeAccent)
                    }
                }
            }
        }

        // Debt Simulator Snowball vs Avalanche
        item {
            ObsidianCard {
                Text("Simulator Pelunasan Utang", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DebtStrategy.entries.forEach { st ->
                        FilterChip(
                            selected = strategy == st,
                            onClick = { strategy = st },
                            label = { Text(if (st == DebtStrategy.AVALANCHE) "Avalanche" else "Snowball") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = extraPayText,
                    onValueChange = { extraPayText = it },
                    label = { Text("Dana tambahan pelunasan / bulan (Rp)") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                KvRow("Estimasi Lunas", "${simResult.totalMonths} bulan", LimeAccent)
                KvRow("Total Bunga Terbayar", formatRupiah(simResult.totalInterestMinor), CoralAlert)
                if (simResult.payoffOrderNames.isNotEmpty()) {
                    Text("Urutan lunas: ${simResult.payoffOrderNames.joinToString(" → ")}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        // KPR Floating Interest Sensitivity
        if (kprSensitivity.isNotEmpty()) {
            item {
                ObsidianCard {
                    Text("Uji Sensitivitas Bunga Floating KPR", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("Acuan awal BI-Rate ${formatBpsToPercent(data.settings.biRateBps)} (+50 s.d. +200 bps)", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                    Spacer(Modifier.height(8.dp))
                    kprSensitivity.forEach { row ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("+${row.shockBps} bps (${formatBpsToPercent(row.newRateBps)})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                "${formatRupiah(row.monthlyPaymentMinor)}/bln",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (row.shockBps >= 150) CoralAlert else TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddAccountDialog(
    onSave: (String, AccountType, AccountSubtype, Boolean, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AccountType.ASSET) }
    var subtype by remember { mutableStateOf(AccountSubtype.BANK) }
    var includeLiquid by remember { mutableStateOf(true) }
    var allowNeg by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        ObsidianCard(backgroundColor = ObsidianSurfaceHigh) {
            Text("Tambah Rekening / Akun", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama rekening (mis. SeaBank)") }, singleLine = true, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(AccountType.ASSET to "Aset", AccountType.LIABILITY to "Utang", AccountType.EXPENSE to "Beban").forEach { (t, l) ->
                    FilterChip(
                        selected = type == t,
                        onClick = {
                            type = t
                            subtype = if (t == AccountType.LIABILITY) AccountSubtype.PAYLATER else if (t == AccountType.EXPENSE) AccountSubtype.OTHER else AccountSubtype.BANK
                        },
                        label = { Text(l, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = includeLiquid, onCheckedChange = { includeLiquid = it }, colors = CheckboxDefaults.colors(checkedColor = LimeAccent))
                Text("Hitung di Kekayaan Bersih Likuid", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = allowNeg, onCheckedChange = { allowNeg = it }, colors = CheckboxDefaults.colors(checkedColor = LimeAccent))
                Text("Izinkan saldo negatif", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Batal", color = TextSecondary) }
                Button(
                    onClick = { onSave(name, type, subtype, includeLiquid, allowNeg) },
                    colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime)
                ) { Text("Simpan") }
            }
        }
    }
}
