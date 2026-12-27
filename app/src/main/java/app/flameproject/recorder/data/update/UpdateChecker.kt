package app.flameproject.recorder.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Latest published GitHub release. */
data class Release(val tagName: String, val htmlUrl: String)

/** GitHub Releases update probe for the Recorder repository. */
object UpdateChecker {

    private const val RELEASES_LATEST_URL =
        "https://api.github.com/repos/FlameSoftwareProject/Flame-Recorder-App/releases/latest"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    /**
     * Fetch the newest published release.
     * @return null when the repository has no release yet.
     * @throws java.io.IOException on network or HTTP failure.
     */
    suspend fun fetchLatestRelease(): Release? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(RELEASES_LATEST_URL)
            .header("Accept", "application/vnd.github+json")
            .build()
        client.newCall(request).execute().use { response ->
            when {
                response.code == 404 -> null
                !response.isSuccessful -> throw IOException("HTTP ${response.code}")
                else -> {
                    val payload = json.decodeFromString<GitHubRelease>(response.body?.string().orEmpty())
                    Release(payload.tagName, payload.htmlUrl)
                }
            }
        }
    }

    /** @return true when latestTag denotes a version newer than current. */
    fun isNewer(latestTag: String, current: String): Boolean {
        val latest = latestTag.trim().trimStart('v', 'V')
        val left = latest.split('.').map { it.toIntOrNull() }
        val right = current.split('.').map { it.toIntOrNull() }
        if (left.any { it == null } || right.any { it == null }) return latest != current
        for (i in 0 until maxOf(left.size, right.size)) {
            val a = left.getOrElse(i) { 0 }!!
            val b = right.getOrElse(i) { 0 }!!
            if (a != b) return a > b
        }
        return false
    }
}

@Serializable
private data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    @SerialName("html_url") val htmlUrl: String,
)
