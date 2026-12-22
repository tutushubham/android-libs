// AGP's built-in Kotlin is older than the libraries' and cannot read them, so a consumer raises it like this.
// Same version as `kotlin` in ../gradle/libs.versions.toml.
buildscript {
    dependencies { classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21") }
}

plugins {
    // Same version as `agp` in ../gradle/libs.versions.toml.
    id("com.android.library") version "9.5.3"
}

android {
    namespace = "consumer"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig { minSdk = 31 }
}

dependencies {
    listOf("model", "designsystem", "prefs", "device", "scan", "haptics", "feature-api", "disclosure", "safety", "media", "widgetkit", "settings", "testing").forEach {
        implementation("io.github.tutushubham:$it:0.1.0-SNAPSHOT")
    }
}
