package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.remote.AndroidNetworkConnectivityChecker
import com.example.data.remote.CatalogueRemoteDataSource
import com.example.data.remote.CatalogueSyncManager
import com.example.data.remote.CatalogueSyncScheduler
import com.example.data.remote.NetworkConnectivityChecker
import com.example.data.remote.OkHttpCatalogueRemoteDataSource
import com.example.data.repository.SvanamRepository

class SvanamApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: SvanamRepository by lazy { SvanamRepository(database) }

    val connectivityChecker: NetworkConnectivityChecker by lazy {
        AndroidNetworkConnectivityChecker(this)
    }

    val remoteDataSource: CatalogueRemoteDataSource by lazy {
        OkHttpCatalogueRemoteDataSource()
    }

    val syncManager: CatalogueSyncManager by lazy {
        CatalogueSyncManager(
            db = database,
            remoteDataSource = remoteDataSource,
            connectivityChecker = connectivityChecker,
            assetManifestProvider = {
                assets.open("catalogue_manifest.json").bufferedReader().use { it.readText() }
            },
            assetCatalogueProvider = {
                assets.open("svanam_two_wheeler_catalogue.json").bufferedReader().use { it.readText() }
            }
        )
    }

    override fun onCreate() {
        super.onCreate()
        runCatching {
            CatalogueSyncScheduler.ensurePeriodicSyncScheduled(this)
        }
    }
}
