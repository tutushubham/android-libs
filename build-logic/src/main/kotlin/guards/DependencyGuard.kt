package guards

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.component.ModuleComponentSelector
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.artifacts.component.ProjectComponentSelector
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.artifacts.result.UnresolvedDependencyResult
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction

/**
 * Layer rules (LR3), no DI framework (LR2), no ad, billing, analytics or network SDK (X8, AD6): an external dependency
 * must be in an allowed group. The sample app depends on every library, so their manifests merge there and are judged.
 */
abstract class DependencyGuard : DefaultTask() {
    @get:Input
    abstract val module: Property<String>

    /** Resolved dependencies: ":name" for a project, "group:name" for an external module. */
    @get:Input
    abstract val components: SetProperty<String>

    /** Projects that must be among [components]. */
    @get:Input
    abstract val required: SetProperty<String>

    @TaskAction
    fun check() {
        val name = module.get()
        val layer = LAYERS[name]
        if (name !in UNLAYERED && layer == null) {
            throw GradleException("dependencyGuard: module '$name' has no layer; add it to DependencyGuard.LAYERS")
        }
        val missing = (required.get() - components.get()).sorted().map { "$it is published but $name does not depend on it" }
        val violations = components.get().sorted().mapNotNull { violation(name, layer, it) } + missing
        if (violations.isNotEmpty()) {
            throw GradleException("dependencyGuard: $name\n" + violations.joinToString("\n") { "  $it" })
        }
    }

    private fun violation(
        name: String,
        layer: Int?,
        component: String,
    ): String? {
        if (component.startsWith(":")) {
            val target = component.removePrefix(":")
            if (target == name || name == "catalog") return null
            if (target == "testing") return "$component is test-only"
            if (name == "widgetkit" && target.startsWith("ads")) return "$component: no ads on a widget"
            if (layer == null) return null
            val targetLayer = LAYERS[target] ?: return "$component has no layer"
            return if (targetLayer > layer) "$component is layer L$targetLayer, above L$layer" else null
        }
        val group = component.substringBefore(":")
        if (name == "ads-admob" && AD_GROUPS.any { matches(component, it) }) return null
        // The banned list wins over the allowed one: androidx has DI and ad artifacts too.
        val banned = BANNED_GROUPS.any { matches(component, it) }
        val allowed = ALLOWED_GROUPS.any { matches(component, it) }
        return if (banned || !allowed) "$group: banned dependency $component" else null
    }

    private fun matches(
        component: String,
        prefix: String,
    ) = if (prefix.contains(":")) {
        component.startsWith(prefix)
    } else {
        component.substringBefore(":").let {
            it == prefix ||
                it.startsWith("$prefix.")
        }
    }

    companion object {
        val LAYERS =
            mapOf(
                "model" to 0,
                "designsystem" to 1,
                "prefs" to 1,
                "device" to 1,
                "scan" to 1,
                "feature-api" to 1,
                "ads-api" to 1,
                "haptics" to 2,
                "access" to 2,
                "disclosure" to 2,
                "safety" to 2,
                "media" to 2,
                "widgetkit" to 2,
                "ads-ui" to 2,
                "ads-fake" to 2,
                "onboarding" to 3,
                "settings" to 3,
                "ads-admob" to 3,
            )

        /** The test helper library and the sample app sit outside the layers. */
        val UNLAYERED = setOf("testing", "catalog")

        private val AD_GROUPS =
            listOf(
                "com.google.android.gms:play-services-ads",
                "com.google.android.ump",
                "com.applovin",
                "com.unity3d.ads",
                "com.ironsource",
                "com.facebook.android:audience-network",
            )

        /** A group and its subgroups, or "group:artifact". Vet a dependency before adding it (docs/tech-stack.md). */
        private val ALLOWED_GROUPS =
            listOf(
                "androidx",
                "org.jetbrains",
                "org.jspecify",
                "com.squareup.okio",
                "com.google.guava:listenablefuture",
            )
        private val BANNED_GROUPS = listOf("androidx.hilt", "androidx.ads", "androidx.privacysandbox.ads") + AD_GROUPS

        fun collect(root: ResolvedComponentResult): Set<String> {
            val seen = mutableSetOf<ResolvedComponentResult>()
            val queue = ArrayDeque(listOf(root))
            val found = mutableSetOf<String>()
            while (queue.isNotEmpty()) {
                val next = queue.removeFirst()
                if (!seen.add(next)) continue
                if (next != root) {
                    when (val id = next.id) {
                        is ProjectComponentIdentifier -> found += id.projectPath
                        is ModuleComponentIdentifier -> found += "${id.group}:${id.module}"
                    }
                }
                next.dependencies.forEach { dependency ->
                    when (dependency) {
                        is ResolvedDependencyResult -> {
                            queue.add(dependency.selected)
                        }

                        // A dependency that does not resolve is still declared, so it is still judged.
                        is UnresolvedDependencyResult -> {
                            when (val requested = dependency.requested) {
                                is ProjectComponentSelector -> found += requested.projectPath
                                is ModuleComponentSelector -> found += "${requested.group}:${requested.module}"
                            }
                        }
                    }
                }
            }
            return found
        }
    }
}
