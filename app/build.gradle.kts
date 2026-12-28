import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.calculator.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.calculator.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    // 签名口令优先读取仓库根目录 keystore.properties（按要求随仓库公开）；
    // 未提供时回退环境变量；证书文件不存在时回退 AGP 默认 debug 签名，保证克隆即可编译。
    val keystorePropertiesFile = rootProject.file("keystore.properties")
    val keystoreProperties = Properties()
    if (keystorePropertiesFile.exists()) {
        keystoreProperties.load(keystorePropertiesFile.inputStream())
    }

    signingConfigs {
        create("calculator") {
            val storePath = keystoreProperties.getProperty("storeFile") ?: "app/keystore/calculator.jks"
            storeFile = rootProject.file(storePath)
            storePassword = keystoreProperties.getProperty("storePassword")
                ?: System.getenv("KEYSTORE_STORE_PWD").orEmpty()
            keyAlias = keystoreProperties.getProperty("keyAlias") ?: "calculator"
            keyPassword = keystoreProperties.getProperty("keyPassword")
                ?: System.getenv("KEYSTORE_KEY_PWD").orEmpty()
        }
    }

    // 证书文件存在才启用自定义签名；缺失时回退 debug 签名。
    val customSign = file("app/keystore/calculator.jks").exists()

    buildTypes {
        debug {
            if (customSign) signingConfig = signingConfigs.getByName("calculator")
        }
        release {
            isMinifyEnabled = false
            if (customSign) signingConfig = signingConfigs.getByName("calculator")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.3")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // 网络
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")

    // 本地库
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // 图片
    implementation("io.coil-kt:coil-compose:2.6.0")

    // 播放器（androidx.media3 ExoPlayer，对齐原版）
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-common:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.4.1")

    // 二维码本地编码（对齐原版：输入文本本地生成 Bitmap，存相册）
    implementation("com.google.zxing:core:3.5.3")
}
