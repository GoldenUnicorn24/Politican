import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

// Signaturdaten liegen niemals im Repo: keystore.properties (ignoriert) oder Umgebungsvariablen.
val signing = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun signingValue(key: String, env: String): String? = signing.getProperty(key) ?: System.getenv(env)

android {
    namespace = "de.politican.game"
    compileSdk = 36
    defaultConfig {
        applicationId = "de.politican.game"
        minSdk = 26
        targetSdk = 36
        versionCode = 10200
        versionName = "1.2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    androidResources { localeFilters += listOf("de") }
    signingConfigs {
        val store = signingValue("storeFile", "POLITICAN_KEYSTORE")
        if (store != null) create("release") {
            storeFile = file(store)
            storePassword = signingValue("storePassword", "POLITICAN_STORE_PASSWORD")
            keyAlias = signingValue("keyAlias", "POLITICAN_KEY_ALIAS")
            keyPassword = signingValue("keyPassword", "POLITICAN_KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Ohne privaten Schlüssel (z. B. CI) wird mit dem Debug-Schlüssel signiert, damit die APK installierbar bleibt.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            // Damit erkennbar bleibt, dass eine solche APK keine Aktualisierung der eigentlichen App ist.
            if (signingConfigs.findByName("release") == null) versionNameSuffix = "-test"
        }
    }
    testBuildType = System.getProperty("politican.testBuildType") ?: "debug"
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true; buildConfig = true }
    testOptions { unitTests { isIncludeAndroidResources = true } }
    packaging { jniLibs.excludes += setOf("lib/x86_64/liblitertlm_jni.so"); resources.excludes += setOf("META-INF/{AL2.0,LGPL2.1}", "DebugProbesKt.bin") }
    lint { abortOnError = true; warningsAsErrors = false; checkReleaseBuilds = false }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
composeCompiler {
    // Die Simulation arbeitet mit einem zentralen veränderlichen Zustand; Composables dürfen
    // deshalb nicht allein wegen gleicher Objektidentität übersprungen werden.
    featureFlags = setOf(org.jetbrains.kotlin.compose.compiler.gradle.ComposeFeatureFlag.StrongSkipping.disabled())
}
dependencies {
    implementation(project(":sim"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.datastore)
    implementation(libs.coroutines.android)
    implementation(libs.litertlm.android)
    testImplementation(testFixtures(project(":sim")))
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.compose.ui.test)
    testImplementation(libs.androidx.junit)
    debugImplementation(libs.compose.ui.test.manifest)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.core)
}
