package com.example.print

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.BkuKind
import com.example.data.BkuLedgerEntry
import com.example.data.BpuRepository
import com.example.data.BpuTransaction
import com.example.data.KasClosure
import com.example.data.PengadaanBarang
import com.example.data.RabPemeliharaan
import com.example.data.SchoolSettings
import com.example.data.SpkPemeliharaan
import com.example.data.UpahPekerja
import com.example.util.FormatUtils

data class HarianRekapRow(
    val namaPekerja: String,
    val jabatan: String,
    val jumlahHari: Int,
    val tidakHadir: Int,
    val tanggalHadir: List<String>
)

data class BkuDisplayRow(
    val id: String,
    val jenis: String,
    val tanggal: String,
    val ref: String,
    val uraian: String,
    val penerimaan: Double,
    val pengeluaran: Double,
    val saldoBerjalan: Double,
    val saldoBankInfo: Double = 0.0
)

object DocumentPrintManager {
    private var activeWebView: WebView? = null

    private fun fmtRp(value: Double): String = FormatUtils.formatRp(value)

    fun printHtmlDocument(
        context: Context,
        jobName: String,
        htmlContent: String,
        landscape: Boolean = false
    ) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager != null) {
                    val printAdapter = view.createPrintDocumentAdapter(jobName)
                    val mediaSize = if (landscape) {
                        PrintAttributes.MediaSize.ISO_A4.asLandscape()
                    } else {
                        PrintAttributes.MediaSize.ISO_A4
                    }
                    val attrs = PrintAttributes.Builder()
                        .setMediaSize(mediaSize)
                        .setResolution(PrintAttributes.Resolution("pdf", "pdf", 300, 300))
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()
                    printManager.print(jobName, printAdapter, attrs)
                }
                activeWebView = null
            }
        }
        activeWebView = webView
        webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
    }

    private fun kopResmiHtml(context: Context, sekolah: SchoolSettings): String {
        val esc = FormatUtils::escapeHtml
        val logoDataUrl = BpuRepository.getLogoDataUrl(context)
        val logoHtml = if (logoDataUrl != null) {
            """<img src="$logoDataUrl" alt="Logo" style="max-width:76px;max-height:80px;object-fit:contain;" />"""
        } else ""
        return """
            <div style="display:flex;align-items:center;gap:12px;border-bottom:4px double #000;padding-bottom:6px;margin-bottom:14px;">
                <div style="width:82px;text-align:center;">$logoHtml</div>
                <div style="flex:1;text-align:center;line-height:1.2;">
                    <div style="font-size:12pt;">PEMERINTAH KABUPATEN ${esc(sekolah.kabupaten.uppercase())}</div>
                    <div style="font-size:12pt;">DINAS PENDIDIKAN</div>
                    <div style="font-size:14.5pt;font-weight:bold;margin:2px 0;">${esc(sekolah.nama.uppercase())}</div>
                    <div style="font-size:9.5pt;">Alamat: ${esc(sekolah.alamat)}, Kec. ${esc(sekolah.kecamatan)}, Kab. ${esc(sekolah.kabupaten)}</div>
                </div>
            </div>
        """.trimIndent()
    }

    private fun wrapPage(body: String, landscape: Boolean = false): String {
        val orientation = if (landscape) "landscape" else "portrait"
        return """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="utf-8"/>
            <style>
              @page { size: A4 $orientation; margin: 14mm 16mm; }
              body { font-family: "Times New Roman", Times, serif; font-size: 10.5pt; color: #000; line-height: 1.4; margin: 0; }
              .title { text-align: center; text-decoration: underline; font-size: 13pt; font-weight: bold; margin-top: 8px; }
              .subtitle { text-align: center; font-size: 10.5pt; font-weight: bold; margin: 2px 0 14px; }
              table.meta { width: 100%; border-collapse: collapse; margin-bottom: 10px; }
              table.meta td { border: none; padding: 2px 4px; vertical-align: top; }
              table.grid { width: 100%; border-collapse: collapse; margin: 10px 0; font-size: 9.5pt; }
              table.grid th, table.grid td { border: 1px solid #000; padding: 5px 6px; vertical-align: middle; }
              table.grid thead th { background: #f1f5f9; text-align: center; font-weight: bold; }
              .r { text-align: right; } .c { text-align: center; } .j { text-align: justify; }
              .sign { display: flex; justify-content: space-between; gap: 24px; text-align: center; margin-top: 26px; page-break-inside: avoid; }
              .sign > div { flex: 1; }
              .sign-space { height: 60px; }
              .sign-name { font-weight: bold; text-decoration: underline; }
              .box { border: 1.5px solid #000; padding: 12px; }
            </style>
            </head>
            <body>$body</body>
            </html>
        """.trimIndent()
    }

    fun buildBpuHtml(context: Context, b: BpuTransaction, s: SchoolSettings): String {
        val esc = FormatUtils::escapeHtml
        val judul = if (b.jenisTransaksi == "Transfer") "BUKTI NON TUNAI (BNU)" else "BUKTI PENGELUARAN UANG (BPU)"
        val body = """
            ${kopResmiHtml(context, s)}
            <div class="box">
              <div class="title">$judul</div>
              <div class="subtitle">Nomor: ${esc(b.nomor)} &nbsp;|&nbsp; Tanggal: ${esc(FormatUtils.formatDateId(b.tanggal))}</div>
              <table class="meta">
                <tr><td style="width:170px;">Tahun Anggaran</td><td style="width:12px;">:</td><td>${esc(s.tahun)}</td></tr>
                <tr><td>Kode / Nama Sekolah</td><td>:</td><td>${esc(s.kode)} / ${esc(s.nama)}</td></tr>
                <tr><td>Sumber Dana / Uang</td><td>:</td><td>${esc(b.sumberDana)} - ${esc(b.sumberUang)}</td></tr>
                <tr><td>Kegiatan BOS</td><td>:</td><td>[${esc(FormatUtils.formatKodeKegiatanDisplay(b.kodeKegiatan))}] ${esc(b.namaKegiatan)}</td></tr>
                <tr><td>Rekening Belanja</td><td>:</td><td>[${esc(b.kodeRekening)}] ${esc(b.namaRekening)}</td></tr>
                <tr><td>Inventaris (Tgl / No)</td><td>:</td><td>${esc(FormatUtils.formatDateId(b.invTanggal).ifBlank { "-" })} / ${esc(b.invNomor.ifBlank { "-" })}</td></tr>
              </table>
              <table class="grid">
                <tr><td style="width:200px;"><b>Uang Sejumlah (Bruto)</b></td><td class="r"><b>Rp ${fmtRp(b.nominal)}</b></td></tr>
                <tr><td><b>Terbilang</b></td><td><i>${esc(b.terbilang)}</i></td></tr>
                <tr><td><b>Untuk Pembayaran</b></td><td>${esc(b.tujuan)}</td></tr>
                <tr><td><b>Keperluan</b></td><td>${esc(b.keperluan)}</td></tr>
                <tr><td><b>Penerima</b></td><td><b>${esc(b.penerimaNama)}</b> (${esc(b.penerimaAlamat.ifBlank { "-" })}) ${if (b.npwp.isNotBlank()) "NPWP/NIK: ${esc(b.npwp)}" else ""}</td></tr>
              </table>
              <table class="grid">
                <thead><tr><th>DPP / Bruto</th><th>PPN</th><th>PPh 21</th><th>PPh 22</th><th>PPh 23</th><th>Pajak Daerah</th><th>Total Potongan</th><th>Dibayar (Neto)</th></tr></thead>
                <tbody><tr>
                  <td class="r">${fmtRp(b.dpp)}</td>
                  <td class="r">${if (b.ppn > 0) fmtRp(b.ppn) else "-"}</td>
                  <td class="r">${if (b.pph21 > 0) fmtRp(b.pph21) else "-"}</td>
                  <td class="r">${if (b.pph22 > 0) fmtRp(b.pph22) else "-"}</td>
                  <td class="r">${if (b.pph23 > 0) fmtRp(b.pph23) else "-"}</td>
                  <td class="r">${if (b.pajakDaerah > 0) fmtRp(b.pajakDaerah) else "-"}</td>
                  <td class="r"><b>${if (b.totalPotongan > 0) fmtRp(b.totalPotongan) else "-"}</b></td>
                  <td class="r"><b>Rp ${fmtRp(b.totalDibayar)}</b></td>
                </tr></tbody>
              </table>
              <div class="sign">
                <div>Menyetujui,<br><b>Kepala ${esc(s.nama)}</b><div class="sign-space"></div><div class="sign-name">${esc(s.kepsek)}</div><div>NIP. ${esc(s.nipKepsek)}</div></div>
                <div>Lunas Dibayar,<br><b>Bendahara BOS</b><div class="sign-space"></div><div class="sign-name">${esc(s.bendahara)}</div><div>NIP. ${esc(s.nipBendahara)}</div></div>
                <div>Yang Menerima,<br><b>Penerima / Rekanan</b><div class="sign-space"></div><div class="sign-name">${esc(b.penerimaNama)}</div><div>${esc(b.penerimaAlamat)}</div></div>
              </div>
            </div>
        """.trimIndent()
        return wrapPage(body)
    }

    fun buildKuitansiHtml(context: Context, b: BpuTransaction, s: SchoolSettings): String {
        val esc = FormatUtils::escapeHtml
        val lokasi = b.penerimaAlamat.ifBlank { s.kecamatan }
        val body = """
            ${kopResmiHtml(context, s)}
            <div class="box">
              <div class="title">KUITANSI PEMBAYARAN</div>
              <div class="subtitle">Nomor: ${esc(b.nomor)}</div>
              <table class="meta">
                <tr><td style="width:170px;">Sudah Terima Dari</td><td style="width:12px;">:</td><td><b>${esc(b.sumberUang)} (${esc(s.nama)})</b></td></tr>
                <tr><td>Uang Sejumlah</td><td>:</td><td><b>Rp ${fmtRp(b.nominal)}</b></td></tr>
                <tr><td>Terbilang</td><td>:</td><td style="background:#f8fafc;padding:6px;border:1px dashed #64748b;"><i># ${esc(b.terbilang)} #</i></td></tr>
                <tr><td>Untuk Pembayaran</td><td>:</td><td>${esc(b.tujuan)} (${esc(b.keperluan)})</td></tr>
              </table>
              <div class="sign">
                <div>Mengetahui,<br><b>Kepala Sekolah</b><div class="sign-space"></div><div class="sign-name">${esc(s.kepsek)}</div><div>NIP. ${esc(s.nipKepsek)}</div></div>
                <div>Lunas Dibayar,<br><b>Bendahara BOS</b><div class="sign-space"></div><div class="sign-name">${esc(s.bendahara)}</div><div>NIP. ${esc(s.nipBendahara)}</div></div>
                <div>${esc(lokasi)}, ${esc(FormatUtils.formatDateId(b.tanggal))}<br><b>Yang Menerima</b><div class="sign-space"></div><div class="sign-name">${esc(b.penerimaNama)}</div></div>
              </div>
            </div>
        """.trimIndent()
        return wrapPage(body)
    }

    fun buildPengadaanHtml(context: Context, p: PengadaanBarang, jenis: String, s: SchoolSettings): String {
        val esc = FormatUtils::escapeHtml
        val pimpinanPenyedia = p.pimpinanRekanan.ifBlank { p.rekanan }
        val jabatanPenyedia = p.jabatanRekanan.ifBlank { "Direktur" }
        val kota = s.kecamatan.ifBlank { s.kabupaten }

        val content = when (jenis) {
            "pemeriksaan" -> {
                val tgl = p.tanggalPemeriksaan.ifBlank { p.tanggal }
                val rows = p.items.mapIndexed { idx, x ->
                    """<tr><td class="c">${idx + 1}</td><td>${esc(x.nama)} (${esc(x.spesifikasi)})</td><td class="c">${x.jumlah} ${esc(x.satuan)}</td><td class="c">${x.jumlah} ${esc(x.satuan)}</td><td class="c"><b>${x.jumlah}</b></td><td class="c">0</td><td>Baik</td></tr>"""
                }.joinToString("")
                """
                    <div class="title">BERITA ACARA PEMERIKSAAN BARANG</div>
                    <div class="subtitle">Nomor: ${esc(p.nomorPemeriksaan.ifBlank { "................................" })}</div>
                    <p class="j">Pada hari ini <b>${esc(FormatUtils.hariIndo(tgl))}</b> tanggal <b>${esc(FormatUtils.formatTanggalIndo(tgl))}</b>, bertempat di <b>${esc(p.tempatPemeriksaan)}</b>, telah dilakukan pemeriksaan barang berdasarkan Surat Pesanan Nomor <b>${esc(p.nomorPesanan)}</b> dari penyedia <b>${esc(p.rekanan)}</b>:</p>
                    <table class="grid">
                      <thead><tr><th>No</th><th>Nama Barang &amp; Spesifikasi</th><th>Dipesan</th><th>Diterima</th><th>Sesuai</th><th>Tdk Sesuai</th><th>Kondisi</th></tr></thead>
                      <tbody>$rows</tbody>
                    </table>
                    <div style="border:1px solid #000;padding:8px;margin:10px 0;"><b>Kesimpulan Pemeriksaan: <u>${esc(p.hasilPemeriksaan)}</u></b></div>
                    <div class="sign">
                      <div>Perwakilan Penyedia,<br><b>${esc(p.rekanan)}</b><div class="sign-space"></div><div class="sign-name">${esc(pimpinanPenyedia)}</div></div>
                      <div>Pemeriksa Barang,<br><b>${esc(p.jabatanPemeriksa)}</b><div class="sign-space"></div><div class="sign-name">${esc(p.pemeriksa.ifBlank { s.bendahara })}</div><div>NIP. ${esc(p.nipPemeriksa.ifBlank { "-" })}</div></div>
                    </div>
                """.trimIndent()
            }
            "bast" -> {
                val tgl = p.tanggalBast.ifBlank { p.tanggalPemeriksaan.ifBlank { p.tanggal } }
                val penerimaNama = p.penerimaBarang.ifBlank { s.kepsek }
                val nipPenerima = p.nipPenerima.ifBlank { s.nipKepsek }
                val rows = p.items.mapIndexed { idx, x ->
                    """<tr><td class="c">${idx + 1}</td><td>${esc(x.nama)}</td><td>${esc(x.spesifikasi)}</td><td class="c"><b>${x.jumlah}</b></td><td class="c">${esc(x.satuan)}</td><td class="c">Baik dan Lengkap</td></tr>"""
                }.joinToString("")
                """
                    <div class="title">BERITA ACARA SERAH TERIMA BARANG</div>
                    <div class="subtitle">Nomor: ${esc(p.nomorBast.ifBlank { "................................" })}</div>
                    <p class="j">Pada hari ini <b>${esc(FormatUtils.hariIndo(tgl))}</b> tanggal <b>${esc(FormatUtils.formatTanggalIndo(tgl))}</b>, bertempat di <b>${esc(p.tempatBast)}</b>, pihak penyedia <b>${esc(pimpinanPenyedia)}</b> (${esc(jabatanPenyedia)} - PIHAK PERTAMA) menyerahkan kepada <b>${esc(penerimaNama)}</b> (${esc(p.jabatanPenerima)} - PIHAK KEDUA) barang berdasarkan SP Nomor <b>${esc(p.nomorPesanan)}</b>:</p>
                    <table class="grid">
                      <thead><tr><th>No</th><th>Nama Barang</th><th>Spesifikasi</th><th>Jumlah</th><th>Satuan</th><th>Kondisi</th></tr></thead>
                      <tbody>$rows</tbody>
                    </table>
                    <div class="sign">
                      <div><b>PIHAK KEDUA</b><br>Yang Menerima,<div class="sign-space"></div><div class="sign-name">${esc(penerimaNama)}</div><div>NIP. ${esc(nipPenerima)}</div></div>
                      <div><b>PIHAK PERTAMA</b><br>Yang Menyerahkan,<div class="sign-space"></div><div class="sign-name">${esc(pimpinanPenyedia)}</div><div>${esc(jabatanPenyedia)}</div></div>
                    </div>
                """.trimIndent()
            }
            else -> {
                val rows = p.items.mapIndexed { idx, x ->
                    """<tr><td class="c">${idx + 1}</td><td><b>${esc(x.nama)}</b></td><td>${esc(x.spesifikasi)}</td><td class="c">${x.jumlah}</td><td class="c">${esc(x.satuan)}</td><td class="r">Rp ${fmtRp(x.hargaSatuan)}</td><td class="r">Rp ${fmtRp(x.subtotal)}</td></tr>"""
                }.joinToString("")
                """
                    <div class="title">SURAT PESANAN BARANG</div>
                    <div class="subtitle">Nomor: ${esc(p.nomorPesanan)}</div>
                    <table class="meta">
                      <tr><td style="width:160px;">Nama Kegiatan</td><td>: <b>${esc(p.kegiatan)}</b></td></tr>
                      <tr><td>Sumber Dana</td><td>: ${esc(p.sumberDana)}</td></tr>
                      <tr><td>Tanggal Pesanan</td><td>: ${esc(FormatUtils.formatTanggalIndo(p.tanggal))}</td></tr>
                      <tr><td>Kepada Yth. Penyedia</td><td>: <b>${esc(p.rekanan)}</b> (${esc(p.alamatRekanan)})</td></tr>
                    </table>
                    <table class="grid">
                      <thead><tr><th>No</th><th>Nama Barang</th><th>Spesifikasi</th><th>Vol</th><th>Satuan</th><th>Harga Satuan</th><th>Total Harga</th></tr></thead>
                      <tbody>$rows</tbody>
                      <tfoot>
                        <tr><th colspan="6" class="r">JUMLAH TOTAL</th><th class="r">Rp ${fmtRp(p.total)}</th></tr>
                        <tr><td colspan="7"><i>Terbilang: <b>${esc(FormatUtils.terbilang(p.total))}</b></i></td></tr>
                      </tfoot>
                    </table>
                    <p><b>Catatan:</b> ${esc(p.catatan)}</p>
                    <div class="sign">
                      <div>Menyetujui / Penyedia,<br><b>${esc(p.rekanan)}</b><div class="sign-space"></div><div class="sign-name">${esc(pimpinanPenyedia)}</div><div>${esc(jabatanPenyedia)}</div></div>
                      <div>${esc(kota)}, ${esc(FormatUtils.formatTanggalIndo(p.tanggal))}<br><b>Kepala Sekolah</b><div class="sign-space"></div><div class="sign-name">${esc(s.kepsek)}</div><div>NIP. ${esc(s.nipKepsek)}</div></div>
                    </div>
                """.trimIndent()
            }
        }
        return wrapPage(kopResmiHtml(context, s) + content)
    }

    fun buildRabHtml(context: Context, rab: RabPemeliharaan, s: SchoolSettings): String {
        val esc = FormatUtils::escapeHtml
        val rows = rab.items.mapIndexed { i, it ->
            """<tr><td class="c">${i + 1}</td><td>${esc(it.uraian)}</td><td class="c">${it.volume}</td><td class="c">${esc(it.satuan)}</td><td class="r">Rp ${fmtRp(it.hargaSatuan)}</td><td class="r">Rp ${fmtRp(it.jumlah)}</td></tr>"""
        }.joinToString("")
        val body = """
            ${kopResmiHtml(context, s)}
            <div class="title">RENCANA ANGGARAN BIAYA (RAB)</div>
            <div class="subtitle">KEGIATAN PEMELIHARAAN SARANA PRASARANA</div>
            <table class="meta">
              <tr><td style="width:160px;">Nama Kegiatan</td><td>: <b>${esc(rab.namaKegiatan)}</b></td></tr>
              <tr><td>Sumber Dana</td><td>: ${esc(rab.sumberDana)}</td></tr>
              <tr><td>Tanggal</td><td>: ${esc(FormatUtils.formatTanggalIndo(rab.tanggal))}</td></tr>
              <tr><td>Tahun Anggaran</td><td>: ${esc(s.tahun)}</td></tr>
            </table>
            <table class="grid">
              <thead><tr><th>No</th><th>Uraian Bahan / Pekerjaan</th><th>Volume</th><th>Satuan</th><th>Harga Satuan</th><th>Jumlah</th></tr></thead>
              <tbody>$rows</tbody>
              <tfoot>
                <tr><th colspan="5" class="r">Sub Total</th><th class="r">Rp ${fmtRp(rab.subTotal)}</th></tr>
                <tr><th colspan="5" class="r">PPN 11%</th><th class="r">Rp ${fmtRp(rab.ppn)}</th></tr>
                <tr><th colspan="5" class="r">TOTAL RAB</th><th class="r">Rp ${fmtRp(rab.totalRab)}</th></tr>
                <tr><td colspan="6"><i>Terbilang: <b>${esc(FormatUtils.terbilang(rab.totalRab))}</b></i></td></tr>
              </tfoot>
            </table>
            <div class="sign">
              <div>Menyetujui,<br><b>Kepala Sekolah</b><div class="sign-space"></div><div class="sign-name">${esc(s.kepsek)}</div><div>NIP. ${esc(s.nipKepsek)}</div></div>
              <div>${esc(s.kecamatan)}, ${esc(FormatUtils.formatTanggalIndo(rab.tanggal))}<br><b>Bendahara BOS</b><div class="sign-space"></div><div class="sign-name">${esc(s.bendahara)}</div><div>NIP. ${esc(s.nipBendahara)}</div></div>
            </div>
        """.trimIndent()
        return wrapPage(body)
    }

    fun buildSpkHtml(context: Context, spk: SpkPemeliharaan, s: SchoolSettings): String {
        val esc = FormatUtils::escapeHtml
        val tglMulai = FormatUtils.formatTanggalIndo(spk.tanggalMulai)
        val tglSelesai = FormatUtils.formatTanggalIndo(spk.tanggalSelesai)
        val body = """
            ${kopResmiHtml(context, s)}
            <div class="title">SURAT PERINTAH KERJA (SPK)</div>
            <div class="subtitle">Nomor: ${esc(spk.noSpk)}</div>
            <p class="j">Yang bertanda tangan di bawah ini:</p>
            <table class="meta">
              <tr><td style="width:160px;">Nama</td><td>: <b>${esc(s.kepsek)}</b></td></tr>
              <tr><td>NIP</td><td>: ${esc(s.nipKepsek)}</td></tr>
              <tr><td>Jabatan</td><td>: Kepala ${esc(s.nama)} (<b>PIHAK KESATU</b>)</td></tr>
            </table>
            <p class="j">Dengan ini memerintahkan kepada:</p>
            <table class="meta">
              <tr><td style="width:160px;">Nama Penyedia / Pelaksana</td><td>: <b>${esc(spk.namaPenyedia)}</b> (<b>PIHAK KEDUA</b>)</td></tr>
            </table>
            <p class="j">Untuk melaksanakan pekerjaan pemeliharaan sebagai berikut:</p>
            <table class="meta">
              <tr><td style="width:160px;">Nama Kegiatan</td><td>: <b>${esc(spk.namaKegiatan)}</b></td></tr>
              <tr><td>Nilai Pekerjaan</td><td>: <b>Rp ${fmtRp(spk.nilaiPekerjaan)}</b> (<i>${esc(FormatUtils.terbilang(spk.nilaiPekerjaan))}</i>)</td></tr>
              <tr><td>Waktu Pelaksanaan</td><td>: Mulai tanggal <b>${esc(tglMulai)}</b> s.d. <b>${esc(tglSelesai)}</b></td></tr>
            </table>
            <p class="j"><b>Pasal Sanksi &amp; Denda Keterlambatan:</b><br>Apabila PIHAK KEDUA tidak dapat menyelesaikan pekerjaan sesuai batas waktu yang ditetapkan dalam SPK ini, maka PIHAK KEDUA dikenakan denda keterlambatan sebesar <b>1&permil; (satu permil)</b> dari nilai pekerjaan untuk setiap hari keterlambatan.</p>
            <p class="j">Demikian Surat Perintah Kerja ini dibuat untuk dilaksanakan dengan penuh tanggung jawab.</p>
            <div class="sign">
              <div>Menerima &amp; Melaksanakan,<br><b>PIHAK KEDUA (Penyedia)</b><div class="sign-space"></div><div class="sign-name">${esc(spk.namaPenyedia)}</div></div>
              <div>${esc(s.kecamatan)}, ${esc(tglMulai)}<br><b>PIHAK KESATU (Kepala Sekolah)</b><div class="sign-space"></div><div class="sign-name">${esc(s.kepsek)}</div><div>NIP. ${esc(s.nipKepsek)}</div></div>
            </div>
        """.trimIndent()
        return wrapPage(body)
    }

    fun buildHadirHtml(context: Context, spk: SpkPemeliharaan?, noSpk: String, rekap: List<HarianRekapRow>, s: SchoolSettings): String {
        val esc = FormatUtils::escapeHtml
        val rows = rekap.mapIndexed { i, r ->
            val tglText = r.tanggalHadir.joinToString(", ") { FormatUtils.formatDateId(it) }.ifBlank { "-" }
            """<tr><td class="c">${i + 1}</td><td>${esc(r.namaPekerja)}</td><td class="c">${esc(r.jabatan)}</td><td class="c"><b>${r.jumlahHari} Hari</b></td><td>$tglText</td><td style="height:28px;"></td></tr>"""
        }.joinToString("").ifBlank { """<tr><td colspan="6" class="c">Belum ada data kehadiran.</td></tr>""" }

        val body = """
            ${kopResmiHtml(context, s)}
            <div class="title">DAFTAR HADIR PEKERJA</div>
            <div class="subtitle">No. SPK: ${esc(noSpk)}</div>
            <table class="meta">
              <tr><td style="width:160px;">Nama Kegiatan</td><td>: <b>${esc(spk?.namaKegiatan ?: "-")}</b></td></tr>
              <tr><td>Penyedia / Pelaksana</td><td>: ${esc(spk?.namaPenyedia ?: "-")}</td></tr>
            </table>
            <table class="grid">
              <thead><tr><th>No</th><th>Nama Pekerja</th><th>Jabatan</th><th>Total Hadir</th><th>Tanggal Kehadiran</th><th>Paraf</th></tr></thead>
              <tbody>$rows</tbody>
            </table>
            <div class="sign">
              <div>Mengetahui,<br><b>Kepala Sekolah</b><div class="sign-space"></div><div class="sign-name">${esc(s.kepsek)}</div><div>NIP. ${esc(s.nipKepsek)}</div></div>
              <div>${esc(s.kecamatan)}, ${esc(FormatUtils.formatTanggalIndo(FormatUtils.todayIso()))}<br><b>Pelaksana / Mandor</b><div class="sign-space"></div><div class="sign-name">${esc(spk?.namaPenyedia ?: "....................")}</div></div>
            </div>
        """.trimIndent()
        return wrapPage(body)
    }

    fun buildKwitansiUpahHtml(context: Context, spk: SpkPemeliharaan?, noSpk: String, tglBayar: String, rows: List<UpahPekerja>, s: SchoolSettings): String {
        val esc = FormatUtils::escapeHtml
        val grandTotal = rows.sumOf { it.upahDiterima }
        val trs = rows.mapIndexed { i, r ->
            """<tr><td class="c">${i + 1}</td><td>${esc(r.namaPekerja)}</td><td class="c">${esc(r.jabatan)}</td><td class="c">${r.jumlahHari}</td><td class="r">Rp ${fmtRp(r.upahPerHari)}</td><td class="r">Rp ${fmtRp(r.totalUpah)}</td><td class="r">Rp ${fmtRp(r.potongan)}</td><td class="r"><b>Rp ${fmtRp(r.upahDiterima)}</b></td><td style="height:34px;">${i + 1}. ..............</td></tr>"""
        }.joinToString("")
        val body = """
            ${kopResmiHtml(context, s)}
            <div class="title">DAFTAR PENERIMAAN UPAH PEKERJA (KWITANSI UPAH)</div>
            <div class="subtitle">No. SPK: ${esc(noSpk)}</div>
            <table class="meta">
              <tr><td style="width:160px;">Nama Kegiatan</td><td>: <b>${esc(spk?.namaKegiatan ?: "-")}</b></td></tr>
              <tr><td>Tanggal Pembayaran</td><td>: ${esc(FormatUtils.formatTanggalIndo(tglBayar))}</td></tr>
            </table>
            <table class="grid">
              <thead><tr><th>No</th><th>Nama Pekerja</th><th>Jabatan</th><th>Hari</th><th>Upah/Hari</th><th>Total Upah</th><th>Potongan</th><th>Upah Diterima</th><th>Tanda Tangan</th></tr></thead>
              <tbody>$trs</tbody>
              <tfoot>
                <tr><th colspan="7" class="r">TOTAL SEMUA UPAH DIBAYARKAN</th><th class="r">Rp ${fmtRp(grandTotal)}</th><th></th></tr>
                <tr><td colspan="9"><i>Terbilang: <b>${esc(FormatUtils.terbilang(grandTotal))}</b></i></td></tr>
              </tfoot>
            </table>
            <div class="sign">
              <div>Menyetujui,<br><b>Kepala Sekolah</b><div class="sign-space"></div><div class="sign-name">${esc(s.kepsek)}</div><div>NIP. ${esc(s.nipKepsek)}</div></div>
              <div>${esc(s.kecamatan)}, ${esc(FormatUtils.formatTanggalIndo(tglBayar))}<br><b>Bendahara BOS</b><div class="sign-space"></div><div class="sign-name">${esc(s.bendahara)}</div><div>NIP. ${esc(s.nipBendahara)}</div></div>
            </div>
        """.trimIndent()
        return wrapPage(body, landscape = true)
    }

    fun buildBkuOrBktHtml(
        context: Context,
        title: String,
        bulanLabel: String,
        tahun: String,
        rows: List<BkuDisplayRow>,
        totalTerima: Double,
        totalKeluar: Double,
        saldoAkhir: Double,
        s: SchoolSettings,
        includeRefColumn: Boolean
    ): String {
        val esc = FormatUtils::escapeHtml
        val trs = rows.mapIndexed { idx, r ->
            val refCol = if (includeRefColumn) "<td>${esc(r.ref)}</td>" else ""
            """<tr><td class="c">${idx + 1}</td><td>${esc(FormatUtils.formatDateId(r.tanggal))}</td>$refCol<td>${esc(r.uraian)}</td><td class="r">${if (r.penerimaan > 0) fmtRp(r.penerimaan) else "-"}</td><td class="r">${if (r.pengeluaran > 0) fmtRp(r.pengeluaran) else "-"}</td><td class="r"><b>${fmtRp(r.saldoBerjalan)}</b></td></tr>"""
        }.joinToString("").ifBlank { """<tr><td colspan="${if (includeRefColumn) 7 else 6}" class="c">Belum ada transaksi.</td></tr>""" }
        val refHeader = if (includeRefColumn) "<th>Kode / No</th>" else ""
        val colSpan = if (includeRefColumn) 4 else 3
        val body = """
            ${kopResmiHtml(context, s)}
            <div class="title">$title</div>
            <div class="subtitle">BULAN ${esc(bulanLabel)} TAHUN ${esc(tahun)}</div>
            <table class="grid">
              <thead><tr><th>No</th><th>Tanggal</th>$refHeader<th>Uraian Transaksi</th><th>Penerimaan (Rp)</th><th>Pengeluaran (Rp)</th><th>Saldo (Rp)</th></tr></thead>
              <tbody>$trs</tbody>
              <tfoot><tr><th colspan="$colSpan" class="r">TOTAL</th><th class="r">Rp ${fmtRp(totalTerima)}</th><th class="r">Rp ${fmtRp(totalKeluar)}</th><th class="r">Rp ${fmtRp(saldoAkhir)}</th></tr></tfoot>
            </table>
            <div class="sign">
              <div>Mengetahui,<br><b>Kepala Sekolah</b><div class="sign-space"></div><div class="sign-name">${esc(s.kepsek)}</div><div>NIP. ${esc(s.nipKepsek)}</div></div>
              <div>${esc(s.kecamatan)}, ${esc(FormatUtils.formatTanggalIndo(FormatUtils.todayIso()))}<br><b>Bendahara BOS</b><div class="sign-space"></div><div class="sign-name">${esc(s.bendahara)}</div><div>NIP. ${esc(s.nipBendahara)}</div></div>
            </div>
        """.trimIndent()
        return wrapPage(body)
    }

    fun buildFormat3Html(context: Context, c: KasClosure, s: SchoolSettings): String {
        val esc = FormatUtils::escapeHtml
        val tglTutupId = FormatUtils.formatDateId(c.tanggalPemeriksaan)
        val tglLaluId = FormatUtils.formatDateId(c.tanggalSebelumnya)
        val body = """
            ${kopResmiHtml(context, s)}
            <div class="title">REGISTER PENUTUPAN KAS</div>
            <div class="subtitle">BULAN ${esc(FormatUtils.namaBulanUpper(c.bulan))} ${esc(c.tahun)}</div>
            <table class="meta">
              <tr><td style="width:220px;">Tanggal Pemeriksaan Kas</td><td>: ${esc(tglTutupId)}</td></tr>
              <tr><td>Nama Bendahara BOS</td><td>: ${esc(s.bendahara.uppercase())}</td></tr>
              <tr><td>Tanggal Pemeriksaan Yang Lalu</td><td>: ${esc(tglLaluId)}</td></tr>
            </table>
            <table class="grid">
              <thead><tr><th>Uraian Transaksi</th><th>Jumlah (Rp)</th></tr></thead>
              <tbody>
                <tr><td>A. Jumlah Penerimaan s/d tanggal $tglTutupId</td><td class="r">Rp ${fmtRp(c.totalPenerimaan)}</td></tr>
                <tr><td>B. Jumlah Pengeluaran s/d tanggal $tglTutupId</td><td class="r">Rp ${fmtRp(c.totalPengeluaran)}</td></tr>
                <tr><td><b>C. Saldo Buku (A - B)</b></td><td class="r"><b>Rp ${fmtRp(c.saldoBuku)}</b></td></tr>
              </tbody>
            </table>
            <p><b>D. Saldo kas terdiri atas:</b></p>
            <table class="grid">
              <thead><tr><th>Pecahan</th><th>Jumlah</th><th>Subtotal</th></tr></thead>
              <tbody>
                <tr><td colspan="3"><b>1. Uang Kertas</b></td></tr>
                <tr><td>Rp 100.000,00</td><td>${c.lbr100k} lembar</td><td class="r">Rp ${fmtRp(c.lbr100k * 100000.0)},00</td></tr>
                <tr><td>Rp 50.000,00</td><td>${c.lbr50k} lembar</td><td class="r">Rp ${fmtRp(c.lbr50k * 50000.0)},00</td></tr>
                <tr><td>Rp 20.000,00</td><td>${c.lbr20k} lembar</td><td class="r">Rp ${fmtRp(c.lbr20k * 20000.0)},00</td></tr>
                <tr><td>Rp 10.000,00</td><td>${c.lbr10k} lembar</td><td class="r">Rp ${fmtRp(c.lbr10k * 10000.0)},00</td></tr>
                <tr><td>Rp 5.000,00</td><td>${c.lbr5k} lembar</td><td class="r">Rp ${fmtRp(c.lbr5k * 5000.0)},00</td></tr>
                <tr><td>Rp 2.000,00</td><td>${c.lbr2k} lembar</td><td class="r">Rp ${fmtRp(c.lbr2k * 2000.0)},00</td></tr>
                <tr><td>Rp 1.000,00</td><td>${c.lbr1k} lembar</td><td class="r">Rp ${fmtRp(c.lbr1k * 1000.0)},00</td></tr>
                <tr><td colspan="3"><b>2. Uang Logam</b></td></tr>
                <tr><td>Rp 1.000,00</td><td>${c.kpg1k} keping</td><td class="r">Rp ${fmtRp(c.kpg1k * 1000.0)},00</td></tr>
                <tr><td>Rp 500,00</td><td>${c.kpg500} keping</td><td class="r">Rp ${fmtRp(c.kpg500 * 500.0)},00</td></tr>
                <tr><td>Rp 200,00</td><td>${c.kpg200} keping</td><td class="r">Rp ${fmtRp(c.kpg200 * 200.0)},00</td></tr>
                <tr><td>Rp 100,00</td><td>${c.kpg100} keping</td><td class="r">Rp ${fmtRp(c.kpg100 * 100.0)},00</td></tr>
                <tr><td>Rp 50,00</td><td>${c.kpg50} keping</td><td class="r">Rp ${fmtRp(c.kpg50 * 50.0)},00</td></tr>
                <tr><th colspan="2">Jumlah Fisik Tunai</th><th class="r">Rp ${fmtRp(c.totalFisikTunai)},00</th></tr>
                <tr><td colspan="2">3. Kertas berharga / Cek / Saldo Bank / Meterai</td><td class="r">Rp ${fmtRp(c.saldoBank)},00</td></tr>
                <tr><th colspan="2">Saldo Kas Total</th><th class="r">Rp ${fmtRp(c.saldoKasFisik)},00</th></tr>
                <tr><th colspan="2">Selisih (Dibulatkan Keatas)</th><th class="r">${FormatUtils.formatRpWithPrefix(c.selisih)}</th></tr>
                <tr><td colspan="2">Alasan selisih</td><td>${esc(c.alasanSelisih)}</td></tr>
              </tbody>
            </table>
            <div class="sign">
              <div>Kepala Sekolah<br>${esc(s.nama)}<div class="sign-space"></div><div class="sign-name">${esc(s.kepsek)}</div><div>NIP ${esc(s.nipKepsek)}</div></div>
              <div>${esc(c.tempat)}, ${esc(tglTutupId)}<br>Bendahara BOS,<div class="sign-space"></div><div class="sign-name">${esc(s.bendahara)}</div><div>NIP ${esc(s.nipBendahara)}</div></div>
            </div>
        """.trimIndent()
        return wrapPage(body)
    }

    fun buildFormat4Html(context: Context, c: KasClosure, s: SchoolSettings): String {
        val esc = FormatUtils::escapeHtml
        val hari = FormatUtils.hariIndo(c.tanggalPemeriksaan)
        val tglIndo = FormatUtils.formatTanggalIndo(c.tanggalPemeriksaan)
        val tglTutupId = FormatUtils.formatDateId(c.tanggalPemeriksaan)
        val body = """
            ${kopResmiHtml(context, s)}
            <div class="title">BERITA ACARA PENUTUPAN KAS</div>
            <div class="subtitle">BULAN ${esc(FormatUtils.namaBulanUpper(c.bulan))} ${esc(c.tahun)}</div>
            <p class="j">Pada hari ini <b>${esc(hari)}</b> tanggal <b>${esc(tglIndo)}</b> kami yang bertanda tangan di bawah ini:</p>
            <table class="meta">
              <tr><td style="width:110px;">Nama</td><td>: <b>${esc(s.kepsek)}</b></td></tr>
              <tr><td>NIP</td><td>: ${esc(s.nipKepsek)}</td></tr>
              <tr><td>Jabatan</td><td>: Kepala Sekolah</td></tr>
            </table>
            <p class="j">Kami melaksanakan pemeriksaan setempat pada:</p>
            <table class="meta">
              <tr><td style="width:110px;">Nama</td><td>: <b>${esc(s.bendahara)}</b></td></tr>
              <tr><td>NIP</td><td>: ${esc(s.nipBendahara)}</td></tr>
              <tr><td>Jabatan</td><td>: Bendahara BOS</td></tr>
            </table>
            <p class="j">Berdasarkan hasil pemeriksaan kas serta bukti-bukti yang berada dalam pengurusan itu, kami menemui kenyataan sebagai berikut:</p>
            <table class="grid">
              <tr><td>1.a. Uang kertas</td><td class="r">Rp ${fmtRp(c.totalUangKertas)}</td></tr>
              <tr><td>1.b. Uang logam</td><td class="r">Rp ${fmtRp(c.totalUangLogam)}</td></tr>
              <tr><td>1.c. Kertas berharga / cek / saldo bank / meterai</td><td class="r">Rp ${fmtRp(c.saldoBank)}</td></tr>
              <tr><td>1.d. Surat/barang berharga yang diizinkan</td><td class="r">Rp -</td></tr>
              <tr><th>Jumlah</th><th class="r">Rp ${fmtRp(c.saldoKasFisik)}</th></tr>
              <tr><td>2. Saldo uang berdasarkan kas umum, register, dll.</td><td class="r"><b>Rp ${fmtRp(c.saldoBuku)}</b></td></tr>
              <tr><td>Perbedaan positif/negatif antara saldo kas dan saldo buku</td><td class="r"><b>${FormatUtils.formatRpWithPrefix(c.selisih)}</b></td></tr>
              <tr><td>Penjelasan perbedaan positif/negatif</td><td>${esc(c.alasanSelisih)}</td></tr>
            </table>
            <div class="sign">
              <div>Yang diperiksa,<br>Bendahara BOS<div class="sign-space"></div><div class="sign-name">${esc(s.bendahara)}</div><div>NIP ${esc(s.nipBendahara)}</div></div>
              <div>${esc(c.tempat)}, ${esc(tglTutupId)}<br>Yang memeriksa,<br>Kepala Sekolah<div class="sign-space"></div><div class="sign-name">${esc(s.kepsek)}</div><div>NIP ${esc(s.nipKepsek)}</div></div>
            </div>
        """.trimIndent()
        return wrapPage(body)
    }

    fun buildRekapPajakHtml(context: Context, bpuList: List<BpuTransaction>, s: SchoolSettings): String {
        val esc = FormatUtils::escapeHtml
        val valid = bpuList.filter { it.status != "Dibatalkan" }
        val ppn = valid.sumOf { it.ppn }
        val pph21 = valid.sumOf { it.pph21 }
        val pph22 = valid.sumOf { it.pph22 }
        val pph23 = valid.sumOf { it.pph23 }
        val daerah = valid.sumOf { it.pajakDaerah }
        val total = ppn + pph21 + pph22 + pph23 + daerah
        val body = """
            ${kopResmiHtml(context, s)}
            <div class="title">REKAPITULASI PAJAK BPU &amp; BNU</div>
            <div class="subtitle">TAHUN ANGGARAN ${esc(s.tahun)}</div>
            <table class="grid">
              <thead><tr><th>Jenis Pajak</th><th>Jumlah Transaksi Aktif</th><th>Total Akumulasi (Rp)</th></tr></thead>
              <tbody>
                <tr><td>PPN</td><td class="c">${valid.count { it.ppn > 0 }}</td><td class="r">Rp ${fmtRp(ppn)}</td></tr>
                <tr><td>PPh Pasal 21</td><td class="c">${valid.count { it.pph21 > 0 }}</td><td class="r">Rp ${fmtRp(pph21)}</td></tr>
                <tr><td>PPh Pasal 22</td><td class="c">${valid.count { it.pph22 > 0 }}</td><td class="r">Rp ${fmtRp(pph22)}</td></tr>
                <tr><td>PPh Pasal 23</td><td class="c">${valid.count { it.pph23 > 0 }}</td><td class="r">Rp ${fmtRp(pph23)}</td></tr>
                <tr><td>Pajak Daerah (10%)</td><td class="c">${valid.count { it.pajakDaerah > 0 }}</td><td class="r">Rp ${fmtRp(daerah)}</td></tr>
              </tbody>
              <tfoot><tr><th colspan="2" class="r">TOTAL KESELURUHAN PAJAK</th><th class="r">Rp ${fmtRp(total)}</th></tr></tfoot>
            </table>
            <div class="sign">
              <div>Mengetahui,<br><b>Kepala Sekolah</b><div class="sign-space"></div><div class="sign-name">${esc(s.kepsek)}</div><div>NIP ${esc(s.nipKepsek)}</div></div>
              <div>${esc(s.kecamatan)}, ${esc(FormatUtils.formatTanggalIndo(FormatUtils.todayIso()))}<br><b>Bendahara BOS</b><div class="sign-space"></div><div class="sign-name">${esc(s.bendahara)}</div><div>NIP ${esc(s.nipBendahara)}</div></div>
            </div>
        """.trimIndent()
        return wrapPage(body)
    }
}
