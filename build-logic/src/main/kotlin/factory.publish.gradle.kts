// Maven publication to GitHub Packages as io.github.tutushubham:<module>:<version>.
// Every module has the one version `libsVersion` (gradle.properties), so a module never points at a sibling
// that was not published with it. Credentials come from CI or user-level Gradle properties.
import com.android.build.api.dsl.LibraryExtension

plugins {
    `maven-publish`
}

group = "io.github.tutushubham"
version = providers.gradleProperty("libsVersion").get()

publishing {
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/tutushubham/android-libs")
            credentials {
                username =
                    providers
                        .environmentVariable("GITHUB_ACTOR")
                        .orElse(providers.gradleProperty("gpr.user"))
                        .orNull
                password =
                    providers
                        .environmentVariable("GITHUB_TOKEN")
                        .orElse(providers.gradleProperty("gpr.key"))
                        .orNull
            }
        }
    }
}

pluginManager.withPlugin("com.android.library") {
    extensions.configure<LibraryExtension> {
        publishing { singleVariant("release") { withSourcesJar() } }
    }
    afterEvaluate {
        publishing.publications.create<MavenPublication>("release") { from(components["release"]) }
    }
}

pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
    extensions.configure<JavaPluginExtension> { withSourcesJar() }
    publishing.publications.create<MavenPublication>("release") { from(components["java"]) }
}
