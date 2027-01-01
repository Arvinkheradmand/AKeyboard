package com.arvinkheradmand.akeyboard.models

import java.net.URL

data class ModelPackage(
    val id: String,
    val fileName: String,
    val downloadUrl: String,
    val expectedSizeBytes: Long? = null,
    /** SHA-256 of the decompressed runtime file. Null means verify compressed bytes against a SHA-256 ETag. */
    val sha256: String?,
    val languageCodes: List<String>,
    val shared: Boolean = false,
    /** SHA-256 of the downloaded .gz archive, when published by the upstream manifest. */
    val archiveSha256: String? = null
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
        require(archiveSha256 == null || archiveSha256.matches(Regex("[a-fA-F0-9]{64}")))
        require(languageCodes.isNotEmpty())
    }

    val installedFileName: String get() = fileName.removeSuffix(".gz")
}
