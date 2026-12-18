package com.example.ui.screens.finance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.domain.CurrencyAndDateUtils
import com.example.core.model.CustomFeeSplit
import com.example.core.model.Payment
import com.example.core.model.PaymentStatus
import com.example.ui.MainViewModel
import com.example.ui.WargaUiState
import com.example.ui.components.EmptyStateIllustration

@Composable
fun ValidationScreen(
    state: WargaUiState,
    viewModel: MainViewModel
) {
    val pending = remember(state.payments) {
        state.payments.filter { it.status == PaymentStatus.BELUM_DIVALIDASI }
    }
    var splitTargetPayment by remember { mutableStateOf<Payment?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (pending.isEmpty()) {
            item {
                EmptyStateIllustration(
                    title = "Tidak Ada Antrean Validasi",
                    message = "Semua bukti pembayaran warga sudah diverifikasi."
                )
            }
        } else {
            items(pending, key = { it.id }) { pay ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pay.residentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${pay.title} • ${pay.paymentDate}", style = MaterialTheme.typography.bodyMedium)
                                Text("Metode: ${pay.method} • Pos: ${pay.targetFund}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                CurrencyAndDateUtils.formatRupiah(pay.amount),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (pay.expectedAmount > 0L && pay.amount < pay.expectedAmount) {
                            Text(
                                "Pembayaran di bawah tarif standar (${CurrencyAndDateUtils.formatRupiah(pay.expectedAmount)}). Anda dapat mengatur pembagian pos dana manual.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        if (pay.proofUrl.isNotBlank()) {
                            AsyncImage(
                                model = pay.proofUrl,
                                contentDescription = "Bukti transfer ${pay.residentName}",
                                modifier = Modifier.fillMaxWidth().height(160.dp)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.validatePayment(pay, approve = true) },
                                modifier = Modifier.weight(1f).testTag("approve_payment_${pay.id}")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Setujui")
                            }
                            OutlinedButton(
                                onClick = { splitTargetPayment = pay },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Atur Split")
                            }
                            OutlinedButton(
                                onClick = { viewModel.validatePayment(pay, approve = false) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Tolak")
                            }
                        }
                    }
                }
            }
        }
    }

    splitTargetPayment?.let { pay ->
        CustomSplitDialog(
            payment = pay,
            onDismiss = { splitTargetPayment = null },
            onConfirm = { split ->
                viewModel.validatePayment(pay, approve = true, customSplit = split)
                splitTargetPayment = null
            }
        )
    }
}

@Composable
private fun CustomSplitDialog(
    payment: Payment,
    onDismiss: () -> Unit,
    onConfirm: (CustomFeeSplit) -> Unit
) {
    var rtText by remember { mutableStateOf("0") }
    var gangText by remember { mutableStateOf(payment.amount.toString()) }
    var donasiText by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pembagian Dana Manual") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Total dibayar: ${CurrencyAndDateUtils.formatRupiah(payment.amount)}")
                OutlinedTextField(
                    value = rtText,
                    onValueChange = { rtText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Kas RT (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = gangText,
                    onValueChange = { gangText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Kas gang (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = donasiText,
                    onValueChange = { donasiText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Dana Donasi (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(
                    CustomFeeSplit(
                        rtAmount = rtText.toLongOrNull() ?: 0L,
                        gangAmount = gangText.toLongOrNull() ?: 0L,
                        donationAmount = donasiText.toLongOrNull() ?: 0L
                    )
                )
            }) { Text("Setujui dengan Split") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
