package guards

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

/** No booster or alarm wording in string resources (X9; list in the app's design-system.md section 9). */
abstract class CopyGuard : DefaultTask() {
    @get:Input
    abstract val module: Property<String>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val resources: ConfigurableFileCollection

    /** Resource names allowed because the text carries a value measured in this run. */
    @get:Input
    abstract val allowed: SetProperty<String>

    @TaskAction
    fun check() {
        val violations = mutableListOf<String>()
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        resources.files.sorted().forEach { file ->
            val root = builder.parse(file).documentElement
            val children = root.childNodes
            for (index in 0 until children.length) {
                val element = children.item(index) as? Element ?: continue
                if (element.tagName !in TEXT_TAGS) continue
                val name = element.getAttribute("name")
                if (name in allowed.get()) continue
                BANNED.find { it.containsMatchIn(element.textContent) }?.let {
                    violations += "${file.name}: $name matches \"${it.pattern}\""
                }
            }
        }
        if (violations.isNotEmpty()) {
            throw GradleException("copyGuard: ${module.get()}\n" + violations.joinToString("\n") { "  $it" })
        }
    }

    private companion object {
        val TEXT_TAGS = setOf("string", "string-array", "plurals")
        val BANNED =
            listOf(
                "\\bboost",
                "speed(s|ing)? up",
                "optimi[sz]e performance",
                "\\bturbo",
                "deep clean",
                "\\bclean(s|ed|ing)? (up )?[\\d%][^ ]* ?[KMG]B",
                "junk[- ]free",
                "your phone is (at risk|infected|slow)",
                "issues found",
                "\\bfix all\\b",
                "free up RAM",
            ).map { Regex(it, RegexOption.IGNORE_CASE) }
    }
}
