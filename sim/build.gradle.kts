plugins {
    `java-test-fixtures`
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}
kotlin { jvmToolchain(21); compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
dependencies {
    api(libs.serialization.json)
    testImplementation(libs.junit)
}
tasks.test {
    maxHeapSize = "2g"
    systemProperty("politican.seeds", System.getProperty("politican.seeds") ?: "100")
    systemProperty("politican.bench", System.getProperty("politican.bench") ?: "false")
    systemProperty("politican.ds", System.getProperty("politican.ds") ?: "2024")
    testLogging { events("passed", "failed", "skipped"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
