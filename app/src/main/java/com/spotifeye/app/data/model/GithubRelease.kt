package com.spotifeye.app.data.model

import com.google.gson.annotations.SerializedName

/**
 * Minimal subset of the GitHub "latest release" response we care about.
 * See https://docs.github.com/en/rest/releases/releases#get-the-latest-release
 */
data class GithubRelease(
    @SerializedName("tag_name") val tagName: String,
    @SerializedName("html_url") val htmlUrl: String,
    @SerializedName("name") val name: String?
)
