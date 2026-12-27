plugins {
    alias(libs.plugins.pek.android.application)
    alias(libs.plugins.pek.android.application.compose)
    alias(libs.plugins.pek.android.hilt)
}

android {
    namespace = "az.pekstudios.pekcomics"
    defaultConfig.applicationId = "az.pekstudios.pekcomics"

    // The test starts the real app, with its manifest.
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.feature.reader)
    implementation(projects.platform.ui)

    implementation(libs.androidx.activity.compose)

    testImplementation(projects.platform.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
