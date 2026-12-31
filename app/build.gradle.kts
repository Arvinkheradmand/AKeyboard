plugins {
    id("com.android.application")
}

android {
    namespace = "com.arvinkheradmand.akeyboard"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.arvinkheradmand.akeyboard"
        minSdk = 21
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "android.test.InstrumentationTestRunner"
    }
    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging { jniLibs { useLegacyPackaging = true } }
}

kotlin {
    compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17 }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

// Pinned assets are bundled locally. The IME never downloads data while typing.
val importKeyboardLayouts by tasks.registering(Exec::class) {
    val importer = rootProject.file("scripts/import_keyboard_layouts.py")
    val output = file("src/main/assets/keyboard_layouts.json")
    inputs.file(importer)
    outputs.file(output)
    commandLine("python3", importer.absolutePath)
    workingDir(rootProject.projectDir)
}

val downloadVazirmatnFonts by tasks.registering {
    val fontNames = listOf("Vazirmatn-Regular.ttf", "Vazirmatn-Medium.ttf", "Vazirmatn-Bold.ttf")
    val licenseFile = file("src/main/assets/fonts/Vazirmatn-OFL.txt")
    val fontOutputs = fontNames.map { file("src/main/assets/fonts/$it") }
    outputs.files(fontOutputs + licenseFile)
    outputs.upToDateWhen {
        fontOutputs.all { it.isFile && it.length() > 1024L } &&
            licenseFile.isFile && licenseFile.length() > 1000L
    }

    doLast {
        val revision = "082fd58575a641950b7e466a45cca5922e9e1e6a"
        val base = "https://raw.githubusercontent.com/rastikerdar/vazirmatn/$revision/"
        val fontDirectory = file("src/main/assets/fonts")
        fontDirectory.mkdirs()

        fun validFont(file: File): Boolean {
            if (!file.isFile || file.length() < 1024L) return false
            val header = file.inputStream().use { it.readNBytes(4) }
            return header.contentEquals(byteArrayOf(0, 1, 0, 0)) ||
                header.toString(Charsets.US_ASCII) == "OTTO" ||
                header.toString(Charsets.US_ASCII) == "true"
        }

        fun download(url: String, destination: File, font: Boolean) {
            if ((font && validFont(destination)) ||
                (!font && destination.isFile && destination.length() > 1000L)) return

            val temporary = File(destination.parentFile, destination.name + ".part")
            var failure: Exception? = null
            repeat(4) { attempt ->
                try {
                    val connection = java.net.URL(url).openConnection().apply {
                        connectTimeout = 15_000
                        readTimeout = 45_000
                        setRequestProperty("User-Agent", "AKeyboard-asset-provisioner/1.0")
                    }
                    connection.getInputStream().use { input ->
                        temporary.outputStream().buffered().use { output -> input.copyTo(output) }
                    }
                    require(if (font) validFont(temporary) else temporary.length() > 1000L) {
                        "Downloaded asset failed validation: " + destination.name
                    }
                    if (destination.exists() && !destination.delete()) {
                        throw java.io.IOException("Cannot replace " + destination.absolutePath)
                    }
                    if (!temporary.renameTo(destination)) {
                        throw java.io.IOException("Cannot install " + destination.absolutePath)
                    }
                    return
                } catch (error: Exception) {
                    failure = error
                    temporary.delete()
                    if (attempt < 3) Thread.sleep(1000L * (attempt + 1))
                }
            }
            throw GradleException("Unable to provision pinned font asset " + destination.name, failure)
        }

        fontNames.forEach { name ->
            download(base + "fonts/ttf/" + name, file("src/main/assets/fonts/" + name), true)
        }
        download(base + "OFL.txt", licenseFile, false)
    }
}

