plugins {
    id("factory.android-library")
    id("factory.publish")
}

version = "0.1.0-SNAPSHOT"

android {
    namespace = "io.github.tutushubham.access"
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    api(project(":model"))
    api(project(":device"))
    api(libs.kotlinx.coroutines.core)
    testImplementation(project(":testing"))
    testImplementation(libs.robolectric)
}
