pluginManagement {
    repositories {
        if (System.getenv("GITHUB_ACTIONS") != "true") {
            maven {
                url = uri("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/")
            }
        }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        if (System.getenv("GITHUB_ACTIONS") != "true") {
            maven {
                url = uri("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/")
            }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "els"
include(":app")
