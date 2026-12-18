package com.example

import android.app.Application
import com.example.core.network.BackendConfig
import com.example.core.network.BackendProviderType
import com.example.core.network.BackendRegistry
import com.example.di.AppContainer
import com.example.service.WargaFcmService
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WargaDigitalApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        BackendRegistry.initialize(
            BackendConfig(
                defaultProvider = BackendProviderType.fromRaw(BuildConfig.BACKEND_PROVIDER),
                proxyBaseUrl = BuildConfig.BACKEND_PROXY_URL
            )
        )
        container = AppContainer(this)
        WargaFcmService.ensureChannels(this)
        CoroutineScope(Dispatchers.IO).launch {
            val savedPrefs = container.preferences.preferences.first()
            if (savedPrefs.backendProxyUrl.isNotBlank()) {
                container.remoteDataSource.setProxyBaseUrl(savedPrefs.backendProxyUrl)
            }
            val savedProvider = BackendProviderType.fromRaw(savedPrefs.backendProvider)
            container.remoteDataSource.setSelectedProvider(savedProvider)
            container.repository.ensureSystemAdminInitialized(
                adminUsername = BuildConfig.ADMIN_USERNAME,
                initialPassword = ""
            )
            container.repository.startRealtimeAndSync()
        }

        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) {
                    CoroutineScope(Dispatchers.IO).launch {
                        container.repository.updateFcmToken(token)
                    }
                }
            }
        }
    }
}
