package com.example.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.core.model.Resident
import com.example.core.model.ResidentStatus
import com.example.core.model.SplashScreenSettings
import com.example.core.network.BackendRegistry
import com.example.data.WargaRepository
import com.example.ui.theme.*
import java.io.File

@Composable
private fun ClusterEmblemImage(
    logoUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    if (logoUrl.isNotBlank()) {
        val model: Any = if (logoUrl.startsWith("/")) File(logoUrl) else logoUrl
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            placeholder = painterResource(id = R.drawable.logo_cisanggiri_c4),
            error = painterResource(id = R.drawable.logo_cisanggiri_c4),
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(CircleShape)
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.logo_cisanggiri_c4),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    }
}

@Composable
fun BrandSplashScreen(
    logoUrl: String = "",
    onTapSkip: () -> Unit
) {
    val scale = remember { Animatable(0.86f) }
    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CisanggiriSplashGreen)
            .clickable(onClick = onTapSkip)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        ClusterEmblemImage(
            logoUrl = logoUrl,
            contentDescription = "Logo Identitas Cluster",
            modifier = Modifier
                .size(204.dp)
                .scale(scale.value)
                .testTag("brand_splash_logo")
        )
    }
}

@Composable
fun WelcomeIntroScreen(
    splashSettings: SplashScreenSettings,
    clusterName: String = "",
    onUnlockAndEnter: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val requiresAppPassword = splashSettings.appPasswordRequired && splashSettings.appPasswordHash.isNotBlank()
    val headingTop = splashSettings.headingLine.ifBlank { "SELAMAT DATANG" }.uppercase()
    val identityTitle = splashSettings.title.ifBlank { clusterName.ifBlank { "WARGA CISANGGIRI 4" } }.uppercase()
    val formattedTitle = if (identityTitle.startsWith(headingTop)) identityTitle else "$headingTop\n$identityTitle"
    val description = splashSettings.subtitle.ifBlank {
        "Aplikasi Ini Dirancang Untuk Memudahkan Komunikasi dan Manajemen di Lingkungan ${clusterName.ifBlank { "Gang Cisanggiri 4" }}."
    }
    val footerVersion = splashSettings.footerVersion.ifBlank { "SMART COMMUNITY SYSTEM V4.0" }.uppercase()

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_cluster_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            CisanggiriWelcomeScrimTop,
                            CisanggiriWelcomeScrimMid,
                            CisanggiriWelcomeScrimBottom
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(bottom = 52.dp),
                shape = RoundedCornerShape(28.dp),
                color = CisanggiriWelcomeCardSurface,
                border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.65f)),
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 28.dp, vertical = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ClusterEmblemImage(
                        logoUrl = splashSettings.logoUrl,
                        contentDescription = identityTitle,
                        modifier = Modifier
                            .size(118.dp)
                            .shadow(16.dp, CircleShape, ambientColor = EmeraldPrimary, spotColor = Color.Black)
                    )

                    Spacer(Modifier.height(24.dp))

                    Text(
                        text = formattedTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 31.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary)
                    )

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 23.sp
                        ),
                        color = CisanggiriTextSecondary,
                        textAlign = TextAlign.Center
                    )

                    if (requiresAppPassword) {
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; errorMsg = null },
                            label = { Text("Kata Sandi Aplikasi", color = CisanggiriTextMuted) },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Tampilkan sandi",
                                        tint = CisanggiriTextMuted
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = darkAuthFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("splash_password_input")
                        )
                        if (errorMsg != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Spacer(Modifier.height(28.dp))

                    Button(
                        onClick = {
                            if (requiresAppPassword) {
                                if (WargaRepository.hashPin(password) == splashSettings.appPasswordHash) {
                                    onUnlockAndEnter()
                                } else {
                                    errorMsg = "Kata sandi aplikasi tidak valid."
                                }
                            } else {
                                onUnlockAndEnter()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CisanggiriWelcomeButton,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("welcome_enter_button")
                    ) {
                        Text(
                            text = "MASUK APLIKASI",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary)
                    )
                    Text(
                        text = "SYSTEM ONLINE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 3.sp
                        ),
                        color = CisanggiriTextMuted
                    )
                }
                Text(
                    text = footerVersion,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 2.8.sp
                    ),
                    color = CisanggiriTextFooter
                )
            }
        }
    }
}

