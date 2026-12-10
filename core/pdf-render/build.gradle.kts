plugins {
    id("signet.android.library")
}

android {
    namespace = "com.gabrielifrim.signet.core.pdfrender"
}

dependencies {
    api(projects.core.domain)
    implementation(libs.pdfium.android)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
