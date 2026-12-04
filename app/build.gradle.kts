plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
   // id("com.google.devtools.ksp") version "2.3.12"
    //id("com.google.devtools.ksp") version "KSP_VERSION_HERE"
}

android {
    namespace = "com.example.myapplication"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        applicationId = "com.example.myapplication"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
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

dependencies {

        implementation(platform(libs.androidx.compose.bom))

        implementation(libs.androidx.activity.compose)

        implementation(libs.androidx.compose.material3)

        implementation(libs.androidx.compose.ui)

        implementation(libs.androidx.compose.ui.graphics)

        implementation(libs.androidx.compose.ui.tooling.preview)

        implementation(libs.androidx.core.ktx)

        implementation(libs.androidx.lifecycle.runtime.ktx)


        implementation("androidx.compose.material:material-icons-extended")
        // ViewModel support for Jetpack Compose
        implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

        //implementation("com.github.mik3y:usb-serial-for-android:3.8.1")

        implementation("com.github.mik3y:usb-serial-for-android:3.9.0")
        implementation("androidx.room:room-runtime:2.8.5")
        implementation("androidx.room:room-ktx:2.8.5")
        ksp("androidx.room:room-compiler:2.8.5")
        testImplementation(libs.junit)



        androidTestImplementation(
            libs.androidx.compose.ui.test.junit4
        )

        androidTestImplementation(
            libs.androidx.espresso.core
        )

        androidTestImplementation(
            libs.androidx.junit
        )

        debugImplementation(
            libs.androidx.compose.ui.test.manifest
        )

        debugImplementation(
            libs.androidx.compose.ui.tooling
        )
    }
