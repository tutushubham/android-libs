plugins {
    id("factory.jvm-library")
    id("factory.publish")
}

dependencies {
    api(libs.kotlinx.coroutines.core)
}
