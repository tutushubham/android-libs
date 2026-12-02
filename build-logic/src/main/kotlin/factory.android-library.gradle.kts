// Android library: SDK levels, explicit public API, ktlint, lint, unit-test coverage.
plugins {
    id("com.android.library")
    id("factory.guards")
    id("org.jlleitschuh.gradle.ktlint")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

ktlint {
    version.set(libs.findVersion("ktlint").get().requiredVersion)
    android.set(true)
}

kotlin {
    explicitApi()
}

android {
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        minSdk = 31
    }
    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        targetSdk = 36
    }
    testOptions {
        targetSdk = 36
    }
}

dependencies {
    "testImplementation"(libs.findLibrary("junit").get())
}
