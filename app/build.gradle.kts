plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.zayan.glyphsync"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zayan.glyphsync"
        minSdk = 33          // NP(2a) ships Android 14; 33 keeps a little headroom.
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // ── Nothing Glyph Developer Kit ───────────────────────────────────────────
    // Download the GDK .jar from
    //   https://github.com/Nothing-Developer-Programme/Glyph-Developer-Kit
    // and drop it into app/libs/ . The exact filename changes per release, e.g.
    //   KetchumSDK_Community_YYYYMMDD.jar  (+ Common.jar on older releases)
    // fileTree picks up whatever you put there.
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
}
