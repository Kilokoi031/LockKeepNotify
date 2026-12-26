pluginManagement {
    repositories {
        mavenCentral()
        google()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
    }
}
rootProject.name = "LockKeepNotify"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
include(":app")
