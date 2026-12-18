package com.example.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.URLEncoder

enum class RealtimeConnectionState(val label: String) {
    CONNECTED("Terhubung ke Server Proxy"),
    CONNECTING("Menghubungkan..."),
    OFFLINE("Mode Offline (Room Cache)"),
    LOCAL_ONLY("Mode Offline Lokal (Room)"),
    UNCONFIGURED("Mode Lokal (Proxy Belum Diatur)")
}

@Serializable
data class FcmNotificationRequest(
    val residentIds: List<String>? = null,
    val targetRole: String? = null,
    val broadcastAll: Boolean = false,
    val channel: String,
    val title: String,
    val body: String,
    val referenceId: String = ""
)

enum class BackendProviderType(
    val raw: String,
    val label: String,
    val subtitle: String
) {
    AUTO(
        raw = "AUTO",
        label = "Otomatis",
        subtitle = "Gunakan Server Proxy Aman jika URL dikonfigurasi, atau Mode Lokal Room"
    ),
    BACKEND_PROXY(
        raw = "BACKEND_PROXY",
        label = "Server Proxy Aman (Multi-Backend)",
        subtitle = "Menghubungkan ke Supabase, Firebase, atau DB apa pun lewat Backend Proxy (0 API key di APK)"
    ),
    LOCAL_ONLY(
        raw = "LOCAL_ONLY",
        label = "Mode Offline Lokal (Room)",
        subtitle = "Penyimpanan lokal di perangkat tanpa sinkronisasi cloud"
    );

    companion object {
        fun fromRaw(raw: String?): BackendProviderType = when (raw?.trim()?.uppercase()) {
            "BACKEND_PROXY", "PROXY", "SUPABASE", "FIREBASE_REST", "CUSTOM_REST" -> BACKEND_PROXY
            "LOCAL_ONLY" -> LOCAL_ONLY
            else -> AUTO
        }
    }
}

data class BackendConfig(
    val defaultProvider: BackendProviderType = BackendProviderType.AUTO,
    val proxyBaseUrl: String = ""
) {
    val isProxyConfigured: Boolean
        get() {
            val clean = proxyBaseUrl.trim()
            return (clean.startsWith("https://") || clean.startsWith("http://")) &&
                !clean.contains("your-server.com")
        }
}

object BackendRegistry {
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        coerceInputValues = true
    }

    @Volatile
    var currentConfig: BackendConfig = BackendConfig()
        private set

    fun initialize(config: BackendConfig) {
        currentConfig = config
    }

    fun updateProxyUrl(url: String) {
        currentConfig = currentConfig.copy(proxyBaseUrl = url.trim())
    }
}

interface RemoteBackendDataSource {
    val providerType: BackendProviderType
    val isConfigured: Boolean
    val connectionState: StateFlow<RealtimeConnectionState>

    suspend fun fetchTableJson(table: String): Result<List<String>>
    suspend fun upsertRecordJson(table: String, recordId: String, payloadJson: String): Result<Unit>
    suspend fun deleteRecord(table: String, recordId: String): Result<Unit>
    suspend fun signInWithEmail(email: String, password: String): Result<String>
    suspend fun signUpWithEmail(email: String, password: String): Result<String>
    suspend fun signOut(): Result<Unit>
    suspend fun uploadMedia(path: String, bytes: ByteArray): Result<String>
    suspend fun sendFcmNotification(request: FcmNotificationRequest): Result<Unit>
    suspend fun subscribeCoreRealtime(): Flow<String>
    fun updateOfflineState()
}

private val coreSyncTables = listOf(
    "payments",
    "cash_flow",
    "patrol_schedule",
    "jimpitan_history",
    "announcements",
    "panic_alerts",
    "private_messages",
    "notifications",
    "residents"
)

/**
 * Adapter sinkronisasi ke Backend Proxy (BFF / Edge Function / Server API).
 * TIDAK menyimpan API key atau secret apa pun di APK — autentikasi menggunakan
 * token sesi pengguna jangka pendek (Bearer JWT) hasil login.
 * Di sisi server, Backend Proxy bebas meneruskan ke Supabase, Firebase, PostgreSQL, dll.
 */
