package com.vaylo.app.updates

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.yield
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.security.DigestInputStream
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

private const val CHECK_INTERVAL = 6 * 60 * 60 * 1000L
private const val RETRY_INTERVAL = 5 * 60 * 1000L

internal data class ReadyUpdate(val release: GithubUpdate, val file: File)

internal class UpdateController(private val app: Application) : AndroidViewModel(app) {
    private var nextCheck = 0L
    var ready by mutableStateOf<ReadyUpdate?>(null)
        private set

    suspend fun check() {
        if (app.packageName != GITHUB_PACKAGE || SystemClock.elapsedRealtime() < nextCheck) return
        try {
            val update = GithubUpdateDownload(app).download()
            nextCheck = SystemClock.elapsedRealtime() + CHECK_INTERVAL
            ready = update
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            nextCheck = SystemClock.elapsedRealtime() + RETRY_INTERVAL
        }
    }

    fun retry() {
        ready = null
        nextCheck = 0L
    }
}

private val downloadLock = Mutex()

internal class GithubUpdateDownload(private val app: Context) {
    private val directory get() = File(app.cacheDir, "updates")
    private val signingFlags = PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())

    suspend fun download(): ReadyUpdate? = withContext(Dispatchers.IO) {
        downloadLock.withLock {
            val installed = app.packageManager.getPackageInfo(app.packageName, signingFlags)
            val json = readUrl(UPDATE_FEED) { input ->
                val bytes = input.readNBytes(8_193)
                require(bytes.size <= 8_192)
                bytes.toString(Charsets.UTF_8)
            }
            val release = GithubUpdate.parse(json, installed.longVersionCode) ?: return@withLock null
            val installedSigners = installed.signingInfo?.apkContentsSigners?.toSet().orEmpty()
            fun compatible(file: File): Boolean {
                val apk = app.packageManager.getPackageArchiveInfo(file.absolutePath, signingFlags)
                return apk?.packageName == app.packageName && apk.longVersionCode == release.code &&
                    installedSigners.isNotEmpty() && apk.signingInfo?.apkContentsSigners?.toSet() == installedSigners
            }

            directory.mkdirs()
            val apk = File(directory, release.filename)
            if (apk.length() != release.bytes || digest(apk) != release.sha256 || !compatible(apk)) {
                val temp = File.createTempFile("update-", ".apk", directory)
                try {
                    readUrl(release.url) { input ->
                        temp.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var total = 0L
                            while (true) {
                                coroutineContext.ensureActive()
                                val size = input.read(buffer)
                                if (size == -1) break
                                total += size
                                require(total <= release.bytes)
                                output.write(buffer, 0, size)
                            }
                        }
                    }
                    require(temp.length() == release.bytes && digest(temp) == release.sha256 && compatible(temp))
                    if (!temp.renameTo(apk)) throw IOException("Could not save verified update")
                } finally {
                    temp.delete()
                }
            }
            directory.listFiles()?.filter { it != apk && it.name.startsWith("Vaylo-Conduccion-") }
                ?.forEach { it.delete() }
            ReadyUpdate(release, apk)
        }
    }

    private suspend fun <T> readUrl(url: String, read: suspend (InputStream) -> T): T {
        val connection = URI(url).toURL().openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 12_000
            connection.readTimeout = 15_000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("GitHub update unavailable")
            return connection.inputStream.use { read(it) }
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun digest(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        DigestInputStream(file.inputStream(), digest).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (input.read(buffer) != -1) yield()
        }
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}
