// Top-level build file. AGP 9 bundles Kotlin: do not apply
// org.jetbrains.kotlin.android. KGP 2.5.0 is pinned via buildscript
// classpath (AGP 9.0 release-notes approach, Beta M2E proven combo).
buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
    }
}

plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
}
