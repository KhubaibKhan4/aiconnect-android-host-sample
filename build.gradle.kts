buildscript {
    // AGP 9 compiles Kotlin itself. This picks the Kotlin version it uses, the same as the Compose compiler's.
    dependencies { classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:${libs.versions.kotlin.get()}") }
}
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
}
