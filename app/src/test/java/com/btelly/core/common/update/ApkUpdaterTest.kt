package com.btelly.core.common.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkUpdaterTest {

    @Test
    fun `mergeChannelReleases keeps same-version fallback URL from backup channel`() {
        val gh = ApkUpdater.ReleaseInfo(
            versionName = "4.0.23",
            apkUrl = "https://github.com/qaqmin/btelly/releases/download/v4.0.23/BTelly-v4.0.23-release.apk",
            releaseNotes = "gh notes",
            channel = ApkUpdater.UpdateChannel.GITHUB,
        )
        val cb = ApkUpdater.ReleaseInfo(
            versionName = "4.0.23",
            apkUrl = "https://codeberg.org/min09577/btelly/releases/download/v4.0.23/BTelly-v4.0.23-release.apk",
            releaseNotes = "cb notes",
            channel = ApkUpdater.UpdateChannel.CODEBERG,
        )

        val merged = ApkUpdater.mergeChannelReleases(listOf(cb, gh))
        assertEquals(ApkUpdater.UpdateChannel.GITHUB, merged.channel)
        assertEquals(listOf(gh.apkUrl, cb.apkUrl), merged.allCandidateApkUrls)
    }

    @Test
    fun `mergeChannelReleases picks newer version and excludes stale fallback`() {
        val ghOld = ApkUpdater.ReleaseInfo(
            versionName = "4.0.22",
            apkUrl = "https://github.com/qaqmin/btelly/releases/download/v4.0.22/old.apk",
            releaseNotes = "",
            channel = ApkUpdater.UpdateChannel.GITHUB,
        )
        val cbNew = ApkUpdater.ReleaseInfo(
            versionName = "4.0.23",
            apkUrl = "https://codeberg.org/min09577/btelly/releases/download/v4.0.23/new.apk",
            releaseNotes = "",
            channel = ApkUpdater.UpdateChannel.CODEBERG,
        )

        val merged = ApkUpdater.mergeChannelReleases(listOf(ghOld, cbNew))
        assertEquals("4.0.23", merged.versionName)
        assertEquals(listOf(cbNew.apkUrl), merged.allCandidateApkUrls)
        assertTrue(ApkUpdater.isRemoteNewer("4.0.23", "4.0.22"))
    }
}
