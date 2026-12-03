package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val exception: Throwable? = null) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class SchoolSettings(
    @DocumentId val id: String = "default",
    val kode: String = "20302867",
    val npsn: String = "20302867",
    val nama: String = "SD Negeri 1 Samudra Kulon",
    val alamat: String = "Desa Samudra Kulon",
    val kecamatan: String = "Gumelar",
    val kabupaten: String = "Banyumas",
    val tahun: String = "2026",
    val kepsek: String = "KURSIN FAHRUDIN, S.Pd.Jas",
    val nipKepsek: String = "196903052005011010",
    val bendahara: String = "Nursidik Kurniawan, S.Pd.SD",
    val nipBendahara: String = "197909072023211002",
    val appName: String = "BPU SEKOLAH PRO",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "kode" to kode.take(60),
        "npsn" to npsn.take(40),
        "nama" to nama.ifBlank { "Sekolah" }.take(150),
        "alamat" to alamat.take(250),
        "kecamatan" to kecamatan.take(100),
        "kabupaten" to kabupaten.take(100),
        "tahun" to tahun.ifBlank { "2026" }.take(10),
        "kepsek" to kepsek.take(150),
        "nipKepsek" to nipKepsek.take(60),
        "bendahara" to bendahara.take(150),
        "nipBendahara" to nipBendahara.take(60),
        "appName" to appName.ifBlank { "BPU SEKOLAH PRO" }.take(100),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "kode" to kode.take(60),
        "npsn" to npsn.take(40),
        "nama" to nama.ifBlank { "Sekolah" }.take(150),
        "alamat" to alamat.take(250),
        "kecamatan" to kecamatan.take(100),
        "kabupaten" to kabupaten.take(100),
        "tahun" to tahun.ifBlank { "2026" }.take(10),
        "kepsek" to kepsek.take(150),
        "nipKepsek" to nipKepsek.take(60),
        "bendahara" to bendahara.take(150),
        "nipBendahara" to nipBendahara.take(60),
        "appName" to appName.ifBlank { "BPU SEKOLAH PRO" }.take(100),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class BpuTransaction(
    @DocumentId val id: String = "",
    val jenisTransaksi: String = "Tunai",
    val nomor: String = "",
    val tanggal: String = "",
    val tahunAnggaran: String = "2026",
    val kodeSekolah: String = "",
    val namaSekolah: String = "",
    val sumberDana: String = "BOS Reguler",
    val sumberUang: String = "Bendahara BOS Sekolah Dasar",
    val nominal: Double = 0.0,
    val terbilang: String = "",
    val tujuan: String = "",
    val keperluan: String = "",
    val invTanggal: String = "",
    val invNomor: String = "",
    val kodeKegiatan: String = "",
    val namaKegiatan: String = "",
    val kodeRekening: String = "",
    val namaRekening: String = "",
    val penerimaNama: String = "",
    val penerimaAlamat: String = "",
    val npwp: String = "",
    val statusPkp: String = "Non-PKP",
    val jenisBadan: String = "Orang Pribadi",
    val dpp: Double = 0.0,
    val ppn: Double = 0.0,
    val pph21: Double = 0.0,
    val pph22: Double = 0.0,
    val pph23: Double = 0.0,
    val pajakDaerah: Double = 0.0,
    val totalPotongan: Double = 0.0,
    val totalDibayar: Double = 0.0,
    val hasTax: Boolean = false,
    val status: String = "Terbit",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFieldMap(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "jenisTransaksi" to (if (jenisTransaksi == "Transfer") "Transfer" else "Tunai"),
            "nomor" to nomor.take(60),
            "tanggal" to tanggal.take(30),
            "tahunAnggaran" to tahunAnggaran.take(10),
            "kodeSekolah" to kodeSekolah.take(60),
            "namaSekolah" to namaSekolah.take(150),
            "sumberDana" to sumberDana.take(80),
            "sumberUang" to sumberUang.take(150),
            "nominal" to nominal,
            "terbilang" to terbilang.take(500),
            "tujuan" to tujuan.take(500),
            "keperluan" to keperluan.take(700),
            "invTanggal" to invTanggal.take(30),
            "invNomor" to invNomor.take(80),
            "kodeKegiatan" to kodeKegiatan.take(60),
            "namaKegiatan" to namaKegiatan.take(300),
            "kodeRekening" to kodeRekening.take(60),
            "namaRekening" to namaRekening.take(300),
            "penerimaNama" to penerimaNama.take(150),
            "penerimaAlamat" to penerimaAlamat.take(250),
            "npwp" to npwp.take(50),
            "statusPkp" to (if (statusPkp == "PKP") "PKP" else "Non-PKP"),
            "jenisBadan" to (if (jenisBadan == "Badan") "Badan" else "Orang Pribadi"),
            "dpp" to dpp,
            "ppn" to ppn,
            "pph21" to pph21,
            "pph22" to pph22,
            "pph23" to pph23,
            "pajakDaerah" to pajakDaerah,
            "totalPotongan" to totalPotongan,
            "totalDibayar" to totalDibayar,
            "hasTax" to (totalPotongan > 0.0),
            "status" to (if (status == "Dibatalkan") "Dibatalkan" else "Terbit"),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class PengadaanItem(
    val nama: String = "",
    val spesifikasi: String = "-",
    val jumlah: Double = 1.0,
    val satuan: String = "Unit",
    val hargaSatuan: Double = 0.0,
    val subtotal: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "nama" to nama,
        "spesifikasi" to spesifikasi,
        "jumlah" to jumlah,
        "satuan" to satuan,
        "hargaSatuan" to hargaSatuan,
        "subtotal" to subtotal
    )
}

@Keep
@IgnoreExtraProperties
data class PengadaanBarang(
    @DocumentId val id: String = "",
    val nomorPesanan: String = "",
    val tanggal: String = "",
    val tanggalKirim: String = "",
    val sumberDana: String = "BOS",
    val rekanan: String = "",
    val alamatRekanan: String = "",
    val telpRekanan: String = "",
    val pimpinanRekanan: String = "",
    val jabatanRekanan: String = "Direktur",
    val npwp: String = "",
    val referensiBku: String = "",
    val tanggalBku: String = "",
    val metodePembayaran: String = "Tunai",
    val kegiatan: String = "",
    val kodeRekening: String = "",
    val items: List<PengadaanItem> = emptyList(),
    val total: Double = 0.0,
    val nomorPemeriksaan: String = "",
    val tanggalPemeriksaan: String = "",
    val tempatPemeriksaan: String = "Gudang / Ruang Penerimaan Instansi",
    val pemeriksa: String = "",
    val jabatanPemeriksa: String = "Pemeriksa Barang",
    val nipPemeriksa: String = "",
    val hasilPemeriksaan: String = "SESUAI",
    val nomorBast: String = "",
    val tanggalBast: String = "",
    val tempatBast: String = "Kantor Instansi",
    val penerimaBarang: String = "",
    val jabatanPenerima: String = "Pejabat Pembuat Komitmen",
    val nipPenerima: String = "",
    val catatan: String = "Barang wajib dikirim sesuai spesifikasi dan tepat waktu.",
    val status: String = "Aktif",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFieldMap(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "nomorPesanan" to nomorPesanan.take(80),
            "tanggal" to tanggal.take(30),
            "tanggalKirim" to tanggalKirim.take(30),
            "sumberDana" to sumberDana.take(80),
            "rekanan" to rekanan.take(150),
            "alamatRekanan" to alamatRekanan.take(250),
            "telpRekanan" to telpRekanan.take(50),
            "pimpinanRekanan" to pimpinanRekanan.take(150),
            "jabatanRekanan" to jabatanRekanan.take(100),
            "npwp" to npwp.take(50),
            "referensiBku" to referensiBku.take(80),
            "tanggalBku" to tanggalBku.take(30),
            "metodePembayaran" to (if (metodePembayaran == "Transfer") "Transfer" else "Tunai"),
            "kegiatan" to kegiatan.take(300),
            "kodeRekening" to kodeRekening.take(60),
            "items" to items.take(100).map { it.toMap() },
            "total" to total,
            "nomorPemeriksaan" to nomorPemeriksaan.take(80),
            "tanggalPemeriksaan" to tanggalPemeriksaan.take(30),
            "tempatPemeriksaan" to tempatPemeriksaan.take(200),
            "pemeriksa" to pemeriksa.take(150),
            "jabatanPemeriksa" to jabatanPemeriksa.take(100),
            "nipPemeriksa" to nipPemeriksa.take(60),
            "hasilPemeriksaan" to hasilPemeriksaan.take(60),
            "nomorBast" to nomorBast.take(80),
            "tanggalBast" to tanggalBast.take(30),
            "tempatBast" to tempatBast.take(200),
            "penerimaBarang" to penerimaBarang.take(150),
            "jabatanPenerima" to jabatanPenerima.take(100),
            "nipPenerima" to nipPenerima.take(60),
            "catatan" to catatan.take(500),
            "status" to (if (status == "Dibatalkan") "Dibatalkan" else "Aktif"),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class RabItem(
    val uraian: String = "",
    val volume: Double = 1.0,
    val satuan: String = "Unit",
    val hargaSatuan: Double = 0.0,
    val jumlah: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "uraian" to uraian,
        "volume" to volume,
        "satuan" to satuan,
        "hargaSatuan" to hargaSatuan,
        "jumlah" to jumlah
    )
}

@Keep
@IgnoreExtraProperties
data class RabPemeliharaan(
    @DocumentId val id: String = "",
    val idRab: String = "",
    val tanggal: String = "",
    val namaKegiatan: String = "",
    val sumberDana: String = "BOS Reguler",
    val pakaiPpn: Boolean = true,
    val items: List<RabItem> = emptyList(),
    val subTotal: Double = 0.0,
    val ppn: Double = 0.0,
    val totalRab: Double = 0.0,
    val status: String = "Aktif",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFieldMap(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "idRab" to idRab.take(80),
            "tanggal" to tanggal.take(30),
            "namaKegiatan" to namaKegiatan.take(300),
            "sumberDana" to sumberDana.take(80),
            "pakaiPpn" to pakaiPpn,
            "items" to items.take(150).map { it.toMap() },
            "subTotal" to subTotal,
            "ppn" to ppn,
            "totalRab" to totalRab,
            "status" to (if (status in listOf("Aktif", "Selesai", "Dibatalkan")) status else "Aktif"),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class SpkPemeliharaan(
    @DocumentId val id: String = "",
    val noSpk: String = "",
    val idRab: String = "",
    val namaKegiatan: String = "",
    val namaPenyedia: String = "",
    val tanggalMulai: String = "",
    val tanggalSelesai: String = "",
    val nilaiPekerjaan: Double = 0.0,
    val statusPekerjaan: String = "Berjalan",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFieldMap(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "noSpk" to noSpk.take(80),
            "idRab" to idRab.take(80),
            "namaKegiatan" to namaKegiatan.take(300),
            "namaPenyedia" to namaPenyedia.take(150),
            "tanggalMulai" to tanggalMulai.take(30),
            "tanggalSelesai" to tanggalSelesai.take(30),
            "nilaiPekerjaan" to nilaiPekerjaan,
            "statusPekerjaan" to (if (statusPekerjaan in listOf("Berjalan", "Selesai", "Dibatalkan")) statusPekerjaan else "Berjalan"),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class HadirPekerja(
    @DocumentId val id: String = "",
    val noSpk: String = "",
    val tanggalKerja: String = "",
    val namaPekerja: String = "",
    val jabatan: String = "Tukang",
    val jamDatang: String = "07:30",
    val jamPulang: String = "16:00",
    val statusHadir: String = "Hadir",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFieldMap(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "noSpk" to noSpk.take(80),
            "tanggalKerja" to tanggalKerja.take(30),
            "namaPekerja" to namaPekerja.take(120),
            "jabatan" to (if (jabatan in listOf("Tukang", "Kenek", "Mandor")) jabatan else "Tukang"),
            "jamDatang" to jamDatang.take(16),
            "jamPulang" to jamPulang.take(16),
            "statusHadir" to (if (statusHadir == "Tidak Hadir") "Tidak Hadir" else "Hadir"),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class UpahPekerja(
    @DocumentId val id: String = "",
    val noSpk: String = "",
    val namaPekerja: String = "",
    val jabatan: String = "Tukang",
    val jumlahHari: Int = 0,
    val upahPerHari: Double = 0.0,
    val totalUpah: Double = 0.0,
    val potongan: Double = 0.0,
    val upahDiterima: Double = 0.0,
    val tanggalBayar: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFieldMap(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "noSpk" to noSpk.take(80),
            "namaPekerja" to namaPekerja.take(120),
            "jabatan" to jabatan.take(40),
            "jumlahHari" to jumlahHari.coerceIn(0, 366),
            "upahPerHari" to upahPerHari.coerceAtLeast(0.0),
            "totalUpah" to totalUpah.coerceAtLeast(0.0),
            "potongan" to potongan.coerceAtLeast(0.0),
            "upahDiterima" to upahDiterima.coerceAtLeast(0.0),
            "tanggalBayar" to tanggalBayar.take(30),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }
}

object BkuKind {
    const val PENERIMAAN_BOS = "PENERIMAAN_BOS"
    const val TARIK_TUNAI = "TARIK_TUNAI"
    const val SALDO_TUNAI_LALU = "SALDO_TUNAI_LALU"
    const val SALDO_BANK_LALU = "SALDO_BANK_LALU"
    const val SILPA_LALU = "SILPA_LALU"
}

@Keep
@IgnoreExtraProperties
data class BkuLedgerEntry(
    @DocumentId val id: String = "",
    val kind: String = BkuKind.PENERIMAAN_BOS,
    val kode: String = "BOS",
    val tanggal: String = "",
    val bulan: String = "",
    val tahun: String = "",
    val tahunAsal: String = "",
    val jenisSaldo: String = "",
    val uraian: String = "",
    val nominal: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFieldMap(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "kind" to kind,
            "kode" to kode.take(40),
            "tanggal" to tanggal.take(30),
            "bulan" to bulan.take(10),
            "tahun" to tahun.take(10),
            "tahunAsal" to tahunAsal.take(10),
            "jenisSaldo" to jenisSaldo.take(20),
            "uraian" to uraian.take(300),
            "nominal" to nominal,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class KasClosure(
    @DocumentId val id: String = "",
    val format: String = "format3",
    val bulan: String = "08",
    val tahun: String = "2026",
    val tanggalPemeriksaan: String = "",
    val tanggalSebelumnya: String = "",
    val tempat: String = "Gumelar",
    val alasanSelisih: String = "Kesulitan uang kecil",
    val lbr100k: Int = 0,
    val lbr50k: Int = 0,
    val lbr20k: Int = 0,
    val lbr10k: Int = 0,
    val lbr5k: Int = 0,
    val lbr2k: Int = 0,
    val lbr1k: Int = 0,
    val kpg1k: Int = 0,
    val kpg500: Int = 0,
    val kpg200: Int = 0,
    val kpg100: Int = 0,
    val kpg50: Int = 0,
    val saldoBank: Double = 0.0,
    val totalPenerimaan: Double = 0.0,
    val totalPengeluaran: Double = 0.0,
    val saldoBuku: Double = 0.0,
    val saldoKasFisik: Double = 0.0,
    val selisih: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalUangKertas: Double
        get() = lbr100k * 100000.0 + lbr50k * 50000.0 + lbr20k * 20000.0 +
                lbr10k * 10000.0 + lbr5k * 5000.0 + lbr2k * 2000.0 + lbr1k * 1000.0

    val totalUangLogam: Double
        get() = kpg1k * 1000.0 + kpg500 * 500.0 + kpg200 * 200.0 + kpg100 * 100.0 + kpg50 * 50.0

    val totalFisikTunai: Double
        get() = totalUangKertas + totalUangLogam

    fun toFieldMap(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "format" to (if (format == "format4") "format4" else "format3"),
            "bulan" to bulan.padStart(2, '0').take(2),
            "tahun" to tahun.take(4),
            "tanggalPemeriksaan" to tanggalPemeriksaan.take(30),
            "tanggalSebelumnya" to tanggalSebelumnya.take(30),
            "tempat" to tempat.take(100),
            "alasanSelisih" to alasanSelisih.take(300),
            "lbr100k" to lbr100k.coerceAtLeast(0),
            "lbr50k" to lbr50k.coerceAtLeast(0),
            "lbr20k" to lbr20k.coerceAtLeast(0),
            "lbr10k" to lbr10k.coerceAtLeast(0),
            "lbr5k" to lbr5k.coerceAtLeast(0),
            "lbr2k" to lbr2k.coerceAtLeast(0),
            "lbr1k" to lbr1k.coerceAtLeast(0),
            "kpg1k" to kpg1k.coerceAtLeast(0),
            "kpg500" to kpg500.coerceAtLeast(0),
            "kpg200" to kpg200.coerceAtLeast(0),
            "kpg100" to kpg100.coerceAtLeast(0),
            "kpg50" to kpg50.coerceAtLeast(0),
            "saldoBank" to saldoBank.coerceAtLeast(0.0),
            "totalPenerimaan" to totalPenerimaan,
            "totalPengeluaran" to totalPengeluaran,
            "saldoBuku" to saldoBuku,
            "saldoKasFisik" to saldoKasFisik.coerceAtLeast(0.0),
            "selisih" to selisih,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class MasterKegiatan(
    @DocumentId val id: String = "",
    val kode: String = "",
    val program: String = "",
    val subprogram: String = "",
    val uraian: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFieldMap(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "kode" to kode.take(40),
            "program" to program.take(200),
            "subprogram" to subprogram.take(200),
            "uraian" to uraian.take(300),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class MasterRekening(
    @DocumentId val id: String = "",
    val kode: String = "",
    val rincianObjek: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFieldMap(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "kode" to kode.take(60),
            "rincianObjek" to rincianObjek.take(300),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class MasterPenerima(
    @DocumentId val id: String = "",
    val nama: String = "",
    val alamat: String = "",
    val npwp: String = "",
    val statusPkp: String = "Non-PKP",
    val jenisBadan: String = "Orang Pribadi",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFieldMap(isCreate: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "nama" to nama.take(150),
            "alamat" to alamat.take(250),
            "npwp" to npwp.take(50),
            "statusPkp" to (if (statusPkp == "PKP") "PKP" else "Non-PKP"),
            "jenisBadan" to (if (jenisBadan == "Badan") "Badan" else "Orang Pribadi"),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val waktu: String = "",
    val username: String = "",
    val aktivitas: String = "",
    val ket: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "waktu" to waktu.take(40),
        "username" to username.ifBlank { "Bendahara" }.take(100),
        "aktivitas" to aktivitas.ifBlank { "AKSI" }.take(100),
        "ket" to ket.take(500),
        "createdAt" to FieldValue.serverTimestamp()
    )
}
