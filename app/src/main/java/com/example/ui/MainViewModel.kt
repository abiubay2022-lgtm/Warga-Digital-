package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.database.LocalUserPreferences
import com.example.core.database.PendingSyncOperationEntity
import com.example.core.domain.FundCalculationEngine
import com.example.core.domain.PatrolFineEngine
import com.example.core.model.*
import com.example.core.network.BackendProviderType
import com.example.core.network.BackendRegistry
import com.example.core.network.RealtimeConnectionState
import com.example.data.WargaRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class WargaUiState(
    val isLoading: Boolean = true,
    val currentUser: Resident? = null,
    val preferences: LocalUserPreferences = LocalUserPreferences(),
    val connectionState: RealtimeConnectionState = RealtimeConnectionState.UNCONFIGURED,
    val pendingSyncOps: List<PendingSyncOperationEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val residents: List<Resident> = emptyList(),
    val payments: List<Payment> = emptyList(),
    val billTemplates: List<BillTemplate> = emptyList(),
    val cashFlow: List<CashFlowEntry> = emptyList(),
    val historicalFinancials: List<HistoricalFinancial> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val budgetItems: List<BudgetItem> = emptyList(),
    val workPrograms: List<WorkProgram> = emptyList(),
    val patrolGroups: List<PatrolGroup> = emptyList(),
    val patrolSchedules: List<PatrolSchedule> = emptyList(),
    val jimpitanHistory: List<JimpitanEntry> = emptyList(),
    val refundRequests: List<RefundRequest> = emptyList(),
    val participations: List<ParticipationRecord> = emptyList(),
    val announcements: List<Announcement> = emptyList(),
    val events: List<ClusterEvent> = emptyList(),
    val polls: List<Poll> = emptyList(),
    val elections: List<Election> = emptyList(),
    val nominations: List<Nomination> = emptyList(),
    val leadershipHistory: List<LeadershipHistory> = emptyList(),
    val suggestions: List<Suggestion> = emptyList(),
    val letterRequests: List<LetterRequest> = emptyList(),
    val guestReports: List<GuestReport> = emptyList(),
    val securityReports: List<SecurityReport> = emptyList(),
    val assets: List<AssetItem> = emptyList(),
    val bookings: List<FacilityBooking> = emptyList(),
    val homeMonitoring: List<HomeMonitoringRequest> = emptyList(),
    val wasteCategories: List<WasteCategory> = emptyList(),
    val wasteDeposits: List<WasteDeposit> = emptyList(),
    val campaigns: List<FundraisingCampaign> = emptyList(),
    val donations: List<Donation> = emptyList(),
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val panicAlerts: List<PanicAlert> = emptyList(),
    val privateMessages: List<PrivateMessage> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
    val cooperativeProducts: List<CooperativeProduct> = emptyList(),
    val cooperativeTransactions: List<CooperativeTransaction> = emptyList(),
    val documents: List<ClusterDocument> = emptyList(),
    val fundReport: DetailedFundReport = DetailedFundReport(emptyList(), 0L, 0L, 0L, emptyList(), emptyList()),
    val rekapIuran: List<RekapIuranRow> = emptyList(),
    val brandSplashDone: Boolean = false,
    val welcomeDismissed: Boolean = false,
    val splashUnlocked: Boolean = false,
    val statusMessage: String? = null
)

class MainViewModel(val repository: WargaRepository) : ViewModel() {

