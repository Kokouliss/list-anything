plugins {
    alias(libs.plugins.app.android.library)
    alias(libs.plugins.app.android.library.compose)
}

android {
    namespace = "com.kokouliss.listanything.core.ui"
}

// The design tokens the OpenDesigner engine writes (package ds.tokens). Never edited by hand.
extensions.configure<com.android.build.api.dsl.LibraryExtension> {
    sourceSets.getByName("main").kotlin.directories.add(rootProject.file("opendesigner/build/compose").path)
}

dependencies {
    api(project(":core:domain"))
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.ui)
    implementation(libs.androidx.core)
}
