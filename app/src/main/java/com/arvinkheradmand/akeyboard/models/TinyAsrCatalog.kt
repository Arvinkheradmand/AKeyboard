package com.arvinkheradmand.akeyboard.models

/** Runtime hashes copied from the official TinyASR checkpoints manifest. */
object TinyAsrCatalog {
    private const val BASE = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/"
    val speechPacks = listOf(
        ModelPackage("fa", "fa.tzf.gz", BASE + "fa.tzf.gz", null,
            "88dce8f9af55e337f325834222808017fe5764a35e5a8ac52375b4779808e71f", listOf("fa")),
        ModelPackage("ar", "ar.tzf.gz", BASE + "ar.tzf.gz", null,
            "ab77dcb6a17fd2b4b0d0ecf1534f6b1147ab28dbabcd6e5a4c4340bdd5eeb4e3", listOf("ar")),
        ModelPackage("en-fa", "en-fa.tzf.gz", BASE + "en-fa.tzf.gz", null,
            "026ec5da9f9eede7619f2c18e1fe2766a389dd6368f998572d2edc7cb9e36411", listOf("en", "fa"))
    )
}