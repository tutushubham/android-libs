plugins {
    id("factory.android-library")
    id("factory.publish")
}

android {
    namespace = "io.github.tutushubham.haptics"
}

dependencies {
    api(project(":prefs"))
    testImplementation(libs.robolectric)
}
