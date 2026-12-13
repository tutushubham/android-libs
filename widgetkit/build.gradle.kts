plugins {
    id("factory.android-library")
    id("factory.compose")
    id("factory.ui-test")
    id("factory.publish")
}

version = "0.1.0-SNAPSHOT"

android {
    namespace = "io.github.tutushubham.widgetkit"
}

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.material3)
    api(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.work.runtime)

    testImplementation(libs.androidx.glance.appwidget.testing)
    testImplementation(libs.androidx.work.testing)
}
