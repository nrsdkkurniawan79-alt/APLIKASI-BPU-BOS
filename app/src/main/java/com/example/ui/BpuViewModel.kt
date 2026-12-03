package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuditLog
import com.example.data.BkuKind
import com.example.data.BkuLedgerEntry
import com.example.data.BpuRepository
import com.example.data.BpuTransaction
import com.example.data.HadirPekerja
import com.example.data.KasClosure
import com.example.data.MasterKegiatan
import com.example.data.MasterPenerima
import com.example.data.MasterRekening
import com.example.data.PengadaanBarang
import com.example.data.RabPemeliharaan
import com.example.data.SchoolSettings
import com.example.data.SpkPemeliharaan
import com.example.data.UiState
import com.example.data.UpahPekerja
import com.example.print.BkuDisplayRow
import com.example.print.HarianRekapRow
import com.example.util.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

data class DashboardStats(
    val totalBpu: Int = 0,
    val totalPengeluaran: Double = 0.0,
    val totalPajak: Double = 0.0,
    val bpuBulanIni: Int = 0,
    val maxTransaksi: Double = 0.0,
    val rataBpu: Double = 0.0,
    val totalNeto: Double = 0.0,
    val netoPersen: Int = 0,
    val pajakPersen: Int = 0
)

data class RegisterKasComputed(
    val totalTerimaBos: Double,
    val totalSilpa: Double,
    val totalPenerimaan: Double,
    val totalKeluarSampaiTgl: Double,
    val totalKeluarBulanIni: Double,
    val saldoBuku: Double
)

