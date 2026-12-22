// Repository guards, wired into every module's `check`. Rules: README.
import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.AndroidComponentsExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.android.build.api.variant.Variant
import guards.CopyGuard
import guards.DependencyGuard
import guards.ManifestGuard

fun wireIntoCheck(guard: TaskProvider<out Task>) {
    tasks.matching { it.name == "check" }.configureEach { dependsOn(guard) }
}

val copyGuard =
    tasks.register<CopyGuard>("copyGuard") {
        module.set(project.name)
        resources.from(fileTree("src") { include("*/res/values*/*.xml") })
        sources.from(
            fileTree("src") {
                include("**/*.kt", "**/*.java")
                exclude("test*/**", "androidTest*/**", "screenshotTest*/**")
            },
        )
        allowed.set(emptySet<String>())
    }
wireIntoCheck(copyGuard)

fun guardVariant(variant: Variant) {
    val suffix = variant.name.replaceFirstChar { it.uppercase() }
    val manifestGuard =
        tasks.register<ManifestGuard>("manifestGuard$suffix") {
            module.set(project.name)
            manifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
        }
    val dependencyGuard =
        tasks.register<DependencyGuard>("dependencyGuard$suffix") {
            module.set(project.name)
            // Every other module is published (testing is test-only), so the sample app must merge all of them.
            if (project.name == "catalog") {
                required.set(rootProject.subprojects.map { it.path }.filter { it != ":catalog" && it != ":testing" })
            }
            listOf(variant.runtimeConfiguration, variant.compileConfiguration).forEach { configuration ->
                components.addAll(
                    configuration.incoming.resolutionResult.rootComponent
                        .map(DependencyGuard::collect),
                )
            }
        }
    wireIntoCheck(manifestGuard)
    wireIntoCheck(dependencyGuard)
}

fun <T : AndroidComponentsExtension<*, *, V>, V : Variant> guardRelease(components: T) {
    components.onVariants(components.selector().withBuildType("release")) { guardVariant(it) }
}

pluginManager.withPlugin("com.android.library") {
    guardRelease(extensions.getByType<LibraryAndroidComponentsExtension>())
}
pluginManager.withPlugin("com.android.application") {
    guardRelease(extensions.getByType<ApplicationAndroidComponentsExtension>())
}
pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
    val dependencyGuard =
        tasks.register<DependencyGuard>("dependencyGuard") {
            module.set(project.name)
            listOf("runtimeClasspath", "compileClasspath").forEach { name ->
                components.addAll(
                    configurations
                        .named(name)
                        .flatMap { it.incoming.resolutionResult.rootComponent }
                        .map(DependencyGuard::collect),
                )
            }
        }
    wireIntoCheck(dependencyGuard)
}
