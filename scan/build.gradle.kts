plugins {
    id("factory.jvm-library")
    id("factory.publish")
}

version = "0.1.0-SNAPSHOT"

dependencies {
    api(libs.kotlinx.coroutines.core)
}
