plugins {
    alias(libs.plugins.pek.android.application)
    alias(libs.plugins.pek.android.application.compose)
    alias(libs.plugins.pek.android.hilt)
    alias(libs.plugins.pek.android.firebase)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
}

android {
    namespace = "az.pekstudios.pekcomics"
    defaultConfig.applicationId = "az.pekstudios.pekcomics"

    // The test starts the real app, with its manifest.
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.model)
    implementation(projects.feature.free)
    implementation(projects.feature.library)
    implementation(projects.feature.reader)
    implementation(projects.platform.ui)

    // Search shows made-up comics until there is a server, so only testers get it.
    "devImplementation"(projects.core.samples)
    "devImplementation"(projects.feature.auth)
    "devImplementation"(projects.feature.following)
    "devImplementation"(projects.feature.home)
    "devImplementation"(projects.feature.profile)
    "devImplementation"(projects.feature.search)
    "devImplementation"(projects.feature.series)
    "devImplementation"(projects.platform.auth)
    "devImplementation"(libs.androidx.hilt.lifecycle.viewmodel.compose)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.core)

    testImplementation(projects.platform.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.firebase.auth)
    testImplementation(libs.robolectric)
}
