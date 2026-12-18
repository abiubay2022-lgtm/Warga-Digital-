package com.example.ui.screens.finance

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import java.io.File
import java.util.UUID

@Composable
fun ExpenseManagementScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                modifier = Modifier.testTag("add_expense_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Ajukan Pengeluaran")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.expenses.isEmpty()) {
                item {
                    EmptyStateIllustration("Belum Ada Pengeluaran", "Pengajuan belanja/operasional kas akan tampil di sini.")
                }
            } else {
                items(state.expenses, key = { it.id }) { exp ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(exp.title, fontWeight = FontWeight.Bold)
                                Text(CurrencyAndDateUtils.formatRupiah(exp.amount), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            }
                            Text("${exp.category} • Pos: ${exp.targetFund} • ${exp.date}", style = MaterialTheme.typography.bodySmall)
                            Text("Diajukan oleh: ${exp.requestedBy}", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(
                                    label = exp.status.label,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                if (user.isManagement && exp.status == ExpenseStatus.MENUNGGU_PERSETUJUAN) {
                                    Button(onClick = { viewModel.reviewExpense(exp, true) }) { Text("Setujui") }
                                    OutlinedButton(onClick = { viewModel.reviewExpense(exp, false, "Ditolak pengurus") }) { Text("Tolak") }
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
        var category by remember { mutableStateOf("Operasional") }
        var amount by remember { mutableStateOf("") }
        var targetFund by remember { mutableStateOf(FundNames.KAS_GANG) }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Ajukan Pengeluaran") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Keperluan") }, singleLine = true)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategori") }, singleLine = true)
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { c -> c.isDigit() } },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = targetFund, onValueChange = { targetFund = it }, label = { Text("Pos Sumber Dana") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Keterangan") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitExpense(title, category, amount.toLongOrNull() ?: 0L, targetFund, desc)
                        showCreate = false
                    },
                    enabled = title.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L
                ) { Text("Ajukan") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun CashFlowScreen(state: WargaUiState, viewModel: MainViewModel) {
    val user = state.currentUser ?: return
    var selectedFund by remember { mutableStateOf("Semua") }
    var showManualDialog by remember { mutableStateOf(false) }

    val funds = remember(state.fundReport.summaries) {
        listOf("Semua") + state.fundReport.summaries.map { it.fundName }
    }
    val filtered = remember(state.cashFlow, selectedFund) {
        if (selectedFund == "Semua") state.cashFlow else state.cashFlow.filter { it.targetFund == selectedFund }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (user.isManagement) {
                FloatingActionButton(onClick = { showManualDialog = true }, modifier = Modifier.testTag("add_cashflow_fab")) {
                    Icon(Icons.Filled.Add, contentDescription = "Catat Kas Manual")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ScrollableTabRow(selectedTabIndex = funds.indexOf(selectedFund).coerceAtLeast(0), edgePadding = 0.dp) {
                funds.forEach { fund ->
                    Tab(selected = selectedFund == fund, onClick = { selectedFund = fund }, text = { Text(fund) })
                }
            }
            if (filtered.isEmpty()) {
                EmptyStateIllustration("Buku Kas Kosong", "Mutasi pemasukan, pengeluaran, dan rekap jimpitan harian akan muncul di sini.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { cf ->
                        val isIncome = cf.type == "income"
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cf.description, fontWeight = FontWeight.SemiBold)
                                    Text("${cf.date} • ${cf.targetFund} • ${cf.category}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    (if (isIncome) "+ " else "- ") + CurrencyAndDateUtils.formatRupiah(cf.amount),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManualDialog) {
        var type by remember { mutableStateOf("income") }
        var category by remember { mutableStateOf("Kas Manual") }
        var desc by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var fund by remember { mutableStateOf(FundNames.KAS_GANG) }
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("Catat Mutasi Kas Manual") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "income", onClick = { type = "income" }, label = { Text("Pemasukan") })
                        FilterChip(selected = type == "expense", onClick = { type = "expense" }, label = { Text("Pengeluaran") })
                    }
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategori") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Deskripsi") }, singleLine = true)
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { c -> c.isDigit() } },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = fund, onValueChange = { fund = it }, label = { Text("Pos Dana") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveManualCashFlow(type, category, desc, amount.toLongOrNull() ?: 0L, fund)
                        showManualDialog = false
                    },
                    enabled = desc.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showManualDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun BudgetingScreen(state: WargaUiState, viewModel: MainViewModel) {
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, modifier = Modifier.testTag("add_budget_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah RAB")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.budgetItems.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada RAB", "Rencana Anggaran Biaya & perbandingan realisasi tampil di sini.") }
            } else {
                items(state.budgetItems, key = { it.id }) { item ->
                    val actual = state.cashFlow
                        .filter { it.type == item.type && it.targetFund == item.targetFund }
                        .sumOf { it.amount }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item.title, fontWeight = FontWeight.Bold)
                                StatusPill(item.status.label, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                            Text("Periode: ${item.period} • Pos: ${item.targetFund}", style = MaterialTheme.typography.bodySmall)
                            Text("Rencana: ${CurrencyAndDateUtils.formatRupiah(item.plannedAmount)} | Realisasi: ${CurrencyAndDateUtils.formatRupiah(actual)}")
                            if (item.plannedAmount > 0L) {
                                LinearProgressIndicator(
                                    progress = { (actual.toFloat() / item.plannedAmount.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var period by remember { mutableStateOf(WargaRepository.currentYearMonth()) }
        var planned by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("expense") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Tambah Item RAB") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "income", onClick = { type = "income" }, label = { Text("Pendapatan") })
                        FilterChip(selected = type == "expense", onClick = { type = "expense" }, label = { Text("Belanja") })
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nama Pos Anggaran") }, singleLine = true)
                    OutlinedTextField(value = period, onValueChange = { period = it }, label = { Text("Periode") }, singleLine = true)
                    OutlinedTextField(
                        value = planned,
                        onValueChange = { planned = it.filter { c -> c.isDigit() } },
                        label = { Text("Nilai Anggaran (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = "rab-${UUID.randomUUID().toString().take(8)}"
                        viewModel.saveCollectionRecord(
                            "budget_items",
                            id,
                            BudgetItem(
                                id = id,
                                period = period,
                                type = type,
                                category = "RAB",
                                title = title,
                                plannedAmount = planned.toLongOrNull() ?: 0L,
                                status = BudgetStatus.APPROVED
                            ),
                            "Tambah RAB $title"
                        )
                        showAdd = false
                    },
                    enabled = title.isNotBlank() && (planned.toLongOrNull() ?: 0L) > 0L
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun BillMasterScreen(state: WargaUiState, viewModel: MainViewModel) {
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }, modifier = Modifier.testTag("add_bill_template_fab")) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah Master Tagihan")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.billTemplates.isEmpty()) {
                item { EmptyStateIllustration("Belum Ada Master Tagihan", "Buat template iuran bulanan, tagihan insidental, cicilan, atau denda.") }
            } else {
                items(state.billTemplates, key = { it.id }) { bill ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(bill.title, fontWeight = FontWeight.Bold)
                                StatusPill(bill.type.label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                            Text("${CurrencyAndDateUtils.formatRupiah(bill.amount)} • Pos: ${bill.targetFund} • ${bill.obligationType}")
                            if (bill.type == BillType.FINE) {
                                Text(
                                    "Catatan: Template Denda tidak muncul di menu Tagihan Insidental dan tidak didistribusikan otomatis.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            Button(
                                onClick = { viewModel.broadcastBillReminder(bill) },
                                modifier = Modifier.testTag("broadcast_bill_${bill.id}")
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Broadcast Pengingat Belum Lunas")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(BillType.INCIDENTAL) }
        var amount by remember { mutableStateOf("") }
        var fund by remember { mutableStateOf(FundNames.KAS_GANG) }
        var showOnDash by remember { mutableStateOf(true) }
        var isGathering by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Buat Master Tagihan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Tagihan") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(BillType.MONTHLY, BillType.INCIDENTAL, BillType.INSTALLMENT, BillType.FINE).forEach { bt ->
                            FilterChip(
                                selected = type == bt,
                                onClick = {
                                    type = bt
                                    if (bt == BillType.FINE) fund = FundNames.DANA_PUNISHMENT
                                },
                                label = { Text(bt.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { c -> c.isDigit() } },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = fund, onValueChange = { fund = it }, label = { Text("Pos Dana Tujuan") }, singleLine = true)
                    if (type.isIncidentalMenuType) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = showOnDash, onCheckedChange = { showOnDash = it })
                            Text("Tampilkan di Beranda")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isGathering, onCheckedChange = { isGathering = it })
                            Text("Tabungan Family Gathering")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveBillTemplate(
                            BillTemplate(
                                title = title,
                                type = type,
                                amount = amount.toLongOrNull() ?: 0L,
                                targetFund = fund,
                                showOnDashboard = showOnDash && type.isIncidentalMenuType,
                                isGatheringSavings = isGathering && type.isIncidentalMenuType
                            )
                        )
                        showCreate = false
                    },
                    enabled = title.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun ReportsScreen(state: WargaUiState) {
    val context = LocalContext.current
    val report = state.fundReport
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ringkasan Eksekutif Keuangan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Total Saldo: ${CurrencyAndDateUtils.formatRupiah(report.totalBalance)}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Total Pemasukan: ${CurrencyAndDateUtils.formatRupiah(report.totalIncome)} • Total Pengeluaran: ${CurrencyAndDateUtils.formatRupiah(report.totalExpense)}")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val pdf = PdfDocumentGenerator.generateFinancialReportPdf(context, report, state.settings)
                            PdfDocumentGenerator.shareFile(context, pdf, "application/pdf", "Ekspor Laporan PDF")
                        }) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor PDF")
                        }
                        OutlinedButton(onClick = {
                            val csvDir = File(context.cacheDir, "pdf").apply { mkdirs() }
                            val csvFile = File(csvDir, "laporan_kas.csv")
                            val csvBody = buildString {
                                appendLine("Tanggal,Tipe,Pos Dana,Kategori,Deskripsi,Nominal")
                                report.sanitizedCashFlow.forEach { cf ->
                                    appendLine("${cf.date},${cf.type},${cf.targetFund},${cf.category},\"${cf.description.replace("\"", "'")}\",${cf.amount}")
                                }
                            }
                            csvFile.writeText(csvBody)
                            PdfDocumentGenerator.shareFile(context, csvFile, "text/csv", "Ekspor CSV Keuangan")
                        }) {
                            Icon(Icons.Filled.TableChart, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor CSV")
                        }
                    }
                }
            }
        }

        if (report.monthlyBreakdown.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Grafik Pemasukan vs Pengeluaran Bulanan", fontWeight = FontWeight.Bold)
                        val maxVal = report.monthlyBreakdown.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1L)
                        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                            val barGroupWidth = size.width / report.monthlyBreakdown.size.coerceAtLeast(1)
                            val barWidth = (barGroupWidth * 0.32f).coerceAtLeast(8f)
                            report.monthlyBreakdown.forEachIndexed { idx, row ->
                                val xBase = idx * barGroupWidth + barGroupWidth * 0.15f
                                val incH = (row.income.toFloat() / maxVal) * size.height
                                val expH = (row.expense.toFloat() / maxVal) * size.height
                                drawRoundRect(
                                    color = primaryColor,
                                    topLeft = Offset(xBase, size.height - incH),
                                    size = Size(barWidth, incH),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                                drawRoundRect(
                                    color = errorColor,
                                    topLeft = Offset(xBase + barWidth + 4f, size.height - expH),
                                    size = Size(barWidth, expH),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                            }
                        }
                    }
                }
            }
        }

        items(report.summaries, key = { it.fundName }) { s ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.fundName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Saldo Awal: ${CurrencyAndDateUtils.formatRupiah(s.openingBalance)}")
                    Text("Pemasukan: ${CurrencyAndDateUtils.formatRupiah(s.totalIncome)} | Pengeluaran: ${CurrencyAndDateUtils.formatRupiah(s.totalExpense)}")
                    Text("Saldo Akhir: ${CurrencyAndDateUtils.formatRupiah(s.closingBalance)}", fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                }
            }
        }
    }
}
