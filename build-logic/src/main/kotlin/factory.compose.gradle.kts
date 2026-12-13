// Compose UI for an Android library or application; apply after the Android plugin.
plugins {
    id("factory.compose-runtime")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

dependencies {
    "implementation"(libs.findLibrary("androidx-compose-ui").get())
    "implementation"(libs.findLibrary("androidx-compose-material3").get())
}
