plugins {
    id("factory.android-library")
    id("factory.compose-runtime")
    id("factory.publish")
}

version = "0.1.0-SNAPSHOT"

android {
    namespace = "io.github.tutushubham.feature"
}

dependencies {
    api(project(":model"))
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.navigation3.runtime)
    api(libs.androidx.compose.runtime)
}
