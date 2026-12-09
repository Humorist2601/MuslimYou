plugins {
    // AGP 9 has Kotlin built in.
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
}
