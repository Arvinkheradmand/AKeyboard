package com.arvinkheradmand.akeyboard.models

/** Immutable upstream revision; hashes are runtime_sha256 values from its manifest. */
object TinyAsrCatalog {
    private const val REVISION = "444b8ff30da9237f4b0e9532bf483d158dde40cb"
    private const val BASE = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/$REVISION/models/"
    private fun pack(id: String, hash: String, vararg languages: String) =
        ModelPackage(id, "$id.tzf.gz", BASE + "$id.tzf.gz", sha256 = hash, languageCodes = languages.toList())

    val speechPacks = listOf(
        pack("am", "51a75b6df8bdc1b1d220015c5a9849499dfe63b8e1c59b7e9d4fa5777f6bb827", "am"),
        pack("ar", "ab77dcb6a17fd2b4b0d0ecf1534f6b1147ab28dbabcd6e5a4c4340bdd5eeb4e3", "ar"),
        pack("be", "550c75a2e67f7d9a8f9a294a30d174ea3d4e6823035ce7905581f034c406f744", "be"),
        pack("bg-sr-hr-bs-sl-mk", "5a0818f88129b4ca15a6e5684901329a056661d9b8b8025d69ac8bb242d9d189", "bg", "sr", "hr", "bs", "sl", "mk"),
        pack("bn", "acf676cdf33b97072f83224a5af7af105f1a4d86d7e448b6a4afc5d387cba791", "bn"),
        pack("el", "d3f8672c1908d2bcc34c92ee33b32ea89deea0c0e94559b923d5b4a7f3cc2361", "el"),
        pack("en-es-it-pt", "7f2dcfcf16abd076769291aff538afa48ae08697c1ec69b90c7b9896f28b2e20", "en", "es", "it", "pt"),
        pack("en-fa", "026ec5da9f9eede7619f2c18e1fe2766a389dd6368f998572d2edc7cb9e36411", "en", "fa"),
        pack("en-km", "3c967ecf85208ef859f8610084df306b844f01a82f072aeda1413f960774d590", "en", "km"),
        pack("en-ru-uk", "5215d4e6c90b9c119f1267862d83833ba5b6ea9c28c5df4ebefe4265e26f2f53", "en", "ru", "uk"),
        ModelPackage(
            "fa", "fa.tzf.gz", BASE + "fa.tzf.gz",
            sha256 = "88dce8f9af55e337f325834222808017fe5764a35e5a8ac52375b4779808e71f",
            languageCodes = listOf("fa"),
            archiveSha256 = "804bfa0ab44fe20370e049957de5647caadd59f809b8d6e3e07b1ac96b6d5590"
        ),
        pack("fr-de", "bad824503ae2250abab9004e36e863746e540209e01200a2294314e185a6b226", "fr", "de"),
        pack("gu-bn-pa-si-or-as", "5199fb8981ed019731d7baa1b078043607814b9c10ee76f0ef741a4583d9c83d", "gu", "bn", "pa", "si", "or", "as"),
        pack("he", "dcda824d137c690816796803af6dfccaab82beb3a1d9387e446803b12aa2d365", "he"),
        pack("hi-mr-ur", "e3e961db0dfb0fc7508b70015280a1e7aae97d5a458840ca08b7d475e59a94ed", "hi", "mr", "ur"),
        pack("hu-fi-et", "1a9748a89206e1dd0d34111d36e9c26e6ce81118da9258287601adcaaebca353", "hu", "fi", "et"),
        pack("id-ms", "5f4dc3a9a59b4ffbac3dfcef3cbd487c1859cb3967f38c1400e7a85230ae7eac", "id", "ms"),
        pack("ja", "a45ae9ceefd835f445129186d305162ee40a2c7603b2c8bd762e4a51cbb303d7", "ja"),
        pack("ka-hy", "28977ea8f4dae34968e1bc8f717dc8c34773fdbad97e5991c4fa369e22e5d73b", "ka", "hy"),
        pack("kk-ky", "9af0bc3bb49824d7c5e02a9f81118b19d5d8984af75479a8ab18e8e0ccc7bd12", "kk", "ky"),
        pack("ko", "90628502ceb88b0d06f7d47a0d01f2a2c5be7ff5df940050c8a58837396a24f0", "ko"),
        pack("ku", "142e1985f19571e75761fecd7d40d27d67f6c21090e4245cdebbb28205b08ae8", "ku"),
        pack("lt-lv", "908d833e27a77289c20ff114b9567e45836d33eb7b79af037df649906b7d6991", "lt", "lv"),
        pack("mn", "4ad0c074a4996f2e7de27a96504b5967fb53dc218b1c701c7c7b34d87f50f295", "mn"),
        pack("my", "d0deec7b8c745e5f66424c3b98e745d300b0c5f881372a040216dfcbdffda7ce", "my"),
        pack("nl-sv-no-da-is-af", "f3953e13b986071c11fc333ae6d9ca973fc0a67e9364fb5203e4ac7082e8d234", "nl", "sv", "no", "da", "is", "af"),
        pack("pl-cs-sk", "66ecf9a7b787e9dc77e8b1eb56357e38f309101ea8c531825b34961f8da891fd", "pl", "cs", "sk"),
        pack("ro-sq", "3ded1e7a2330cf38ebabbf1521d90f91ab6f3c32fbf01be009910fc190546d91", "ro", "sq"),
        pack("ta-te-kn-ml", "650a602c38c3472f0edc7aed79419fa059dc1b8887dc2e49e2333503add04853", "ta", "te", "kn", "ml"),
        pack("tg", "362f72d70df36b7c7dfeb78b440165d2c3035468dcb39eed0997aa371ebe2f69", "tg"),
        pack("th-lo", "0293cfe94a3a344c308365e348570427d6436f7bcc737da961d69eedc4c2b7d8", "th", "lo"),
        pack("tk", "17c8a03f92f6a80f3d20536fea81b685b8fe801f7b2226c767cf0f27fb27c967", "tk"),
        pack("tr-az", "8c24de3262e4615cb0734a32be7ebf9e48eaddf60d9a9bfd4f95d16bb0691a78", "tr", "az"),
        pack("tt-ba", "3417ec872ce7cd9fff0935534a01d788d05b66d5c3e1b6c84f2b46d020442052", "tt", "ba"),
        pack("uz", "28593eb4d94907077162a508c3953913e25ee1ae7e1c49888812e86e4a955546", "uz"),
        pack("vi", "57435cb0ccc03aabd571b15fe550dcb5474f7abc75d4e7f541aaa7d5cf6d25fe", "vi"),
        pack("yue", "8e7cce5aed5c546930259bb7f0eb5073b72194c2a403775b5b30e00c32fec29e", "yue"),
        pack("zh", "533cd1ccf30fc6f4e0308dfa81f80f0323bacc51a927c1850a24e7a8e176bb59", "zh")
    )

    val sharedAssets = listOf(
        ModelPackage(
            "tinylid", "tinylid.bin.gz", BASE + "tinylid.bin.gz",
            sha256 = "40237963d6012b31ac8a62a3efe887f0a1a1a07ed6dd99bf0b3e48b739029876",
            languageCodes = listOf("auto"), shared = true,
            archiveSha256 = "362d3cff1dbf87d63378a96d8e4b3d956655c2c3f718951c86b5b5bfef679f24"
        ),
        ModelPackage("vad", "silero_vad.onnx.gz", BASE + "silero_vad.onnx.gz", sha256 = null, languageCodes = listOf("shared"), shared = true)
    )

    fun packForLanguage(code: String): ModelPackage? =
        speechPacks.firstOrNull { it.id == code }
            ?: speechPacks.firstOrNull { code in it.languageCodes }
}