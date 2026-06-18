pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Needed so the GDK .jar dropped into app/libs/ can be resolved.
        flatDir { dirs("app/libs") }
    }
}

rootProject.name = "GlyphSync"
include(":app")
