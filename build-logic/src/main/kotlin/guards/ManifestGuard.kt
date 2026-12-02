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

/** No Play-problematic permission in any merged manifest (LR5); INTERNET and AD_ID only in ads-admob (X8, AD6). */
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
        for (index in 0 until elements.length) {
            val element = elements.item(index) as Element
            val name = element.getAttribute("android:name")
            if (element.tagName.startsWith("uses-permission")) {
                val adsOnly = name in ADS_ONLY && module.get() != "ads-admob"
                if (adsOnly || name in BANNED || name.startsWith("moe.shizuku")) violations += "permission $name"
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
        val ADS_ONLY = setOf("android.permission.INTERNET", "com.google.android.gms.permission.AD_ID")
        val BANNED =
            setOf(
                "android.permission.MANAGE_EXTERNAL_STORAGE",
                "android.permission.QUERY_ALL_PACKAGES",
                "android.permission.READ_MEDIA_IMAGES",
                "android.permission.READ_MEDIA_VIDEO",
                "android.permission.READ_MEDIA_AUDIO",
                "android.permission.READ_MEDIA_VISUAL_USER_SELECTED",
            )
    }
}
