package com.arvinkheradmand.akeyboard.models

data class ModelPackage(
    val id: String,
    val fileName: String,
    val downloadUrl: String,
    val expectedSizeBytes: Long?,
    val sha256: String,
    val languageCodes: List<String>
) {
    init {
        require(id.isNotBlank())
        require(fileName.endsWith(".gz"))
        require(downloadUrl.startsWith("https://"))
        require(expectedSizeBytes == null || expectedSizeBytes > 0)
        require(sha256.matches(Regex("[a-fA-F0-9]{64}")))
        require(languageCodes.isNotEmpty())
    }
    val installedFileName: String get() = fileName.removeSuffix(".gz")
}