plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.ivanx519.galleriaalexa"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.ivanx519.galleriaalexa"
        minSdk = 26
        targetSdk = 37
        versionCode = 17
        versionName = "0.7.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val keystorePath: String = project.findProperty("KEYSTORE_PATH") as String?
        ?: System.getenv("KEYSTORE_PATH") ?: ""
    val keystorePassword: String = project.findProperty("KEYSTORE_PASSWORD") as String?
        ?: System.getenv("KEYSTORE_PASSWORD") ?: ""
    val keyAlias: String = project.findProperty("KEY_ALIAS") as String?
        ?: System.getenv("KEY_ALIAS") ?: ""
    val keyPassword: String = project.findProperty("KEY_PASSWORD") as String?
        ?: System.getenv("KEY_PASSWORD") ?: ""

    signingConfigs {
        create("release") {
            if (keystorePath.isNotEmpty()) {
                storeFile = file(keystorePath)
                storePassword = keystorePassword
                this.keyAlias = keyAlias
                this.keyPassword = keyPassword
            }
        }
        // Keystore di debug committata nel repo (non è un segreto: serve solo a
        // garantire la stessa firma debug da qualsiasi macchina/ambiente che builda)
        // — stesso fix già applicato su LulumoOps dopo un conflitto di firma
        // all'installazione quando due build debug venivano fatte da macchine diverse.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "galleriaalexa-debug-2026"
            this.keyAlias = "galleriaalexa-debug"
            this.keyPassword = "galleriaalexa-debug-2026"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    jvmToolchain(11)
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
