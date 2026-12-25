package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val isUpdateAvailable: Boolean,
)

/**
 * Zero-dependency GitHub Releases updater using HttpURLConnection + org.json on Dispatchers.IO.
 * Downloads APKs strictly into cacheDir/updates/, prunes old APKs, and installs via FileProvider.
 */
object AppUpdater {

    const val DEFAULT_REPO_SLUG = "danishali59397-prog/PhantomLauncher"
    const val AUTO_CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L // 12 hours

    private val SAFE_REPO_REGEX = Regex("^[a-zA-Z0-9._-]+/[a-zA-Z0-9._-]+$")

    suspend fun checkLatestRelease(repoSlug: String): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanSlug = repoSlug.trim().ifEmpty { DEFAULT_REPO_SLUG }
            require(SAFE_REPO_REGEX.matches(cleanSlug)) { "Invalid GitHub repo format (use owner/repo)" }

            val apiUrl = "https://api.github.com/repos/$cleanSlug/releases/latest"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PhantomLauncher/${BuildConfig.VERSION_NAME}")
            }

            try {
                val code = conn.responseCode
                if (code == 404) error("No published release found yet")
                if (code !in 200..299) error("Update check failed (HTTP $code)")

                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "").trim()
                val version = tag.removePrefix("v").removePrefix("V").trim()
                val notes = json.optString("body", "").trim()
                    .ifEmpty { "Bug fixes and speed improvements." }

                var apkUrl: String? = null
                var apkName: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        val url = asset.optString("browser_download_url", "")
                        if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                            apkUrl = url
                            apkName = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                            break
                        }
                    }
                }

                val isNewer = version.isNotEmpty() &&
                    compareSemVer(version, BuildConfig.VERSION_NAME) > 0

                ReleaseInfo(
                    tagName = tag.ifEmpty { "v$version" },
                    versionName = version.ifEmpty { BuildConfig.VERSION_NAME },
                    releaseNotes = notes.take(800),
                    apkDownloadUrl = apkUrl,
                    apkFileName = apkName,
                    isUpdateAvailable = isNewer,
                )
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        fileName: String,
        onProgress: (Int) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(downloadUrl.startsWith("https://")) { "Only HTTPS downloads allowed" }

            val updatesDir = File(context.cacheDir, "updates").apply { if (!exists()) mkdirs() }
            // Prune old cached APKs to protect 64GB storage
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .ifEmpty { "PhantomLauncher-update.apk" }
            val destFile = File(updatesDir, safeName)

            val conn = openHttpsWithRedirects(downloadUrl)
            try {
                val code = conn.responseCode
                if (code !in 200..299) error("Download failed (HTTP $code)")
                val totalBytes = conn.contentLengthLong
                var downloadedBytes = 0L
                var lastReportedPct = -1

                conn.inputStream.use { input ->
                    FileOutputStream(destFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0L) {
                                val pct = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastReportedPct) {
                                    lastReportedPct = pct
                                    onProgress(pct)
                                }
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(100)
                destFile
            } finally {
                conn.disconnect()
            }
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        return runCatching {
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun compareSemVer(remote: String, local: String): Int {
        val rParts = remote.substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
        val lParts = local.substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size, 3)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    private fun openHttpsWithRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(4) {
            require(currentUrl.startsWith("https://")) { "Blocked non-HTTPS redirect" }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 10000
                readTimeout = 20000
                setRequestProperty("User-Agent", "PhantomLauncher/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                if (next.isNullOrBlank()) error("Invalid redirect")
                currentUrl = next
            } else {
                return conn
            }
        }
        error("Too many redirects")
    }
}
