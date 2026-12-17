rootProject.name = "AndroidShowcase"

// https://developer.android.com/studio/build?hl=zh-cn#settings-file
pluginManagement {
    repositories {
        maven("https://maven.aliyun.com/repository/google") {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        maven("https://maven.aliyun.com/repository/central")
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        maven("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/")
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    @Suppress("UnstableApiUsage")
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    @Suppress("UnstableApiUsage")
    repositories {
        val jitpack = "https://jitpack.io"
        val jitpackGroups: RepositoryContentDescriptor.() -> Unit = {
            includeGroup("com.leovp.android")
            includeGroup("io.karn")
            includeGroupByRegex("com\\.github\\..+")
        }

        maven("https://maven.aliyun.com/repository/google") {
            artifactUrls("https://dl.google.com/dl/android/maven2/")
        }
        maven("https://maven.aliyun.com/repository/central") {
            artifactUrls("https://repo.maven.apache.org/maven2/")
        }
        maven("https://maven.aliyun.com/repository/public") {
            content { includeGroup("com.tencent.mars") }
        }
        maven("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/") {
            content(jitpackGroups)
            // Also try the upstream artifact if the mirror only has the POM.
            artifactUrls(jitpack)
        }

        google()
        mavenCentral()
        maven(jitpack) {
            content(jitpackGroups)
        }
    }
}

// https://docs.gradle.org/7.0/release-notes.html
// Type-safe project accessors
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(
    ":app",
    ":feature_base",
    ":feature_discovery",
    ":feature_my",
    ":feature_community",
    ":feature_main_drawer",
)
