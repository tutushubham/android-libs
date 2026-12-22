package guards

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

/**
 * A merged manifest may name only the permissions listed for its module in ALLOWED, so a module that is not listed
 * gets none (LR5, X8, AD6). No accessibility service or Shizuku provider anywhere.
 */
abstract class ManifestGuard : DefaultTask() {
    @get:Input
    abstract val module: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @TaskAction
    fun check() {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifest.get().asFile)
        val elements = document.getElementsByTagName("*")
        val violations = mutableSetOf<String>()
        val allowed = ALLOWED[module.get()].orEmpty()
        for (index in 0 until elements.length) {
            val element = elements.item(index) as Element
            val name = element.getAttribute("android:name")
            // uses-permission(-sdk-23) requests one; permission(-group, -tree) declares one.
            if (element.tagName.startsWith("uses-permission") || element.tagName.startsWith("permission")) {
                if (name !in allowed) violations += "permission $name"
            }
            if (element.getAttribute("android:permission") == "android.permission.BIND_ACCESSIBILITY_SERVICE") {
                violations += "accessibility service $name"
            }
            if (element.tagName == "provider" && name.startsWith("rikka.shizuku")) violations += "Shizuku provider $name"
        }
        if (violations.isNotEmpty()) {
            throw GradleException("manifestGuard: ${module.get()}\n" + violations.joinToString("\n") { "  $it" })
        }
    }

    private companion object {
        /** A new entry needs a reason: every app that uses a library inherits its permissions. */
        val ALLOWED =
            mapOf(
                // The ad SDK adapter.
                "ads-admob" to setOf("android.permission.INTERNET", "com.google.android.gms.permission.AD_ID"),
                // The sample app, never published.
                "catalog" to
                    setOf(
                        // Declared by the app to show the `access` providers and notifications.
                        "android.permission.WRITE_SETTINGS",
                        "android.permission.PACKAGE_USAGE_STATS",
                        "android.permission.POST_NOTIFICATIONS",
                        // Merged in from WorkManager (widgetkit) and androidx.core.
                        "android.permission.WAKE_LOCK",
                        "android.permission.ACCESS_NETWORK_STATE",
                        "android.permission.RECEIVE_BOOT_COMPLETED",
                        "android.permission.FOREGROUND_SERVICE",
                        "io.github.tutushubham.catalog.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
                    ),
            )
    }
}