class BpuViewModel(
    private val uid: String,
    private val repository: BpuRepository
) : ViewModel() {

    val schoolSettings: StateFlow<SchoolSettings> = repository.observeSchoolSettings(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SchoolSettings())

    val bpuState: StateFlow<UiState<List<BpuTransaction>>> = repository.observeBpuList(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val pengadaanState: StateFlow<UiState<List<PengadaanBarang>>> = repository.observePengadaanList(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val rabState: StateFlow<UiState<List<RabPemeliharaan>>> = repository.observeRabList(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val spkState: StateFlow<UiState<List<SpkPemeliharaan>>> = repository.observeSpkList(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val hadirState: StateFlow<UiState<List<HadirPekerja>>> = repository.observeHadirList(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val upahState: StateFlow<UiState<List<UpahPekerja>>> = repository.observeUpahList(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val bkuEntriesState: StateFlow<UiState<List<BkuLedgerEntry>>> = repository.observeBkuEntries(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val kasClosuresState: StateFlow<UiState<List<KasClosure>>> = repository.observeKasClosures(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val kegiatanState: StateFlow<UiState<List<MasterKegiatan>>> = repository.observeKegiatan(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val rekeningState: StateFlow<UiState<List<MasterRekening>>> = repository.observeRekening(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val penerimaState: StateFlow<UiState<List<MasterPenerima>>> = repository.observePenerima(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> = repository.observeAuditLogs(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _editingBpu = MutableStateFlow<BpuTransaction?>(null)
    val editingBpu: StateFlow<BpuTransaction?> = _editingBpu.asStateFlow()

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun startEditBpu(bpu: BpuTransaction?) {
        _editingBpu.value = bpu
    }

    fun saveSchoolSettings(settings: SchoolSettings) = launchSave("Pengaturan sekolah disimpan.") {
        repository.saveSchoolSettings(settings)
    }

    fun seedDefaultData() = launchSave("Data master contoh berhasil dimuat.") {
        repository.seedDefaultMasterData()
    }

    fun saveBpu(bpu: BpuTransaction, existingId: String?, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveBpu(bpu, existingId)
            _isSaving.value = false
            res.onSuccess {
                _editingBpu.value = null
                _statusMessage.value = "${bpu.nomor} berhasil disimpan."
                onSaved()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Gagal menyimpan BPU."
            }
        }
    }

    fun toggleBpuStatus(bpu: BpuTransaction) {
        val next = if (bpu.status == "Dibatalkan") "Terbit" else "Dibatalkan"
        launchSave("Status ${bpu.nomor} diubah ke $next.") {
            repository.updateBpuStatus(bpu.id, next, bpu.nomor)
        }
    }

    fun deleteBpu(bpu: BpuTransaction) = launchSave("${bpu.nomor} dihapus.") {
        repository.deleteBpu(bpu.id, bpu.nomor)
    }

    fun savePengadaan(item: PengadaanBarang, existingId: String?, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.savePengadaan(item, existingId)
            _isSaving.value = false
            res.onSuccess {
                _statusMessage.value = "Pengadaan ${item.nomorPesanan} disimpan dan terintegrasi BKU."
                onSaved()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Gagal menyimpan pengadaan."
            }
        }
    }

    fun deletePengadaan(item: PengadaanBarang) = launchSave("Pengadaan ${item.nomorPesanan} dihapus.") {
        repository.deletePengadaan(item.id, item.nomorPesanan)
    }

    fun saveRab(rab: RabPemeliharaan, existingId: String?, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveRab(rab, existingId)
            _isSaving.value = false
            res.onSuccess {
                _statusMessage.value = "RAB ${rab.idRab} berhasil disimpan."
                onSaved()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Gagal menyimpan RAB."
            }
        }
    }

    fun deleteRab(rab: RabPemeliharaan) = launchSave("RAB ${rab.idRab} dihapus.") {
        repository.deleteRab(rab.id, rab.idRab)
    }

    fun saveSpk(spk: SpkPemeliharaan, existingId: String?, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveSpk(spk, existingId)
            _isSaving.value = false
            res.onSuccess {
                _statusMessage.value = "SPK ${spk.noSpk} berhasil disimpan."
                onSaved()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Gagal menyimpan SPK."
            }
        }
    }

    fun deleteSpk(spk: SpkPemeliharaan) = launchSave("SPK ${spk.noSpk} dihapus.") {
        repository.deleteSpk(spk.id, spk.noSpk)
    }

    fun saveHadirBatch(noSpk: String, tanggalKerja: String, workers: List<HadirPekerja>, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveHadirBatch(noSpk, tanggalKerja, workers)
            _isSaving.value = false
            res.onSuccess { count ->
                _statusMessage.value = "Daftar hadir ($count pekerja) berhasil disimpan."
                onSaved()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Gagal menyimpan daftar hadir."
            }
        }
    }

    fun saveUpahBatch(noSpk: String, tanggalBayar: String, rows: List<UpahPekerja>, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveUpahBatch(noSpk, tanggalBayar, rows)
            _isSaving.value = false
            res.onSuccess { count ->
                _statusMessage.value = "Daftar upah ($count pekerja) berhasil disimpan."
                onSaved()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Gagal menyimpan daftar upah."
            }
        }
    }

    fun saveBkuEntry(entry: BkuLedgerEntry, existingId: String?, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveBkuEntry(entry, existingId)
            _isSaving.value = false
            res.onSuccess {
                _statusMessage.value = "Transaksi kas ${entry.kode} berhasil disimpan."
                onSaved()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Gagal menyimpan entri kas."
            }
        }
    }

    fun deleteBkuEntry(entry: BkuLedgerEntry) = launchSave("Entri kas ${entry.kode} dihapus.") {
        repository.deleteBkuEntry(entry.id, entry.kode)
    }

    fun saveKasClosure(closure: KasClosure) = launchSave(
        if (closure.format == "format4") "Berita Acara (Format 4) berhasil disimpan."
        else "Register Penutupan Kas (Format 3) berhasil disimpan."
    ) {
        repository.saveKasClosure(closure)
    }

    fun saveKegiatan(item: MasterKegiatan, existingId: String? = null) = launchSave("Data kegiatan disimpan.") {
        repository.saveKegiatan(item, existingId)
    }

    fun deleteKegiatan(item: MasterKegiatan) = launchSave("Kegiatan dihapus.") {
        repository.deleteKegiatan(item.id)
    }

    fun saveRekening(item: MasterRekening, existingId: String? = null) = launchSave("Data rekening disimpan.") {
        repository.saveRekening(item, existingId)
    }

    fun deleteRekening(item: MasterRekening) = launchSave("Rekening dihapus.") {
        repository.deleteRekening(item.id)
    }

    fun savePenerima(item: MasterPenerima, existingId: String? = null) = launchSave("Data rekanan disimpan.") {
        repository.savePenerima(item, existingId)
    }

    fun deletePenerima(item: MasterPenerima) = launchSave("Rekanan dihapus.") {
        repository.deletePenerima(item.id)
    }

    private fun launchSave(successMessage: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = block()
            _isSaving.value = false
            res.onSuccess {
                _statusMessage.value = successMessage
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Operasi gagal."
            }
        }
    }

    companion object {
        fun computeDashboardStats(bpuList: List<BpuTransaction>): DashboardStats {
            val valid = bpuList.filter { it.status != "Dibatalkan" }
            val (currMonth, currYear) = FormatUtils.monthYearFromIso(FormatUtils.todayIso())
            var totalOut = 0.0
            var totalTax = 0.0
            var maxTx = 0.0
            var thisMonth = 0
            valid.forEach { b ->
                totalOut += b.nominal
                totalTax += b.totalPotongan
                if (b.nominal > maxTx) maxTx = b.nominal
                val (m, y) = FormatUtils.monthYearFromIso(b.tanggal)
                if (m == currMonth && y == currYear) thisMonth++
            }
            val neto = (totalOut - totalTax).coerceAtLeast(0.0)
            val rata = if (valid.isNotEmpty()) (totalOut / valid.size).roundToLong().toDouble() else 0.0
            val base = if (totalOut > 0.0) totalOut else 1.0
            val netoPct = ((neto / base) * 100.0).roundToLong().toInt().coerceIn(0, 100)
            val taxPct = ((totalTax / base) * 100.0).roundToLong().toInt().coerceIn(0, 100)
            return DashboardStats(
                totalBpu = valid.size,
                totalPengeluaran = totalOut,
                totalPajak = totalTax,
                bpuBulanIni = thisMonth,
                maxTransaksi = maxTx,
                rataBpu = rata,
                totalNeto = neto,
                netoPersen = netoPct,
                pajakPersen = taxPct
            )
        }

        fun nextBpuNumber(jenisTransaksi: String, existing: List<BpuTransaction>): String {
            val prefix = if (jenisTransaksi == "Transfer") "BNU" else "BPU"
            val count = existing.count { it.nomor.startsWith(prefix, ignoreCase = true) } + 1
            return "$prefix${count.toString().padStart(2, '0')}"
        }

        fun nextSpkNumber(sekolah: SchoolSettings, existing: List<SpkPemeliharaan>): String {
            val count = existing.size + 1
            val kodeSekolah = sekolah.nama.replace(Regex("[^A-Za-z0-9]"), "").uppercase().take(10).ifBlank { "SDN" }
            val tahun = sekolah.tahun.ifBlank { "2026" }
            return "${count.toString().padStart(3, '0')}/SPK/$kodeSekolah/$tahun"
        }

        fun pengadaanSudahAdaDiBpu(p: PengadaanBarang, bpuList: List<BpuTransaction>): Boolean {
            val ref = p.referensiBku.trim().lowercase()
            if (ref.isEmpty()) return false
            return bpuList.any { it.status != "Dibatalkan" && it.nomor.trim().lowercase() == ref }
        }

        fun buildBkuRows(
            bulan: String,
            tahun: String,
            entries: List<BkuLedgerEntry>,
            bpuList: List<BpuTransaction>,
            pengadaanList: List<PengadaanBarang>
        ): Triple<List<BkuDisplayRow>, Pair<Double, Double>, Double> {
            val raw = mutableListOf<BkuDisplayRow>()
            entries.forEach { e ->
                when (e.kind) {
                    BkuKind.SALDO_TUNAI_LALU -> if (FormatUtils.isInPeriod(e.tanggal, bulan, tahun, e.bulan)) {
                        raw += BkuDisplayRow(e.id, "saldo-lalu", e.tanggal, e.kode.ifBlank { "SL" }, "Saldo bulan lalu", e.nominal, 0.0, 0.0)
                    }
                    BkuKind.SALDO_BANK_LALU -> if (FormatUtils.isInPeriod(e.tanggal, bulan, tahun, e.bulan)) {
                        raw += BkuDisplayRow(e.id, "saldo-bank-lalu", e.tanggal, e.kode.ifBlank { "SB" }, "Saldo Bank Bulan Lalu - Informasi saldo awal bank", 0.0, 0.0, 0.0, e.nominal)
                    }
                    BkuKind.PENERIMAAN_BOS -> if (FormatUtils.isInPeriod(e.tanggal, bulan, tahun)) {
                        raw += BkuDisplayRow(e.id, "terima", e.tanggal, "BOS", e.uraian, e.nominal, 0.0, 0.0)
                    }
                    BkuKind.TARIK_TUNAI -> if (FormatUtils.isInPeriod(e.tanggal, bulan, tahun)) {
                        raw += BkuDisplayRow("${e.id}_keluar", "tarik-keluar", e.tanggal, e.kode, "Penarikan tunai (${e.uraian})", 0.0, e.nominal, 0.0)
                        raw += BkuDisplayRow("${e.id}_masuk", "tarik-masuk", e.tanggal, "${e.kode} (Masuk)", "Pergeseran uang di Bank ke Kas Tunai (${e.uraian})", e.nominal, 0.0, 0.0)
                    }
                }
            }
            bpuList.filter { it.status != "Dibatalkan" && FormatUtils.isInPeriod(it.tanggal, bulan, tahun) }
                .forEach { b ->
                    raw += BkuDisplayRow(b.id, "keluar", b.tanggal, b.nomor, "${b.tujuan} (${b.penerimaNama})", 0.0, b.nominal, 0.0)
                }
            pengadaanList.filter {
                it.status != "Dibatalkan" && !pengadaanSudahAdaDiBpu(it, bpuList) &&
                    FormatUtils.isInPeriod(it.tanggalBku.ifBlank { it.tanggal }, bulan, tahun)
            }.forEach { p ->
                val tgl = p.tanggalBku.ifBlank { p.tanggal }
                raw += BkuDisplayRow(p.id, "pengadaan", tgl, p.referensiBku.ifBlank { p.nomorPesanan }, "Pengadaan barang: ${p.kegiatan} (${p.rekanan})", 0.0, p.total, 0.0)
            }
            val sorted = raw.sortedBy { FormatUtils.parseDateToIso(it.tanggal) }
            var saldo = 0.0
            var totTerima = 0.0
            var totKeluar = 0.0
            val withRunning = sorted.map { row ->
                saldo += (row.penerimaan - row.pengeluaran)
                totTerima += row.penerimaan
                totKeluar += row.pengeluaran
                row.copy(saldoBerjalan = saldo)
            }
            return Triple(withRunning, totTerima to totKeluar, saldo)
        }

        fun buildBktRows(
            bulan: String,
            tahun: String,
            entries: List<BkuLedgerEntry>,
            bpuList: List<BpuTransaction>,
            pengadaanList: List<PengadaanBarang>
        ): Triple<List<BkuDisplayRow>, Pair<Double, Double>, Double> {
            val raw = mutableListOf<BkuDisplayRow>()
            entries.forEach { e ->
                when (e.kind) {
                    BkuKind.SALDO_TUNAI_LALU -> if (FormatUtils.isInPeriod(e.tanggal, bulan, tahun, e.bulan)) {
                        raw += BkuDisplayRow(e.id, "saldo-lalu", e.tanggal, e.kode.ifBlank { "SL" }, "[${e.kode.ifBlank { "SL" }}] Saldo Bulan Lalu (${FormatUtils.namaBulanUpper(e.bulan)})", e.nominal, 0.0, 0.0)
                    }
                    BkuKind.TARIK_TUNAI -> if (FormatUtils.isInPeriod(e.tanggal, bulan, tahun)) {
                        raw += BkuDisplayRow(e.id, "tarik-masuk", e.tanggal, e.kode, "[${e.kode}] Pencairan ${e.uraian}", e.nominal, 0.0, 0.0)
                    }
                }
            }
            bpuList.filter { it.status != "Dibatalkan" && it.jenisTransaksi == "Tunai" && FormatUtils.isInPeriod(it.tanggal, bulan, tahun) }
                .forEach { b ->
                    raw += BkuDisplayRow(b.id, "keluar", b.tanggal, b.nomor, "${b.nomor} - ${b.tujuan} (${b.penerimaNama})", 0.0, b.nominal, 0.0)
                }
            pengadaanList.filter {
                it.status != "Dibatalkan" && !pengadaanSudahAdaDiBpu(it, bpuList) &&
                    it.metodePembayaran == "Tunai" && FormatUtils.isInPeriod(it.tanggalBku.ifBlank { it.tanggal }, bulan, tahun)
            }.forEach { p ->
                val tgl = p.tanggalBku.ifBlank { p.tanggal }
                raw += BkuDisplayRow(p.id, "pengadaan", tgl, p.nomorPesanan, "Pengadaan ${p.nomorPesanan} - ${p.rekanan}", 0.0, p.total, 0.0)
            }
            val sorted = raw.sortedBy { FormatUtils.parseDateToIso(it.tanggal) }
            var saldo = 0.0
            var totTerima = 0.0
            var totKeluar = 0.0
            val withRunning = sorted.map { row ->
                saldo += (row.penerimaan - row.pengeluaran)
                totTerima += row.penerimaan
                totKeluar += row.pengeluaran
                row.copy(saldoBerjalan = saldo)
            }
            return Triple(withRunning, totTerima to totKeluar, saldo)
        }

        fun computeRekapHadir(
            noSpk: String,
            startDate: String,
            endDate: String,
            hadirList: List<HadirPekerja>
        ): List<HarianRekapRow> {
            val map = linkedMapOf<String, HarianRekapRow>()
            hadirList.filter { r ->
                r.noSpk == noSpk &&
                    (startDate.isBlank() || r.tanggalKerja >= startDate) &&
                    (endDate.isBlank() || r.tanggalKerja <= endDate)
            }.forEach { r ->
                val key = "${r.namaPekerja.trim().lowercase()}|${r.jabatan.trim().lowercase()}"
                val curr = map[key] ?: HarianRekapRow(r.namaPekerja, r.jabatan, 0, 0, emptyList())
                map[key] = if (r.statusHadir.equals("Hadir", ignoreCase = true)) {
                    curr.copy(
                        jumlahHari = curr.jumlahHari + 1,
                        tanggalHadir = (curr.tanggalHadir + r.tanggalKerja).distinct().sorted()
                    )
                } else {
                    curr.copy(tidakHadir = curr.tidakHadir + 1)
                }
            }
            return map.values.toList()
        }

        fun computeRegisterKasSummary(
            bulan: String,
            tahun: String,
            tglPemeriksaan: String,
            entries: List<BkuLedgerEntry>,
            bpuList: List<BpuTransaction>
        ): RegisterKasComputed {
            val activeMonth = bulan.padStart(2, '0')
            val yearInt = tahun.toIntOrNull() ?: 2026
            val monthInt = activeMonth.toIntOrNull() ?: 8
            val lastDay = FormatUtils.daysInMonth(yearInt, monthInt)
            val bulanMulai = "$tahun-$activeMonth-01"
            val bulanAkhir = "$tahun-$activeMonth-${lastDay.toString().padStart(2, '0')}"
            val tanggalBatas = if (tglPemeriksaan.isNotBlank()) FormatUtils.parseDateToIso(tglPemeriksaan) else bulanAkhir
            val tanggalAkhirPeriode = if (tanggalBatas < bulanAkhir) tanggalBatas else bulanAkhir

            val totBos = entries.filter {
                it.kind == BkuKind.PENERIMAAN_BOS && it.tanggal.isNotBlank() &&
                    FormatUtils.parseDateToIso(it.tanggal) <= tanggalBatas
            }.sumOf { it.nominal }

            val totSilpa = entries.filter {
                it.kind == BkuKind.SILPA_LALU && it.tanggal.isNotBlank() &&
                    FormatUtils.parseDateToIso(it.tanggal) <= tanggalBatas
            }.sumOf { it.nominal }

            var keluarSampai = 0.0
            var keluarBulanIni = 0.0
            bpuList.forEach { b ->
                if (b.status.equals("Dibatalkan", ignoreCase = true) || b.nominal <= 0.0 || b.tanggal.isBlank()) return@forEach
                val iso = FormatUtils.parseDateToIso(b.tanggal)
                val (m, y) = FormatUtils.monthYearFromIso(iso)
                if (y != tahun || iso > tanggalBatas) return@forEach
                keluarSampai += b.nominal
                if (m == activeMonth && iso >= bulanMulai && iso <= tanggalAkhirPeriode) {
                    keluarBulanIni += b.nominal
                }
            }
            val totPenerimaan = totBos + totSilpa
            val saldoBuku = totPenerimaan - keluarSampai
            return RegisterKasComputed(
                totalTerimaBos = totBos,
                totalSilpa = totSilpa,
                totalPenerimaan = totPenerimaan,
                totalKeluarSampaiTgl = keluarSampai,
                totalKeluarBulanIni = keluarBulanIni,
                saldoBuku = saldoBuku
            )
        }
    }
}
