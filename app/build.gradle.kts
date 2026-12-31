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
            // Installable validation build only. Replace with an owner-managed key before publishing.
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

// Import a pinned, permissively licensed layout data set at build time.
// The generated asset is bundled locally; keyboard use itself never needs network access.
val importKeyboardLayouts by tasks.registering(Exec::class) {
    val importer = rootProject.file("scripts/import_keyboard_layouts.py")
    val output = file("src/main/assets/keyboard_layouts.json")
    inputs.file(importer)
    outputs.file(output)
    commandLine("python3", importer.absolutePath)
    workingDir(rootProject.projectDir)
}

tasks.named("preBuild").configure {
    dependsOn(importKeyboardLayouts)
}
