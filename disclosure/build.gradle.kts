plugins {
    id("factory.android-library")
    id("factory.compose")
    id("factory.ui-test")
    id("factory.publish")
}

android {
    namespace = "io.github.tutushubham.disclosure"
}

dependencies {
    api(project(":access"))
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.material3)
    implementation(project(":designsystem"))
    implementation(libs.androidx.activity.compose)

    testImplementation(project(":testing"))
}
