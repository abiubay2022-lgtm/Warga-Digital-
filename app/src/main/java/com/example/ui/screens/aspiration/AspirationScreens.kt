package com.example.ui.screens.aspiration

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.domain.CurrencyAndDateUtils
import com.example.core.model.*
import com.example.data.WargaRepository
import com.example.ui.MainViewModel
import com.example.ui.WargaUiState
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.StatusPill
import com.google.android.gms.location.LocationServices
import java.util.UUID

@Composable
fun ElectionAndArchiveScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    val activeElection = state.elections.firstOrNull { it.phase != ElectionPhase.SELESAI }
    var showCreateElection by remember { mutableStateOf(false) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            if (activeElection == null) {
                EmptyStateIllustration("Belum Ada Pemilihan Aktif", "Panitia Pemilihan Umum atau Pengurus dapat membuka pemilihan Ketua Gang & Bendahara.")
                if (user.isManagement || user.isPanitia) {
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { showCreateElection = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Buka Pemilihan Umum Baru")
                    }
                }
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(activeElection.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Periode: ${activeElection.tenurePeriod} • Tahap: ${activeElection.phase.label}")
                        if (user.isManagement || user.isPanitia) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ElectionPhase.entries.forEach { ph ->
                                    FilterChip(
                                        selected = activeElection.phase == ph,
                                        onClick = {
                                            viewModel.saveCollectionRecord("elections", activeElection.id, activeElection.copy(phase = ph), "Ubah tahap pemilu ke ${ph.label}")
                                        },
                                        label = { Text(ph.label) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeElection != null) {
            val noms = state.nominations.filter { it.electionId == activeElection.id }
            item { Text("Kandidat & Nominasi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(noms, key = { it.id }) { nom ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${nom.residentName} • Calon ${nom.position}", fontWeight = FontWeight.Bold)
                            StatusPill(nom.status.label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        if (nom.vision.isNotBlank()) Text("Visi: ${nom.vision}")
                        if (nom.residentId == user.id && nom.status == NominationStatus.MENUNGGU) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { viewModel.respondNomination(nom, true) }) { Text("Terima Pencalonan") }
                                OutlinedButton(
                                    onClick = { viewModel.respondNomination(nom, false) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) { Text("Tolak (Auto Denda)") }
                            }
                        }
                        if (activeElection.phase == ElectionPhase.VOTING && nom.status == NominationStatus.DITERIMA) {
                            val currentVotes = activeElection.votes[nom.position].orEmpty()
                            val myChoice = currentVotes[user.id]
                            Button(
                                onClick = {
                                    val updatedPosVotes = currentVotes + (user.id to nom.residentId)
                                    val updatedVotes = activeElection.votes + (nom.position to updatedPosVotes)
                                    viewModel.saveCollectionRecord("elections", activeElection.id, activeElection.copy(votes = updatedVotes), "Vote pemilu ${nom.position}")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (myChoice == nom.residentId) "✓ Pilihan Anda" else "Pilih ${nom.residentName}")
                            }
                        }
                    }
                }
            }
        }

        val archived = state.elections.filter { it.phase == ElectionPhase.SELESAI }
        if (archived.isNotEmpty()) {
            item { Text("Arsip Pemilu & SK Pengurus", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(archived, key = { it.id }) { arch ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("${arch.title} (${arch.tenurePeriod})", fontWeight = FontWeight.Bold)
                        Text("Nomor SK: ${arch.skNumber.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (showCreateElection) {
        var title by remember { mutableStateOf("Pemilihan Pengurus Periode ${state.settings.tenurePeriod}") }
        AlertDialog(
            onDismissRequest = { showCreateElection = false },
            title = { Text("Buka Pemilihan Umum") },
            text = { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Pemilihan") }) },
            confirmButton = {
                Button(onClick = {
                    val id = "elc-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord("elections", id, Election(id, title, state.settings.tenurePeriod, ElectionPhase.NOMINASI), "Buka pemilu $title")
                    showCreateElection = false
                }) { Text("Buat") }
            },
            dismissButton = { TextButton(onClick = { showCreateElection = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun InboxScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var tab by remember { mutableIntStateOf(0) }
    var showCompose by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showCompose = true }, modifier = Modifier.testTag("compose_message_fab")) {
                Icon(Icons.Filled.Edit, contentDescription = "Tulis Pesan Pribadi")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Pesan Pribadi") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Notifikasi") })
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tab == 0) {
                    val myMsgs = state.privateMessages.filter { it.senderId == user.id || it.receiverId == user.id }
                    if (myMsgs.isEmpty()) {
                        item { EmptyStateIllustration("Kotak Masuk Kosong", "Kirim pesan pribadi langsung ke warga atau pengurus.", showArtwork = false) }
                    } else {
                        items(myMsgs, key = { it.id }) { m ->
                            Card(onClick = { if (!m.isRead && m.receiverId == user.id) viewModel.markMessageRead(m) }, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${m.senderName} -> ${m.receiverName}", fontWeight = FontWeight.Bold)
                                        if (!m.isRead && m.receiverId == user.id) {
                                            StatusPill("Baru", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                    }
                                    if (m.subject.isNotBlank()) Text(m.subject, style = MaterialTheme.typography.titleSmall)
                                    Text(m.body)
                                }
                            }
                        }
                    }
                } else {
                    val myNotifs = state.notifications.filter { it.residentId == user.id }
                    if (myNotifs.isEmpty()) {
                        item { EmptyStateIllustration("Belum Ada Notifikasi", "Riwayat notifikasi sistem tampil di sini.", showArtwork = false) }
                    } else {
                        items(myNotifs, key = { it.id }) { n ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                ListItem(
                                    headlineContent = { Text(n.title, fontWeight = FontWeight.Bold) },
                                    supportingContent = { Text(n.body) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCompose) {
        val recipients = state.residents.filter { it.id != user.id && it.status == ResidentStatus.AKTIF }
        var selectedRecipient by remember { mutableStateOf(recipients.firstOrNull()) }
        var subject by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCompose = false },
            title = { Text("Kirim Pesan Pribadi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (recipients.isEmpty()) {
                        Text("Belum ada warga penerima lain.")
                    } else {
                        Text("Penerima: ${selectedRecipient?.name.orEmpty()}", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            recipients.take(3).forEach { r ->
                                FilterChip(selected = selectedRecipient?.id == r.id, onClick = { selectedRecipient = r }, label = { Text(r.name) })
                            }
                        }
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subjek") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Isi Pesan") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    selectedRecipient?.let { viewModel.sendPrivateMessage(it, subject, body) }
                    showCompose = false
                }, enabled = selectedRecipient != null && body.isNotBlank()) { Text("Kirim") }
            },
            dismissButton = { TextButton(onClick = { showCompose = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun SuggestionBoxScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }, modifier = Modifier.testTag("add_suggestion_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "Tulis Keluhan atau Saran")
            }
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.suggestions.isEmpty()) {
                item { EmptyStateIllustration("Kotak Saran Kosong", "Sampaikan aspirasi, keluhan, atau usulan perbaikan lingkungan Anda.") }
            } else {
                items(state.suggestions, key = { it.id }) { sug ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(sug.title, fontWeight = FontWeight.Bold)
                                StatusPill(sug.status.label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                            Text("${sug.residentName} • ${sug.category}", style = MaterialTheme.typography.bodySmall)
                            Text(sug.description)
                            sug.replies.forEach { rep ->
                                Text("Balasan (${rep.authorName}): ${rep.message}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (user.isManagement) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(SuggestionStatus.DIPROSES, SuggestionStatus.SELESAI, SuggestionStatus.DITOLAK).forEach { st ->
                                        FilterChip(selected = sug.status == st, onClick = {
                                            viewModel.saveCollectionRecord("suggestions", sug.id, sug.copy(status = st), "Update status aspirasi ${sug.title}")
                                        }, label = { Text(st.label) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Kirim Keluhan / Saran") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Detail Aspirasi") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = "sug-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord("suggestions", id, Suggestion(id, user.id, user.name, "Saran", title, desc, SuggestionStatus.TERKIRIM, emptyList(), WargaRepository.nowIso()), "Kirim saran $title")
                    showCreate = false
                }, enabled = title.isNotBlank() && desc.isNotBlank()) { Text("Kirim") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun PanicAndContactsScreen(state: WargaUiState, viewModel: MainViewModel) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf(PanicCategory.OTHER) }
    var useGps by remember { mutableStateOf(true) }

    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val client = LocationServices.getFusedLocationProviderClient(context)
            runCatching {
                client.lastLocation.addOnSuccessListener { loc ->
                    viewModel.triggerPanic(selectedCategory, loc?.latitude, loc?.longitude)
                }.addOnFailureListener {
                    viewModel.triggerPanic(selectedCategory, null, null)
                }
            }.onFailure { viewModel.triggerPanic(selectedCategory, null, null) }
        } else {
            viewModel.triggerPanic(selectedCategory, null, null)
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pusat Darurat & Panic Button", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    Text("Pilih jenis darurat lalu tekan tombol merah untuk membunyikan peringatan real-time ke warga, satpam, dan pengurus.")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PanicCategory.entries.forEach { cat ->
                            FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat.label) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = useGps, onCheckedChange = { useGps = it })
                        Text("Sertakan koordinat GPS terkini")
                    }
                    Button(
                        onClick = {
                            if (useGps && ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                                locLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            } else if (useGps) {
                                val client = LocationServices.getFusedLocationProviderClient(context)
                                runCatching {
                                    client.lastLocation.addOnSuccessListener { loc ->
                                        viewModel.triggerPanic(selectedCategory, loc?.latitude, loc?.longitude)
                                    }.addOnFailureListener { viewModel.triggerPanic(selectedCategory, null, null) }
                                }.onFailure { viewModel.triggerPanic(selectedCategory, null, null) }
                            } else {
                                viewModel.triggerPanic(selectedCategory, null, null)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(56.dp).testTag("trigger_panic_button")
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("KIRIM SINYAL DARURAT SEKARANG", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (state.panicAlerts.isNotEmpty()) {
            item { Text("Riwayat Sinyal Darurat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(state.panicAlerts, key = { it.id }) { alert ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${alert.category.label} • ${alert.residentName}", fontWeight = FontWeight.Bold)
                            Text("${alert.address} • ${alert.createdAt}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (alert.status == "Aktif") {
                            Button(onClick = { viewModel.resolvePanic(alert) }) { Text("Selesai") }
                        } else {
                            StatusPill(alert.status, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        }

        item { Text("Nomor Darurat Cluster & Sekitar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (state.emergencyContacts.isEmpty()) {
            item { EmptyStateIllustration("Belum Ada Nomor Darurat", "Tambahkan kontak Pos Satpam, Ambulans, Damkar, dan Polsek setempat.", showArtwork = false) }
        } else {
            items(state.emergencyContacts, key = { it.id }) { c ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text(c.name, fontWeight = FontWeight.Bold) },
                        supportingContent = { Text("${c.category} • ${c.phone}") }
                    )
                }
            }
        }
    }
}
