pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "AURVYON"

include(":app")
include(":proot-engine")
project(":proot-engine").projectDir = file("third_party/oonid-pr/android/proot-engine")
