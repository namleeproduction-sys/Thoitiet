package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import com.example.data.api.WeatherNetworkClient
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
internal data class GitHubAssetDto(
    val name: String? = null,
    @Json(name = "browser_download_url") val browserDownloadUrl: String? = null
)

@JsonClass(generateAdapter = true)
internal data class GitHubLatestReleaseDto(
    @Json(name = "tag_name") val tagName: String? = null,
    val name: String? = null,
    val body: String? = null,
    @Json(name = "html_url") val htmlUrl: String? = null,
    @Json(name = "published_at") val publishedAt: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto>? = null
)

@JsonClass(generateAdapter = true)
internal data class CustomReleaseManifestDto(
    val versionCode: Int? = null,
    val versionName: String? = null,
    val title: String? = null,
    val changelog: String? = null,
    val updateUrl: String? = null,
    val publishedAt: String? = null
)

sealed interface RemoteCheckResult {
    data class UpdateFound(val release: RemoteReleaseInfo) : RemoteCheckResult
    data class AlreadyUpToDate(val currentVersionLabel: String, val sourceLabel: String) : RemoteCheckResult
    data class Failure(val message: String) : RemoteCheckResult
}

private sealed interface HttpFetchResult {
    data class Success(val body: String) : HttpFetchResult
    data class HttpError(val code: Int, val message: String) : HttpFetchResult
    data class NetworkError(val message: String) : HttpFetchResult
}

object RemoteReleaseChecker {
    private const val MAX_RESPONSE_BYTES = 262_144L // 256 KB safety cap
    private val versionCodeHintRegex = Regex(
        pattern = "(?:versionCode|build)\\s*[:=#+]\\s*(\\d+)",
        option = RegexOption.IGNORE_CASE
    )
    private val plusBuildRegex = Regex("\\+(\\d+)$")

