pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    // O Kotlin/Wasm baixa o Node e o Yarn de repositórios próprios (declarados pelo plugin).
    repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Fullsterkur"
include(":shared", ":app")
