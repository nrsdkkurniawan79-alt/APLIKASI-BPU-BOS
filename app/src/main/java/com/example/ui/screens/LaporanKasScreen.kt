package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BkuKind
import com.example.data.BkuLedgerEntry
import com.example.data.UiState
import com.example.print.DocumentPrintManager
import com.example.ui.BpuViewModel
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.HtmlPreviewPrintDialog
import com.example.ui.components.IsoDatePickerField
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.JetBrainsMono
import com.example.util.FormatUtils

private data class MonthOption(val code: String, val label: String)

private val kasMonthOptions = listOf(MonthOption("all", "Semua Bulan")) +
    FormatUtils.bulanMap.entries.map { MonthOption(it.key, it.value) }

@Composable
fun LaporanKasScreen(viewModel: BpuViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("BKU", "BKT", "SiLPA", "Penutupan Kas", "Rekap Pajak")

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title) },
                    modifier = Modifier.testTag("laporan_tab_$idx")
                )
            }
        }
        when (selectedTab) {
            0 -> BkuTab(viewModel)
            1 -> BktTab(viewModel)
            2 -> SilpaTab(viewModel)
            3 -> KasPenutupanTab(viewModel)
            else -> RekapPajakTab(viewModel)
        }
    }
}

@Composable
private fun BkuTab(viewModel: BpuViewModel) {
    val context = LocalContext.current
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val entriesState by viewModel.bkuEntriesState.collectAsStateWithLifecycle()
    val entries = (entriesState as? UiState.Success)?.data.orEmpty()
    val bpuState by viewModel.bpuState.collectAsStateWithLifecycle()
    val bpuList = (bpuState as? UiState.Success)?.data.orEmpty()
    val pengadaanState by viewModel.pengadaanState.collectAsStateWithLifecycle()
    val pengadaanList = (pengadaanState as? UiState.Success)?.data.orEmpty()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var filterBulan by remember { mutableStateOf("all") }
    var filterTahun by remember(sekolah.tahun) { mutableStateOf(sekolah.tahun.ifBlank { "2026" }) }

    val kindOptions = listOf(
        BkuKind.PENERIMAAN_BOS to "Penerimaan Dana BOS (BOS)",
        BkuKind.TARIK_TUNAI to "Penarikan Tunai Bank (T)",
        BkuKind.SALDO_TUNAI_LALU to "Saldo Tunai Bulan Lalu (SL)",
        BkuKind.SALDO_BANK_LALU to "Saldo Bank Bulan Lalu (SB)"
    )

    var editEntry by remember { mutableStateOf<BkuLedgerEntry?>(null) }
    var selectedKind by remember { mutableStateOf(BkuKind.PENERIMAAN_BOS) }
    var kode by remember { mutableStateOf("BOS") }
    var tanggal by remember { mutableStateOf(FormatUtils.todayIso()) }
    var uraian by remember { mutableStateOf("") }
    var nominalText by remember { mutableStateOf("") }

    var showPrint by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<BkuLedgerEntry?>(null) }

    val (rows, totals, saldoAkhir) = remember(filterBulan, filterTahun, entries, bpuList, pengadaanList) {
        BpuViewModel.buildBkuRows(filterBulan, filterTahun, entries, bpuList, pengadaanList)
    }

    val manualEntries = remember(entries, filterBulan, filterTahun) {
        entries.filter {
            it.kind != BkuKind.SILPA_LALU && FormatUtils.isInPeriod(it.tanggal, filterBulan, filterTahun, it.bulan)
        }
    }

    fun resetEntryForm() {
        editEntry = null
        selectedKind = BkuKind.PENERIMAAN_BOS
        kode = "BOS"
        tanggal = FormatUtils.todayIso()
        uraian = ""
        nominalText = ""
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = "Buku Kas Umum (BKU)",
                subtitle = "Periode ${FormatUtils.namaBulanUpper(filterBulan)} $filterTahun",
                action = {
                    OutlinedButton(onClick = { showPrint = true }) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cetak")
                    }
                }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DropdownSelectorField(
                        label = "Filter Bulan",
                        selectedText = kasMonthOptions.find { it.code == filterBulan }?.label ?: "Semua Bulan",
                        items = kasMonthOptions,
                        itemLabel = { it.label },
                        onSelect = { filterBulan = it.code },
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = filterTahun,
                        onValueChange = { filterTahun = it.filter(Char::isDigit).take(4) },
                        label = { Text("Tahun") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f),
                        singleLine = true
                    )
                }
                SummaryRow("Total Penerimaan", "Rp ${FormatUtils.formatRp(totals.first)}")
                SummaryRow("Total Pengeluaran", "Rp ${FormatUtils.formatRp(totals.second)}")
                SummaryRow("Saldo Akhir BKU", "Rp ${FormatUtils.formatRp(saldoAkhir)}", bold = true)
            }
        }

        item {
            SectionCard(
                title = if (editEntry != null) "Edit Transaksi Kas" else "Catat Penerimaan / Tarik Tunai / Saldo Awal"
            ) {
                DropdownSelectorField(
                    label = "Jenis Transaksi Kas",
                    selectedText = kindOptions.find { it.first == selectedKind }?.second ?: selectedKind,
                    items = kindOptions,
                    itemLabel = { it.second },
                    onSelect = { (k, _) ->
                        selectedKind = k
                        kode = when (k) {
                            BkuKind.TARIK_TUNAI -> "T${entries.count { it.kind == BkuKind.TARIK_TUNAI } + 1}"
                            BkuKind.SALDO_TUNAI_LALU -> "SL"
                            BkuKind.SALDO_BANK_LALU -> "SB"
                            else -> "BOS"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = kode,
                        onValueChange = { kode = it },
                        label = { Text("Kode") },
                        modifier = Modifier.weight(0.7f),
                        singleLine = true
                    )
                    IsoDatePickerField(
                        label = "Tanggal",
                        value = tanggal,
                        onValueChange = { tanggal = it },
                        modifier = Modifier.weight(1.3f)
                    )
                }
                OutlinedTextField(
                    value = uraian,
                    onValueChange = { uraian = it },
                    label = { Text("Uraian Transaksi") },
                    modifier = Modifier.fillMaxWidth().testTag("bku_uraian_input")
                )
                OutlinedTextField(
                    value = nominalText,
                    onValueChange = { nominalText = it.filter(Char::isDigit) },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("bku_nominal_input"),
                    singleLine = true
                )
                Button(
                    onClick = {
                        val (m, y) = FormatUtils.monthYearFromIso(tanggal)
                        val entry = BkuLedgerEntry(
                            id = editEntry?.id.orEmpty(),
                            kind = selectedKind,
                            kode = kode.ifBlank { "BOS" }.trim(),
                            tanggal = tanggal,
                            bulan = m,
                            tahun = y.ifBlank { filterTahun },
                            uraian = uraian.trim(),
                            nominal = nominalText.toDoubleOrNull() ?: 0.0
                        )
                        viewModel.saveBkuEntry(entry, editEntry?.id) { resetEntryForm() }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth().testTag("bku_save_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isSaving) "Menyimpan..." else "Simpan Transaksi Kas")
                }
                if (editEntry != null) {
                    OutlinedButton(onClick = { resetEntryForm() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Batal Edit")
                    }
                }
            }
        }

        if (manualEntries.isNotEmpty()) {
            item {
                Text("Entri Kas Manual (${manualEntries.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(manualEntries, key = { "manual_${it.id}" }) { entry ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${entry.kode} • ${entry.uraian}", fontWeight = FontWeight.SemiBold)
                            Text(
                                "${FormatUtils.formatDateId(entry.tanggal)} • Rp ${FormatUtils.formatRp(entry.nominal)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono)
                            )
                        }
                        IconButton(onClick = {
                            editEntry = entry
                            selectedKind = entry.kind
                            kode = entry.kode
                            tanggal = entry.tanggal
                            uraian = entry.uraian
                            nominalText = entry.nominal.toLong().toString()
                        }) { Icon(Icons.Default.Edit, contentDescription = "Edit entri kas") }
                        IconButton(onClick = { deleteTarget = entry }) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus entri kas", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        item {
            Text("Mutasi Buku Kas Umum (${rows.size} baris)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        items(rows, key = { "bku_${it.id}_${it.jenis}" }) { row ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${FormatUtils.formatDateId(row.tanggal)} • ${row.ref}", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                        if (row.saldoBankInfo > 0) {
                            StatusBadge("Info Bank: Rp ${FormatUtils.formatRp(row.saldoBankInfo)}", positive = true)
                        }
                    }
                    Text(row.uraian, style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val delta = if (row.penerimaan > 0) {
                            "+ Rp ${FormatUtils.formatRp(row.penerimaan)}"
                        } else if (row.pengeluaran > 0) {
                            "- Rp ${FormatUtils.formatRp(row.pengeluaran)}"
                        } else {
                            "Info"
                        }
                        val deltaColor = if (row.penerimaan > 0) Color(0xFF0F766E) else MaterialTheme.colorScheme.error
                        Text(delta, fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold, color = deltaColor)
                        Text(
                            "Saldo: Rp ${FormatUtils.formatRp(row.saldoBerjalan)}",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showPrint) {
        val html = remember(rows, totals, saldoAkhir, filterBulan, filterTahun, sekolah) {
            DocumentPrintManager.buildBkuOrBktHtml(
                context = context,
                title = "BUKU KAS UMUM (BKU)",
                bulanLabel = FormatUtils.namaBulanUpper(filterBulan),
                tahun = filterTahun,
                rows = rows,
                totalTerima = totals.first,
                totalKeluar = totals.second,
                saldoAkhir = saldoAkhir,
                s = sekolah,
                includeRefColumn = true
            )
        }
        HtmlPreviewPrintDialog(
            title = "Cetak BKU",
            jobName = "BKU_${filterTahun}_$filterBulan",
            htmlContent = html,
            onDismiss = { showPrint = false }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Transaksi ${target.kode}?",
            message = "Entri kas \"${target.uraian}\" akan dihapus dari BKU.",
            onConfirm = { viewModel.deleteBkuEntry(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun BktTab(viewModel: BpuViewModel) {
    val context = LocalContext.current
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val entriesState by viewModel.bkuEntriesState.collectAsStateWithLifecycle()
    val entries = (entriesState as? UiState.Success)?.data.orEmpty()
    val bpuState by viewModel.bpuState.collectAsStateWithLifecycle()
    val bpuList = (bpuState as? UiState.Success)?.data.orEmpty()
    val pengadaanState by viewModel.pengadaanState.collectAsStateWithLifecycle()
    val pengadaanList = (pengadaanState as? UiState.Success)?.data.orEmpty()

    var filterBulan by remember { mutableStateOf("all") }
    var filterTahun by remember(sekolah.tahun) { mutableStateOf(sekolah.tahun.ifBlank { "2026" }) }
    var showPrint by remember { mutableStateOf(false) }

    val (rows, totals, saldoAkhir) = remember(filterBulan, filterTahun, entries, bpuList, pengadaanList) {
        BpuViewModel.buildBktRows(filterBulan, filterTahun, entries, bpuList, pengadaanList)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = "Buku Kas Tunai (BKT)",
                subtitle = "Hanya transaksi kas tunai (SL, Tarik Tunai, BPU Tunai, Pengadaan Tunai)",
                action = {
                    OutlinedButton(onClick = { showPrint = true }) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cetak")
                    }
                }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DropdownSelectorField(
                        label = "Filter Bulan",
                        selectedText = kasMonthOptions.find { it.code == filterBulan }?.label ?: "Semua Bulan",
                        items = kasMonthOptions,
                        itemLabel = { it.label },
                        onSelect = { filterBulan = it.code },
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = filterTahun,
                        onValueChange = { filterTahun = it.filter(Char::isDigit).take(4) },
                        label = { Text("Tahun") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f),
                        singleLine = true
                    )
                }
                SummaryRow("Penerimaan Tunai", "Rp ${FormatUtils.formatRp(totals.first)}")
                SummaryRow("Pengeluaran Tunai", "Rp ${FormatUtils.formatRp(totals.second)}")
                SummaryRow("Saldo Tunai Akhir", "Rp ${FormatUtils.formatRp(saldoAkhir)}", bold = true)
            }
        }

        items(rows, key = { "bkt_${it.id}_${it.jenis}" }) { row ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(FormatUtils.formatDateId(row.tanggal), fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                    Text(row.uraian, style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val isIn = row.penerimaan > 0
                        Text(
                            text = if (isIn) "+ Rp ${FormatUtils.formatRp(row.penerimaan)}" else "- Rp ${FormatUtils.formatRp(row.pengeluaran)}",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isIn) Color(0xFF0F766E) else MaterialTheme.colorScheme.error
                        )
                        Text("Saldo: Rp ${FormatUtils.formatRp(row.saldoBerjalan)}", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showPrint) {
        val html = remember(rows, totals, saldoAkhir, filterBulan, filterTahun, sekolah) {
            DocumentPrintManager.buildBkuOrBktHtml(
                context = context,
                title = "BUKU KAS TUNAI (BKT)",
                bulanLabel = FormatUtils.namaBulanUpper(filterBulan),
                tahun = filterTahun,
                rows = rows,
                totalTerima = totals.first,
                totalKeluar = totals.second,
                saldoAkhir = saldoAkhir,
                s = sekolah,
                includeRefColumn = false
            )
        }
        HtmlPreviewPrintDialog(
            title = "Cetak BKT",
            jobName = "BKT_${filterTahun}_$filterBulan",
            htmlContent = html,
            onDismiss = { showPrint = false }
        )
    }
}

@Composable
private fun SilpaTab(viewModel: BpuViewModel) {
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val entriesState by viewModel.bkuEntriesState.collectAsStateWithLifecycle()
    val silpaList = ((entriesState as? UiState.Success)?.data.orEmpty()).filter { it.kind == BkuKind.SILPA_LALU }
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var editId by remember { mutableStateOf<String?>(null) }
    var tahunAsal by remember { mutableStateOf(((sekolah.tahun.toIntOrNull() ?: 2026) - 1).toString()) }
    var jenisSaldo by remember { mutableStateOf("Bank") }
    var tanggal by remember { mutableStateOf(FormatUtils.todayIso()) }
    var nominalText by remember { mutableStateOf("") }
    var uraian by remember { mutableStateOf("Saldo SiLPA BOS Tahun Lalu") }
    var deleteTarget by remember { mutableStateOf<BkuLedgerEntry?>(null) }

    fun resetForm() {
        editId = null
        nominalText = ""
        uraian = "Saldo SiLPA BOS Tahun Lalu"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = "Saldo SiLPA Tahun Lalu",
                subtitle = "Total SiLPA masuk ke perhitungan Register Penutupan Kas"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = tahunAsal,
                        onValueChange = { tahunAsal = it.filter(Char::isDigit).take(4) },
                        label = { Text("Tahun Asal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    DropdownSelectorField(
                        label = "Jenis Saldo",
                        selectedText = jenisSaldo,
                        items = listOf("Bank", "Tunai"),
                        itemLabel = { it },
                        onSelect = { jenisSaldo = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                IsoDatePickerField(label = "Tanggal Pencatatan", value = tanggal, onValueChange = { tanggal = it }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = nominalText,
                    onValueChange = { nominalText = it.filter(Char::isDigit) },
                    label = { Text("Nominal SiLPA (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("silpa_nominal_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = uraian,
                    onValueChange = { uraian = it },
                    label = { Text("Uraian SiLPA") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val (m, y) = FormatUtils.monthYearFromIso(tanggal)
                        val entry = BkuLedgerEntry(
                            id = editId.orEmpty(),
                            kind = BkuKind.SILPA_LALU,
                            kode = "BOS-SIPLAH-LALU",
                            tanggal = tanggal,
                            bulan = m,
                            tahun = y.ifBlank { sekolah.tahun },
                            tahunAsal = tahunAsal,
                            jenisSaldo = jenisSaldo,
                            uraian = uraian.trim(),
                            nominal = nominalText.toDoubleOrNull() ?: 0.0
                        )
                        viewModel.saveBkuEntry(entry, editId) { resetForm() }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isSaving) "Menyimpan..." else "Simpan Saldo SiLPA")
                }
            }
        }

        item {
            val totSilpa = silpaList.sumOf { it.nominal }
            SectionCard(title = "Total SiLPA: Rp ${FormatUtils.formatRp(totSilpa)}") {
                if (silpaList.isEmpty()) {
                    Text("Belum ada saldo SiLPA dicatat.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        items(silpaList, key = { it.id }) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${item.uraian} (${item.jenisSaldo} ${item.tahunAsal})", fontWeight = FontWeight.SemiBold)
                        Text(
                            "${FormatUtils.formatDateId(item.tanggal)} • Rp ${FormatUtils.formatRp(item.nominal)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono)
                        )
                    }
                    IconButton(onClick = {
                        editId = item.id
                        tahunAsal = item.tahunAsal
                        jenisSaldo = item.jenisSaldo.ifBlank { "Bank" }
                        tanggal = item.tanggal
                        nominalText = item.nominal.toLong().toString()
                        uraian = item.uraian
                    }) { Icon(Icons.Default.Edit, contentDescription = "Edit SiLPA") }
                    IconButton(onClick = { deleteTarget = item }) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus SiLPA", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Saldo SiLPA?",
            message = "Entri \"${target.uraian}\" akan dihapus.",
            onConfirm = { viewModel.deleteBkuEntry(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun RekapPajakTab(viewModel: BpuViewModel) {
    val context = LocalContext.current
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val bpuState by viewModel.bpuState.collectAsStateWithLifecycle()
    val valid = ((bpuState as? UiState.Success)?.data.orEmpty()).filter { it.status != "Dibatalkan" }
    var showPrint by remember { mutableStateOf(false) }

    val ppn = valid.sumOf { it.ppn }
    val pph21 = valid.sumOf { it.pph21 }
    val pph22 = valid.sumOf { it.pph22 }
    val pph23 = valid.sumOf { it.pph23 }
    val daerah = valid.sumOf { it.pajakDaerah }
    val total = ppn + pph21 + pph22 + pph23 + daerah

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = "Rekapitulasi Pajak BPU & BNU",
                subtitle = "Akumulasi dari ${valid.size} transaksi aktif Tahun ${sekolah.tahun}",
                action = {
                    OutlinedButton(onClick = { showPrint = true }) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cetak")
                    }
                }
            ) {
                SummaryRow("PPN (${valid.count { it.ppn > 0 }} tx)", "Rp ${FormatUtils.formatRp(ppn)}")
                SummaryRow("PPh Pasal 21 (${valid.count { it.pph21 > 0 }} tx)", "Rp ${FormatUtils.formatRp(pph21)}")
                SummaryRow("PPh Pasal 22 (${valid.count { it.pph22 > 0 }} tx)", "Rp ${FormatUtils.formatRp(pph22)}")
                SummaryRow("PPh Pasal 23 (${valid.count { it.pph23 > 0 }} tx)", "Rp ${FormatUtils.formatRp(pph23)}")
                SummaryRow("Pajak Daerah 10% (${valid.count { it.pajakDaerah > 0 }} tx)", "Rp ${FormatUtils.formatRp(daerah)}")
                HorizontalDivider()
                SummaryRow("Total Akumulasi Pajak", "Rp ${FormatUtils.formatRp(total)}", bold = true)
            }
        }
    }

    if (showPrint) {
        val html = remember(valid, sekolah) {
            DocumentPrintManager.buildRekapPajakHtml(context, valid, sekolah)
        }
        HtmlPreviewPrintDialog(
            title = "Rekapitulasi Pajak BPU",
            jobName = "Rekap_Pajak_${sekolah.tahun}",
            htmlContent = html,
            onDismiss = { showPrint = false }
        )
    }
}
