import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val keyProps = Properties()
val keyPropsFile = rootProject.file("signature/keystore_release.properties")
if (keyPropsFile.exists()) keyPropsFile.inputStream().use { keyProps.load(it) }

android {
    namespace = "com.ay.muslimyou"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.ay.muslimyou"
        minSdk = 26
        targetSdk = 37
        versionName = "0.2.1" // raise this for every release; Nightly builds add the build number
        versionCode = 1
        // CI builds get a rising versionCode, so each one installs as an update.
        System.getenv("CI_BUILD_NUMBER")?.toIntOrNull()?.let { build ->
            versionCode = build
            if (System.getenv("VARIANT") == "nightly") versionNameSuffix = ".$build"
        }
    }

    signingConfigs {
        create("release") {
            keyAlias = keyProps["keyAlias"] as String?
            keyPassword = keyProps["keyPassword"] as String?
            storeFile = keyProps["storeFile"]?.let { file(it as String) }
            storePassword = keyProps["storePassword"] as String?
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("release")
        }
        // Test builds ("Muslim You Nightly"): the same as release, with their own app ID and name,
        // so they install next to Muslim You.
        create("nightly") {
            initWith(getByName("release"))
            applicationIdSuffix = ".nightly"
            versionNameSuffix = "-nightly"
            matchingFallbacks += listOf("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures { compose = true }
    androidResources { localeFilters += listOf("en") }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.material.kolor)
    implementation(libs.activity.compose)
}
