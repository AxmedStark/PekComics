plugins {
    alias(libs.plugins.pek.android.library)
}

android {
    namespace = "az.pekstudios.pekcomics.core.archive"
}

dependencies {
    api(projects.platform.common)

    implementation(libs.javax.inject)

    testImplementation(projects.platform.testing)
    testImplementation(libs.robolectric)
}
