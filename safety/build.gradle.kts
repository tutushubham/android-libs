plugins {
    id("factory.android-library")
    id("factory.publish")
}

android {
    namespace = "io.github.tutushubham.safety"
}

dependencies {
    api(project(":model"))
    api(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.datastore.preferences)
    testImplementation(libs.robolectric)
}
