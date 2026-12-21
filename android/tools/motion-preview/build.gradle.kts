// Prévia das animações do boneco em PNG/GIF, sem precisar do Android SDK.
// Compila o motor (app/src/main/java/.../motion) e o vocabulário (Catalog.kt) direto do app.
plugins {
    kotlin("jvm") version "2.1.0"
    application
}



sourceSets {
    main {
        kotlin {
            srcDir("src/main/kotlin")
            srcDir("../../app/src/main/java")
            include("br/com/rumoaos5km/motion/**", "**/data/catalog/Catalog.kt", "*.kt", "**/preview/**")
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
