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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.data.BpuTransaction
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
import com.example.util.HybridTaxEngine
import com.example.util.TaxConfigState
import com.example.util.TaxMode

@Composable
fun BuatBpuScreen(
    viewModel: BpuViewModel,
    onSavedNavigateToArchive: () -> Unit
) {
    val context = LocalContext.current
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val bpuState by viewModel.bpuState.collectAsStateWithLifecycle()
    val bpuList = (bpuState as? UiState.Success)?.data.orEmpty()
    val kegiatanList = (viewModel.kegiatanState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val rekeningList = (viewModel.rekeningState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val penerimaList = (viewModel.penerimaState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val editing by viewModel.editingBpu.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var editDocId by remember { mutableStateOf<String?>(null) }
    var jenisTransaksi by remember { mutableStateOf("Tunai") }
    var nomor by remember { mutableStateOf("") }
    var tanggal by remember { mutableStateOf(FormatUtils.todayIso()) }
    var sumberDana by remember { mutableStateOf("BOS Reguler") }
    var sumberUang by remember { mutableStateOf("Bendahara BOS Sekolah Dasar") }
    var nominalText by remember { mutableStateOf("") }
    var tujuan by remember { mutableStateOf("") }
    var keperluan by remember { mutableStateOf("") }
    var invTanggal by remember { mutableStateOf("") }
    var invNomor by remember { mutableStateOf("") }
    var kodeKegiatan by remember { mutableStateOf("") }
    var namaKegiatan by remember { mutableStateOf("") }
    var kodeRekening by remember { mutableStateOf("") }
    var namaRekening by remember { mutableStateOf("") }
    var penerimaNama by remember { mutableStateOf("") }
    var penerimaAlamat by remember { mutableStateOf("") }
    var npwp by remember { mutableStateOf("") }
    var statusPkp by remember { mutableStateOf("Non-PKP") }
    var jenisBadan by remember { mutableStateOf("Orang Pribadi") }

    var taxConfig by remember { mutableStateOf(TaxConfigState()) }
    var previewBpu by remember { mutableStateOf<BpuTransaction?>(null) }
    var previewAsKuitansi by remember { mutableStateOf(false) }

    LaunchedEffect(editing, bpuList.size) {
        val e = editing
        if (e != null) {
            editDocId = e.id
            jenisTransaksi = e.jenisTransaksi
            nomor = e.nomor
            tanggal = e.tanggal.ifBlank { FormatUtils.todayIso() }
            sumberDana = e.sumberDana
            sumberUang = e.sumberUang
            nominalText = e.nominal.toLong().toString()
            tujuan = e.tujuan
            keperluan = e.keperluan
            invTanggal = e.invTanggal
            invNomor = e.invNomor
            kodeKegiatan = e.kodeKegiatan
            namaKegiatan = e.namaKegiatan
            kodeRekening = e.kodeRekening
            namaRekening = e.namaRekening
            penerimaNama = e.penerimaNama
            penerimaAlamat = e.penerimaAlamat
            npwp = e.npwp
            statusPkp = e.statusPkp
            jenisBadan = e.jenisBadan
            taxConfig = TaxConfigState(
                ppnMode = TaxMode.MANUAL, manualPpn = e.ppn,
                pph21Mode = TaxMode.MANUAL, manualPph21 = e.pph21,
                pph22Mode = TaxMode.MANUAL, manualPph22 = e.pph22,
                pph23Mode = TaxMode.MANUAL, manualPph23 = e.pph23,
                pajakDaerahMode = TaxMode.MANUAL, manualPajakDaerah = e.pajakDaerah
            )
        } else if (editDocId == null && nomor.isBlank()) {
            nomor = BpuViewModel.nextBpuNumber(jenisTransaksi, bpuList)
        }
    }

    val nominal = nominalText.toDoubleOrNull() ?: 0.0
    val terbilangText = remember(nominal) { FormatUtils.terbilang(nominal) }
    val taxResult = remember(nominal, sumberDana, statusPkp, tujuan, taxConfig) {
        HybridTaxEngine.calculate(nominal, sumberDana, statusPkp, tujuan, taxConfig)
    }

    fun buildCurrentModel(): BpuTransaction {
        return BpuTransaction(
            id = editDocId.orEmpty(),
            jenisTransaksi = jenisTransaksi,
            nomor = nomor.trim(),
            tanggal = tanggal,
            tahunAnggaran = sekolah.tahun,
            kodeSekolah = sekolah.kode,
            namaSekolah = sekolah.nama,
            sumberDana = sumberDana,
            sumberUang = sumberUang.trim(),
            nominal = nominal,
            terbilang = terbilangText,
            tujuan = tujuan.trim(),
            keperluan = keperluan.ifBlank { "Membayar ${tujuan.trim()} pada kegiatan $namaKegiatan" }.trim(),
            invTanggal = invTanggal,
            invNomor = invNomor.trim(),
            kodeKegiatan = kodeKegiatan,
            namaKegiatan = namaKegiatan.trim(),
            kodeRekening = kodeRekening,
            namaRekening = namaRekening.trim(),
            penerimaNama = penerimaNama.trim(),
            penerimaAlamat = penerimaAlamat.trim(),
            npwp = npwp.trim(),
            statusPkp = statusPkp,
            jenisBadan = jenisBadan,
            dpp = nominal,
            ppn = taxResult.ppn,
            pph21 = taxResult.pph21,
            pph22 = taxResult.pph22,
            pph23 = taxResult.pph23,
            pajakDaerah = taxResult.pajakDaerah,
            totalPotongan = taxResult.totalPotongan,
            totalDibayar = taxResult.totalDibayar,
            hasTax = taxResult.totalPotongan > 0.0,
            status = editing?.status ?: "Terbit"
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = if (editDocId != null) "Edit Transaksi $nomor" else "Buat BPU / BNU Baru",
                subtitle = "Penomoran otomatis dan kalkulasi pajak hibrid (Auto/Manual)"
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Tunai" to "Tunai (BPU)", "Transfer" to "Transfer (BNU)").forEachIndexed { idx, (key, label) ->
                        SegmentedButton(
                            selected = jenisTransaksi == key,
                            onClick = {
                                jenisTransaksi = key
                                if (editDocId == null) {
                                    nomor = BpuViewModel.nextBpuNumber(key, bpuList)
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2)
                        ) { Text(label) }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = nomor,
                        onValueChange = { nomor = it },
                        label = { Text("Nomor Dokumen") },
                        modifier = Modifier.weight(1f).testTag("bpu_nomor_input"),
                        singleLine = true
                    )
                    IsoDatePickerField(
                        label = "Tanggal",
                        value = tanggal,
                        onValueChange = { tanggal = it },
                        modifier = Modifier.weight(1f),
                        testTag = "bpu_tanggal_input"
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DropdownSelectorField(
                        label = "Sumber Dana",
                        selectedText = sumberDana,
                        items = listOf("BOS Reguler", "BOS Kinerja", "APBD / Lainnya"),
                        itemLabel = { it },
                        onSelect = { sumberDana = it },
                        modifier = Modifier.weight(1f),
                        testTag = "bpu_sumber_dana_select"
                    )
                    OutlinedTextField(
                        value = sumberUang,
                        onValueChange = { sumberUang = it },
                        label = { Text("Sumber Uang") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = nominalText,
                    onValueChange = { raw -> nominalText = raw.filter { it.isDigit() } },
                    label = { Text("Nilai Bruto / Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("bpu_nominal_input"),
                    singleLine = true
                )
                Text(
                    text = "Terbilang: $terbilangText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = tujuan,
                    onValueChange = {
                        tujuan = it
                        keperluan = "Membayar $it pada kegiatan $namaKegiatan"
                    },
                    label = { Text("Untuk Pembayaran (Tujuan)") },
                    placeholder = { Text("Contoh: Honor Narasumber / Pembelian ATK / Makan Minum") },
                    modifier = Modifier.fillMaxWidth().testTag("bpu_tujuan_input")
                )

                OutlinedTextField(
                    value = keperluan,
                    onValueChange = { keperluan = it },
                    label = { Text("Berguna Untuk Keperluan") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    IsoDatePickerField(
                        label = "Tgl Inventaris",
                        value = invTanggal,
                        onValueChange = { invTanggal = it },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = invNomor,
                        onValueChange = { invNomor = it },
                        label = { Text("No Inventaris") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }
        }

        item {
            SectionCard(title = "Kegiatan, Rekening & Penerima") {
                if (kegiatanList.isNotEmpty()) {
                    DropdownSelectorField(
                        label = "Pilih Master Kegiatan BOS",
                        selectedText = if (kodeKegiatan.isNotBlank()) "[$kodeKegiatan] $namaKegiatan" else "-- Pilih Kegiatan --",
                        items = kegiatanList,
                        itemLabel = { "[${FormatUtils.formatKodeKegiatanDisplay(it.kode)}] ${it.uraian}" },
                        onSelect = {
                            kodeKegiatan = it.kode
                            namaKegiatan = it.uraian
                            keperluan = "Membayar $tujuan pada kegiatan ${it.uraian}"
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = kodeKegiatan,
                        onValueChange = { kodeKegiatan = it },
                        label = { Text("Kode Kegiatan") },
                        modifier = Modifier.weight(0.4f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = namaKegiatan,
                        onValueChange = { namaKegiatan = it },
                        label = { Text("Nama Kegiatan") },
                        modifier = Modifier.weight(0.6f),
                        singleLine = true
                    )
                }

                if (rekeningList.isNotEmpty()) {
                    DropdownSelectorField(
                        label = "Pilih Master Rekening Belanja",
                        selectedText = if (kodeRekening.isNotBlank()) "[$kodeRekening] $namaRekening" else "-- Pilih Rekening --",
                        items = rekeningList,
                        itemLabel = { "[${it.kode}] ${it.rincianObjek}" },
                        onSelect = {
                            kodeRekening = it.kode
                            namaRekening = it.rincianObjek
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = kodeRekening,
                        onValueChange = { kodeRekening = it },
                        label = { Text("Kode Rekening") },
                        modifier = Modifier.weight(0.4f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = namaRekening,
                        onValueChange = { namaRekening = it },
                        label = { Text("Rincian Objek") },
                        modifier = Modifier.weight(0.6f),
                        singleLine = true
                    )
                }

                if (penerimaList.isNotEmpty()) {
                    DropdownSelectorField(
                        label = "Pilih Rekanan / Penerima (Opsional)",
                        selectedText = penerimaNama.ifBlank { "-- Pilih Rekanan --" },
                        items = penerimaList,
                        itemLabel = { "${it.nama} (${it.statusPkp})" },
                        onSelect = {
                            penerimaNama = it.nama
                            penerimaAlamat = it.alamat
                            npwp = it.npwp
                            statusPkp = it.statusPkp
                            jenisBadan = it.jenisBadan
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = penerimaNama,
                    onValueChange = { penerimaNama = it },
                    label = { Text("Nama Penerima / Rekanan") },
                    modifier = Modifier.fillMaxWidth().testTag("bpu_penerima_input"),
                    singleLine = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = penerimaAlamat,
                        onValueChange = { penerimaAlamat = it },
                        label = { Text("Alamat") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = npwp,
                        onValueChange = { npwp = it },
                        label = { Text("NPWP / NIK") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DropdownSelectorField(
                        label = "Status PKP",
                        selectedText = statusPkp,
                        items = listOf("Non-PKP", "PKP"),
                        itemLabel = { it },
                        onSelect = { statusPkp = it },
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelectorField(
                        label = "Jenis Badan",
                        selectedText = jenisBadan,
                        items = listOf("Orang Pribadi", "Badan"),
                        itemLabel = { it },
                        onSelect = { jenisBadan = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            SectionCard(
                title = "Mesin Pajak Hibrid (Auto / Manual)",
                subtitle = "Aktifkan mode Manual per jenis pajak jika perlu koreksi khusus"
            ) {
                TaxRow(
                    label = "PPN (11/111 jika PKP)",
                    mode = taxConfig.ppnMode,
                    computedValue = taxResult.ppn,
                    onToggleMode = { isManual ->
                        taxConfig = taxConfig.copy(
                            ppnMode = if (isManual) TaxMode.MANUAL else TaxMode.AUTO,
                            manualPpn = taxResult.ppn
                        )
                    },
                    onManualChange = { taxConfig = taxConfig.copy(manualPpn = it) }
                )
                TaxRow(
                    label = "PPh Pasal 21 (5% Honor/Jasa)",
                    mode = taxConfig.pph21Mode,
                    computedValue = taxResult.pph21,
                    onToggleMode = { isManual ->
                        taxConfig = taxConfig.copy(
                            pph21Mode = if (isManual) TaxMode.MANUAL else TaxMode.AUTO,
                            manualPph21 = taxResult.pph21
                        )
                    },
                    onManualChange = { taxConfig = taxConfig.copy(manualPph21 = it) }
                )
                TaxRow(
                    label = "PPh Pasal 22 (1,5% Non-BOS)",
                    mode = taxConfig.pph22Mode,
                    computedValue = taxResult.pph22,
                    onToggleMode = { isManual ->
                        taxConfig = taxConfig.copy(
                            pph22Mode = if (isManual) TaxMode.MANUAL else TaxMode.AUTO,
                            manualPph22 = taxResult.pph22
                        )
                    },
                    onManualChange = { taxConfig = taxConfig.copy(manualPph22 = it) }
                )
                TaxRow(
                    label = "PPh Pasal 23 (2% Sewa/Maint.)",
                    mode = taxConfig.pph23Mode,
                    computedValue = taxResult.pph23,
                    onToggleMode = { isManual ->
                        taxConfig = taxConfig.copy(
                            pph23Mode = if (isManual) TaxMode.MANUAL else TaxMode.AUTO,
                            manualPph23 = taxResult.pph23
                        )
                    },
                    onManualChange = { taxConfig = taxConfig.copy(manualPph23 = it) }
                )
                TaxRow(
                    label = "Pajak Daerah (10% Konsumsi)",
                    mode = taxConfig.pajakDaerahMode,
                    computedValue = taxResult.pajakDaerah,
                    onToggleMode = { isManual ->
                        taxConfig = taxConfig.copy(
                            pajakDaerahMode = if (isManual) TaxMode.MANUAL else TaxMode.AUTO,
                            manualPajakDaerah = taxResult.pajakDaerah
                        )
                    },
                    onManualChange = { taxConfig = taxConfig.copy(manualPajakDaerah = it) }
                )

                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Jumlah Kotor (Bruto)", style = MaterialTheme.typography.bodyMedium)
                    Text("Rp ${FormatUtils.formatRp(nominal)}", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Potongan Pajak", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Rp ${FormatUtils.formatRp(taxResult.totalPotongan)}",
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Jumlah Dibayar (Neto)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Rp ${FormatUtils.formatRp(taxResult.totalDibayar)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { previewBpu = buildCurrentModel() },
                        modifier = Modifier.weight(1f).testTag("bpu_preview_button")
                    ) {
                        Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Preview")
                    }
                    Button(
                        onClick = {
                            val model = buildCurrentModel()
                            viewModel.saveBpu(model, editDocId) {
                                editDocId = null
                                onSavedNavigateToArchive()
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f).testTag("bpu_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSaving) "Menyimpan..." else "Simpan BPU")
                    }
                }
                if (editDocId != null) {
                    OutlinedButton(
                        onClick = {
                            viewModel.startEditBpu(null)
                            editDocId = null
                            nomor = BpuViewModel.nextBpuNumber(jenisTransaksi, bpuList)
                            nominalText = ""
                            tujuan = ""
                            keperluan = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Batal Edit / Buat Baru") }
                }
            }
        }
    }

    previewBpu?.let { data ->
        val html = remember(data, previewAsKuitansi, sekolah) {
            if (previewAsKuitansi) DocumentPrintManager.buildKuitansiHtml(context, data, sekolah)
            else DocumentPrintManager.buildBpuHtml(context, data, sekolah)
        }
        HtmlPreviewPrintDialog(
            title = if (previewAsKuitansi) "Kuitansi - ${data.nomor}" else "${data.nomor} (${data.jenisTransaksi})",
            jobName = "${data.nomor}_${if (previewAsKuitansi) "Kuitansi" else "BPU"}",
            htmlContent = html,
            secondaryToggleLabel = if (previewAsKuitansi) "Lihat BPU/BNU" else "Lihat Kuitansi",
            onSecondaryToggle = { previewAsKuitansi = !previewAsKuitansi },
            onDismiss = { previewBpu = null }
        )
    }
}

@Composable
private fun TaxRow(
    label: String,
    mode: TaxMode,
    computedValue: Double,
    onToggleMode: (Boolean) -> Unit,
    onManualChange: (Double) -> Unit
) {
    var manualStr by remember(mode, computedValue) {
        mutableStateOf(if (computedValue > 0) computedValue.toLong().toString() else "0")
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                text = if (mode == TaxMode.MANUAL) "Manual" else "Auto",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(6.dp))
            Switch(
                checked = mode == TaxMode.MANUAL,
                onCheckedChange = onToggleMode
            )
        }
        if (mode == TaxMode.MANUAL) {
            OutlinedTextField(
                value = manualStr,
                onValueChange = { raw ->
                    manualStr = raw.filter { it.isDigit() }
                    onManualChange(manualStr.toDoubleOrNull() ?: 0.0)
                },
                label = { Text("Nominal Pajak (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        } else {
            Text(
                text = "Rp ${FormatUtils.formatRp(computedValue)}",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun DataBpuScreen(
    viewModel: BpuViewModel,
    onEditBpu: (BpuTransaction) -> Unit
) {
    val context = LocalContext.current
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val bpuState by viewModel.bpuState.collectAsStateWithLifecycle()
    val allItems = (bpuState as? UiState.Success)?.data.orEmpty()

    var searchQuery by remember { mutableStateOf("") }
    var taxFilter by remember { mutableStateOf("Semua") }
    var previewTarget by remember { mutableStateOf<BpuTransaction?>(null) }
    var previewKuitansi by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<BpuTransaction?>(null) }

    val filtered = remember(allItems, searchQuery, taxFilter) {
        val kw = searchQuery.trim().lowercase()
        allItems.filter { b ->
            val matchSearch = kw.isEmpty() ||
                b.nomor.lowercase().contains(kw) ||
                b.penerimaNama.lowercase().contains(kw) ||
                b.tujuan.lowercase().contains(kw)
            val matchTax = when (taxFilter) {
                "Ada Pajak" -> b.totalPotongan > 0.0
                "Tanpa Pajak" -> b.totalPotongan <= 0.0
                else -> true
            }
            matchSearch && matchTax
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text("Cari nomor, penerima, atau uraian...") },
                modifier = Modifier.fillMaxWidth().testTag("bpu_archive_search"),
                singleLine = true
            )
            Spacer(Modifier.size(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Semua", "Ada Pajak", "Tanpa Pajak").forEach { option ->
                    FilterChip(
                        selected = taxFilter == option,
                        onClick = { taxFilter = option },
                        label = { Text(option) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                SectionCard(title = "Arsip BPU & BNU") {
                    Text(
                        text = if (bpuState is UiState.Loading) "Memuat data BPU..." else "Belum ada data BPU/BNU yang sesuai.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { bpu ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = bpu.nomor,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                StatusBadge(
                                    text = if (bpu.jenisTransaksi == "Transfer") "BNU" else "BPU",
                                    positive = bpu.jenisTransaksi != "Transfer"
                                )
                            }
                            StatusBadge(text = bpu.status, positive = bpu.status != "Dibatalkan")
                        }
                        Text(bpu.tujuan, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${bpu.penerimaNama} • ${FormatUtils.formatDateId(bpu.tanggal)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "Bruto: Rp ${FormatUtils.formatRp(bpu.nominal)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pajak: Rp ${FormatUtils.formatRp(bpu.totalPotongan)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                color = if (bpu.totalPotongan > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(onClick = {
                                previewKuitansi = false
                                previewTarget = bpu
                            }) {
                                Icon(Icons.Default.Preview, contentDescription = "Preview BPU/Kuitansi")
                            }
                            IconButton(onClick = { onEditBpu(bpu) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit BPU")
                            }
                            IconButton(onClick = { viewModel.toggleBpuStatus(bpu) }) {
                                Icon(
                                    imageVector = if (bpu.status == "Dibatalkan") Icons.Default.CheckCircle else Icons.Default.Block,
                                    contentDescription = "Ubah Status"
                                )
                            }
                            IconButton(onClick = { deleteTarget = bpu }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus BPU", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    previewTarget?.let { data ->
        val html = remember(data, previewKuitansi, sekolah) {
            if (previewKuitansi) DocumentPrintManager.buildKuitansiHtml(context, data, sekolah)
            else DocumentPrintManager.buildBpuHtml(context, data, sekolah)
        }
        HtmlPreviewPrintDialog(
            title = if (previewKuitansi) "Kuitansi - ${data.nomor}" else "Dokumen ${data.nomor}",
            jobName = "${data.nomor}_${if (previewKuitansi) "Kuitansi" else "BPU"}",
            htmlContent = html,
            secondaryToggleLabel = if (previewKuitansi) "Format 1 (BPU)" else "Format 2 (Kuitansi)",
            onSecondaryToggle = { previewKuitansi = !previewKuitansi },
            onDismiss = { previewTarget = null }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus ${target.nomor}?",
            message = "Transaksi ${target.nomor} (${target.penerimaNama}) akan dihapus permanen.",
            onConfirm = { viewModel.deleteBpu(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}
