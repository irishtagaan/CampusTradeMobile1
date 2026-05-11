// ✅ Top-level build.gradle.kts (Project: CampusTrade)

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.google.gms.google.services) apply false
}

buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        // ✅ Firebase Gradle plugin (needed for google-services.json)
        classpath("com.google.gms:google-services:4.4.2")
    }
}

// ⚙️ No need for `allprojects {}` — handled in settings.gradle.kts
