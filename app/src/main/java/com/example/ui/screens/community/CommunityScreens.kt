package com.example.ui.screens.community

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
import java.util.UUID

@Composable
fun CooperativeScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, modifier = Modifier.testTag("add_coop_product_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah Produk Koperasi")
            }
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.cooperativeProducts.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada Produk Koperasi", "Katalog usaha dan produk koperasi warga akan tampil di sini.") }
            } else {
                items(state.cooperativeProducts, key = { it.id }) { prod ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prod.name, fontWeight = FontWeight.Bold)
                                Text("${prod.category} • Stok: ${prod.stock} • Penjual: ${prod.sellerName}", style = MaterialTheme.typography.bodySmall)
                                Text(CurrencyAndDateUtils.formatRupiah(prod.price), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Button(
                                onClick = {
                                    if (prod.stock > 0) {
                                        val txId = "ctx-${UUID.randomUUID().toString().take(8)}"
                                        viewModel.saveCollectionRecord("cooperative_products", prod.id, prod.copy(stock = prod.stock - 1), "Beli ${prod.name}")
                                        viewModel.saveCollectionRecord(
                                            "cooperative_transactions",
                                            txId,
                                            CooperativeTransaction(txId, prod.id, prod.name, user.id, user.name, 1, prod.price, WargaRepository.todayIso()),
                                            "Transaksi koperasi ${prod.name}"
                                        )
                                    }
                                },
                                enabled = prod.stock > 0
                            ) { Text("Beli") }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Sembako") }
        var price by remember { mutableStateOf("") }
        var stock by remember { mutableStateOf("10") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Tambah Produk Koperasi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Produk") }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Kategori") }, singleLine = true)
                    OutlinedTextField(value = price, onValueChange = { price = it.filter { c -> c.isDigit() } }, label = { Text("Harga (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = stock, onValueChange = { stock = it.filter { c -> c.isDigit() } }, label = { Text("Stok") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = "prd-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord("cooperative_products", id, CooperativeProduct(id, name, cat, price.toLongOrNull() ?: 0L, stock.toIntOrNull() ?: 1, user.name), "Tambah produk $name")
                    showAdd = false
                }, enabled = name.isNotBlank() && (price.toLongOrNull() ?: 0L) > 0L) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun AwardsLeaderboardScreen(state: WargaUiState) {
    val ranked = remember(state.residents) {
        state.residents.filter { it.status == ResidentStatus.AKTIF }.sortedByDescending { it.points }
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Papan Peringkat Warga Terbaik", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Poin diperoleh dari kehadiran ronda, bayar iuran tepat waktu, donasi, polling, kerja bakti, dan bank sampah.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (ranked.isEmpty()) {
            item { EmptyStateIllustration("Belum Ada Peringkat", "Poin kontribusi warga akan muncul di sini.") }
        } else {
            items(ranked.mapIndexed { idx, res -> idx + 1 to res }, key = { it.second.id }) { (rank, res) ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            StatusPill(
                                label = if (rank <= 3) "Juara #$rank" else "#$rank",
                                containerColor = if (rank <= 3) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (rank <= 3) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column {
                                Text(res.name, fontWeight = FontWeight.Bold)
                                Text(res.address, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text("${res.points} Poin", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun AnnouncementsScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (user.isManagement || user.isViewOnlyLeadership) {
                FloatingActionButton(onClick = { showCreate = true }, modifier = Modifier.testTag("add_announcement_fab")) {
                    Icon(Icons.Filled.Add, contentDescription = "Buat Pengumuman")
                }
            }
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.announcements.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada Pengumuman", "Pengumuman resmi dan notifikasi cluster akan tampil di sini.") }
            } else {
                items(state.announcements, key = { it.id }) { ann ->
                    val acked = user.id in ann.acknowledgedBy
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ann.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                StatusPill(ann.category, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                            Text(ann.content)
                            Text("Oleh ${ann.authorName} • Dibaca ${ann.acknowledgedBy.size} warga", style = MaterialTheme.typography.bodySmall)
                            if (!acked) {
                                OutlinedButton(onClick = {
                                    viewModel.saveCollectionRecord(
                                        "announcements",
                                        ann.id,
                                        ann.copy(acknowledgedBy = (ann.acknowledgedBy + user.id).distinct()),
                                        "Konfirmasi baca pengumuman ${ann.title}"
                                    )
                                }) { Text("Konfirmasi Sudah Membaca") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Umum") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Terbitkan Pengumuman") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Kategori") }, singleLine = true)
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Isi Pengumuman") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = "ann-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord("announcements", id, Announcement(id, title, content, cat, "Normal", user.name, emptyList(), false, WargaRepository.nowIso()), "Terbitkan pengumuman $title")
                    showCreate = false
                }, enabled = title.isNotBlank() && content.isNotBlank()) { Text("Kirim") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun EventsScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (user.isManagement) {
                FloatingActionButton(onClick = { showCreate = true }, modifier = Modifier.testTag("add_event_fab")) {
                    Icon(Icons.Filled.Add, contentDescription = "Tambah Agenda")
                }
            }
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.events.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada Agenda Kegiatan", "Jadwal kerja bakti, rapat warga, dan acara cluster tampil di sini.") }
            } else {
                items(state.events, key = { it.id }) { ev ->
                    val myRsvp = ev.rsvpMap[user.id]
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(ev.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${ev.date} ${ev.time} • Lokasi: ${ev.location}", style = MaterialTheme.typography.bodySmall)
                            if (ev.description.isNotBlank()) Text(ev.description)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Hadir", "Mungkin", "Tidak Hadir").forEach { status ->
                                    FilterChip(
                                        selected = myRsvp == status,
                                        onClick = {
                                            viewModel.saveCollectionRecord("events", ev.id, ev.copy(rsvpMap = ev.rsvpMap + (user.id to status)), "RSVP ${ev.title}: $status")
                                        },
                                        label = { Text(status) }
                                    )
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
        var date by remember { mutableStateOf(WargaRepository.todayIso()) }
        var loc by remember { mutableStateOf("Balai Warga") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Tambah Agenda Cluster") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nama Kegiatan") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Tanggal") }, singleLine = true)
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("Lokasi") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = "evt-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord("events", id, ClusterEvent(id, title, "", date, "08:00", loc, emptyMap(), "", user.name), "Tambah agenda $title")
                    showCreate = false
                }, enabled = title.isNotBlank()) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun WorkProgramsScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (user.isManagement) {
                FloatingActionButton(onClick = { showCreate = true }, modifier = Modifier.testTag("add_proker_fab")) {
                    Icon(Icons.Filled.Add, contentDescription = "Tambah Program Kerja")
                }
            }
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.workPrograms.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada Program Kerja", "Matriks mingguan W1-W5, alasan pergeseran, dan progres anggaran proker tampil di sini.") }
            } else {
                items(state.workPrograms, key = { it.id }) { wp ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(wp.title, fontWeight = FontWeight.Bold)
                                StatusPill(wp.status, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                            Text("Periode: ${wp.tenurePeriod} • PIC: ${wp.pic} • Pos: ${wp.targetFund}", style = MaterialTheme.typography.bodySmall)
                            Text("Anggaran: ${CurrencyAndDateUtils.formatRupiah(wp.plannedBudget)} | Realisasi: ${CurrencyAndDateUtils.formatRupiah(wp.actualBudget)}")
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                (1..5).forEach { w ->
                                    val wKey = "${WargaRepository.currentYearMonth()}-W$w"
                                    val wState = wp.weeklySchedule[wKey] ?: "-"
                                    FilterChip(
                                        selected = wState == "Selesai",
                                        onClick = {
                                            if (user.isManagement) {
                                                val next = when (wState) {
                                                    "-" -> "Terjadwal"
                                                    "Terjadwal" -> "Selesai"
                                                    "Selesai" -> "Digeser"
                                                    else -> "-"
                                                }
                                                viewModel.saveCollectionRecord("work_programs", wp.id, wp.copy(weeklySchedule = wp.weeklySchedule + (wKey to next)), "Update jadwal proker $wKey")
                                            }
                                        },
                                        label = { Text("W$w:$wState") }
                                    )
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
        var pic by remember { mutableStateOf(user.name) }
        var budget by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Tambah Program Kerja") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nama Program Kerja") }, singleLine = true)
                    OutlinedTextField(value = pic, onValueChange = { pic = it }, label = { Text("Penanggung Jawab") }, singleLine = true)
                    OutlinedTextField(value = budget, onValueChange = { budget = it.filter { c -> c.isDigit() } }, label = { Text("Rencana Anggaran (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = "wp-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord("work_programs", id, WorkProgram(id, state.settings.tenurePeriod, title, "", pic, FundNames.KAS_GANG, budget.toLongOrNull() ?: 0L, 0L, emptyMap(), emptyList(), "Berjalan"), "Tambah proker $title")
                    showCreate = false
                }, enabled = title.isNotBlank()) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun PollingScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (user.isManagement) {
                FloatingActionButton(onClick = { showCreate = true }, modifier = Modifier.testTag("add_poll_fab")) {
                    Icon(Icons.Filled.Add, contentDescription = "Buat Polling")
                }
            }
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.polls.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada Polling", "Voting keputusan warga termasuk polling bertingkat tampil di sini.") }
            } else {
                items(state.polls, key = { it.id }) { poll ->
                    val myVote = poll.votes[user.id]
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(poll.question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Batas akhir: ${poll.endDate} • Total suara: ${poll.votes.size}", style = MaterialTheme.typography.bodySmall)
                            poll.options.forEach { opt ->
                                val count = poll.votes.values.count { it == opt.id }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.saveCollectionRecord("polls", poll.id, poll.copy(votes = poll.votes + (user.id to opt.id)), "Vote polling ${poll.question}")
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("${if (myVote == opt.id) "✓ " else ""}${opt.label} ($count suara)")
                                }
                            }
                            if (poll.isTiered && myVote != null && poll.followUpOptions.isNotEmpty()) {
                                HorizontalDivider()
                                Text("Opsi Lanjutan:", style = MaterialTheme.typography.labelLarge)
                                val myFollow = poll.followUpVotes[user.id]
                                poll.followUpOptions.forEach { fopt ->
                                    val cnt = poll.followUpVotes.values.count { it == fopt.id }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.saveCollectionRecord("polls", poll.id, poll.copy(followUpVotes = poll.followUpVotes + (user.id to fopt.id)), "Vote lanjutan ${poll.question}")
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("${if (myFollow == fopt.id) "✓ " else ""}${fopt.label} ($cnt)")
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
        var q by remember { mutableStateOf("") }
        var opt1 by remember { mutableStateOf("Setuju") }
        var opt2 by remember { mutableStateOf("Tidak Setuju") }
        var endDate by remember { mutableStateOf(WargaRepository.todayIso()) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Buat Polling Warga") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = q, onValueChange = { q = it }, label = { Text("Pertanyaan Polling") })
                    OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("Opsi 1") }, singleLine = true)
                    OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("Opsi 2") }, singleLine = true)
                    OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("Tanggal Berakhir") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = "pol-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord(
                        "polls",
                        id,
                        Poll(id, q, "", endDate, false, listOf(PollOption("o1", opt1), PollOption("o2", opt2))),
                        "Buat polling $q"
                    )
                    showCreate = false
                }, enabled = q.isNotBlank()) { Text("Terbitkan") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun DocumentsScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (user.isManagement) {
                FloatingActionButton(onClick = { showAdd = true }, modifier = Modifier.testTag("add_doc_fab")) {
                    Icon(Icons.Filled.Add, contentDescription = "Tambah Dokumen")
                }
            }
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.documents.isEmpty()) {
                item { EmptyStateIllustration("Pusat Dokumen Kosong", "Arsip peraturan cluster, AD/ART, dan notulensi rapat tersimpan di sini.") }
            } else {
                items(state.documents, key = { it.id }) { doc ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = { Text(doc.title, fontWeight = FontWeight.Bold) },
                            supportingContent = { Text("${doc.category} • ${doc.description}\n${doc.publishedAt}") },
                            leadingContent = { Icon(Icons.Filled.Description, contentDescription = null) }
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Peraturan") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Arsipkan Dokumen Cluster") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Dokumen") }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Kategori") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Ringkasan") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = "doc-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord("cluster_documents", id, ClusterDocument(id, title, cat, desc, "", WargaRepository.todayIso()), "Tambah dokumen $title")
                    showAdd = false
                }, enabled = title.isNotBlank()) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Batal") } }
        )
    }
}
