package guards

import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * `check` on a fixture build that applies the convention plugins, with a planted violation of each rule. It fails if
 * `factory.guards` stops wiring a guard into `check`, or if an unresolved dependency is no longer judged.
 */
class GuardWiringTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun write(
        path: String,
        text: String,
    ) = folder.root
        .resolve(path)
        .apply { parentFile.mkdirs() }
        .writeText(text)

    private fun module(
        name: String,
        plugin: String,
        dependencies: List<String> = emptyList(),
        manifest: String = "",
        application: String = "",
    ) {
        val isAndroid = plugin != "factory.jvm-library"
        val android = if (isAndroid) "android { namespace = \"io.github.tutushubham.$name\" }" else ""
        write(
            "$name/build.gradle.kts",
            """
            plugins { id("$plugin") }
            $android
            dependencies {
                ${dependencies.joinToString("\n") { "implementation($it)" }}
            }
            """.trimIndent(),
        )
        if (isAndroid) {
            write(
                "$name/src/main/AndroidManifest.xml",
                "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">$manifest" +
                    "<application>$application</application></manifest>",
            )
        }
    }

    private fun external(coordinates: String) = "\"$coordinates:0\""

    private fun project(name: String) = "project(\":$name\")"

    private fun permission(name: String) = "<uses-permission android:name=\"$name\" />"

    @Test
    fun checkFailsOnEveryPlantedViolation() {
        val catalog = File(System.getProperty("libs.toml")).invariantSeparatorsPath
        val modules = listOf("model", "prefs", "widgetkit", "testing", "ads-api", "mystery", "catalog")
        write(
            "settings.gradle.kts",
            """
            dependencyResolutionManagement {
                repositories {
                    google()
                    mavenCentral()
                }
                versionCatalogs { create("libs") { from(files("$catalog")) } }
            }
            rootProject.name = "fixture"
            include(${modules.joinToString { "\":$it\"" }})
            """.trimIndent(),
        )
        write("gradle.properties", "android.useAndroidX=true\norg.gradle.jvmargs=-Xmx1g\n")
        // Versions that do not resolve, on purpose: a declared dependency is judged whether or not it resolves.
        val banned =
            listOf(
                "com.google.dagger:hilt-android",
                "io.insert-koin:koin-core",
                "androidx.hilt:hilt-navigation-compose",
                "com.google.android.gms:play-services-ads",
                "com.google.android.gms:play-services-measurement",
                "com.google.firebase:firebase-analytics",
                "com.android.billingclient:billing",
                "com.squareup.okhttp3:okhttp",
                "io.sentry:sentry-android",
                "com.amplitude:analytics-android",
                "com.android.volley:volley",
            )
        module("model", "factory.jvm-library", listOf(project("ads-api")) + banned.map(::external))
        write("model/src/main/kotlin/Words.kt", "internal val words = \"Boost your phone\"\n")
        module("ads-api", "factory.jvm-library")
        module(
            "prefs",
            "factory.android-library",
            listOf(project("testing")),
            manifest = permission("android.permission.SYSTEM_ALERT_WINDOW"),
            application =
                "<service android:name=\"a.Reader\" android:exported=\"false\" " +
                    "android:permission=\"android.permission.BIND_ACCESSIBILITY_SERVICE\" />" +
                    "<provider android:name=\"rikka.shizuku.ShizukuProvider\" android:authorities=\"a.shizuku\" />",
        )
        write(
            "prefs/src/main/res/values/strings.xml",
            "<resources><string name=\"prefs_title\">Clean now</string></resources>",
        )
        module("widgetkit", "factory.android-library", listOf(project("ads-api")))
        module("testing", "factory.android-library")
        module("mystery", "factory.jvm-library")
        module(
            "catalog",
            "factory.android-app",
            // Not :model, whose unresolved dependencies would stop the manifest merge before the guard.
            listOf(project("ads-api")),
            manifest = permission("moe.shizuku.manager.permission.API_V23"),
        )

        val output =
            GradleRunner
                .create()
                .withProjectDir(folder.root)
                .withPluginClasspath()
                .withArguments("check", "--continue", "-x", "lint")
                .buildAndFail()
                .output

        val expected =
            banned.map { "banned dependency $it" } +
                listOf(
                    ":ads-api is layer L1, above L0",
                    ":testing is test-only",
                    ":ads-api: no ads on a widget",
                    "module 'mystery' has no layer",
                    ":widgetkit is published but catalog does not depend on it",
                    "permission android.permission.SYSTEM_ALERT_WINDOW",
                    "permission moe.shizuku.manager.permission.API_V23",
                    "accessibility service a.Reader",
                    "Shizuku provider rikka.shizuku.ShizukuProvider",
                    "strings.xml: prefs_title",
                    "Words.kt: \"Boost your phone\"",
                )
        val absent = expected.filterNot(output::contains)
        assertTrue("not reported: $absent\n$output", absent.isEmpty())
    }
}
