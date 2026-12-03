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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.PengadaanBarang
import com.example.data.PengadaanItem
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

private data class EditablePengadaanItem(
    val nama: String = "",
    val spesifikasi: String = "-",
    val jumlah: String = "1",
    val satuan: String = "Unit",
    val harga: String = "0"
) {
    fun toModel(): PengadaanItem? {
        if (nama.isBlank()) return null
        val qty = jumlah.replace(",", ".").toDoubleOrNull() ?: 0.0
        val price = harga.toDoubleOrNull() ?: 0.0
        if (qty <= 0.0) return null
        return PengadaanItem(
            nama = nama.trim(),
            spesifikasi = spesifikasi.ifBlank { "-" }.trim(),
            jumlah = qty,
            satuan = satuan.ifBlank { "Unit" }.trim(),
            hargaSatuan = price,
            subtotal = qty * price
        )
    }
}

@Composable
fun PengadaanScreen(viewModel: BpuViewModel) {
    val context = LocalContext.current
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val pengadaanState by viewModel.pengadaanState.collectAsStateWithLifecycle()
    val list = (pengadaanState as? UiState.Success)?.data.orEmpty()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var editId by remember { mutableStateOf<String?>(null) }
    var nomorPesanan by remember { mutableStateOf("") }
    var tanggal by remember { mutableStateOf(FormatUtils.todayIso()) }
    var tanggalBku by remember { mutableStateOf(FormatUtils.todayIso()) }
    var sumberDana by remember { mutableStateOf("BOS") }
    var metodePembayaran by remember { mutableStateOf("Tunai") }
    var referensiBku by remember { mutableStateOf("") }
    var kegiatan by remember { mutableStateOf("") }
    var kodeRekening by remember { mutableStateOf("") }
    var rekanan by remember { mutableStateOf("") }
    var alamatRekanan by remember { mutableStateOf("") }
    var pimpinanRekanan by remember { mutableStateOf("") }
    var jabatanRekanan by remember { mutableStateOf("Direktur") }
    var catatan by remember { mutableStateOf("Barang wajib dikirim sesuai spesifikasi dan tepat waktu.") }

    var nomorPemeriksaan by remember { mutableStateOf("") }
    var tanggalPemeriksaan by remember { mutableStateOf(FormatUtils.todayIso()) }
    var pemeriksa by remember { mutableStateOf("") }
    var hasilPemeriksaan by remember { mutableStateOf("SESUAI") }

    var nomorBast by remember { mutableStateOf("") }
    var tanggalBast by remember { mutableStateOf(FormatUtils.todayIso()) }
    var penerimaBarang by remember { mutableStateOf("") }

    val items = remember { mutableStateListOf(EditablePengadaanItem()) }

    var previewPair by remember { mutableStateOf<Pair<PengadaanBarang, String>?>(null) }
    var deleteTarget by remember { mutableStateOf<PengadaanBarang?>(null) }

    val computedItems = items.mapNotNull { it.toModel() }
    val grandTotal = computedItems.sumOf { it.subtotal }

    fun resetForm() {
        editId = null
        nomorPesanan = ""
        tanggal = FormatUtils.todayIso()
        tanggalBku = FormatUtils.todayIso()
        referensiBku = ""
        kegiatan = ""
        kodeRekening = ""
        rekanan = ""
        alamatRekanan = ""
        pimpinanRekanan = ""
        nomorPemeriksaan = ""
        nomorBast = ""
        items.clear()
        items.add(EditablePengadaanItem())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = if (editId != null) "Edit Pengadaan Barang" else "Administrasi Pengadaan Barang",
                subtitle = "Surat Pesanan (SP), BAP, dan BAST terintegrasi otomatis ke BKU/BKT"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = nomorPesanan,
                        onValueChange = { nomorPesanan = it },
                        label = { Text("Nomor Surat Pesanan") },
                        modifier = Modifier.weight(1f).testTag("pg_nomor_input"),
                        singleLine = true
                    )
                    IsoDatePickerField(
                        label = "Tgl Pesanan",
                        value = tanggal,
                        onValueChange = { tanggal = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DropdownSelectorField(
                        label = "Metode Bayar",
                        selectedText = metodePembayaran,
                        items = listOf("Tunai", "Transfer"),
                        itemLabel = { it },
                        onSelect = { metodePembayaran = it },
                        modifier = Modifier.weight(1f)
                    )
                    IsoDatePickerField(
                        label = "Tgl BKU",
                        value = tanggalBku,
                        onValueChange = { tanggalBku = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = sumberDana,
                        onValueChange = { sumberDana = it },
                        label = { Text("Sumber Dana") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = referensiBku,
                        onValueChange = { referensiBku = it },
                        label = { Text("Ref BPU (Opsional)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = kegiatan,
                    onValueChange = { kegiatan = it },
                    label = { Text("Nama Kegiatan") },
                    modifier = Modifier.fillMaxWidth().testTag("pg_kegiatan_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = rekanan,
                        onValueChange = { rekanan = it },
                        label = { Text("Penyedia / Rekanan") },
                        modifier = Modifier.weight(1f).testTag("pg_rekanan_input"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pimpinanRekanan,
                        onValueChange = { pimpinanRekanan = it },
                        label = { Text("Pimpinan Penyedia") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = alamatRekanan,
                    onValueChange = { alamatRekanan = it },
                    label = { Text("Alamat Penyedia") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Rincian Barang", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { items.add(EditablePengadaanItem()) }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tambah Barang")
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
                                Text("Barang #${index + 1}", style = MaterialTheme.typography.labelLarge)
                                if (items.size > 1) {
                                    IconButton(onClick = { items.removeAt(index) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus baris", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = row.nama,
                                onValueChange = { items[index] = row.copy(nama = it) },
                                label = { Text("Nama Barang") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = row.spesifikasi,
                                onValueChange = { items[index] = row.copy(spesifikasi = it) },
                                label = { Text("Spesifikasi") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = row.jumlah,
                                    onValueChange = { items[index] = row.copy(jumlah = it) },
                                    label = { Text("Vol") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(0.3f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = row.satuan,
                                    onValueChange = { items[index] = row.copy(satuan = it) },
                                    label = { Text("Satuan") },
                                    modifier = Modifier.weight(0.3f),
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

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Pengadaan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Rp ${FormatUtils.formatRp(grandTotal)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                HorizontalDivider()
                Text("Berita Acara Pemeriksaan & Serah Terima (BAP & BAST)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = nomorPemeriksaan,
                        onValueChange = { nomorPemeriksaan = it },
                        label = { Text("No BAP") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pemeriksa,
                        onValueChange = { pemeriksa = it },
                        label = { Text("Pemeriksa") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = nomorBast,
                        onValueChange = { nomorBast = it },
                        label = { Text("No BAST") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = penerimaBarang,
                        onValueChange = { penerimaBarang = it },
                        label = { Text("Penerima Barang") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Button(
                    onClick = {
                        val model = PengadaanBarang(
                            id = editId.orEmpty(),
                            nomorPesanan = nomorPesanan.trim(),
                            tanggal = tanggal,
                            sumberDana = sumberDana.ifBlank { "BOS" },
                            rekanan = rekanan.trim(),
                            alamatRekanan = alamatRekanan.trim(),
                            pimpinanRekanan = pimpinanRekanan.trim(),
                            jabatanRekanan = jabatanRekanan.ifBlank { "Direktur" },
                            referensiBku = referensiBku.trim(),
                            tanggalBku = tanggalBku,
                            metodePembayaran = metodePembayaran,
                            kegiatan = kegiatan.trim(),
                            kodeRekening = kodeRekening.trim(),
                            items = computedItems,
                            total = grandTotal,
                            nomorPemeriksaan = nomorPemeriksaan.trim(),
                            tanggalPemeriksaan = tanggalPemeriksaan,
                            pemeriksa = pemeriksa.trim(),
                            hasilPemeriksaan = hasilPemeriksaan,
                            nomorBast = nomorBast.trim(),
                            tanggalBast = tanggalBast,
                            penerimaBarang = penerimaBarang.trim(),
                            catatan = catatan.trim(),
                            status = "Aktif"
                        )
                        viewModel.savePengadaan(model, editId) { resetForm() }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth().testTag("pg_save_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isSaving) "Menyimpan..." else "Simpan Pengadaan Barang")
                }
                if (editId != null) {
                    OutlinedButton(onClick = { resetForm() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Batal Edit")
                    }
                }
            }
        }

        item {
            Text("Arsip Pengadaan Barang", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (list.isEmpty()) {
            item {
                SectionCard(title = "Belum Ada Data") {
                    Text("Dokumen Surat Pesanan, BAP, dan BAST akan muncul di sini.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(list, key = { it.id }) { p ->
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
                            Text(p.nomorPesanan, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            StatusBadge(p.metodePembayaran, positive = p.metodePembayaran == "Tunai")
                        }
                        Text("${p.kegiatan} • ${p.rekanan}", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${FormatUtils.formatDateId(p.tanggal)} • Rp ${FormatUtils.formatRp(p.total)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(onClick = { previewPair = p to "pesanan" }) { Text("SP") }
                            OutlinedButton(onClick = { previewPair = p to "pemeriksaan" }) { Text("BAP") }
                            OutlinedButton(onClick = { previewPair = p to "bast" }) { Text("BAST") }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                editId = p.id
                                nomorPesanan = p.nomorPesanan
                                tanggal = p.tanggal
                                tanggalBku = p.tanggalBku
                                sumberDana = p.sumberDana
                                metodePembayaran = p.metodePembayaran
                                referensiBku = p.referensiBku
                                kegiatan = p.kegiatan
                                kodeRekening = p.kodeRekening
                                rekanan = p.rekanan
                                alamatRekanan = p.alamatRekanan
                                pimpinanRekanan = p.pimpinanRekanan
                                jabatanRekanan = p.jabatanRekanan
                                nomorPemeriksaan = p.nomorPemeriksaan
                                pemeriksa = p.pemeriksa
                                nomorBast = p.nomorBast
                                penerimaBarang = p.penerimaBarang
                                items.clear()
                                if (p.items.isNotEmpty()) {
                                    p.items.forEach {
                                        items.add(
                                            EditablePengadaanItem(
                                                nama = it.nama,
                                                spesifikasi = it.spesifikasi,
                                                jumlah = it.jumlah.toString(),
                                                satuan = it.satuan,
                                                harga = it.hargaSatuan.toLong().toString()
                                            )
                                        )
                                    }
                                } else {
                                    items.add(EditablePengadaanItem())
                                }
                            }) { Icon(Icons.Default.Edit, contentDescription = "Edit Pengadaan") }
                            IconButton(onClick = { deleteTarget = p }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus Pengadaan", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    previewPair?.let { (p, jenis) ->
        val html = remember(p, jenis, sekolah) {
            DocumentPrintManager.buildPengadaanHtml(context, p, jenis, sekolah)
        }
        val title = when (jenis) {
            "pemeriksaan" -> "BAP - ${p.nomorPesanan}"
            "bast" -> "BAST - ${p.nomorPesanan}"
            else -> "Surat Pesanan - ${p.nomorPesanan}"
        }
        HtmlPreviewPrintDialog(
            title = title,
            jobName = "${p.nomorPesanan}_$jenis",
            htmlContent = html,
            onDismiss = { previewPair = null }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Pengadaan ${target.nomorPesanan}?",
            message = "Transaksi pengadaan ini juga akan hilang dari Buku Kas Umum.",
            onConfirm = { viewModel.deletePengadaan(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}
