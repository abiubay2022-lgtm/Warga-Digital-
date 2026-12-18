package com.example.ui.screens.management

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.core.domain.CurrencyAndDateUtils
import com.example.core.domain.FundCalculationEngine
import com.example.core.model.*
import com.example.data.WargaRepository
import com.example.ui.MainViewModel
import com.example.ui.WargaUiState
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.StatusPill
import com.example.util.PdfDocumentGenerator
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.UUID
import java.util.concurrent.Executors

@Composable
fun LeadershipAndLpjScreen(state: WargaUiState, isLpjMode: Boolean) {
    val context = LocalContext.current
    val managers = state.residents.filter { it.isManagement || it.isViewOnlyLeadership || it.isSatpam || it.isPanitia }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isLpjMode) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("LPJ Akhir Periode ${state.settings.tenurePeriod}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Saldo Akhir Gabungan: ${CurrencyAndDateUtils.formatRupiah(state.fundReport.totalBalance)}")
                        Text("Program Kerja: ${state.workPrograms.count { it.status == "Selesai" }}/${state.workPrograms.size} selesai")
                        Text("Jadwal Ronda Terlaksana: ${state.patrolSchedules.size} • Aset Terdata: ${state.assets.size}")
                        Button(onClick = {
                            val pdf = PdfDocumentGenerator.generateFinancialReportPdf(
                                context,
                                state.fundReport,
                                state.settings,
                                title = "LPJ Akhir Periode ${state.settings.tenurePeriod}"
                            )
                            PdfDocumentGenerator.shareFile(context, pdf, "application/pdf", "Bagikan LPJ PDF")
                        }) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Ekspor LPJ PDF")
                        }
                    }
                }
            }
        }

        item {
            Text("Pengurus Aktif", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(managers, key = { it.id }) { m ->
            Card(modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text(m.name, fontWeight = FontWeight.Bold) },
                    supportingContent = { Text("${m.address} • ${m.phone.orEmpty()}") },
                    trailingContent = {
                        StatusPill(m.role.label, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                )
            }
        }

        item {
            Text("Riwayat Kepemimpinan Cluster", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (state.leadershipHistory.isEmpty()) {
            item { EmptyStateIllustration("Belum Ada Riwayat Kepemimpinan", "Arsip periode kepengurusan dan SK sebelumnya tercatat di sini.", showArtwork = false) }
        } else {
            items(state.leadershipHistory, key = { it.id }) { h ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("${h.residentName} • ${h.roleTitle}", fontWeight = FontWeight.Bold)
                        Text("Periode: ${h.tenurePeriod} • SK: ${h.skNumber}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun ResidentListScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var search by remember { mutableStateOf("") }
    var editingResident by remember { mutableStateOf<Resident?>(null) }

    val filtered = remember(state.residents, search) {
        state.residents.filter {
            search.isBlank() || it.name.contains(search, true) || it.address.contains(search, true)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Cari warga atau blok rumah") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { res ->
                val activeRule = FundCalculationEngine.getResidentFeeAllocation(res, WargaRepository.currentYearMonth())
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(res.name, fontWeight = FontWeight.Bold)
                                Text("${res.address} • ${res.role.label} • Alokasi: ${activeRule.label}", style = MaterialTheme.typography.bodySmall)
                                Text("Multiplier: ${res.billingMultiplier}x • Keluarga: ${res.familyMembers.size} orang", style = MaterialTheme.typography.bodySmall)
                            }
                            StatusPill(res.status.label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        if (user.isManagement) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (res.status == ResidentStatus.MENUNGGU_PERSETUJUAN) {
                                    Button(onClick = {
                                        viewModel.saveCollectionRecord("residents", res.id, res.copy(status = ResidentStatus.AKTIF), "Setujui warga ${res.name}")
                                    }) { Text("Setujui Warga") }
                                }
                                OutlinedButton(onClick = { editingResident = res }) {
                                    Text("Atur Profil & Alokasi")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingResident?.let { target ->
        EditResidentAllocationDialog(
            resident = target,
            onDismiss = { editingResident = null },
            onSave = { updated ->
                viewModel.saveCollectionRecord("residents", updated.id, updated, "Update aturan alokasi/profil ${updated.name}")
                editingResident = null
            }
        )
    }
}

@Composable
private fun EditResidentAllocationDialog(
    resident: Resident,
    onDismiss: () -> Unit,
    onSave: (Resident) -> Unit
) {
    var role by remember { mutableStateOf(resident.role) }
    var multiplier by remember { mutableStateOf(resident.billingMultiplier.toString()) }
    var exemptPatrol by remember { mutableStateOf(resident.exemptFromPatrol) }
    var exemptJimpitan by remember { mutableStateOf(resident.exemptFromJimpitan) }
    var exemptIncidental by remember { mutableStateOf(resident.exemptFromIncidental) }
    var allocMode by remember { mutableStateOf(resident.feeAllocation ?: FundCalculationEngine.getResidentFeeAllocation(resident, WargaRepository.currentYearMonth())) }
    var effectivePeriod by remember { mutableStateOf(WargaRepository.currentYearMonth()) }
    var effectiveMode by remember { mutableStateOf(AllocationEffectiveMode.MULAI_BULAN_INI) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pengaturan ${resident.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Peran Utama:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(ResidentRole.WARGA, ResidentRole.KETUA_GANG, ResidentRole.BENDAHARA, ResidentRole.SATPAM, ResidentRole.ADMIN).forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
                    }
                }
                OutlinedTextField(
                    value = multiplier,
                    onValueChange = { multiplier = it.filter { c -> c.isDigit() } },
                    label = { Text("Multiplier Tagihan") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = exemptPatrol, onCheckedChange = { exemptPatrol = it })
                    Text("Bebas Ronda")
                    Checkbox(checked = exemptJimpitan, onCheckedChange = { exemptJimpitan = it })
                    Text("Bebas Jimpitan")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = exemptIncidental, onCheckedChange = { exemptIncidental = it })
                    Text("Bebas Tagihan Insidental")
                }
                HorizontalDivider()
                Text("Alokasi Kas per Warga ($effectivePeriod):", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FeeAllocationMode.entries.forEach { m ->
                        FilterChip(selected = allocMode == m, onClick = { allocMode = m }, label = { Text(m.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        AllocationEffectiveMode.MULAI_BULAN_INI to "Mulai Bulan Ini",
                        AllocationEffectiveMode.KHUSUS_SATU_BULAN to "1 Bulan Saja",
                        AllocationEffectiveMode.BERLAKU_KE_DEPAN to "Selamanya"
                    ).forEach { (em, lbl) ->
                        FilterChip(selected = effectiveMode == em, onClick = { effectiveMode = em }, label = { Text(lbl) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val prevRule = FundCalculationEngine.getResidentFeeAllocation(resident, effectivePeriod)
                val newEntry = ResidentFeeAllocationEntry(
                    effectiveFrom = effectivePeriod,
                    effectiveUntil = if (effectiveMode == AllocationEffectiveMode.KHUSUS_SATU_BULAN) effectivePeriod else null,
                    allocation = allocMode,
                    fallbackAllocation = if (effectiveMode == AllocationEffectiveMode.KHUSUS_SATU_BULAN) prevRule else null,
                    mode = effectiveMode
                )
                onSave(
                    resident.copy(
                        role = role,
                        roles = listOf(role),
                        billingMultiplier = (multiplier.toIntOrNull() ?: 1).coerceAtLeast(1),
                        exemptFromPatrol = exemptPatrol,
                        exemptFromJimpitan = exemptJimpitan,
                        exemptFromIncidental = exemptIncidental,
                        feeAllocation = allocMode,
                        feeAllocationHistory = resident.feeAllocationHistory + newEntry
                    )
                )
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun AssetManagementScreen(state: WargaUiState, viewModel: MainViewModel) {
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, modifier = Modifier.testTag("add_asset_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah Aset")
            }
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.assets.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada Inventaris Aset", "Catat aset milik cluster seperti tenda, HT, CCTV, atau kursi.") }
            } else {
                items(state.assets, key = { it.id }) { a ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = { Text("${a.name} (${a.quantity} unit)", fontWeight = FontWeight.Bold) },
                            supportingContent = { Text("${a.category} • ${if (a.borrowable) "Bisa Dipinjam" else "Inventaris Tetap"}") },
                            trailingContent = { StatusPill(a.condition.label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer) }
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Perlengkapan") }
        var qty by remember { mutableStateOf("1") }
        var cond by remember { mutableStateOf(AssetCondition.BAIK) }
        var borrowable by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Tambah Aset Cluster") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Aset") }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Kategori") }, singleLine = true)
                    OutlinedTextField(value = qty, onValueChange = { qty = it.filter { c -> c.isDigit() } }, label = { Text("Jumlah") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AssetCondition.entries.forEach { c -> FilterChip(selected = cond == c, onClick = { cond = c }, label = { Text(c.label) }) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = borrowable, onCheckedChange = { borrowable = it })
                        Text("Dapat Dipinjam Warga")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = "ast-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord("assets", id, AssetItem(id, name, cat, qty.toIntOrNull() ?: 1, cond, borrowable), "Tambah aset $name")
                    showAdd = false
                }, enabled = name.isNotBlank()) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun PanitiaManagementScreen(state: WargaUiState, viewModel: MainViewModel) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Penunjukan Panitia Pemilihan Umum", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(state.residents.filter { it.status == ResidentStatus.AKTIF }, key = { it.id }) { res ->
            val isPanitia = res.isPanitia
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(res.name, fontWeight = FontWeight.Bold)
                        Text("${res.address} • ${res.role.label}", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = isPanitia,
                        onCheckedChange = { checked ->
                            val newRoles = if (checked) (res.roles + ResidentRole.PANITIA_PEMILU).distinct() else res.roles - ResidentRole.PANITIA_PEMILU
                            viewModel.saveCollectionRecord(
                                "residents",
                                res.id,
                                res.copy(roles = newRoles.ifEmpty { listOf(ResidentRole.WARGA) }),
                                if (checked) "Tunjuk ${res.name} sebagai Panitia Pemilu" else "Cabut peran Panitia Pemilu ${res.name}"
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun GuestAndSecurityScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var tab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, modifier = Modifier.testTag("add_security_or_guest_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah Laporan")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Laporan Tamu") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Laporan Keamanan") })
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (tab == 0) {
                    items(state.guestReports, key = { it.id }) { g ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${g.guestName} (${g.guestCount} orang)", fontWeight = FontWeight.Bold)
                                    StatusPill(g.status.label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                                Text("Tujuan: Rumah ${g.residentName} • Plat: ${g.vehiclePlate.ifBlank { "-" }} • ${g.visitDate}")
                            }
                        }
                    }
                } else {
                    items(state.securityReports, key = { it.id }) { s ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.title, fontWeight = FontWeight.Bold)
                                    StatusPill(s.urgency, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                                }
                                Text(s.description)
                                Text("Pelapor: ${s.reporterName} • Status: ${s.status}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var nameOrTitle by remember { mutableStateOf("") }
        var detail by remember { mutableStateOf("") }
        var urgency by remember { mutableStateOf("Sedang") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(if (tab == 0) "Catat Tamu Berkunjung" else "Buat Laporan Keamanan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameOrTitle, onValueChange = { nameOrTitle = it }, label = { Text(if (tab == 0) "Nama Tamu" else "Judul Kejadian") }, singleLine = true)
                    OutlinedTextField(value = detail, onValueChange = { detail = it }, label = { Text(if (tab == 0) "Plat Kendaraan / Keperluan" else "Kronologi Singkat") })
                    if (tab == 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("Rendah", "Sedang", "Tinggi", "Kritis").forEach { u -> FilterChip(selected = urgency == u, onClick = { urgency = u }, label = { Text(u) }) }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (tab == 0) {
                        val id = "gst-${UUID.randomUUID().toString().take(8)}"
                        viewModel.saveCollectionRecord("guest_reports", id, GuestReport(id, user.id, user.name, nameOrTitle, 1, detail, detail, WargaRepository.todayIso(), GuestStatus.TIBA), "Catat tamu $nameOrTitle")
                    } else {
                        val id = "sec-${UUID.randomUUID().toString().take(8)}"
                        viewModel.saveCollectionRecord("security_reports", id, SecurityReport(id, user.id, user.name, nameOrTitle, detail, urgency, "", "Dilaporkan", null, WargaRepository.nowIso()), "Laporan keamanan $nameOrTitle")
                    }
                    showAdd = false
                }, enabled = nameOrTitle.isNotBlank()) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun AuditLogsScreen(state: WargaUiState) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.auditLogs.isEmpty()) {
            item { EmptyStateIllustration("Belum Ada Log Audit", "Setiap aktivitas CREATE, UPDATE, DELETE, VALIDATE, APPROVE, REJECT tercatat di sini.", showArtwork = false) }
        } else {
            items(state.auditLogs, key = { it.id }) { log ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.summary, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            StatusPill(log.action.raw, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Text("${log.actorName} • ${log.entityType} • ${log.createdAt}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun QrScannerScreen(state: WargaUiState, viewModel: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var scannedCode by remember { mutableStateOf<String?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!hasPermission) {
            EmptyStateIllustration("Izin Kamera Diperlukan", "Aktifkan kamera untuk memindai QR Kartu Warga Digital di gerbang cluster.", showArtwork = false)
            Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }, modifier = Modifier.fillMaxWidth()) {
                Text("Izinkan Akses Kamera")
            }
        } else {
            val previewView = remember { PreviewView(context) }
            val executor = remember { Executors.newSingleThreadExecutor() }
            DisposableEffect(lifecycleOwner) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    val scanner = BarcodeScanning.getClient()
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(executor) { imageProxy ->
                        @Suppress("UnsafeOptInUsageError")
                        val mediaImage = imageProxy.image
                        if (mediaImage != null) {
                            val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                            scanner.process(input)
                                .addOnSuccessListener { barcodes ->
                                    barcodes.firstOrNull()?.rawValue?.let { raw ->
                                        if (scannedCode != raw) {
                                            scannedCode = raw
                                            viewModel.showMessage("QR Terverifikasi: $raw")
                                        }
                                    }
                                }
                                .addOnCompleteListener { imageProxy.close() }
                        } else {
                            imageProxy.close()
                        }
                    }
                    runCatching {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                    }
                }, ContextCompat.getMainExecutor(context))
                onDispose { executor.shutdown() }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
            }
            if (scannedCode != null) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Hasil Pindai Terverifikasi:", fontWeight = FontWeight.Bold)
                        Text(scannedCode!!)
                        if (state.settings.gateSettings.enabled) {
                            Text("Webhook Gerbang: ${state.settings.gateSettings.gateName} siap dipicu.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
