package com.example.ui.screens.system

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.core.domain.CurrencyAndDateUtils
import com.example.core.model.*
import com.example.core.network.BackendProviderType
import com.example.core.network.BackendRegistry
import com.example.data.WargaRepository
import com.example.ui.MainViewModel
import com.example.ui.WargaUiState
import com.example.ui.components.StatusPill
import com.example.ui.screens.auth.WelcomeIntroScreen
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(state: WargaUiState, viewModel: MainViewModel) {
    val context = LocalContext.current
    var draft by remember(state.settings) { mutableStateOf(state.settings) }
    var rtShareText by remember(state.settings) { mutableStateOf(state.settings.feeAllocationSettings.defaultRtShare.toString()) }
    var gangShareText by remember(state.settings) { mutableStateOf(state.settings.feeAllocationSettings.defaultGangShare.toString()) }
    var effectiveYm by remember { mutableStateOf(WargaRepository.currentYearMonth()) }
    var allocMode by remember { mutableStateOf(AllocationEffectiveMode.MULAI_BULAN_INI) }

    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var newSplashAppPass by remember { mutableStateOf("") }
    var showWelcomePreview by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes != null) {
                val localFile = File(context.filesDir, "cluster_logo_custom.jpg")
                runCatching { localFile.writeBytes(bytes) }
                viewModel.uploadClusterLogo(bytes, localFile.absolutePath) { resolvedUrl ->
                    draft = draft.copy(
                        splashScreenSettings = draft.splashScreenSettings.copy(logoUrl = resolvedUrl),
                        letterHeaderSettings = draft.letterHeaderSettings.copy(logoUrl = resolvedUrl)
                    )
                    viewModel.showMessage("Logo dipilih. Tekan Simpan Identitas Pembuka untuk menerapkan.")
                }
            }
        }
    }

    val buildFinalDraft: () -> AppSettings = {
        val hash = if (newSplashAppPass.isNotBlank()) {
            WargaRepository.hashPin(newSplashAppPass)
        } else {
            draft.splashScreenSettings.appPasswordHash
        }
        draft.copy(splashScreenSettings = draft.splashScreenSettings.copy(appPasswordHash = hash))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Keamanan Akun (${state.currentUser?.username?.ifBlank { state.currentUser.name }.orEmpty()})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = currentPass,
                        onValueChange = { currentPass = it },
                        label = { Text("Password Saat Ini") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("current_password_input")
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("Password Baru (min. 6 karakter)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_password_input")
                    )
                    Button(
                        onClick = {
                            viewModel.updateCurrentPassword(currentPass, newPass)
                            currentPass = ""
                            newPass = ""
                        },
                        enabled = newPass.length >= 6,
                        modifier = Modifier.fillMaxWidth().testTag("update_password_button")
                    ) {
                        Text("Perbarui Password")
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tampilan & Tema Aplikasi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = state.preferences.darkMode == null, onClick = { viewModel.setDarkMode(null) }, label = { Text("Sistem") })
                        FilterChip(selected = state.preferences.darkMode == false, onClick = { viewModel.setDarkMode(false) }, label = { Text("Terang") })
                        FilterChip(selected = state.preferences.darkMode == true, onClick = { viewModel.setDarkMode(true) }, label = { Text("Gelap") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ThemeAccent.entries.forEach { acc ->
                            FilterChip(
                                selected = ThemeAccent.fromRaw(state.preferences.themeAccent) == acc,
                                onClick = { viewModel.setThemeAccent(acc) },
                                label = { Text(acc.label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Identitas Cluster & Kop Surat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = draft.clusterName,
                        onValueChange = { draft = draft.copy(clusterName = it) },
                        label = { Text("Nama Cluster / Lingkungan (tampil di Login & Header)") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_cluster_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = draft.rtNumber, onValueChange = { draft = draft.copy(rtNumber = it) }, label = { Text("RT") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = draft.rwNumber, onValueChange = { draft = draft.copy(rwNumber = it) }, label = { Text("RW") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = draft.letterHeaderSettings.headerTitle,
                        onValueChange = { draft = draft.copy(letterHeaderSettings = draft.letterHeaderSettings.copy(headerTitle = it)) },
                        label = { Text("Judul Kop Surat Resmi") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.paymentSettings.bankName,
                        onValueChange = { draft = draft.copy(paymentSettings = draft.paymentSettings.copy(bankName = it)) },
                        label = { Text("Nama Bank Rekening Kas") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.paymentSettings.accountNumber,
                        onValueChange = { draft = draft.copy(paymentSettings = draft.paymentSettings.copy(accountNumber = it)) },
                        label = { Text("Nomor Rekening") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            val splash = draft.splashScreenSettings
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Identitas Halaman Pembuka, Splash & Login", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Sesuaikan identitas wilayah (misal: WARGA CISANGGIRI 4), sapaan, deskripsi, logo, dan hak cipta pada Halaman Pembuka serta Login.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (splash.logoUrl.isNotBlank()) {
                            val model: Any = if (splash.logoUrl.startsWith("/")) File(splash.logoUrl) else splash.logoUrl
                            AsyncImage(
                                model = model,
                                contentDescription = "Logo Cluster",
                                placeholder = painterResource(id = R.drawable.logo_cisanggiri_c4),
                                error = painterResource(id = R.drawable.logo_cisanggiri_c4),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(60.dp).clip(CircleShape)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.logo_cisanggiri_c4),
                                contentDescription = "Logo Cluster Default",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(60.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = {
                                    logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.fillMaxWidth().testTag("pick_cluster_logo_button")
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Ganti Logo Cluster")
                            }
                            if (splash.logoUrl.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        draft = draft.copy(
                                            splashScreenSettings = splash.copy(logoUrl = ""),
                                            letterHeaderSettings = draft.letterHeaderSettings.copy(logoUrl = "")
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Reset ke Logo Default")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = splash.headingLine,
                        onValueChange = { draft = draft.copy(splashScreenSettings = splash.copy(headingLine = it)) },
                        label = { Text("Baris Sapaan Pembuka") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("welcome_heading_input")
                    )
                    OutlinedTextField(
                        value = splash.title,
                        onValueChange = { draft = draft.copy(splashScreenSettings = splash.copy(title = it)) },
                        label = { Text("Judul Identitas Halaman Pembuka") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("welcome_title_input")
                    )
                    OutlinedTextField(
                        value = splash.subtitle,
                        onValueChange = { draft = draft.copy(splashScreenSettings = splash.copy(subtitle = it)) },
                        label = { Text("Deskripsi Halaman Pembuka") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("welcome_subtitle_input")
                    )
                    OutlinedTextField(
                        value = splash.footerVersion,
                        onValueChange = { draft = draft.copy(splashScreenSettings = splash.copy(footerVersion = it)) },
                        label = { Text("Teks Versi Footer Pembuka") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("welcome_footer_input")
                    )
                    OutlinedTextField(
                        value = splash.copyrightText,
                        onValueChange = { draft = draft.copy(splashScreenSettings = splash.copy(copyrightText = it)) },
                        label = { Text("Teks Hak Cipta Halaman Login") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("login_copyright_input")
                    )

                    ToggleRow("Wajibkan Kata Sandi Pembuka Aplikasi", splash.appPasswordRequired) { req ->
                        draft = draft.copy(splashScreenSettings = splash.copy(appPasswordRequired = req))
                    }
                    if (splash.appPasswordRequired) {
                        OutlinedTextField(
                            value = newSplashAppPass,
                            onValueChange = { newSplashAppPass = it },
                            label = { Text(if (splash.appPasswordHash.isBlank()) "Tetapkan Kata Sandi Aplikasi" else "Kata Sandi Aplikasi Baru (opsional)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_app_password_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showWelcomePreview = true },
                            modifier = Modifier.weight(1f).testTag("preview_welcome_button")
                        ) {
                            Icon(Icons.Filled.Visibility, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Pratinjau")
                        }
                        Button(
                            onClick = {
                                val updated = buildFinalDraft()
                                draft = updated
                                newSplashAppPass = ""
                                viewModel.saveSettings(updated)
                            },
                            modifier = Modifier.weight(1f).testTag("save_welcome_settings_button")
                        ) {
                            Text("Simpan Identitas")
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kebijakan Alokasi Kas RT & Gang per Periode Efektif", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Perubahan non-retroaktif: tidak mengubah saldo histori bulan-bulan sebelumnya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = effectiveYm, onValueChange = { effectiveYm = it }, label = { Text("Periode Efektif (YYYY-MM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rtShareText,
                            onValueChange = { rtShareText = it.filter { c -> c.isDigit() } },
                            label = { Text("Porsi Kas RT (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = gangShareText,
                            onValueChange = { gangShareText = it.filter { c -> c.isDigit() } },
                            label = { Text("Porsi Kas Gang (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AllocationEffectiveMode.entries.forEach { m ->
                            FilterChip(selected = allocMode == m, onClick = { allocMode = m }, label = { Text(m.label) })
                        }
                    }
                    Button(
                        onClick = {
                            val rt = rtShareText.toLongOrNull() ?: 50_000L
                            val gang = gangShareText.toLongOrNull() ?: 50_000L
                            val newRule = FeeAllocationHistoryEntry(
                                effectiveFrom = effectiveYm,
                                effectiveUntil = if (allocMode == AllocationEffectiveMode.KHUSUS_SATU_BULAN) effectiveYm else null,
                                rtShare = rt,
                                gangShare = gang,
                                mode = allocMode,
                                note = "${allocMode.label} ($effectiveYm)"
                            )
                            val updatedHistory = draft.feeAllocationSettings.allocationHistory + newRule
                            val updatedSettings = draft.copy(
                                feeAllocationSettings = draft.feeAllocationSettings.copy(
                                    defaultRtShare = rt,
                                    defaultGangShare = gang,
                                    allocationHistory = updatedHistory
                                )
                            )
                            draft = updatedSettings
                            viewModel.saveSettings(updatedSettings)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("apply_allocation_period_button")
                    ) {
                        Text("Terapkan Aturan Periode Ini")
                    }
                    draft.feeAllocationSettings.allocationHistory.forEach { h ->
                        Text(
                            "• ${h.effectiveFrom}${h.effectiveUntil?.let { " s.d. $it" } ?: "+"}: RT ${CurrencyAndDateUtils.formatRupiah(h.rtShare)} / Gang ${CurrencyAndDateUtils.formatRupiah(h.gangShare)} (${h.mode.label})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kebijakan Ronda Minggu Ke-5 & Feature Toggles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FifthWeekPolicy.entries.forEach { policy ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = draft.patrolInfoSettings.fifthWeekPolicy == policy,
                                onClick = {
                                    draft = draft.copy(patrolInfoSettings = draft.patrolInfoSettings.copy(fifthWeekPolicy = policy))
                                }
                            )
                            Column {
                                Text(policy.label, fontWeight = FontWeight.SemiBold)
                                Text(policy.description, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    HorizontalDivider()
                    val toggles = draft.featureToggles
                    ToggleRow("Panic Button Darurat", toggles.panicButtonEnabled) { draft = draft.copy(featureToggles = toggles.copy(panicButtonEnabled = it)) }
                    ToggleRow("Jimpitan Ronda", toggles.jimpitanEnabled) { draft = draft.copy(featureToggles = toggles.copy(jimpitanEnabled = it)) }
                    ToggleRow("Bank Sampah", toggles.wasteBankEnabled) { draft = draft.copy(featureToggles = toggles.copy(wasteBankEnabled = it)) }
                    ToggleRow("Pemilihan Umum", toggles.electionEnabled) { draft = draft.copy(featureToggles = toggles.copy(electionEnabled = it)) }
                    ToggleRow("QR Gate Scanner", toggles.qrGateEnabled) { draft = draft.copy(featureToggles = toggles.copy(qrGateEnabled = it)) }
                    ToggleRow("Gamifikasi Poin", toggles.gamificationEnabled) { draft = draft.copy(featureToggles = toggles.copy(gamificationEnabled = it)) }

                    Button(
                        onClick = {
                            val updated = buildFinalDraft()
                            draft = updated
                            newSplashAppPass = ""
                            viewModel.saveSettings(updated)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_all_settings_button")
                    ) {
                        Text("Simpan Semua Pengaturan")
                    }
                }
            }
        }
    }

    if (showWelcomePreview) {
        Dialog(
            onDismissRequest = { showWelcomePreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            WelcomeIntroScreen(
                splashSettings = buildFinalDraft().splashScreenSettings,
                clusterName = draft.clusterName,
                onUnlockAndEnter = { showWelcomePreview = false }
            )
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun LicenseAndDelegationScreen(state: WargaUiState, viewModel: MainViewModel, isDelegation: Boolean) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!isDelegation) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Paket Lisensi Saat Ini: ${state.settings.licenseTier.uppercase()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Mendukung sinkronisasi real-time Supabase, notifikasi FCM, PDF Kwitansi/Surat, LPJ, Pemilu, dan Bank Sampah.")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.settings.licenseTier == "free",
                                onClick = { viewModel.saveSettings(state.settings.copy(licenseTier = "free")) },
                                label = { Text("Paket Free") }
                            )
                            FilterChip(
                                selected = state.settings.licenseTier == "pro",
                                onClick = { viewModel.saveSettings(state.settings.copy(licenseTier = "pro")) },
                                label = { Text("Paket Pro") }
                            )
                        }
                    }
                }
            }
        } else {
            item {
                Text("Delegasi Hak Admin Pengurus", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(state.residents.filter { it.status == ResidentStatus.AKTIF }, key = { it.id }) { res ->
                val isDelegated = state.settings.delegatedAdminId == res.id
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.name, fontWeight = FontWeight.Bold)
                            Text("${res.role.label} • ${res.address}", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = {
                            viewModel.saveSettings(state.settings.copy(delegatedAdminId = if (isDelegated) null else res.id))
                        }) {
                            Text(if (isDelegated) "Cabut Delegasi" else "Delegasikan")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InfraMonitoringScreen(state: WargaUiState, viewModel: MainViewModel) {
    val notifPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.togglePushNotifications(granted)
    }
    val lastSyncFormatted = if (state.preferences.lastSyncTimestamp > 0L) {
        SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale.forLanguageTag("id-ID")).format(Date(state.preferences.lastSyncTimestamp))
    } else "Belum pernah"

    val selectedProvider = BackendProviderType.fromRaw(state.preferences.backendProvider)
    val activeProvider = viewModel.repository.activeBackendProvider()
    val backendConfig = BackendRegistry.currentConfig
    var proxyUrlDraft by remember(state.preferences.backendProxyUrl, backendConfig.proxyBaseUrl) {
        mutableStateOf(state.preferences.backendProxyUrl.ifBlank { backendConfig.proxyBaseUrl })
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Infrastruktur Backend Aman (Tanpa API Key di APK)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Aplikasi tidak menyimpan API key atau secret di dalam APK. Semua koneksi cloud (Supabase, Firebase, maupun server mandiri) melewati Backend Proxy dengan sesi token pengguna.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Mode Aktif Saat Ini")
                        StatusPill(activeProvider.label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Status Koneksi")
                        StatusPill(state.connectionState.label, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }

                    HorizontalDivider()

                    OutlinedTextField(
                        value = proxyUrlDraft,
                        onValueChange = { proxyUrlDraft = it },
                        label = { Text("URL Publik Server Proxy (tanpa API key)") },
                        placeholder = { Text("https://api.domain-anda.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("proxy_url_input")
                    )
                    Button(
                        onClick = { viewModel.setBackendProxyUrl(proxyUrlDraft) },
                        modifier = Modifier.fillMaxWidth().testTag("save_proxy_url_button")
                    ) {
                        Text("Terapkan URL Server Proxy")
                    }

                    HorizontalDivider()

                    BackendProviderType.entries.forEach { provider ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                RadioButton(
                                    selected = selectedProvider == provider,
                                    onClick = { viewModel.setBackendProvider(provider) }
                                )
                                Column {
                                    Text(provider.label, fontWeight = FontWeight.SemiBold)
                                    Text(provider.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (provider == BackendProviderType.BACKEND_PROXY) {
                                StatusPill(
                                    if (backendConfig.isProxyConfigured) "Siap" else "URL Kosong",
                                    if (backendConfig.isProxyConfigured) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    if (backendConfig.isProxyConfigured) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    HorizontalDivider()
                    Text("Sinkronisasi Terakhir: $lastSyncFormatted")
                    Text("Antrean Sinkronisasi Offline (Room): ${state.pendingSyncOps.size} operasi menunggu")
                    Button(onClick = { viewModel.syncNow() }, modifier = Modifier.fillMaxWidth().testTag("manual_sync_button")) {
                        Icon(Icons.Filled.Sync, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sinkronkan Sekarang")
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Push Notification (FCM)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Aktifkan Notifikasi Push")
                        Switch(
                            checked = state.preferences.pushNotificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.togglePushNotifications(enabled)
                                }
                            }
                        )
                    }
                    Text(
                        "Status Perangkat: ${if (state.preferences.fcmToken.isNotBlank()) "Terdaftar untuk menerima alert darurat, keuangan, dan pengumuman" else "Token perangkat sedang disiapkan"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
