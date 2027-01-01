plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.hilt)
}

android {
    namespace = "az.pekstudios.pekcomics.core.archive"
}

dependencies {
    api(projects.platform.common)

    implementation(projects.platform.files)
    implementation(projects.platform.pdf)

    implementation(libs.libarchive)

    testImplementation(projects.platform.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.truth)
}
