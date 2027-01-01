package com.arvinkheradmand.akeyboard.models

import java.net.URL

data class ModelPackage(
    val id: String,
    val fileName: String,
    val downloadUrl: String,
    val expectedSizeBytes: Long? = null,
    /** SHA-256 of the downloadable .gz artifact. Null means use the host's SHA-256 ETag. */
    val sha256: String?,
    /** SHA-256 of the extracted runtime file, used when the host ETag is not a content hash. */
    val runtimeSha256: String? = null,
    val languageCodes: List<String>,
    val shared: Boolean = false
) {
    init {
        require(id.matches(Regex("[a-zA-Z0-9_-]{1,80}"))) { "Invalid model identifier" }
        require(fileName.matches(Regex("[a-zA-Z0-9._-]{1,160}\\.gz"))) { "Invalid model filename" }
        val url = URL(downloadUrl)
        require(url.protocol == "https" && url.host.equals("huggingface.co", true)) {
            "Model downloads must originate from the official HTTPS model host"
        }
        require(!url.path.contains("..")) { "Invalid model path" }
        require(expectedSizeBytes == null || expectedSizeBytes > 0)
        require(sha256 == null || sha256.matches(Regex("[a-fA-F0-9]{64}")))
        require(runtimeSha256 == null || runtimeSha256.matches(Regex("[a-fA-F0-9]{64}")))
        require(languageCodes.isNotEmpty())
    }

    val installedFileName: String get() = fileName.removeSuffix(".gz")
}
