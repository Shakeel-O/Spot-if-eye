package com.spotifeye.app.data.model

import com.google.gson.annotations.SerializedName

data class GitHubRelease(
    @SerializedName("tag_name") val tagName: String,
    @SerializedName("html_url") val htmlUrl: String,
    val name: String?,
    val body: String?,
    val assets: List<GitHubAsset> = emptyList()
)

data class GitHubAsset(
    val name: String,
    @SerializedName("browser_download_url") val browserDownloadUrl: String,
    val size: Long
)
