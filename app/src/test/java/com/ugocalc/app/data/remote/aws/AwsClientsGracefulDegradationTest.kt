package com.ugocalc.app.data.remote.aws

import com.ugocalc.app.data.remote.github.GitHubReleaseClient
import com.ugocalc.app.data.repository.AppUpdateCheckResult
import com.ugocalc.app.data.repository.AppUpdateRepository
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AwsClientsGracefulDegradationTest {

    private val okHttp = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `resolveEndpointUrl supports Cloudflare Worker base URLs and static overrides`() {
        assertEquals(
            "https://ugocalc-api.example.workers.dev/inference",
            resolveEndpointUrl("https://ugocalc-api.example.workers.dev/", "inference"),
        )
        assertEquals(
            "https://raw.githubusercontent.com/user/repo/main/manifest.json",
            resolveEndpointUrl(
                baseUrl = "",
                path = "version",
                staticOverrideUrl = "https://raw.githubusercontent.com/user/repo/main/manifest.json",
            ),
        )
        assertNull(resolveEndpointUrl("", "inference"))
        assertNull(resolveEndpointUrl("ftp://invalid", "inference"))
    }

    @Test
    fun `RealCloudSyncClient degrades immediately when baseUrl is blank or payload is malformed`() = runBlocking {
        val disabledClient = RealCloudSyncClient(okHttp, json, "")
        assertTrue(disabledClient.fetchInferenceRecords().isEmpty())
        assertTrue(disabledClient.fetchCalibrationRecords().isEmpty())
        assertTrue(disabledClient.sendEvent("inference", "e1", "u1", "{}") is SyncResult.FatalError)

        val enabledClient = RealCloudSyncClient(okHttp, json, "https://example.invalid")
        val badJsonResult = enabledClient.sendEvent("inference", "e1", "u1", "{not-valid-json")
        assertTrue(badJsonResult is SyncResult.FatalError)
    }

    @Test
    fun `ShareClient degrades immediately when baseUrl is blank`() = runBlocking {
        val shareClient = ShareClient(okHttp, "")
        assertTrue(shareClient.generateInvite() is GenerateInviteResult.Error)
        assertTrue(shareClient.requestAccess("tok") is RequestAccessResult.Error)
        assertTrue(shareClient.pollStatus("tok") is InviteStatusResult.Error)
        assertTrue(shareClient.approve("tok", true) is ApproveResult.Error)
    }

    @Test
    fun `AppUpdateRepository selects highest beta or stable release from GitHub Releases list`() = runBlocking {
        val gitHubClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val body = """
                    [
                      {
                        "tag_name": "v99.0.0-beta.1",
                        "prerelease": true,
                        "draft": false,
                        "html_url": "https://github.com/AtomoGentile/UgoCalc-v2/releases/tag/v99.0.0-beta.1",
                        "body": "Beta 1",
                        "assets": []
                      },
                      {
                        "tag_name": "v99.0.0-beta.2",
                        "prerelease": true,
                        "draft": false,
                        "html_url": "https://github.com/AtomoGentile/UgoCalc-v2/releases/tag/v99.0.0-beta.2",
                        "body": "Beta 2 notes",
                        "assets": [
                          {
                            "name": "UgoCalc-99.0.0-beta.2.apk",
                            "size": 18874368,
                            "browser_download_url": "https://github.com/AtomoGentile/UgoCalc-v2/releases/download/v99.0.0-beta.2/UgoCalc-99.0.0-beta.2.apk"
                          }
                        ]
                      },
                      {
                        "tag_name": "v100.0.0-beta.1",
                        "prerelease": true,
                        "draft": true,
                        "html_url": "https://github.com/AtomoGentile/UgoCalc-v2/releases/tag/v100.0.0-beta.1",
                        "body": "Draft release ignored",
                        "assets": []
                      }
                    ]
                """.trimIndent()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody())
                    .build()
            }
            .build()

        val repo = AppUpdateRepository(
            gitHubReleaseClient = GitHubReleaseClient(gitHubClient, json),
        )

        val result = repo.checkForUpdate()
        assertTrue(result is AppUpdateCheckResult.UpdateAvailable)
        val status = (result as AppUpdateCheckResult.UpdateAvailable).status
        assertEquals("99.0.0-beta.2", status.latestVersion)
        assertEquals(
            "https://github.com/AtomoGentile/UgoCalc-v2/releases/download/v99.0.0-beta.2/UgoCalc-99.0.0-beta.2.apk",
            status.apkUrl,
        )
        assertEquals(18874368L, status.apkSizeBytes)
    }

    @Test
    fun `AppUpdateRepository returns Error when GitHub Releases has no published release`() = runBlocking {
        val offlineGitHub = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(404)
                    .message("Not Found")
                    .body("[]".toResponseBody())
                    .build()
            }
            .build()

        val repo = AppUpdateRepository(
            gitHubReleaseClient = GitHubReleaseClient(offlineGitHub, json),
        )

        assertTrue(repo.checkForUpdate() is AppUpdateCheckResult.Error)
    }
}
