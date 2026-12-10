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
    }
}
rootProject.name = "BilgeBahce"
include(":app")
include(":core:model")
include(":core:data")
include(":core:ui")
include(":feature:profile")
include(":feature:home")
include(":feature:lesson")
include(":feature:games")
include(":feature:rewards")
include(":feature:parent")
