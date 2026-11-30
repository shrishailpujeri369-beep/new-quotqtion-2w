package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import kotlin.coroutines.coroutineContext

interface NetworkConnectivityChecker {
    fun isInternetAvailable(): Boolean
}

class AndroidNetworkConnectivityChecker(
    private val context: Context
) : NetworkConnectivityChecker {
    override fun isInternetAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ||
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
    }
}

interface CatalogueRemoteDataSource {
    suspend fun fetchManifest(manifestUrl: String): RemoteCatalogueManifest
    suspend fun downloadCatalogueJson(
        catalogueUrl: String,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit
    ): String
}

class OkHttpCatalogueRemoteDataSource(
    private val okHttpClient: OkHttpClient = defaultHttpsClient()
) : CatalogueRemoteDataSource {

    override suspend fun fetchManifest(manifestUrl: String): RemoteCatalogueManifest {
        val raw = executeHttpsDownload(manifestUrl) { _, _ -> }
        return CatalogueJsonParser.parseAndValidateManifest(raw)
    }

    override suspend fun downloadCatalogueJson(
        catalogueUrl: String,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit
    ): String {
        return executeHttpsDownload(catalogueUrl, onProgress)
    }

    private suspend fun executeHttpsDownload(
        url: String,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit
    ): String {
        val validatedUrl = CatalogueJsonParser.validateHttpsUrl(url, "url", required = true)
        return withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(validatedUrl)
                .header("Accept", "application/json")
                .header("Cache-Control", "no-cache")
                .build()

            try {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw CatalogueSyncException(
                            SyncErrorType.SERVER_ERROR,
                            "Server returned HTTP ${response.code} while downloading catalogue."
                        )
                    }
                    val body = response.body ?: throw CatalogueSyncException(
                        SyncErrorType.INTERRUPTED_DOWNLOAD,
                        "Server returned an empty response body."
                    )

                    val totalBytes = body.contentLength()
                    val buffer = ByteArray(8 * 1024)
                    val out = ByteArrayOutputStream()
                    var bytesReadTotal = 0L

                    body.byteStream().use { input ->
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                            bytesReadTotal += read
                            onProgress(bytesReadTotal, totalBytes)
                        }
                    }

                    if (totalBytes > 0L && bytesReadTotal < totalBytes) {
                        throw CatalogueSyncException(
                            SyncErrorType.INTERRUPTED_DOWNLOAD,
                            "Download interrupted before completion ($bytesReadTotal of $totalBytes bytes received)."
                        )
                    }

                    out.toString(Charsets.UTF_8.name())
                }
            } catch (e: CatalogueSyncException) {
                throw e
            } catch (e: SocketTimeoutException) {
                throw CatalogueSyncException(
                    SyncErrorType.TIMEOUT,
                    "Connection timed out while contacting the catalogue server. Please retry.",
                    e
                )
            } catch (e: UnknownHostException) {
                throw CatalogueSyncException(
                    SyncErrorType.NO_INTERNET,
                    "Unable to reach the catalogue host. Please check your internet connection.",
                    e
                )
            } catch (e: ConnectException) {
                throw CatalogueSyncException(
                    SyncErrorType.NO_INTERNET,
                    "Could not connect to the catalogue server. Please check your internet connection.",
                    e
                )
            } catch (e: SSLException) {
                throw CatalogueSyncException(
                    SyncErrorType.SECURITY_HTTPS_REQUIRED,
                    "Secure HTTPS connection failed while verifying the catalogue server.",
                    e
                )
            } catch (e: IOException) {
                throw CatalogueSyncException(
                    SyncErrorType.INTERRUPTED_DOWNLOAD,
                    "Download interrupted: ${e.message ?: "network I/O error"}.",
                    e
                )
            }
        }
    }

    companion object {
        fun defaultHttpsClient(): OkHttpClient = OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }
}
