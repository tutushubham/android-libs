// Pure Kotlin library: explicit public API, ktlint, Android Lint, JaCoCo report.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("com.android.lint")
    id("factory.guards")
    id("org.jlleitschuh.gradle.ktlint")
    jacoco
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

ktlint {
    version.set(libs.findVersion("ktlint").get().requiredVersion)
}

kotlin {
    explicitApi()
    // Fails the build when the public API differs from the committed api/ dump.
    @OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class)
    abiValidation()
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.test {
    finalizedBy(tasks.jacocoTestReport)
}

dependencies {
    "testImplementation"(libs.findLibrary("junit").get())
}
