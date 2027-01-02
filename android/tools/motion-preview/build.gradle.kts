// Prévia das animações do boneco em PNG/GIF, sem precisar do Android SDK.
// Compila o motor (shared/src/commonMain/.../motion) e o vocabulário (Catalog.kt) direto do app.
plugins {
    kotlin("jvm") version "2.1.0"
    application
}



sourceSets {
    main {
        kotlin {
            srcDir("src/main/kotlin")
            srcDir("../../shared/src/commonMain/kotlin")
            include("br/com/rumoaos5km/motion/**", "**/data/catalog/Catalog.kt", "**/kmp/MathCompat.kt", "**/platform/Synchronized.kt", "*.kt", "**/preview/**")
        }
    }
}

dependencies {
    implementation("org.json:json:20240303")
}

application {
    mainClass.set("preview.MainKt")
    applicationDefaultJvmArgs = listOf("-Djava.awt.headless=true", "-Dstdout.encoding=UTF-8", "-Dfile.encoding=UTF-8")
}

tasks.named<JavaExec>("run") {
    workingDir = projectDir
}