@Composable
fun LoginScreen(
    clusterName: String,
    splashSettings: SplashScreenSettings = SplashScreenSettings(),
    residents: List<Resident>,
    adminPasswordHashOverride: String,
    onLoginUsername: (String, String) -> Unit,
    onLoginResident: (Resident, String) -> Unit,
    onLoginEmail: (String, String) -> Unit,
    onClaimAdminPassword: (String) -> Unit,
    onSyncData: () -> Unit,
    onRegister: (name: String, address: String, phone: String, email: String, pin: String, asInitialAdmin: Boolean) -> Unit
) {
    // 0 = Warga, 1 = Pengurus / Admin
    var roleTab by remember { mutableIntStateOf(0) }
    var pengurusAuthMode by remember { mutableIntStateOf(0) } // 0 = User Name / Admin, 1 = Email Supabase

    var selectedResident by remember { mutableStateOf<Resident?>(null) }
    var showResidentPicker by remember { mutableStateOf(false) }

    var wargaPassword by remember { mutableStateOf("") }
    var wargaPasswordVisible by remember { mutableStateOf(false) }

    var usernameInput by remember { mutableStateOf("admin") }
    var pengurusPassword by remember { mutableStateOf("") }
    var pengurusPasswordVisible by remember { mutableStateOf(false) }

    var emailInput by remember { mutableStateOf("") }
    var emailPassword by remember { mutableStateOf("") }
    var emailPasswordVisible by remember { mutableStateOf(false) }

    var claimPasswordInput by remember { mutableStateOf("") }
    var showRegisterDialog by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var showProposalDialog by remember { mutableStateOf(false) }

    val sysAdmin = remember(residents) {
        residents.firstOrNull { it.id == "sys-admin" || it.username.equals("admin", ignoreCase = true) }
    }
    val adminNeedsPasswordClaim = sysAdmin != null &&
        sysAdmin.pinHash.isBlank() &&
        adminPasswordHashOverride.isBlank()

    val activeResidents = remember(residents) {
        residents.filter { it.status == ResidentStatus.AKTIF && it.id != "sys-admin" }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(CisanggiriLoginBgTop, CisanggiriLoginBgMid, CisanggiriLoginBgBottom)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = CisanggiriLoginCard,
            border = BorderStroke(1.dp, CisanggiriLoginCardBorder),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(18.dp),
                            ambientColor = EmeraldPrimary,
                            spotColor = EmeraldPrimary
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDark))),
                    contentAlignment = Alignment.Center
                ) {
                    ClusterEmblemImage(
                        logoUrl = splashSettings.logoUrl,
                        contentDescription = clusterName,
                        modifier = Modifier.size(52.dp)
                    )
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "Selamat Datang",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "Aplikasi Manajemen ${clusterName.ifBlank { "Gang CISANGGIRI 4" }}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = CisanggiriTextMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(22.dp))

                // Segmented Role Pill (Warga | Pengurus / Admin)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CisanggiriTabTrack,
                    border = BorderStroke(1.dp, CisanggiriTabBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RoleSegmentTab(
                            title = "Warga",
                            selected = roleTab == 0,
                            onClick = { roleTab = 0 },
                            modifier = Modifier.weight(1f).testTag("tab_warga")
                        )
                        RoleSegmentTab(
                            title = "Pengurus / Admin",
                            selected = roleTab == 1,
                            onClick = { roleTab = 1 },
                            modifier = Modifier.weight(1f).testTag("tab_pengurus_admin")
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                if (roleTab == 0) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Pilih Nama Warga",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )

                        Surface(
                            onClick = { showResidentPicker = true },
                            shape = RoundedCornerShape(14.dp),
                            color = CisanggiriInputBg,
                            border = BorderStroke(1.dp, CisanggiriInputBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("resident_dropdown")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = selectedResident?.let { "${it.name} (${it.address})" }
                                        ?: "Klik untuk cari nama Warga...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selectedResident != null) Color.White else CisanggiriTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Pilih warga",
                                    tint = CisanggiriTextMuted
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    append("Tersedia: ")
                                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                        append("${activeResidents.size}")
                                    }
                                    append(" warga")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CisanggiriTextMuted
                            )
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onSyncData)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("sync_residents_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sync,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Sinkron Data",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = EmeraldPrimary
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = "Password",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )

                        OutlinedTextField(
                            value = wargaPassword,
                            onValueChange = { wargaPassword = it },
                            placeholder = { Text("Masukkan password...", color = CisanggiriTextFooter) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = CisanggiriTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { wargaPasswordVisible = !wargaPasswordVisible }) {
                                    Icon(
                                        imageVector = if (wargaPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Tampilkan password",
                                        tint = CisanggiriTextMuted
                                    )
                                }
                            },
                            visualTransformation = if (wargaPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = darkAuthFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("resident_pin_input")
                        )

                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            Text(
                                text = "Lupa Password?",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = EmeraldPrimary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showForgotPasswordDialog = true }
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                                    .testTag("forgot_password_link")
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        val canSubmitWarga = selectedResident != null && wargaPassword.isNotBlank()
                        Button(
                            onClick = { selectedResident?.let { onLoginResident(it, wargaPassword) } },
                            enabled = canSubmitWarga,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CisanggiriTabActive,
                                contentColor = Color.White,
                                disabledContainerColor = CisanggiriButtonMuted,
                                disabledContentColor = CisanggiriTextMuted
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("resident_login_button")
                        ) {
                            Text(
                                text = "Masuk Aplikasi",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (adminNeedsPasswordClaim) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = EmeraldContainerDark.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Aktivasi Awal Akun Sistem (admin)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Tetapkan password awal untuk akun sistem 'admin'. Password dapat diperbarui kapan saja di menu Pengaturan.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CisanggiriTextSecondary
                                    )
                                    OutlinedTextField(
                                        value = claimPasswordInput,
                                        onValueChange = { claimPasswordInput = it },
                                        placeholder = { Text("Password awal minimal 6 karakter", color = CisanggiriTextFooter) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = darkAuthFieldColors(),
                                        modifier = Modifier.fillMaxWidth().testTag("claim_admin_password_input")
                                    )
                                    Button(
                                        onClick = { onClaimAdminPassword(claimPasswordInput) },
                                        enabled = claimPasswordInput.length >= 6,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CisanggiriTabActive, contentColor = Color.White),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("claim_admin_password_button")
                                    ) {
                                        Text("Aktifkan & Masuk sebagai admin", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = pengurusAuthMode == 0,
                                onClick = { pengurusAuthMode = 0 },
                                label = { Text("User Name / Admin") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CisanggiriTabActive,
                                    selectedLabelColor = Color.White,
                                    labelColor = CisanggiriTextMuted
                                )
                            )
                            FilterChip(
                                selected = pengurusAuthMode == 1,
                                onClick = { pengurusAuthMode = 1 },
                                label = { Text("Email Cloud") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CisanggiriTabActive,
                                    selectedLabelColor = Color.White,
                                    labelColor = CisanggiriTextMuted
                                )
                            )
                        }

                        if (pengurusAuthMode == 0) {
                            Text(
                                text = "User Name",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                            OutlinedTextField(
                                value = usernameInput,
                                onValueChange = { usernameInput = it },
                                placeholder = { Text("admin", color = CisanggiriTextFooter) },
                                leadingIcon = {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = EmeraldPrimary)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = darkAuthFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("username_input")
                            )

                            Text(
                                text = "Password",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                            OutlinedTextField(
                                value = pengurusPassword,
                                onValueChange = { pengurusPassword = it },
                                placeholder = { Text("Masukkan password pengurus...", color = CisanggiriTextFooter) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = CisanggiriTextMuted, modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    IconButton(onClick = { pengurusPasswordVisible = !pengurusPasswordVisible }) {
                                        Icon(
                                            imageVector = if (pengurusPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Tampilkan password",
                                            tint = CisanggiriTextMuted
                                        )
                                    }
                                },
                                visualTransformation = if (pengurusPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = darkAuthFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("pin_input")
                            )

                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                Text(
                                    text = "Lupa Password?",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = EmeraldPrimary,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showForgotPasswordDialog = true }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                )
                            }

                            Button(
                                onClick = { onLoginUsername(usernameInput, pengurusPassword) },
                                enabled = usernameInput.isNotBlank() && pengurusPassword.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CisanggiriTabActive,
                                    contentColor = Color.White,
                                    disabledContainerColor = CisanggiriButtonMuted,
                                    disabledContentColor = CisanggiriTextMuted
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("login_button")
                            ) {
                                Text("Masuk Aplikasi", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        } else {
                            if (!BackendRegistry.currentConfig.isProxyConfigured) {
                                Text(
                                    text = "Mode lokal aktif. Atur URL Server Proxy di menu Monitoring Infrastruktur untuk login akun email cloud (tanpa API key di APK).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberWarning
                                )
                            }
                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                label = { Text("Email Terdaftar", color = CisanggiriTextMuted) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = darkAuthFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("email_input")
                            )
                            OutlinedTextField(
                                value = emailPassword,
                                onValueChange = { emailPassword = it },
                                label = { Text("Password", color = CisanggiriTextMuted) },
                                trailingIcon = {
                                    IconButton(onClick = { emailPasswordVisible = !emailPasswordVisible }) {
                                        Icon(
                                            imageVector = if (emailPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Tampilkan password",
                                            tint = CisanggiriTextMuted
                                        )
                                    }
                                },
                                visualTransformation = if (emailPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = darkAuthFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("password_input")
                            )
                            Button(
                                onClick = { onLoginEmail(emailInput, emailPassword) },
                                enabled = emailInput.isNotBlank() && emailPassword.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CisanggiriTabActive,
                                    contentColor = Color.White,
                                    disabledContainerColor = CisanggiriButtonMuted,
                                    disabledContentColor = CisanggiriTextMuted
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("login_email_button")
                            ) {
                                Text("Masuk dengan Akun Email", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showRegisterDialog = true }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("open_register_button"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Belum terdaftar? ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CisanggiriTextMuted
                    )
                    Text(
                        text = "Buat Akun Baru",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldPrimary
                    )
                }

                Spacer(Modifier.height(12.dp))

                HorizontalDivider(color = CisanggiriTabBorder)

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showProposalDialog = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("proposal_info_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = CisanggiriTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Lihat Proposal & Manfaat Aplikasi",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldPrimary
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = splashSettings.copyrightText.ifBlank { "© 2026 ABU UBAY AS - SUNDAWI" },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 1.6.sp
                    ),
                    color = CisanggiriTextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showResidentPicker) {
        ResidentSearchPickerDialog(
            residents = activeResidents,
            onDismiss = { showResidentPicker = false },
            onSelect = {
                selectedResident = it
                showResidentPicker = false
            }
        )
    }

    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            containerColor = CisanggiriLoginCard,
            titleContentColor = Color.White,
            textContentColor = CisanggiriTextSecondary,
            title = { Text("Bantuan Reset Password", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Jika lupa password akun warga, hubungi Ketua Gang, Bendahara, atau Admin untuk memperbarui password Anda di menu Daftar Warga. Untuk akun Admin sistem, password juga dapat diperbarui melalui menu Pengaturan setelah masuk."
                )
            },
            confirmButton = {
                TextButton(onClick = { showForgotPasswordDialog = false }) {
                    Text("Mengerti", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showProposalDialog) {
        AlertDialog(
            onDismissRequest = { showProposalDialog = false },
            containerColor = CisanggiriLoginCard,
            titleContentColor = Color.White,
            textContentColor = CisanggiriTextSecondary,
            title = { Text("Proposal & Manfaat Aplikasi Cisanggiri 4", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Sistem Warga Digital hadir untuk mewujudkan tata kelola lingkungan Gang Cisanggiri 4 yang transparan, aman, dan guyub:")
                    Text("• Transparansi Keuangan Real-Time: Iuran bulanan, kas RT/Gang, laporan pemasukan-pengeluaran, dan kwitansi otomatis.")
                    Text("• Jadwal Ronda & Jimpitan Digital: Absensi regu ronda, penarikan jimpitan terjadwal, serta kebijakan denda yang adil.")
                    Text("• Layanan Surat & Keamanan: Pengajuan surat pengantar PDF berjenjang, tombol darurat Panic Button GPS, laporan tamu, dan pantau rumah.")
                    Text("• Partisipasi Warga: Voting, pemilu digital, kotak aspirasi, koperasi, donasi, dan bank sampah lingkungan.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showProposalDialog = false }) {
                    Text("Tutup", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showRegisterDialog) {
        RegisterResidentDialog(
            isFirstUser = residents.isEmpty(),
            onDismiss = { showRegisterDialog = false },
            onSubmit = { name, addr, phone, email, pin, isAdmin ->
                onRegister(name, addr, phone, email, pin, isAdmin)
                showRegisterDialog = false
            }
        )
    }
}

@Composable
private fun RoleSegmentTab(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) CisanggiriTabActive else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (selected) Color.White else CisanggiriTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ResidentSearchPickerDialog(
    residents: List<Resident>,
    onDismiss: () -> Unit,
    onSelect: (Resident) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(residents, query) {
        residents.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.address.contains(query, ignoreCase = true)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CisanggiriLoginCard,
            border = BorderStroke(1.dp, CisanggiriLoginCardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pilih Nama Warga",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = CisanggiriTextMuted)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Ketik nama atau blok rumah...", color = CisanggiriTextFooter) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = EmeraldPrimary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = darkAuthFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("resident_search_input")
                )

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada data warga aktif. Tekan Sinkron Data atau Buat Akun Baru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CisanggiriTextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        items(filtered, key = { it.id }) { res ->
                            Surface(
                                onClick = { onSelect(res) },
                                shape = RoundedCornerShape(12.dp),
                                color = CisanggiriInputBg,
                                border = BorderStroke(1.dp, CisanggiriInputBorder.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = res.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${res.address} • ${res.role.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CisanggiriTextMuted
                                        )
                                    }
                                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = EmeraldPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun darkAuthFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = EmeraldPrimary,
    focusedContainerColor = CisanggiriInputBg,
    unfocusedContainerColor = CisanggiriInputBg,
    focusedBorderColor = EmeraldPrimary,
    unfocusedBorderColor = CisanggiriInputBorder
)

@Composable
fun RegisterResidentDialog(
    isFirstUser: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (name: String, address: String, phone: String, email: String, pin: String, asInitialAdmin: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var asAdmin by remember { mutableStateOf(isFirstUser) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CisanggiriLoginCard,
        titleContentColor = Color.White,
        textContentColor = CisanggiriTextSecondary,
        title = { Text(if (isFirstUser) "Inisialisasi Admin Cluster" else "Pendaftaran Warga Baru", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Lengkap Kepala Keluarga", color = CisanggiriTextMuted) },
                    singleLine = true,
                    colors = darkAuthFieldColors()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Alamat / Blok (misal Blok C4 No. 5)", color = CisanggiriTextMuted) },
                    singleLine = true,
                    colors = darkAuthFieldColors()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Nomor WhatsApp", color = CisanggiriTextMuted) },
                    singleLine = true,
                    colors = darkAuthFieldColors()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (opsional)", color = CisanggiriTextMuted) },
                    singleLine = true,
                    colors = darkAuthFieldColors()
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("Password / PIN (min. 4 karakter)", color = CisanggiriTextMuted) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    colors = darkAuthFieldColors()
                )
                if (isFirstUser) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = asAdmin, onCheckedChange = { asAdmin = it })
                        Text("Tetapkan sebagai Pengurus Admin Utama", color = Color.White)
                    }
                } else {
                    Text(
                        "Akun baru berstatus 'Menunggu Persetujuan' hingga disetujui Pengurus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CisanggiriTextMuted
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(name, address, phone, email, pin, asAdmin) },
                enabled = name.isNotBlank() && address.isNotBlank() && pin.length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = CisanggiriTabActive, contentColor = Color.White)
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = CisanggiriTextMuted) }
        }
    )
}
