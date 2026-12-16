import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
}

android {
    namespace = "com.hoangbinhan.snowscreen"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.hoangbinhan.snowscreen"
        minSdk = 24
        targetSdk = 37
        versionCode = 15
        versionName = "1.13"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Upload-key signing. Secrets live in <project root>/keystore.properties, which is gitignored:
    //   storeFile, storePassword, keyAlias, keyPassword
    val keystoreProps = Properties().apply {
        val f = rootProject.file("keystore.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    signingConfigs {
        if (keystoreProps.getProperty("storeFile") != null) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        // Debug always uses Google's official TEST ids -> never risk an invalid-traffic ban while developing.
        debug {
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("String", "ADMOB_BANNER_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"ca-app-pub-3940256099942544/5224354917\"")
        }
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            // Real ids come from ~/.gradle/gradle.properties (or gradle.properties); fall back to test ids.
            fun prop(name: String, fallback: String) = (findProperty(name) as String?) ?: fallback
            manifestPlaceholders["admobAppId"] =
                prop("ADMOB_APP_ID", "ca-app-pub-3940256099942544~3347511713")
            buildConfigField("String", "ADMOB_BANNER_ID",
                "\"${prop("ADMOB_BANNER_ID", "ca-app-pub-3940256099942544/9214589741")}\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID",
                "\"${prop("ADMOB_INTERSTITIAL_ID", "ca-app-pub-3940256099942544/1033173712")}\"")
            buildConfigField("String", "ADMOB_REWARDED_ID",
                "\"${prop("ADMOB_REWARDED_ID", "ca-app-pub-3940256099942544/5224354917")}\"")

            // R8: minify + obfuscate + resource shrink. Mapping file is written to
            // app/build/outputs/mapping/release/mapping.txt (also bundled in the .aab) for Play Console.
            optimization {
                enable = true
                keepRules {
                    files.add(getDefaultProguardFile("proguard-android-optimize.txt"))
                    files.add(file("proguard-rules.pro"))
                }
            }
            isShrinkResources = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // The app has its own language picker, so every phone must get every translation. With language
    // splits on, Google Play installs only the phone's languages and picking another one changes nothing.
    bundle {
        language {
            enableSplit = false
        }
    }
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-crashlytics")
    implementation("com.google.firebase:firebase-config")

    implementation("com.android.billingclient:billing-ktx:8.0.0")

    // Google Play In-App Review (one-time rating prompt).
    implementation("com.google.android.play:review-ktx:2.0.2")

    // AdMob + UMP (GDPR/consent form). Check for newer versions on Maven before release.
    implementation("com.google.android.gms:play-services-ads:24.4.0")
    implementation("com.google.android.ump:user-messaging-platform:3.2.0")

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    // Direct dependency so Gradle resolves fragment above the 1.1.0 pulled in by play-services-basement (Firebase).
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
