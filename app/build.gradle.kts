import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val visionAiEndpoint = providers.gradleProperty("VISION_AI_ENDPOINT").orElse("").get()

android {
    namespace = "com.lumaveyra.app"
    compileSdk = 35

    defaultConfig {
        // Keep this ID unchanged for all future upgrades: Android uses it to
        // recognise LUMAVEYRA as the same installed application.
        applicationId = "com.lumaveyra.app"
        minSdk = 26
        targetSdk = 35
        // GitHub Actions run numbers monotonically increase, so each CI APK can
        // be installed as an update without manually managing versionCode.
        versionCode = (providers.environmentVariable("GITHUB_RUN_NUMBER").orNull?.toIntOrNull()?.plus(1000) ?: 22)
        versionName = "1.3.0"
        buildConfigField("String", "VISION_AI_ENDPOINT", "\"$visionAiEndpoint\"")
    }

    // Release builds use one persistent signing identity supplied by GitHub
    // Actions secrets. Never commit the keystore or its passwords to Git.
    val releaseStorePath = providers.environmentVariable("LUMAVEYRA_KEYSTORE_PATH").orNull
    val releaseStorePassword = providers.environmentVariable("LUMAVEYRA_STORE_PASSWORD").orNull
    val releaseKeyAlias = providers.environmentVariable("LUMAVEYRA_KEY_ALIAS").orNull
    val releaseKeyPassword = providers.environmentVariable("LUMAVEYRA_KEY_PASSWORD").orNull
    if (releaseStorePath != null && releaseStorePassword != null &&
        releaseKeyAlias != null && releaseKeyPassword != null) {
        signingConfigs {
            create("stableRelease") {
                storeFile = file(releaseStorePath)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
        buildTypes {
            getByName("release") {
                signingConfig = signingConfigs.getByName("stableRelease")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    sourceSets.getByName("main").res.srcDir(layout.buildDirectory.dir("generated/visioncore/res"))
}

val visionCoreParts = listOf(
    file("logo-source/vision-core-01.b64"),
    file("logo-source/vision-core-02.b64"),
    file("logo-source/vision-core-03.b64"),
    file("logo-source/vision-core-04.b64")
)
val generateVisionCoreLogo = tasks.register("generateVisionCoreLogo") {
    inputs.files(visionCoreParts)
    val outputFile = layout.buildDirectory.file("generated/visioncore/res/drawable-nodpi/lumaveyra_vision_core.webp")
    outputs.file(outputFile)
    doLast {
        val encodedLogo = visionCoreParts.joinToString("") { it.readText().trim() }
        val logoBytes = Base64.getDecoder().decode(encodedLogo)
        outputFile.get().asFile.apply {
            parentFile.mkdirs()
            writeBytes(logoBytes)
        }
    }
}
tasks.named("preBuild").configure { dependsOn(generateVisionCoreLogo) }

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
