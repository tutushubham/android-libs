// A stand-alone build that uses the libraries as an app would: from Maven Local (what was published), or with
// -PfromSource as a composite build of this checkout.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    versionCatalogs { create("libs") { from(files("../gradle/libs.versions.toml")) } }
    repositories {
        if (!providers.gradleProperty("fromSource").isPresent) {
            mavenLocal { content { includeGroup("io.github.tutushubham") } }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "consumer-check"

if (providers.gradleProperty("fromSource").isPresent) includeBuild("..")
