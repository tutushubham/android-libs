plugins {
    id("factory.android-library")
    id("factory.compose")
    id("factory.ui-test")
    id("factory.publish")
}

version = "0.1.0-SNAPSHOT"

android {
    namespace = "io.github.tutushubham.settings"
}

dependencies {
    api(project(":prefs"))
    api(project(":feature-api"))
    api(project(":designsystem"))
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.material3)
    implementation(project(":haptics"))

    testImplementation(project(":testing"))
    testImplementation(libs.androidx.datastore.preferences)
}