val downloadScriptFonts by tasks.registering {
    // Google Fonts source is pinned to an immutable commit. These are variable
    // TrueType fonts, retained as TTF files so Android API 21 can load them.
    val revision = "d50d12f162efc7bde4ce60f64b03949c56c9f317"
    val definitions = mapOf(
        "NotoSansArabic.ttf" to "ofl/notosansarabic/NotoSansArabic[wdth,wght].ttf",
        "NotoNastaliqUrdu.ttf" to "ofl/notonastaliqurdu/NotoNastaliqUrdu[wght].ttf",
        "NotoSansDevanagari.ttf" to "ofl/notosansdevanagari/NotoSansDevanagari[wdth,wght].ttf",
        "NotoSansBengali.ttf" to "ofl/notosansbengali/NotoSansBengali[wdth,wght].ttf",
        "NotoSansThai.ttf" to "ofl/notosansthai/NotoSansThai[wdth,wght].ttf",
        "NotoSansTamil.ttf" to "ofl/notosanstamil/NotoSansTamil[wdth,wght].ttf",
        "NotoSansKR.ttf" to "ofl/notosanskr/NotoSansKR[wght].ttf",
        "NotoSansJP.ttf" to "ofl/notosansjp/NotoSansJP[wght].ttf",
        "NotoSansSC.ttf" to "ofl/notosanssc/NotoSansSC[wght].ttf",
        "NotoSansTC.ttf" to "ofl/notosanstc/NotoSansTC[wght].ttf",
        "NotoSansHebrew.ttf" to "ofl/notosanshebrew/NotoSansHebrew[wdth,wght].ttf",
        "NotoSansArmenian.ttf" to "ofl/notosansarmenian/NotoSansArmenian[wdth,wght].ttf",
        "NotoSansGeorgian.ttf" to "ofl/notosansgeorgian/NotoSansGeorgian[wdth,wght].ttf"
    )
    val fontDirectory = file("src/main/assets/fonts")
    val fontOutputs = definitions.keys.map { file("src/main/assets/fonts/$it") }
    val licenseFile = file("src/main/assets/fonts/Noto-Fonts-OFL.txt")
    outputs.files(fontOutputs + licenseFile)
    outputs.upToDateWhen {
        fontOutputs.all { it.isFile && it.length() > 1024L } &&
            licenseFile.isFile && licenseFile.length() > 1000L
    }

    doLast {
        fontDirectory.mkdirs()
        fun validFont(target: File): Boolean {
            if (!target.isFile || target.length() < 1024L) return false
            val header = target.inputStream().use { it.readNBytes(4) }
            return header.contentEquals(byteArrayOf(0, 1, 0, 0)) ||
                header.toString(Charsets.US_ASCII) == "OTTO" ||
                header.toString(Charsets.US_ASCII) == "true"
        }
        fun fetch(url: String, target: File, isFont: Boolean) {
            if ((isFont && validFont(target)) ||
                (!isFont && target.isFile && target.length() > 1000L)) return
            val temporary = File(target.parentFile, target.name + ".part")
            var failure: Exception? = null
            repeat(4) { attempt ->
                try {
                    val connection = java.net.URL(url).openConnection().apply {
                        connectTimeout = 20_000
                        readTimeout = 90_000
                        setRequestProperty("User-Agent", "AKeyboard-font-provisioner/1.0")
                    }
                    connection.getInputStream().use { input ->
                        temporary.outputStream().buffered().use { output -> input.copyTo(output) }
                    }
                    require(if (isFont) validFont(temporary) else temporary.length() > 1000L) {
                        "Invalid downloaded font asset: " + target.name
                    }
                    if (target.exists() && !target.delete()) {
                        throw java.io.IOException("Cannot replace " + target.absolutePath)
                    }
                    if (!temporary.renameTo(target)) {
                        throw java.io.IOException("Cannot install " + target.absolutePath)
                    }
                    return
                } catch (error: Exception) {
                    failure = error
                    temporary.delete()
                    if (attempt < 3) Thread.sleep(1500L * (attempt + 1))
                }
            }
            throw GradleException("Unable to provision pinned Noto font " + target.name, failure)
        }

        definitions.forEach { (name, path) ->
            fetch("https://raw.githubusercontent.com/google/fonts/$revision/$path", file("src/main/assets/fonts/$name"), true)
        }
        fetch("https://raw.githubusercontent.com/google/fonts/$revision/ofl/notosansarabic/OFL.txt", licenseFile, false)
    }
}

tasks.named("preBuild").configure {
    dependsOn(importKeyboardLayouts, downloadVazirmatnFonts, downloadScriptFonts)
}

val downloadEmojiAnnotations by tasks.registering {
    // Unicode CLDR 48.2.0, immutable release tag. The annotation data contains
    // localized names and keywords for the standard emoji repertoire.
    val revision = "bb334e8d6250c9363e957e131bf7e6d08ec72f91"
    val languages = listOf("en", "fa", "ar")
    val outputDirectory = file("src/main/assets/emoji")
    val outputsList = languages.map { file("src/main/assets/emoji/annotations-$it.json") }
    val licenseFile = file("src/main/assets/emoji/CLDR-LICENSE.txt")
    outputs.files(outputsList + licenseFile)
    outputs.upToDateWhen { outputsList.all { it.isFile && it.length() > 10_000L } && licenseFile.isFile }

    doLast {
        outputDirectory.mkdirs()
        fun download(url: String, target: File, minimumBytes: Long) {
            if (target.isFile && target.length() >= minimumBytes) return
            val temporary = File(target.parentFile, target.name + ".part")
            var failure: Exception? = null
            repeat(4) { attempt ->
                try {
                    val connection = java.net.URL(url).openConnection().apply {
                        connectTimeout = 20_000
                        readTimeout = 90_000
                        setRequestProperty("User-Agent", "AKeyboard-CLDR-provisioner/1.0")
                    }
                    connection.getInputStream().use { input ->
                        temporary.outputStream().buffered().use { output -> input.copyTo(output) }
                    }
                    require(temporary.length() >= minimumBytes) { "Incomplete CLDR file: " + target.name }
                    val prefix = temporary.inputStream().bufferedReader(Charsets.UTF_8).use { it.readLine() }
                    if (target.name.endsWith(".json")) {
                        require(prefix?.trim() == "{") { "Invalid CLDR JSON: " + target.name }
                    } else {
                        require(prefix?.startsWith("UNICODE LICENSE", ignoreCase = true) == true) {
                            "Invalid CLDR license file: " + target.name
                        }
                    }
                    if (target.exists() && !target.delete()) throw java.io.IOException("Cannot replace " + target.name)
                    if (!temporary.renameTo(target)) throw java.io.IOException("Cannot install " + target.name)
                    return
                } catch (error: Exception) {
                    failure = error
                    temporary.delete()
                    if (attempt < 3) Thread.sleep(1000L * (attempt + 1))
                }
            }
            throw GradleException("Unable to provision CLDR annotation data " + target.name, failure)
        }
        languages.forEach { language ->
            download(
                "https://raw.githubusercontent.com/unicode-org/cldr-json/$revision/cldr-json/cldr-annotations-full/annotations/$language/annotations.json",
                file("src/main/assets/emoji/annotations-$language.json"),
                10_000L
            )
        }
        download(
            "https://raw.githubusercontent.com/unicode-org/cldr-json/$revision/LICENSE",
            licenseFile,
            1_000L
        )
    }
}
tasks.named("preBuild").configure { dependsOn(downloadEmojiAnnotations) }
