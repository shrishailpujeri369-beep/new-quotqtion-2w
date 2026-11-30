package com.example

import com.example.data.local.AppDatabase
import com.example.data.remote.CatalogueFeedConfig
import com.example.data.remote.CatalogueSyncManager
import com.example.data.remote.CatalogueSyncOutcome
import com.example.data.remote.NetworkConnectivityChecker
import com.example.data.remote.OkHttpCatalogueRemoteDataSource
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.File

object TestCatalogueFeedHelper {

    fun loadRepoCatalogueFile(filename: String): String {
        val candidates = listOf(
            File("catalogue/$filename"),
            File("../catalogue/$filename")
        )
        val found = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate catalogue/$filename from ${File(".").absolutePath}")
        return found.readText(Charsets.UTF_8)
    }

    fun realRepoManifestJson(): String = loadRepoCatalogueFile("catalogue_manifest.json")

    fun realRepoCatalogueJson(): String = loadRepoCatalogueFile("svanam_two_wheeler_catalogue.json")

    fun buildMockOkHttpDataSource(
        manifestProvider: () -> String = { realRepoManifestJson() },
        catalogueProvider: () -> String = { realRepoCatalogueJson() },
        onCatalogueRequested: (() -> Unit)? = null,
        extraHandler: ((String) -> Response?)? = null
    ): OkHttpCatalogueRemoteDataSource {
        val interceptor = Interceptor { chain ->
            val request = chain.request()
            val url = request.url.toString()
            extraHandler?.invoke(url)?.let { return@Interceptor it }

            val jsonBody = when (url) {
                CatalogueFeedConfig.MANIFEST_URL -> manifestProvider()
                CatalogueFeedConfig.CATALOGUE_URL -> {
                    onCatalogueRequested?.invoke()
                    catalogueProvider()
                }
                else -> return@Interceptor Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(404)
                    .message("Not Found")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }

            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(jsonBody.toResponseBody("application/json".toMediaType()))
                .build()
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .build()

        return OkHttpCatalogueRemoteDataSource(client)
    }

    suspend fun syncDatabaseWithRealRepoFeed(db: AppDatabase): CatalogueSyncOutcome.Updated {
        val syncManager = CatalogueSyncManager(
            db = db,
            remoteDataSource = buildMockOkHttpDataSource(),
            connectivityChecker = object : NetworkConnectivityChecker {
                override fun isInternetAvailable(): Boolean = true
            }
        )
        val outcome = syncManager.syncCatalogue(isInitialSetup = true)
        return outcome as? CatalogueSyncOutcome.Updated
            ?: error("Expected initial sync Updated outcome, got $outcome")
    }
}
