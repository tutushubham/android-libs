plugins {
    id("factory.android-library")
    id("factory.publish")
}

version = "0.1.0-SNAPSHOT"

android {
    namespace = "io.github.tutushubham.prefs"
}

dependencies {
    api(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.datastore.preferences)
    testImplementation(libs.robolectric)
}
