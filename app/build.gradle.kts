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
        versionCode = 88
        versionName = "0.33.11"
        // Metin tanıma (ML Kit) mimariye özel yerel kütüphane içerir; telefonlar ARM kullanır.
        // x86 yalnızca bilgisayar öykünücüleri içindir ve APK'yı ~22 MB büyütür.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    // Güncellemelerin eski sürümün üzerine kurulabilmesi için tüm sürümler aynı anahtarla imzalanmalı.
    // Anahtar GitHub Secrets'tan ortam değişkenleriyle gelir; yoksa (yerel derleme) debug anahtarı kullanılır.
    val anahtarDosyasi = System.getenv("OKULEVRAK_KEYSTORE")?.let(::file)
    signingConfigs {
        if (anahtarDosyasi != null && anahtarDosyasi.exists()) {
            create("surum") {
                storeFile = anahtarDosyasi
                storePassword = System.getenv("OKULEVRAK_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("OKULEVRAK_KEY_ALIAS") ?: "okulevrak"
                keyPassword = System.getenv("OKULEVRAK_KEY_PASSWORD") ?: System.getenv("OKULEVRAK_KEYSTORE_PASSWORD")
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
        buildConfig = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.logging.enabled", "false")
                // Ekran görüntüsü testleri için gerçek (donanım) çizim
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                it.systemProperty("roborazzi.test.record", "true")
                System.getenv("OKULEVRAK_PAKET")?.let { yol -> it.environment("OKULEVRAK_PAKET", yol) }
                System.getenv("OKULEVRAK_EOKUL")?.let { yol -> it.environment("OKULEVRAK_EOKUL", yol) }
                it.testLogging { showStandardStreams = System.getenv("OKULEVRAK_PAKET") != null || System.getenv("OKULEVRAK_EOKUL") != null }
                it.maxHeapSize = "2g"
            }
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Göç testleri (Robolectric) dışa aktarılan şema dosyalarını debug varlıklarından okur; yayın APKsına girmez
android.sourceSets.getByName("debug").assets.srcDir("$projectDir/schemas")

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
    // Pansiyon listelerini fotoğraftan/PDF'ten okumak için cihaz üzerinde metin tanıma (internet gerekmez)
    implementation(libs.mlkit.text.recognition)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}
