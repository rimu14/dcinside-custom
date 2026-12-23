rootProject.name = "dcinside-custom-patches"

pluginManagement {
    repositories {
        mavenLocal()
        gradlePluginPortal()
        google()
        maven { url = uri("https://jitpack.io") }
    }
}

plugins {
    id("software.morphe.patches") version "2.3.1"
}

// The plugin adds Maven Central, Google, JitPack and (only when credentials are set)
// GitHub Packages to dependencyResolutionManagement, so no GitHub token is required.
configure<app.morphe.patches.gradle.SettingsExtension> {
    extensions {
        defaultNamespace = "app.morphe.extension"

        // Must resolve to an absolute path (not relative),
        // otherwise the extensions in subfolders will fail to find the proguard config.
        proguardFiles(rootProject.projectDir.resolve("extensions/proguard-rules.pro").toString())
    }
}

include(":patches:stub")
