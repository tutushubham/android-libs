plugins {
    id("factory.android-app")
    id("factory.compose")
    id("factory.ui-test")
    id("factory.screenshot")
    id("factory.serialization")
}

android {
    namespace = "io.github.tutushubham.catalog"

    defaultConfig {
        applicationId = "io.github.tutushubham.catalog"
        versionCode = 1
        versionName = "0.1.0"
    }
}

dependencies {
    implementation(project(":model"))
    implementation(project(":designsystem"))
    implementation(project(":feature-api"))
    implementation(project(":haptics"))
    implementation(project(":device"))
    implementation(project(":scan"))
    implementation(project(":prefs"))
    implementation(project(":access"))
    implementation(project(":disclosure"))
    implementation(project(":widgetkit"))
    implementation(project(":safety"))
    implementation(project(":media"))
    implementation(project(":settings"))
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation3.ui)
}
