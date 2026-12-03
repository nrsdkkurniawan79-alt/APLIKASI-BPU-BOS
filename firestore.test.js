const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_bendahara";
const BOB_UID = "bob_bendahara";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

const pastTs = () => new Date(Date.now() - 2000);
const futureTs = () => new Date(Date.now() + 60000);

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/bpu`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/school_settings`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/master_kegiatan/keg_1`).set({
      kode: "05.08.04",
      program: "Standar Nasional",
      subprogram: "Sarpras",
      uraian: "Pengadaan",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's documents", async () => {
  const ts = pastTs();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().doc(`users/${ALICE_UID}/bpu/bpu_1`).set({
      jenisTransaksi: "Tunai",
      nomor: "BPU01",
      tanggal: "2026-08-10",
      tahunAnggaran: "2026",
      sumberDana: "BOS Reguler",
      sumberUang: "Bendahara BOS Sekolah Dasar",
      nominal: 500000,
      terbilang: "Lima Ratus Ribu Rupiah",
      tujuan: "Pembelian ATK",
      keperluan: "Membayar Pembelian ATK pada kegiatan Penyediaan ATK",
      penerimaNama: "Toko Sumber Jaya",
      dpp: 500000,
      ppn: 0,
      pph21: 0,
      pph22: 0,
      pph23: 0,
      pajakDaerah: 0,
      totalPotongan: 0,
      totalDibayar: 500000,
      hasTax: false,
      status: "Terbit",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.doc(`users/${ALICE_UID}/bpu/bpu_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/bpu`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/bpu/bpu_1`).update({ status: "Dibatalkan", updatedAt: pastTs() }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/bpu/bpu_1`).delete());
});

test("Owner CRUD & validation across SchoolSettings, BPU, Pengadaan, and Master collections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTs();

  // School settings create + update
  const settingsRef = aliceDb.doc(`users/${ALICE_UID}/school_settings/default`);
  await assertSucceeds(
    settingsRef.set({
      kode: "20302867",
      npsn: "20302867",
      nama: "SD Negeri 1 Samudra Kulon",
      alamat: "Desa Samudra Kulon",
      kecamatan: "Gumelar",
      kabupaten: "Banyumas",
      tahun: "2026",
      kepsek: "KURSIN FAHRUDIN, S.Pd.Jas",
      nipKepsek: "196903052005011010",
      bendahara: "Nursidik Kurniawan, S.Pd.SD",
      nipBendahara: "197909072023211002",
      appName: "BPU SEKOLAH PRO",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(settingsRef.update({ nama: "SDN 1 Samudra Kulon", updatedAt: pastTs() }));

  // Reject createdAt mutation and ghost fields
  await assertFails(settingsRef.update({ createdAt: pastTs(), updatedAt: pastTs() }));
  await assertFails(settingsRef.update({ isAdmin: true, updatedAt: pastTs() }));

  // BPU create, list, update, and invalid-id / @DocumentId id-key rejection
  const bpuRef = aliceDb.doc(`users/${ALICE_UID}/bpu/bpu_01`);
  await assertSucceeds(
    bpuRef.set({
      jenisTransaksi: "Transfer",
      nomor: "BNU01",
      tanggal: "2026-08-12",
      tahunAnggaran: "2026",
      kodeSekolah: "20302867",
      namaSekolah: "SD Negeri 1 Samudra Kulon",
      sumberDana: "BOS Reguler",
      sumberUang: "Bendahara BOS Sekolah Dasar",
      nominal: 1110000,
      terbilang: "Satu Juta Seratus Sepuluh Ribu Rupiah",
      tujuan: "Honor Narasumber",
      keperluan: "Membayar Honor Narasumber",
      kodeKegiatan: "05.01.01",
      namaKegiatan: "Penyediaan ATK",
      kodeRekening: "5.1.02.01.01",
      namaRekening: "Belanja Alat Kantor - ATK",
      penerimaNama: "Kisto",
      penerimaAlamat: "Gumelar",
      npwp: "",
      statusPkp: "Non-PKP",
      jenisBadan: "Orang Pribadi",
      dpp: 1110000,
      ppn: 0,
      pph21: 55500,
      pph22: 0,
      pph23: 0,
      pajakDaerah: 0,
      totalPotongan: 55500,
      totalDibayar: 1054500,
      hasTax: true,
      status: "Terbit",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/bpu`).get());
  await assertSucceeds(bpuRef.update({ status: "Dibatalkan", updatedAt: pastTs() }));

  // Reject future timestamp & @DocumentId 'id' inside map
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/bpu/bpu_bad_ts`).set({
      jenisTransaksi: "Tunai",
      nomor: "BPU02",
      tanggal: "2026-08-13",
      tahunAnggaran: "2026",
      sumberDana: "BOS Reguler",
      sumberUang: "Bendahara",
      nominal: 10000,
      terbilang: "Sepuluh Ribu Rupiah",
      tujuan: "ATK",
      keperluan: "ATK",
      penerimaNama: "Toko",
      dpp: 10000,
      ppn: 0,
      pph21: 0,
      pph22: 0,
      pph23: 0,
      pajakDaerah: 0,
      totalPotongan: 0,
      totalDibayar: 10000,
      hasTax: false,
      status: "Terbit",
      createdAt: futureTs(),
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/master_kegiatan/keg_bad`).set({
      id: "keg_bad",
      kode: "05.08.04",
      program: "P",
      subprogram: "S",
      uraian: "U",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Pengadaan create & list
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/pengadaan/pg_01`).set({
      nomorPesanan: "SP-01/2026",
      tanggal: "2026-08-14",
      sumberDana: "BOS",
      rekanan: "Toko Sumber Jaya",
      tanggalBku: "2026-08-14",
      metodePembayaran: "Tunai",
      kegiatan: "Penyediaan ATK",
      items: [{ nama: "Kertas A4", spesifikasi: "80gr", jumlah: 5, satuan: "Rim", hargaSatuan: 60000, subtotal: 300000 }],
      total: 300000,
      status: "Aktif",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Owner CRUD across Pemeliharaan (RAB, SPK, Hadir, Upah), BKU Entries, Kas Closures, and Audit Log", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTs();

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/rab/rab_01`).set({
      idRab: "RAB-01",
      tanggal: "2026-08-15",
      namaKegiatan: "Pengecatan Ruang Kelas",
      sumberDana: "BOS Reguler",
      pakaiPpn: true,
      items: [{ uraian: "Cat Tembok", volume: 4, satuan: "Pail", hargaSatuan: 250000, jumlah: 1000000 }],
      subTotal: 1000000,
      ppn: 110000,
      totalRab: 1110000,
      status: "Aktif",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/spk/spk_01`).set({
      noSpk: "001/SPK/SDN/2026",
      idRab: "RAB-01",
      namaKegiatan: "Pengecatan Ruang Kelas",
      namaPenyedia: "Bapak Kisto",
      tanggalMulai: "2026-08-15",
      tanggalSelesai: "2026-08-20",
      nilaiPekerjaan: 1110000,
      statusPekerjaan: "Berjalan",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/hadir_pekerja/hdr_01`).set({
      noSpk: "001/SPK/SDN/2026",
      tanggalKerja: "2026-08-15",
      namaPekerja: "Slamet",
      jabatan: "Tukang",
      jamDatang: "07:30",
      jamPulang: "16:00",
      statusHadir: "Hadir",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/upah_pekerja/uph_01`).set({
      noSpk: "001/SPK/SDN/2026",
      namaPekerja: "Slamet",
      jabatan: "Tukang",
      jumlahHari: 5,
      upahPerHari: 130000,
      totalUpah: 650000,
      potongan: 0,
      upahDiterima: 650000,
      tanggalBayar: "2026-08-20",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/bku_entries/entry_01`).set({
      kind: "PENERIMAAN_BOS",
      kode: "BOS",
      tanggal: "2026-01-15",
      bulan: "01",
      tahun: "2026",
      uraian: "Penerimaan Tahap 1 BOS Reguler",
      nominal: 22319900,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/kas_closures/format3_2026-08`).set({
      format: "format3",
      bulan: "08",
      tahun: "2026",
      tanggalPemeriksaan: "2026-08-26",
      tanggalSebelumnya: "2026-03-31",
      tempat: "Gumelar",
      alasanSelisih: "Kesulitan uang kecil",
      lbr100k: 5,
      lbr50k: 2,
      lbr20k: 0,
      lbr10k: 0,
      lbr5k: 0,
      lbr2k: 0,
      lbr1k: 0,
      kpg1k: 0,
      kpg500: 0,
      kpg200: 0,
      kpg100: 0,
      kpg50: 0,
      saldoBank: 1000000,
      totalPenerimaan: 22319900,
      totalPengeluaran: 500000,
      saldoBuku: 21819900,
      saldoKasFisik: 1600000,
      selisih: -20219900,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Audit log append-only (no update)
  const logRef = aliceDb.doc(`users/${ALICE_UID}/audit_logs/log_01`);
  await assertSucceeds(
    logRef.set({
      waktu: "2026-08-15 10:00:00",
      username: "Bendahara",
      aktivitas: "BUAT BPU",
      ket: "Membuat BPU01",
      createdAt: ts,
    })
  );
  await assertFails(logRef.update({ ket: "Tampered" }));
});
