// An app that uses every published module, built minified, so a missing dependency, a manifest merge problem or a
// class R8 cannot find fails here. Versions come from ../gradle, so this cannot fall behind the libraries.
import com.android.build.api.dsl.ApplicationExtension
import java.util.Properties

// AGP's built-in Kotlin is older than the libraries' and cannot read them, so a consumer raises it like this.
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath(libs.android.gradle.plugin)
        classpath(libs.kotlin.gradle.plugin)
    }
}

apply(plugin = "com.android.application")

extensions.configure<ApplicationExtension> {
    namespace = "consumer.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        applicationId = "consumer.app"
        minSdk = 33
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "keep-libraries.pro")
        }
    }
}

val libraries = rootDir.parentFile
val libsVersion =
    providers.gradleProperty("libsVersion").orNull
        ?: Properties().apply { libraries.resolve("gradle.properties").reader().use(::load) }.getProperty("libsVersion")
val published =
    libraries.listFiles().orEmpty().filter {
        val script = it.resolve("build.gradle.kts")
        script.isFile && "id(\"factory.publish\")" in script.readText()
    }.map { it.name }
check(published.isNotEmpty()) { "no published module found in $libraries" }

dependencies {
    published.forEach {
        val configuration = if (it == "testing") "testImplementation" else "implementation"
        add(configuration, "io.github.tutushubham:$it:$libsVersion")
    }
    add("testImplementation", libs.junit)
}
