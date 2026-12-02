plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.okulevrak.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.okulevrak.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    // Güncellemelerin eski sürümün üzerine kurulabilmesi için tüm sürümler aynı anahtarla imzalanmalı.
    // Anahtar GitHub Secrets'tan ortam değişkenleriyle gelir; yoksa (yerel derleme) debug anahtarı kullanılır.
    val anahtarDosyasi = System.getenv("OKULEVRAK_KEYSTORE")?.let(::file)
    signingConfigs {
        if (anahtarDosyasi != null && anahtarDosyasi.exists()) {
            create("surum") {
                storeFile = anahtarDosyasi
                storePassword = System.getenv("OKULEVRAK_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("OKULEVRAK_KEY_ALIAS")
                keyPassword = System.getenv("OKULEVRAK_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("surum") ?: signingConfigs.getByName("debug")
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
        compose = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    debugImplementation(libs.androidx.ui.tooling)
    testImplementation(libs.junit)
}
