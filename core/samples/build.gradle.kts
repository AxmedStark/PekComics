plugins {
    alias(libs.plugins.pek.jvm.library)
}

dependencies {
    api(projects.core.domain)

    testImplementation(projects.platform.testing)
}
