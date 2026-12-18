package com.example.di

import android.content.Context
import com.example.core.database.UserPreferencesDataStore
import com.example.core.database.WargaDatabase
import com.example.core.network.BackendRouterDataSource
import com.example.data.WargaRepository

class AppContainer(context: Context) {
    val database: WargaDatabase = WargaDatabase.getInstance(context)
    val preferences: UserPreferencesDataStore = UserPreferencesDataStore(context)
    val remoteDataSource: BackendRouterDataSource = BackendRouterDataSource()
    val repository: WargaRepository = WargaRepository(
        database = database,
        prefs = preferences,
        remote = remoteDataSource
    )
}
