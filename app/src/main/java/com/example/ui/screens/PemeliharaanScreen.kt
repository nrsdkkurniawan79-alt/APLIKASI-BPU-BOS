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
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.RabItem
import com.example.data.RabPemeliharaan
import com.example.data.SpkPemeliharaan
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
import kotlin.math.roundToLong

private data class EditableRabItem(
    val uraian: String = "",
    val volume: String = "1",
    val satuan: String = "Unit",
    val harga: String = "0"
) {
    fun toModel(): RabItem? {
        if (uraian.isBlank()) return null
        val vol = volume.replace(",", ".").toDoubleOrNull() ?: 0.0
        val price = harga.toDoubleOrNull() ?: 0.0
        if (vol <= 0.0) return null
        return RabItem(
            uraian = uraian.trim(),
            volume = vol,
            satuan = satuan.ifBlank { "Unit" }.trim(),
            hargaSatuan = price,
            jumlah = vol * price
        )
    }
}

@Composable
fun PemeliharaanScreen(viewModel: BpuViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("RAB", "SPK", "Daftar Hadir", "Upah Pekerja")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("pemeliharaan_tab_$index")
                )
            }
        }
        when (selectedTab) {
            0 -> RabPemeliharaanTab(viewModel)
            1 -> SpkPemeliharaanTab(viewModel)
            2 -> DaftarHadirTab(viewModel)
            else -> DaftarUpahTab(viewModel)
        }
    }
}

