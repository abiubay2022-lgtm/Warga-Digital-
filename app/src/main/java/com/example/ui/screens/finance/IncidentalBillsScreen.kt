package com.example.ui.screens.finance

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
import com.example.core.domain.CurrencyAndDateUtils
import com.example.core.model.BillTemplate
import com.example.core.model.BillType
import com.example.core.model.PaymentStatus
import com.example.data.WargaRepository
import com.example.ui.MainViewModel
import com.example.ui.WargaUiState
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.StatusPill
import com.example.util.PdfDocumentGenerator

@Composable
fun IncidentalBillsScreen(
    state: WargaUiState,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val user = state.currentUser ?: return

    // Aturan bisnis: BillType.FINE TIDAK BOLEH muncul di menu Tagihan Insidental!
    val incidentalBills = remember(state.billTemplates) {
        state.billTemplates.filter { it.active && it.type.isIncidentalMenuType }
    }
    var activePayBill by remember { mutableStateOf<BillTemplate?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.Info, contentDescription = null)
                    Text(
                        "Menampilkan tagihan insidental, sekali bayar, cicilan, dan Tabungan Acara / Family Gathering. Tagihan Denda tidak termasuk di menu ini.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (incidentalBills.isEmpty()) {
            item {
                EmptyStateIllustration(
                    title = "Belum Ada Tagihan Insidental",
                    message = "Tagihan insidental, cicilan kegiatan, atau tabungan Family Gathering yang dibuat pengurus akan tampil di sini."
                )
            }
        } else {
            items(incidentalBills, key = { it.id }) { bill ->
                val userPayments = state.payments.filter { it.billTemplateId == bill.id && it.residentId == user.id }
                val totalPaid = userPayments.filter { it.status == PaymentStatus.LUNAS }.sumOf { it.amount }
                val remaining = (bill.amount - totalPaid).coerceAtLeast(0L)

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bill.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${bill.type.label} • ${bill.obligationType} • Pos: ${bill.targetFund}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            StatusPill(
                                label = if (remaining == 0L) "Lunas" else "Sisa ${CurrencyAndDateUtils.formatRupiah(remaining)}",
                                containerColor = if (remaining == 0L) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = if (remaining == 0L) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        if (bill.description.isNotBlank()) {
                            Text(bill.description, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (bill.isGatheringSavings) {
                            StatusPill(
                                label = "Tabungan Acara / Family Gathering",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (remaining > 0L) {
                                Button(
                                    onClick = { activePayBill = bill },
                                    modifier = Modifier.testTag("pay_incidental_${bill.id}")
                                ) {
                                    Text(if (bill.type == BillType.INSTALLMENT) "Bayar Cicilan" else "Bayar Tagihan")
                                }
                            }
                            val latestLunas = userPayments.lastOrNull { it.status == PaymentStatus.LUNAS }
                            if (latestLunas != null) {
                                OutlinedButton(
                                    onClick = {
                                        val pdf = PdfDocumentGenerator.generateReceiptPdf(context, latestLunas, state.settings)
                                        PdfDocumentGenerator.shareFile(context, pdf, "application/pdf", "Kwitansi ${bill.title}")
                                    }
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Kwitansi")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activePayBill?.let { bill ->
        IncidentalPaymentDialog(
            bill = bill,
            isManagement = user.isManagement,
            onDismiss = { activePayBill = null },
            onSubmit = { amount, installmentNo, gatheringChoice, gatheringHandling, autoApprove ->
                viewModel.submitPayment(
                    title = if (bill.type == BillType.INSTALLMENT) "${bill.title} (Cicilan ke-$installmentNo)" else bill.title,
                    period = WargaRepository.currentYearMonth(),
                    amount = amount,
                    expectedAmount = bill.amount,
                    type = if (bill.isGatheringSavings) "gathering" else bill.type.raw,
                    targetFund = bill.targetFund,
                    method = "Transfer",
                    billTemplateId = bill.id,
                    installmentNumber = if (bill.type == BillType.INSTALLMENT) installmentNo else null,
                    gatheringChoice = if (bill.isGatheringSavings) gatheringChoice else null,
                    gatheringHandling = if (bill.isGatheringSavings && gatheringChoice == "tidak_ikut") gatheringHandling else null,
                    autoApprove = autoApprove
                )
                activePayBill = null
            }
        )
    }
}

@Composable
private fun IncidentalPaymentDialog(
    bill: BillTemplate,
    isManagement: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (amount: Long, installmentNo: Int, gatheringChoice: String, gatheringHandling: String, autoApprove: Boolean) -> Unit
) {
    val defaultAmount = if (bill.type == BillType.INSTALLMENT && bill.installmentCount > 1) {
        bill.amount / bill.installmentCount
    } else bill.amount
    var amountText by remember { mutableStateOf(defaultAmount.toString()) }
    var installmentNo by remember { mutableStateOf("1") }
    var gatheringChoice by remember { mutableStateOf("ikut") }
    var gatheringHandling by remember { mutableStateOf("refund_100") }
    var autoApprove by remember { mutableStateOf(isManagement) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(bill.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Nominal Pembayaran (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                if (bill.type == BillType.INSTALLMENT) {
                    OutlinedTextField(
                        value = installmentNo,
                        onValueChange = { installmentNo = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Cicilan Ke-") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                if (bill.isGatheringSavings) {
                    Text("Partisipasi Family Gathering:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = gatheringChoice == "ikut", onClick = { gatheringChoice = "ikut" }, label = { Text("Ikut") })
                        FilterChip(selected = gatheringChoice == "tidak_ikut", onClick = { gatheringChoice = "tidak_ikut" }, label = { Text("Tidak Ikut") })
                    }
                    if (gatheringChoice == "tidak_ikut") {
                        Text("Penanganan Tabungan:", style = MaterialTheme.typography.labelLarge)
                        listOf(
                            "refund_100" to "Refund 100%",
                            "alihkan_iuran" to "Alihkan ke Iuran",
                            "bebas_sisa" to "Bebas Sisa"
                        ).forEach { (key, label) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = gatheringHandling == key, onClick = { gatheringHandling = key })
                                Text(label)
                            }
                        }
                    }
                }
                if (isManagement) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = autoApprove, onCheckedChange = { autoApprove = it })
                        Text("Langsung Validasi Lunas (Pengurus)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    onSubmit(amt, installmentNo.toIntOrNull() ?: 1, gatheringChoice, gatheringHandling, autoApprove)
                },
                enabled = (amountText.toLongOrNull() ?: 0L) >= 0L
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
