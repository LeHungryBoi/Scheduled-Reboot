plugins {
    id("com.android.application")
}

val configuredVersionCode = providers.gradleProperty("appVersionCode").orNull?.toIntOrNull() ?: 1
val configuredVersionName = providers.gradleProperty("appVersionName").orNull ?: "1.0.0"
val releaseKeyPath = providers.gradleProperty("KEYSTORE_PATH").orNull
    ?: providers.environmentVariable("KEYSTORE_PATH").orNull

android {
    namespace = "dev.lehungryboi.scheduledreboot"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.lehungryboi.scheduledreboot"
        minSdk = 26
        targetSdk = 36
        versionCode = configuredVersionCode
        versionName = configuredVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["testOnly"] = "false"
    }

    signingConfigs {
        create("release") {
            if (!releaseKeyPath.isNullOrBlank()) {
                storeFile = file(releaseKeyPath)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: "scheduled-reboot-test"
                keyAlias = System.getenv("ANDROID_KEY_ALIAS") ?: "scheduled-reboot-test"
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD") ?: "scheduled-reboot-test"
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        create("recovery") {
            initWith(getByName("release"))
            applicationIdSuffix = ""
            versionNameSuffix = "-recovery"
            manifestPlaceholders["testOnly"] = "true"
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    testImplementation("junit:junit:4.13.2")
}
