package com.arepaselcondor.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppUpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val apkPath: String,
    val sha256: String,
    val releaseNotes: String
)

object AppUpdateManager {

    private const val BASE_URL =
        "https://bznceibkjlkwuhwedckm.supabase.co"

    private const val VERSION_URL =
        "$BASE_URL/storage/v1/object/public/app-updates/version.json"

    private const val MAX_APK_SIZE = 50L * 1024L * 1024L
    private const val UPDATE_PREFS = "app_update_cleanup"
    private const val KEY_PENDING_VERSION = "pending_version_code"
    private const val KEY_PENDING_APK = "pending_apk_name"

    suspend fun checkForUpdate(context: Context): AppUpdateInfo? =
        withContext(Dispatchers.IO) {
            val json = readUrl(VERSION_URL)
            val data = JSONObject(json)

            val update = AppUpdateInfo(
                versionCode = data.getLong("versionCode"),
                versionName = data.getString("versionName"),
                apkPath = data.getString("apkPath"),
                sha256 = data.getString("sha256").lowercase(),
                releaseNotes = data.optString("releaseNotes", "")
            )

            require(update.versionCode > 0) {
                "Código de versión inválido."
            }
            require(update.versionName.isNotBlank()) {
                "Nombre de versión vacío."
            }
            require(
                update.apkPath.matches(Regex("[A-Za-z0-9._-]+\\.apk"))
            ) {
                "Nombre de APK no válido."
            }
            require(update.sha256.matches(Regex("[a-f0-9]{64}"))) {
                "Firma SHA-256 no válida."
            }

            val packageInfo = if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }

