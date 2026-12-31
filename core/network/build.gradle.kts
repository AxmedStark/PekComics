plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.hilt)
}

android {
    namespace = "az.pekstudios.pekcomics.core.network"
}

dependencies {
    // api: who calls a service also turns its exceptions into errors.
    api(projects.platform.network)
    implementation(libs.retrofit.converter.gson)

    testImplementation(projects.platform.testing)
    testImplementation(libs.okhttp.mockwebserver)
}
