package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UiState
import com.example.ui.BpuViewModel
import com.example.ui.components.KpiCard
import com.example.ui.components.SectionCard
import com.example.ui.theme.JetBrainsMono
import com.example.util.FormatUtils

@Composable
fun DashboardScreen(
    viewModel: BpuViewModel,
    onNavigateToBuatBpu: () -> Unit,
    onNavigateToPengadaan: () -> Unit,
    onNavigateToPemeliharaan: () -> Unit,
    onNavigateToLaporan: () -> Unit
) {
    val sekolah by viewModel.schoolSettings.collectAsStateWithLifecycle()
    val bpuState by viewModel.bpuState.collectAsStateWithLifecycle()
    val bpuList = (bpuState as? UiState.Success)?.data.orEmpty()
    val stats = remember(bpuList) { BpuViewModel.computeDashboardStats(bpuList) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0A345B), Color(0xFF0F4C81), Color(0xFF0D9488))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "TAHUN ANGGARAN ${sekolah.tahun}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = sekolah.nama,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${sekolah.appName} • NPSN ${sekolah.npsn} • Bendahara: ${sekolah.bendahara}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onNavigateToBuatBpu,
                                modifier = Modifier.testTag("dash_create_bpu_button")
                            ) {
                                Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Buat BPU/BNU")
                            }
                            FilledTonalButton(
                                onClick = onNavigateToLaporan,
                                modifier = Modifier.testTag("dash_open_bku_button")
                            ) {
                                Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Buku Kas")
                            }
                        }
                    }
                }
            }
        }

        if (bpuState is UiState.Error) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = (bpuState as UiState.Error).message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    label = "Total BPU Aktif",
                    value = stats.totalBpu.toString(),
                    icon = Icons.Default.ReceiptLong,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    isMono = true
                )
                KpiCard(
                    label = "BPU Bulan Ini",
                    value = stats.bpuBulanIni.toString(),
                    icon = Icons.Default.CalendarToday,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                    isMono = true
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    label = "Total Pengeluaran",
                    value = "Rp ${FormatUtils.formatRp(stats.totalPengeluaran)}",
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = Color(0xFF0F4C81),
                    modifier = Modifier.weight(1f),
                    isMono = true
                )
                KpiCard(
                    label = "Total Pajak",
                    value = "Rp ${FormatUtils.formatRp(stats.totalPajak)}",
                    icon = Icons.Default.Payments,
                    accentColor = Color(0xFFD97706),
                    modifier = Modifier.weight(1f),
                    isMono = true
                )
            }
        }

        item {
            SectionCard(
                title = "Statistik Kinerja & Distribusi",
                subtitle = "Proporsi pembayaran neto terhadap pungutan pajak"
            ) {
                StatRow("Pengeluaran Terbesar", "Rp ${FormatUtils.formatRp(stats.maxTransaksi)}")
                StatRow("Rata-rata Nilai BPU", "Rp ${FormatUtils.formatRp(stats.rataBpu)}")
                StatRow("Total Dibayar Neto", "Rp ${FormatUtils.formatRp(stats.totalNeto)}")

                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Porsi Neto (${stats.netoPersen}%)", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "Rp ${FormatUtils.formatRp(stats.totalNeto)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { stats.netoPersen / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Porsi Pajak (${stats.pajakPersen}%)", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "Rp ${FormatUtils.formatRp(stats.totalPajak)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { stats.pajakPersen / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        item {
            SectionCard(title = "Pintasan Modul Utama") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onNavigateToPengadaan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dash_pengadaan_button")
                    ) {
                        Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pengadaan", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onNavigateToPemeliharaan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dash_pemeliharaan_button")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pemeliharaan", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
            fontWeight = FontWeight.Bold
        )
    }
}
