package com.example.ui.screens.patrol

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
import com.example.core.domain.JimpitanWindowValidator
import com.example.core.model.*
import com.example.data.WargaRepository
import com.example.ui.MainViewModel
import com.example.ui.WargaUiState
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.StatusPill
import java.util.Calendar
import java.util.UUID

@Composable
fun PatrolScheduleScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var showCreateSchedule by remember { mutableStateOf(false) }
    var showRefundDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (user.isManagement) {
                FloatingActionButton(onClick = { showCreateSchedule = true }, modifier = Modifier.testTag("generate_patrol_fab")) {
                    Icon(Icons.Filled.Add, contentDescription = "Buat Jadwal Ronda")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Kebijakan Ronda Minggu Ke-5 Aktif", fontWeight = FontWeight.Bold)
                        Text(state.settings.patrolInfoSettings.fifthWeekPolicy.label, style = MaterialTheme.typography.titleSmall)
                        Text(state.settings.patrolInfoSettings.fifthWeekPolicy.description, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { showRefundDialog = true }) {
                            Text("Ajukan Klaim Refund Ronda")
                        }
                    }
                }
            }

            if (state.patrolSchedules.isEmpty()) {
                item {
                    EmptyStateIllustration("Belum Ada Jadwal Ronda", "Pengurus dapat membuat rotasi jadwal regu ronda Regu A-D.")
                }
            } else {
                items(state.patrolSchedules, key = { it.id }) { sched ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${sched.groupName} • ${sched.date}", fontWeight = FontWeight.Bold)
                                StatusPill(
                                    label = "Minggu ke-${sched.weekOfMonth}",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            if (sched.volunteerIds.isNotEmpty()) {
                                Text("Relawan pengganti: ${sched.volunteerIds.size} warga", style = MaterialTheme.typography.bodySmall)
                            }
                            val residentMap = state.residents.associateBy { it.id }
                            sched.attendances.forEach { (resId, att) ->
                                val resName = residentMap[resId]?.name ?: resId
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(resName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                    if (user.isManagement || user.isSatpam) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            listOf(
                                                PatrolAttendanceStatus.HADIR to "Hadir",
                                                PatrolAttendanceStatus.IZIN to "Izin",
                                                PatrolAttendanceStatus.ALPHA to "Alpha"
                                            ).forEach { (st, lbl) ->
                                                FilterChip(
                                                    selected = att == st,
                                                    onClick = { viewModel.updatePatrolAttendance(sched, resId, st) },
                                                    label = { Text(lbl) }
                                                )
                                            }
                                        }
                                    } else {
                                        StatusPill(att.label, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (user.id !in sched.attendances.keys && user.id !in sched.volunteerIds) {
                                OutlinedButton(onClick = {
                                    val updated = sched.copy(volunteerIds = sched.volunteerIds + user.id)
                                    viewModel.saveCollectionRecord("patrol_schedule", updated.id, updated, "Daftar relawan ronda ${sched.date}")
                                }) {
                                    Text("Daftar Sebagai Relawan Pengganti")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSchedule) {
        var date by remember { mutableStateOf(WargaRepository.todayIso()) }
        var groupName by remember { mutableStateOf("Regu A") }
        var weekOfMonth by remember { mutableStateOf("1") }
        AlertDialog(
            onDismissRequest = { showCreateSchedule = false },
            title = { Text("Generate Jadwal Ronda") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Tanggal (YYYY-MM-DD)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Regu A", "Regu B", "Regu C", "Regu D").forEach { g ->
                            FilterChip(selected = groupName == g, onClick = { groupName = g }, label = { Text(g) })
                        }
                    }
                    OutlinedTextField(
                        value = weekOfMonth,
                        onValueChange = { weekOfMonth = it.filter { c -> c.isDigit() } },
                        label = { Text("Minggu ke- (1-5)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val activeResidents = state.residents.filter { it.status == ResidentStatus.AKTIF && !it.exemptFromPatrol }
                    val attendances = activeResidents.associate { it.id to PatrolAttendanceStatus.BELUM_DIKONFIRMASI }
                    val id = "pat-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord(
                        "patrol_schedule",
                        id,
                        PatrolSchedule(
                            id = id,
                            date = date,
                            groupId = groupName.lowercase().replace(" ", "_"),
                            groupName = groupName,
                            weekOfMonth = (weekOfMonth.toIntOrNull() ?: 1).coerceIn(1, 5),
                            attendances = attendances
                        ),
                        "Buat jadwal ronda $groupName ($date)"
                    )
                    showCreateSchedule = false
                }) { Text("Buat Jadwal") }
            },
            dismissButton = { TextButton(onClick = { showCreateSchedule = false }) { Text("Batal") } }
        )
    }

    if (showRefundDialog) {
        var date by remember { mutableStateOf(WargaRepository.todayIso()) }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRefundDialog = false },
            title = { Text("Klaim Refund Denda Ronda") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Tanggal Ronda") }, singleLine = true)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Alasan / Bukti Pengganti") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = "ref-${UUID.randomUUID().toString().take(8)}"
                    viewModel.saveCollectionRecord(
                        "refund_requests",
                        id,
                        RefundRequest(
                            id = id,
                            residentId = user.id,
                            residentName = user.name,
                            date = date,
                            amount = state.settings.patrolInfoSettings.defaultFineAmount,
                            reason = reason
                        ),
                        "Ajukan refund ronda"
                    )
                    showRefundDialog = false
                }) { Text("Kirim Klaim") }
            },
            dismissButton = { TextButton(onClick = { showRefundDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun JimpitanScreen(state: WargaUiState, viewModel: MainViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val today = WargaRepository.todayIso()
    val cal = Calendar.getInstance()
    val curHour = cal.get(Calendar.HOUR_OF_DAY)
    val curMinute = cal.get(Calendar.MINUTE)
    val activeSchedule = state.patrolSchedules.firstOrNull { it.date == today } ?: state.patrolSchedules.firstOrNull()

    val windowStatus = JimpitanWindowValidator.validateDirectInputWindow(
        scheduleDate = activeSchedule?.date.orEmpty(),
        currentDate = today,
        currentHour = curHour,
        currentMinute = curMinute,
        deadlineHour = state.settings.patrolInfoSettings.jimpitanDeadlineHour,
        deadlineMinute = state.settings.patrolInfoSettings.jimpitanDeadlineMinute
    )

    var selectedDate by remember { mutableStateOf(activeSchedule?.date ?: today) }
    var nominalText by remember { mutableStateOf(state.settings.patrolInfoSettings.jimpitanNominal.toString()) }
    var stars by remember { mutableIntStateOf(5) }
    var isMonthlyAdvance by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Input Langsung") }, modifier = Modifier.testTag("tab_jimpitan_direct"))
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Input Susulan") }, modifier = Modifier.testTag("tab_jimpitan_susulan"))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedTab == 0 && !windowStatus.isDirectInputAllowed) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (selectedTab == 0) "Validasi Jendela Waktu Jimpitan" else "Mode Input Susulan Aktif",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (selectedTab == 0) windowStatus.reasonMessage else "Gunakan Input Susulan untuk setoran di luar waktu H s.d. H+1 pukul 05:30 WIB.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (selectedTab == 0 && !windowStatus.isDirectInputAllowed) {
                            Button(onClick = { selectedTab = 1 }) { Text("Pindah ke Tab Input Susulan") }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selectedTab == 1) {
                        OutlinedTextField(value = selectedDate, onValueChange = { selectedDate = it }, label = { Text("Tanggal Ronda (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(
                        value = nominalText,
                        onValueChange = { nominalText = it.filter { c -> c.isDigit() } },
                        label = { Text("Nominal Jimpitan (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Bintang Kebersihan/Partisipasi: $stars")
                        Slider(value = stars.toFloat(), onValueChange = { stars = it.toInt() }, valueRange = 1f..5f, steps = 3, modifier = Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isMonthlyAdvance, onCheckedChange = { isMonthlyAdvance = it })
                        Text("Catat sebagai pembayaran di muka (tampil normal di sini)")
                    }
                }
            }

            val eligibleResidents = state.residents.filter { it.status == ResidentStatus.AKTIF && !it.exemptFromJimpitan }
            if (eligibleResidents.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada Daftar Rumah", "Warga aktif non-pengecualian jimpitan tampil di sini.") }
            } else {
                items(eligibleResidents, key = { it.id }) { res ->
                    val inputEnabled = selectedTab == 1 || windowStatus.isDirectInputAllowed
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(res.name, fontWeight = FontWeight.Bold)
                                Text(res.address, style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = {
                                    val mode = when {
                                        isMonthlyAdvance -> JimpitanEntryMode.MONTHLY_ADVANCE
                                        selectedTab == 1 -> JimpitanEntryMode.SUSULAN
                                        else -> JimpitanEntryMode.DIRECT
                                    }
                                    viewModel.submitJimpitan(
                                        resident = res,
                                        date = if (selectedTab == 0) (activeSchedule?.date ?: today) else selectedDate,
                                        amount = nominalText.toLongOrNull() ?: state.settings.patrolInfoSettings.jimpitanNominal,
                                        stars = stars,
                                        mode = mode
                                    )
                                },
                                enabled = inputEnabled,
                                modifier = Modifier.testTag("jimpitan_collect_${res.id}")
                            ) {
                                Text("Catat")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PatrolHistoryAndReviewScreen(state: WargaUiState) {
    val totalJimpitan = state.jimpitanHistory.sumOf { it.amount }
    val totalHadir = state.patrolSchedules.sumOf { s -> s.attendances.values.count { it == PatrolAttendanceStatus.HADIR } }
    val totalAlpha = state.patrolSchedules.sumOf { s -> s.attendances.values.count { it == PatrolAttendanceStatus.ALPHA } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Statistik Ronda & Jimpitan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Total Hadir: $totalHadir • Total Alpha: $totalAlpha")
                    Text("Akumulasi Jimpitan: ${CurrencyAndDateUtils.formatRupiah(totalJimpitan)}", fontWeight = FontWeight.Bold)
                }
            }
        }
        items(state.jimpitanHistory, key = { it.id }) { jim ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(jim.residentName, fontWeight = FontWeight.Bold)
                        Text("${jim.date} • ${jim.entryMode.label} • ★${jim.stars}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(CurrencyAndDateUtils.formatRupiah(jim.amount), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
