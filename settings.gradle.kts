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
        // Яндекс MapKit
        maven { url = uri("https://artifacts.yandex.net/artifactory/yandex_maps_mobile_sdk_maven/") }
    }
}

rootProject.name = "UznaiGorod"
include(":app")