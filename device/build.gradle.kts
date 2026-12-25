plugins {
    id("factory.android-library")
    id("factory.publish")
}

android {
    testFixtures { enable = true }
    namespace = "io.github.tutushubham.device"
}

dependencies {
    api(project(":model"))
    api(libs.kotlinx.coroutines.core)
    testImplementation(libs.robolectric)
}
