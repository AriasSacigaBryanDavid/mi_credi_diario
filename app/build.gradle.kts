plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "arias.saciga.arias_pa3"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "arias.saciga.arias_pa3"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    // Supabase: el BOM define la versión de todos sus módulos
    implementation(platform("io.github.jan-tennert.supabase:bom:3.8.0"))
    implementation("io.github.jan-tennert.supabase:auth-kt")      // Autenticación
    implementation("io.github.jan-tennert.supabase:postgrest-kt")  // Base de datos

    // Motor HTTP que usa Supabase para comunicarse por internet
    implementation("io.ktor:ktor-client-android:3.5.1")

    // lifecycleScope: para lanzar corrutinas desde la Activity
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")

}