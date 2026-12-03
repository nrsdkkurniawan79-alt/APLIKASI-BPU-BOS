package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.R
import com.example.util.FormatUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class BpuRepository(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)),
        FirebaseAuth.getInstance()
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Sesi pengguna belum aktif. Silakan masuk terlebih dahulu.")

    private fun userRoot(uid: String) = firestore.collection("users").document(uid)

    private inline fun <reified T> observeCollection(
        uid: String,
        collectionName: String,
        orderByField: String? = "createdAt",
        descending: Boolean = true
    ): Flow<UiState<List<T>>> = callbackFlow<UiState<List<T>>> {
        val baseRef = userRoot(uid).collection(collectionName)
        val query: Query = if (orderByField != null) {
            baseRef.orderBy(orderByField, if (descending) Query.Direction.DESCENDING else Query.Direction.ASCENDING)
        } else {
            baseRef
        }
        val path = "users/$uid/$collectionName"
        val registration = query.addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
            if (error != null) {
                FirestoreErrorHandler.logFirestoreError(error, OperationType.LIST, path)
                trySend(UiState.Error(error.localizedMessage ?: "Gagal memuat data", error))
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val items = snapshot.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }
                trySend(UiState.Success(items))
            }
        }
        awaitClose { registration.remove() }
    }.catch { error ->
        val firestoreEx = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreEx != null) {
            FirestoreErrorHandler.logFirestoreError(firestoreEx, OperationType.LIST, "users/$uid/$collectionName")
            emit(UiState.Error(firestoreEx.localizedMessage ?: "Akses Firestore ditolak", firestoreEx))
        } else if (error is CancellationException) {
            throw error
        } else {
            emit(UiState.Error(error.localizedMessage ?: "Terjadi kesalahan", error))
        }
    }

    fun observeSchoolSettings(uid: String): Flow<SchoolSettings> = callbackFlow {
        val path = "users/$uid/school_settings/default"
        val docRef = userRoot(uid).collection("school_settings").document("default")
        val registration = docRef.addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
            if (error != null) {
                FirestoreErrorHandler.logFirestoreError(error, OperationType.GET, path)
                return@addSnapshotListener
            }
            val model = if (snapshot != null && snapshot.exists()) {
                runCatching {
                    snapshot.toObject(SchoolSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrNull() ?: SchoolSettings()
            } else {
                SchoolSettings()
            }
            trySend(model)
        }
        awaitClose { registration.remove() }
    }.catch { error ->
        if (error is CancellationException) throw error
        FirestoreErrorHandler.logFirestoreError(error, OperationType.GET, "users/$uid/school_settings/default")
    }

    fun observeBpuList(uid: String): Flow<UiState<List<BpuTransaction>>> =
        observeCollection(uid, "bpu", "tanggal", descending = true)

    fun observePengadaanList(uid: String): Flow<UiState<List<PengadaanBarang>>> =
        observeCollection(uid, "pengadaan", "tanggal", descending = true)

    fun observeRabList(uid: String): Flow<UiState<List<RabPemeliharaan>>> =
        observeCollection(uid, "rab", "createdAt", descending = true)

    fun observeSpkList(uid: String): Flow<UiState<List<SpkPemeliharaan>>> =
        observeCollection(uid, "spk", "createdAt", descending = true)

    fun observeHadirList(uid: String): Flow<UiState<List<HadirPekerja>>> =
        observeCollection(uid, "hadir_pekerja", "tanggalKerja", descending = true)

    fun observeUpahList(uid: String): Flow<UiState<List<UpahPekerja>>> =
        observeCollection(uid, "upah_pekerja", "tanggalBayar", descending = true)

    fun observeBkuEntries(uid: String): Flow<UiState<List<BkuLedgerEntry>>> =
        observeCollection(uid, "bku_entries", "tanggal", descending = false)

    fun observeKasClosures(uid: String): Flow<UiState<List<KasClosure>>> =
        observeCollection(uid, "kas_closures", "updatedAt", descending = true)

    fun observeKegiatan(uid: String): Flow<UiState<List<MasterKegiatan>>> =
        observeCollection(uid, "master_kegiatan", "kode", descending = false)

    fun observeRekening(uid: String): Flow<UiState<List<MasterRekening>>> =
        observeCollection(uid, "master_rekening", "kode", descending = false)

    fun observePenerima(uid: String): Flow<UiState<List<MasterPenerima>>> =
        observeCollection(uid, "master_penerima", "nama", descending = false)

    fun observeAuditLogs(uid: String): Flow<UiState<List<AuditLog>>> =
        observeCollection<AuditLog>(uid, "audit_logs", "createdAt", descending = true)
            .map { state ->
                if (state is UiState.Success) UiState.Success(state.data.take(200)) else state
            }

    suspend fun saveSchoolSettings(settings: SchoolSettings): Result<Unit> {
        val path = "users/${auth.currentUser?.uid}/school_settings/default"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("school_settings").document("default")
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(settings.toUpdateMap()).await()
            } else {
                docRef.set(settings.toCreateMap()).await()
            }
            addAuditLogInternal(uid, "UPDATE SEKOLAH", "Memperbarui profil ${settings.nama} (${settings.tahun})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBpu(bpu: BpuTransaction, existingId: String? = null): Result<String> {
        val uidPreview = auth.currentUser?.uid
        val docId = existingId?.takeIf { it.isNotBlank() } ?: FormatUtils.generateSafeDocId("bpu")
        val path = "users/$uidPreview/bpu/$docId"
        return try {
            val uid = requireUserId()
            if (bpu.nominal <= 0.0) return Result.failure(IllegalArgumentException("Nominal harus lebih dari 0"))
            if (bpu.tujuan.isBlank()) return Result.failure(IllegalArgumentException("Tujuan pengeluaran wajib diisi"))
            if (bpu.penerimaNama.isBlank()) return Result.failure(IllegalArgumentException("Nama penerima wajib diisi"))
            val docRef = userRoot(uid).collection("bpu").document(docId)
            val isCreate = existingId.isNullOrBlank()
            if (isCreate) {
                docRef.set(bpu.toFieldMap(isCreate = true)).await()
                addAuditLogInternal(uid, "BUAT BPU/BNU", "Membuat ${bpu.jenisTransaksi} ${bpu.nomor} (Rp ${FormatUtils.formatRp(bpu.nominal)})")
            } else {
                docRef.update(bpu.toFieldMap(isCreate = false)).await()
                addAuditLogInternal(uid, "EDIT BPU/BNU", "Memperbarui ${bpu.jenisTransaksi} ${bpu.nomor}")
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBpuStatus(docId: String, newStatus: String, nomor: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid}/bpu/$docId"
        return try {
            val uid = requireUserId()
            val safeStatus = if (newStatus == "Dibatalkan") "Dibatalkan" else "Terbit"
            userRoot(uid).collection("bpu").document(docId)
                .update(mapOf("status" to safeStatus, "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()))
                .await()
            addAuditLogInternal(uid, "STATUS BPU", "$nomor diubah ke $safeStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBpu(docId: String, nomor: String): Result<Unit> =
        deleteDoc("bpu", docId, "HAPUS BPU", "Menghapus $nomor")

    suspend fun savePengadaan(item: PengadaanBarang, existingId: String? = null): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: FormatUtils.generateSafeDocId("pg")
        val path = "users/${auth.currentUser?.uid}/pengadaan/$docId"
        return try {
            val uid = requireUserId()
            if (item.nomorPesanan.isBlank() || item.rekanan.isBlank() || item.kegiatan.isBlank() || item.items.isEmpty() || item.total <= 0.0) {
                return Result.failure(IllegalArgumentException("Lengkapi nomor pesanan, penyedia, kegiatan, dan minimal 1 rincian barang."))
            }
            val docRef = userRoot(uid).collection("pengadaan").document(docId)
            val isCreate = existingId.isNullOrBlank()
            if (isCreate) {
                docRef.set(item.toFieldMap(isCreate = true)).await()
                addAuditLogInternal(uid, "TAMBAH PENGADAAN", "${item.nomorPesanan} - ${item.rekanan} (Rp ${FormatUtils.formatRp(item.total)})")
            } else {
                docRef.update(item.toFieldMap(isCreate = false)).await()
                addAuditLogInternal(uid, "EDIT PENGADAAN", "${item.nomorPesanan} - ${item.rekanan}")
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePengadaan(docId: String, nomorPesanan: String): Result<Unit> =
        deleteDoc("pengadaan", docId, "HAPUS PENGADAAN", "Menghapus pengadaan $nomorPesanan")

    suspend fun saveRab(rab: RabPemeliharaan, existingId: String? = null): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: FormatUtils.generateSafeDocId("rab")
        val path = "users/${auth.currentUser?.uid}/rab/$docId"
        return try {
            val uid = requireUserId()
            if (rab.namaKegiatan.isBlank() || rab.items.isEmpty()) {
                return Result.failure(IllegalArgumentException("Isi nama kegiatan dan minimal satu rincian bahan/pekerjaan."))
            }
            val docRef = userRoot(uid).collection("rab").document(docId)
            val isCreate = existingId.isNullOrBlank()
            if (isCreate) {
                docRef.set(rab.toFieldMap(isCreate = true)).await()
                addAuditLogInternal(uid, "SIMPAN RAB", "${rab.idRab} - ${rab.namaKegiatan} (Rp ${FormatUtils.formatRp(rab.totalRab)})")
            } else {
                docRef.update(rab.toFieldMap(isCreate = false)).await()
                addAuditLogInternal(uid, "EDIT RAB", "${rab.idRab} - ${rab.namaKegiatan}")
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRab(docId: String, idRab: String): Result<Unit> =
        deleteDoc("rab", docId, "HAPUS RAB", "Menghapus RAB $idRab")

    suspend fun saveSpk(spk: SpkPemeliharaan, existingId: String? = null): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: FormatUtils.generateSafeDocId("spk")
        val path = "users/${auth.currentUser?.uid}/spk/$docId"
        return try {
            val uid = requireUserId()
            if (spk.noSpk.isBlank() || spk.namaKegiatan.isBlank() || spk.namaPenyedia.isBlank()) {
                return Result.failure(IllegalArgumentException("Lengkapi Nomor SPK, Nama Kegiatan, dan Nama Penyedia."))
            }
            val docRef = userRoot(uid).collection("spk").document(docId)
            val isCreate = existingId.isNullOrBlank()
            if (isCreate) {
                docRef.set(spk.toFieldMap(isCreate = true)).await()
                addAuditLogInternal(uid, "SIMPAN SPK", "${spk.noSpk} - ${spk.namaPenyedia}")
            } else {
                docRef.update(spk.toFieldMap(isCreate = false)).await()
                addAuditLogInternal(uid, "EDIT SPK", "${spk.noSpk} - ${spk.namaPenyedia}")
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSpk(docId: String, noSpk: String): Result<Unit> =
        deleteDoc("spk", docId, "HAPUS SPK", "Menghapus SPK $noSpk")

    suspend fun saveHadirBatch(noSpk: String, tanggalKerja: String, workers: List<HadirPekerja>): Result<Int> {
        val path = "users/${auth.currentUser?.uid}/hadir_pekerja"
        return try {
            val uid = requireUserId()
            if (noSpk.isBlank() || tanggalKerja.isBlank() || workers.isEmpty()) {
                return Result.failure(IllegalArgumentException("Pilih SPK, tanggal kerja, dan minimal satu pekerja."))
            }
            // Deduplicate existing entries for the same (noSpk, tanggalKerja, namaPekerja)
            val existing = userRoot(uid).collection("hadir_pekerja")
                .whereEqualTo("noSpk", noSpk)
                .whereEqualTo("tanggalKerja", tanggalKerja)
                .get()
                .await()
            val batch = firestore.batch()
            val existingByName = existing.documents.associateBy {
                (it.getString("namaPekerja") ?: "").trim().lowercase()
            }
            workers.forEach { w ->
                val clean = w.copy(noSpk = noSpk, tanggalKerja = tanggalKerja)
                val matched = existingByName[w.namaPekerja.trim().lowercase()]
                if (matched != null) {
                    batch.update(matched.reference, clean.toFieldMap(isCreate = false))
                } else {
                    val ref = userRoot(uid).collection("hadir_pekerja").document(FormatUtils.generateSafeDocId("hdr"))
                    batch.set(ref, clean.toFieldMap(isCreate = true))
                }
            }
            batch.commit().await()
            addAuditLogInternal(uid, "SIMPAN HADIR PEKERJA", "$noSpk ($tanggalKerja) - ${workers.size} pekerja")
            Result.success(workers.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveUpahBatch(noSpk: String, tanggalBayar: String, rows: List<UpahPekerja>): Result<Int> {
        val path = "users/${auth.currentUser?.uid}/upah_pekerja"
        return try {
            val uid = requireUserId()
            if (noSpk.isBlank() || rows.isEmpty()) {
                return Result.failure(IllegalArgumentException("Pilih SPK dan pastikan data upah pekerja tersedia."))
            }
            val batch = firestore.batch()
            var totalDibayar = 0.0
            rows.forEach { r ->
                val item = r.copy(noSpk = noSpk, tanggalBayar = tanggalBayar)
                totalDibayar += item.upahDiterima
                val ref = userRoot(uid).collection("upah_pekerja").document(FormatUtils.generateSafeDocId("uph"))
                batch.set(ref, item.toFieldMap(isCreate = true))
            }
            batch.commit().await()
            addAuditLogInternal(uid, "SIMPAN UPAH PEKERJA", "$noSpk - ${rows.size} pekerja (Rp ${FormatUtils.formatRp(totalDibayar)})")
            Result.success(rows.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBkuEntry(entry: BkuLedgerEntry, existingId: String? = null): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: FormatUtils.generateSafeDocId("bku")
        val path = "users/${auth.currentUser?.uid}/bku_entries/$docId"
        return try {
            val uid = requireUserId()
            if (entry.nominal <= 0.0 || entry.uraian.isBlank() || entry.tanggal.isBlank()) {
                return Result.failure(IllegalArgumentException("Lengkapi tanggal, uraian, dan nominal (> 0)."))
            }
            val docRef = userRoot(uid).collection("bku_entries").document(docId)
            val isCreate = existingId.isNullOrBlank()
            if (isCreate) {
                docRef.set(entry.toFieldMap(isCreate = true)).await()
                addAuditLogInternal(uid, "TAMBAH ${entry.kind}", "${entry.kode} - ${entry.uraian} (Rp ${FormatUtils.formatRp(entry.nominal)})")
            } else {
                docRef.update(entry.toFieldMap(isCreate = false)).await()
                addAuditLogInternal(uid, "EDIT ${entry.kind}", "${entry.kode} - ${entry.uraian}")
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBkuEntry(docId: String, label: String): Result<Unit> =
        deleteDoc("bku_entries", docId, "HAPUS BKU", "Menghapus $label")

    suspend fun saveKasClosure(closure: KasClosure): Result<String> {
        val cleanFormat = if (closure.format == "format4") "format4" else "format3"
        val cleanBulan = closure.bulan.padStart(2, '0').take(2)
        val cleanTahun = closure.tahun.take(4)
        val docId = "${cleanFormat}_${cleanTahun}-${cleanBulan}"
        val path = "users/${auth.currentUser?.uid}/kas_closures/$docId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("kas_closures").document(docId)
            val snap = docRef.get().await()
            val normalized = closure.copy(format = cleanFormat, bulan = cleanBulan, tahun = cleanTahun)
            if (snap.exists()) {
                docRef.update(normalized.toFieldMap(isCreate = false)).await()
            } else {
                docRef.set(normalized.toFieldMap(isCreate = true)).await()
            }
            addAuditLogInternal(uid, "PENUTUPAN KAS ${cleanFormat.uppercase()}", "Bulan $cleanBulan/$cleanTahun")
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveKegiatan(item: MasterKegiatan, existingId: String? = null): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: FormatUtils.generateSafeDocId("keg")
        val path = "users/${auth.currentUser?.uid}/master_kegiatan/$docId"
        return try {
            val uid = requireUserId()
            if (item.kode.isBlank() || item.uraian.isBlank()) {
                return Result.failure(IllegalArgumentException("Kode dan uraian kegiatan wajib diisi."))
            }
            val ref = userRoot(uid).collection("master_kegiatan").document(docId)
            if (existingId.isNullOrBlank()) ref.set(item.toFieldMap(true)).await() else ref.update(item.toFieldMap(false)).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteKegiatan(docId: String): Result<Unit> =
        deleteDoc("master_kegiatan", docId, "HAPUS KEGIATAN", "Menghapus master kegiatan")

    suspend fun saveRekening(item: MasterRekening, existingId: String? = null): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: FormatUtils.generateSafeDocId("rek")
        val path = "users/${auth.currentUser?.uid}/master_rekening/$docId"
        return try {
            val uid = requireUserId()
            if (item.kode.isBlank() || item.rincianObjek.isBlank()) {
                return Result.failure(IllegalArgumentException("Kode dan rincian objek rekening wajib diisi."))
            }
            val ref = userRoot(uid).collection("master_rekening").document(docId)
            if (existingId.isNullOrBlank()) ref.set(item.toFieldMap(true)).await() else ref.update(item.toFieldMap(false)).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRekening(docId: String): Result<Unit> =
        deleteDoc("master_rekening", docId, "HAPUS REKENING", "Menghapus master rekening")

    suspend fun savePenerima(item: MasterPenerima, existingId: String? = null): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: FormatUtils.generateSafeDocId("pen")
        val path = "users/${auth.currentUser?.uid}/master_penerima/$docId"
        return try {
            val uid = requireUserId()
            if (item.nama.isBlank()) {
                return Result.failure(IllegalArgumentException("Nama penerima/rekanan wajib diisi."))
            }
            val ref = userRoot(uid).collection("master_penerima").document(docId)
            if (existingId.isNullOrBlank()) ref.set(item.toFieldMap(true)).await() else ref.update(item.toFieldMap(false)).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePenerima(docId: String): Result<Unit> =
        deleteDoc("master_penerima", docId, "HAPUS PENERIMA", "Menghapus master penerima")

    suspend fun seedDefaultMasterData(): Result<Unit> {
        val uidPreview = auth.currentUser?.uid
        return try {
            val uid = requireUserId()
            val batch = firestore.batch()

            val settingsRef = userRoot(uid).collection("school_settings").document("default")
            val settingsSnap = settingsRef.get().await()
            if (!settingsSnap.exists()) {
                batch.set(settingsRef, SchoolSettings().toCreateMap())
            }

            val kegRef1 = userRoot(uid).collection("master_kegiatan").document("default_keg_01")
            if (!kegRef1.get().await().exists()) {
                batch.set(kegRef1, MasterKegiatan(kode = "05.08.04", program = "Standar Nasional", subprogram = "Sarpras", uraian = "Pengadaan Perlengkapan Sekolah").toFieldMap(true))
            }
            val kegRef2 = userRoot(uid).collection("master_kegiatan").document("default_keg_02")
            if (!kegRef2.get().await().exists()) {
                batch.set(kegRef2, MasterKegiatan(kode = "05.01.01", program = "Standar Pengelolaan", subprogram = "Administrasi", uraian = "Penyediaan ATK").toFieldMap(true))
            }

            val rekRef1 = userRoot(uid).collection("master_rekening").document("default_rek_01")
            if (!rekRef1.get().await().exists()) {
                batch.set(rekRef1, MasterRekening(kode = "5.2.02.06.01", rincianObjek = "Belanja Modal Peralatan").toFieldMap(true))
            }
            val rekRef2 = userRoot(uid).collection("master_rekening").document("default_rek_02")
            if (!rekRef2.get().await().exists()) {
                batch.set(rekRef2, MasterRekening(kode = "5.1.02.01.01", rincianObjek = "Belanja Alat Kantor - ATK").toFieldMap(true))
            }

            val penRef1 = userRoot(uid).collection("master_penerima").document("default_pen_01")
            if (!penRef1.get().await().exists()) {
                batch.set(penRef1, MasterPenerima(nama = "Kisto", alamat = "Gumelar", npwp = "", statusPkp = "Non-PKP", jenisBadan = "Orang Pribadi").toFieldMap(true))
            }
            val penRef2 = userRoot(uid).collection("master_penerima").document("default_pen_02")
            if (!penRef2.get().await().exists()) {
                batch.set(penRef2, MasterPenerima(nama = "Toko Sumber Jaya", alamat = "Ajibarang", npwp = "3302", statusPkp = "PKP", jenisBadan = "Badan").toFieldMap(true))
            }

            batch.commit().await()
            addAuditLogInternal(uid, "INISIALISASI MASTER", "Memuat data default sekolah, kegiatan, rekening, dan rekanan")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.WRITE, "users/$uidPreview/seed")
            Result.failure(e)
        }
    }

    private suspend fun deleteDoc(collection: String, docId: String, logAction: String, logNote: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid}/$collection/$docId"
        return try {
            val uid = requireUserId()
            userRoot(uid).collection(collection).document(docId).delete().await()
            addAuditLogInternal(uid, logAction, logNote)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun addAuditLogInternal(uid: String, aktivitas: String, ket: String) {
        val username = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email
            ?: "Bendahara"
        val log = AuditLog(
            waktu = FormatUtils.currentDateTimeStr(),
            username = username,
            aktivitas = aktivitas,
            ket = ket
        )
        runCatching {
            userRoot(uid).collection("audit_logs")
                .document(FormatUtils.generateSafeDocId("log"))
                .set(log.toCreateMap())
                .await()
        }
    }

    companion object {
        private const val LOGO_FILENAME = "school_logo.png"

        suspend fun saveSchoolLogo(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: return@withContext Result.failure(IllegalArgumentException("Tidak dapat membuka file gambar."))
                val decoded = inputStream.use { BitmapFactory.decodeStream(it) }
                    ?: return@withContext Result.failure(IllegalArgumentException("File gambar tidak valid."))
                val maxSide = 512f
                val scale = minOf(1f, maxSide / maxOf(decoded.width, decoded.height))
                val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (scale < 1f) Bitmap.createScaledBitmap(decoded, targetW, targetH, true) else decoded
                val outFile = File(context.filesDir, LOGO_FILENAME)
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 95, fos)
                }
                if (scaled !== decoded) scaled.recycle()
                decoded.recycle()
                Result.success(outFile.absolutePath)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        fun getLogoFileIfExists(context: Context): File? {
            val file = File(context.filesDir, LOGO_FILENAME)
            return if (file.exists() && file.length() > 0L) file else null
        }

        fun removeSchoolLogo(context: Context): Boolean {
            val file = File(context.filesDir, LOGO_FILENAME)
            return !file.exists() || file.delete()
        }

        fun getLogoDataUrl(context: Context): String? {
            val file = getLogoFileIfExists(context) ?: return null
            return runCatching {
                val bytes = file.readBytes()
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                "data:image/png;base64,$encoded"
            }.getOrNull()
        }
    }
}
