package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.formatPercentId
import com.example.core.formatRupiah
import com.example.data.model.AppSettingsEntity
import com.example.data.model.BeneficiaryVaultEntity
import com.example.data.model.BudgetPreset
import com.example.data.model.DocType
import com.example.data.model.ProfileStatus
import com.example.ui.FinanceDashboardData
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
fun VaultAttachmentsScreen(
    data: FinanceDashboardData,
    onUploadEncrypted: (String, String, String, String, String?, ByteArray) -> Unit,
    onDeleteAttachment: (String) -> Unit,
    onSaveVault: (BeneficiaryVaultEntity) -> Unit,
    onCheckIn: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedDocType by remember { mutableStateOf(DocType.RECEIPT) }
    var docTitle by remember { mutableStateOf("") }

    // Zero-permission Android Storage Access Framework document picker
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes != null) {
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                val fileName = uri.lastPathSegment?.substringAfterLast("/") ?: "dokumen"
                onUploadEncrypted(
                    docTitle.ifBlank { fileName },
                    fileName,
                    mime,
                    selectedDocType.name,
                    null,
                    bytes
                )
                docTitle = ""
            }
        }
    }

    var contactName by remember(data.vault) { mutableStateOf(data.vault.emergencyContactName) }
    var contactPhone by remember(data.vault) { mutableStateOf(data.vault.emergencyContactPhone) }
    var bankMap by remember(data.vault) { mutableStateOf(data.vault.bankLocationMap) }
    var policyNotes by remember(data.vault) { mutableStateOf(data.vault.policyLocationNotes) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ObsidianCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EnhancedEncryption, contentDescription = null, tint = LimeAccent)
                    Spacer(Modifier.width(8.dp))
                    Text("Arsip Dokumen Terenkripsi AES-GCM", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Text("Struk, bukti potong pajak, polis, STNK — dienkripsi di perangkat via Android Keystore.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = docTitle,
                    onValueChange = { docTitle = it },
                    label = { Text("Judul dokumen (opsional)") },
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(DocType.RECEIPT to "Struk", DocType.STNK to "STNK", DocType.POLICY to "Polis", DocType.BUKTI_POTONG to "BPA1").forEach { (dt, lbl) ->
                        FilterChip(
                            selected = selectedDocType == dt,
                            onClick = { selectedDocType = dt },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { docPicker.launch(arrayOf("*/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pilih & Enkripsi Dokumen")
                }
            }
        }

        item {
            ObsidianCard {
                Text("Daftar Lampiran (${data.attachments.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                if (data.attachments.isEmpty()) {
                    Text("Belum ada lampiran tersimpan.", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                } else {
                    data.attachments.forEach { att ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(12.dp)).background(ObsidianSurfaceElevated).padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(att.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${att.docType} · ${att.docDate} · ${(att.sizeBytes / 1024).coerceAtLeast(1)} KB · AES-GCM", style = MaterialTheme.typography.labelSmall, color = LimeAccent)
                            }
                            IconButton(onClick = { onDeleteAttachment(att.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = CoralAlert)
                            }
                        }
                    }
                }
            }
        }

        if (data.settings.isProMode) {
            item {
                ObsidianCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = LavenderStart)
                        Spacer(Modifier.width(8.dp))
                        Text("Brankas Ahli Waris (Dead Man's Switch)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "PERINGATAN KEAMANAN: Jangan pernah menulis PIN, kata sandi m-banking, atau seed phrase kripto di kolom ini.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberWarn
                    )
                    Spacer(Modifier.height(8.dp))
                    KvRow("Check-in Terakhir", data.vault.lastCheckInDate.ifBlank { "Belum pernah" }, LimeAccent)
                    KvRow("Interval Check-in", "${data.vault.checkInIntervalDays} hari", LavenderStart)
                    OutlinedButton(onClick = onCheckIn, modifier = Modifier.fillMaxWidth()) {
                        Text("Lakukan Check-in Hari Ini", color = LimeAccent)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = contactName, onValueChange = { contactName = it }, label = { Text("Kontak darurat / ahli waris") }, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { Text("Nomor telepon kontak") }, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = bankMap, onValueChange = { bankMap = it }, label = { Text("Peta lokasi bank/sekuritas (tanpa sandi)") }, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = policyNotes, onValueChange = { policyNotes = it }, label = { Text("Lokasi dokumen fisik polis/BPKB/akta") }, colors = obsidianTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSaveVault(
                                data.vault.copy(
                                    emergencyContactName = contactName,
                                    emergencyContactPhone = contactPhone,
                                    bankLocationMap = bankMap,
                                    policyLocationNotes = policyNotes
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Simpan Inventaris Ahli Waris") }
                }
            }
        }
    }
}

@Composable
fun AllocationScreen(
    data: FinanceDashboardData,
    onSavePreset: (BudgetPreset) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var tab by remember { mutableIntStateOf(0) } // 0=Anggaran, 1=Rebalancing
    val s = data.summary
    val income = s.totalIncomeMinor.coerceAtLeast(1L)
    val preset = data.settings.preset
    val (needsTarget, wantsTarget, saveTarget) = when (preset) {
        BudgetPreset.P50_30_20 -> Triple(50.0, 30.0, 20.0)
        BudgetPreset.P40_30_20_10 -> Triple(40.0, 30.0, 30.0)
        BudgetPreset.CUSTOM -> Triple(50.0, 25.0, 25.0)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("Anggaran Bulanan") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                )
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text("Rebalancing Portofolio") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                )
            }
        }

        if (tab == 0) {
            item {
                ObsidianCard {
                    Text("Skema Anggaran", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(BudgetPreset.P50_30_20 to "50/30/20", BudgetPreset.P40_30_20_10 to "40/30/20/10", BudgetPreset.CUSTOM to "Kustom").forEach { (p, l) ->
                            FilterChip(
                                selected = preset == p,
                                onClick = { onSavePreset(p) },
                                label = { Text(l, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LavenderStart, selectedLabelColor = TextOnLime)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    BudgetCompareRow("Kebutuhan (Tetap + Var)", s.fixedExpenseMinor + s.varExpenseMinor, (income * needsTarget / 100.0).toLong(), needsTarget)
                    BudgetCompareRow("Keinginan (Diskresioner)", s.discretionaryExpenseMinor, (income * wantsTarget / 100.0).toLong(), wantsTarget)
                    BudgetCompareRow("Tabungan & Investasi", s.nonDebtSavingsMinor, (income * saveTarget / 100.0).toLong(), saveTarget)
                }
            }
        } else {
            item {
                val totalVal = data.holdings.sumOf { it.marketValueIdrMinor }.coerceAtLeast(1L)
                ObsidianCard {
                    Text("Target vs Aktual Portofolio", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    data.holdings.forEach { h ->
                        val actualPct = (h.marketValueIdrMinor.toDouble() / totalVal) * 100.0
                        val targetPct = h.asset.targetAllocationPct
                        val targetVal = (totalVal * targetPct / 100.0).toLong()
                        val diff = targetVal - h.marketValueIdrMinor
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(12.dp)).background(ObsidianSurfaceElevated).padding(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(h.asset.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("Target ${formatPercentId(targetPct, 0)} | Aktual ${formatPercentId(actualPct, 1)}", style = MaterialTheme.typography.labelSmall, color = LavenderStart)
                            }
                            Text(
                                if (diff >= 0) "Tambah ${formatRupiah(diff)}" else "Kurangi ${formatRupiah(-diff)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (diff >= 0) LimeAccent else CoralAlert,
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
private fun BudgetCompareRow(label: String, actual: Long, limit: Long, pct: Double) {
    val ratio = if (limit > 0L) (actual.toFloat() / limit.toFloat()).coerceIn(0f, 1.5f) else 0f
    Column(Modifier.padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$label (${formatPercentId(pct, 0)})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text("${formatRupiah(actual)} / ${formatRupiah(limit)}", style = MaterialTheme.typography.labelSmall, color = if (actual > limit && label != "Tabungan & Investasi") CoralAlert else LimeAccent)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(100.dp)),
            color = if (actual > limit && label != "Tabungan & Investasi") CoralAlert else LimeAccent,
            trackColor = ObsidianSurfaceElevated
        )
    }
}

@Composable
fun SettingsScreen(
    data: FinanceDashboardData,
    userEmail: String = "",
    onSyncNow: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onSaveSettings: (AppSettingsEntity) -> Unit,
    onSetPin: (String) -> Unit,
    onAddRule: (String, String, String) -> Unit,
    onDeleteRule: (String) -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onExportBeancount: () -> Unit,
    onLoadDemo: () -> Unit,
    onResetAll: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var pinInput by remember { mutableStateOf("") }
    var regexPattern by remember { mutableStateOf("") }
    var showResetConfirm1 by remember { mutableStateOf(false) }
    var showResetConfirm2 by remember { mutableStateOf(false) }

    if (showResetConfirm1) {
        AlertDialog(
            onDismissRequest = { showResetConfirm1 = false },
            containerColor = ObsidianSurfaceElevated,
            title = { Text("Hapus Semua Data?", color = TextPrimary) },
            text = { Text("Seluruh transaksi, target, dan data demo akan dihapus.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { showResetConfirm1 = false; showResetConfirm2 = true }) {
                    Text("Lanjutkan", color = CoralAlert)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm1 = false }) { Text("Batal", color = TextSecondary) }
            }
        )
    }
    if (showResetConfirm2) {
        AlertDialog(
            onDismissRequest = { showResetConfirm2 = false },
            containerColor = ObsidianSurfaceElevated,
            title = { Text("Konfirmasi Kedua", color = CoralAlert) },
            text = { Text("Tindakan ini tidak dapat dibatalkan. Pastikan backup sudah diekspor.", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = { showResetConfirm2 = false; onResetAll() },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = TextPrimary)
                ) { Text("Ya, Hapus Bersih") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm2 = false }) { Text("Batal", color = TextSecondary) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cloud Sync (Firebase Firestore offline-first)
        item {
            ObsidianCard {
                Text("Sinkronisasi Cloud (Firestore)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (userEmail.isNotBlank()) "Akun Google: $userEmail" else "Terhubung ke akun Google",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Status: ${data.settings.syncLabel} · Data tetap tersimpan lokal saat offline & otomatis sinkron ulang saat internet kembali.",
                    style = MaterialTheme.typography.labelSmall,
                    color = LimeAccent
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onSyncNow,
                        colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Sinkronkan") }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Keluar Akun", color = CoralAlert) }
                }
            }
        }

        // Mode Pro & Profile
        item {
            ObsidianCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Mode Pro / Kekayaan", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Buka Pajak Coretax, Zakat, Proyeksi FIRE, Impor Mutasi & Brankas Ahli Waris", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Switch(
                        checked = data.settings.isProMode,
                        onCheckedChange = { onSaveSettings(data.settings.copy(isProMode = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = TextOnLime, checkedTrackColor = LimeAccent)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("Profil Dana Darurat", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProfileStatus.entries.forEach { pf ->
                        FilterChip(
                            selected = data.settings.profile == pf,
                            onClick = { onSaveSettings(data.settings.copy(profileStatus = pf.name)) },
                            label = { Text(pf.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                        )
                    }
                }
            }
        }

        // PIN Lock
        item {
            ObsidianCard {
                Text("Kunci Layar PIN", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text("PIN Baru (kosongkan utk matikan)") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onSetPin(pinInput); pinInput = "" },
                        colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                        modifier = Modifier.height(52.dp)
                    ) { Text("Setel") }
                }
            }
        }

        // Rules Engine
        item {
            ObsidianCard {
                Text("Rules Engine Kategorisasi (Regex)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = regexPattern,
                        onValueChange = { regexPattern = it },
                        label = { Text("Kata kunci (mis. netflix)") },
                        singleLine = true,
                        colors = obsidianTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val exp = data.accounts.firstOrNull { it.accountType == com.example.data.model.AccountType.EXPENSE } ?: return@OutlinedButton
                            if (regexPattern.isNotBlank()) {
                                onAddRule(regexPattern, exp.id, exp.name)
                                regexPattern = ""
                            }
                        },
                        modifier = Modifier.height(52.dp)
                    ) { Text("Tambah", color = LimeAccent) }
                }
                Spacer(Modifier.height(6.dp))
                data.rules.forEach { rule ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${rule.pattern} → ${rule.targetLabel}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteRule(rule.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = CoralAlert, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Export & Backup
        item {
            ObsidianCard {
                Text("Ekspor & Cadangan Data", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) { Text("JSON", color = LimeAccent) }
                    OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f)) { Text("CSV", color = LavenderStart) }
                    OutlinedButton(onClick = onExportBeancount, modifier = Modifier.weight(1f)) { Text(".beancount", color = TextPrimary) }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onLoadDemo,
                        colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                        modifier = Modifier.weight(1f)
                    ) { Text("Muat Data Demo") }
                    Button(
                        onClick = { showResetConfirm1 = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = TextPrimary),
                        modifier = Modifier.weight(1f)
                    ) { Text("Hapus Data") }
                }
            }
        }

        // Cross-platform Access Info
        item {
            ObsidianCard {
                Text("Akses di Android & Windows", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "• Android: Unduh dan pasang file APK langsung dari menu Ekspor/Pengaturan.\n" +
                        "• Windows (Tanpa Instal): Buka tautan Bagikan/Publikasikan langsung di browser Chrome/Edge.\n" +
                        "• Windows (Offline/Layar Lebar): Jalankan APK di BlueStacks, LDPlayer, atau Android Emulator; tampilan otomatis beralih ke Navigation Rail desktop saat jendela ≥ 700dp.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
