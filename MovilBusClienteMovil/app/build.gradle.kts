plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.dad_movilbus"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.dad_movilbus"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // URL por defecto: el puente JSON del WAR RMI en Tomcat (10.0.2.2 es el
        // localhost del emulador). Se puede cambiar en el login sin recompilar.
        buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8080/MovilBusRMI/api/\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.constraintlayout)
    implementation(libs.recyclerview)
    implementation(libs.swiperefreshlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
