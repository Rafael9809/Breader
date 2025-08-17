pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Explicit JCenter URL only for epublib-core (jcenter() is deprecated)
        // Use JCenter for epublib (deprecated but still serves epublib artifacts)
        jcenter()
        // Repository for Readium R2 EPUB libraries
        maven {
            url = uri("https://jitpack.io")
        }
    }
}

rootProject.name = "Breader"
include(":app")
