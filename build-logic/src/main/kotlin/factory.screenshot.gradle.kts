// Official Compose Preview Screenshot Testing as an AGP test suite (experimental).
// Sources: src/screenshotTest/kotlin. Reference images change only after the owner has seen the diff.
@file:Suppress("UnstableApiUsage")

import com.android.build.api.dsl.ApplicationExtension

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

pluginManager.withPlugin("com.android.application") {
    extensions.configure<ApplicationExtension> {
        testOptions {
            screenshotTests.create("screenshotTest") {
                engineVersion = libs.findVersion("screenshot").get().requiredVersion
                targetVariants.add("debug")
                dependencies {
                    implementation(project.dependencies.platform(libs.findLibrary("androidx-compose-bom").get()))
                    implementation(libs.findLibrary("androidx-compose-ui-tooling").get())
                    implementation(libs.findLibrary("screenshot-validation-api").get())
                    implementation(project.dependencies.project(mapOf("path" to ":testing")))
                }
            }
        }
    }
}

tasks.matching { it.name == "check" }.configureEach { dependsOn("testDebugScreenshotTestDefaultTestSuite") }
