plugins {
    id("factory.android-library")
    id("factory.publish")
}

version = "0.1.0-SNAPSHOT"

android {
    testFixtures { enable = true }
    namespace = "io.github.tutushubham.access"
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    testFixturesApi(testFixtures(project(":device")))
    api(project(":model"))
    api(project(":device"))
    api(libs.kotlinx.coroutines.core)
    testImplementation(testFixtures(project(":access")))
    testImplementation(testFixtures(project(":device")))
    testImplementation(libs.robolectric)
}
