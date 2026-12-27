plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.hilt)
}

android {
    namespace = "az.pekstudios.pekcomics.core.archive"

    // How the app talks to the process that reads RAR files.
    buildFeatures.aidl = true
}

dependencies {
    api(projects.platform.common)

    implementation(libs.libarchive)

    testImplementation(projects.platform.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.truth)
}