    private val _brandSplashDone = MutableStateFlow(false)
    private val _welcomeDismissed = MutableStateFlow(false)
    private val _splashUnlocked = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            delay(1500)
            _brandSplashDone.value = true
        }
    }

    private val financeStateFlow = combine(
        repository.payments,
        repository.cashFlow,
        repository.observeCollection<Expense>("expenses"),
        repository.jimpitanHistory,
        repository.observeCollection<HistoricalFinancial>("historical_financials")
    ) { payments, cashFlow, expenses, jimpitan, historical ->
        FinanceBundle(payments, cashFlow, expenses, jimpitan, historical)
    }

    private val corePeopleFlow = combine(
        repository.residents,
        repository.appSettings,
        repository.userPreferences,
        repository.connectionState,
        repository.pendingSyncOps
    ) { residents, settings, prefs, conn, pending ->
        CorePeopleBundle(residents, settings, prefs, conn, pending)
    }

    private val communityFlow = combine(
        repository.announcements,
        repository.observeCollection<ClusterEvent>("events"),
        repository.observeCollection<Poll>("polls"),
        repository.observeCollection<Election>("elections"),
        repository.observeCollection<Nomination>("nominations")
    ) { announcements, events, polls, elections, nominations ->
        CommunityBundle(announcements, events, polls, elections, nominations)
    }

    private val patrolFlow = combine(
        repository.patrolSchedules,
        repository.observeCollection<PatrolGroup>("patrol_groups"),
        repository.observeCollection<RefundRequest>("refund_requests"),
        repository.observeCollection<ParticipationRecord>("participations"),
        repository.observeCollection<LeadershipHistory>("leadership_history")
    ) { schedules, groups, refunds, participations, leadership ->
        PatrolBundle(schedules, groups, refunds, participations, leadership)
    }

    private val servicesFlow = combine(
        repository.observeCollection<LetterRequest>("letter_requests"),
        repository.observeCollection<GuestReport>("guest_reports"),
        repository.observeCollection<SecurityReport>("security_reports"),
        repository.observeCollection<AssetItem>("assets"),
        repository.observeCollection<FacilityBooking>("bookings")
    ) { letters, guests, security, assets, bookings ->
        ServicesBundle(letters, guests, security, assets, bookings)
    }

    private val extraServicesFlow = combine(
        repository.observeCollection<HomeMonitoringRequest>("home_monitoring_requests"),
        repository.observeCollection<WasteCategory>("waste_categories"),
        repository.observeCollection<WasteDeposit>("waste_deposits"),
        repository.observeCollection<FundraisingCampaign>("fundraising_campaigns"),
        repository.observeCollection<Donation>("donations")
    ) { homeMon, wasteCats, wasteDeps, campaigns, donations ->
        ExtraServicesBundle(homeMon, wasteCats, wasteDeps, campaigns, donations)
    }

    private val alertInboxFlow = combine(
        repository.panicAlerts,
        repository.privateMessages,
        repository.notifications,
        repository.observeCollection<Suggestion>("suggestions"),
        repository.observeCollection<EmergencyContact>("emergency_contacts")
    ) { panics, messages, notifs, suggestions, contacts ->
        AlertInboxBundle(panics, messages, notifs, suggestions, contacts)
    }

    private val miscFlow = combine(
        repository.observeCollection<BillTemplate>("bill_templates"),
        repository.observeCollection<BudgetItem>("budget_items"),
        repository.observeCollection<WorkProgram>("work_programs"),
        repository.observeCollection<AuditLog>("audit_logs"),
        repository.observeCollection<CooperativeProduct>("cooperative_products")
    ) { bills, budgets, prokers, audits, coopProds ->
        MiscBundle(bills, budgets, prokers, audits, coopProds)
    }

    private val misc2Flow = combine(
        repository.observeCollection<CooperativeTransaction>("cooperative_transactions"),
        repository.observeCollection<ClusterDocument>("cluster_documents"),
        _brandSplashDone,
        _welcomeDismissed,
        _splashUnlocked,
        _statusMessage
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        Misc2Bundle(
            coopTx = arr[0] as List<CooperativeTransaction>,
            docs = arr[1] as List<ClusterDocument>,
            brandSplashDone = arr[2] as Boolean,
            welcomeDismissed = arr[3] as Boolean,
            unlocked = arr[4] as Boolean,
            msg = arr[5] as String?
        )
    }

    val uiState: StateFlow<WargaUiState> = combine(
        corePeopleFlow,
        financeStateFlow,
        communityFlow,
        patrolFlow,
        servicesFlow,
        extraServicesFlow,
        alertInboxFlow,
        miscFlow,
        misc2Flow
    ) { arr ->
        val people = arr[0] as CorePeopleBundle
        val fin = arr[1] as FinanceBundle
        val comm = arr[2] as CommunityBundle
        val pat = arr[3] as PatrolBundle
        val srv = arr[4] as ServicesBundle
        val ext = arr[5] as ExtraServicesBundle
        val alt = arr[6] as AlertInboxBundle
        val msc = arr[7] as MiscBundle
        val msc2 = arr[8] as Misc2Bundle

        val currentUser = people.residents.firstOrNull { it.id == people.prefs.loggedInResidentId }
        val report = FundCalculationEngine.getDetailedFundReport(
            cashFlow = fin.cashFlow,
            payments = fin.payments,
            expenses = fin.expenses,
            jimpitanHistory = fin.jimpitan,
            residents = people.residents,
            historicalFinancials = fin.historical,
            feeAllocationSettings = people.settings.feeAllocationSettings
        )
        val rekap = FundCalculationEngine.buildRekapIuranRows(
            payments = fin.payments,
            jimpitanHistory = fin.jimpitan,
            residents = people.residents
        )

        WargaUiState(
            isLoading = false,
            currentUser = currentUser,
            preferences = people.prefs,
            connectionState = people.conn,
            pendingSyncOps = people.pending,
            settings = people.settings,
            residents = people.residents,
            payments = fin.payments,
            billTemplates = msc.bills,
            cashFlow = report.sanitizedCashFlow,
            historicalFinancials = fin.historical,
            expenses = fin.expenses,
            budgetItems = msc.budgets,
            workPrograms = msc.prokers,
            patrolGroups = pat.groups,
            patrolSchedules = pat.schedules,
            jimpitanHistory = fin.jimpitan,
            refundRequests = pat.refunds,
            participations = pat.participations,
            announcements = comm.announcements,
            events = comm.events,
            polls = comm.polls,
            elections = comm.elections,
            nominations = comm.nominations,
            leadershipHistory = pat.leadership,
            suggestions = alt.suggestions,
            letterRequests = srv.letters,
            guestReports = srv.guests,
            securityReports = srv.security,
            assets = srv.assets,
            bookings = srv.bookings,
            homeMonitoring = ext.homeMon,
            wasteCategories = ext.wasteCats,
            wasteDeposits = ext.wasteDeps,
            campaigns = ext.campaigns,
            donations = ext.donations,
            emergencyContacts = alt.contacts,
            panicAlerts = alt.panics,
            privateMessages = alt.messages,
            notifications = alt.notifs,
            auditLogs = msc.audits,
            cooperativeProducts = msc.coopProds,
            cooperativeTransactions = msc2.coopTx,
            documents = msc2.docs,
            fundReport = report,
            rekapIuran = rekap,
            brandSplashDone = msc2.brandSplashDone,
            welcomeDismissed = msc2.welcomeDismissed,
            splashUnlocked = msc2.unlocked,
            statusMessage = msc2.msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WargaUiState())

    fun finishBrandSplash() { _brandSplashDone.value = true }
    fun enterFromWelcome() {
        _welcomeDismissed.value = true
        _splashUnlocked.value = true
    }
    fun returnToWelcome() { _welcomeDismissed.value = false }
    fun unlockSplash() { _splashUnlocked.value = true }
    fun clearStatusMessage() { _statusMessage.value = null }
    fun showMessage(msg: String) { _statusMessage.value = msg }

    fun loginWithResident(resident: Resident, pin: String) {
        viewModelScope.launch {
            val expectedHash = if (resident.id == "sys-admin") {
                uiState.value.preferences.adminPasswordHashOverride.ifBlank { resident.pinHash }
            } else {
                resident.pinHash
            }
            if (expectedHash.isBlank()) {
                _statusMessage.value = "Password belum diaktifkan. Gunakan formulir aktivasi admin atau atur Secrets."
                return@launch
            }
            val inputHash = WargaRepository.hashPin(pin)
            if (expectedHash != inputHash) {
                _statusMessage.value = "User Name atau Password tidak sesuai."
                return@launch
            }
            if (resident.status != ResidentStatus.AKTIF) {
                _statusMessage.value = "Akun Anda berstatus '${resident.status.label}'. Hubungi pengurus."
                return@launch
            }
            repository.setLoggedInResident(resident.id)
        }
    }

    fun loginWithUsername(usernameOrName: String, password: String) {
        val clean = usernameOrName.trim()
        val matched = uiState.value.residents.firstOrNull {
            it.username.equals(clean, ignoreCase = true) || it.name.equals(clean, ignoreCase = true)
        }
        if (matched == null) {
            _statusMessage.value = "Akun '$clean' tidak ditemukan."
            return
        }
        loginWithResident(matched, password)
    }

    fun claimSystemAdminPassword(newPassword: String) {
        viewModelScope.launch {
            val admin = uiState.value.residents.firstOrNull {
                it.id == "sys-admin" || it.username.equals("admin", ignoreCase = true)
            } ?: return@launch
            val existingHash = uiState.value.preferences.adminPasswordHashOverride.ifBlank { admin.pinHash }
            if (existingHash.isNotBlank()) {
                _statusMessage.value = "Password admin sudah aktif. Silakan masuk atau ubah dari Pengaturan."
                return@launch
            }
            if (newPassword.length < 6) {
                _statusMessage.value = "Password minimal 6 karakter."
                return@launch
            }
            repository.updateResidentPassword(admin, newPassword)
            repository.setLoggedInResident(admin.id)
            _statusMessage.value = "Password admin berhasil diaktifkan."
        }
    }

    fun updateCurrentPassword(currentPassword: String, newPassword: String) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val expectedHash = if (user.id == "sys-admin") {
                uiState.value.preferences.adminPasswordHashOverride.ifBlank { user.pinHash }
            } else {
                user.pinHash
            }
            if (expectedHash.isNotBlank() && WargaRepository.hashPin(currentPassword) != expectedHash) {
                _statusMessage.value = "Password saat ini tidak sesuai."
                return@launch
            }
            if (newPassword.length < 6) {
                _statusMessage.value = "Password baru minimal 6 karakter."
                return@launch
            }
            repository.updateResidentPassword(user, newPassword)
            _statusMessage.value = "Password akun berhasil diperbarui."
        }
    }

    fun loginWithSupabaseEmail(email: String, password: String) {
        viewModelScope.launch {
            if (!repository.isCloudSyncEnabled) {
                _statusMessage.value = "Konfigurasi backend cloud belum aktif. Atur Secrets di AI Studio atau pilih provider di Monitoring Infrastruktur."
                return@launch
            }
            val result = repository.signInEmail(email.trim(), password)
            result.onSuccess { authUid ->
                repository.syncAllTables()
                val matched = uiState.value.residents.firstOrNull {
                    it.authUserId == authUid || it.email.equals(email.trim(), ignoreCase = true)
                }
                if (matched != null) {
                    if (matched.status == ResidentStatus.AKTIF) {
                        repository.setLoggedInResident(matched.id)
                    } else {
                        _statusMessage.value = "Akun masih '${matched.status.label}'."
                    }
                } else {
                    _statusMessage.value = "Profil warga belum terdaftar untuk email ini."
                }
            }.onFailure {
                _statusMessage.value = "Login gagal: ${it.localizedMessage ?: "Periksa email/password"}"
            }
        }
    }

    fun registerNewResident(
        name: String,
        address: String,
        phone: String,
        email: String,
        pin: String,
        asInitialAdmin: Boolean
    ) {
        viewModelScope.launch {
            val id = "res-${UUID.randomUUID().toString().take(8)}"
            val isFirstUser = uiState.value.residents.isEmpty() && asInitialAdmin
            val resident = Resident(
                id = id,
                name = name.trim(),
                email = email.trim().ifBlank { null },
                phone = phone.trim().ifBlank { null },
                address = address.trim(),
                role = if (isFirstUser) ResidentRole.ADMIN else ResidentRole.WARGA,
                roles = if (isFirstUser) listOf(ResidentRole.ADMIN) else listOf(ResidentRole.WARGA),
                status = if (isFirstUser) ResidentStatus.AKTIF else ResidentStatus.MENUNGGU_PERSETUJUAN,
                pinHash = WargaRepository.hashPin(pin.ifBlank { "123456" })
            )
            repository.saveResident(resident, actor = if (isFirstUser) resident else null, action = AuditAction.CREATE)
            if (isFirstUser) {
                repository.setLoggedInResident(resident.id)
                _statusMessage.value = "Akun Pengurus Admin utama berhasil dibuat."
            } else {
                _statusMessage.value = "Pendaftaran terkirim dengan status Menunggu Persetujuan pengurus."
            }
        }
    }

    fun logout() {
        viewModelScope.launch { repository.signOut() }
    }

    fun syncNow() {
        viewModelScope.launch {
            repository.flushPendingSyncOps()
            repository.syncAllTables()
            _statusMessage.value = "Sinkronisasi data selesai."
        }
    }

    fun setDarkMode(enabled: Boolean?) {
        viewModelScope.launch { repository.setDarkMode(enabled) }
    }

    fun setThemeAccent(accent: ThemeAccent) {
        viewModelScope.launch {
            repository.setThemeAccent(accent.raw)
            val actor = uiState.value.currentUser
            if (actor != null && actor.isManagement) {
                repository.saveAppSettings(uiState.value.settings.copy(themeAccent = accent.raw), actor)
            }
        }
    }

    fun togglePushNotifications(enabled: Boolean) {
        viewModelScope.launch { repository.setPushNotificationsEnabled(enabled) }
    }

    fun setBackendProvider(provider: BackendProviderType) {
        viewModelScope.launch {
            repository.setBackendProvider(provider)
            val resolved = repository.activeBackendProvider()
            _statusMessage.value = "Backend dialihkan ke ${provider.label} (Aktif: ${resolved.label})."
        }
    }

    fun setBackendProxyUrl(url: String) {
        viewModelScope.launch {
            repository.setBackendProxyUrl(url)
            _statusMessage.value = if (url.isBlank()) {
                "URL Server Proxy dikosongkan. Aplikasi berjalan dalam mode lokal."
            } else {
                "URL Server Proxy diperbarui dan sinkronisasi dimulai."
            }
        }
    }

    // Finance & Payment actions
    fun submitPayment(
        title: String,
        period: String,
        amount: Long,
        expectedAmount: Long,
        type: String,
        targetFund: String,
        method: String,
        billTemplateId: String? = null,
        notes: String = "",
        proofBytes: ByteArray? = null,
        isAnonymous: Boolean = false,
        installmentNumber: Int? = null,
        gatheringChoice: String? = null,
        gatheringHandling: String? = null,
        autoApprove: Boolean = false
    ) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val payId = "pay-${UUID.randomUUID().toString().take(8)}"
            var proofUrl = ""
            if (proofBytes != null) {
                repository.uploadMedia("proofs/$payId.jpg", proofBytes).onSuccess { proofUrl = it }
            }
            val payment = Payment(
                id = payId,
                residentId = user.id,
                residentName = user.name,
                billTemplateId = billTemplateId,
                title = title,
                period = period,
                paymentDate = WargaRepository.todayIso(),
                amount = amount,
                expectedAmount = expectedAmount,
                type = type,
                targetFund = targetFund,
                status = if (autoApprove && user.isManagement) PaymentStatus.LUNAS else PaymentStatus.BELUM_DIVALIDASI,
                method = method,
                proofUrl = proofUrl,
                notes = notes,
                isAnonymous = isAnonymous,
                installmentNumber = installmentNumber,
                gatheringChoice = gatheringChoice,
                gatheringHandling = gatheringHandling,
                validatedBy = if (autoApprove && user.isManagement) user.name else null,
                validatedAt = if (autoApprove && user.isManagement) WargaRepository.nowIso() else null,
                createdAt = WargaRepository.nowIso()
            )
            repository.savePaymentAndSyncFinancials(payment, user, uiState.value.settings, user)
            _statusMessage.value = if (payment.status == PaymentStatus.LUNAS) {
                "Pembayaran tercatat Lunas dan Buku Kas tersinkronisasi."
            } else {
                "Pembayaran berhasil dikirim dan menunggu validasi pengurus."
            }
        }
    }

    fun validatePayment(payment: Payment, approve: Boolean, customSplit: CustomFeeSplit? = null) {
        val actor = uiState.value.currentUser ?: return
        if (!actor.isManagement) return
        viewModelScope.launch {
            val payer = uiState.value.residents.firstOrNull { it.id == payment.residentId }
            val updated = payment.copy(
                status = if (approve) PaymentStatus.LUNAS else PaymentStatus.DITOLAK,
                customFeeSplit = customSplit ?: payment.customFeeSplit,
                validatedBy = actor.name,
                validatedAt = WargaRepository.nowIso()
            )
            repository.savePaymentAndSyncFinancials(updated, payer, uiState.value.settings, actor)
            _statusMessage.value = if (approve) "Pembayaran disetujui (Lunas)." else "Pembayaran ditolak."
        }
    }

    fun submitExpense(title: String, category: String, amount: Long, targetFund: String, description: String) {
        val actor = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val id = "exp-${UUID.randomUUID().toString().take(8)}"
            val expense = Expense(
                id = id,
                title = title,
                description = description,
                category = category,
                amount = amount,
                date = WargaRepository.todayIso(),
                targetFund = targetFund,
                status = ExpenseStatus.MENUNGGU_PERSETUJUAN,
                requestedBy = actor.name,
                createdAt = WargaRepository.nowIso()
            )
            repository.upsertDomainItem("expenses", id, expense, actor, "Pengajuan pengeluaran $title")
            _statusMessage.value = "Pengajuan pengeluaran dikirim."
        }
    }

    fun reviewExpense(expense: Expense, approve: Boolean, reason: String = "") {
        val actor = uiState.value.currentUser ?: return
        if (!actor.isManagement) return
        viewModelScope.launch {
            val updated = expense.copy(
                status = if (approve) ExpenseStatus.DISETUJUI else ExpenseStatus.DITOLAK,
                approvedBy = actor.name,
                approvedAt = WargaRepository.nowIso(),
                rejectionReason = if (approve) null else reason
            )
            repository.upsertDomainItem("expenses", updated.id, updated, actor, "Review pengeluaran ${updated.title}: ${updated.status.label}")
            if (approve) {
                repository.saveCashFlowEntry(
                    CashFlowEntry(
                        id = "exp-${updated.id}",
                        date = updated.date,
                        type = "expense",
                        category = updated.category,
                        description = updated.title,
                        amount = updated.amount,
                        targetFund = updated.targetFund,
                        sourceId = updated.id,
                        sourceType = "expense",
                        createdBy = actor.name
                    )
                )
            }
            _statusMessage.value = "Pengeluaran ${updated.status.label}."
        }
    }

    fun saveManualCashFlow(type: String, category: String, description: String, amount: Long, targetFund: String) {
        val actor = uiState.value.currentUser ?: return
        if (!actor.isManagement) return
        viewModelScope.launch {
            val entry = CashFlowEntry(
                id = "cf-${UUID.randomUUID().toString().take(8)}",
                date = WargaRepository.todayIso(),
                type = type,
                category = category,
                description = description,
                amount = amount,
                targetFund = targetFund,
                sourceType = "manual",
                createdBy = actor.name,
                createdAt = WargaRepository.nowIso()
            )
            repository.saveCashFlowEntry(entry)
            repository.logAudit(actor, AuditAction.CREATE, "cash_flow", entry.id, "Catat kas manual $description")
            _statusMessage.value = "Entri buku kas disimpan."
        }
    }

    fun saveBillTemplate(template: BillTemplate) {
        val actor = uiState.value.currentUser ?: return
        if (!actor.isManagement) return
        viewModelScope.launch {
            val id = template.id.ifBlank { "bill-${UUID.randomUUID().toString().take(8)}" }
            val saved = template.copy(id = id, createdAt = template.createdAt.ifBlank { WargaRepository.nowIso() })
            repository.upsertDomainItem("bill_templates", id, saved, actor, "Simpan master tagihan ${saved.title}")
            // Catatan aturan bisnis: tipe FINE tidak boleh didistribusikan otomatis ke seluruh warga!
            _statusMessage.value = if (saved.type == BillType.FINE) {
                "Template Denda disimpan (tidak didistribusikan otomatis ke warga)."
            } else {
                "Template tagihan ${saved.title} disimpan."
            }
        }
    }

    fun broadcastBillReminder(bill: BillTemplate) {
        val actor = uiState.value.currentUser ?: return
        if (!actor.isManagement) return
        viewModelScope.launch {
            val paidIds = uiState.value.payments
                .filter { it.billTemplateId == bill.id && it.status == PaymentStatus.LUNAS }
                .map { it.residentId }
                .toSet()
            val targets = uiState.value.residents
                .filter { it.status == ResidentStatus.AKTIF && it.id !in paidIds }
                .map { it.id }
            repository.broadcastManualPaymentReminder(bill, targets, actor)
            _statusMessage.value = "Pengingat tagihan dikirim ke ${targets.size} warga belum lunas."
        }
    }

    // Patrol & Jimpitan
    fun updatePatrolAttendance(schedule: PatrolSchedule, residentId: String, status: PatrolAttendanceStatus) {
        val actor = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val updated = schedule.copy(attendances = schedule.attendances + (residentId to status))
            repository.savePatrolScheduleAndEvaluateFines(
                schedule = updated,
                residents = uiState.value.residents,
                existingPayments = uiState.value.payments,
                settings = uiState.value.settings,
                actor = actor
            )
            _statusMessage.value = "Absensi ronda diperbarui (${status.label})."
        }
    }

    fun submitJimpitan(
        resident: Resident,
        date: String,
        amount: Long,
        stars: Int,
        mode: JimpitanEntryMode,
        notes: String = ""
    ) {
        val collector = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val entry = JimpitanEntry(
                id = "jim-${UUID.randomUUID().toString().take(8)}",
                date = date,
                residentId = resident.id,
                residentName = resident.name,
                amount = amount,
                stars = stars,
                collectorId = collector.id,
                collectorName = collector.name,
                entryMode = mode,
                period = date.take(7),
                notes = notes
            )
            repository.saveJimpitanEntry(entry)
            _statusMessage.value = "Jimpitan ${resident.name} tercatat (${mode.label})."
        }
    }

    // Services, Letters, Security, Panic, Community, Settings
    fun submitLetterRequest(letterType: String, purpose: String) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val id = "let-${UUID.randomUUID().toString().take(8)}"
            val letter = LetterRequest(
                id = id,
                residentId = user.id,
                residentName = user.name,
                letterType = letterType,
                purpose = purpose,
                status = LetterStatus.MENUNGGU_KETUA_GANG,
                createdAt = WargaRepository.nowIso()
            )
            repository.upsertDomainItem("letter_requests", id, letter, user, "Ajukan surat $letterType")
            _statusMessage.value = "Pengajuan surat pengantar berhasil dikirim."
        }
    }

    fun advanceLetterApproval(letter: LetterRequest, approve: Boolean, reason: String = "") {
        val actor = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val updated = if (!approve) {
                letter.copy(status = LetterStatus.DITOLAK, rejectionReason = reason)
            } else {
                when (letter.status) {
                    LetterStatus.MENUNGGU_KETUA_GANG -> letter.copy(
                        status = LetterStatus.MENUNGGU_KETUA_RT,
                        gangApprovedBy = actor.name
                    )
                    LetterStatus.MENUNGGU_KETUA_RT -> letter.copy(
                        status = LetterStatus.MENUNGGU_KETUA_RW,
                        rtApprovedBy = actor.name
                    )
                    LetterStatus.MENUNGGU_KETUA_RW -> letter.copy(
                        status = LetterStatus.DISETUJUI,
                        rwApprovedBy = actor.name,
                        letterNumber = letter.letterNumber.ifBlank { "SK/${letter.id.take(5).uppercase()}/${WargaRepository.currentYearMonth()}" }
                    )
                    else -> letter
                }
            }
            repository.upsertDomainItem("letter_requests", updated.id, updated, actor, "Approval surat ${updated.letterType}: ${updated.status.label}")
            repository.notifyFcm(
                residentIds = listOf(letter.residentId),
                channel = "letter",
                title = "Status Surat ${letter.letterType}",
                body = "Status surat Anda kini: ${updated.status.label}",
                referenceId = letter.id
            )
            _statusMessage.value = "Status surat diperbarui ke ${updated.status.label}."
        }
    }

    fun respondNomination(nomination: Nomination, accept: Boolean) {
        val actor = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val election = uiState.value.elections.firstOrNull { it.id == nomination.electionId }
            val updated = nomination.copy(
                status = if (accept) NominationStatus.DITERIMA else NominationStatus.DITOLAK,
                rejectionFineIssued = !accept
            )
            repository.upsertDomainItem("nominations", updated.id, updated, actor, "Respon pencalonan ${updated.position}: ${updated.status.label}")
            if (!accept && election != null) {
                val res = uiState.value.residents.firstOrNull { it.id == nomination.residentId }
                val fine = PatrolFineEngine.createNominationRejectionFine(
                    nomination = updated,
                    election = election,
                    fineAmount = uiState.value.settings.patrolInfoSettings.defaultFineAmount,
                    todayDate = WargaRepository.todayIso()
                )
                repository.savePaymentAndSyncFinancials(fine, res, uiState.value.settings, actor)
                _statusMessage.value = "Pencalonan ditolak; Denda Tolak Pencalonan diterbitkan otomatis."
            } else {
                _statusMessage.value = "Pencalonan diterima."
            }
        }
    }

    fun triggerPanic(category: PanicCategory, lat: Double?, lon: Double?) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val alert = PanicAlert(
                id = "pan-${UUID.randomUUID().toString().take(8)}",
                residentId = user.id,
                residentName = user.name,
                address = user.address,
                category = category,
                latitude = lat,
                longitude = lon,
                status = "Aktif",
                createdAt = WargaRepository.nowIso()
            )
            repository.triggerPanicAlert(alert)
            _statusMessage.value = "Sinyal Darurat (${category.label}) dikirim ke seluruh warga & petugas!"
        }
    }

    fun resolvePanic(alert: PanicAlert) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch { repository.resolvePanicAlert(alert, user) }
    }

    fun sendPrivateMessage(receiver: Resident, subject: String, body: String) {
        val sender = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val msg = PrivateMessage(
                id = "msg-${UUID.randomUUID().toString().take(8)}",
                senderId = sender.id,
                senderName = sender.name,
                receiverId = receiver.id,
                receiverName = receiver.name,
                subject = subject,
                body = body,
                isRead = false,
                createdAt = WargaRepository.nowIso()
            )
            repository.sendPrivateMessage(msg)
            _statusMessage.value = "Pesan terkirim ke ${receiver.name}."
        }
    }

    fun markMessageRead(msg: PrivateMessage) {
        viewModelScope.launch { repository.markMessageRead(msg) }
    }

    fun saveSettings(updatedSettings: AppSettings) {
        val actor = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.saveAppSettings(updatedSettings, actor)
            _statusMessage.value = "Pengaturan cluster berhasil disimpan."
        }
    }

    fun uploadClusterLogo(bytes: ByteArray, localFallbackPath: String, onUrlReady: (String) -> Unit) {
        viewModelScope.launch {
            if (repository.isCloudSyncEnabled) {
                val res = repository.uploadMedia("branding/cluster_logo_${System.currentTimeMillis()}.jpg", bytes)
                if (res.isSuccess) {
                    val url = res.getOrNull().orEmpty()
                    if (url.isNotBlank()) {
                        onUrlReady(url)
                        return@launch
                    }
                }
            }
            onUrlReady(localFallbackPath)
        }
    }

    inline fun <reified T : Any> saveCollectionRecord(collection: String, id: String, item: T, summary: String) {
        val actor = uiState.value.currentUser
        viewModelScope.launch {
            repository.upsertDomainItem(collection, id, item, actor, summary)
        }
    }

    fun deleteCollectionRecord(collection: String, id: String) {
        val actor = uiState.value.currentUser
        viewModelScope.launch {
            repository.deleteDomainItem(collection, id, actor)
        }
    }

    class Factory(private val repository: WargaRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(repository) as T
    }
}

