package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed interface AppUpdateDownloadState {
    data object Idle : AppUpdateDownloadState
    data class Downloading(
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateDownloadState
    data object Verifying : AppUpdateDownloadState
    data class ReadyToInstall(val apkFile: File) : AppUpdateDownloadState
    data class NeedsInstallPermission(val apkFile: File) : AppUpdateDownloadState
    data class Error(val message: String) : AppUpdateDownloadState
}

object AppUpdateManager {

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    fun isValidHttpsDownloadUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return runCatching {
            val uri = Uri.parse(trimmed)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifySha256(file: File, expectedSha256: String): Boolean {
        val cleanExpected = expectedSha256.trim().lowercase(Locale.US)
        if (cleanExpected.isBlank()) return true
        if (cleanExpected.length != 64 || !cleanExpected.all { it in '0'..'9' || it in 'a'..'f' }) {
            return false
        }
        val actual = runCatching { computeSha256(file) }.getOrNull() ?: return false
        return actual.equals(cleanExpected, ignoreCase = true)
    }

    fun verifyApkPackage(
        context: Context,
        apkFile: File,
        minVersionCode: Int = BuildConfig.VERSION_CODE
    ): Result<Unit> {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return Result.failure(IllegalStateException("El archivo APK descargado está vacío o incompleto."))
        }
        val pm = context.packageManager
        val info = pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
            ?: return Result.failure(IllegalStateException("El archivo descargado no es un paquete APK válido."))
        if (info.packageName != context.packageName) {
            return Result.failure(
                IllegalStateException("El APK no corresponde a esta aplicación (${info.packageName}).")
            )
        }
        val archiveCode = PackageInfoCompat.getLongVersionCode(info)
        if (archiveCode <= minVersionCode.toLong()) {
            return Result.failure(
                IllegalStateException("El APK descargado (código $archiveCode) no es más reciente que la versión instalada.")
            )
        }
        return Result.success(Unit)
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        updateInfo: AppUpdateInfo,
        onState: (AppUpdateDownloadState) -> Unit
    ) = withContext(Dispatchers.IO) {
        val url = updateInfo.downloadUrl.trim()
        if (!isValidHttpsDownloadUrl(url)) {
            onState(AppUpdateDownloadState.Error("El enlace de actualización debe usar HTTPS válido."))
            return@withContext
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val targetFile = File(updatesDir, "nande_mercadito_v${updateInfo.latestVersionCode}.apk")
        val tempFile = File(updatesDir, "nande_mercadito_download.tmp")
        runCatching { if (tempFile.exists()) tempFile.delete() }

        try {
            onState(AppUpdateDownloadState.Downloading(0, 0L, updateInfo.fileSizeBytes))
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                .build()

            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    onState(
                        AppUpdateDownloadState.Error("No se pudo descargar el APK (HTTP ${response.code}).")
                    )
                    return@withContext
                }
                val body = response.body ?: run {
                    onState(AppUpdateDownloadState.Error("Respuesta de descarga vacía."))
                    return@withContext
                }
                val contentLength = body.contentLength().takeIf { it > 0L } ?: updateInfo.fileSizeBytes
                var downloaded = 0L
                var lastReportedPercent = -1

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val pct = if (contentLength > 0L) {
                                ((downloaded * 100L) / contentLength).toInt().coerceIn(0, 100)
                            } else {
                                -1
                            }
                            if (pct != lastReportedPercent || pct == 100) {
                                lastReportedPercent = pct
                                onState(AppUpdateDownloadState.Downloading(pct.coerceAtLeast(0), downloaded, contentLength))
                            }
                        }
                        output.flush()
                    }
                }
            }

            onState(AppUpdateDownloadState.Verifying)

            if (updateInfo.sha256.isNotBlank() && !verifySha256(tempFile, updateInfo.sha256)) {
                runCatching { tempFile.delete() }
                onState(
                    AppUpdateDownloadState.Error(
                        "La verificación de integridad SHA-256 falló. Descarga cancelada por seguridad."
                    )
                )
                return@withContext
            }

            val apkValidation = verifyApkPackage(context, tempFile, BuildConfig.VERSION_CODE)
            if (apkValidation.isFailure) {
                runCatching { tempFile.delete() }
                onState(
                    AppUpdateDownloadState.Error(
                        apkValidation.exceptionOrNull()?.localizedMessage ?: "El APK descargado no es válido."
                    )
                )
                return@withContext
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            if (canInstallPackages(context)) {
                onState(AppUpdateDownloadState.ReadyToInstall(targetFile))
            } else {
                onState(AppUpdateDownloadState.NeedsInstallPermission(targetFile))
            }
        } catch (e: CancellationException) {
            runCatching { tempFile.delete() }
            throw e
        } catch (e: Exception) {
            runCatching { tempFile.delete() }
            onState(
                AppUpdateDownloadState.Error(
                    e.localizedMessage ?: "Error al descargar la actualización."
                )
            )
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> {
        if (!apkFile.exists()) {
            return Result.failure(IllegalStateException("El archivo APK ya no está disponible."))
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
