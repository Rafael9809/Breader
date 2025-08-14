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
        maven {
            url = uri("https://jcenter.bintray.com/")
            content {
                includeGroup("nl.siegmann.epublib")
            }
        }
    }
}

rootProject.name = "Breader"
include(":app")
