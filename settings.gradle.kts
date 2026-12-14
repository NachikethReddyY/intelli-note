pluginManagement {
    repositories {
        google { content { excludeGroup("com.google.devtools.ksp") } }
        mavenCentral()
        // The plugin portal redirects KSP to Central. Use an independent mirror for this group.
        maven("https://maven-central.storage-download.googleapis.com/maven2/") {
            content { includeGroup("com.google.devtools.ksp") }
        }
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google { content { excludeGroup("com.google.devtools.ksp") } }
        mavenCentral()
        // The plugin portal redirects KSP to Central. Use an independent mirror for this group.
        maven("https://maven-central.storage-download.googleapis.com/maven2/") {
            content { includeGroup("com.google.devtools.ksp") }
        }
    }
}
rootProject.name = "intelli-note"
include(":engine", ":app")
