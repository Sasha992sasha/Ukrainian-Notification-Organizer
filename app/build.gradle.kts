plugins { alias(libs.plugins.android.application); alias(libs.plugins.compose.compiler) }
android { namespace = "dev.ukorganizer"; compileSdk = 36
    defaultConfig { applicationId = "dev.ukorganizer"; minSdk = 34; targetSdk = 36; versionCode = 3; versionName = "0.2.1-alpha"; ndk { abiFilters += "arm64-v8a" } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = JavaVersion.VERSION_11 }
    kotlin { jvmToolchain(21) }
    buildFeatures { buildConfig = true }
}
dependencies {
    compileOnly(libs.xposed)
    implementation(libs.dexkit)
    implementation(libs.mlkit.translate)
    implementation(libs.mlkit.language.id)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    testImplementation(libs.junit)
}