            val installedVersion = if (Build.VERSION.SDK_INT >= 28) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }

            if (update.versionCode > installedVersion) update else null
        }

    suspend fun downloadApk(
        context: Context,
        update: AppUpdateInfo
    ): File = withContext(Dispatchers.IO) {

        val url = "$BASE_URL/storage/v1/object/public/app-updates/${update.apkPath}"
        val connection = URL(url).openConnection() as HttpURLConnection

        val directory = File(context.cacheDir, "updates")
        if (!directory.exists() && !directory.mkdirs()) {
            throw Exception("No se pudo preparar el almacenamiento.")
        }

        val apkFile = File(directory, update.apkPath)
        val tempFile = File(directory, "${update.apkPath}.part")
        var completed = false

        try {
            tempFile.delete()

            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            connection.requestMethod = "GET"
            connection.connect()

            if (connection.responseCode !in 200..299) {
                throw Exception("No se pudo descargar la actualización.")
            }

            val contentLength = connection.contentLengthLong
            if (contentLength > MAX_APK_SIZE) {
                throw Exception("La APK supera el límite permitido.")
            }

            var totalBytes = 0L

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(8192)

                    while (true) {
                        val count = input.read(buffer)
                        if (count == -1) break

                        totalBytes += count

                        if (totalBytes > MAX_APK_SIZE) {
                            throw Exception("La APK supera el límite permitido.")
                        }

                        output.write(buffer, 0, count)
                    }

                    output.fd.sync()
                }
            }

            if (totalBytes == 0L) {
                throw Exception("El archivo descargado está vacío.")
            }

            val actualHash = calculateSha256(tempFile)

            if (actualHash != update.sha256) {
                throw Exception(
                    "La verificación de seguridad falló. Descarga cancelada."
                )
            }

            apkFile.delete()

            if (!tempFile.renameTo(apkFile)) {
                throw Exception("No se pudo preparar la APK descargada.")
            }

            completed = true
            apkFile

        } finally {
            connection.disconnect()

            if (!completed) {
                tempFile.delete()
                apkFile.delete()
            }
        }
    }

    fun installApk(context: Context, apkFile: File, expectedVersionCode: Long): Boolean {
        if (!apkFile.exists()) {
            throw Exception("No se encontró el archivo de actualización.")
        }

        verifyApkSignature(context, apkFile)

        if (Build.VERSION.SDK_INT >= 26 &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val settingsIntent = Intent(
                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            context.startActivity(settingsIntent)
            return false
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(
                uri,
                "application/vnd.android.package-archive"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val prefs = context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
        check(
            prefs.edit()
                .putLong(KEY_PENDING_VERSION, expectedVersionCode)
                .putString(KEY_PENDING_APK, apkFile.name)
                .commit()
        ) {
            "No se pudo registrar la actualización pendiente."
        }

        try {
            context.startActivity(installIntent)
        } catch (e: Exception) {
            prefs.edit()
                .remove(KEY_PENDING_VERSION)
                .remove(KEY_PENDING_APK)
                .apply()
            throw e
        }

        return true
    }

    fun cleanupInstalledUpdate(context: Context) {
        try {
            val prefs = context.getSharedPreferences(
                UPDATE_PREFS,
                Context.MODE_PRIVATE
            )

            val expectedVersion = prefs.getLong(KEY_PENDING_VERSION, -1L)
            val apkName = prefs.getString(KEY_PENDING_APK, null) ?: return

            if (expectedVersion <= 0L ||
                !apkName.matches(Regex("[A-Za-z0-9._-]+\\.apk"))
            ) {
                return
            }

            @Suppress("DEPRECATION")
            val packageInfo = context.packageManager.getPackageInfo(
                context.packageName,
                0
            )

            @Suppress("DEPRECATION")
            val installedVersion = if (Build.VERSION.SDK_INT >= 28) {
                packageInfo.longVersionCode
            } else {
                packageInfo.versionCode.toLong()
            }

            // No borrar nada hasta confirmar la versión instalada.
            if (installedVersion < expectedVersion) return

            val updatesDir = File(context.cacheDir, "updates").canonicalFile
            val apkFile = File(updatesDir, apkName).canonicalFile

            // Solo se permite borrar archivos dentro de la carpeta updates.
            if (apkFile.parentFile != updatesDir) return

            if (apkFile.exists() && !apkFile.delete()) {
                return
            }

            prefs.edit()
                .remove(KEY_PENDING_VERSION)
                .remove(KEY_PENDING_APK)
                .apply()

        } catch (_: Exception) {
            // Si hay algún error, conservar el APK y volver a comprobar después.
        }
    }

    private fun verifyApkSignature(context: Context, apkFile: File) {
        val flags = if (Build.VERSION.SDK_INT >= 28) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

        @Suppress("DEPRECATION")
        val installedInfo = context.packageManager.getPackageInfo(
            context.packageName,
            flags
        )

        @Suppress("DEPRECATION")
        val downloadedInfo = context.packageManager.getPackageArchiveInfo(
            apkFile.absolutePath,
            flags
        ) ?: throw Exception("Android no reconoce la APK descargada.")

        if (downloadedInfo.packageName != context.packageName) {
            throw Exception("La APK no pertenece a Arepas El Cóndor.")
        }

        val installedCertificates = certificateDigests(installedInfo)
        val downloadedCertificates = certificateDigests(downloadedInfo)

        if (installedCertificates != downloadedCertificates) {
            throw Exception(
                "La firma digital no coincide con la aplicación instalada. Instalación cancelada."
            )
        }
    }

    private fun certificateDigests(packageInfo: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= 28) {
            packageInfo.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            packageInfo.signatures
        }

        require(!signatures.isNullOrEmpty()) {
            "No se pudo verificar el certificado de firma."
        }

        return signatures.map { signature ->
            MessageDigest.getInstance("SHA-256")
                .digest(signature.toByteArray())
                .joinToString("") { byte ->
                    "%02x".format(byte)
                }
        }.toSet()
    }

    private fun readUrl(address: String): String {
        val connection = URL(address).openConnection() as HttpURLConnection

        try {
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.requestMethod = "GET"
            connection.connect()

            if (connection.responseCode !in 200..299) {
                throw Exception("No se pudo consultar la versión disponible.")
            }

            return connection.inputStream.bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun calculateSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")

        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count == -1) break
                digest.update(buffer, 0, count)
            }
        }

        return digest.digest().joinToString("") {
            "%02x".format(it)
        }
    }
}