@Composable
private fun RabPemeliharaanTab(viewModel: BpuViewModel) {
    val context = LocalContext.current
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val rabState by viewModel.rabState.collectAsStateWithLifecycle()
    val rabList = (rabState as? UiState.Success)?.data.orEmpty()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var editId by remember { mutableStateOf<String?>(null) }
    var idRab by remember(rabList.size, editId) {
        mutableStateOf(if (editId == null) "RAB-${(rabList.size + 1).toString().padStart(2, '0')}" else "")
    }
    var tanggal by remember { mutableStateOf(FormatUtils.todayIso()) }
    var namaKegiatan by remember { mutableStateOf("") }
    var sumberDana by remember { mutableStateOf("BOS Reguler") }
    var pakaiPpn by remember { mutableStateOf(true) }
    val items = remember { mutableStateListOf(EditableRabItem()) }

    var previewRab by remember { mutableStateOf<RabPemeliharaan?>(null) }
    var deleteTarget by remember { mutableStateOf<RabPemeliharaan?>(null) }

    val parsedItems = items.mapNotNull { it.toModel() }
    val subTotal = parsedItems.sumOf { it.jumlah }
    val ppn = if (pakaiPpn) (subTotal * 0.11).roundToLong().toDouble() else 0.0
    val totalRab = subTotal + ppn

    fun resetForm() {
        editId = null
        idRab = "RAB-${(rabList.size + 1).toString().padStart(2, '0')}"
        tanggal = FormatUtils.todayIso()
        namaKegiatan = ""
        sumberDana = "BOS Reguler"
        pakaiPpn = true
        items.clear()
        items.add(EditableRabItem())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = if (editId != null) "Edit RAB Pemeliharaan" else "Buat RAB Pemeliharaan",
                subtitle = "Rencana Anggaran Biaya sarana prasarana sekolah"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = idRab,
                        onValueChange = { idRab = it },
                        label = { Text("Kode RAB") },
                        modifier = Modifier.weight(1f).testTag("rab_id_input"),
                        singleLine = true
                    )
                    IsoDatePickerField(
                        label = "Tanggal RAB",
                        value = tanggal,
                        onValueChange = { tanggal = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = namaKegiatan,
                    onValueChange = { namaKegiatan = it },
                    label = { Text("Nama Kegiatan Pemeliharaan") },
                    modifier = Modifier.fillMaxWidth().testTag("rab_kegiatan_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = sumberDana,
                        onValueChange = { sumberDana = it },
                        label = { Text("Sumber Dana") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(Modifier.width(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("PPN 11%", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.width(6.dp))
                        Switch(checked = pakaiPpn, onCheckedChange = { pakaiPpn = it })
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Rincian Bahan / Pekerjaan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { items.add(EditableRabItem()) }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tambah Baris")
                    }
                }

                items.forEachIndexed { index, row ->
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
                                Text("Item #${index + 1}", style = MaterialTheme.typography.labelLarge)
                                if (items.size > 1) {
                                    IconButton(onClick = { items.removeAt(index) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus item RAB", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = row.uraian,
                                onValueChange = { items[index] = row.copy(uraian = it) },
                                label = { Text("Uraian Bahan / Pekerjaan") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = row.volume,
                                    onValueChange = { items[index] = row.copy(volume = it) },
                                    label = { Text("Vol") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(0.28f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = row.satuan,
                                    onValueChange = { items[index] = row.copy(satuan = it) },
                                    label = { Text("Satuan") },
                                    modifier = Modifier.weight(0.32f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = row.harga,
                                    onValueChange = { items[index] = row.copy(harga = it.filter(Char::isDigit)) },
                                    label = { Text("Harga") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(0.4f),
                                    singleLine = true
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SummaryRow("Sub Total", "Rp ${FormatUtils.formatRp(subTotal)}")
                    SummaryRow("PPN 11%", "Rp ${FormatUtils.formatRp(ppn)}")
                    SummaryRow("Total RAB", "Rp ${FormatUtils.formatRp(totalRab)}", bold = true)
                    Text(
                        text = FormatUtils.terbilang(totalRab),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = {
                        val model = RabPemeliharaan(
                            id = editId.orEmpty(),
                            idRab = idRab.ifBlank { "RAB-01" }.trim(),
                            tanggal = tanggal,
                            namaKegiatan = namaKegiatan.trim(),
                            sumberDana = sumberDana.ifBlank { "BOS Reguler" }.trim(),
                            pakaiPpn = pakaiPpn,
                            items = parsedItems,
                            subTotal = subTotal,
                            ppn = ppn,
                            totalRab = totalRab,
                            status = "Aktif"
                        )
                        viewModel.saveRab(model, editId) { resetForm() }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth().testTag("rab_save_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isSaving) "Menyimpan..." else "Simpan RAB Pemeliharaan")
                }
                if (editId != null) {
                    OutlinedButton(onClick = { resetForm() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Batal Edit")
                    }
                }
            }
        }

        item {
            Text("Arsip RAB Pemeliharaan (${rabList.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (rabList.isEmpty()) {
            item {
                SectionCard(title = "Belum Ada RAB") {
                    Text("Simpan RAB pemeliharaan untuk dipakai di SPK.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(rabList, key = { it.id }) { rab ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(rab.idRab, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            StatusBadge(rab.status, positive = rab.status != "Dibatalkan")
                        }
                        Text(rab.namaKegiatan, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${FormatUtils.formatDateId(rab.tanggal)} • Rp ${FormatUtils.formatRp(rab.totalRab)} (${rab.items.size} item)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(onClick = { previewRab = rab }) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Cetak RAB")
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                editId = rab.id
                                idRab = rab.idRab
                                tanggal = rab.tanggal
                                namaKegiatan = rab.namaKegiatan
                                sumberDana = rab.sumberDana
                                pakaiPpn = rab.pakaiPpn
                                items.clear()
                                if (rab.items.isNotEmpty()) {
                                    rab.items.forEach {
                                        items.add(
                                            EditableRabItem(
                                                uraian = it.uraian,
                                                volume = it.volume.toString(),
                                                satuan = it.satuan,
                                                harga = it.hargaSatuan.toLong().toString()
                                            )
                                        )
                                    }
                                } else {
                                    items.add(EditableRabItem())
                                }
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit RAB")
                            }
                            IconButton(onClick = { deleteTarget = rab }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus RAB", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    previewRab?.let { rab ->
        val html = remember(rab, sekolah) {
            DocumentPrintManager.buildRabHtml(context, rab, sekolah)
        }
        HtmlPreviewPrintDialog(
            title = "Cetak RAB - ${rab.idRab}",
            jobName = "RAB_${rab.idRab}",
            htmlContent = html,
            onDismiss = { previewRab = null }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus RAB ${target.idRab}?",
            message = "Data RAB ini akan dihapus permanen.",
            onConfirm = { viewModel.deleteRab(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun SpkPemeliharaanTab(viewModel: BpuViewModel) {
    val context = LocalContext.current
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val rabState by viewModel.rabState.collectAsStateWithLifecycle()
    val rabList = (rabState as? UiState.Success)?.data.orEmpty()
    val spkState by viewModel.spkState.collectAsStateWithLifecycle()
    val spkList = (spkState as? UiState.Success)?.data.orEmpty()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var editId by remember { mutableStateOf<String?>(null) }
    var noSpk by remember(sekolah, spkList.size, editId) {
        mutableStateOf(
            if (editId == null) BpuViewModel.nextSpkNumber(sekolah, spkList) else ""
        )
    }
    var selectedRabId by remember { mutableStateOf("") }
    var namaKegiatan by remember { mutableStateOf("") }
    var namaPenyedia by remember { mutableStateOf("") }
    var tanggalMulai by remember { mutableStateOf(FormatUtils.todayIso()) }
    var tanggalSelesai by remember { mutableStateOf(FormatUtils.todayIso()) }
    var nilaiText by remember { mutableStateOf("") }
    var statusPekerjaan by remember { mutableStateOf("Berjalan") }

    var previewSpk by remember { mutableStateOf<SpkPemeliharaan?>(null) }
    var deleteTarget by remember { mutableStateOf<SpkPemeliharaan?>(null) }

    fun resetForm() {
        editId = null
        noSpk = BpuViewModel.nextSpkNumber(sekolah, spkList)
        selectedRabId = ""
        namaKegiatan = ""
        namaPenyedia = ""
        tanggalMulai = FormatUtils.todayIso()
        tanggalSelesai = FormatUtils.todayIso()
        nilaiText = ""
        statusPekerjaan = "Berjalan"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = if (editId != null) "Edit Surat Perintah Kerja (SPK)" else "Buat Surat Perintah Kerja (SPK)",
                subtitle = "Terhubung ke RAB & mencantumkan klausul denda keterlambatan 1‰/hari"
            ) {
                if (rabList.isNotEmpty()) {
                    DropdownSelectorField(
                        label = "Tautkan RAB (Opsional)",
                        selectedText = if (selectedRabId.isBlank()) "Pilih RAB untuk isi otomatis" else selectedRabId,
                        items = rabList,
                        itemLabel = { "${it.idRab} • ${it.namaKegiatan} (Rp ${FormatUtils.formatRp(it.totalRab)})" },
                        onSelect = { rab ->
                            selectedRabId = rab.idRab
                            namaKegiatan = rab.namaKegiatan
                            nilaiText = rab.totalRab.toLong().toString()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = noSpk,
                    onValueChange = { noSpk = it },
                    label = { Text("Nomor SPK") },
                    modifier = Modifier.fillMaxWidth().testTag("spk_nomor_input"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = namaKegiatan,
                    onValueChange = { namaKegiatan = it },
                    label = { Text("Nama Kegiatan Pekerjaan") },
                    modifier = Modifier.fillMaxWidth().testTag("spk_kegiatan_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = namaPenyedia,
                        onValueChange = { namaPenyedia = it },
                        label = { Text("Penyedia / Pelaksana") },
                        modifier = Modifier.weight(1f).testTag("spk_penyedia_input"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = nilaiText,
                        onValueChange = { nilaiText = it.filter(Char::isDigit) },
                        label = { Text("Nilai Pekerjaan (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    IsoDatePickerField(
                        label = "Tanggal Mulai",
                        value = tanggalMulai,
                        onValueChange = { tanggalMulai = it },
                        modifier = Modifier.weight(1f)
                    )
                    IsoDatePickerField(
                        label = "Tanggal Selesai",
                        value = tanggalSelesai,
                        onValueChange = { tanggalSelesai = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                DropdownSelectorField(
                    label = "Status Pekerjaan",
                    selectedText = statusPekerjaan,
                    items = listOf("Berjalan", "Selesai", "Dibatalkan"),
                    itemLabel = { it },
                    onSelect = { statusPekerjaan = it },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val spk = SpkPemeliharaan(
                            id = editId.orEmpty(),
                            noSpk = noSpk.trim(),
                            idRab = selectedRabId.trim(),
                            namaKegiatan = namaKegiatan.trim(),
                            namaPenyedia = namaPenyedia.trim(),
                            tanggalMulai = tanggalMulai,
                            tanggalSelesai = tanggalSelesai,
                            nilaiPekerjaan = nilaiText.toDoubleOrNull() ?: 0.0,
                            statusPekerjaan = statusPekerjaan
                        )
                        viewModel.saveSpk(spk, editId) { resetForm() }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth().testTag("spk_save_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isSaving) "Menyimpan..." else "Simpan SPK")
                }
                if (editId != null) {
                    OutlinedButton(onClick = { resetForm() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Batal Edit")
                    }
                }
            }
        }

        item {
            Text("Daftar SPK (${spkList.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (spkList.isEmpty()) {
            item {
                SectionCard(title = "Belum Ada SPK") {
                    Text("Buat SPK terlebih dahulu untuk mencatat daftar hadir & upah pekerja.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(spkList, key = { it.id }) { spk ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(spk.noSpk, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            StatusBadge(spk.statusPekerjaan, positive = spk.statusPekerjaan != "Dibatalkan")
                        }
                        Text("${spk.namaKegiatan} • ${spk.namaPenyedia}", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${FormatUtils.formatDateId(spk.tanggalMulai)} s.d. ${FormatUtils.formatDateId(spk.tanggalSelesai)} • Rp ${FormatUtils.formatRp(spk.nilaiPekerjaan)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(onClick = { previewSpk = spk }) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Cetak SPK")
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                editId = spk.id
                                noSpk = spk.noSpk
                                selectedRabId = spk.idRab
                                namaKegiatan = spk.namaKegiatan
                                namaPenyedia = spk.namaPenyedia
                                tanggalMulai = spk.tanggalMulai
                                tanggalSelesai = spk.tanggalSelesai
                                nilaiText = spk.nilaiPekerjaan.toLong().toString()
                                statusPekerjaan = spk.statusPekerjaan
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit SPK")
                            }
                            IconButton(onClick = { deleteTarget = spk }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus SPK", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    previewSpk?.let { spk ->
        val html = remember(spk, sekolah) {
            DocumentPrintManager.buildSpkHtml(context, spk, sekolah)
        }
        HtmlPreviewPrintDialog(
            title = "Cetak SPK - ${spk.noSpk}",
            jobName = "SPK_${spk.noSpk.replace("/", "_")}",
            htmlContent = html,
            onDismiss = { previewSpk = null }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus SPK ${target.noSpk}?",
            message = "Data SPK ini akan dihapus.",
            onConfirm = { viewModel.deleteSpk(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
internal fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
