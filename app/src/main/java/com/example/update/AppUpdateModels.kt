package com.example.update

import com.squareup.moshi.JsonClass
import java.net.URI

enum class AppUpdateChannel(val labelVi: String, val descriptionVi: String) {
    AUTO(
        labelVi = "Tự động (Google Play + OTA)",
        descriptionVi = "Ưu tiên cập nhật trực tiếp qua Google Play; nếu cài bản thử nghiệm bên ngoài sẽ tự động kiểm tra kênh GitHub/HTTPS."
    ),
    GOOGLE_PLAY(
        labelVi = "Google Play (Cập nhật trong app)",
        descriptionVi = "Tự động tải và cài bản mới ngay trong ứng dụng qua Google Play Internal Testing hoặc Play Store."
    ),
    GITHUB_RELEASES(
        labelVi = "GitHub Releases (Không cần PC)",
        descriptionVi = "Tự động kiểm tra bản phát hành mới nhất từ kho GitHub của bạn và mở trang tải ngay trên điện thoại."
    ),
    CUSTOM_MANIFEST(
        labelVi = "Liên kết JSON HTTPS riêng",
        descriptionVi = "Kiểm tra tệp JSON phiên bản trên máy chủ HTTPS riêng của bạn."
    )
}

@JsonClass(generateAdapter = true)
data class AppUpdateSettings(
    val autoCheckOnLaunch: Boolean = true,
    val channel: AppUpdateChannel = AppUpdateChannel.AUTO,
    val githubRepo: String = "",
    val customManifestUrl: String = "",
    val lastCheckedAtMillis: Long = 0L,
    val skippedVersionTag: String = "",
    val lastNotifiedVersionTag: String = ""
) {
    val hasRemoteOtaSource: Boolean
        get() = when (channel) {
            AppUpdateChannel.AUTO -> githubRepo.isNotBlank() || customManifestUrl.isNotBlank()
            AppUpdateChannel.GITHUB_RELEASES -> githubRepo.isNotBlank()
            AppUpdateChannel.CUSTOM_MANIFEST -> customManifestUrl.isNotBlank()
            AppUpdateChannel.GOOGLE_PLAY -> false
        }
}

data class RemoteReleaseInfo(
    val versionName: String,
    val versionCode: Int?,
    val releaseTitle: String,
    val changelog: String,
    val releasePageUrl: String,
    val publishedAtLabel: String,
    val sourceLabel: String
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class UpToDate(val message: String) : AppUpdateUiState
    data class PlayUpdateAvailable(
        val availableVersionCode: Int,
        val isImmediateRecommended: Boolean
    ) : AppUpdateUiState
    data class PlayDownloading(val progressFraction: Float) : AppUpdateUiState
    data object PlayDownloadedReadyToInstall : AppUpdateUiState
    data class WebReleaseAvailable(val release: RemoteReleaseInfo) : AppUpdateUiState
    data class NeedsChannelSetup(val message: String) : AppUpdateUiState
    data class Error(val message: String) : AppUpdateUiState
}

object UpdateUrlValidator {
    private val githubRepoRegex = Regex("^[A-Za-z0-9_.-]{1,100}/[A-Za-z0-9_.-]{1,100}$")
    private val ipv4LiteralRegex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
    private val trustedGitHubHosts = setOf(
        "github.com",
        "www.github.com",
        "api.github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com",
        "releases.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    fun normalizeGitHubRepo(raw: String): String? {
        val cleaned = raw.trim()
            .removePrefix("https://api.github.com/repos/")
            .removePrefix("http://api.github.com/repos/")
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("https://www.github.com/")
            .removePrefix("http://www.github.com/")
            .removePrefix("github.com/")
            .removePrefix("www.github.com/")
            .substringBefore('?')
            .substringBefore('#')
            .trim('/')
        if (cleaned.isBlank()) return null
        val segments = cleaned.split("/").filter { it.isNotBlank() }
        if (segments.size < 2) return null
        val owner = segments[0]
        val repo = segments[1].removeSuffix(".git")
        val normalized = "$owner/$repo"
        if (!githubRepoRegex.matches(normalized)) return null
        if (owner == "." || owner == ".." || repo == "." || repo == "..") return null
        return normalized
    }

    fun validatePublicHttpsUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed.length > 2048) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (uri.userInfo != null) return null
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return null
        if (host.isBlank() || !host.contains('.')) return null
        if (isDisallowedHost(host)) return null
        return uri.toASCIIString()
    }

    fun validateGitHubReleaseUrl(raw: String): String? {
        val safeUrl = validatePublicHttpsUrl(raw) ?: return null
        val host = runCatching { URI(safeUrl).host?.lowercase()?.trimEnd('.') }.getOrNull() ?: return null
        return if (host in trustedGitHubHosts) safeUrl else null
    }

    private fun isDisallowedHost(host: String): Boolean {
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local") || host.endsWith(".internal")) {
            return true
        }
        // Reject raw IP literals (IPv4 or IPv6) to prevent SSRF to loopback/private/link-local addresses
        if (host.contains(':') || host.startsWith('[') || ipv4LiteralRegex.matches(host)) {
            return true
        }
        return false
    }
}

object AppVersionComparator {
    private val semverSegmentRegex = Regex("\\d+")

    fun isRemoteNewer(
        currentVersionCode: Int,
        currentVersionName: String,
        remoteVersionCode: Int?,
        remoteVersionName: String
    ): Boolean {
        if (remoteVersionCode != null && remoteVersionCode > 0) {
            if (remoteVersionCode > currentVersionCode) return true
            if (remoteVersionCode < currentVersionCode) return false
        }
        return compareVersionNames(remoteVersionName, currentVersionName) > 0
    }

    fun compareVersionNames(remoteRaw: String, currentRaw: String): Int {
        val remoteParts = extractNumericSegments(remoteRaw)
        val currentParts = extractNumericSegments(currentRaw)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return 0
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    private fun extractNumericSegments(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
        return semverSegmentRegex.findAll(cleaned)
            .take(4)
            .mapNotNull { it.value.toIntOrNull() }
            .toList()
    }
}
