package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.currentIsoDate
import com.example.core.formatMonthShortId
import com.example.core.formatRupiah
import com.example.core.parseIndonesianNumberToMinor
import com.example.data.model.AccountEntity
import com.example.data.model.AccountSubtype
import com.example.data.model.AccountType
import com.example.domain.HealthStatus
import com.example.domain.ProFinanceEngine
import com.example.domain.QuickTransactionDraft
import com.example.ui.AiUiState
import com.example.ui.AppDestination
import com.example.ui.theme.AmberSurface
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralSurface
import com.example.ui.theme.LavenderStart
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.LimeAccentDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextOnLime
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.time.YearMonth

@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = ObsidianSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(backgroundColor)
        .border(1.dp, ObsidianBorder, RoundedCornerShape(24.dp))
        .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
        .padding(16.dp)
    Column(modifier = base, content = content)
}

@Composable
fun StatusBadge(status: HealthStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        HealthStatus.SEHAT -> LimeAccentDim to LimeAccent
        HealthStatus.WASPADA -> AmberSurface to AmberWarn
        HealthStatus.PERLU_PERHATIAN -> CoralSurface to CoralAlert
        HealthStatus.NA -> ObsidianSurfaceElevated to TextSecondary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(100.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun DirectionKpiCard(
    title: String,
    amountMinor: Long,
    isIncome: Boolean,
    modifier: Modifier = Modifier
) {
    val icon = if (isIncome) Icons.AutoMirrored.Filled.CallReceived else Icons.AutoMirrored.Filled.CallMade
    val tint = if (isIncome) LimeAccent else LavenderStart
    val tintBg = if (isIncome) LimeAccentDim else LavenderSurface
    ObsidianCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(tintBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = formatRupiah(amountMinor),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Custom Indonesian Month/Year Picker (never native English picker!).
 */
@Composable
fun IndonesianMonthPickerDialog(
    current: YearMonth,
    onSelect: (YearMonth) -> Unit,
    onDismiss: () -> Unit
) {
    var year by remember { mutableIntStateOf(current.year) }
    Dialog(onDismissRequest = onDismiss) {
        ObsidianCard(backgroundColor = ObsidianSurfaceHigh) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { year -= 1 }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Tahun sebelumnya", tint = TextPrimary)
                }
                Text("$year", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                IconButton(onClick = { year += 1 }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Tahun berikutnya", tint = TextPrimary)
                }
            }
            Spacer(Modifier.height(12.dp))
            val months = (1..12).map { YearMonth.of(year, it) }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(220.dp)
            ) {
                items(months) { ym ->
                    val selected = ym == current
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) LimeAccent else ObsidianSurface)
                            .border(1.dp, if (selected) LimeAccent else ObsidianBorder, RoundedCornerShape(14.dp))
                            .clickable { onSelect(ym); onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            formatMonthShortId(ym),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) TextOnLime else TextPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("Tutup", color = TextSecondary)
            }
        }
    }
}

