import org.gradle.api.attributes.Bundling
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.Usage

plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.android.gradle.plugin)
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.compose.gradle.plugin)
    implementation(libs.kotlin.serialization.plugin)
    implementation(libs.ktlint.gradle.plugin)
    testImplementation(libs.junit)
}

// The same ktlint the modules use, over this build's own sources: `test` fails on a style break.
val ktlintCli =
    configurations.create("ktlintCli") {
        attributes.attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling::class.java, Bundling.EXTERNAL))
        // A plain Java runtime classpath: without these, multiplatform dependencies resolve to metadata or sources jars.
        attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage::class.java, Usage.JAVA_RUNTIME))
        attributes.attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category::class.java, Category.LIBRARY))
    }
dependencies {
    ktlintCli("com.pinterest.ktlint:ktlint-cli:${libs.versions.ktlint.get()}")
}
val ktlintCheck =
    tasks.register<JavaExec>("ktlintCheck") {
        classpath = ktlintCli
        mainClass.set("com.pinterest.ktlint.Main")
        inputs.files(fileTree("src"), "build.gradle.kts", "settings.gradle.kts")
        args("*.kts", "src/**/*.kt", "src/**/*.kts", "!build/**")
    }

tasks.test {
    dependsOn(ktlintCheck)
    // The wiring test's fixture build reads the real version catalog.
    val catalog = file("../gradle/libs.versions.toml")
    inputs.file(catalog)
    systemProperty("libs.toml", catalog.absolutePath)
}
