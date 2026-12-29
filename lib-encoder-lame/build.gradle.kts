plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.ssilencce.encoder.lame"
    compileSdk = 37
    // Pinned to the NDK the vendored sources and prebuilt decoder were
    // verified with; see README.md.
    ndkVersion = "26.1.10909125"

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
