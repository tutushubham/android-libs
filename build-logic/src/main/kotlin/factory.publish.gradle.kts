// Maven publication to GitHub Packages as io.github.tutushubham:<module>:<version>.
// Each module sets its own `version`. Credentials come from CI or user-level Gradle properties.
import com.android.build.api.dsl.LibraryExtension

plugins {
    `maven-publish`
}

group = "io.github.tutushubham"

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
