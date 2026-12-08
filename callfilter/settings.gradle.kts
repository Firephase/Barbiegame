pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "callfilter"
include(":engine")
// Android-модуль подключается только если задан ANDROID_HOME / sdk.dir
if (System.getenv("ANDROID_HOME") != null || file("local.properties").exists()) {
    include(":app")
}
