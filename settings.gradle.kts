pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "UsersAuStarter"
include(":app")

includeBuild("vendor/android-client") {
    dependencySubstitution {
        substitute(module("au.users:auth-android")).using(project(":sdk"))
    }
}
