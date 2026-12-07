plugins {
    id("factory.android-library")
    id("factory.compose")
    id("factory.ui-test")
    id("factory.publish")
}

version = "0.1.0-SNAPSHOT"

android {
    namespace = "io.github.tutushubham.designsystem"
}

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.material3)
    api(project(":model"))
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.window)
    implementation(libs.androidx.compose.material3.navigation.suite)

    testImplementation(libs.androidx.window.testing)
}
