plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

android {
    namespace = "com.obsidian.music"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.obsidian.music"
        minSdk = 36
        targetSdk = 36
        versionCode = 17
        versionName = "3.1.0"
    }

    // A fixed key (written from a repository secret by CI) so every release installs over the last.
    val releaseKey = file("obsidian-release.jks")
    signingConfigs {
        if (releaseKey.exists()) {
            create("release") {
                storeFile = releaseKey
                storePassword = "obsidian-music"
                keyAlias = "obsidian"
                keyPassword = "obsidian-music"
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
            signingConfig = signingConfigs.getByName(if (releaseKey.exists()) "release" else "debug")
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
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.icons)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.common)

    implementation(libs.androidx.palette)
    implementation(libs.androidx.profileinstaller)

    // Real liquid-glass refraction, blur and vibrancy for the floating controls.
    implementation(libs.kyant.backdrop)
}
