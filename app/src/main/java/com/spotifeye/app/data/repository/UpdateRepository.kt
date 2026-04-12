package com.spotifeye.app.data.repository

import com.spotifeye.app.BuildConfig
import com.spotifeye.app.data.api.GithubApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

sealed class UpdateResult {
    data class Available(val latestVersion: String, val releaseUrl: String) : UpdateResult()
    data object UpToDate : UpdateResult()
    data object NotConfigured : UpdateResult()
    data class Error(val message: String) : UpdateResult()
}

@Singleton
class UpdateRepository @Inject constructor(
    private val githubApi: GithubApi
) {

    suspend fun checkForUpdate(): UpdateResult = withContext(Dispatchers.IO) {
        val repo = BuildConfig.GITHUB_REPO
        if (repo.isBlank() || !repo.contains('/')) {
            return@withContext UpdateResult.NotConfigured
        }

        val (owner, repoName) = repo.split('/', limit = 2).let { it[0] to it[1] }
        if (owner.isBlank() || repoName.isBlank()) {
            return@withContext UpdateResult.NotConfigured
        }

        try {
            val response = githubApi.getLatestRelease(owner, repoName)
            // 404 means no releases have been published yet — treat as up to date.
            if (response.code() == 404) return@withContext UpdateResult.UpToDate
            if (!response.isSuccessful) {
                return@withContext UpdateResult.Error("GitHub API returned ${response.code()}")
            }
            val release = response.body() ?: return@withContext UpdateResult.Error("Empty response from GitHub")

            val latest = normalizeVersion(release.tagName)
            val current = normalizeVersion(BuildConfig.VERSION_NAME)

            if (compareVersions(latest, current) > 0) {
                UpdateResult.Available(release.tagName, release.htmlUrl)
            } else {
                UpdateResult.UpToDate
            }
        } catch (e: IOException) {
            UpdateResult.Error(e.message ?: "Network error")
        } catch (e: Exception) {
            UpdateResult.Error(e.message ?: "Unknown error")
        }
    }

    /** Strip leading "v"/"V" and any pre-release/build suffix after a "-" or "+". */
    private fun normalizeVersion(raw: String): String {
        val trimmed = raw.trim().removePrefix("v").removePrefix("V")
        val cut = trimmed.indexOfAny(charArrayOf('-', '+'))
        return if (cut >= 0) trimmed.substring(0, cut) else trimmed
    }

    /** Element-wise numeric comparison so 1.10 > 1.9. Non-numeric segments treated as 0. */
    private fun compareVersions(a: String, b: String): Int {
        val aParts = a.split('.').map { it.toIntOrNull() ?: 0 }
        val bParts = b.split('.').map { it.toIntOrNull() ?: 0 }
        val max = maxOf(aParts.size, bParts.size)
        for (i in 0 until max) {
            val ai = aParts.getOrElse(i) { 0 }
            val bi = bParts.getOrElse(i) { 0 }
            if (ai != bi) return ai.compareTo(bi)
        }
        return 0
    }
}
