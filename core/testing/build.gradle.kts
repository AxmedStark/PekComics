plugins {
    alias(libs.plugins.pek.jvm.library)
}

dependencies {
    // api: a module under test only needs testImplementation(projects.core.testing).
    api(projects.core.domain)
    api(projects.platform.testing)
}
