// Official Compose Preview Screenshot Testing as an AGP test suite (experimental).
// Sources: src/screenshotTest/kotlin. Reference images change only after the owner has seen the diff.
@file:Suppress("UnstableApiUsage")

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.attributes.Bundling
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.Usage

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

// ktlint-gradle makes no task for a test suite's sources, so the ktlint it already uses runs over them here.
val ktlintScreenshotTest =
    tasks.register<JavaExec>("ktlintScreenshotTest") {
        val cli =
            project.configurations.detachedConfiguration(
                project.dependencies.create("com.pinterest.ktlint:ktlint-cli:${libs.findVersion("ktlint").get().requiredVersion}"),
            )
        cli.attributes.attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling::class.java, Bundling.EXTERNAL))
        // A plain Java runtime classpath: without these, multiplatform dependencies resolve to metadata or sources jars.
        cli.attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage::class.java, Usage.JAVA_RUNTIME))
        cli.attributes.attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category::class.java, Category.LIBRARY))
        classpath = cli
        mainClass.set("com.pinterest.ktlint.Main")
        workingDir = projectDir
        inputs.files(fileTree("src/screenshotTest"))
        args("src/screenshotTest/**/*.kt")
    }
tasks.matching { it.name == "check" }.configureEach { dependsOn(ktlintScreenshotTest) }