    private val moshi = WeatherNetworkClient.moshi
    private val githubReleaseAdapter = moshi.adapter(GitHubLatestReleaseDto::class.java)
    private val githubReleaseListType = Types.newParameterizedType(List::class.java, GitHubLatestReleaseDto::class.java)
    private val githubReleaseListAdapter = moshi.adapter<List<GitHubLatestReleaseDto>>(githubReleaseListType)
    private val customManifestAdapter = moshi.adapter(CustomReleaseManifestDto::class.java)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(false)
            .addNetworkInterceptor { chain ->
                val url = chain.request().url.toString()
                if (UpdateUrlValidator.validatePublicHttpsUrl(url) == null) {
                    throw IOException("Blocked non-HTTPS or disallowed host during update check")
                }
                chain.proceed(chain.request())
            }
            .build()
    }

    suspend fun checkGitHubRelease(rawRepo: String): RemoteCheckResult = withContext(Dispatchers.IO) {
        val repo = UpdateUrlValidator.normalizeGitHubRepo(rawRepo)
            ?: return@withContext RemoteCheckResult.Failure(
                "Tên kho GitHub không hợp lệ. Vui lòng nhập theo dạng ten-tai-khoan/ten-du-an."
            )

        val headers = mapOf(
            "Accept" to "application/vnd.github+json",
            "X-GitHub-Api-Version" to "2022-11-28",
            "Cache-Control" to "no-cache",
            "User-Agent" to "ThoiTiet-Android/${BuildConfig.VERSION_NAME}"
        )

        val latestUrl = "https://api.github.com/repos/$repo/releases/latest"
        val resolvedDto: GitHubLatestReleaseDto = when (val latestRes = fetchBoundedJsonRaw(latestUrl, headers)) {
            is HttpFetchResult.Success -> {
                runCatching { githubReleaseAdapter.fromJson(latestRes.body) }.getOrNull()
                    ?: return@withContext RemoteCheckResult.Failure("Dữ liệu bản phát hành từ GitHub không đúng định dạng.")
            }

            is HttpFetchResult.HttpError -> {
                if (latestRes.code != 404) {
                    return@withContext RemoteCheckResult.Failure(latestRes.message)
                }
                // /releases/latest returns 404 for prereleases, non-latest releases, empty releases, or private repos.
                // Fallback to /releases list to pick up prereleases/manual releases and diagnose Private vs Empty cleanly.
                val listUrl = "https://api.github.com/repos/$repo/releases?per_page=10"
                when (val listRes = fetchBoundedJsonRaw(listUrl, headers)) {
                    is HttpFetchResult.Success -> {
                        val releases = runCatching { githubReleaseListAdapter.fromJson(listRes.body) }.getOrNull().orEmpty()
                        val candidate = releases.firstOrNull { !it.draft && !it.tagName.isNullOrBlank() }
                        candidate ?: return@withContext RemoteCheckResult.Failure(
                            "Đã kết nối kho GitHub ($repo), nhưng chưa có bản Release nào. Hãy vào mục Actions trên GitHub xem tiến trình tự build APK hoặc đẩy mã nguồn lên nhánh main."
                        )
                    }

                    is HttpFetchResult.HttpError -> {
                        return@withContext if (listRes.code == 404) {
                            RemoteCheckResult.Failure(
                                "Không truy cập được kho GitHub ($repo). Hãy kiểm tra đúng tên kho và chuyển kho từ Riêng tư (Private) sang Công khai (Public) trong Settings trên GitHub."
                            )
                        } else {
                            RemoteCheckResult.Failure(listRes.message)
                        }
                    }

                    is HttpFetchResult.NetworkError -> {
                        return@withContext RemoteCheckResult.Failure(listRes.message)
                    }
                }
            }

            is HttpFetchResult.NetworkError -> {
                return@withContext RemoteCheckResult.Failure(latestRes.message)
            }
        }

        if (resolvedDto.draft) {
            return@withContext RemoteCheckResult.AlreadyUpToDate(
                currentVersionLabel = BuildConfig.VERSION_NAME,
                sourceLabel = "GitHub ($repo)"
            )
        }

        val tagName = resolvedDto.tagName?.trim().orEmpty()
        if (tagName.isBlank()) {
            return@withContext RemoteCheckResult.Failure("Bản phát hành trên GitHub chưa có thẻ phiên bản (tag_name).")
        }

        val cleanVersionName = tagName.removePrefix("v").removePrefix("V").substringBefore('+')
        val inferredCode = plusBuildRegex.find(tagName)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: resolvedDto.body?.let { versionCodeHintRegex.find(it)?.groupValues?.getOrNull(1)?.toIntOrNull() }

        // Prefer verified direct GitHub .apk release asset for 1-tap download, falling back to release page
        val apkAssetUrl = resolvedDto.assets
            ?.firstOrNull { it.name?.endsWith(".apk", ignoreCase = true) == true }
            ?.browserDownloadUrl
            ?.let { UpdateUrlValidator.validateGitHubReleaseUrl(it) }
        val htmlPageUrl = resolvedDto.htmlUrl?.let { UpdateUrlValidator.validateGitHubReleaseUrl(it) }
        val safeTargetUrl = apkAssetUrl ?: htmlPageUrl
            ?: return@withContext RemoteCheckResult.Failure("Liên kết phát hành không thuộc máy chủ HTTPS hợp lệ của GitHub.")

        val isNewer = AppVersionComparator.isRemoteNewer(
            currentVersionCode = BuildConfig.VERSION_CODE,
            currentVersionName = BuildConfig.VERSION_NAME,
            remoteVersionCode = inferredCode,
            remoteVersionName = cleanVersionName
        )

        if (!isNewer) {
            return@withContext RemoteCheckResult.AlreadyUpToDate(
                currentVersionLabel = BuildConfig.VERSION_NAME,
                sourceLabel = "GitHub ($repo)"
            )
        }

        val release = RemoteReleaseInfo(
            versionName = cleanVersionName.ifBlank { tagName },
            versionCode = inferredCode,
            releaseTitle = resolvedDto.name?.trim().takeUnless { it.isNullOrBlank() } ?: "Phiên bản $cleanVersionName",
            changelog = resolvedDto.body?.trim().takeUnless { it.isNullOrBlank() }
                ?.take(800)
                ?: "Cải thiện hiệu năng, độ ổn định và giao diện thời tiết.",
            releasePageUrl = safeTargetUrl,
            publishedAtLabel = formatIsoDateShort(resolvedDto.publishedAt),
            sourceLabel = "GitHub Releases ($repo)"
        )
        RemoteCheckResult.UpdateFound(release)
    }

    suspend fun checkCustomManifest(rawUrl: String): RemoteCheckResult = withContext(Dispatchers.IO) {
        val safeManifestUrl = UpdateUrlValidator.validatePublicHttpsUrl(rawUrl)
            ?: return@withContext RemoteCheckResult.Failure(
                "Liên kết JSON phải bắt đầu bằng https:// và dùng tên miền công khai hợp lệ."
            )

        val headers = mapOf(
            "Accept" to "application/json",
            "Cache-Control" to "no-cache",
            "User-Agent" to "ThoiTiet-Android/${BuildConfig.VERSION_NAME}"
        )
        val bodyText = when (val res = fetchBoundedJsonRaw(safeManifestUrl, headers)) {
            is HttpFetchResult.Success -> res.body
            is HttpFetchResult.HttpError -> return@withContext RemoteCheckResult.Failure(res.message)
            is HttpFetchResult.NetworkError -> return@withContext RemoteCheckResult.Failure(res.message)
        }

        val dto = runCatching { customManifestAdapter.fromJson(bodyText) }.getOrNull()
            ?: return@withContext RemoteCheckResult.Failure("Tệp JSON cập nhật không đúng cấu trúc.")

        val remoteName = dto.versionName?.trim().orEmpty()
        val remoteCode = dto.versionCode
        if (remoteName.isBlank() && (remoteCode == null || remoteCode <= 0)) {
            return@withContext RemoteCheckResult.Failure("Tệp JSON thiếu thông tin versionName hoặc versionCode.")
        }

        val safeUpdateUrl = dto.updateUrl?.let { UpdateUrlValidator.validatePublicHttpsUrl(it) }
            ?: return@withContext RemoteCheckResult.Failure("Trường updateUrl trong JSON phải là đường dẫn https:// hợp lệ.")

        val isNewer = AppVersionComparator.isRemoteNewer(
            currentVersionCode = BuildConfig.VERSION_CODE,
            currentVersionName = BuildConfig.VERSION_NAME,
            remoteVersionCode = remoteCode,
            remoteVersionName = remoteName
        )

        if (!isNewer) {
            return@withContext RemoteCheckResult.AlreadyUpToDate(
                currentVersionLabel = BuildConfig.VERSION_NAME,
                sourceLabel = "Kênh JSON HTTPS"
            )
        }

        val displayName = remoteName.ifBlank { "Build ${remoteCode ?: ""}".trim() }
        val release = RemoteReleaseInfo(
            versionName = displayName,
            versionCode = remoteCode,
            releaseTitle = dto.title?.trim().takeUnless { it.isNullOrBlank() } ?: "Phiên bản $displayName",
            changelog = dto.changelog?.trim().takeUnless { it.isNullOrBlank() }
                ?.take(800)
                ?: "Bản cập nhật mới đã sẵn sàng để tải trực tiếp trên điện thoại.",
            releasePageUrl = safeUpdateUrl,
            publishedAtLabel = formatIsoDateShort(dto.publishedAt),
            sourceLabel = "Kênh HTTPS riêng"
        )
        RemoteCheckResult.UpdateFound(release)
    }

    fun openVerifiedReleaseLink(context: Context, rawUrl: String): Result<Unit> {
        val safeUrl = UpdateUrlValidator.validatePublicHttpsUrl(rawUrl)
            ?: return Result.failure(IllegalArgumentException("Liên kết cập nhật không phải HTTPS hợp lệ."))
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    private fun fetchBoundedJsonRaw(url: String, headers: Map<String, String>): HttpFetchResult {
        return try {
            val builder = Request.Builder().url(url).get()
            headers.forEach { (k, v) -> builder.header(k, v) }
            httpClient.newCall(builder.build()).execute().use { response ->
                when (response.code) {
                    in 200..299 -> {
                        val source = response.body?.source()
                            ?: return HttpFetchResult.NetworkError("Phản hồi rỗng từ máy chủ cập nhật.")
                        source.request(MAX_RESPONSE_BYTES + 1)
                        val buffer = source.buffer
                        if (buffer.size > MAX_RESPONSE_BYTES) {
                            return HttpFetchResult.NetworkError("Dữ liệu phản hồi vượt quá giới hạn an toàn.")
                        }
                        HttpFetchResult.Success(buffer.clone().readUtf8())
                    }
                    404 -> HttpFetchResult.HttpError(
                        404,
                        "Chưa có bản phát hành (Release) nào được công bố tại địa chỉ này."
                    )
                    403, 429 -> HttpFetchResult.HttpError(
                        response.code,
                        "GitHub đang giới hạn tần suất truy vấn (HTTP ${response.code}), vui lòng thử lại sau ít phút."
                    )
                    else -> HttpFetchResult.HttpError(
                        response.code,
                        "Máy chủ cập nhật trả về mã lỗi HTTP ${response.code}."
                    )
                }
            }
        } catch (e: IOException) {
            HttpFetchResult.NetworkError(
                "Không thể kết nối tới máy chủ cập nhật. Hãy kiểm tra Wi-Fi/4G trên điện thoại."
            )
        } catch (e: Exception) {
            HttpFetchResult.NetworkError(
                e.localizedMessage ?: "Lỗi kết nối khi kiểm tra bản cập nhật."
            )
        }
    }

    private fun formatIsoDateShort(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val datePart = raw.trim().take(10)
        val parts = datePart.split("-")
        return if (parts.size == 3 && parts[0].length == 4) {
            "${parts[2]}/${parts[1]}/${parts[0]}"
        } else {
            datePart
        }
    }
}
