package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.PanicAlert
import com.example.core.model.PrivateMessage
import com.example.ui.WargaUiState
import com.example.ui.navigation.AppRoute
import com.example.ui.navigation.DrawerGroup
import com.example.ui.navigation.NavigationCatalog
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    state: WargaUiState,
    currentRoute: AppRoute,
    onNavigate: (AppRoute) -> Unit,
    onLogout: () -> Unit,
    onSync: () -> Unit,
    onResolvePanic: (PanicAlert) -> Unit,
    onMarkMessageRead: (PrivateMessage) -> Unit,
    snackbarHostState: SnackbarHostState,
    content: @Composable (PaddingValues) -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val visibleItems = remember(state.currentUser, state.settings.featureToggles) {
        NavigationCatalog.visibleMenuItems(state.currentUser, state.settings.featureToggles)
    }
    val grouped = remember(visibleItems) {
        DrawerGroup.entries.mapNotNull { group ->
            val items = visibleItems.filter { it.group == group }
            if (items.isEmpty()) null else group to items
        }
    }

    val activePanic = state.panicAlerts.firstOrNull { it.status == "Aktif" }
    val unreadPopupMessage = state.privateMessages.firstOrNull {
        it.receiverId == state.currentUser?.id && !it.isRead
    }
    var dismissedPanicId by remember { mutableStateOf<String?>(null) }
    var dismissedMsgId by remember { mutableStateOf<String?>(null) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.widthIn(max = 310.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = state.settings.clusterName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val user = state.currentUser
                    if (user != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(user.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${user.role.label} • ${user.address}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider()
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    grouped.forEach { (group, items) ->
                        item(key = "hdr_${group.name}") {
                            Text(
                                text = group.title.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        items(items, key = { it.testTag }) { item ->
                            NavigationDrawerItem(
                                label = {
                                    Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                selected = currentRoute == item.route,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onNavigate(item.route)
                                },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                modifier = Modifier
                                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                                    .testTag(item.testTag)
                            )
                        }
                    }
                }
                HorizontalDivider()
                NavigationDrawerItem(
                    label = { Text("Keluar Akun") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onLogout()
                    },
                    icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Keluar") },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("logout_button")
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    ) {
        val currentTitle = NavigationCatalog.allMenuItems.firstOrNull { it.route == currentRoute }?.label ?: "Beranda"
        val unreadCount = state.privateMessages.count { it.receiverId == state.currentUser?.id && !it.isRead } +
            state.notifications.count { it.residentId == state.currentUser?.id && !it.isRead }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(currentTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                state.connectionState.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("drawer_menu_button")
                        ) {
                            Icon(Icons.Filled.Menu, contentDescription = "Buka menu navigasi")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onSync,
                            modifier = Modifier.testTag("sync_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = "Sinkronkan data")
                        }
                        IconButton(
                            onClick = { onNavigate(AppRoute.Inbox) },
                            modifier = Modifier.testTag("inbox_shortcut_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text(unreadCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = "Kotak Masuk & Notifikasi")
                            }
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    val quickItems = listOf(
                        Triple(AppRoute.Dashboard, "Beranda", Icons.Filled.Home),
                        Triple(AppRoute.Fees, "Iuran", Icons.Filled.Payments),
                        Triple(AppRoute.Patrol, "Ronda", Icons.Filled.NightlightRound),
                        Triple(AppRoute.Announcements, "Info", Icons.Filled.Campaign),
                        Triple(AppRoute.PanicCenter, "Darurat", Icons.Filled.Warning)
                    )
                    quickItems.forEach { (route, label, icon) ->
                        if (NavigationCatalog.canAccess(state.currentUser, route, state.settings.featureToggles)) {
                            NavigationBarItem(
                                selected = currentRoute == route,
                                onClick = { onNavigate(route) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(modifier = Modifier.padding(innerPadding)) {
                if (activePanic != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        onClick = { onNavigate(AppRoute.PanicCenter) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = "Darurat aktif", tint = MaterialTheme.colorScheme.error)
                            Text(
                                text = "DARURAT AKTIF: ${activePanic.category.label} - ${activePanic.residentName} (${activePanic.address})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content(PaddingValues(0.dp))
                }
            }
        }
    }

    if (activePanic != null && dismissedPanicId != activePanic.id) {
        AlertDialog(
            onDismissRequest = { dismissedPanicId = activePanic.id },
            containerColor = MaterialTheme.colorScheme.errorContainer,
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(36.dp)) },
            title = { Text("SINYAL DARURAT AKTIF!", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Kategori: ${activePanic.category.label}", fontWeight = FontWeight.Bold)
                    Text("Warga: ${activePanic.residentName}")
                    Text("Alamat: ${activePanic.address}")
                    if (activePanic.latitude != null && activePanic.longitude != null) {
                        Text("Koordinat GPS: ${activePanic.latitude}, ${activePanic.longitude}")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResolvePanic(activePanic)
                        dismissedPanicId = activePanic.id
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Tangani / Selesai") }
            },
            dismissButton = {
                TextButton(onClick = {
                    dismissedPanicId = activePanic.id
                    onNavigate(AppRoute.PanicCenter)
                }) { Text("Buka Pusat Panik") }
            }
        )
    }

    if (unreadPopupMessage != null && dismissedMsgId != unreadPopupMessage.id && activePanic == null) {
        AlertDialog(
            onDismissRequest = { dismissedMsgId = unreadPopupMessage.id },
            icon = { Icon(Icons.Filled.MarkEmailUnread, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Pesan Masuk Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Dari: ${unreadPopupMessage.senderName}", fontWeight = FontWeight.SemiBold)
                    if (unreadPopupMessage.subject.isNotBlank()) {
                        Text(unreadPopupMessage.subject, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(unreadPopupMessage.body)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onMarkMessageRead(unreadPopupMessage)
                    dismissedMsgId = unreadPopupMessage.id
                }) { Text("Tandai Dibaca") }
            },
            dismissButton = {
                TextButton(onClick = {
                    dismissedMsgId = unreadPopupMessage.id
                    onNavigate(AppRoute.Inbox)
                }) { Text("Buka Kotak Masuk") }
            }
        )
    }
}
