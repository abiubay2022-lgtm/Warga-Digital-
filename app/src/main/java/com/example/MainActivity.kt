package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.model.ThemeAccent
import com.example.ui.MainViewModel
import com.example.ui.components.MainAppScaffold
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.aspiration.ElectionAndArchiveScreen
import com.example.ui.screens.aspiration.InboxScreen
import com.example.ui.screens.aspiration.PanicAndContactsScreen
import com.example.ui.screens.aspiration.SuggestionBoxScreen
import com.example.ui.screens.auth.BrandSplashScreen
import com.example.ui.screens.auth.LoginScreen
import com.example.ui.screens.auth.WelcomeIntroScreen
import com.example.ui.screens.community.*
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.finance.*
import com.example.ui.screens.management.*
import com.example.ui.screens.patrol.JimpitanScreen
import com.example.ui.screens.patrol.PatrolHistoryAndReviewScreen
import com.example.ui.screens.patrol.PatrolScheduleScreen
import com.example.ui.screens.services.*
import com.example.ui.screens.system.InfraMonitoringScreen
import com.example.ui.screens.system.LicenseAndDelegationScreen
import com.example.ui.screens.system.SettingsScreen
import com.example.ui.theme.WargaDigitalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as WargaDigitalApp
        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app.container.repository))
            val state by vm.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(state.statusMessage) {
                state.statusMessage?.let { msg ->
                    snackbarHostState.showSnackbar(msg)
                    vm.clearStatusMessage()
                }
            }

            val darkTheme = state.preferences.darkMode ?: isSystemInDarkTheme()
            val accent = ThemeAccent.fromRaw(state.preferences.themeAccent)

            WargaDigitalTheme(darkTheme = darkTheme, accent = accent) {
                when {
                    !state.brandSplashDone -> {
                        BrandSplashScreen(
                            logoUrl = state.settings.splashScreenSettings.logoUrl,
                            onTapSkip = vm::finishBrandSplash
                        )
                    }
                    (state.settings.splashScreenSettings.appPasswordRequired && !state.splashUnlocked) ||
                        (state.currentUser == null && !state.welcomeDismissed) -> {
                        WelcomeIntroScreen(
                            splashSettings = state.settings.splashScreenSettings,
                            clusterName = state.settings.clusterName,
                            onUnlockAndEnter = vm::enterFromWelcome
                        )
                    }
                    state.currentUser == null -> {
                        BackHandler { vm.returnToWelcome() }
                        Box(modifier = Modifier.fillMaxSize()) {
                            LoginScreen(
                                clusterName = state.settings.clusterName,
                                splashSettings = state.settings.splashScreenSettings,
                                residents = state.residents,
                                adminPasswordHashOverride = state.preferences.adminPasswordHashOverride,
                                onLoginUsername = vm::loginWithUsername,
                                onLoginResident = vm::loginWithResident,
                                onLoginEmail = vm::loginWithSupabaseEmail,
                                onClaimAdminPassword = vm::claimSystemAdminPassword,
                                onSyncData = vm::syncNow,
                                onRegister = vm::registerNewResident
                            )
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                            )
                        }
                    }
                    else -> {
                        val navController = rememberNavController()
                        val backStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute: AppRoute = remember(backStackEntry) {
                            when (backStackEntry?.destination?.route) {
                                AppRoute.Leadership::class.qualifiedName -> AppRoute.Leadership
                                AppRoute.AccountabilityReport::class.qualifiedName -> AppRoute.AccountabilityReport
                                AppRoute.ResidentList::class.qualifiedName -> AppRoute.ResidentList
                                AppRoute.AssetManagement::class.qualifiedName -> AppRoute.AssetManagement
                                AppRoute.PanitiaManagement::class.qualifiedName -> AppRoute.PanitiaManagement
                                AppRoute.GuestAndSecurity::class.qualifiedName -> AppRoute.GuestAndSecurity
                                AppRoute.AuditLogs::class.qualifiedName -> AppRoute.AuditLogs
                                AppRoute.QrScanner::class.qualifiedName -> AppRoute.QrScanner
                                AppRoute.LetterRequest::class.qualifiedName -> AppRoute.LetterRequest
                                AppRoute.HomeMonitoring::class.qualifiedName -> AppRoute.HomeMonitoring
                                AppRoute.WasteBank::class.qualifiedName -> AppRoute.WasteBank
                                AppRoute.DigitalCard::class.qualifiedName -> AppRoute.DigitalCard
                                AppRoute.FacilityBooking::class.qualifiedName -> AppRoute.FacilityBooking
                                AppRoute.Reports::class.qualifiedName -> AppRoute.Reports
                                AppRoute.Fees::class.qualifiedName -> AppRoute.Fees
                                AppRoute.IncidentalBills::class.qualifiedName -> AppRoute.IncidentalBills
                                AppRoute.Validation::class.qualifiedName -> AppRoute.Validation
                                AppRoute.ExpenseManagement::class.qualifiedName -> AppRoute.ExpenseManagement
                                AppRoute.CashFlow::class.qualifiedName -> AppRoute.CashFlow
                                AppRoute.Budgeting::class.qualifiedName -> AppRoute.Budgeting
                                AppRoute.BillMaster::class.qualifiedName -> AppRoute.BillMaster
                                AppRoute.Cooperative::class.qualifiedName -> AppRoute.Cooperative
                                AppRoute.Jimpitan::class.qualifiedName -> AppRoute.Jimpitan
                                AppRoute.PatrolReview::class.qualifiedName -> AppRoute.PatrolReview
                                AppRoute.AwardsLeaderboard::class.qualifiedName -> AppRoute.AwardsLeaderboard
                                AppRoute.Announcements::class.qualifiedName -> AppRoute.Announcements
                                AppRoute.Events::class.qualifiedName -> AppRoute.Events
                                AppRoute.WorkPrograms::class.qualifiedName -> AppRoute.WorkPrograms
                                AppRoute.Polling::class.qualifiedName -> AppRoute.Polling
                                AppRoute.Documents::class.qualifiedName -> AppRoute.Documents
                                AppRoute.Election::class.qualifiedName -> AppRoute.Election
                                AppRoute.Patrol::class.qualifiedName -> AppRoute.Patrol
                                AppRoute.Inbox::class.qualifiedName -> AppRoute.Inbox
                                AppRoute.SuggestionBox::class.qualifiedName -> AppRoute.SuggestionBox
                                AppRoute.PanicCenter::class.qualifiedName -> AppRoute.PanicCenter
                                AppRoute.Settings::class.qualifiedName -> AppRoute.Settings
                                AppRoute.License::class.qualifiedName -> AppRoute.License
                                AppRoute.DelegationAuthority::class.qualifiedName -> AppRoute.DelegationAuthority
                                AppRoute.InfraMonitoring::class.qualifiedName -> AppRoute.InfraMonitoring
                                else -> AppRoute.Dashboard
                            }
                        }

                        MainAppScaffold(
                            state = state,
                            currentRoute = currentRoute,
                            onNavigate = { target ->
                                navController.navigate(target) {
                                    launchSingleTop = true
                                }
                            },
                            onLogout = vm::logout,
                            onSync = vm::syncNow,
                            onResolvePanic = vm::resolvePanic,
                            onMarkMessageRead = vm::markMessageRead,
                            snackbarHostState = snackbarHostState
                        ) {
                            NavHost(navController = navController, startDestination = AppRoute.Dashboard) {
                                composable<AppRoute.Dashboard> {
                                    DashboardScreen(state = state, onNavigate = { navController.navigate(it) { launchSingleTop = true } })
                                }
                                composable<AppRoute.Leadership> { LeadershipAndLpjScreen(state, isLpjMode = false) }
                                composable<AppRoute.AccountabilityReport> { LeadershipAndLpjScreen(state, isLpjMode = true) }
                                composable<AppRoute.ResidentList> { ResidentListScreen(state, vm) }
                                composable<AppRoute.AssetManagement> { AssetManagementScreen(state, vm) }
                                composable<AppRoute.PanitiaManagement> { PanitiaManagementScreen(state, vm) }
                                composable<AppRoute.GuestAndSecurity> { GuestAndSecurityScreen(state, vm) }
                                composable<AppRoute.AuditLogs> { AuditLogsScreen(state) }
                                composable<AppRoute.QrScanner> { QrScannerScreen(state, vm) }

                                composable<AppRoute.LetterRequest> { LetterRequestScreen(state, vm) }
                                composable<AppRoute.HomeMonitoring> { HomeMonitoringScreen(state, vm) }
                                composable<AppRoute.WasteBank> { WasteBankScreen(state, vm) }
                                composable<AppRoute.DigitalCard> { DigitalCardScreen(state) }
                                composable<AppRoute.FacilityBooking> { FacilityBookingScreen(state, vm) }

                                composable<AppRoute.Reports> { ReportsScreen(state) }
                                composable<AppRoute.Fees> { FeesAndRekapScreen(state, vm) }
                                composable<AppRoute.IncidentalBills> { IncidentalBillsScreen(state, vm) }
                                composable<AppRoute.Validation> { ValidationScreen(state, vm) }
                                composable<AppRoute.ExpenseManagement> { ExpenseManagementScreen(state, vm) }
                                composable<AppRoute.CashFlow> { CashFlowScreen(state, vm) }
                                composable<AppRoute.Budgeting> { BudgetingScreen(state, vm) }
                                composable<AppRoute.BillMaster> { BillMasterScreen(state, vm) }

                                composable<AppRoute.Cooperative> { CooperativeScreen(state, vm) }
                                composable<AppRoute.Jimpitan> { JimpitanScreen(state, vm) }
                                composable<AppRoute.PatrolReview> { PatrolHistoryAndReviewScreen(state) }
                                composable<AppRoute.AwardsLeaderboard> { AwardsLeaderboardScreen(state) }
                                composable<AppRoute.Announcements> { AnnouncementsScreen(state, vm) }
                                composable<AppRoute.Events> { EventsScreen(state, vm) }
                                composable<AppRoute.WorkPrograms> { WorkProgramsScreen(state, vm) }
                                composable<AppRoute.Polling> { PollingScreen(state, vm) }
                                composable<AppRoute.Documents> { DocumentsScreen(state, vm) }

                                composable<AppRoute.Election> { ElectionAndArchiveScreen(state, vm) }
                                composable<AppRoute.Patrol> { PatrolScheduleScreen(state, vm) }
                                composable<AppRoute.Inbox> { InboxScreen(state, vm) }
                                composable<AppRoute.SuggestionBox> { SuggestionBoxScreen(state, vm) }
                                composable<AppRoute.PanicCenter> { PanicAndContactsScreen(state, vm) }

                                composable<AppRoute.Settings> { SettingsScreen(state, vm) }
                                composable<AppRoute.License> { LicenseAndDelegationScreen(state, vm, isDelegation = false) }
                                composable<AppRoute.DelegationAuthority> { LicenseAndDelegationScreen(state, vm, isDelegation = true) }
                                composable<AppRoute.InfraMonitoring> { InfraMonitoringScreen(state, vm) }
                            }
                        }
                    }
                }
            }
        }
    }
}
