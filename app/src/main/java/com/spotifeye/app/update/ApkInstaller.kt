package com.spotifeye.app.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class ApkInstaller @Inject constructor(
    @ApplicationContext private val context: Context,
    @Named("github") private val okHttpClient: OkHttpClient
) {

    /**
     * Streams the APK at [url] into the app's cache dir, reporting progress as a
     * value between 0f and 1f (or -1f when content length is unknown).
     * Progress callbacks are throttled to whole-percent changes to avoid hundreds
     * of recompositions during download.
     */
    suspend fun downloadApk(
        url: String,
        fileName: String,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean stale downloads so we don't fill the cache.
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, fileName)

        val request = Request.Builder().url(url).build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Download failed: HTTP ${response.code}")
            }
            val body = response.body ?: throw IllegalStateException("Empty response body")
            val total = body.contentLength()
            body.byteStream().use { input ->
                out.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    var downloaded = 0L
                    var lastPercent = -1
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            val percent = (downloaded * 100 / total).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent / 100f)
                            }
                        } else {
                            onProgress(-1f)
                        }
                    }
                    if (total > 0 && lastPercent < 100) onProgress(1f)
                }
            }
        }
        out
    }

    /**
     * Launches the system package installer for the given APK file.
     * The user will be prompted by Android to allow installs from this source
     * the first time they do this.
     */
    fun installApk(file: File) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
