package guards

import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Each guard runs in a throwaway fixture project, once passing and once deliberately violating. */
class GuardFixtureTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun runner(
        task: String,
        files: Map<String, String>,
    ): GradleRunner {
        files.forEach { (path, text) ->
            folder.root
                .resolve(path)
                .apply { parentFile.mkdirs() }
                .writeText(text)
        }
        folder.root.resolve("settings.gradle.kts").writeText("rootProject.name = \"fixture\"")
        folder.root.resolve("build.gradle.kts").writeText(
            """
            plugins { id("factory.guards") }
            $task
            """.trimIndent(),
        )
        return GradleRunner
            .create()
            .withProjectDir(folder.root)
            .withPluginClasspath()
            .withArguments("guard", "-q")
    }

    private fun manifest(
        body: String,
        module: String = "access",
    ) = runner(
        """
        tasks.register<guards.ManifestGuard>("guard") {
            module.set("$module")
            manifest.set(file("AndroidManifest.xml"))
        }
        """.trimIndent(),
        mapOf(
            "AndroidManifest.xml" to
                "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">$body</manifest>",
        ),
    )

    private fun permission(name: String) = "<uses-permission android:name=\"$name\" />"

    private fun dependencies(
        module: String,
        vararg components: String,
    ) = runner(
        """
        tasks.register<guards.DependencyGuard>("guard") {
            module.set("$module")
            components.set(setOf(${components.joinToString { "\"$it\"" }}))
        }
        """.trimIndent(),
        emptyMap(),
    )

    private fun copy(text: String) =
        runner(
            """
            tasks.register<guards.CopyGuard>("guard") {
                module.set("safety")
                resources.from("src/main/res/values/strings.xml")
                allowed.set(emptySet<String>())
            }
            """.trimIndent(),
            mapOf("src/main/res/values/strings.xml" to "<resources><string name=\"title\">$text</string></resources>"),
        )

    private fun assertFails(
        runner: GradleRunner,
        expected: String,
    ) {
        val output = runner.buildAndFail().output
        assertTrue(output, output.contains(expected))
    }

    @Test
    fun manifestPassesWithAllowedPermission() {
        manifest(permission("android.permission.WRITE_SETTINGS"), module = "catalog").build()
        manifest("", module = "access").build()
    }

    @Test
    fun manifestFailsOnAnyPermissionInALibrary() {
        listOf("WRITE_SETTINGS", "SYSTEM_ALERT_WINDOW", "ACCESS_BACKGROUND_LOCATION", "WAKE_LOCK").forEach {
            assertFails(manifest(permission("android.permission.$it"), module = "widgetkit"), it)
        }
        assertFails(manifest("<uses-permission-sdk-23 android:name=\"a.SDK23\" />"), "a.SDK23")
        assertFails(manifest("<permission android:name=\"a.OWN\" />"), "a.OWN")
        assertFails(manifest(permission("android.permission.READ_SMS"), module = "catalog"), "READ_SMS")
    }

    @Test
    fun manifestFailsOnBannedPermission() {
        assertFails(manifest(permission("android.permission.QUERY_ALL_PACKAGES")), "QUERY_ALL_PACKAGES")
    }

    @Test
    fun manifestAllowsInternetOnlyInAdsAdapter() {
        manifest(permission("android.permission.INTERNET"), module = "ads-admob").build()
        assertFails(manifest(permission("android.permission.INTERNET")), "INTERNET")
    }

    @Test
    fun dependenciesPassDownwards() {
        dependencies("safety", ":model", ":prefs", ":haptics", "org.jetbrains.kotlin:kotlin-stdlib").build()
    }

    @Test
    fun dependenciesFailUpwards() {
        assertFails(dependencies("model", ":prefs"), "above L0")
    }

    @Test
    fun dependenciesFailOnDiAndAdSdk() {
        assertFails(dependencies("prefs", "com.google.dagger:hilt-android"), "banned dependency")
        assertFails(dependencies("ads-ui", "com.google.android.gms:play-services-ads"), "banned dependency")
    }

    @Test
    fun dependenciesFailOnAdsInWidgetkit() {
        assertFails(dependencies("widgetkit", ":ads-api"), "no ads on a widget")
    }

    @Test
    fun dependenciesFailOnUnknownModule() {
        assertFails(dependencies("mystery"), "has no layer")
    }

    @Test
    fun copyPassesWithHonestText() {
        copy("Freed 312 MB (measured)").build()
    }

    @Test
    fun copyFailsOnEveryPattern() {
        val banned =
            listOf(
                "Boost your phone",
                "speed-up",
                "Optimize your phone",
                "Turbo mode",
                "Deep clean",
                "Clean 2 GB",
                "Clean up to 2 GB",
                "Free up to 2 GB",
                "Clean now",
                "Junk-free",
                "Your phone is slow",
                "3 issues found",
                "Fix all",
                "Fix",
                "Free up RAM",
            )
        banned.forEach { assertFails(copy(it), "copyGuard") }
    }

    @Test
    fun copyFailsOnBoosterWording() {
        assertFails(copy("Boost your phone"), "copyGuard")
    }
}
