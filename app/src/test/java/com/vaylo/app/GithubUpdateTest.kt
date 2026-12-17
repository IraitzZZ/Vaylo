package com.vaylo.app

import com.vaylo.app.updates.GITHUB_PACKAGE
import com.vaylo.app.updates.GithubUpdate
import com.vaylo.app.updates.MAX_APK_BYTES
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class GithubUpdateTest {
    private fun feed() = JSONObject()
        .put("packageName", GITHUB_PACKAGE)
        .put("version", "0.6.6")
        .put("versionCode", 11)
        .put("sha256", "a".repeat(64))
        .put("bytes", 1500)

    @Test fun onlyOffersNewerVersionsFromTheSameChannel() {
        val current = feed()
        val update = GithubUpdate.parse(current.toString(), 10)
        assertEquals(
            "https://raw.githubusercontent.com/IraitzZZ/Vaylo/refs/tags/v0.6.6/downloads/Vaylo-Conduccion-0.6.6.apk",
            update?.url,
        )
        assertNull(GithubUpdate.parse(current.toString(), 11))
        assertNull(GithubUpdate.parse(current.toString(), 12))
        assertNull(GithubUpdate.parse(current.put("packageName", "com.vaylo.app.debug").toString(), 10))
    }

    @Test fun rejectsInvalidHashesSizesAndVersions() {
        assertNull(GithubUpdate.parse(feed().put("sha256", "invalid").toString(), 10))
        assertNull(GithubUpdate.parse(feed().put("bytes", MAX_APK_BYTES + 1).toString(), 10))
        assertNull(GithubUpdate.parse(feed().put("version", "../other").toString(), 10))
    }
}
