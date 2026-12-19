plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.phimhay.khampha"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.phimhay.khampha"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "0.2.3"
    }

    buildTypes {
        release {
            // Bản phát hành tối ưu thật sự: R8 thu gọn + tối ưu mã,
            // thu gọn tài nguyên, tắt gỡ lỗi. Bản debug của Compose
            // chậm rõ rệt nên từ bản này gửi APK release.
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            // Ký bằng khóa debug sẵn có để cài trực tiếp/cài đè lên
            // các bản thử trước mà không cần gỡ ứng dụng.
            signingConfig = signingConfigs.getByName("debug")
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
        compose = true
    }
    lint {
        // Máy dựng ngoại tuyến không có thư viện lint; tắt bước kiểm
        // tra lint của bản phát hành, không ảnh hưởng ứng dụng.
        checkReleaseBuilds = false
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    // Chỉ dùng 8 biểu tượng cơ bản nên lấy bộ lõi nhẹ thay cho bộ
    // mở rộng rất nặng (kéo theo hàng nghìn biểu tượng không dùng).
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
