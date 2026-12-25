// Android library: SDK levels, explicit public API and its dump, ktlint, lint, unit-test coverage.
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

plugins {
    id("com.android.library")
    id("factory.guards")
    id("org.jlleitschuh.gradle.ktlint")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

ktlint {
    version.set(libs.findVersion("ktlint").get().requiredVersion)
    android.set(true)
}

kotlin {
    explicitApi()
    // Fails `check` when the public API differs from the committed api/ dump.
    @OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class)
    abiValidation { referenceDumpDir.set(layout.projectDirectory.dir("api")) }
}

android {
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        minSdk = 33
    }
    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        targetSdk = 36
    }
    testOptions {
        targetSdk = 36
    }
}

// Kotlin 2.4 registers the ABI tasks for AGP's built-in Kotlin but gives them no classes, so `check` would compare
// nothing. Hand them the release classes. The holder type is internal to the Kotlin plugin, hence reflection: a
// Kotlin upgrade that changes it fails the build here rather than passing unchecked.
tasks.matching { it.name == "internalDumpKotlinAbi" }.configureEach {
    // ComposableSingletons are Compose compiler output: their names change with the source text, not with the API.
    val classes =
        files(tasks.named<KotlinJvmCompile>("compileReleaseKotlin").flatMap { it.destinationDirectory })
            .asFileTree
            .matching { exclude("**/ComposableSingletons*") }
    val target =
        javaClass.classLoader
            .loadClass("org.jetbrains.kotlin.gradle.tasks.abi.KotlinAbiDumpTaskImpl\$JvmTargetInfo")
            .getConstructor(String::class.java, FileCollection::class.java)
            .newInstance("", classes)

    @Suppress("UNCHECKED_CAST")
    (javaClass.getMethod("getJvm").invoke(this) as ListProperty<Any>).add(target)
    inputs.files(classes)
}

// The Kotlin plugin does not add its check to `check` for an Android library.
tasks.matching { it.name == "check" }.configureEach { dependsOn("checkKotlinAbi") }

dependencies {
    "testImplementation"(libs.findLibrary("junit").get())
}
