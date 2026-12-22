plugins {
    id("factory.android-library")
    id("factory.compose")
    id("factory.ui-test")
    id("factory.publish")
}

version = "0.1.0-SNAPSHOT"

android {
    namespace = "io.github.tutushubham.testing"
}

dependencies {
    api(project(":model"))
    api(project(":designsystem"))
    api(project(":haptics"))
    api(project(":device"))
    api(project(":access"))
    api(project(":prefs"))
    api(project(":media"))
    api(testFixtures(project(":device")))
    api(testFixtures(project(":access")))
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui.tooling.preview)
}
