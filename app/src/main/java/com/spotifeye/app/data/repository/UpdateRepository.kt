package com.spotifeye.app.data.repository

import com.spotifeye.app.data.api.GithubApi
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class UpdateAvailable(
        val latestVersion: String,
        val releaseUrl: String
    ) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

@Singleton
class UpdateRepository @Inject constructor(
    private val api: GithubApi
) {

    /**
     * @param currentVersion BuildConfig.VERSION_NAME, e.g. "1.0"
     * @param repoSlug "owner/repo" from BuildConfig.GH_REPO
     */
    suspend fun checkForUpdate(
        currentVersion: String,
        repoSlug: String
    ): UpdateCheckResult {
        val (owner, repo) = parseSlug(repoSlug)
            ?: return UpdateCheckResult.Error("GitHub repo is not configured.")

        return try {
            val release = api.getLatestRelease(owner, repo)
            val latest = release.tagName.trimStart('v', 'V').trim()
            if (latest.isEmpty()) {
                UpdateCheckResult.UpToDate
            } else if (isNewer(latest, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(latest, release.htmlUrl)
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (e: HttpException) {
            // 404 = repo has no releases yet; treat as up-to-date rather than error.
            if (e.code() == 404) UpdateCheckResult.UpToDate
            else UpdateCheckResult.Error("GitHub returned HTTP ${e.code()}.")
        } catch (e: IOException) {
            UpdateCheckResult.Error("Network error. Check your connection and try again.")
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Unknown error checking for updates.")
        }
    }

    private fun parseSlug(slug: String): Pair<String, String>? {
        val parts = slug.trim().split('/')
        if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return null
        return parts[0] to parts[1]
    }

    /**
     * Compare dotted version strings numerically. Non-numeric tokens (e.g. "1.0-beta")
     * are treated as less-than the pure numeric equivalent of the same prefix.
     * Returns true if [latest] is strictly greater than [current].
     */
    internal fun isNewer(latest: String, current: String): Boolean {
        val a = tokenize(latest)
        val b = tokenize(current)
        val max = maxOf(a.size, b.size)
        for (i in 0 until max) {
            val x = a.getOrElse(i) { Token.Number(0) }
            val y = b.getOrElse(i) { Token.Number(0) }
            val cmp = compare(x, y)
            if (cmp != 0) return cmp > 0
        }
        return false
    }

    private sealed interface Token {
        data class Number(val value: Int) : Token
        data class Text(val value: String) : Token
    }

    private fun tokenize(version: String): List<Token> {
        // Split on '.'; a segment like "1-beta" splits into [1, -beta]: number first, then text.
        val tokens = mutableListOf<Token>()
        for (segment in version.split('.')) {
            val numericPart = segment.takeWhile { it.isDigit() }
            val rest = segment.drop(numericPart.length)
            if (numericPart.isNotEmpty()) {
                tokens.add(Token.Number(numericPart.toIntOrNull() ?: 0))
            }
            if (rest.isNotEmpty()) {
                tokens.add(Token.Text(rest))
            }
        }
        return tokens
    }

    private fun compare(a: Token, b: Token): Int = when {
        a is Token.Number && b is Token.Number -> a.value.compareTo(b.value)
        a is Token.Number && b is Token.Text -> 1   // pure number > suffixed
        a is Token.Text && b is Token.Number -> -1
        a is Token.Text && b is Token.Text -> a.value.compareTo(b.value)
        else -> 0
    }
}
