plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.hilt)
}

android {
    namespace = "az.pekstudios.pekcomics.core.data"
}

dependencies {
    api(projects.core.domain)
    implementation(projects.core.archive)
    implementation(projects.core.database)
    implementation(projects.core.network)
    implementation(projects.platform.files)
    implementation(projects.platform.otherApps)

    // api: the app gives Coil the loader that is made here.
    api(libs.coil)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.timber)

    testImplementation(projects.platform.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
