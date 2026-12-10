plugins {
    id("signet.android.library")
    id("signet.android.compose")
}

android {
    namespace = "com.gabrielifrim.signet.core.ui"
}

dependencies {
    implementation(projects.core.domain)
    implementation(libs.androidx.core.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
