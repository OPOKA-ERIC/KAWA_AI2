import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

// Values for the online second opinion are read from android/local.properties (git-ignored).
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "com.kawaai.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kawaai.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.1"

        // Online second opinion (app route). Values come from android/local.properties,
        // which is git-ignored. Leave them out to build an offline-only app.
        buildConfigField("String", "ANALYZE_URL", "\"${localProps.getProperty("kawaai.analyzeUrl", "")}\"")
        buildConfigField("String", "APP_TOKEN", "\"${localProps.getProperty("kawaai.appToken", "")}\"")
    }

    signingConfigs {
        create("upload") {
            val storeFileProp = localProps.getProperty("kawaai.storeFile", "")
            if (storeFileProp.isNotBlank()) {
                storeFile = file(storeFileProp)
                storePassword = localProps.getProperty("kawaai.storePassword", "")
                keyAlias = localProps.getProperty("kawaai.keyAlias", "")
                keyPassword = localProps.getProperty("kawaai.keyPassword", "")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (localProps.getProperty("kawaai.storeFile", "").isNotBlank()) {
                signingConfig = signingConfigs.getByName("upload")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        noCompress += "tflite"
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.androidx.work.runtime)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.litert)
    testImplementation(libs.junit)
    debugImplementation(libs.androidx.ui.tooling)
}
