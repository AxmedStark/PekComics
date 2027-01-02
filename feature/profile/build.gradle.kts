plugins {
    alias(libs.plugins.pek.android.feature)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "az.pekstudios.pekcomics.feature.profile"
}

// The saved pictures the test compares with. After a change that is meant to be
// seen: ./gradlew :feature:profile:recordRoborazziDebug, then look at them in the diff.
roborazzi {
    outputDir.set(layout.projectDirectory.dir("src/test/pictures"))
}

dependencies {
    implementation(projects.platform.auth)

    testImplementation(libs.androidx.test.core)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}
