// Compose behaviour tests on the JVM (Robolectric); apply after the Android plugin and factory.compose.
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

pluginManager.withPlugin("com.android.library") {
    extensions.configure<LibraryExtension> { testOptions.unitTests.isIncludeAndroidResources = true }
}
pluginManager.withPlugin("com.android.application") {
    extensions.configure<ApplicationExtension> { testOptions.unitTests.isIncludeAndroidResources = true }
}

dependencies {
    "testImplementation"(platform(libs.findLibrary("androidx-compose-bom").get()))
    "testImplementation"(libs.findLibrary("robolectric").get())
    "testImplementation"(libs.findLibrary("androidx-compose-ui-test-junit4").get())
    "debugImplementation"(libs.findLibrary("androidx-compose-ui-test-manifest").get())
}
