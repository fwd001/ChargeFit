import java.util.Properties
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

val appVersionFile = rootProject.file("version.properties")
val appVersionProps = Properties().apply {
    if (appVersionFile.exists()) {
        appVersionFile.inputStream().use { load(it) }
    }
}

fun bumpBase10Version(version: String): String {
    val parts = version.split(".").map { it.toIntOrNull() ?: 0 }.toMutableList()
    while (parts.size < 3) parts.add(0)
    var major = parts[0]
    var minor = parts[1]
    var patch = parts[2] + 1
    if (patch >= 10) {
        patch = 0
        minor += 1
    }
    if (minor >= 10) {
        minor = 0
        major += 1
    }
    if (major >= 10) {
        major = 0
    }
    return "$major.$minor.$patch"
}

val currentVersionName = (appVersionProps.getProperty("VERSION_NAME") ?: "1.0.0").trim()
val shouldBumpVersion = gradle.startParameter.taskNames.any {
    val t = it.lowercase()
    t.contains("assemble") || t.contains("bundle") || t.contains("build")
}
val resolvedVersionName = if (shouldBumpVersion) bumpBase10Version(currentVersionName) else currentVersionName
if (shouldBumpVersion) {
    appVersionProps.setProperty("VERSION_NAME", resolvedVersionName)
    appVersionFile.outputStream().use { out ->
        appVersionProps.store(out, "Auto bumped on build")
    }
}
val resolvedVersionCode = resolvedVersionName.split(".")
    .map { it.toIntOrNull() ?: 0 }
    .let { (it.getOrElse(0) { 0 } * 100) + (it.getOrElse(1) { 0 } * 10) + it.getOrElse(2) { 0 } }

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}

val releaseStoreFile = keystoreProps.getProperty("storeFile")
val releaseStorePassword = keystoreProps.getProperty("storePassword")
val releaseKeyAlias = keystoreProps.getProperty("keyAlias")
val releaseKeyPassword = keystoreProps.getProperty("keyPassword")

val hasReleaseSigning = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
).all { !it.isNullOrBlank() }

android {
    namespace = "com.chargefit"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.chargefit"
        minSdk = 35
        targetSdk = 36
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = file(requireNotNull(releaseStoreFile))
                storePassword = requireNotNull(releaseStorePassword)
                keyAlias = requireNotNull(releaseKeyAlias)
                keyPassword = requireNotNull(releaseKeyPassword)
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

}

dependencies {
    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2026.04.01")
    implementation(composeBom)

    // Core
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.activity:activity-compose:1.13.0")

    // Compose
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.9.7")

    // ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.59.2")
    ksp("com.google.dagger:hilt-android-compiler:2.59.2")
    implementation("androidx.hilt:hilt-navigation-compose:1.3.0")
    implementation("androidx.hilt:hilt-lifecycle-viewmodel-compose:1.3.0")

    // Room
    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.2.1")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // Debug
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("app.cash.turbine:turbine:1.2.1")
    testImplementation("io.mockk:mockk:1.14.9")
    testImplementation("com.google.truth:truth:1.4.5")

    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation(platform(composeBom))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}

// KSP/Hilt 在某些情况下会在增量阶段读取旧的 generated 文件路径；
// 这里确保输出目录在 task 执行前存在，避免 FileNotFound。
val ensureKspGeneratedDirs by tasks.registering {
    doLast {
        listOf("debug", "release").forEach { variant ->
            val buildDirFile = layout.buildDirectory.asFile.get()
            file("$buildDirFile/generated/ksp/$variant/java").mkdirs()
            file("$buildDirFile/generated/ksp/$variant/kotlin").mkdirs()
        }
    }
}

tasks.matching { it.name.startsWith("ksp") && it.name.endsWith("Kotlin") }
    .configureEach { dependsOn(ensureKspGeneratedDirs) }

// APK 重命名：ChargeFit_v版本号_年月日时分.apk
// AGP 9.0+ 使用 androidComponents API
androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMddHHmm")
            val buildDateTime = LocalDateTime.now().format(dateTimeFormatter)
            (output as? com.android.build.api.variant.impl.VariantOutputImpl)?.apply {
                outputFileName.set("ChargeFit_v${resolvedVersionName}_${buildDateTime}.apk")
            }
        }
    }
}
