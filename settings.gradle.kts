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

rootProject.name = "personal-finance-os"

include(":app")
include(":core:money")
include(":core:common")
include(":core:database")
include(":feature:accounts:domain")
include(":feature:accounts:data")
include(":feature:transactions:domain")
include(":feature:transactions:data")
