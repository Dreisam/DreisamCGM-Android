plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.kapt")
}

android {
    namespace = "com.dreisam.demo"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dreisam.demo"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.2"

    }


    buildTypes {
        release {
            isShrinkResources = true//混淆是否开启
            isMinifyEnabled = true//资源是否压缩
            isDebuggable = false//是否可调试
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isShrinkResources = false//混淆是否开启
            isMinifyEnabled = false//资源是否压缩
            isDebuggable = true//是否可调试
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
}

dependencies {
    implementation(files("libs/DreisamCGM-1.1.0.aar"))
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    // The SDK bundles OkHttp/Okio; add only the DoH extension to avoid duplicate classes.
    implementation("com.squareup.okhttp3:okhttp-dnsoverhttps:4.12.0") {
        isTransitive = false
    }

    implementation("androidx.activity:activity:1.8.0")
    implementation("androidx.core:core-ktx:1.8.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.8.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")

    //gson
    implementation("com.google.code.gson:gson:2.13.2")
    implementation("me.dm7.barcodescanner:zxing:1.9.4")

    //动态权限框架 XXPermissions
    implementation("com.github.getActivity:XXPermissions:26.0")

}