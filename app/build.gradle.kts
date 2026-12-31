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
            throw GradleException("Unable to provision pinned Vazirmatn asset " + destination.name, failure)
        }

        fontNames.forEach { name ->
            download(base + "fonts/ttf/" + name, file("src/main/assets/fonts/" + name), true)
        }
        download(base + "OFL.txt", licenseFile, false)
    }
}

tasks.named("preBuild").configure {
    dependsOn(importKeyboardLayouts, downloadVazirmatnFonts)
}
