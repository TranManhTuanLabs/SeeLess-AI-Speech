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
    }
}

rootProject.name = "SeeLessAISpeech"

include(
    ":app",
    ":core",
    ":common",
    ":capture",
    ":overlay",
    ":playback",
    ":providers-api",
    ":providers-android",
    ":providers-local",
    ":providers-cloud",
    ":ai",
    ":reader"
)