class BackendProxyDataSource(
    private val httpClient: HttpClient
) : RemoteBackendDataSource {

    override val providerType: BackendProviderType = BackendProviderType.BACKEND_PROXY

    private val config: BackendConfig
        get() = BackendRegistry.currentConfig

    override val isConfigured: Boolean
        get() = config.isProxyConfigured

    private val _connectionState = MutableStateFlow(
        if (isConfigured) RealtimeConnectionState.CONNECTING else RealtimeConnectionState.UNCONFIGURED
    )
    override val connectionState: StateFlow<RealtimeConnectionState> = _connectionState.asStateFlow()

    @Volatile
    private var userSessionToken: String = ""

    private val json = BackendRegistry.json

    private fun baseUrl(): String = config.proxyBaseUrl.trim().trimEnd('/')

    override suspend fun fetchTableJson(table: String): Result<List<String>> = runCatching {
        if (!isConfigured) error("URL Server Proxy belum diatur")
        val resp = httpClient.get("${baseUrl()}/collections/$table") {
            if (userSessionToken.isNotBlank()) {
                header(HttpHeaders.Authorization, "Bearer $userSessionToken")
            }
        }
        val text = resp.bodyAsText()
        if (!resp.status.isSuccess()) error("Proxy fetch error ${resp.status.value}: $text")
        _connectionState.value = RealtimeConnectionState.CONNECTED
        val element = json.parseToJsonElement(text)
        val array = when (element) {
            is JsonArray -> element
            is JsonObject -> element["items"]?.jsonArray
                ?: element["data"]?.jsonArray
                ?: element["records"]?.jsonArray
                ?: JsonArray(emptyList())
            else -> JsonArray(emptyList())
        }
        array.map { json.encodeToString(JsonObject.serializer(), it.jsonObject) }
    }

    override suspend fun upsertRecordJson(table: String, recordId: String, payloadJson: String): Result<Unit> = runCatching {
        if (!isConfigured) error("URL Server Proxy belum diatur")
        val encodedId = URLEncoder.encode(recordId, "UTF-8")
        val resp = httpClient.put("${baseUrl()}/collections/$table/$encodedId") {
            if (userSessionToken.isNotBlank()) {
                header(HttpHeaders.Authorization, "Bearer $userSessionToken")
            }
            contentType(ContentType.Application.Json)
            setBody(payloadJson)
        }
        if (!resp.status.isSuccess()) error("Proxy upsert error ${resp.status.value}: ${resp.bodyAsText()}")
        _connectionState.value = RealtimeConnectionState.CONNECTED
    }

    override suspend fun deleteRecord(table: String, recordId: String): Result<Unit> = runCatching {
        if (!isConfigured) error("URL Server Proxy belum diatur")
        val encodedId = URLEncoder.encode(recordId, "UTF-8")
        val resp = httpClient.delete("${baseUrl()}/collections/$table/$encodedId") {
            if (userSessionToken.isNotBlank()) {
                header(HttpHeaders.Authorization, "Bearer $userSessionToken")
            }
        }
        if (!resp.status.isSuccess() && resp.status.value != 404) {
            error("Proxy delete error ${resp.status.value}: ${resp.bodyAsText()}")
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<String> = runCatching {
        if (!isConfigured) error("URL Server Proxy belum diatur")
        val body = buildJsonObject {
            put("email", email)
            put("password", password)
        }
        val resp = httpClient.post("${baseUrl()}/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(JsonObject.serializer(), body))
        }
        val parsed = json.parseToJsonElement(resp.bodyAsText()).jsonObject
        if (!resp.status.isSuccess()) error(parsed["message"]?.jsonPrimitive?.contentOrNull ?: "Login gagal")
        userSessionToken = parsed["token"]?.jsonPrimitive?.contentOrNull
            ?: parsed["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
        parsed["userId"]?.jsonPrimitive?.contentOrNull
            ?: parsed["user"]?.jsonObject?.get("id")?.jsonPrimitive?.contentOrNull.orEmpty()
    }

    override suspend fun signUpWithEmail(email: String, password: String): Result<String> = runCatching {
        if (!isConfigured) error("URL Server Proxy belum diatur")
        val body = buildJsonObject {
            put("email", email)
            put("password", password)
        }
        val resp = httpClient.post("${baseUrl()}/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(JsonObject.serializer(), body))
        }
        val parsed = json.parseToJsonElement(resp.bodyAsText()).jsonObject
        if (!resp.status.isSuccess()) error(parsed["message"]?.jsonPrimitive?.contentOrNull ?: "Registrasi gagal")
        parsed["userId"]?.jsonPrimitive?.contentOrNull
            ?: parsed["id"]?.jsonPrimitive?.contentOrNull.orEmpty()
    }

    override suspend fun signOut(): Result<Unit> = runCatching {
        userSessionToken = ""
    }

    override suspend fun uploadMedia(path: String, bytes: ByteArray): Result<String> = runCatching {
        if (!isConfigured) error("URL Server Proxy belum diatur")
        val encoded = URLEncoder.encode(path, "UTF-8")
        val resp = httpClient.post("${baseUrl()}/storage/upload?path=$encoded") {
            if (userSessionToken.isNotBlank()) {
                header(HttpHeaders.Authorization, "Bearer $userSessionToken")
            }
            contentType(ContentType.Application.OctetStream)
            setBody(bytes)
        }
        val text = resp.bodyAsText()
        if (!resp.status.isSuccess()) error("Upload media gagal: $text")
        runCatching {
            json.parseToJsonElement(text).jsonObject["url"]?.jsonPrimitive?.contentOrNull
        }.getOrNull() ?: "${baseUrl()}/storage/$path"
    }

    override suspend fun sendFcmNotification(request: FcmNotificationRequest): Result<Unit> = runCatching {
        if (!isConfigured) return@runCatching
        httpClient.post("${baseUrl()}/notifications/fcm") {
            if (userSessionToken.isNotBlank()) {
                header(HttpHeaders.Authorization, "Bearer $userSessionToken")
            }
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(FcmNotificationRequest.serializer(), request))
        }
    }

    override suspend fun subscribeCoreRealtime(): Flow<String> {
        if (!isConfigured) {
            _connectionState.value = RealtimeConnectionState.UNCONFIGURED
            return emptyFlow()
        }
        _connectionState.value = RealtimeConnectionState.CONNECTED
        return flow {
            while (true) {
                delay(15_000L)
                coreSyncTables.forEach { emit(it) }
            }
        }
    }

    override fun updateOfflineState() {
        _connectionState.value = if (isConfigured) RealtimeConnectionState.OFFLINE else RealtimeConnectionState.UNCONFIGURED
    }
}

class LocalOnlyBackendDataSource : RemoteBackendDataSource {
    override val providerType: BackendProviderType = BackendProviderType.LOCAL_ONLY
    override val isConfigured: Boolean = true

    private val _connectionState = MutableStateFlow(RealtimeConnectionState.LOCAL_ONLY)
    override val connectionState: StateFlow<RealtimeConnectionState> = _connectionState.asStateFlow()

    override suspend fun fetchTableJson(table: String): Result<List<String>> = Result.success(emptyList())
    override suspend fun upsertRecordJson(table: String, recordId: String, payloadJson: String): Result<Unit> = Result.success(Unit)
    override suspend fun deleteRecord(table: String, recordId: String): Result<Unit> = Result.success(Unit)
    override suspend fun signInWithEmail(email: String, password: String): Result<String> =
        Result.failure(IllegalStateException("Mode Offline Lokal aktif. Atur URL Server Proxy di Monitoring Infrastruktur."))
    override suspend fun signUpWithEmail(email: String, password: String): Result<String> =
        Result.failure(IllegalStateException("Mode Offline Lokal aktif."))
    override suspend fun signOut(): Result<Unit> = Result.success(Unit)
    override suspend fun uploadMedia(path: String, bytes: ByteArray): Result<String> =
        Result.failure(IllegalStateException("Mode Offline Lokal aktif."))
    override suspend fun sendFcmNotification(request: FcmNotificationRequest): Result<Unit> = Result.success(Unit)
    override suspend fun subscribeCoreRealtime(): Flow<String> {
        _connectionState.value = RealtimeConnectionState.LOCAL_ONLY
        return emptyFlow()
    }
    override fun updateOfflineState() {
        _connectionState.value = RealtimeConnectionState.LOCAL_ONLY
    }
}

class BackendRouterDataSource(
    private val httpClient: HttpClient = HttpClient(OkHttp),
    private val proxyAdapter: BackendProxyDataSource = BackendProxyDataSource(httpClient),
    private val localOnly: LocalOnlyBackendDataSource = LocalOnlyBackendDataSource()
) : RemoteBackendDataSource {

    @Volatile
    private var selectedPreference: BackendProviderType = BackendRegistry.currentConfig.defaultProvider

    private val _connectionState = MutableStateFlow(RealtimeConnectionState.LOCAL_ONLY)
    override val connectionState: StateFlow<RealtimeConnectionState> = _connectionState.asStateFlow()

    override val providerType: BackendProviderType
        get() = resolveActiveAdapter().providerType

    override val isConfigured: Boolean
        get() = resolveActiveAdapter().isConfigured

    val isCloudSyncEnabled: Boolean
        get() = resolveActiveAdapter().let { it.providerType != BackendProviderType.LOCAL_ONLY && it.isConfigured }

    fun setSelectedProvider(type: BackendProviderType) {
        selectedPreference = type
        _connectionState.value = resolveActiveAdapter().connectionState.value
    }

    fun setProxyBaseUrl(url: String) {
        BackendRegistry.updateProxyUrl(url)
        _connectionState.value = resolveActiveAdapter().connectionState.value
    }

    fun resolveActiveAdapter(): RemoteBackendDataSource {
        val pref = if (selectedPreference == BackendProviderType.AUTO) {
            BackendRegistry.currentConfig.defaultProvider
        } else {
            selectedPreference
        }
        return when (pref) {
            BackendProviderType.BACKEND_PROXY -> proxyAdapter
            BackendProviderType.LOCAL_ONLY -> localOnly
            BackendProviderType.AUTO -> if (proxyAdapter.isConfigured) proxyAdapter else localOnly
        }
    }

    override suspend fun fetchTableJson(table: String): Result<List<String>> {
        val adapter = resolveActiveAdapter()
        val res = adapter.fetchTableJson(table)
        _connectionState.value = adapter.connectionState.value
        return res
    }

    override suspend fun upsertRecordJson(table: String, recordId: String, payloadJson: String): Result<Unit> {
        val adapter = resolveActiveAdapter()
        val res = adapter.upsertRecordJson(table, recordId, payloadJson)
        _connectionState.value = adapter.connectionState.value
        return res
    }

    override suspend fun deleteRecord(table: String, recordId: String): Result<Unit> =
        resolveActiveAdapter().deleteRecord(table, recordId)

    override suspend fun signInWithEmail(email: String, password: String): Result<String> =
        resolveActiveAdapter().signInWithEmail(email, password)

    override suspend fun signUpWithEmail(email: String, password: String): Result<String> =
        resolveActiveAdapter().signUpWithEmail(email, password)

    override suspend fun signOut(): Result<Unit> =
        resolveActiveAdapter().signOut()

    override suspend fun uploadMedia(path: String, bytes: ByteArray): Result<String> =
        resolveActiveAdapter().uploadMedia(path, bytes)

    override suspend fun sendFcmNotification(request: FcmNotificationRequest): Result<Unit> =
        resolveActiveAdapter().sendFcmNotification(request)

    override suspend fun subscribeCoreRealtime(): Flow<String> {
        val adapter = resolveActiveAdapter()
        val flow = adapter.subscribeCoreRealtime()
        _connectionState.value = adapter.connectionState.value
        return flow
    }

    override fun updateOfflineState() {
        val adapter = resolveActiveAdapter()
        adapter.updateOfflineState()
        _connectionState.value = adapter.connectionState.value
    }
}
