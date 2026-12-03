package me.spica27.spicamusic.ui.about

import android.app.DownloadManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Environment
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.spica27.spicamusic.R
import java.io.File
import java.net.URI
import java.security.MessageDigest

internal const val APK_MIME_TYPE = "application/vnd.android.package-archive"

internal sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState

    data class Downloading(
        val downloaded: Long,
        val total: Long,
        val paused: Boolean = false,
    ) : UpdateDownloadState

    data object Verifying : UpdateDownloadState

    data class Ready(
        val file: File,
    ) : UpdateDownloadState

    data object Failed : UpdateDownloadState
}

/** DownloadManager owns the transfer, so dismissing the dialog or process death does not lose it. */
internal class AppUpdateDownloader(
    context: Context,
) {
    private val app = context.applicationContext
    private val downloads = app.getSystemService(DownloadManager::class.java)
    private val preferences = app.getSharedPreferences("app_update_download", Context.MODE_PRIVATE)

    private fun targetFile(asset: ReleaseAsset): File {
        val root = checkNotNull(app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS))
        val key = MessageDigest.getInstance("SHA-256").digest(asset.downloadUrl.toByteArray()).toHex()
        return File(root, "updates/$key.apk")
    }

    private fun downloadId(asset: ReleaseAsset): Long =
        if (preferences.getString("url", null) == asset.downloadUrl) preferences.getLong("id", -1) else -1

    suspend fun start(
        asset: ReleaseAsset,
        version: String,
    ) = withContext(Dispatchers.IO) {
        transferLock.withLock {
            require(isProjectApkUrl(asset.downloadUrl))
            val oldId = preferences.getLong("id", -1)
            if (oldId >= 0) downloads.remove(oldId)
            preferences.edit().clear().commit()
            val file = targetFile(asset)
            check(file.parentFile!!.isDirectory || file.parentFile!!.mkdirs())
            if (file.exists()) check(file.delete())
            val request =
                DownloadManager
                    .Request(asset.downloadUrl.toUri())
                    .setTitle("${app.getString(R.string.spica_app_label)} $version")
                    .setDescription(app.getString(R.string.about_update_downloading))
                    .setMimeType(APK_MIME_TYPE)
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                    .setAllowedOverMetered(true)
                    .setDestinationUri(android.net.Uri.fromFile(file))
            val id = downloads.enqueue(request)
            if (!preferences
                    .edit()
                    .putString("url", asset.downloadUrl)
                    .putLong("id", id)
                    .commit()
            ) {
                downloads.remove(id)
                error("Cannot persist update download")
            }
        }
    }

    suspend fun cancel(asset: ReleaseAsset) =
        withContext(Dispatchers.IO) {
            transferLock.withLock {
                val id = downloadId(asset)
                if (id >= 0) {
                    downloads.remove(id)
                    preferences.edit().clear().commit()
                }
            }
        }

    fun observe(asset: ReleaseAsset) =
        flow {
            var checkedFile: String? = null
            var valid = false
            while (currentCoroutineContext().isActive) {
                try {
                    val id = downloadId(asset)
                    if (id < 0) {
                        emit(UpdateDownloadState.Idle)
                    } else {
                        val status =
                            downloads.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
                                if (cursor == null || !cursor.moveToFirst()) {
                                    null
                                } else {
                                    Triple(
                                        cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)),
                                        cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
                                        cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)),
                                    )
                                }
                            }
                        when (status?.first) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                                val file = targetFile(asset)
                                val fingerprint = "$id:${file.length()}:${file.lastModified()}"
                                if (checkedFile != fingerprint) {
                                    emit(UpdateDownloadState.Verifying)
                                    valid =
                                        try {
                                            verifyUpdateApk(app, file, asset)
                                            true
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            false
                                        }
                                    checkedFile = fingerprint
                                }
                                emit(if (valid && file.isFile) UpdateDownloadState.Ready(file) else UpdateDownloadState.Failed)
                            }
                            DownloadManager.STATUS_PENDING, DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PAUSED ->
                                emit(
                                    UpdateDownloadState.Downloading(
                                        status.second.coerceAtLeast(0),
                                        status.third,
                                        status.first == DownloadManager.STATUS_PAUSED,
                                    ),
                                )
                            else -> emit(UpdateDownloadState.Failed)
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    emit(UpdateDownloadState.Failed)
                }
                delay(500)
            }
        }.distinctUntilChanged().flowOn(Dispatchers.IO)

    companion object {
        private val transferLock = Mutex()
    }
}

internal fun isProjectApkUrl(url: String): Boolean =
    runCatching {
        val uri = URI(url)
        uri.scheme == "https" &&
            uri.host == "github.com" &&
            uri.userInfo == null &&
            uri.port == -1 &&
            uri.path.startsWith("/GGBond-xxg/SPICaMusic_Android/releases/download/") &&
            uri.path.endsWith(".apk")
    }.getOrDefault(false)

internal fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

internal fun verifyDownloadBytes(
    file: File,
    asset: ReleaseAsset,
) {
    check(file.isFile && file.length() > 0)
    if (asset.size > 0) check(file.length() == asset.size) { "Incomplete APK" }
    asset.digest?.let { expected ->
        require(expected.matches(Regex("sha256:[a-fA-F0-9]{64}")))
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        check(digest.digest().toHex().equals(expected.substringAfter(':'), ignoreCase = true)) { "APK checksum mismatch" }
    }
}

internal fun verifyUpdateApk(
    context: Context,
    file: File,
    asset: ReleaseAsset,
) {
    verifyDownloadBytes(file, asset)
    val manager = context.packageManager
    val archive = checkNotNull(manager.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES))
    val installed = manager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    check(archive.packageName == context.packageName && archive.longVersionCode > installed.longVersionCode)
    val expected = checkNotNull(installed.signingInfo).apkContentsSigners.map { it.toCharsString() }.toSet()
    val actual = checkNotNull(archive.signingInfo).apkContentsSigners.map { it.toCharsString() }.toSet()
    check(expected.isNotEmpty() && actual == expected) { "APK signer mismatch" }
}

internal fun updateInstallIntent(
    context: Context,
    file: File,
): Intent {
    check(file.isFile)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, APK_MIME_TYPE)
        clipData = ClipData.newRawUri("update", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
