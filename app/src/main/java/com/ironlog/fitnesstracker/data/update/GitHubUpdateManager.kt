package com.ironlog.fitnesstracker.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.ironlog.fitnesstracker.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manual, on-demand GitHub Releases updater.
 * Makes ZERO background requests; network is only touched when the user taps "Check for Updates".
 */
@Singleton
class GitHubUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    companion object {
        const val GITHUB_OWNER = "Yusuf-l"
        const val GITHUB_REPO = "ironlog"
        const val LATEST_RELEASE_API_URL =
            "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val READ_TIMEOUT_MS = 20_000
    }

    suspend fun checkForUpdates(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(LATEST_RELEASE_API_URL)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "IronLog-Android/$currentVersion")
            }

            val code = connection.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    parseReleaseJson(body, currentVersion, json)
                }
                HttpURLConnection.HTTP_NOT_FOUND -> {
                    UpdateCheckResult.NoReleasePublished("No GitHub release is published yet for $GITHUB_OWNER/$GITHUB_REPO.")
                }
                HttpURLConnection.HTTP_FORBIDDEN -> {
                    UpdateCheckResult.Error("GitHub API rate limit reached. Please try again later.")
                }
                else -> {
                    UpdateCheckResult.Error("GitHub returned HTTP $code while checking for updates.")
                }
            }
        } catch (e: IOException) {
            UpdateCheckResult.Error("Unable to reach GitHub. Check your internet connection and try again.")
        } catch (e: Exception) {
            UpdateCheckResult.Error("Update check failed: ${e.message ?: "unexpected error"}")
        } finally {
            connection?.disconnect()
        }
    }

    fun downloadApk(release: AppReleaseInfo): Flow<ApkDownloadState> = flow {
        emit(ApkDownloadState.Downloading(0L, release.apkSizeBytes, 0f))

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean up older downloaded APKs to keep cache tidy
        updatesDir.listFiles()?.forEach { old ->
            if (old.isFile) old.delete()
        }

        val safeName = release.apkName
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "IronLog-${release.versionTag}.apk" }
        val partFile = File(updatesDir, "$safeName.part")
        val targetFile = File(updatesDir, safeName)

        var connection: HttpURLConnection? = null
        try {
            connection = openFollowingRedirects(release.apkDownloadUrl)
            val code = connection.responseCode
            if (code !in 200..299) {
                emit(ApkDownloadState.Failed("Download failed (HTTP $code)."))
                return@flow
            }

            val contentLength = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloaded = 0L
            var lastEmitTime = 0L

            connection.inputStream.use { input ->
                partFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val now = System.currentTimeMillis()
                        if (now - lastEmitTime >= 120L || (contentLength > 0 && downloaded >= contentLength)) {
                            lastEmitTime = now
                            val frac = if (contentLength > 0L) {
                                (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                            } else null
                            emit(ApkDownloadState.Downloading(downloaded, contentLength, frac))
                        }
                    }
                    output.flush()
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            emit(ApkDownloadState.Downloaded(targetFile))
        } catch (e: kotlinx.coroutines.CancellationException) {
            partFile.delete()
            throw e
        } catch (e: IOException) {
            partFile.delete()
            emit(ApkDownloadState.Failed("Download interrupted. Check your connection and try again."))
        } catch (e: Exception) {
            partFile.delete()
            emit(ApkDownloadState.Failed("Download error: ${e.message ?: "unexpected error"}"))
        } finally {
            connection?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    fun canRequestPackageInstalls(): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun buildInstallApkIntent(apkFile: File): Intent {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildUnknownAppSourcesSettingsIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun openFollowingRedirects(startUrl: String, maxHops: Int = 5): HttpURLConnection {
        var currentUrl = startUrl
        repeat(maxHops) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "IronLog-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("Redirect without Location header")
                }
                currentUrl = location
            } else {
                return conn
            }
        }
        throw IOException("Too many redirects while downloading APK")
    }

    internal fun parseReleaseJson(
        rawJson: String,
        currentVersion: String,
        parser: Json = json
    ): UpdateCheckResult {
        val dto = runCatching { parser.decodeFromString<GitHubReleaseDto>(rawJson) }
            .getOrElse { return UpdateCheckResult.Error("Invalid GitHub release payload.") }

        if (dto.tagName.isBlank()) {
            return UpdateCheckResult.NoReleasePublished("Release tag is missing.")
        }

        val parsedRemote = SemVerComparator.parse(dto.tagName)
            ?: return UpdateCheckResult.Error("Unsupported release tag format: ${dto.tagName}")

        if (!SemVerComparator.isNewer(dto.tagName, currentVersion)) {
            return UpdateCheckResult.UpToDate(
                currentVersion = currentVersion,
                latestTag = dto.tagName
            )
        }

        val apkAsset = dto.assets.firstOrNull { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) &&
                asset.name.contains("IronLog", ignoreCase = true)
        } ?: dto.assets.firstOrNull { asset ->
            asset.name.endsWith(".apk", ignoreCase = true)
        }

        if (apkAsset == null || apkAsset.browserDownloadUrl.isBlank()) {
            return UpdateCheckResult.Error(
                "Version ${dto.tagName} was found on GitHub, but no APK asset is attached yet."
            )
        }

        return UpdateCheckResult.UpdateAvailable(
            AppReleaseInfo(
                versionTag = dto.tagName,
                normalizedVersion = parsedRemote.toString(),
                title = dto.name.ifBlank { "IronLog ${dto.tagName}" },
                releaseNotes = dto.body.ifBlank { "No release notes provided." },
                htmlUrl = dto.htmlUrl,
                apkName = apkAsset.name,
                apkDownloadUrl = apkAsset.browserDownloadUrl,
                apkSizeBytes = apkAsset.size
            )
        )
    }
}
