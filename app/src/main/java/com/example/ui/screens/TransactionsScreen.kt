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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.formatDateShortId
import com.example.core.formatMonthShortId
import com.example.core.formatRupiah
import com.example.core.parseIndonesianNumberToMinor
import com.example.data.model.AccountType
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalStatus
import com.example.data.model.LineDirection
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.RuleKind
import com.example.domain.ProFinanceEngine
import com.example.domain.QuickTransactionDraft
import com.example.ui.FinanceDashboardData
import com.example.ui.components.AccountDropdownField
import com.example.ui.components.IndonesianMonthPickerDialog
import com.example.ui.components.ObsidianCard
import com.example.ui.components.obsidianTextFieldColors
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.LavenderStart
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextOnLime
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.time.YearMonth
import java.util.UUID

@Composable
fun TransactionsScreen(
    data: FinanceDashboardData,
    onSelectMonth: (YearMonth) -> Unit,
    onOpenQuickAdd: () -> Unit,
    onPostBatch: (List<QuickTransactionDraft>) -> Unit,
    onReverse: (JournalEntryEntity) -> Unit,
    onBulkReverse: (Set<String>) -> Unit,
    onExportCsv: () -> Unit,
    onAddRule: (RecurringRuleEntity) -> Unit,
    onTogglePauseRule: (RecurringRuleEntity) -> Unit,
    onDeleteRule: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var groupFilter by remember { mutableStateOf("SEMUA") }
    var showMonthPicker by remember { mutableStateOf(false) }
    var naturalInput by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showAddRuleDialog by remember { mutableStateOf(false) }

    val selectedYm = data.selectedMonth.toString()
    val filteredEntries = remember(data.entries, data.lines, selectedYm, search, groupFilter) {
        data.entries.filter { e ->
            val matchMonth = groupFilter == "SEMUA_BULAN" || e.entryDate.startsWith(selectedYm)
            val matchSearch = search.isBlank() || e.description.contains(search, ignoreCase = true)
            val lines = data.linesByEntryId[e.id].orEmpty()
            val matchGroup = when (groupFilter) {
                "MASUK" -> lines.any { data.accountsById[it.accountId]?.accountType == AccountType.INCOME }
                "KELUAR" -> lines.any { data.accountsById[it.accountId]?.accountType == AccountType.EXPENSE }
                "TRANSFER" -> lines.none {
                    val t = data.accountsById[it.accountId]?.accountType
                    t == AccountType.INCOME || t == AccountType.EXPENSE
                }
                else -> true
            }
            matchMonth && matchSearch && matchGroup
        }
    }

    if (showMonthPicker) {
        IndonesianMonthPickerDialog(data.selectedMonth, onSelectMonth) { showMonthPicker = false }
    }
    if (showAddRuleDialog) {
        AddRecurringRuleDialog(data, onSave = { onAddRule(it); showAddRuleDialog = false }) {
            showAddRuleDialog = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Natural Language Box
        item {
            ObsidianCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = LimeAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Input Cepat Bahasa Alami", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = naturalInput,
                        onValueChange = { naturalInput = it },
                        placeholder = { Text("makan 45rb gopay, parkir 3rb tunai", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        modifier = Modifier.weight(1f).testTag("tx_quick_nl_field")
                    )
                    Button(
                        onClick = {
                            val drafts = ProFinanceEngine.parseNaturalLanguageInput(naturalInput, data.accounts)
                            if (drafts.isNotEmpty()) {
                                onPostBatch(drafts)
                                naturalInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Catat")
                    }
                }
            }
        }

        // Filter bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Cari deskripsi transaksi...") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = { showMonthPicker = true }, modifier = Modifier.height(40.dp)) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = LimeAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(formatMonthShortId(data.selectedMonth), color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                    listOf("SEMUA" to "Semua", "MASUK" to "Masuk", "KELUAR" to "Keluar", "TRANSFER" to "Transfer").forEach { (key, lbl) ->
                        val active = groupFilter == key
                        Box(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(if (active) LimeAccent else ObsidianSurface)
                                .border(1.dp, if (active) LimeAccent else ObsidianBorder, RoundedCornerShape(100.dp))
                                .clickable { groupFilter = key }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, color = if (active) TextOnLime else TextSecondary, style = MaterialTheme.typography.labelMedium, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                    OutlinedButton(onClick = onExportCsv, modifier = Modifier.height(40.dp)) {
                        Icon(Icons.Default.Download, contentDescription = "Ekspor CSV", tint = LavenderStart, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CSV", color = LavenderStart, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Bulk reversal bar
        if (selectedIds.isNotEmpty()) {
            item {
                ObsidianCard(backgroundColor = ObsidianSurfaceElevated) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${selectedIds.size} transaksi dipilih", style = MaterialTheme.typography.titleSmall, color = LimeAccent)
                        Row {
                            TextButton(onClick = { selectedIds = emptySet() }) { Text("Batal", color = TextSecondary) }
                            Button(
                                onClick = { onBulkReverse(selectedIds); selectedIds = emptySet() },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = TextPrimary)
                            ) {
                                Text("Jurnal Balik Massal")
                            }
                        }
                    }
                }
            }
        }

        // Transaction List
        if (filteredEntries.isEmpty()) {
            item {
                ObsidianCard {
                    Text("Tidak ada transaksi di filter ini.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onOpenQuickAdd, colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime)) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Transaksi")
                    }
                }
            }
        } else {
            items(filteredEntries, key = { it.id }) { entry ->
                val eLines = data.linesByEntryId[entry.id].orEmpty()
                val amount = eLines.filter { it.lineDirection == LineDirection.DR }.sumOf { it.amountIdrMinor }
                val isInc = eLines.any { data.accountsById[it.accountId]?.accountType == AccountType.INCOME }
                val isExp = eLines.any { data.accountsById[it.accountId]?.accountType == AccountType.EXPENSE }
                val drName = eLines.firstOrNull { it.lineDirection == LineDirection.DR }?.let { data.accountsById[it.accountId]?.name } ?: ""
                val crName = eLines.firstOrNull { it.lineDirection == LineDirection.CR }?.let { data.accountsById[it.accountId]?.name } ?: ""
                val isVoided = entry.journalStatus == JournalStatus.VOIDED
                val checked = entry.id in selectedIds

                ObsidianCard {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(
                            checked = checked,
                            enabled = !isVoided,
                            onCheckedChange = {
                                selectedIds = if (it) selectedIds + entry.id else selectedIds - entry.id
                            },
                            colors = CheckboxDefaults.colors(checkedColor = LimeAccent, checkmarkColor = TextOnLime)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                entry.description,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isVoided) TextTertiary else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${formatDateShortId(entry.entryDate)} · $crName → $drName",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isVoided) {
                                Text("DIBATALKAN (via jurnal balik)", style = MaterialTheme.typography.labelSmall, color = CoralAlert)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                (if (isInc) "+" else if (isExp) "-" else "") + formatRupiah(amount),
                                style = MaterialTheme.typography.titleSmall,
                                color = when {
                                    isVoided -> TextTertiary
                                    isInc -> LimeAccent
                                    isExp -> LavenderStart
                                    else -> TextPrimary
                                },
                                fontWeight = FontWeight.Bold
                            )
                            if (!isVoided) {
                                IconButton(onClick = { onReverse(entry) }) {
                                    Icon(Icons.Default.Restore, contentDescription = "Buat Jurnal Balik", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recurring Rules & Annual Sinking Funds
        item {
            Spacer(Modifier.height(6.dp))
            ObsidianCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Berulang & Sinking Funds", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Tagihan bulanan, Pajak STNK & Premi", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    OutlinedButton(onClick = { showAddRuleDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah", tint = LimeAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Baru", color = LimeAccent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                data.recurringRules.forEach { rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianSurfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(rule.name, style = MaterialTheme.typography.titleSmall, color = if (rule.isPaused) TextTertiary else TextPrimary)
                            val kindLabel = when (rule.kind) {
                                RuleKind.TAX -> "Pajak Tahunan (STNK)"
                                RuleKind.PREMI -> "Premi Asuransi"
                                RuleKind.ANNUAL_SINKING -> "Sinking Fund"
                                RuleKind.CASHFLOW -> "Bulanan"
                            }
                            Text("Tgl ${rule.dayOfMonth} · $kindLabel · ${formatRupiah(rule.amountMinor)}", style = MaterialTheme.typography.labelSmall, color = if (rule.kind == RuleKind.TAX) AmberWarn else TextSecondary)
                        }
                        Row {
                            IconButton(onClick = { onTogglePauseRule(rule) }) {
                                Icon(if (rule.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = "Jeda/Aktifkan", tint = TextSecondary)
                            }
                            IconButton(onClick = { onDeleteRule(rule.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = CoralAlert)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddRecurringRuleDialog(
    data: FinanceDashboardData,
    onSave: (RecurringRuleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var dayText by remember { mutableStateOf("10") }
    var kind by remember { mutableStateOf(RuleKind.CASHFLOW) }
    var fromId by remember { mutableStateOf(data.accounts.firstOrNull { it.accountType == AccountType.ASSET }?.id ?: "") }
    var toId by remember { mutableStateOf(data.accounts.firstOrNull { it.accountType == AccountType.EXPENSE }?.id ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        ObsidianCard(backgroundColor = ObsidianSurfaceHigh) {
            Text("Aturan Berulang Baru", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama tagihan / setoran") }, singleLine = true, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Nominal (Rp)") }, singleLine = true, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = dayText, onValueChange = { dayText = it }, label = { Text("Tanggal jatuh tempo (1–28)") }, singleLine = true, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RuleKind.entries.forEach { rk ->
                    val lbl = when (rk) {
                        RuleKind.CASHFLOW -> "Bulanan"
                        RuleKind.TAX -> "STNK"
                        RuleKind.PREMI -> "Premi"
                        RuleKind.ANNUAL_SINKING -> "Tahunan"
                    }
                    Text(
                        lbl,
                        color = if (kind == rk) TextOnLime else TextSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(if (kind == rk) LimeAccent else ObsidianSurface)
                            .clickable { kind = rk }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            AccountDropdownField(label = "Dari Rekening", options = data.accounts, selectedId = fromId, onSelect = { fromId = it })
            Spacer(Modifier.height(8.dp))
            AccountDropdownField(label = "Ke Akun Tujuan", options = data.accounts, selectedId = toId, onSelect = { toId = it })
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Batal", color = TextSecondary) }
                Button(
                    onClick = {
                        val amt = parseIndonesianNumberToMinor(amountText) ?: return@Button
                        val day = (dayText.toIntOrNull() ?: 1).coerceIn(1, 28)
                        onSave(RecurringRuleEntity(UUID.randomUUID().toString(), name.ifBlank { "Aturan" }, amt, fromId, toId, kind.name, day, data.selectedMonth.toString()))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime)
                ) { Text("Simpan") }
            }
        }
    }
}
