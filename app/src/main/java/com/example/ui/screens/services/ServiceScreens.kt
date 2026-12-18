package com.example.ui.screens.services

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.domain.CurrencyAndDateUtils
import com.example.core.model.*
import com.example.data.WargaRepository
import com.example.ui.MainViewModel
import com.example.ui.WargaUiState
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.StatusPill
import com.example.util.PdfDocumentGenerator
import com.example.util.QrCodeGenerator
import java.util.UUID

@Composable
fun LetterRequestScreen(state: WargaUiState, viewModel: MainViewModel) {
    val context = LocalContext.current
    val user = state.currentUser ?: return
    var showRequestDialog by remember { mutableStateOf(false) }

    val letters = if (user.isManagement || user.isViewOnlyLeadership) {
        state.letterRequests
    } else {
        state.letterRequests.filter { it.residentId == user.id }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showRequestDialog = true }, modifier = Modifier.testTag("add_letter_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "Ajukan Surat Pengantar")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (letters.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada Pengajuan Surat", "Ajukan surat pengantar KTP, KK, Domisili, SKTM, atau Nikah di sini.") }
            } else {
                items(letters, key = { it.id }) { letter ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Pengantar ${letter.letterType} • ${letter.residentName}", fontWeight = FontWeight.Bold)
                                StatusPill(letter.status.label, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                            Text("Keperluan: ${letter.purpose}")
                            Text("Alur: Gang (${letter.gangApprovedBy ?: "-"}) -> RT (${letter.rtApprovedBy ?: "-"}) -> RW (${letter.rwApprovedBy ?: "-"})", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val canApprove = (user.isManagement || user.isViewOnlyLeadership) &&
                                    letter.status in listOf(LetterStatus.MENUNGGU_KETUA_GANG, LetterStatus.MENUNGGU_KETUA_RT, LetterStatus.MENUNGGU_KETUA_RW)
                                if (canApprove) {
                                    Button(onClick = { viewModel.advanceLetterApproval(letter, true) }) { Text("Setujui Tahap Ini") }
                                    OutlinedButton(onClick = { viewModel.advanceLetterApproval(letter, false, "Perlu perbaikan data") }) { Text("Tolak") }
                                }
                                if (letter.status == LetterStatus.DISETUJUI) {
                                    OutlinedButton(onClick = {
                                        val file = PdfDocumentGenerator.generateOfficialLetterPdf(context, letter, state.settings)
                                        PdfDocumentGenerator.shareFile(context, file, "application/pdf", "Cetak Surat Pengantar")
                                    }) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Cetak PDF Berkop")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRequestDialog) {
        var letterType by remember { mutableStateOf("Domisili") }
        var purpose by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            title = { Text("Ajukan Surat Pengantar") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("KTP", "KK", "Domisili", "SKTM", "Nikah", "Lainnya").forEach { t ->
                            FilterChip(selected = letterType == t, onClick = { letterType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = purpose, onValueChange = { purpose = it }, label = { Text("Keperluan Surat") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.submitLetterRequest(letterType, purpose)
                    showRequestDialog = false
                }, enabled = purpose.isNotBlank()) { Text("Ajukan") }
            },
            dismissButton = { TextButton(onClick = { showRequestDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun HomeMonitoringScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, modifier = Modifier.testTag("add_home_monitoring_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "Lapor Titip Rumah")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.homeMonitoring.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada Laporan Titip Rumah", "Laporkan rumah kosong saat mudik atau bepergian agar dipantau regu ronda & satpam.") }
            } else {
                items(state.homeMonitoring, key = { it.id }) { req ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${req.residentName} (${req.address})", fontWeight = FontWeight.Bold)
                                StatusPill(req.status, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                            Text("Periode: ${req.startDate} s.d. ${req.endDate}")
                            Text("Kontak Darurat: ${req.emergencyPhone} • ${req.notes}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var start by remember { mutableStateOf(WargaRepository.todayIso()) }
        var end by remember { mutableStateOf(WargaRepository.todayIso()) }
        var phone by remember { mutableStateOf(user.phone.orEmpty()) }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Lapor Titip Rumah Kosong") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Tanggal Mulai") }, singleLine = true)
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("Tanggal Selesai") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Nomor Darurat") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan untuk Petugas") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = "hm-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord(
                        "home_monitoring_requests",
                        id,
                        HomeMonitoringRequest(id, user.id, user.name, user.address, start, end, phone, notes, "Aktif"),
                        "Lapor titip rumah ${user.address}"
                    )
                    showAdd = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun WasteBankScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var showDeposit by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showDeposit = true }, modifier = Modifier.testTag("add_waste_deposit_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "Setor Bank Sampah")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.wasteDeposits.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada Setoran Bank Sampah", "Catat setoran sampah terpilah untuk dikonversi menjadi poin warga.") }
            } else {
                items(state.wasteDeposits, key = { it.id }) { dep ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${dep.residentName} • ${dep.categoryName}", fontWeight = FontWeight.Bold)
                                StatusPill(dep.status, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                            Text("${dep.quantity} ${dep.unit} • +${dep.pointsEarned} Poin • Estimasi ${CurrencyAndDateUtils.formatRupiah(dep.estimatedValue)}")
                            if (user.isManagement && dep.status == "Menunggu Konfirmasi") {
                                Button(onClick = {
                                    val updated = dep.copy(status = "Dikonfirmasi", confirmedBy = user.name)
                                    viewModel.saveCollectionRecord("waste_deposits", updated.id, updated, "Konfirmasi bank sampah ${dep.residentName}")
                                    val target = state.residents.firstOrNull { it.id == dep.residentId }
                                    if (target != null) {
                                        viewModel.saveCollectionRecord(
                                            "residents",
                                            target.id,
                                            target.copy(points = target.points + dep.pointsEarned),
                                            "Tambah poin bank sampah"
                                        )
                                    }
                                }) { Text("Konfirmasi & Tambah Poin") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeposit) {
        var catName by remember { mutableStateOf("Plastik / Botol") }
        var unit by remember { mutableStateOf("kg") }
        var qtyText by remember { mutableStateOf("1") }
        AlertDialog(
            onDismissRequest = { showDeposit = false },
            title = { Text("Setor Bank Sampah") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = catName, onValueChange = { catName = it }, label = { Text("Kategori Sampah") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("kg", "pcs", "liter").forEach { u ->
                            FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u) })
                        }
                    }
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Jumlah ($unit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val qty = qtyText.toDoubleOrNull() ?: 1.0
                    val pts = (qty * 10 * state.settings.gamificationSettings.wasteBankMultiplier).toInt()
                    val valRp = (qty * 2500).toLong()
                    val id = "wst-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord(
                        "waste_deposits",
                        id,
                        WasteDeposit(id, user.id, user.name, catName.lowercase(), catName, qty, unit, pts, valRp, "Menunggu Konfirmasi", null, WargaRepository.nowIso()),
                        "Setor bank sampah $catName"
                    )
                    showDeposit = false
                }) { Text("Kirim Setoran") }
            },
            dismissButton = { TextButton(onClick = { showDeposit = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun DigitalCardScreen(state: WargaUiState) {
    val user = state.currentUser ?: return
    val qrPayload = "WARGA:${user.id}|${user.name}|${user.address}|${user.role.label}"
    val qrBitmap: Bitmap? = remember(qrPayload) { QrCodeGenerator.generateQrBitmap(qrPayload, 480) }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        ElevatedCard(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(state.settings.clusterName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("KARTU WARGA DIGITAL", style = MaterialTheme.typography.labelLarge)
                HorizontalDivider()
                Text(user.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${user.address} • ${user.role.label}", style = MaterialTheme.typography.bodyMedium)
                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "QR Kartu Warga ${user.name}",
                        modifier = Modifier.size(220.dp)
                    )
                }
                Text("ID Anggota: ${user.id}", style = MaterialTheme.typography.labelSmall)
                StatusPill(user.status.label, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@Composable
fun FacilityBookingScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var showBook by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showBook = true }, modifier = Modifier.testTag("add_booking_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "Ajukan Peminjaman")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.bookings.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada Peminjaman Fasilitas", "Ajukan peminjaman tenda, kursi, balai warga, atau perlengkapan cluster.") }
            } else {
                items(state.bookings, key = { it.id }) { b ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${b.assetName} (${b.quantity} unit)", fontWeight = FontWeight.Bold)
                                StatusPill(b.status, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                            Text("Peminjam: ${b.residentName} • ${b.startDate} s.d. ${b.endDate}")
                            Text("Keperluan: ${b.purpose}", style = MaterialTheme.typography.bodySmall)
                            if (user.isManagement && b.status == "Menunggu") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        viewModel.saveCollectionRecord("bookings", b.id, b.copy(status = "Disetujui", approvedBy = user.name), "Setujui pinjam ${b.assetName}")
                                    }) { Text("Setujui") }
                                    OutlinedButton(onClick = {
                                        viewModel.saveCollectionRecord("bookings", b.id, b.copy(status = "Ditolak", approvedBy = user.name), "Tolak pinjam ${b.assetName}")
                                    }) { Text("Tolak") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBook) {
        var assetName by remember { mutableStateOf(state.assets.firstOrNull { it.borrowable }?.name ?: "Balai Warga") }
        var start by remember { mutableStateOf(WargaRepository.todayIso()) }
        var end by remember { mutableStateOf(WargaRepository.todayIso()) }
        var purpose by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBook = false },
            title = { Text("Pinjam Fasilitas / Aset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = assetName, onValueChange = { assetName = it }, label = { Text("Nama Fasilitas / Aset") }, singleLine = true)
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Tanggal Mulai") }, singleLine = true)
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("Tanggal Selesai") }, singleLine = true)
                    OutlinedTextField(value = purpose, onValueChange = { purpose = it }, label = { Text("Keperluan") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = "bk-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord(
                        "bookings",
                        id,
                        FacilityBooking(id, assetName.lowercase(), assetName, user.id, user.name, start, end, 1, purpose, "Menunggu"),
                        "Pinjam fasilitas $assetName"
                    )
                    showBook = false
                }, enabled = assetName.isNotBlank() && purpose.isNotBlank()) { Text("Ajukan") }
            },
            dismissButton = { TextButton(onClick = { showBook = false }) { Text("Batal") } }
        )
    }
}
