package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.BpuRepository
import com.example.data.MasterKegiatan
import com.example.data.MasterPenerima
import com.example.data.MasterRekening
import com.example.data.SchoolSettings
import com.example.data.UiState
import com.example.ui.BpuViewModel
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.JetBrainsMono
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun MasterSystemScreen(
    viewModel: BpuViewModel,
    currentUser: FirebaseUser,
    onSignOut: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Sekolah & Aplikasi", "Kegiatan", "Rekening", "Penerima", "Audit Log")

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title) },
                    modifier = Modifier.testTag("master_tab_$idx")
                )
            }
        }
        when (selectedTab) {
            0 -> SekolahTab(viewModel, currentUser, onSignOut)
            1 -> KegiatanTab(viewModel)
            2 -> RekeningTab(viewModel)
            3 -> PenerimaTab(viewModel)
            else -> AuditLogTab(viewModel)
        }
    }
}

@Composable
private fun SekolahTab(
    viewModel: BpuViewModel,
    currentUser: FirebaseUser,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var kode by remember { mutableStateOf(sekolah.kode) }
    var npsn by remember { mutableStateOf(sekolah.npsn) }
    var nama by remember { mutableStateOf(sekolah.nama) }
    var alamat by remember { mutableStateOf(sekolah.alamat) }
    var kecamatan by remember { mutableStateOf(sekolah.kecamatan) }
    var kabupaten by remember { mutableStateOf(sekolah.kabupaten) }
    var tahun by remember { mutableStateOf(sekolah.tahun) }
    var kepsek by remember { mutableStateOf(sekolah.kepsek) }
    var nipKepsek by remember { mutableStateOf(sekolah.nipKepsek) }
    var bendahara by remember { mutableStateOf(sekolah.bendahara) }
    var nipBendahara by remember { mutableStateOf(sekolah.nipBendahara) }
    var appName by remember { mutableStateOf(sekolah.appName) }

    LaunchedEffect(sekolah) {
        kode = sekolah.kode
        npsn = sekolah.npsn
        nama = sekolah.nama
        alamat = sekolah.alamat
        kecamatan = sekolah.kecamatan
        kabupaten = sekolah.kabupaten
        tahun = sekolah.tahun
        kepsek = sekolah.kepsek
        nipKepsek = sekolah.nipKepsek
        bendahara = sekolah.bendahara
        nipBendahara = sekolah.nipBendahara
        appName = sekolah.appName
    }

    var logoRefreshTick by remember { mutableIntStateOf(0) }
    val logoFile = remember(logoRefreshTick) { BpuRepository.getLogoFileIfExists(context) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = BpuRepository.saveSchoolLogo(context, uri)
                res.onSuccess {
                    logoRefreshTick++
                    viewModel.showMessage("Logo sekolah berhasil diperbarui.")
                }.onFailure {
                    viewModel.showMessage(it.localizedMessage ?: "Gagal memuat logo.")
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(title = "Akun Google Aktif") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentUser.photoUrl != null) {
                        AsyncImage(
                            model = currentUser.photoUrl,
                            contentDescription = "Foto profil akun",
                            modifier = Modifier.size(48.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (currentUser.displayName?.firstOrNull() ?: 'B').toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(currentUser.displayName ?: "Pengguna BPU", fontWeight = FontWeight.Bold)
                        Text(
                            currentUser.email ?: currentUser.uid,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Keluar")
                    }
                }
            }
        }

        item {
            SectionCard(
                title = "Logo Kop Surat Sekolah",
                subtitle = "Tampil pada seluruh cetakan PDF resmi (BPU, BKU, SP, RAB, SPK)"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (logoFile != null) {
                        AsyncImage(
                            model = "${logoFile.absolutePath}?t=$logoRefreshTick",
                            contentDescription = "Logo sekolah terpilih",
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Image, contentDescription = "Belum ada logo")
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth().testTag("pick_logo_button")
                        ) {
                            Text(if (logoFile == null) "Pilih Logo Sekolah" else "Ganti Logo Sekolah")
                        }
                        if (logoFile != null) {
                            OutlinedButton(
                                onClick = {
                                    BpuRepository.removeSchoolLogo(context)
                                    logoRefreshTick++
                                    viewModel.showMessage("Logo sekolah dihapus.")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Hapus Logo") }
                        }
                    }
                }
            }
        }

        item {
            SectionCard(title = "Identitas Sekolah & Pejabat BOS") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = kode, onValueChange = { kode = it }, label = { Text("Kode Sekolah") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = npsn, onValueChange = { npsn = it }, label = { Text("NPSN") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Sekolah") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = alamat, onValueChange = { alamat = it }, label = { Text("Alamat") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = kecamatan, onValueChange = { kecamatan = it }, label = { Text("Kecamatan") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = kabupaten, onValueChange = { kabupaten = it }, label = { Text("Kabupaten") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = tahun, onValueChange = { tahun = it.filter(Char::isDigit).take(4) }, label = { Text("Tahun Anggaran") }, modifier = Modifier.weight(0.8f), singleLine = true)
                    OutlinedTextField(value = appName, onValueChange = { appName = it }, label = { Text("Nama Aplikasi") }, modifier = Modifier.weight(1.2f), singleLine = true)
                }
                OutlinedTextField(value = kepsek, onValueChange = { kepsek = it }, label = { Text("Nama Kepala Sekolah") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = nipKepsek, onValueChange = { nipKepsek = it }, label = { Text("NIP Kepala Sekolah") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = bendahara, onValueChange = { bendahara = it }, label = { Text("Nama Bendahara BOS") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = nipBendahara, onValueChange = { nipBendahara = it }, label = { Text("NIP Bendahara BOS") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

                Button(
                    onClick = {
                        viewModel.saveSchoolSettings(
                            SchoolSettings(
                                kode = kode.trim(),
                                npsn = npsn.trim(),
                                nama = nama.trim(),
                                alamat = alamat.trim(),
                                kecamatan = kecamatan.trim(),
                                kabupaten = kabupaten.trim(),
                                tahun = tahun.ifBlank { "2026" },
                                kepsek = kepsek.trim(),
                                nipKepsek = nipKepsek.trim(),
                                bendahara = bendahara.trim(),
                                nipBendahara = nipBendahara.trim(),
                                appName = appName.trim()
                            )
                        )
                    },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth().testTag("save_school_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isSaving) "Menyimpan..." else "Simpan Profil Sekolah")
                }

                OutlinedButton(
                    onClick = { viewModel.seedDefaultData() },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth().testTag("seed_default_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Muat Data Master Contoh (BOS/ATK/Rekanan)")
                }
            }
        }
    }
}

@Composable
private fun KegiatanTab(viewModel: BpuViewModel) {
    val state by viewModel.kegiatanState.collectAsStateWithLifecycle()
    val list = (state as? UiState.Success)?.data.orEmpty()
    var editTarget by remember { mutableStateOf<MasterKegiatan?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<MasterKegiatan?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editTarget = null
                showDialog = true
            }) { Icon(Icons.Default.Add, contentDescription = "Tambah Kegiatan") }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (list.isEmpty()) {
                item {
                    SectionCard(title = "Master Kegiatan Kosong") {
                        Text("Tambahkan kode kegiatan BOS atau gunakan Muat Data Master Contoh di tab Sekolah.")
                    }
                }
            }
            items(list, key = { it.id }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.kode, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(item.uraian, fontWeight = FontWeight.SemiBold)
                            Text("${item.program} • ${item.subprogram}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            editTarget = item
                            showDialog = true
                        }) { Icon(Icons.Default.Edit, contentDescription = "Edit kegiatan") }
                        IconButton(onClick = { deleteTarget = item }) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus kegiatan", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var kode by remember(editTarget) { mutableStateOf(editTarget?.kode.orEmpty()) }
        var program by remember(editTarget) { mutableStateOf(editTarget?.program.orEmpty()) }
        var subprogram by remember(editTarget) { mutableStateOf(editTarget?.subprogram.orEmpty()) }
        var uraian by remember(editTarget) { mutableStateOf(editTarget?.uraian.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editTarget == null) "Tambah Kegiatan" else "Edit Kegiatan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = kode, onValueChange = { kode = it }, label = { Text("Kode (mis. 05.08.04)") }, singleLine = true)
                    OutlinedTextField(value = program, onValueChange = { program = it }, label = { Text("Program") }, singleLine = true)
                    OutlinedTextField(value = subprogram, onValueChange = { subprogram = it }, label = { Text("Subprogram") }, singleLine = true)
                    OutlinedTextField(value = uraian, onValueChange = { uraian = it }, label = { Text("Uraian Kegiatan") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveKegiatan(
                        MasterKegiatan(id = editTarget?.id.orEmpty(), kode = kode.trim(), program = program.trim(), subprogram = subprogram.trim(), uraian = uraian.trim()),
                        editTarget?.id
                    )
                    showDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Batal") } }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Kegiatan ${target.kode}?",
            message = target.uraian,
            onConfirm = { viewModel.deleteKegiatan(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun RekeningTab(viewModel: BpuViewModel) {
    val state by viewModel.rekeningState.collectAsStateWithLifecycle()
    val list = (state as? UiState.Success)?.data.orEmpty()
    var editTarget by remember { mutableStateOf<MasterRekening?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<MasterRekening?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editTarget = null
                showDialog = true
            }) { Icon(Icons.Default.Add, contentDescription = "Tambah Rekening") }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(list, key = { it.id }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.kode, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(item.rincianObjek, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = {
                            editTarget = item
                            showDialog = true
                        }) { Icon(Icons.Default.Edit, contentDescription = "Edit rekening") }
                        IconButton(onClick = { deleteTarget = item }) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus rekening", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var kode by remember(editTarget) { mutableStateOf(editTarget?.kode.orEmpty()) }
        var rincian by remember(editTarget) { mutableStateOf(editTarget?.rincianObjek.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editTarget == null) "Tambah Rekening" else "Edit Rekening") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = kode, onValueChange = { kode = it }, label = { Text("Kode Rekening") }, singleLine = true)
                    OutlinedTextField(value = rincian, onValueChange = { rincian = it }, label = { Text("Rincian Objek Belanja") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveRekening(MasterRekening(id = editTarget?.id.orEmpty(), kode = kode.trim(), rincianObjek = rincian.trim()), editTarget?.id)
                    showDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Batal") } }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Rekening ${target.kode}?",
            message = target.rincianObjek,
            onConfirm = { viewModel.deleteRekening(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun PenerimaTab(viewModel: BpuViewModel) {
    val state by viewModel.penerimaState.collectAsStateWithLifecycle()
    val list = (state as? UiState.Success)?.data.orEmpty()
    var editTarget by remember { mutableStateOf<MasterPenerima?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<MasterPenerima?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editTarget = null
                showDialog = true
            }) { Icon(Icons.Default.Add, contentDescription = "Tambah Penerima") }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(list, key = { it.id }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(item.nama, fontWeight = FontWeight.Bold)
                                StatusBadge(item.statusPkp, positive = item.statusPkp == "PKP")
                            }
                            Text("${item.jenisBadan} • ${item.alamat}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            editTarget = item
                            showDialog = true
                        }) { Icon(Icons.Default.Edit, contentDescription = "Edit penerima") }
                        IconButton(onClick = { deleteTarget = item }) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus penerima", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var nama by remember(editTarget) { mutableStateOf(editTarget?.nama.orEmpty()) }
        var alamat by remember(editTarget) { mutableStateOf(editTarget?.alamat.orEmpty()) }
        var npwp by remember(editTarget) { mutableStateOf(editTarget?.npwp.orEmpty()) }
        var statusPkp by remember(editTarget) { mutableStateOf(editTarget?.statusPkp ?: "Non-PKP") }
        var jenisBadan by remember(editTarget) { mutableStateOf(editTarget?.jenisBadan ?: "Orang Pribadi") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editTarget == null) "Tambah Rekanan / Penerima" else "Edit Rekanan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Penerima / Toko") }, singleLine = true)
                    OutlinedTextField(value = alamat, onValueChange = { alamat = it }, label = { Text("Alamat") }, singleLine = true)
                    OutlinedTextField(value = npwp, onValueChange = { npwp = it }, label = { Text("NPWP / NIK") }, singleLine = true)
                    DropdownSelectorField("Status PKP", statusPkp, listOf("Non-PKP", "PKP"), { it }, { statusPkp = it })
                    DropdownSelectorField("Jenis Badan", jenisBadan, listOf("Orang Pribadi", "Badan"), { it }, { jenisBadan = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.savePenerima(
                        MasterPenerima(id = editTarget?.id.orEmpty(), nama = nama.trim(), alamat = alamat.trim(), npwp = npwp.trim(), statusPkp = statusPkp, jenisBadan = jenisBadan),
                        editTarget?.id
                    )
                    showDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Batal") } }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Rekanan ${target.nama}?",
            message = target.alamat,
            onConfirm = { viewModel.deletePenerima(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun AuditLogTab(viewModel: BpuViewModel) {
    val state by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val logs = (state as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (logs.isEmpty()) {
            item {
                SectionCard(title = "Audit Log") {
                    Text("Belum ada aktivitas tercatat.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(logs, key = { it.id }) { log ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.aktivitas, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(log.waktu, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMono)
                    }
                    Text(log.ket, style = MaterialTheme.typography.bodyMedium)
                    Text("Oleh: ${log.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
