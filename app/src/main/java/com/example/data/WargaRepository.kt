package com.example.data

import com.example.core.database.AnnouncementEntity
import com.example.core.database.CashFlowEntity
import com.example.core.database.DomainRecordEntity
import com.example.core.database.JimpitanEntity
import com.example.core.database.LocalUserPreferences
import com.example.core.database.NotificationEntity
import com.example.core.database.PanicAlertEntity
import com.example.core.database.PatrolScheduleEntity
import com.example.core.database.PaymentEntity
import com.example.core.database.PendingSyncOperationEntity
import com.example.core.database.PrivateMessageEntity
import com.example.core.database.ResidentEntity
import com.example.core.database.UserPreferencesDataStore
import com.example.core.database.WargaDatabase
import com.example.core.domain.FundCalculationEngine
import com.example.core.domain.PatrolFineEngine
import com.example.core.domain.FineEvaluationResult
import com.example.core.model.*
import com.example.core.network.BackendProviderType
import com.example.core.network.BackendRegistry
import com.example.core.network.BackendRouterDataSource
import com.example.core.network.FcmNotificationRequest
import com.example.core.network.RealtimeConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class WargaRepository(
    @PublishedApi internal val database: WargaDatabase,
    private val prefs: UserPreferencesDataStore,
    private val remote: BackendRouterDataSource
) {
    private val dao = database.cacheDao()
    private val json = BackendRegistry.json
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var syncJob: Job? = null

    val userPreferences: Flow<LocalUserPreferences> = prefs.preferences
    val connectionState: StateFlow<RealtimeConnectionState> = remote.connectionState
    val pendingSyncOps: Flow<List<PendingSyncOperationEntity>> = dao.observePendingSyncOps()

    val residents: Flow<List<Resident>> = dao.observeResidents().map { list ->
        list.mapNotNull { runCatching { json.decodeFromString<Resident>(it.payloadJson) }.getOrNull() }
    }

    val payments: Flow<List<Payment>> = dao.observePayments().map { list ->
        list.mapNotNull { runCatching { json.decodeFromString<Payment>(it.payloadJson) }.getOrNull() }
    }

    val cashFlow: Flow<List<CashFlowEntry>> = dao.observeCashFlow().map { list ->
        list.mapNotNull { runCatching { json.decodeFromString<CashFlowEntry>(it.payloadJson) }.getOrNull() }
    }

    val jimpitanHistory: Flow<List<JimpitanEntry>> = dao.observeJimpitan().map { list ->
        list.mapNotNull { runCatching { json.decodeFromString<JimpitanEntry>(it.payloadJson) }.getOrNull() }
    }

    val patrolSchedules: Flow<List<PatrolSchedule>> = dao.observePatrolSchedules().map { list ->
        list.mapNotNull { runCatching { json.decodeFromString<PatrolSchedule>(it.payloadJson) }.getOrNull() }
    }

    val announcements: Flow<List<Announcement>> = dao.observeAnnouncements().map { list ->
        list.mapNotNull { runCatching { json.decodeFromString<Announcement>(it.payloadJson) }.getOrNull() }
    }

    val panicAlerts: Flow<List<PanicAlert>> = dao.observePanicAlerts().map { list ->
        list.mapNotNull { runCatching { json.decodeFromString<PanicAlert>(it.payloadJson) }.getOrNull() }
    }

    val privateMessages: Flow<List<PrivateMessage>> = dao.observePrivateMessages().map { list ->
        list.mapNotNull { runCatching { json.decodeFromString<PrivateMessage>(it.payloadJson) }.getOrNull() }
    }

    val notifications: Flow<List<AppNotification>> = dao.observeNotifications().map { list ->
        list.mapNotNull { runCatching { json.decodeFromString<AppNotification>(it.payloadJson) }.getOrNull() }
    }

    val appSettings: Flow<AppSettings> = observeCollection<AppSettings>("app_settings")
        .map { it.firstOrNull() ?: AppSettings() }

    inline fun <reified T> observeCollection(collection: String): Flow<List<T>> =
        database.cacheDao().observeCollection(collection).map { rows ->
            rows.mapNotNull { runCatching { BackendRegistry.json.decodeFromString<T>(it.payloadJson) }.getOrNull() }
        }

    val isCloudSyncEnabled: Boolean
        get() = remote.isCloudSyncEnabled

    fun activeBackendProvider(): BackendProviderType = remote.providerType

    fun startRealtimeAndSync() {
        syncJob?.cancel()
        syncJob = scope.launch {
            flushPendingSyncOps()
            syncAllTables()
            remote.subscribeCoreRealtime().collect { changedTable ->
                syncTableByName(changedTable)
            }
        }
    }

    suspend fun setBackendProvider(provider: BackendProviderType) {
        prefs.setBackendProvider(provider.raw)
        remote.setSelectedProvider(provider)
        startRealtimeAndSync()
    }

    suspend fun setBackendProxyUrl(url: String) {
        val clean = url.trim().trimEnd('/')
        prefs.setBackendProxyUrl(clean)
        remote.setProxyBaseUrl(clean)
        startRealtimeAndSync()
    }

    suspend fun syncAllTables() {
        if (!remote.isCloudSyncEnabled) return
        val tables = listOf(
            "residents", "payments", "cash_flow", "jimpitan_history", "patrol_schedule",
            "announcements", "panic_alerts", "private_messages", "notifications",
            "bill_templates", "expenses", "historical_financials", "budget_items",
            "work_programs", "patrol_groups", "refund_requests", "participations",
            "events", "polls", "elections", "nominations", "leadership_history",
            "suggestions", "letter_requests", "guest_reports", "security_reports",
            "assets", "bookings", "home_monitoring_requests", "waste_categories",
            "waste_deposits", "fundraising_campaigns", "donations",
            "emergency_contacts", "audit_logs", "app_settings"
        )
        tables.forEach { syncTableByName(it) }
        prefs.setLastSyncTimestamp(System.currentTimeMillis())
    }

    suspend fun syncTableByName(table: String) {
        if (!remote.isCloudSyncEnabled) return
        remote.fetchTableJson(table).onSuccess { rows ->
            when (table) {
                "residents" -> {
                    val list = rows.mapNotNull { runCatching { json.decodeFromString<Resident>(it) }.getOrNull() }
                    dao.upsertResidents(list.map { ResidentEntity(it.id, it.name, it.role.label, it.status.label, json.encodeToString(it)) })
                }
                "payments" -> {
                    val list = rows.mapNotNull { runCatching { json.decodeFromString<Payment>(it) }.getOrNull() }
                    dao.upsertPayments(list.map { PaymentEntity(it.id, it.residentId, it.period, it.status.label, it.type, it.paymentDate, json.encodeToString(it)) })
                }
                "cash_flow" -> {
                    val list = rows.mapNotNull { runCatching { json.decodeFromString<CashFlowEntry>(it) }.getOrNull() }
                    dao.upsertCashFlow(list.map { CashFlowEntity(it.id, it.date, it.type, it.targetFund, json.encodeToString(it)) })
                }
                "jimpitan_history" -> {
                    val list = rows.mapNotNull { runCatching { json.decodeFromString<JimpitanEntry>(it) }.getOrNull() }
                    dao.upsertJimpitan(list.map { JimpitanEntity(it.id, it.date, it.period, it.residentId, json.encodeToString(it)) })
                }
                "patrol_schedule" -> {
                    val list = rows.mapNotNull { runCatching { json.decodeFromString<PatrolSchedule>(it) }.getOrNull() }
                    dao.upsertPatrolSchedules(list.map { PatrolScheduleEntity(it.id, it.date, it.groupId, json.encodeToString(it)) })
                }
                "announcements" -> {
                    val list = rows.mapNotNull { runCatching { json.decodeFromString<Announcement>(it) }.getOrNull() }
                    dao.upsertAnnouncements(list.map { AnnouncementEntity(it.id, it.createdAt, it.pinned, json.encodeToString(it)) })
                }
                "panic_alerts" -> {
                    val list = rows.mapNotNull { runCatching { json.decodeFromString<PanicAlert>(it) }.getOrNull() }
                    dao.upsertPanicAlerts(list.map { PanicAlertEntity(it.id, it.status, it.createdAt, json.encodeToString(it)) })
                }
                "private_messages" -> {
                    val list = rows.mapNotNull { runCatching { json.decodeFromString<PrivateMessage>(it) }.getOrNull() }
                    dao.upsertPrivateMessages(list.map { PrivateMessageEntity(it.id, it.senderId, it.receiverId, it.isRead, it.createdAt, json.encodeToString(it)) })
                }
                "notifications" -> {
                    val list = rows.mapNotNull { runCatching { json.decodeFromString<AppNotification>(it) }.getOrNull() }
                    dao.upsertNotifications(list.map { NotificationEntity(it.id, it.residentId, it.isRead, it.createdAt, json.encodeToString(it)) })
                }
                "bill_templates" -> upsertCollectionFromJson<BillTemplate>(table, rows) { it.id }
                "expenses" -> upsertCollectionFromJson<Expense>(table, rows) { it.id }
                "historical_financials" -> upsertCollectionFromJson<HistoricalFinancial>(table, rows) { it.id }
                "budget_items" -> upsertCollectionFromJson<BudgetItem>(table, rows) { it.id }
                "work_programs" -> upsertCollectionFromJson<WorkProgram>(table, rows) { it.id }
                "patrol_groups" -> upsertCollectionFromJson<PatrolGroup>(table, rows) { it.id }
                "refund_requests" -> upsertCollectionFromJson<RefundRequest>(table, rows) { it.id }
                "participations" -> upsertCollectionFromJson<ParticipationRecord>(table, rows) { it.id }
                "events" -> upsertCollectionFromJson<ClusterEvent>(table, rows) { it.id }
                "polls" -> upsertCollectionFromJson<Poll>(table, rows) { it.id }
                "elections" -> upsertCollectionFromJson<Election>(table, rows) { it.id }
                "nominations" -> upsertCollectionFromJson<Nomination>(table, rows) { it.id }
                "leadership_history" -> upsertCollectionFromJson<LeadershipHistory>(table, rows) { it.id }
                "suggestions" -> upsertCollectionFromJson<Suggestion>(table, rows) { it.id }
                "letter_requests" -> upsertCollectionFromJson<LetterRequest>(table, rows) { it.id }
                "guest_reports" -> upsertCollectionFromJson<GuestReport>(table, rows) { it.id }
                "security_reports" -> upsertCollectionFromJson<SecurityReport>(table, rows) { it.id }
                "assets" -> upsertCollectionFromJson<AssetItem>(table, rows) { it.id }
                "bookings" -> upsertCollectionFromJson<FacilityBooking>(table, rows) { it.id }
                "home_monitoring_requests" -> upsertCollectionFromJson<HomeMonitoringRequest>(table, rows) { it.id }
                "waste_categories" -> upsertCollectionFromJson<WasteCategory>(table, rows) { it.id }
                "waste_deposits" -> upsertCollectionFromJson<WasteDeposit>(table, rows) { it.id }
                "fundraising_campaigns" -> upsertCollectionFromJson<FundraisingCampaign>(table, rows) { it.id }
                "donations" -> upsertCollectionFromJson<Donation>(table, rows) { it.id }
                "emergency_contacts" -> upsertCollectionFromJson<EmergencyContact>(table, rows) { it.id }
                "audit_logs" -> upsertCollectionFromJson<AuditLog>(table, rows) { it.id }
                "app_settings" -> upsertCollectionFromJson<AppSettings>(table, rows) { it.id }
            }
        }
    }

    private suspend inline fun <reified T : Any> upsertCollectionFromJson(
        table: String,
        rows: List<String>,
        crossinline idExtractor: (T) -> String
    ) {
        val list = rows.mapNotNull { runCatching { json.decodeFromString<T>(it) }.getOrNull() }
        dao.upsertCollectionItems(
            list.map { item ->
                DomainRecordEntity(
                    collection = table,
                    id = idExtractor(item),
                    payloadJson = json.encodeToString(item)
                )
            }
        )
    }

    suspend fun flushPendingSyncOps() {
        if (!remote.isCloudSyncEnabled) return
        val pending = dao.getPendingSyncOpsOnce()
        for (op in pending) {
            if (op.operationType == "DELETE") {
                remote.deleteRecord(op.tableName, op.recordId).onSuccess {
                    dao.removeSyncOp(op.opId)
                }
            } else {
                val res = remote.upsertRecordJson(op.tableName, op.recordId, op.payloadJson)
                if (res.isSuccess) dao.removeSyncOp(op.opId)
            }
        }
    }

    suspend fun saveResident(resident: Resident, actor: Resident? = null, action: AuditAction = AuditAction.UPDATE) {
        val payload = json.encodeToString(resident)
        dao.upsertResidents(listOf(ResidentEntity(resident.id, resident.name, resident.role.label, resident.status.label, payload)))
        enqueueOrSync("residents", resident.id, "UPSERT", payload)
        if (actor != null) logAudit(actor, action, "residents", resident.id, "${action.raw} warga ${resident.name}")
    }

    suspend fun savePaymentAndSyncFinancials(
        payment: Payment,
        resident: Resident?,
        settings: AppSettings,
        actor: Resident?
    ) {
        val payload = json.encodeToString(payment)
        dao.upsertPayments(
            listOf(PaymentEntity(payment.id, payment.residentId, payment.period, payment.status.label, payment.type, payment.paymentDate, payload))
        )
        enqueueOrSync("payments", payment.id, "UPSERT", payload)

        // Sinkronkan Buku Kas secara real-time jika status Lunas tanpa duplikasi
        if (payment.status == PaymentStatus.LUNAS) {
            val payerName = FundCalculationEngine.resolveReceiptPayerName(
                resident?.name ?: payment.residentName,
                payment.isAnonymous,
                payment.type
            )
            val splits = FundCalculationEngine.splitPaymentAmount(payment, resident, settings.feeAllocationSettings)
            splits.forEach { (fund, amount) ->
                if (amount > 0L) {
                    val cf = CashFlowEntry(
                        id = "pay-${payment.id}-${fund.lowercase().replace(" ", "_")}",
                        date = payment.paymentDate.ifBlank { todayIso() },
                        type = "income",
                        category = payment.type,
                        description = "${payment.title} - $payerName",
                        amount = amount,
                        targetFund = fund,
                        sourceId = payment.id,
                        sourceType = "payment",
                        residentId = payment.residentId,
                        residentName = payerName,
                        createdBy = actor?.name
                    )
                    saveCashFlowEntry(cf)
                }
            }
            if (resident != null && payment.type == "monthly") {
                val updated = resident.copy(points = resident.points + settings.gamificationSettings.onTimePaymentPoints)
                saveResident(updated)
            }
            notifyFcm(
                residentIds = listOf(payment.residentId),
                channel = "finance",
                title = "Pembayaran Tervalidasi",
                body = "${payment.title} atas nama $payerName telah berstatus Lunas.",
                referenceId = payment.id
            )
        }
        if (actor != null) {
            logAudit(actor, AuditAction.VALIDATE, "payments", payment.id, "${payment.title} -> ${payment.status.label}")
        }
    }

    suspend fun saveCashFlowEntry(entry: CashFlowEntry) {
        val payload = json.encodeToString(entry)
        dao.upsertCashFlow(listOf(CashFlowEntity(entry.id, entry.date, entry.type, entry.targetFund, payload)))
        enqueueOrSync("cash_flow", entry.id, "UPSERT", payload)
    }

    suspend fun saveJimpitanEntry(entry: JimpitanEntry) {
        val payload = json.encodeToString(entry)
        dao.upsertJimpitan(listOf(JimpitanEntity(entry.id, entry.date, entry.period, entry.residentId, payload)))
        enqueueOrSync("jimpitan_history", entry.id, "UPSERT", payload)
    }

    suspend fun savePatrolScheduleAndEvaluateFines(
        schedule: PatrolSchedule,
        residents: List<Resident>,
        existingPayments: List<Payment>,
        settings: AppSettings,
        actor: Resident
    ) {
        val payload = json.encodeToString(schedule)
        dao.upsertPatrolSchedules(listOf(PatrolScheduleEntity(schedule.id, schedule.date, schedule.groupId, payload)))
        enqueueOrSync("patrol_schedule", schedule.id, "UPSERT", payload)

        val residentMap = residents.associateBy { it.id }
        schedule.attendances.forEach { (resId, status) ->
            val res = residentMap[resId] ?: return@forEach
            if (status == PatrolAttendanceStatus.HADIR) {
                val waivable = PatrolFineEngine.findWaivableDeferredFines(resId, schedule.date, existingPayments)
                waivable.forEach { deferredFine ->
                    val waived = deferredFine.copy(
                        amount = 0L,
                        status = PaymentStatus.LUNAS,
                        notes = "${deferredFine.notes} • Dibebaskan karena hadir ronda ${schedule.date}"
                    )
                    savePaymentAndSyncFinancials(waived, res, settings, actor)
                }
            } else if (status == PatrolAttendanceStatus.ALPHA || status == PatrolAttendanceStatus.IZIN) {
                val eval = PatrolFineEngine.evaluateFineForAttendance(
                    resident = res,
                    schedule = schedule,
                    attendance = status,
                    policy = settings.patrolInfoSettings.fifthWeekPolicy,
                    fineAmount = settings.patrolInfoSettings.defaultFineAmount,
                    existingPayments = existingPayments,
                    isReplacedByVolunteer = resId in schedule.volunteerIds
                )
                if (eval is FineEvaluationResult.IssueFine) {
                    savePaymentAndSyncFinancials(eval.payment, res, settings, actor)
                }
            }
        }
        logAudit(actor, AuditAction.UPDATE, "patrol_schedule", schedule.id, "Update absensi ronda ${schedule.date}")
    }

    suspend fun saveAnnouncement(announcement: Announcement, actor: Resident) {
        val payload = json.encodeToString(announcement)
        dao.upsertAnnouncements(listOf(AnnouncementEntity(announcement.id, announcement.createdAt, announcement.pinned, payload)))
        enqueueOrSync("announcements", announcement.id, "UPSERT", payload)
        logAudit(actor, AuditAction.CREATE, "announcements", announcement.id, announcement.title)
        notifyFcm(
            broadcastAll = true,
            channel = "announcement",
            title = "Pengumuman: ${announcement.title}",
            body = announcement.content.take(140),
            referenceId = announcement.id
        )
    }

    suspend fun triggerPanicAlert(alert: PanicAlert) {
        val payload = json.encodeToString(alert)
        dao.upsertPanicAlerts(listOf(PanicAlertEntity(alert.id, alert.status, alert.createdAt, payload)))
        enqueueOrSync("panic_alerts", alert.id, "UPSERT", payload)
        notifyFcm(
            broadcastAll = true,
            channel = "panic",
            title = "DARURAT: ${alert.category.label}",
            body = "${alert.residentName} (${alert.address}) membutuhkan bantuan segera!",
            referenceId = alert.id
        )
    }

    suspend fun resolvePanicAlert(alert: PanicAlert, responder: Resident) {
        val updated = alert.copy(status = "Selesai", respondedBy = responder.name)
        val payload = json.encodeToString(updated)
        dao.upsertPanicAlerts(listOf(PanicAlertEntity(updated.id, updated.status, updated.createdAt, payload)))
        enqueueOrSync("panic_alerts", updated.id, "UPSERT", payload)
        logAudit(responder, AuditAction.UPDATE, "panic_alerts", updated.id, "Menangani panic alert ${updated.residentName}")
    }

    suspend fun sendPrivateMessage(message: PrivateMessage) {
        val payload = json.encodeToString(message)
        dao.upsertPrivateMessages(listOf(PrivateMessageEntity(message.id, message.senderId, message.receiverId, message.isRead, message.createdAt, payload)))
        enqueueOrSync("private_messages", message.id, "UPSERT", payload)
        notifyFcm(
            residentIds = listOf(message.receiverId),
            channel = "message",
            title = "Pesan dari ${message.senderName}",
            body = message.body.take(120),
            referenceId = message.id
        )
    }

    suspend fun markMessageRead(message: PrivateMessage) {
        val updated = message.copy(isRead = true)
        val payload = json.encodeToString(updated)
        dao.upsertPrivateMessages(listOf(PrivateMessageEntity(updated.id, updated.senderId, updated.receiverId, true, updated.createdAt, payload)))
        enqueueOrSync("private_messages", updated.id, "UPSERT", payload)
    }

    suspend fun broadcastManualPaymentReminder(bill: BillTemplate, unpaidResidentIds: List<String>, actor: Resident) {
        if (unpaidResidentIds.isEmpty()) return
        notifyFcm(
            residentIds = unpaidResidentIds,
            channel = "finance",
            title = "Pengingat Tagihan: ${bill.title}",
            body = "Mohon segera menyelesaikan pembayaran ${bill.title}.",
            referenceId = bill.id
        )
        logAudit(actor, AuditAction.CREATE, "notifications", bill.id, "Broadcast pengingat ${bill.title} ke ${unpaidResidentIds.size} warga")
    }

    suspend inline fun <reified T : Any> upsertDomainItem(
        collection: String,
        id: String,
        item: T,
        actor: Resident? = null,
        auditSummary: String = ""
    ) {
        val payload = BackendRegistry.json.encodeToString(item)
        database.cacheDao().upsertCollectionItems(listOf(DomainRecordEntity(collection, id, payload)))
        enqueueOrSync(collection, id, "UPSERT", payload)
        if (actor != null && auditSummary.isNotBlank()) {
            logAudit(actor, AuditAction.UPDATE, collection, id, auditSummary)
        }
    }

    suspend fun deleteDomainItem(collection: String, id: String, actor: Resident? = null) {
        dao.deleteCollectionItem(collection, id)
        enqueueOrSync(collection, id, "DELETE", "")
        if (actor != null) logAudit(actor, AuditAction.DELETE, collection, id, "Hapus $collection ($id)")
    }

    suspend fun saveAppSettings(settings: AppSettings, actor: Resident) {
        upsertDomainItem("app_settings", settings.id, settings, actor, "Memperbarui pengaturan sistem")
        prefs.setThemeAccent(settings.themeAccent)
    }

    suspend fun updateFcmToken(token: String) {
        if (token.isBlank()) return
        prefs.setFcmToken(token)
        val loggedId = prefs.preferences.first().loggedInResidentId
        if (loggedId.isNotBlank()) {
            val current = residents.first().firstOrNull { it.id == loggedId }
            if (current != null && current.fcmToken != token) {
                saveResident(current.copy(fcmToken = token))
            }
        }
    }

    suspend fun setLoggedInResident(residentId: String) {
        prefs.setLoggedInResidentId(residentId)
        val token = prefs.preferences.first().fcmToken
        if (token.isNotBlank() && residentId.isNotBlank()) {
            val current = residents.first().firstOrNull { it.id == residentId }
            if (current != null && current.fcmToken != token) {
                saveResident(current.copy(fcmToken = token))
            }
        }
    }

    suspend fun ensureSystemAdminInitialized(adminUsername: String, initialPassword: String) {
        val cleanUsername = adminUsername.trim().ifBlank { "admin" }
        val currentList = residents.first()
        val existingAdmin = currentList.firstOrNull {
            it.id == "sys-admin" || it.username.equals(cleanUsername, ignoreCase = true)
        }
        val localOverrideHash = prefs.preferences.first().adminPasswordHashOverride
        val isPlaceholderSecret = initialPassword.isBlank() || initialPassword == "CHANGE_ME_ADMIN_PASSWORD"
        val resolvedHash = when {
            localOverrideHash.isNotBlank() -> localOverrideHash
            !existingAdmin?.pinHash.isNullOrBlank() -> existingAdmin!!.pinHash
            !isPlaceholderSecret -> hashPin(initialPassword)
            else -> ""
        }

        if (existingAdmin == null) {
            val sysAdmin = Resident(
                id = "sys-admin",
                username = cleanUsername,
                name = "Administrator Sistem",
                address = "Kantor Pengurus",
                role = ResidentRole.ADMIN,
                roles = listOf(ResidentRole.ADMIN),
                status = ResidentStatus.AKTIF,
                pinHash = resolvedHash
            )
            val payload = json.encodeToString(sysAdmin)
            dao.upsertResidents(
                listOf(ResidentEntity(sysAdmin.id, sysAdmin.name, sysAdmin.role.label, sysAdmin.status.label, payload))
            )
        } else if (resolvedHash.isNotBlank() && existingAdmin.pinHash != resolvedHash) {
            val updated = existingAdmin.copy(username = cleanUsername, pinHash = resolvedHash)
            val payload = json.encodeToString(updated)
            dao.upsertResidents(
                listOf(ResidentEntity(updated.id, updated.name, updated.role.label, updated.status.label, payload))
            )
        }
    }

    suspend fun updateResidentPassword(resident: Resident, newPassword: String) {
        val newHash = hashPin(newPassword)
        if (resident.id == "sys-admin" || resident.username.equals("admin", ignoreCase = true)) {
            prefs.setAdminPasswordHashOverride(newHash)
        }
        saveResident(resident.copy(pinHash = newHash), actor = resident, action = AuditAction.UPDATE)
    }

    suspend fun setDarkMode(enabled: Boolean?) = prefs.setDarkMode(enabled)
    suspend fun setThemeAccent(accent: String) = prefs.setThemeAccent(accent)
    suspend fun setPushNotificationsEnabled(enabled: Boolean) = prefs.setPushNotificationsEnabled(enabled)

    suspend fun signInEmail(email: String, password: String): Result<String> = remote.signInWithEmail(email, password)
    suspend fun signUpEmail(email: String, password: String): Result<String> = remote.signUpWithEmail(email, password)
    suspend fun signOut() {
        remote.signOut()
        prefs.setLoggedInResidentId("")
    }

    suspend fun uploadMedia(path: String, bytes: ByteArray): Result<String> = remote.uploadMedia(path, bytes)

    suspend fun notifyFcm(
        residentIds: List<String>? = null,
        targetRole: String? = null,
        broadcastAll: Boolean = false,
        channel: String,
        title: String,
        body: String,
        referenceId: String = ""
    ) {
        if (!remote.isCloudSyncEnabled) return
        remote.sendFcmNotification(
            FcmNotificationRequest(
                residentIds = residentIds,
                targetRole = targetRole,
                broadcastAll = broadcastAll,
                channel = channel,
                title = title,
                body = body,
                referenceId = referenceId
            )
        )
    }

    suspend fun enqueueOrSync(tableName: String, recordId: String, operationType: String, payloadJson: String) {
        val op = PendingSyncOperationEntity(
            opId = "$tableName:$recordId:$operationType",
            tableName = tableName,
            recordId = recordId,
            operationType = operationType,
            payloadJson = payloadJson
        )
        dao.enqueueSyncOp(op)
        if (remote.isCloudSyncEnabled) {
            val result = if (operationType == "DELETE") {
                remote.deleteRecord(tableName, recordId)
            } else {
                remote.upsertRecordJson(tableName, recordId, payloadJson)
            }
            if (result.isSuccess) {
                dao.removeSyncOp(op.opId)
            } else {
                remote.updateOfflineState()
            }
        }
    }

    suspend fun logAudit(actor: Resident, action: AuditAction, entityType: String, entityId: String, summary: String) {
        val log = AuditLog(
            id = "aud-${UUID.randomUUID().toString().take(8)}",
            actorId = actor.id,
            actorName = actor.name,
            action = action,
            entityType = entityType,
            entityId = entityId,
            summary = summary,
            createdAt = nowIso()
        )
        val payload = json.encodeToString(log)
        dao.upsertCollectionItems(listOf(DomainRecordEntity("audit_logs", log.id, payload)))
        enqueueOrSync("audit_logs", log.id, "UPSERT", payload)
    }

    companion object {
        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray())
            return digest.joinToString("") { "%02x".format(it) }
        }

        fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        fun currentYearMonth(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        fun nowIso(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
    }
}
