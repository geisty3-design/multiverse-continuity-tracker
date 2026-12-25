package com.multiverse.continuity.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val tagName: String,
    val versionClean: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val htmlUrl: String,
    val isNewer: Boolean,
    val watchApkDownloadUrl: String = ""
)

enum class InstallPromptOutcome {
    LAUNCHED_INSTALLER,
    REQUESTED_UNKNOWN_SOURCES_PERMISSION
}

/**
 * Self-contained GitHub Releases APK auto-updater matching the `geisty3-design` Android app suite.
 * Supports both Phone in-app APK upgrades and beaming the Pixel Watch 4 companion APK.
 */
object AppUpdater {

    const val DEFAULT_GITHUB_REPO = "geisty3-design/multiverse-continuity-tracker"
    private const val TARGET_APK_FILENAME = "MultiverseContinuityTracker-latest.apk"
    const val TARGET_WATCH_APK_FILENAME = "Watch-MultiverseContinuityTracker-PixelWatch4.apk"

    suspend fun checkLatestRelease(
        repoSlug: String = DEFAULT_GITHUB_REPO,
        currentVersion: String
    ): Result<ReleaseUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanedRepo = repoSlug.trim()
                .removePrefix("https://github.com/")
                .removeSuffix(".git")
                .trim('/')

            require(cleanedRepo.contains("/") && cleanedRepo.split("/").size == 2) {
                "Set GitHub repository in 'owner/repo' format (e.g. $DEFAULT_GITHUB_REPO)."
            }

            val apiUrl = "https://api.github.com/repos/$cleanedRepo/releases/latest"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MultiverseContinuityTracker-Android/$currentVersion")
            }

            val body = try {
                if (conn.responseCode == 404) {
                    throw IllegalStateException("No published GitHub Release found yet for $cleanedRepo.")
                }
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("GitHub Releases API returned HTTP ${conn.responseCode}.")
                }
                BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            } finally {
                conn.disconnect()
            }

            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "v1.0.0")
            val remoteVer = tagName.removePrefix("v").removePrefix("V").trim()
            val notes = json.optString("body", "").trim().take(500)
            val htmlUrl = json.optString("html_url", "https://github.com/$cleanedRepo/releases")

            var apkUrl = ""
            var watchApkUrl = ""
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (!name.endsWith(".apk", ignoreCase = true)) continue
                    val url = asset.optString("browser_download_url", "")
                    val isWatchAsset = name.contains("watch", ignoreCase = true) ||
                        name.contains("wear", ignoreCase = true)
                    if (isWatchAsset) {
                        if (watchApkUrl.isBlank()) watchApkUrl = url
                    } else if (url.isNotBlank()) {
                        if (apkUrl.isBlank() || name.equals("MultiverseContinuityTracker.apk", ignoreCase = true)) {
                            apkUrl = url
                        }
                    }
                }
            }

            ReleaseUpdateInfo(
                tagName = tagName,
                versionClean = remoteVer,
                releaseNotes = notes,
                apkDownloadUrl = apkUrl,
                htmlUrl = htmlUrl,
                isNewer = isRemoteVersionNewer(remoteVer, currentVersion),
                watchApkDownloadUrl = watchApkUrl
            )
        }
    }

    fun isRemoteVersionNewer(remote: String, current: String): Boolean {
        val rParts = remote.removePrefix("v").removePrefix("V")
            .split(".", "-").mapNotNull { it.toIntOrNull() }
        val cParts = current.removePrefix("v").removePrefix("V")
            .split(".", "-").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    suspend fun downloadApkToCache(
        context: Context,
        downloadUrl: String,
        targetFilename: String = TARGET_APK_FILENAME,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(downloadUrl.isNotBlank()) { "Release does not contain the requested .apk asset." }
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(updatesDir, targetFilename)

            val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "MultiverseContinuityTracker-Updater")
            }

            try {
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("APK download failed with HTTP ${conn.responseCode}")
                }
                val total = conn.contentLengthLong
                var downloaded = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            if (total > 0) {
                                onProgress(((downloaded * 100) / total).toInt().coerceIn(0, 100))
                            }
                        }
                    }
                }
                onProgress(100)
                targetFile
            } finally {
                conn.disconnect()
            }
        }
    }

    fun shareWatchApkToInstaller(context: Context, apkFile: File) {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, apkUri)
            putExtra(Intent.EXTRA_SUBJECT, "Multiverse Continuity Tracker — Pixel Watch 4 APK")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            shareIntent,
            "Beam Watch APK via Wear Installer 2, Bugjaeger, or Save to Files"
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun promptInstallApk(context: Context, apkFile: File): InstallPromptOutcome {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return InstallPromptOutcome.REQUESTED_UNKNOWN_SOURCES_PERMISSION
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return InstallPromptOutcome.LAUNCHED_INSTALLER
    }
}
