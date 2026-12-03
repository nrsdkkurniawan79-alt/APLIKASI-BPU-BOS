package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BpuRepository
import com.example.ui.BpuViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuatBpuScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DataBpuScreen
import com.example.ui.screens.LaporanKasScreen
import com.example.ui.screens.MasterSystemScreen
import com.example.ui.screens.PemeliharaanScreen
import com.example.ui.screens.PengadaanScreen
import com.example.ui.theme.BpuSekolahTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppRoute(val label: String, val icon: ImageVector) {
    DASHBOARD("Beranda", Icons.Default.Dashboard),
    BPU("BPU / BNU", Icons.Default.ReceiptLong),
    PENGADAAN("Pengadaan", Icons.Default.Inventory2),
    PEMELIHARAAN("Pemeliharaan", Icons.Default.Build),
    LAPORAN_KAS("Kas & Pajak", Icons.Default.AccountBalanceWallet),
    MASTER_SISTEM("Master & Sistem", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BpuSekolahTheme {
                val auth = remember { FirebaseAuth.getInstance() }
                val authFlow = remember(auth) {
                    callbackFlow<FirebaseUser?> {
                        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                            trySend(firebaseAuth.currentUser)
                        }
                        auth.addAuthStateListener(listener)
                        awaitClose { auth.removeAuthStateListener(listener) }
                    }
                }
                val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = auth.currentUser)

                if (currentUser == null) {
                    AuthScreen()
                } else {
                    val user = currentUser!!
                    key(user.uid) {
                        AuthenticatedBpuWorkspace(
                            user = user,
                            auth = auth
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedBpuWorkspace(
    user: FirebaseUser,
    auth: FirebaseAuth
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { BpuRepository(context) }
    val viewModel: BpuViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer { BpuViewModel(user.uid, repository) }
        }
    )

    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val editingBpu by viewModel.editingBpu.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentRoute by remember { mutableStateOf(AppRoute.DASHBOARD) }
    var bpuTabIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(editingBpu) {
        if (editingBpu != null) {
            currentRoute = AppRoute.BPU
            bpuTabIndex = 0
        }
    }

    BackHandler(enabled = currentRoute != AppRoute.DASHBOARD) {
        currentRoute = AppRoute.DASHBOARD
    }

    val signOutAction: () -> Unit = {
        scope.launch {
            withContext(NonCancellable) {
                runCatching {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }
                auth.signOut()
            }
        }
    }

    val primaryBottomRoutes = listOf(
        AppRoute.DASHBOARD,
        AppRoute.BPU,
        AppRoute.PENGADAAN,
        AppRoute.PEMELIHARAAN,
        AppRoute.LAPORAN_KAS
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column {
                            Text(
                                text = sekolah.appName.ifBlank { "BPU SEKOLAH PRO" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${sekolah.nama} • TA ${sekolah.tahun}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { currentRoute = AppRoute.MASTER_SISTEM },
                            modifier = Modifier.testTag("nav_master_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Master & Pengaturan Sistem",
                                tint = if (currentRoute == AppRoute.MASTER_SISTEM) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar {
                        primaryBottomRoutes.forEach { route ->
                            NavigationBarItem(
                                selected = currentRoute == route,
                                onClick = { currentRoute = route },
                                icon = { Icon(route.icon, contentDescription = route.label) },
                                label = {
                                    Text(
                                        text = when (route) {
                                            AppRoute.PEMELIHARAAN -> "Pekerja"
                                            AppRoute.LAPORAN_KAS -> "Kas"
                                            else -> route.label
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("bottom_nav_${route.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        AppRoute.entries.forEach { route ->
                            NavigationRailItem(
                                selected = currentRoute == route,
                                onClick = { currentRoute = route },
                                icon = { Icon(route.icon, contentDescription = route.label) },
                                label = { Text(route.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_nav_${route.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentRoute) {
                        AppRoute.DASHBOARD -> DashboardScreen(
                            viewModel = viewModel,
                            onNavigateToBuatBpu = {
                                bpuTabIndex = 0
                                currentRoute = AppRoute.BPU
                            },
                            onNavigateToPengadaan = { currentRoute = AppRoute.PENGADAAN },
                            onNavigateToPemeliharaan = { currentRoute = AppRoute.PEMELIHARAAN },
                            onNavigateToLaporan = { currentRoute = AppRoute.LAPORAN_KAS }
                        )

                        AppRoute.BPU -> Column(modifier = Modifier.fillMaxSize()) {
                            TabRow(selectedTabIndex = bpuTabIndex) {
                                Tab(
                                    selected = bpuTabIndex == 0,
                                    onClick = { bpuTabIndex = 0 },
                                    text = { Text(if (editingBpu != null) "Edit BPU/BNU" else "Buat BPU/BNU") },
                                    modifier = Modifier.testTag("bpu_tab_buat")
                                )
                                Tab(
                                    selected = bpuTabIndex == 1,
                                    onClick = { bpuTabIndex = 1 },
                                    text = { Text("Arsip BPU/BNU") },
                                    modifier = Modifier.testTag("bpu_tab_arsip")
                                )
                            }
                            if (bpuTabIndex == 0) {
                                BuatBpuScreen(
                                    viewModel = viewModel,
                                    onSavedNavigateToArchive = { bpuTabIndex = 1 }
                                )
                            } else {
                                DataBpuScreen(
                                    viewModel = viewModel,
                                    onEditBpu = { bpu ->
                                        viewModel.startEditBpu(bpu)
                                        bpuTabIndex = 0
                                    }
                                )
                            }
                        }

                        AppRoute.PENGADAAN -> PengadaanScreen(viewModel)
                        AppRoute.PEMELIHARAAN -> PemeliharaanScreen(viewModel)
                        AppRoute.LAPORAN_KAS -> LaporanKasScreen(viewModel)
                        AppRoute.MASTER_SISTEM -> MasterSystemScreen(
                            viewModel = viewModel,
                            currentUser = user,
                            onSignOut = signOutAction
                        )
                    }
                }
            }
        }
    }
}
