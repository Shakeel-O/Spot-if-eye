package com.spotifeye.app.data.repository

import com.spotifeye.app.BuildConfig
import com.spotifeye.app.data.api.GitHubApi
import javax.inject.Inject
import javax.inject.Singleton

sealed class UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseUrl: String,
        val apkDownloadUrl: String?,
        val apkFileName: String?,
        val releaseNotes: String?
    ) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

@Singleton
class UpdateRepository @Inject constructor(
    private val gitHubApi: GitHubApi
) {

    suspend fun checkForUpdate(): UpdateCheckResult {
        val repo = BuildConfig.GH_REPO
        val parts = repo.split("/")
        if (parts.size != 2 || parts.any { it.isBlank() }) {
            return UpdateCheckResult.Error("Invalid GH_REPO configuration: \"$repo\"")
        }
        val (owner, name) = parts

        val release = try {
            gitHubApi.getLatestRelease(owner, name)
        } catch (e: Exception) {
            return UpdateCheckResult.Error(e.message ?: "Failed to reach GitHub")
        }

        val current = BuildConfig.VERSION_NAME
        val latest = release.tagName.removePrefix("v")

        return if (compareVersions(latest, current) > 0) {
            val apk = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
            UpdateCheckResult.UpdateAvailable(
                currentVersion = current,
                latestVersion = latest,
                releaseUrl = release.htmlUrl,
                apkDownloadUrl = apk?.browserDownloadUrl,
                apkFileName = apk?.name,
                releaseNotes = release.body?.takeIf { it.isNotBlank() }
            )
        } else {
            UpdateCheckResult.UpToDate(current)
        }
    }

    /**
     * Compares two dot-separated numeric version strings. Non-numeric segments
     * are treated as 0. Shorter versions are right-padded with zeros.
     * Returns >0 if a>b, <0 if a<b, 0 if equal.
     */
    private fun compareVersions(a: String, b: String): Int {
        val aParts = a.split(".").map { it.toIntOrNull() ?: 0 }
        val bParts = b.split(".").map { it.toIntOrNull() ?: 0 }
        val size = maxOf(aParts.size, bParts.size)
        for (i in 0 until size) {
            val x = aParts.getOrElse(i) { 0 }
            val y = bParts.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }
}
