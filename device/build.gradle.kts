plugins {
    id("factory.android-library")
    id("factory.publish")
}

version = "0.1.0-SNAPSHOT"

android {
    namespace = "io.github.tutushubham.device"
}

dependencies {
    api(project(":model"))
    api(libs.kotlinx.coroutines.core)
    testImplementation(libs.robolectric)
}
