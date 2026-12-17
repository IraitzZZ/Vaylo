package com.vaylo.app.updates

import org.json.JSONObject

internal const val GITHUB_PACKAGE = "com.vaylo.app.drivepreview"
private const val REPOSITORY = "https://raw.githubusercontent.com/IraitzZZ/Vaylo"
internal const val UPDATE_FEED = "$REPOSITORY/main/downloads/update.json"
internal const val MAX_APK_BYTES = 100L * 1024 * 1024

internal data class GithubUpdate(val version: String, val code: Long, val sha256: String, val bytes: Long) {
    val filename get() = "Vaylo-Conduccion-$version.apk"
    val url get() = "$REPOSITORY/refs/tags/v$version/downloads/$filename"

    companion object {
        fun parse(json: String, installedCode: Long): GithubUpdate? {
            val value = JSONObject(json)
            val version = value.getString("version")
            val code = value.getLong("versionCode")
            val sha256 = value.getString("sha256")
            val bytes = value.getLong("bytes")
            if (value.getString("packageName") != GITHUB_PACKAGE || code <= installedCode ||
                !version.matches(Regex("[0-9]{1,6}\\.[0-9]{1,6}\\.[0-9]{1,6}")) ||
                !sha256.matches(Regex("[a-f0-9]{64}")) || bytes !in 1..MAX_APK_BYTES
            ) return null
            return GithubUpdate(version, code, sha256, bytes)
        }
    }
}
