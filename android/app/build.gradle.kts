plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "br.com.rumoaos5km"
    compileSdk = 36

    defaultConfig {
        applicationId = "br.com.fullsterkur"
        minSdk = 28
        targetSdk = 35
        // Cada build do CI ganha um número maior, para o Android aceitar a atualização.
        versionCode = (System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1) + 1
        versionName = "0.3.0"
    }

    // Chave fixa e pública só para os APKs de teste: com ela, cada versão nova
    // instala por cima da anterior sem precisar desinstalar.
    signingConfigs {
        create("teste") {
            storeFile = file("teste.keystore")
            storePassword = "fullsterkur-teste"
            keyAlias = "fullsterkur"
            keyPassword = "fullsterkur-teste"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("teste")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
    // org.json real nos testes de JVM (o do android.jar é só stub).
    testImplementation(libs.org.json)
}
