// Settings for the build-logic included build. It reuses the app's version catalog
// (gradle/libs.versions.toml) so convention plugins and modules share one set of versions.

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"
include(":convention")