private data class CorePeopleBundle(
    val residents: List<Resident>,
    val settings: AppSettings,
    val prefs: LocalUserPreferences,
    val conn: RealtimeConnectionState,
    val pending: List<PendingSyncOperationEntity>
)
private data class FinanceBundle(
    val payments: List<Payment>,
    val cashFlow: List<CashFlowEntry>,
    val expenses: List<Expense>,
    val jimpitan: List<JimpitanEntry>,
    val historical: List<HistoricalFinancial>
)
private data class CommunityBundle(
    val announcements: List<Announcement>,
    val events: List<ClusterEvent>,
    val polls: List<Poll>,
    val elections: List<Election>,
    val nominations: List<Nomination>
)
private data class PatrolBundle(
    val schedules: List<PatrolSchedule>,
    val groups: List<PatrolGroup>,
    val refunds: List<RefundRequest>,
    val participations: List<ParticipationRecord>,
    val leadership: List<LeadershipHistory>
)
private data class ServicesBundle(
    val letters: List<LetterRequest>,
    val guests: List<GuestReport>,
    val security: List<SecurityReport>,
    val assets: List<AssetItem>,
    val bookings: List<FacilityBooking>
)
private data class ExtraServicesBundle(
    val homeMon: List<HomeMonitoringRequest>,
    val wasteCats: List<WasteCategory>,
    val wasteDeps: List<WasteDeposit>,
    val campaigns: List<FundraisingCampaign>,
    val donations: List<Donation>
)
private data class AlertInboxBundle(
    val panics: List<PanicAlert>,
    val messages: List<PrivateMessage>,
    val notifs: List<AppNotification>,
    val suggestions: List<Suggestion>,
    val contacts: List<EmergencyContact>
)
private data class MiscBundle(
    val bills: List<BillTemplate>,
    val budgets: List<BudgetItem>,
    val prokers: List<WorkProgram>,
    val audits: List<AuditLog>,
    val coopProds: List<CooperativeProduct>
)
private data class Misc2Bundle(
    val coopTx: List<CooperativeTransaction>,
    val docs: List<ClusterDocument>,
    val brandSplashDone: Boolean,
    val welcomeDismissed: Boolean,
    val unlocked: Boolean,
    val msg: String?
)
