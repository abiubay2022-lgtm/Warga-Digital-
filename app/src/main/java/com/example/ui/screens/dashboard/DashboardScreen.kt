package com.example.ui.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.domain.CurrencyAndDateUtils
import com.example.core.model.BillType
import com.example.core.model.PatrolAttendanceStatus
import com.example.core.model.PaymentStatus
import com.example.data.WargaRepository
import com.example.ui.WargaUiState
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.HeroClusterBanner
import com.example.ui.components.MetricStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.navigation.AppRoute

@Composable
fun DashboardScreen(
    state: WargaUiState,
    onNavigate: (AppRoute) -> Unit
) {
    val user = state.currentUser ?: return
    val currentYm = WargaRepository.currentYearMonth()

    val currentMonthPaid = state.payments.any {
        it.residentId == user.id &&
            it.type == BillType.MONTHLY.raw &&
            it.period == currentYm &&
            it.status == PaymentStatus.LUNAS
    }
    val pendingValidations = state.payments.count { it.status == PaymentStatus.BELUM_DIVALIDASI }
    val unpaidFines = state.payments.filter {
        it.residentId == user.id &&
            it.type == BillType.FINE.raw &&
            it.status != PaymentStatus.LUNAS
    }
    val dashboardBills = state.billTemplates.filter {
        it.active && it.showOnDashboard && it.type.isIncidentalMenuType
    }
    val upcomingPatrol = state.patrolSchedules.firstOrNull {
        it.date >= WargaRepository.todayIso() && user.id in it.attendances.keys
    } ?: state.patrolSchedules.firstOrNull { user.id in it.attendances.keys }

    val activeAnnouncements = state.announcements.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroClusterBanner(
                clusterName = state.settings.clusterName,
                subtitle = "Halo, ${user.name} (${user.role.label})",
                totalBalance = state.fundReport.totalBalance
            )
        }

        if (state.settings.featureToggles.panicButtonEnabled) {
            item {
                Button(
                    onClick = { onNavigate(AppRoute.PanicCenter) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("quick_panic_button")
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = "Tombol Darurat")
                    Spacer(Modifier.width(8.dp))
                    Text("TOMBOL DARURAT / PANIC BUTTON", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    title = "Iuran ${CurrencyAndDateUtils.formatPeriodLabel(currentYm)}",
                    value = if (currentMonthPaid) "Lunas" else "Belum Lunas",
                    subtitle = "Ketuk untuk bayar / kwitansi",
                    icon = if (currentMonthPaid) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
                    accentColor = if (currentMonthPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppRoute.Fees) }
                )
                MetricStatCard(
                    title = "Poin Warga",
                    value = "${user.points} Poin",
                    subtitle = "Lihat Peringkat",
                    icon = Icons.Filled.EmojiEvents,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(AppRoute.AwardsLeaderboard) }
                )
            }
        }

        if (user.isManagement) {
            item {
                MetricStatCard(
                    title = "Menunggu Validasi Pengurus",
                    value = "$pendingValidations Transaksi",
                    subtitle = "Ketuk untuk memverifikasi bukti transfer",
                    icon = Icons.Filled.VerifiedUser,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    onClick = { onNavigate(AppRoute.Validation) }
                )
            }
        }

        item {
            Card(
                onClick = { onNavigate(AppRoute.Patrol) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Jadwal Ronda & Status Sanksi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusPill(
                            label = if (unpaidFines.isEmpty()) "Aman" else "${unpaidFines.size} Denda",
                            containerColor = if (unpaidFines.isEmpty()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                            contentColor = if (unpaidFines.isEmpty()) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    if (upcomingPatrol != null) {
                        val myStatus = upcomingPatrol.attendances[user.id] ?: PatrolAttendanceStatus.BELUM_DIKONFIRMASI
                        Text(
                            "Jadwal: ${upcomingPatrol.date} • ${upcomingPatrol.groupName} (Minggu ke-${upcomingPatrol.weekOfMonth})",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text("Status Kehadiran Anda: ${myStatus.label}", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text("Belum ada jadwal ronda terdekat untuk akun Anda.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (unpaidFines.isNotEmpty()) {
                        val totalFine = unpaidFines.sumOf { it.amount }
                        Text(
                            "Total tagihan sanksi ronda aktif: ${CurrencyAndDateUtils.formatRupiah(totalFine)}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        if (dashboardBills.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Tagihan Insidental Prioritas",
                    actionLabel = "Lihat Semua",
                    onAction = { onNavigate(AppRoute.IncidentalBills) }
                )
            }
            items(dashboardBills, key = { it.id }) { bill ->
                Card(
                    onClick = { onNavigate(AppRoute.IncidentalBills) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bill.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${bill.type.label} • ${bill.targetFund}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            CurrencyAndDateUtils.formatRupiah(bill.amount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Ringkasan Saldo Per Pos Dana",
                actionLabel = "Laporan",
                onAction = { onNavigate(AppRoute.Reports) }
            )
        }
        items(state.fundReport.summaries, key = { it.fundName }) { fund ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fund.fundName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Masuk ${CurrencyAndDateUtils.formatRupiah(fund.totalIncome)} • Keluar ${CurrencyAndDateUtils.formatRupiah(fund.totalExpense)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        CurrencyAndDateUtils.formatRupiah(fund.closingBalance),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Pengumuman Terbaru",
                actionLabel = "Semua",
                onAction = { onNavigate(AppRoute.Announcements) }
            )
        }

        if (activeAnnouncements.isEmpty()) {
            item {
                EmptyStateIllustration(
                    title = "Belum Ada Pengumuman",
                    message = "Pengumuman resmi RT/RW dan jadwal kegiatan akan tampil di sini.",
                    showArtwork = true
                )
            }
        } else {
            items(activeAnnouncements, key = { it.id }) { ann ->
                Card(
                    onClick = { onNavigate(AppRoute.Announcements) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(ann.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusPill(
                                label = ann.category,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(ann.content, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                }
            }
        }
    }
}
