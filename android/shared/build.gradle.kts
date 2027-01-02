import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Código comum do Fullsterkur: telas, dados, treinos e o boneco 3D.
// Roda no app Android (módulo :app) e no navegador (versão web para iPhone: alvo wasmJs e,
// para iPhones mais antigos, alvo js). O código só da web fica em src/webMain.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName.set("fullsterkur")
        browser {
            commonWebpackConfig { outputFileName = "fullsterkur.js" }
        }
        binaries.executable()
    }

    // Reserva para iPhones sem WebAssembly novo (iOS antes do 18.2): o mesmo app em JavaScript.
    js {
        outputModuleName.set("fullsterkur-js")
        browser {
            commonWebpackConfig {
                outputFileName = "fullsterkur-js.js"
                // Sem mapas de código: o pacote em JS é grande e o webpack levava meia hora com eles.
                sourceMaps = false
            }
        }
        binaries.executable()
    }

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
        optIn.add("kotlin.time.ExperimentalTime")
    }

    sourceSets {
        commonMain.dependencies {
            api(compose.runtime)
            api(compose.foundation)
            api(compose.material3)
            api(compose.ui)
            api(compose.components.resources)
            api(libs.jb.material.icons.extended)
            api(libs.jb.lifecycle.runtime.compose)
            api(libs.jb.lifecycle.viewmodel.compose)
            api(libs.jb.navigation.compose)
            api(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
        }
        androidMain.dependencies {
            api(libs.androidx.core.ktx)
            api(libs.androidx.activity.compose)
            api(libs.kotlinx.coroutines.android)
        }
        val androidUnitTest by getting {
            dependencies {
                implementation(libs.junit)
                // org.json real, só para comparar com a versão comum nos testes.
                implementation("org.json:json:20240303")
            }
        }
    }
}

compose.resources {
    packageOfResClass = "br.com.rumoaos5km.resources"
    publicResClass = false
    // As fontes do Android (res/font) também servem o site, sem duplicar os arquivos.
    for (web in listOf("wasmJsMain", "jsMain")) {
        customDirectory(
            sourceSetName = web,
            directoryProvider = provider { layout.projectDirectory.dir("src/androidMain/res") },
        )
    }
}

android {
    namespace = "br.com.rumoaos5km.shared"
    compileSdk = 36
    defaultConfig { minSdk = 28 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets["main"].res.srcDirs("src/androidMain/res")
}
