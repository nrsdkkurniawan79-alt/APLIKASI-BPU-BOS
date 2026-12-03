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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HadirPekerja
import com.example.data.UiState
import com.example.data.UpahPekerja
import com.example.print.DocumentPrintManager
import com.example.ui.BpuViewModel
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.HtmlPreviewPrintDialog
import com.example.ui.components.IsoDatePickerField
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.JetBrainsMono
import com.example.util.FormatUtils

private data class EditableWorkerRow(
    val namaPekerja: String = "",
    val jabatan: String = "Tukang",
    val jamDatang: String = "07:30",
    val jamPulang: String = "16:00",
    val hadir: Boolean = true
)

private data class UpahRateInput(
    val ratePerHari: String,
    val potongan: String = "0"
)

private fun defaultDailyWage(jabatan: String): Long = when (jabatan) {
    "Mandor" -> 150_000L
    "Kenek" -> 100_000L
    else -> 130_000L
}

@Composable
fun DaftarHadirTab(viewModel: BpuViewModel) {
    val context = LocalContext.current
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val spkState by viewModel.spkState.collectAsStateWithLifecycle()
    val spkList = (spkState as? UiState.Success)?.data.orEmpty()
    val hadirState by viewModel.hadirState.collectAsStateWithLifecycle()
    val hadirList = (hadirState as? UiState.Success)?.data.orEmpty()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var selectedNoSpk by remember { mutableStateOf("") }
    LaunchedEffect(spkList) {
        if (selectedNoSpk.isBlank() && spkList.isNotEmpty()) {
            selectedNoSpk = spkList.first().noSpk
        }
    }
    var tanggalKerja by remember { mutableStateOf(FormatUtils.todayIso()) }
    val workers = remember { mutableStateListOf(EditableWorkerRow()) }
    var showPrintPreview by remember { mutableStateOf(false) }

    LaunchedEffect(selectedNoSpk, tanggalKerja, hadirList) {
        if (selectedNoSpk.isBlank()) return@LaunchedEffect
        val existingDay = hadirList.filter { it.noSpk == selectedNoSpk && it.tanggalKerja == tanggalKerja }
        if (existingDay.isNotEmpty()) {
            workers.clear()
            existingDay.forEach { h ->
                workers.add(
                    EditableWorkerRow(
                        namaPekerja = h.namaPekerja,
                        jabatan = h.jabatan,
                        jamDatang = h.jamDatang,
                        jamPulang = h.jamPulang,
                        hadir = h.statusHadir == "Hadir"
                    )
                )
            }
        }
    }

    val rekap = remember(selectedNoSpk, hadirList) {
        if (selectedNoSpk.isBlank()) emptyList()
        else BpuViewModel.computeRekapHadir(selectedNoSpk, "", "", hadirList)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = "Daftar Hadir Pekerja Harian",
                subtitle = "Otomatis deduplikasi berdasarkan SPK, tanggal, dan nama pekerja"
            ) {
                if (spkList.isEmpty()) {
                    Text("Buat SPK di tab SPK terlebih dahulu untuk mencatat kehadiran.", color = MaterialTheme.colorScheme.error)
                } else {
                    DropdownSelectorField(
                        label = "Pilih Nomor SPK",
                        selectedText = selectedNoSpk,
                        items = spkList,
                        itemLabel = { "${it.noSpk} • ${it.namaKegiatan}" },
                        onSelect = { selectedNoSpk = it.noSpk },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                IsoDatePickerField(
                    label = "Tanggal Kerja",
                    value = tanggalKerja,
                    onValueChange = { tanggalKerja = it },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Daftar Pekerja", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { workers.add(EditableWorkerRow()) }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tambah Pekerja")
                    }
                }

                workers.forEachIndexed { idx, w ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Pekerja #${idx + 1}", style = MaterialTheme.typography.labelLarge)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (w.hadir) "Hadir" else "Tidak Hadir", style = MaterialTheme.typography.labelMedium)
                                    Spacer(Modifier.width(6.dp))
                                    Switch(
                                        checked = w.hadir,
                                        onCheckedChange = { workers[idx] = w.copy(hadir = it) }
                                    )
                                    if (workers.size > 1) {
                                        IconButton(onClick = { workers.removeAt(idx) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Hapus pekerja", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = w.namaPekerja,
                                    onValueChange = { workers[idx] = w.copy(namaPekerja = it) },
                                    label = { Text("Nama Pekerja") },
                                    modifier = Modifier.weight(1.2f),
                                    singleLine = true
                                )
                                DropdownSelectorField(
                                    label = "Jabatan",
                                    selectedText = w.jabatan,
                                    items = listOf("Tukang", "Kenek", "Mandor"),
                                    itemLabel = { it },
                                    onSelect = { workers[idx] = w.copy(jabatan = it) },
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = w.jamDatang,
                                    onValueChange = { workers[idx] = w.copy(jamDatang = it) },
                                    label = { Text("Datang") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = w.jamPulang,
                                    onValueChange = { workers[idx] = w.copy(jamPulang = it) },
                                    label = { Text("Pulang") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val validWorkers = workers.filter { it.namaPekerja.isNotBlank() }.map { w ->
                            HadirPekerja(
                                noSpk = selectedNoSpk,
                                tanggalKerja = tanggalKerja,
                                namaPekerja = w.namaPekerja.trim(),
                                jabatan = w.jabatan,
                                jamDatang = w.jamDatang.ifBlank { "07:30" },
                                jamPulang = w.jamPulang.ifBlank { "16:00" },
                                statusHadir = if (w.hadir) "Hadir" else "Tidak Hadir"
                            )
                        }
                        viewModel.saveHadirBatch(selectedNoSpk, tanggalKerja, validWorkers)
                    },
                    enabled = !isSaving && selectedNoSpk.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("hadir_save_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isSaving) "Menyimpan..." else "Simpan Presensi Harian")
                }
            }
        }

        item {
            SectionCard(
                title = "Rekap Kehadiran (${rekap.size} Pekerja)",
                action = {
                    if (selectedNoSpk.isNotBlank()) {
                        OutlinedButton(onClick = { showPrintPreview = true }) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cetak")
                        }
                    }
                }
            ) {
                if (rekap.isEmpty()) {
                    Text("Belum ada presensi tersimpan untuk SPK ini.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    rekap.forEach { row ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${row.namaPekerja} (${row.jabatan})", fontWeight = FontWeight.SemiBold)
                                    StatusBadge("${row.jumlahHari} Hari Hadir", positive = true)
                                }
                                Text(
                                    text = "Tgl: ${row.tanggalHadir.joinToString(", ") { FormatUtils.formatDateId(it) }.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPrintPreview) {
        val spk = spkList.find { it.noSpk == selectedNoSpk }
        val html = remember(selectedNoSpk, rekap, sekolah) {
            DocumentPrintManager.buildHadirHtml(context, spk, selectedNoSpk, rekap, sekolah)
        }
        HtmlPreviewPrintDialog(
            title = "Daftar Hadir - $selectedNoSpk",
            jobName = "Hadir_${selectedNoSpk.replace("/", "_")}",
            htmlContent = html,
            onDismiss = { showPrintPreview = false }
        )
    }
}

@Composable
fun DaftarUpahTab(viewModel: BpuViewModel) {
    val context = LocalContext.current
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val spkState by viewModel.spkState.collectAsStateWithLifecycle()
    val spkList = (spkState as? UiState.Success)?.data.orEmpty()
    val hadirState by viewModel.hadirState.collectAsStateWithLifecycle()
    val hadirList = (hadirState as? UiState.Success)?.data.orEmpty()
    val upahState by viewModel.upahState.collectAsStateWithLifecycle()
    val upahHistory = (upahState as? UiState.Success)?.data.orEmpty()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var selectedNoSpk by remember { mutableStateOf("") }
    LaunchedEffect(spkList) {
        if (selectedNoSpk.isBlank() && spkList.isNotEmpty()) {
            selectedNoSpk = spkList.first().noSpk
        }
    }
    var periodeMulai by remember { mutableStateOf("") }
    var periodeSelesai by remember { mutableStateOf("") }
    var tanggalBayar by remember { mutableStateOf(FormatUtils.todayIso()) }

    val rateMap = remember { mutableStateMapOf<String, UpahRateInput>() }
    var previewRows by remember { mutableStateOf<List<UpahPekerja>?>(null) }

    val rekap = remember(selectedNoSpk, periodeMulai, periodeSelesai, hadirList) {
        if (selectedNoSpk.isBlank()) emptyList()
        else BpuViewModel.computeRekapHadir(selectedNoSpk, periodeMulai, periodeSelesai, hadirList)
            .filter { it.jumlahHari > 0 }
    }

    val computedRows = rekap.map { r ->
        val key = "${r.namaPekerja}|${r.jabatan}"
        val input = rateMap[key] ?: UpahRateInput(defaultDailyWage(r.jabatan).toString(), "0")
        val perHari = input.ratePerHari.toDoubleOrNull() ?: 0.0
        val totUpah = r.jumlahHari * perHari
        val potongan = input.potongan.toDoubleOrNull() ?: 0.0
        val diterima = (totUpah - potongan).coerceAtLeast(0.0)
        UpahPekerja(
            noSpk = selectedNoSpk,
            namaPekerja = r.namaPekerja,
            jabatan = r.jabatan,
            jumlahHari = r.jumlahHari,
            upahPerHari = perHari,
            totalUpah = totUpah,
            potongan = potongan,
            upahDiterima = diterima,
            tanggalBayar = tanggalBayar
        )
    }
    val grandTotal = computedRows.sumOf { it.upahDiterima }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = "Perhitungan Upah Pekerja",
                subtitle = "Otomatis menarik jumlah hari Hadir dari presensi SPK"
            ) {
                if (spkList.isNotEmpty()) {
                    DropdownSelectorField(
                        label = "Pilih Nomor SPK",
                        selectedText = selectedNoSpk,
                        items = spkList,
                        itemLabel = { "${it.noSpk} • ${it.namaKegiatan}" },
                        onSelect = { selectedNoSpk = it.noSpk },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    IsoDatePickerField(
                        label = "Periode Awal",
                        value = periodeMulai,
                        onValueChange = { periodeMulai = it },
                        modifier = Modifier.weight(1f)
                    )
                    IsoDatePickerField(
                        label = "Periode Akhir",
                        value = periodeSelesai,
                        onValueChange = { periodeSelesai = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IsoDatePickerField(
                        label = "Tanggal Bayar",
                        value = tanggalBayar,
                        onValueChange = { tanggalBayar = it },
                        modifier = Modifier.weight(1f)
                    )
                    if (periodeMulai.isNotBlank() || periodeSelesai.isNotBlank()) {
                        TextButton(onClick = {
                            periodeMulai = ""
                            periodeSelesai = ""
                        }) { Text("Reset Filter") }
                    }
                }

                HorizontalDivider()

                if (rekap.isEmpty()) {
                    Text(
                        "Belum ada pekerja dengan status Hadir pada periode ini.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    rekap.forEachIndexed { i, r ->
                        val key = "${r.namaPekerja}|${r.jabatan}"
                        val input = rateMap[key] ?: UpahRateInput(defaultDailyWage(r.jabatan).toString(), "0")
                        val row = computedRows[i]
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${r.namaPekerja} (${r.jabatan})", fontWeight = FontWeight.Bold)
                                    Text("${r.jumlahHari} Hari", fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = input.ratePerHari,
                                        onValueChange = { rateMap[key] = input.copy(ratePerHari = it.filter(Char::isDigit)) },
                                        label = { Text("Upah/Hari") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = input.potongan,
                                        onValueChange = { rateMap[key] = input.copy(potongan = it.filter(Char::isDigit)) },
                                        label = { Text("Potongan") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                                SummaryRow("Diterima", "Rp ${FormatUtils.formatRp(row.upahDiterima)}", bold = true)
                            }
                        }
                    }

                    HorizontalDivider()
                    SummaryRow("Total Semua Upah", "Rp ${FormatUtils.formatRp(grandTotal)}", bold = true)
                    Text(
                        text = FormatUtils.terbilang(grandTotal),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.saveUpahBatch(selectedNoSpk, tanggalBayar, computedRows) },
                            enabled = !isSaving && computedRows.isNotEmpty(),
                            modifier = Modifier.weight(1f).testTag("upah_save_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSaving) "Menyimpan..." else "Simpan Upah")
                        }
                        OutlinedButton(
                            onClick = { previewRows = computedRows },
                            enabled = computedRows.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kwitansi")
                        }
                    }
                }
            }
        }

        if (upahHistory.isNotEmpty()) {
            item {
                Text("Riwayat Pembayaran Upah (${upahHistory.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(upahHistory, key = { it.id }) { u ->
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
                            Text("${u.namaPekerja} (${u.jabatan})", fontWeight = FontWeight.SemiBold)
                            Text(
                                "${u.noSpk} • ${u.jumlahHari} hari • ${FormatUtils.formatDateId(u.tanggalBayar)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "Rp ${FormatUtils.formatRp(u.upahDiterima)}",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    previewRows?.let { rows ->
        val spk = spkList.find { it.noSpk == selectedNoSpk }
        val html = remember(rows, selectedNoSpk, tanggalBayar, sekolah) {
            DocumentPrintManager.buildKwitansiUpahHtml(context, spk, selectedNoSpk, tanggalBayar, rows, sekolah)
        }
        HtmlPreviewPrintDialog(
            title = "Kwitansi Upah - $selectedNoSpk",
            jobName = "Upah_${selectedNoSpk.replace("/", "_")}",
            htmlContent = html,
            landscape = true,
            onDismiss = { previewRows = null }
        )
    }
}
