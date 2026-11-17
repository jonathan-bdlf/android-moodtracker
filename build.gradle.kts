// AGP 9 has built-in Kotlin support and depends on KGP 2.2.10 at runtime.
// To compile with a newer Kotlin, AGP's release notes say to put KGP on the buildscript classpath.
// Keep this version in sync with `kotlin` in gradle/libs.versions.toml.
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
