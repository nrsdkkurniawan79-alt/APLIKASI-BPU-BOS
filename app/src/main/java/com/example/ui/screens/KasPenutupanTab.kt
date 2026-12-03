package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.KasClosure
import com.example.data.UiState
import com.example.print.DocumentPrintManager
import com.example.ui.BpuViewModel
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.HtmlPreviewPrintDialog
import com.example.ui.components.IsoDatePickerField
import com.example.ui.components.SectionCard
import com.example.util.FormatUtils
import kotlin.math.ceil

private data class KasMonthItem(val code: String, val label: String)

private val penutupanMonths = FormatUtils.bulanMap.entries.map { KasMonthItem(it.key, it.value) }

@Composable
fun KasPenutupanTab(viewModel: BpuViewModel) {
    val context = LocalContext.current
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val entriesState by viewModel.bkuEntriesState.collectAsStateWithLifecycle()
    val entries = (entriesState as? UiState.Success)?.data.orEmpty()
    val bpuState by viewModel.bpuState.collectAsStateWithLifecycle()
    val bpuList = (bpuState as? UiState.Success)?.data.orEmpty()
    val closuresState by viewModel.kasClosuresState.collectAsStateWithLifecycle()
    val closures = (closuresState as? UiState.Success)?.data.orEmpty()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var bulan by remember { mutableStateOf(FormatUtils.monthYearFromIso(FormatUtils.todayIso()).first.ifBlank { "08" }) }
    var tahun by remember(sekolah.tahun) { mutableStateOf(sekolah.tahun.ifBlank { "2026" }) }
    var tglPemeriksaan by remember { mutableStateOf(FormatUtils.todayIso()) }
    var tglSebelumnya by remember { mutableStateOf(FormatUtils.todayIso()) }
    var tempat by remember(sekolah.kecamatan) { mutableStateOf(sekolah.kecamatan.ifBlank { "Gumelar" }) }
    var alasanSelisih by remember { mutableStateOf("Kesulitan uang kecil") }

    var lbr100k by remember { mutableStateOf("0") }
    var lbr50k by remember { mutableStateOf("0") }
    var lbr20k by remember { mutableStateOf("0") }
    var lbr10k by remember { mutableStateOf("0") }
    var lbr5k by remember { mutableStateOf("0") }
    var lbr2k by remember { mutableStateOf("0") }
    var lbr1k by remember { mutableStateOf("0") }

    var kpg1k by remember { mutableStateOf("0") }
    var kpg500 by remember { mutableStateOf("0") }
    var kpg200 by remember { mutableStateOf("0") }
    var kpg100 by remember { mutableStateOf("0") }
    var kpg50 by remember { mutableStateOf("0") }
    var saldoBank by remember { mutableStateOf("0") }

    var previewClosure by remember { mutableStateOf<Pair<String, KasClosure>?>(null) }

    LaunchedEffect(bulan, tahun, closures) {
        val existing = closures.find { it.tahun == tahun && it.bulan == bulan && it.format == "format3" }
            ?: closures.find { it.tahun == tahun && it.bulan == bulan }
        if (existing != null) {
            tglPemeriksaan = existing.tanggalPemeriksaan.ifBlank { FormatUtils.todayIso() }
            tglSebelumnya = existing.tanggalSebelumnya.ifBlank { FormatUtils.todayIso() }
            tempat = existing.tempat.ifBlank { sekolah.kecamatan }
            alasanSelisih = existing.alasanSelisih.ifBlank { "Kesulitan uang kecil" }
            lbr100k = existing.lbr100k.toString()
            lbr50k = existing.lbr50k.toString()
            lbr20k = existing.lbr20k.toString()
            lbr10k = existing.lbr10k.toString()
            lbr5k = existing.lbr5k.toString()
            lbr2k = existing.lbr2k.toString()
            lbr1k = existing.lbr1k.toString()
            kpg1k = existing.kpg1k.toString()
            kpg500 = existing.kpg500.toString()
            kpg200 = existing.kpg200.toString()
            kpg100 = existing.kpg100.toString()
            kpg50 = existing.kpg50.toString()
            saldoBank = existing.saldoBank.toLong().toString()
        }
    }

    val summary = remember(bulan, tahun, tglPemeriksaan, entries, bpuList) {
        BpuViewModel.computeRegisterKasSummary(bulan, tahun, tglPemeriksaan, entries, bpuList)
    }

    fun buildModel(format: String): KasClosure {
        val c100 = lbr100k.toIntOrNull() ?: 0
        val c50 = lbr50k.toIntOrNull() ?: 0
        val c20 = lbr20k.toIntOrNull() ?: 0
        val c10 = lbr10k.toIntOrNull() ?: 0
        val c5 = lbr5k.toIntOrNull() ?: 0
        val c2 = lbr2k.toIntOrNull() ?: 0
        val c1 = lbr1k.toIntOrNull() ?: 0
        val m1k = kpg1k.toIntOrNull() ?: 0
        val m500 = kpg500.toIntOrNull() ?: 0
        val m200 = kpg200.toIntOrNull() ?: 0
        val m100 = kpg100.toIntOrNull() ?: 0
        val m50 = kpg50.toIntOrNull() ?: 0
        val bank = saldoBank.toDoubleOrNull() ?: 0.0

        val kertas = c100 * 100000.0 + c50 * 50000.0 + c20 * 20000.0 +
            c10 * 10000.0 + c5 * 5000.0 + c2 * 2000.0 + c1 * 1000.0
        val logam = m1k * 1000.0 + m500 * 500.0 + m200 * 200.0 + m100 * 100.0 + m50 * 50.0
        val kasFisik = kertas + logam + bank
        val selisihRounded = ceil(kasFisik - summary.saldoBuku)

        return KasClosure(
            format = format,
            bulan = bulan,
            tahun = tahun,
            tanggalPemeriksaan = tglPemeriksaan,
            tanggalSebelumnya = tglSebelumnya,
            tempat = tempat.ifBlank { sekolah.kecamatan },
            alasanSelisih = alasanSelisih.ifBlank { "Kesulitan uang kecil" },
            lbr100k = c100,
            lbr50k = c50,
            lbr20k = c20,
            lbr10k = c10,
            lbr5k = c5,
            lbr2k = c2,
            lbr1k = c1,
            kpg1k = m1k,
            kpg500 = m500,
            kpg200 = m200,
            kpg100 = m100,
            kpg50 = m50,
            saldoBank = bank,
            totalPenerimaan = summary.totalPenerimaan,
            totalPengeluaran = summary.totalKeluarSampaiTgl,
            saldoBuku = summary.saldoBuku,
            saldoKasFisik = kasFisik,
            selisih = selisihRounded
        )
    }

    val currentModel = buildModel("format3")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = "Register Penutupan Kas (Format 3 & 4)",
                subtitle = "Rekonsiliasi BKU, uang kertas/logam, saldo bank, dan selisih"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DropdownSelectorField(
                        label = "Bulan Penutupan",
                        selectedText = penutupanMonths.find { it.code == bulan }?.label ?: bulan,
                        items = penutupanMonths,
                        itemLabel = { it.label },
                        onSelect = { bulan = it.code },
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = tahun,
                        onValueChange = { tahun = it.filter(Char::isDigit).take(4) },
                        label = { Text("Tahun") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    IsoDatePickerField(label = "Tgl Pemeriksaan", value = tglPemeriksaan, onValueChange = { tglPemeriksaan = it }, modifier = Modifier.weight(1f))
                    IsoDatePickerField(label = "Tgl Yg Lalu", value = tglSebelumnya, onValueChange = { tglSebelumnya = it }, modifier = Modifier.weight(1f))
                }

                OutlinedTextField(
                    value = tempat,
                    onValueChange = { tempat = it },
                    label = { Text("Tempat Penutupan") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                HorizontalDivider()
                Text("Rekapitulasi Buku (Otomatis)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                SummaryRow("A. Penerimaan BOS + SiLPA", "Rp ${FormatUtils.formatRp(summary.totalPenerimaan)}")
                SummaryRow("B. Pengeluaran BPU s/d Tgl", "Rp ${FormatUtils.formatRp(summary.totalKeluarSampaiTgl)}")
                SummaryRow("C. Saldo Buku (A - B)", "Rp ${FormatUtils.formatRp(summary.saldoBuku)}", bold = true)
            }
        }

        item {
            SectionCard(title = "Hitung Uang Kertas, Logam & Saldo Bank") {
                Text("1. Uang Kertas (Lembar)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DenomField("100.000", lbr100k, { lbr100k = it }, Modifier.weight(1f))
                    DenomField("50.000", lbr50k, { lbr50k = it }, Modifier.weight(1f))
                    DenomField("20.000", lbr20k, { lbr20k = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DenomField("10.000", lbr10k, { lbr10k = it }, Modifier.weight(1f))
                    DenomField("5.000", lbr5k, { lbr5k = it }, Modifier.weight(1f))
                    DenomField("2.000", lbr2k, { lbr2k = it }, Modifier.weight(1f))
                    DenomField("1.000", lbr1k, { lbr1k = it }, Modifier.weight(1f))
                }

                HorizontalDivider()
                Text("2. Uang Logam (Keping)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DenomField("1.000", kpg1k, { kpg1k = it }, Modifier.weight(1f))
                    DenomField("500", kpg500, { kpg500 = it }, Modifier.weight(1f))
                    DenomField("200", kpg200, { kpg200 = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DenomField("100", kpg100, { kpg100 = it }, Modifier.weight(1f))
                    DenomField("50", kpg50, { kpg50 = it }, Modifier.weight(1f))
                }

                OutlinedTextField(
                    value = saldoBank,
                    onValueChange = { saldoBank = it.filter(Char::isDigit) },
                    label = { Text("3. Saldo Bank / Surat Berharga (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("kas_saldo_bank_input"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = alasanSelisih,
                    onValueChange = { alasanSelisih = it },
                    label = { Text("Alasan Selisih") },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                SummaryRow("Uang Kertas", "Rp ${FormatUtils.formatRp(currentModel.totalUangKertas)}")
                SummaryRow("Uang Logam", "Rp ${FormatUtils.formatRp(currentModel.totalUangLogam)}")
                SummaryRow("Total Saldo Kas Fisik + Bank", "Rp ${FormatUtils.formatRp(currentModel.saldoKasFisik)}", bold = true)
                SummaryRow("Selisih (Dibulatkan Keatas)", FormatUtils.formatRpWithPrefix(currentModel.selisih), bold = true)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.saveKasClosure(buildModel("format3")) },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f).testTag("save_f3_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Simpan F3")
                    }
                    Button(
                        onClick = { viewModel.saveKasClosure(buildModel("format4")) },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f).testTag("save_f4_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Simpan F4")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { previewClosure = "format3" to buildModel("format3") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Cetak F3")
                    }
                    OutlinedButton(
                        onClick = { previewClosure = "format4" to buildModel("format4") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Cetak F4")
                    }
                }
            }
        }
    }

    previewClosure?.let { (fmt, closure) ->
        val html = remember(fmt, closure, sekolah) {
            if (fmt == "format4") {
                DocumentPrintManager.buildFormat4Html(context, closure, sekolah)
            } else {
                DocumentPrintManager.buildFormat3Html(context, closure, sekolah)
            }
        }
        HtmlPreviewPrintDialog(
            title = if (fmt == "format4") "Berita Acara Kas (Format 4)" else "Register Kas (Format 3)",
            jobName = "${fmt}_${closure.tahun}_${closure.bulan}",
            htmlContent = html,
            onDismiss = { previewClosure = null }
        )
    }
}

@Composable
private fun DenomField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit)) },
        label = { Text(label, maxLines = 1) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
        singleLine = true
    )
}