private data class MenuGridEntry(
    val dest: AppDestination,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val isPro: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuGridSheet(
    isProMode: Boolean,
    onSelect: (AppDestination) -> Unit,
    onDismiss: () -> Unit
) {
    val coreItems = listOf(
        MenuGridEntry(AppDestination.CashFlow, "Arus Kas", "Aktif, pasif & beban", Icons.Default.ReceiptLong),
        MenuGridEntry(AppDestination.BalanceSheet, "Neraca", "Aset, utang & KPR", Icons.Default.AccountBalance),
        MenuGridEntry(AppDestination.Ratios, "Rasio", "8 indikator sehat", Icons.Default.Speed),
        MenuGridEntry(AppDestination.Vault, "Lampiran", "Arsip terenkripsi", Icons.Default.FolderShared),
        MenuGridEntry(AppDestination.Allocation, "Alokasi", "Anggaran & rebalance", Icons.Default.PieChart),
        MenuGridEntry(AppDestination.Settings, "Setelan", "Profil, PIN & ekspor", Icons.Default.Settings)
    )
    val proItems = listOf(
        MenuGridEntry(AppDestination.TaxZakat, "Pajak & Zakat", "Coretax L-1 & 2026", Icons.Default.Calculate, true),
        MenuGridEntry(AppDestination.FireProjection, "Proyeksi FIRE", "3 skenario inflasi", Icons.AutoMirrored.Filled.ShowChart, true),
        MenuGridEntry(AppDestination.StatementImport, "Impor Mutasi", "Parser lokal CSV", Icons.Default.UploadFile, true)
    )
    val allItems = if (isProMode) coreItems + proItems else coreItems
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val dismissSafely: (() -> Unit) -> Unit = { after ->
        scope.launch {
            runCatching { sheetState.hide() }
            after()
        }
    }

    ModalBottomSheet(
        onDismissRequest = { dismissSafely(onDismiss) },
        sheetState = sheetState,
        containerColor = ObsidianSurfaceHigh,
        contentColor = TextPrimary,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("Menu Keuangan", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Text(
                if (isProMode) "Mode Pro aktif — seluruh fitur kekayaan terbuka" else "Aktifkan Mode Pro di ikon ⋯ untuk Pajak, FIRE & Impor",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(if (isProMode) 310.dp else 210.dp)
            ) {
                items(allItems) { item ->
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (item.isPro) LimeAccentDim else ObsidianSurface)
                            .border(1.dp, if (item.isPro) LimeAccent.copy(alpha = 0.35f) else ObsidianBorder, RoundedCornerShape(18.dp))
                            .clickable { dismissSafely { onSelect(item.dest) } }
                            .padding(12.dp)
                            .testTag("menu_${item.label.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(item.icon, contentDescription = item.label, tint = if (item.isPro) LimeAccent else LavenderStart, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(item.label, style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, textAlign = TextAlign.Center)
                        Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddTransactionSheet(
    accounts: List<AccountEntity>,
    prefill: QuickTransactionDraft?,
    onPostSimple: (dateIso: String, desc: String, drId: String, crId: String, amount: Long) -> Unit,
    onPostBatch: (List<QuickTransactionDraft>) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableIntStateOf(if (prefill != null) 0 else 0) } // 0=Form, 1=Bahasa Alami
    var txType by remember {
        mutableStateOf(
            when {
                prefill?.isTransfer == true -> "TRANSFER"
                prefill?.isIncome == true -> "MASUK"
                else -> "KELUAR"
            }
        )
    }
    var description by remember { mutableStateOf(prefill?.description ?: "") }
    var amountText by remember { mutableStateOf(prefill?.amountMinor?.toString() ?: "") }
    var dateIso by remember { mutableStateOf(currentIsoDate()) }

    val liquidAccs = accounts.filter {
        it.accountType == AccountType.ASSET && it.accountSubtype in setOf(
            AccountSubtype.CASH, AccountSubtype.BANK, AccountSubtype.EWALLET, AccountSubtype.INVESTMENT
        )
    }
    val expenseAccs = accounts.filter { it.accountType == AccountType.EXPENSE }
    val incomeAccs = accounts.filter { it.accountType == AccountType.INCOME }
    val liabAccs = accounts.filter { it.accountType == AccountType.LIABILITY }

    var sourceAccId by remember {
        mutableStateOf(prefill?.fromAccountId ?: liquidAccs.firstOrNull()?.id ?: "")
    }
    var destAccId by remember {
        mutableStateOf(
            prefill?.toAccountId ?: when (txType) {
                "MASUK" -> liquidAccs.firstOrNull()?.id ?: ""
                "TRANSFER" -> liquidAccs.getOrNull(1)?.id ?: liquidAccs.firstOrNull()?.id ?: ""
                else -> expenseAccs.firstOrNull()?.id ?: ""
            }
        )
    }
    var naturalInput by remember { mutableStateOf("") }
    var parsedDrafts by remember { mutableStateOf<List<QuickTransactionDraft>>(emptyList()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val dismissSafely: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        scope.launch {
            runCatching { sheetState.hide() }
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = dismissSafely,
        sheetState = sheetState,
        containerColor = ObsidianSurfaceHigh,
        contentColor = TextPrimary,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text("Catat Transaksi", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    label = { Text("Formulir Cepat") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                )
                FilterChip(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    label = { Text("Bahasa Alami") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                )
            }
            Spacer(Modifier.height(14.dp))

            if (mode == 1) {
                Text("Contoh: \"makan 45rb gopay, parkir 3rb tunai\" atau \"gaji 15jt bca\"", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = naturalInput,
                    onValueChange = { naturalInput = it },
                    label = { Text("Tulis transaksi alami") },
                    modifier = Modifier.fillMaxWidth().testTag("natural_language_input"),
                    colors = obsidianTextFieldColors()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { parsedDrafts = ProFinanceEngine.parseNaturalLanguageInput(naturalInput, accounts) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime)
                ) {
                    Text("Ubah Jadi Draf")
                }
                if (parsedDrafts.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    parsedDrafts.forEach { d ->
                        ObsidianCard(backgroundColor = ObsidianSurface, modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(d.description, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(formatRupiah(d.amountMinor), style = MaterialTheme.typography.titleSmall, color = LimeAccent, fontWeight = FontWeight.Bold)
                            }
                            Text("${d.fromAccountName} → ${d.toAccountName}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            focusManager.clearFocus(force = true)
                            keyboard?.hide()
                            scope.launch {
                                runCatching { sheetState.hide() }
                                onPostBatch(parsedDrafts)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_batch_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime)
                    ) {
                        Text("Simpan ${parsedDrafts.size} Transaksi")
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("KELUAR" to "Keluar", "MASUK" to "Masuk", "TRANSFER" to "Transfer / Nabung", "UTANG" to "Dari Utang").forEach { (k, lbl) ->
                        FilterChip(
                            selected = txType == k,
                            onClick = {
                                txType = k
                                when (k) {
                                    "MASUK" -> {
                                        sourceAccId = incomeAccs.firstOrNull()?.id ?: ""
                                        destAccId = liquidAccs.firstOrNull()?.id ?: ""
                                    }
                                    "TRANSFER" -> {
                                        sourceAccId = liquidAccs.firstOrNull()?.id ?: ""
                                        destAccId = liquidAccs.getOrNull(1)?.id ?: ""
                                    }
                                    "UTANG" -> {
                                        sourceAccId = liabAccs.firstOrNull()?.id ?: ""
                                        destAccId = liquidAccs.firstOrNull { it.accountSubtype == AccountSubtype.INVESTMENT }?.id ?: expenseAccs.firstOrNull()?.id ?: ""
                                    }
                                    else -> {
                                        sourceAccId = liquidAccs.firstOrNull()?.id ?: ""
                                        destAccId = expenseAccs.firstOrNull()?.id ?: ""
                                    }
                                }
                            },
                            label = { Text(lbl, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LimeAccent, selectedLabelColor = TextOnLime)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi transaksi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_desc_input"),
                    colors = obsidianTextFieldColors()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Nominal (Rupiah)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"),
                    colors = obsidianTextFieldColors()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = { Text("Tanggal (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = obsidianTextFieldColors()
                )
                Spacer(Modifier.height(10.dp))
                val fromList = when (txType) {
                    "MASUK" -> incomeAccs
                    "UTANG" -> liabAccs
                    else -> liquidAccs
                }
                val toList = when (txType) {
                    "MASUK" -> liquidAccs
                    "TRANSFER" -> liquidAccs
                    "UTANG" -> expenseAccs + liquidAccs.filter { it.accountSubtype == AccountSubtype.INVESTMENT }
                    else -> expenseAccs
                }
                AccountDropdownField(
                    label = if (txType == "MASUK") "Sumber Pendapatan" else if (txType == "UTANG") "Rekening Utang / PayLater" else "Dari Rekening",
                    options = fromList,
                    selectedId = sourceAccId,
                    onSelect = { sourceAccId = it }
                )
                Spacer(Modifier.height(10.dp))
                AccountDropdownField(
                    label = if (txType == "MASUK") "Masuk ke Rekening" else if (txType == "TRANSFER") "Ke Rekening / Target" else "Kategori / Tujuan",
                    options = toList,
                    selectedId = destAccId,
                    onSelect = { destAccId = it }
                )

                validationError?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        val amt = parseIndonesianNumberToMinor(amountText)
                        if (amt == null || amt <= 0L) {
                            validationError = "Masukkan nominal Rupiah yang valid (> Rp0)."
                            return@Button
                        }
                        if (sourceAccId.isBlank() || destAccId.isBlank() || sourceAccId == destAccId) {
                            validationError = "Pilih dua rekening berbeda agar jurnal seimbang."
                            return@Button
                        }
                        validationError = null
                        focusManager.clearFocus(force = true)
                        keyboard?.hide()
                        scope.launch {
                            runCatching { sheetState.hide() }
                            onPostSimple(dateIso, description.ifBlank { "Transaksi" }, destAccId, sourceAccId, amt)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("tx_submit_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Simpan Transaksi", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDropdownField(
    label: String,
    options: List<AccountEntity>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = options.firstOrNull { it.id == selectedId } ?: options.firstOrNull()
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected?.name ?: "Pilih akun",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = obsidianTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(ObsidianSurfaceHigh)
        ) {
            options.forEach { acc ->
                DropdownMenuItem(
                    text = { Text(acc.name, color = TextPrimary) },
                    onClick = { onSelect(acc.id); expanded = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiInsightSheet(
    state: AiUiState,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismissSafely: () -> Unit = {
        scope.launch {
            runCatching { sheetState.hide() }
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = dismissSafely,
        sheetState = sheetState,
        containerColor = ObsidianSurfaceHigh,
        contentColor = TextPrimary,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = LimeAccent)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when (state) {
                            is AiUiState.Streaming -> state.title
                            is AiUiState.Success -> state.title
                            is AiUiState.Error -> state.title
                            else -> "Analisis Keuangan AI"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
                IconButton(onClick = dismissSafely) { Icon(Icons.Default.Close, contentDescription = "Tutup", tint = TextSecondary) }
            }
            Text("Data PII (NIK, no. rekening, no. HP) otomatis disamarkan sebelum dikirim.", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
            Spacer(Modifier.height(14.dp))
            when (state) {
                is AiUiState.Idle -> Text("Menunggu permintaan analisis...", color = TextSecondary)
                is AiUiState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = LimeAccent, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Menganalisis laporan keuangan Anda...", color = TextSecondary)
                    }
                }
                is AiUiState.Streaming -> Text(state.text, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                is AiUiState.Success -> Text(state.text, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                is AiUiState.Error -> {
                    ObsidianCard(backgroundColor = CoralSurface) {
                        Text("Gagal Memuat Analisis", style = MaterialTheme.typography.titleSmall, color = CoralAlert)
                        Spacer(Modifier.height(4.dp))
                        Text(state.message, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
fun PinLockOverlay(onUnlock: (String) -> Boolean) {
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        ObsidianCard(backgroundColor = ObsidianSurfaceHigh) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Lock, contentDescription = "Terkunci", tint = LimeAccent, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(10.dp))
                Text("NeracaKu Terkunci", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text("Masukkan PIN Anda untuk membuka data keuangan.", style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it; err = false },
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    colors = obsidianTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (err) {
                    Spacer(Modifier.height(6.dp))
                    Text("PIN tidak cocok. Coba lagi.", color = CoralAlert, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { if (!onUnlock(pin)) err = true },
                    colors = ButtonDefaults.buttonColors(containerColor = LimeAccent, contentColor = TextOnLime),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Buka Kunci")
                }
            }
        }
    }
}

@Composable
fun ExportPreviewDialog(title: String, content: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        ObsidianCard(backgroundColor = ObsidianSurfaceHigh) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = LimeAccent)
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBg)
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp)
            ) {
                Text(content, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("Tutup", color = TextPrimary)
            }
        }
    }
}

@Composable
fun obsidianTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LimeAccent,
    unfocusedBorderColor = ObsidianBorder,
    focusedLabelColor = LimeAccent,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = LimeAccent,
    focusedContainerColor = ObsidianSurface,
    unfocusedContainerColor = ObsidianSurface
)
