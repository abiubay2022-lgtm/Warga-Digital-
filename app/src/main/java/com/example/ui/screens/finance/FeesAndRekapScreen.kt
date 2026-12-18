package com.example.ui.screens.finance

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import coil.compose.AsyncImage
import com.example.core.domain.CurrencyAndDateUtils
import com.example.core.domain.FundCalculationEngine
import com.example.core.model.BillType
import com.example.core.model.FundNames
import com.example.core.model.Payment
import com.example.core.model.PaymentStatus
import com.example.data.WargaRepository
import com.example.ui.MainViewModel
import com.example.ui.WargaUiState
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.StatusPill
import com.example.util.PdfDocumentGenerator

@Composable
fun FeesAndRekapScreen(
    state: WargaUiState,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val user = state.currentUser ?: return
    var selectedTab by remember { mutableIntStateOf(0) }
    var showPayDialog by remember { mutableStateOf(false) }
    var selectedPeriod by remember { mutableStateOf(WargaRepository.currentYearMonth()) }
    var filterQuery by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Kartu Iuran Warga") },
                modifier = Modifier.testTag("tab_kartu_iuran")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Rekap Iuran Warga") },
                modifier = Modifier.testTag("tab_rekap_iuran")
            )
        }

        if (selectedTab == 0) {
            val monthlyPayments = state.payments.filter { it.type == BillType.MONTHLY.raw }
            val myPayments = if (user.isManagement || user.isViewOnlyLeadership) {
                monthlyPayments
            } else {
                monthlyPayments.filter { it.residentId == user.id }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Informasi Transfer & QRIS Cluster", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${state.settings.paymentSettings.bankName} • ${state.settings.paymentSettings.accountNumber.ifBlank { "Rekening belum diatur" }}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text("Atas Nama: ${state.settings.paymentSettings.accountHolder.ifBlank { state.settings.clusterName }}")
                            Text(
                                "Tarif Dasar Bulanan: ${CurrencyAndDateUtils.formatRupiah(state.settings.paymentSettings.monthlyFeeAmount)}",
                                fontWeight = FontWeight.SemiBold
                            )
                            if (state.settings.paymentSettings.qrImageUrl.isNotBlank()) {
                                AsyncImage(
                                    model = state.settings.paymentSettings.qrImageUrl,
                                    contentDescription = "QR Pembayaran Cluster",
                                    modifier = Modifier.fillMaxWidth().height(150.dp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { showPayDialog = true },
                                modifier = Modifier.fillMaxWidth().testTag("bayar_iuran_button")
                            ) {
                                Icon(Icons.Filled.Upload, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Bayar / Catat Iuran Bulanan")
                            }
                        }
                    }
                }

                item {
                    Text("Matriks Status KK (${selectedPeriod})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                items(state.residents.take(if (user.isManagement || user.isViewOnlyLeadership) state.residents.size else 1), key = { it.id }) { res ->
                    val targetResident = if (user.isManagement || user.isViewOnlyLeadership) res else user
                    val paid = monthlyPayments.firstOrNull {
                        it.residentId == targetResident.id && it.period == selectedPeriod
                    }
                    val allocation = FundCalculationEngine.getResidentFeeAllocation(targetResident, selectedPeriod)
                    val expected = (targetResident.customBillAmount ?: state.settings.paymentSettings.monthlyFeeAmount) * targetResident.billingMultiplier
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(targetResident.name, fontWeight = FontWeight.Bold)
                                Text("${targetResident.address} • Alokasi: ${allocation.label}", style = MaterialTheme.typography.bodySmall)
                                Text("Tagihan: ${CurrencyAndDateUtils.formatRupiah(expected)}", style = MaterialTheme.typography.bodySmall)
                            }
                            StatusPill(
                                label = paid?.status?.label ?: "Belum Bayar",
                                containerColor = when (paid?.status) {
                                    PaymentStatus.LUNAS -> MaterialTheme.colorScheme.primaryContainer
                                    PaymentStatus.BELUM_DIVALIDASI -> MaterialTheme.colorScheme.tertiaryContainer
                                    else -> MaterialTheme.colorScheme.errorContainer
                                },
                                contentColor = when (paid?.status) {
                                    PaymentStatus.LUNAS -> MaterialTheme.colorScheme.onPrimaryContainer
                                    PaymentStatus.BELUM_DIVALIDASI -> MaterialTheme.colorScheme.onTertiaryContainer
                                    else -> MaterialTheme.colorScheme.onErrorContainer
                                }
                            )
                        }
                    }
                }

                item {
                    Text("Riwayat Pembayaran & Kwitansi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                if (myPayments.isEmpty()) {
                    item {
                        EmptyStateIllustration(
                            title = "Belum Ada Riwayat Iuran",
                            message = "Pembayaran iuran bulanan dan kwitansi resmi akan tampil di sini."
                        )
                    }
                } else {
                    items(myPayments, key = { it.id }) { pay ->
                        val payerName = FundCalculationEngine.resolveReceiptPayerName(pay.residentName, pay.isAnonymous, pay.type)
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${pay.title} • $payerName", fontWeight = FontWeight.Bold)
                                        Text("${pay.paymentDate} • ${pay.method}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(CurrencyAndDateUtils.formatRupiah(pay.amount), fontWeight = FontWeight.Bold)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(
                                        label = pay.status.label,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    if (pay.status == PaymentStatus.LUNAS) {
                                        OutlinedButton(
                                            onClick = {
                                                val file = PdfDocumentGenerator.generateReceiptPdf(context, pay, state.settings)
                                                PdfDocumentGenerator.shareFile(context, file, "application/pdf", "Bagikan Kwitansi PDF")
                                            },
                                            modifier = Modifier.testTag("pdf_receipt_${pay.id}")
                                        ) {
                                            Icon(Icons.Filled.PictureAsPdf, contentDescription = "Cetak Kwitansi PDF", modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Kwitansi PDF")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val text = "Kwitansi ${state.settings.clusterName}\nNama: $payerName\nPembayaran: ${pay.title}\nJumlah: ${CurrencyAndDateUtils.formatRupiah(pay.amount)}\nStatus: ${pay.status.label}"
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, text)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "Bagikan ke WhatsApp"))
                                            }
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = "Share WhatsApp", modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share WA")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val filteredRekap = remember(state.rekapIuran, filterQuery, user) {
                state.rekapIuran.filter { row ->
                    (user.isManagement || user.isViewOnlyLeadership || row.residentId == user.id) &&
                        (filterQuery.isBlank() || row.residentName.contains(filterQuery, true) || row.description.contains(filterQuery, true))
                }
            }
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    label = { Text("Cari nama warga atau deskripsi (misal Jimpitan Oktober'26)") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (filteredRekap.isEmpty()) {
                    EmptyStateIllustration(
                        title = "Rekap Iuran Kosong",
                        message = "Semua transaksi Iuran Bulanan, Denda Ronda, Tagihan Insidental, Donasi, dan Jimpitan bulanan tercatat di sini."
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredRekap, key = { it.id }) { row ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(row.residentName, fontWeight = FontWeight.Bold)
                                        Text(
                                            CurrencyAndDateUtils.formatRupiah(row.amount),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text("${row.categoryLabel} • ${row.description}", style = MaterialTheme.typography.bodyMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${row.period} • ${row.targetFund}", style = MaterialTheme.typography.bodySmall)
                                        if (!row.remark.isNullOrBlank()) {
                                            StatusPill(
                                                label = row.remark!!,
                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPayDialog) {
        PayMonthlyFeeDialog(
            defaultAmount = (user.customBillAmount ?: state.settings.paymentSettings.monthlyFeeAmount) * user.billingMultiplier,
            defaultPeriod = selectedPeriod,
            isManagement = user.isManagement,
            onDismiss = { showPayDialog = false },
            onSubmit = { period, amount, method, notes, proofBytes, autoApprove ->
                viewModel.submitPayment(
                    title = "Iuran Bulanan ${CurrencyAndDateUtils.formatPeriodLabel(period)}",
                    period = period,
                    amount = amount,
                    expectedAmount = amount,
                    type = BillType.MONTHLY.raw,
                    targetFund = FundNames.KAS_GANG,
                    method = method,
                    notes = notes,
                    proofBytes = proofBytes,
                    autoApprove = autoApprove
                )
                showPayDialog = false
            }
        )
    }
}

@Composable
private fun PayMonthlyFeeDialog(
    defaultAmount: Long,
    defaultPeriod: String,
    isManagement: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (period: String, amount: Long, method: String, notes: String, proofBytes: ByteArray?, autoApprove: Boolean) -> Unit
) {
    val context = LocalContext.current
    var period by remember { mutableStateOf(defaultPeriod) }
    var amountText by remember { mutableStateOf(defaultAmount.toString()) }
    var method by remember { mutableStateOf("Transfer Bank") }
    var notes by remember { mutableStateOf("") }
    var proofBytes by remember { mutableStateOf<ByteArray?>(null) }
    var autoApprove by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            proofBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bayar Iuran Bulanan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = period, onValueChange = { period = it }, label = { Text("Periode (YYYY-MM)") }, singleLine = true)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("Metode Pembayaran") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan") }, singleLine = true)
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (proofBytes != null) "Bukti Transfer Terlampir" else "Pilih Bukti Transfer")
                }
                if (isManagement) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = autoApprove, onCheckedChange = { autoApprove = it })
                        Text("Langsung catat Lunas (Tunai/Pengurus)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    if (amt > 0L) onSubmit(period, amt, method, notes, proofBytes, autoApprove)
                },
                enabled = (amountText.toLongOrNull() ?: 0L) > 0L
            ) { Text("Kirim") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
